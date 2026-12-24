package dev.xinto.imetheme.ime

import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.core.content.getSystemService
import java.lang.reflect.Modifier

private val colorFields = ColorScheme::class.java.declaredFields
    .filter { field ->
        field.type == Long::class.javaPrimitiveType &&
            Modifier.isFinal(field.modifiers) &&
            !Modifier.isStatic(field.modifiers)
    }
    .onEach { it.isAccessible = true }

private class ColorSnapshot(val argb: IntArray) {
    override fun equals(other: Any?) = other is ColorSnapshot && argb.contentEquals(other.argb)
    override fun hashCode() = argb.contentHashCode()
}

@Composable
fun PropagateImeColors(
    colors: ColorScheme = MaterialTheme.colorScheme,
    isDark: Boolean = colors.surface.luminance() < 0.5f,
    content: @Composable () -> Unit,
) {
    if (LocalInspectionMode.current) {
        content()
        return
    }

    val context = LocalContext.current
    val view = LocalView.current
    val imeManager = remember(context) { context.getSystemService<InputMethodManager>() }

    val colorSnapshot = remember(colors) {
        ColorSnapshot(
            IntArray(colorFields.size) { i ->
                Color(colorFields[i].getLong(colors).toULong()).toArgb()
            }
        )
    }

    val bundle = remember(colorSnapshot, isDark) {
        Bundle(colorFields.size + 1).apply {
            putBoolean("dev.xinto.imetheme.colors.isDark", isDark)
            for (i in colorFields.indices) {
                val colorName = colorFields[i].name
                putInt("dev.xinto.imetheme.colors.$colorName", colorSnapshot.argb[i])
            }
        }
    }
    val latestBundle by rememberUpdatedState(bundle)

    SideEffect(bundle, view) {
        imeManager?.sendAppPrivateCommand(view, "dev.xinto.imetheme.actions.UPDATE", bundle)
    }

    val interceptor = remember {
        PlatformTextInputInterceptor { request, nextHandler ->
            val wrappedRequest = PlatformTextInputMethodRequest { outAttrs ->
                val connection = request.createInputConnection(outAttrs)
                val extras = outAttrs.extras ?: Bundle().also { outAttrs.extras = it }
                extras.putAll(latestBundle)
                connection
            }

            nextHandler.startInputMethod(wrappedRequest)
        }
    }

    InterceptPlatformTextInput(interceptor, content)
}