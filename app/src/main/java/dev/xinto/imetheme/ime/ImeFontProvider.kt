package dev.xinto.imetheme.ime

import android.content.Context
import android.content.res.AssetManager
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.GenericFontFamily
import androidx.compose.ui.text.font.ResourceFont
import dev.xinto.imetheme.IFontProvider
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.lang.reflect.Modifier
import java.security.DigestInputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val sha256HexRegex = Regex("^[0-9a-f]{64}$")

private fun imeFontsDir(context: Context): File = File(context.cacheDir, "ime_fonts")

private val typographyFields = Typography::class.java.declaredFields
    .filter { field ->
        field.type == TextStyle::class.java &&
            Modifier.isFinal(field.modifiers) &&
            !Modifier.isStatic(field.modifiers)
    }
    .onEach { it.isAccessible = true }

class ImeFontProvider(context: Context) : IFontProvider.Stub() {
    private val cacheDir = imeFontsDir(context.applicationContext)

    override fun openFont(hash: String?): ParcelFileDescriptor? {
        if (hash == null || !sha256HexRegex.matches(hash))
            return null

        val file = File(cacheDir, "$hash.font")
        if (!file.isFile)
            return null

        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        } catch (_: IOException) {
            null
        }
    }
}

suspend fun Typography.resolveFonts(context: Context): Map<Font, String> {
    val uniqueFonts = buildSet {
        for (field in typographyFields) {
            val style = field.get(this@resolveFonts) as? TextStyle
                ?: continue

            val family = style.fontFamily as? FontListFontFamily
                ?: continue

            addAll(family.fonts)
        }
    }

    if (uniqueFonts.isEmpty())
        return emptyMap()

    return withContext(Dispatchers.IO) {
        buildMap(uniqueFonts.size) {
            for (font in uniqueFonts) {
                font.cacheAndHash(context)?.let { put(font, it) }
            }
        }
    }
}

fun Typography.toImeBundle(resolvedFonts: Map<Font, String>): Bundle {
    return Bundle(typographyFields.size).apply {
        for (field in typographyFields) {
            val style = field.get(this@toImeBundle) as? TextStyle
                ?: continue

            putBundle(field.name, style.toImeBundle(resolvedFonts))
        }
    }
}

fun TextStyle.toImeBundle(resolvedFonts: Map<Font, String>): Bundle = Bundle().apply {
    if (fontSize.isSp) {
        putFloat("fontSizeSp", fontSize.value)
    }

    when {
        lineHeight.isSp -> {
            putFloat("lineHeightSp", lineHeight.value)
        }
        lineHeight.isEm -> {
            putFloat("lineHeightEm", lineHeight.value)
        }
    }

    when {
        letterSpacing.isSp -> {
            putFloat("letterSpacingSp", letterSpacing.value)
        }
        letterSpacing.isEm -> {
            putFloat("letterSpacingEm", letterSpacing.value)
        }
    }

    fontWeight?.let {
        putInt("fontWeight", it.weight)
    }

    fontStyle?.let {
        putInt("fontStyle", it.value)
    }

    fontFeatureSettings?.let {
        putString("fontFeatureSettings", it)
    }

    when (val family = fontFamily) {
        is GenericFontFamily -> {
            putString("fontFamilyGeneric", family.name)
        }
        is FontListFontFamily -> {
            val entries = family.fonts.mapNotNull { font ->
                resolvedFonts[font]?.let { font to it }
            }
            if (entries.isNotEmpty()) {
                putStringArray("fontHashes", Array(entries.size) { entries[it].second })
                putIntArray("fontWeights", IntArray(entries.size) { entries[it].first.weight.weight })
                putIntArray("fontStyles", IntArray(entries.size) { entries[it].first.style.value })
            }
        }
        else -> {}
    }
}

private fun Font.cacheAndHash(context: Context): String? {
    val input = openFontStream(context)
        ?: return null

    var tempFile: File? = null
    return try {
        input.use { stream ->
            val cacheDir = imeFontsDir(context).apply {
                mkdirs()
            }
            val tmp = File.createTempFile("font_", ".tmp", cacheDir).also {
                tempFile = it
            }

            val digest = MessageDigest.getInstance("SHA-256")
            DigestInputStream(stream, digest).use { src ->
                tmp.outputStream().use { dst ->
                    src.copyTo(dst)
                }
            }

            val hash = digest.digest().toHexString()
            val targetFile = File(cacheDir, "$hash.font")
            if (targetFile.exists()) {
                tmp.delete()
            } else if (!tmp.renameTo(targetFile)) {
                tmp.copyTo(targetFile, overwrite = true)
                tmp.delete()
            }
            hash
        }
    } catch (_: IOException) {
        tempFile?.delete()
        null
    }
}

private fun Font.openFontStream(context: Context): InputStream? {
    return try {
        if (this is ResourceFont) {
            return context.resources.openRawResource(resId)
        }

        when (javaClass.name) {
            "androidx.compose.ui.text.font.AndroidFileFont" -> {
                val file = javaClass.getDeclaredField("file")
                    .apply { isAccessible = true }
                    .get(this) as? File ?: return null

                file.takeIf { it.isFile }?.inputStream()
            }

            "androidx.compose.ui.text.font.AndroidAssetFont" -> {
                val assetManager = javaClass.getDeclaredField("assetManager")
                    .apply { isAccessible = true }
                    .get(this) as? AssetManager ?: return null

                val path = javaClass.getDeclaredField("path")
                    .apply { isAccessible = true }
                    .get(this) as? String ?: return null

                assetManager.open(path)
            }

            "androidx.compose.ui.text.font.AndroidFileDescriptorFont" -> {
                val pfd = javaClass.getDeclaredField("fileDescriptor")
                    .apply { isAccessible = true }
                    .get(this) as? ParcelFileDescriptor ?: return null

                ParcelFileDescriptor.AutoCloseInputStream(pfd.dup())
            }

            else -> null
        }
    } catch (_: Exception) {
        null
    }
}
