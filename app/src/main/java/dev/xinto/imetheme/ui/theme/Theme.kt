package dev.xinto.imetheme.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.getSystemService
import dev.xinto.imetheme.ui.theme.color.BlueberryBlueDark
import dev.xinto.imetheme.ui.theme.color.BlueberryBlueLight
import dev.xinto.imetheme.ui.theme.color.BlueberryBlueLightHighContrast
import dev.xinto.imetheme.ui.theme.color.BlueberryBlueLightMediumContrast
import dev.xinto.imetheme.ui.theme.color.DarkBlueberryBlueHighContrast
import dev.xinto.imetheme.ui.theme.color.DarkBlueberryBlueMediumContrast
import dev.xinto.imetheme.ui.theme.color.LemonYellowDark
import dev.xinto.imetheme.ui.theme.color.LemonYellowDarkHighContrast
import dev.xinto.imetheme.ui.theme.color.LemonYellowDarkMediumContrast
import dev.xinto.imetheme.ui.theme.color.LemonYellowLight
import dev.xinto.imetheme.ui.theme.color.LemonYellowLightHighContrast
import dev.xinto.imetheme.ui.theme.color.LemonYellowLightMediumContrast
import dev.xinto.imetheme.ui.theme.color.LimeGreenDark
import dev.xinto.imetheme.ui.theme.color.LimeGreenDarkHighContrast
import dev.xinto.imetheme.ui.theme.color.LimeGreenDarkMediumContrast
import dev.xinto.imetheme.ui.theme.color.LimeGreenLight
import dev.xinto.imetheme.ui.theme.color.LimeGreenLightHighContrast
import dev.xinto.imetheme.ui.theme.color.LimeGreenLightMediumContrast
import dev.xinto.imetheme.ui.theme.color.MothPurpleDark
import dev.xinto.imetheme.ui.theme.color.MothPurpleDarkMediumContrast
import dev.xinto.imetheme.ui.theme.color.MothPurpleDarkHighContrast
import dev.xinto.imetheme.ui.theme.color.MothPurpleLight
import dev.xinto.imetheme.ui.theme.color.MothPurpleLightHighContrast
import dev.xinto.imetheme.ui.theme.color.MothPurpleLightMediumContrast
import dev.xinto.imetheme.ui.theme.color.OrangeOrangeDark
import dev.xinto.imetheme.ui.theme.color.OrangeOrangeDarkHighContrast
import dev.xinto.imetheme.ui.theme.color.OrangeOrangeDarkMediumContrast
import dev.xinto.imetheme.ui.theme.color.OrangeOrangeLight
import dev.xinto.imetheme.ui.theme.color.OrangeOrangeLightHighContrast
import dev.xinto.imetheme.ui.theme.color.OrangeOrangeLightMediumContrast
import dev.xinto.imetheme.ui.theme.color.SkyCyanDark
import dev.xinto.imetheme.ui.theme.color.SkyCyanDarkHighContrast
import dev.xinto.imetheme.ui.theme.color.SkyCyanDarkMediumContrast
import dev.xinto.imetheme.ui.theme.color.SkyCyanLight
import dev.xinto.imetheme.ui.theme.color.SkyCyanLightHighContrast
import dev.xinto.imetheme.ui.theme.color.SkyCyanLightMediumContrast

enum class AppTheme(val label: String) {
    Dynamic("Dynamic"),
    BlueberryBlue("Blue"),
    LemonYellow("Yellow"),
    LimeGreen("Green"),
    MothPurple("Purple"),
    OrangeOrange("Orange"),
    SkyCyan("Cyan");

    companion object {
        val available: List<AppTheme>
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                entries
            } else {
                entries.filterNot { it == Dynamic }
            }

        val default: AppTheme
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Dynamic
            } else {
                BlueberryBlue
            }
    }
}

