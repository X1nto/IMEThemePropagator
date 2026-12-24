package dev.xinto.imetheme.ime

import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.core.content.getSystemService

private const val ACTION_UPDATE = "dev.xinto.imetheme.actions.UPDATE"
private const val EXTRA_THEME = "dev.xinto.imetheme.theme"
private const val PROTOCOL_VERSION = 1

@Composable
fun PropagateImeTheme(
    colors: ColorScheme = MaterialTheme.colorScheme,
    typography: Typography = MaterialTheme.typography,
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
    val fontProvider = remember(context) { ImeFontProvider(context) }

    val colorSnapshot = remember(colors) { colors.toColorSnapshot() }
    val colorsBundle = remember(colorSnapshot) { colorSnapshot.toImeBundle() }

    val fontResolution by produceState(
        initialValue = typography to emptyMap(),
        typography,
        context,
    ) {
        value = typography to typography.resolveFonts(context)
    }
    val activeTypography = fontResolution.first
    val activeFonts = fontResolution.second
    val typographyBundle = remember(activeTypography, activeFonts) {
        activeTypography.toImeBundle(activeFonts)
    }

    val themeBundle = remember(colorsBundle, typographyBundle, activeFonts, isDark, fontProvider) {
        Bundle(5).apply {
            putInt("version", PROTOCOL_VERSION)
            putBoolean("isDark", isDark)
            putBundle("colors", colorsBundle)
            putBundle("typography", typographyBundle)
            if (activeFonts.isNotEmpty()) {
                putBinder("fontProvider", fontProvider)
            }
        }
    }
    val latestThemeBundle by rememberUpdatedState(themeBundle)

    SideEffect(themeBundle, view) {
        imeManager?.sendAppPrivateCommand(view, ACTION_UPDATE, themeBundle)
    }

    val interceptor = remember {
        PlatformTextInputInterceptor { request, nextHandler ->
            val wrappedRequest = PlatformTextInputMethodRequest { outAttrs ->
                val connection = request.createInputConnection(outAttrs)
                val extras = outAttrs.extras ?: Bundle().also { outAttrs.extras = it }
                extras.putBundle(EXTRA_THEME, latestThemeBundle)
                connection
            }

            nextHandler.startInputMethod(wrappedRequest)
        }
    }

    InterceptPlatformTextInput(interceptor, content)
}