enum class ThemeMode(val label: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

@Composable
fun ThemeMode.isDarkTheme(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

enum class ThemeContrast {
    Standard,
    Medium,
    High,
}

enum class ThemeContrastMode(val label: String) {
    System("System"),
    Standard("Standard"),
    Medium("Medium"),
    High("High"),
}

@Composable
fun ThemeContrastMode.resolve(): ThemeContrast = when (this) {
    ThemeContrastMode.System -> systemThemeContrast()
    ThemeContrastMode.Standard -> ThemeContrast.Standard
    ThemeContrastMode.Medium -> ThemeContrast.Medium
    ThemeContrastMode.High -> ThemeContrast.High
}

@Composable
fun systemThemeContrast(): ThemeContrast {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        return ThemeContrast.Standard
    }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) {
        val contrast = context.getSystemService<UiModeManager>()?.contrast ?: 0f
        when {
            contrast >= 0.67f -> ThemeContrast.High
            contrast >= 0.34f -> ThemeContrast.Medium
            else -> ThemeContrast.Standard
        }
    }
}

fun AppTheme.toColorScheme(
    darkTheme: Boolean,
    contrast: ThemeContrast,
    context: Context,
): ColorScheme {
    if (this == AppTheme.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    return when (this) {
        AppTheme.Dynamic,
        AppTheme.BlueberryBlue -> when {
            darkTheme && contrast == ThemeContrast.High -> DarkBlueberryBlueHighContrast
            darkTheme && contrast == ThemeContrast.Medium -> DarkBlueberryBlueMediumContrast
            darkTheme -> BlueberryBlueDark
            contrast == ThemeContrast.High -> BlueberryBlueLightHighContrast
            contrast == ThemeContrast.Medium -> BlueberryBlueLightMediumContrast
            else -> BlueberryBlueLight
        }

        AppTheme.LemonYellow -> when {
            darkTheme && contrast == ThemeContrast.High -> LemonYellowDarkHighContrast
            darkTheme && contrast == ThemeContrast.Medium -> LemonYellowDarkMediumContrast
            darkTheme -> LemonYellowDark
            contrast == ThemeContrast.High -> LemonYellowLightHighContrast
            contrast == ThemeContrast.Medium -> LemonYellowLightMediumContrast
            else -> LemonYellowLight
        }

        AppTheme.LimeGreen -> when {
            darkTheme && contrast == ThemeContrast.High -> LimeGreenDarkHighContrast
            darkTheme && contrast == ThemeContrast.Medium -> LimeGreenDarkMediumContrast
            darkTheme -> LimeGreenDark
            contrast == ThemeContrast.High -> LimeGreenLightHighContrast
            contrast == ThemeContrast.Medium -> LimeGreenLightMediumContrast
            else -> LimeGreenLight
        }

        AppTheme.MothPurple -> when {
            darkTheme && contrast == ThemeContrast.High -> MothPurpleDarkHighContrast
            darkTheme && contrast == ThemeContrast.Medium -> MothPurpleDarkMediumContrast
            darkTheme -> MothPurpleDark
            contrast == ThemeContrast.High -> MothPurpleLightHighContrast
            contrast == ThemeContrast.Medium -> MothPurpleLightMediumContrast
            else -> MothPurpleLight
        }

        AppTheme.OrangeOrange -> when {
            darkTheme && contrast == ThemeContrast.High -> OrangeOrangeDarkHighContrast
            darkTheme && contrast == ThemeContrast.Medium -> OrangeOrangeDarkMediumContrast
            darkTheme -> OrangeOrangeDark
            contrast == ThemeContrast.High -> OrangeOrangeLightHighContrast
            contrast == ThemeContrast.Medium -> OrangeOrangeLightMediumContrast
            else -> OrangeOrangeLight
        }

        AppTheme.SkyCyan -> when {
            darkTheme && contrast == ThemeContrast.High -> SkyCyanDarkHighContrast
            darkTheme && contrast == ThemeContrast.Medium -> SkyCyanDarkMediumContrast
            darkTheme -> SkyCyanDark
            contrast == ThemeContrast.High -> SkyCyanLightHighContrast
            contrast == ThemeContrast.Medium -> SkyCyanLightMediumContrast
            else -> SkyCyanLight
        }
    }
}

enum class CustomSpecType(val label: String) {
    Spring("Spring"),
    Tween("Tween"),
    Snap("Snap"),
}

@Immutable
data class CubicBezier(
    val a: Float,
    val b: Float,
    val c: Float,
    val d: Float,
) {
    fun toEasing(): Easing =
        if (a == 0f && b == 0f && c == 1f && d == 1f) {
            LinearEasing
        } else {
            CubicBezierEasing(a, b, c, d)
        }
}

enum class CustomEasing(val label: String, val bezier: CubicBezier) {
    FastOutSlowIn("FastOutSlowIn", CubicBezier(0.4f, 0.0f, 0.2f, 1.0f)),
    LinearOutSlowIn("LinearOutSlowIn", CubicBezier(0.0f, 0.0f, 0.2f, 1.0f)),
    FastOutLinearIn("FastOutLinearIn", CubicBezier(0.4f, 0.0f, 1.0f, 1.0f)),
    Linear("Linear", CubicBezier(0.0f, 0.0f, 1.0f, 1.0f)),
    EaseInOut("EaseInOut", CubicBezier(0.42f, 0.0f, 0.58f, 1.0f)),
    EaseOut("EaseOut", CubicBezier(0.0f, 0.0f, 0.58f, 1.0f));

    val easing: Easing
        get() = bezier.toEasing()
}

@Immutable
data class CustomTransitionSpec(
    val type: CustomSpecType = CustomSpecType.Spring,
    val dampingRatio: Float = 1.0f,
    val stiffness: Float = 1600f,
    val durationMillis: Int = 300,
    val delayMillis: Int = 0,
    val easing: CustomEasing = CustomEasing.FastOutSlowIn,
) {
    fun toAnimationSpec(): FiniteAnimationSpec<Color> = when (type) {
        CustomSpecType.Spring -> spring(
            dampingRatio = dampingRatio,
            stiffness = stiffness,
        )
        CustomSpecType.Tween -> tween(
            durationMillis = durationMillis,
            delayMillis = delayMillis,
            easing = easing.easing,
        )
        CustomSpecType.Snap -> snap(
            delayMillis = delayMillis,
        )
    }

    companion object {
        val Saver: Saver<CustomTransitionSpec, Any> = listSaver(
            save = {
                listOf(
                    it.type.ordinal,
                    it.dampingRatio,
                    it.stiffness,
                    it.durationMillis,
                    it.delayMillis,
                    it.easing.ordinal,
                )
            },
            restore = {
                CustomTransitionSpec(
                    type = CustomSpecType.entries[it[0] as Int],
                    dampingRatio = it[1] as Float,
                    stiffness = it[2] as Float,
                    durationMillis = it[3] as Int,
                    delayMillis = it[4] as Int,
                    easing = CustomEasing.entries[it[5] as Int],
                )
            },
        )
    }
}

enum class ThemeTransitionSpec(val label: String) {
    None("Off"),
    Fast("Fast"),
    Default("Default"),
    Slow("Slow"),
    Custom("Custom");

    fun toAnimationSpec(
        motionScheme: MotionScheme,
        customSpec: CustomTransitionSpec = CustomTransitionSpec(),
    ): FiniteAnimationSpec<Color>? = when (this) {
        None -> null
        Fast -> motionScheme.fastEffectsSpec()
        Default -> motionScheme.defaultEffectsSpec()
        Slow -> motionScheme.slowEffectsSpec()
        Custom -> customSpec.toAnimationSpec()
    }
}

@Composable
private fun ColorScheme.animate(animationSpec: FiniteAnimationSpec<Color>): ColorScheme {

    @Composable
    fun Color.animated(): Color = animateColorAsState(
        targetValue = this,
        animationSpec = animationSpec,
    ).value

    return ColorScheme(
        primary = primary.animated(),
        onPrimary = onPrimary.animated(),
        primaryContainer = primaryContainer.animated(),
        onPrimaryContainer = onPrimaryContainer.animated(),
        inversePrimary = inversePrimary.animated(),
        secondary = secondary.animated(),
        onSecondary = onSecondary.animated(),
        secondaryContainer = secondaryContainer.animated(),
        onSecondaryContainer = onSecondaryContainer.animated(),
        tertiary = tertiary.animated(),
        onTertiary = onTertiary.animated(),
        tertiaryContainer = tertiaryContainer.animated(),
        onTertiaryContainer = onTertiaryContainer.animated(),
        background = background.animated(),
        onBackground = onBackground.animated(),
        surface = surface.animated(),
        onSurface = onSurface.animated(),
        surfaceVariant = surfaceVariant.animated(),
        onSurfaceVariant = onSurfaceVariant.animated(),
        surfaceTint = surfaceTint.animated(),
        inverseSurface = inverseSurface.animated(),
        inverseOnSurface = inverseOnSurface.animated(),
        error = error.animated(),
        onError = onError.animated(),
        errorContainer = errorContainer.animated(),
        onErrorContainer = onErrorContainer.animated(),
        outline = outline.animated(),
        outlineVariant = outlineVariant.animated(),
        scrim = scrim.animated(),
        surfaceBright = surfaceBright.animated(),
        surfaceDim = surfaceDim.animated(),
        surfaceContainer = surfaceContainer.animated(),
        surfaceContainerHigh = surfaceContainerHigh.animated(),
        surfaceContainerHighest = surfaceContainerHighest.animated(),
        surfaceContainerLow = surfaceContainerLow.animated(),
        surfaceContainerLowest = surfaceContainerLowest.animated(),
        primaryFixed = primaryFixed.animated(),
        primaryFixedDim = primaryFixedDim.animated(),
        onPrimaryFixed = onPrimaryFixed.animated(),
        onPrimaryFixedVariant = onPrimaryFixedVariant.animated(),
        secondaryFixed = secondaryFixed.animated(),
        secondaryFixedDim = secondaryFixedDim.animated(),
        onSecondaryFixed = onSecondaryFixed.animated(),
        onSecondaryFixedVariant = onSecondaryFixedVariant.animated(),
        tertiaryFixed = tertiaryFixed.animated(),
        tertiaryFixedDim = tertiaryFixedDim.animated(),
        onTertiaryFixed = onTertiaryFixed.animated(),
        onTertiaryFixedVariant = onTertiaryFixedVariant.animated(),
    )
}

@Composable
fun IMEThemeTestTheme(
    theme: AppTheme = AppTheme.default,
    darkTheme: Boolean = isSystemInDarkTheme(),
    contrast: ThemeContrast = systemThemeContrast(),
    motionScheme: MotionScheme = MotionScheme.standard(),
    transitionSpec: ThemeTransitionSpec = ThemeTransitionSpec.None,
    customTransitionSpec: CustomTransitionSpec = CustomTransitionSpec(),
    fontFamily: FontFamily? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val targetColorScheme = remember(theme, darkTheme, contrast, context, configuration) {
        theme.toColorScheme(
            darkTheme = darkTheme,
            contrast = contrast,
            context = context,
        )
    }
    val animationSpec = remember(transitionSpec, motionScheme, customTransitionSpec) {
        transitionSpec.toAnimationSpec(
            motionScheme = motionScheme,
            customSpec = customTransitionSpec,
        )
    }
    val colorScheme = if (animationSpec != null) {
        targetColorScheme.animate(animationSpec)
    } else {
        targetColorScheme
    }
    val typography = remember(fontFamily) {
        if (fontFamily != null) {
            Typography(fontFamily = fontFamily)
        } else {
            DefaultAppTypography
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        motionScheme = motionScheme,
        typography = typography,
        content = content,
    )
}
