package dev.xinto.imetheme

import android.graphics.Color.argb
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.xinto.imetheme.ime.PropagateImeTheme
import dev.xinto.imetheme.ui.theme.AppTheme
import dev.xinto.imetheme.ui.theme.CaveatFontFamily
import dev.xinto.imetheme.ui.theme.CustomEasing
import dev.xinto.imetheme.ui.theme.CustomSpecType
import dev.xinto.imetheme.ui.theme.CustomTransitionSpec
import dev.xinto.imetheme.ui.theme.IMEThemeTestTheme
import dev.xinto.imetheme.ui.theme.JetBrainsMonoFontFamily
import dev.xinto.imetheme.ui.theme.ThemeContrast
import dev.xinto.imetheme.ui.theme.ThemeContrastMode
import dev.xinto.imetheme.ui.theme.ThemeMode
import dev.xinto.imetheme.ui.theme.ThemeTransitionSpec
import dev.xinto.imetheme.ui.theme.isDarkTheme
import dev.xinto.imetheme.ui.theme.resolve
import dev.xinto.imetheme.ui.theme.toColorScheme
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class FontOption(open val label: String) {
    data object System : FontOption("System")
    data object Serif : FontOption("Serif")
    data object Monospace : FontOption("Monospace")
    data object JetBrainsMono : FontOption("JetBrains Mono")
    data object Caveat : FontOption("Caveat")

    data class Custom(
        override val label: String,
        val file: File,
    ) : FontOption(label)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var selectedTheme by rememberSaveable { mutableStateOf(AppTheme.default) }
            var selectedThemeMode by rememberSaveable { mutableStateOf(ThemeMode.System) }
            var selectedContrastMode by rememberSaveable { mutableStateOf(ThemeContrastMode.System) }
            var selectedTransitionSpec by rememberSaveable { mutableStateOf(ThemeTransitionSpec.Default) }
            var customTransitionSpec by rememberSaveable(stateSaver = CustomTransitionSpec.Saver) {
                mutableStateOf(CustomTransitionSpec())
            }
            var selectedFont by remember { mutableStateOf<FontOption>(FontOption.System) }
            var customFonts by remember { mutableStateOf<List<FontOption.Custom>>(emptyList()) }
            val scope = rememberCoroutineScope()
            val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) {
                    scope.launch {
                        val picked = copyFontFromUri(uri)
                        if (picked != null) {
                            if (customFonts.none { it.file == picked.file }) {
                                customFonts = customFonts + picked
                            }
                            selectedFont = picked
                        }
                    }
                }
            }

            val isDarkTheme = selectedThemeMode.isDarkTheme()
            val contrast = selectedContrastMode.resolve()
            val fontFamily = remember(selectedFont) {
                when (val font = selectedFont) {
                    FontOption.System -> null
                    FontOption.Serif -> FontFamily.Serif
                    FontOption.Monospace -> FontFamily.Monospace
                    FontOption.JetBrainsMono -> JetBrainsMonoFontFamily
                    FontOption.Caveat -> CaveatFontFamily
                    is FontOption.Custom -> FontFamily(Font(font.file))
                }
            }

            SideEffect(isDarkTheme) {
                val systemBarStyle = SystemBarStyle.auto(
                    lightScrim = AndroidColor.TRANSPARENT,
                    darkScrim = AndroidColor.TRANSPARENT
                ) { isDarkTheme }

                val navigationBarStyle = SystemBarStyle.auto(
                    lightScrim = argb(0xe6, 0xFF, 0xFF, 0xFF),
                    darkScrim = argb(0x80, 0x1b, 0x1b, 0x1b),
                ) { isDarkTheme }

                enableEdgeToEdge(systemBarStyle, navigationBarStyle)
            }

            IMEThemeTestTheme(
                theme = selectedTheme,
                darkTheme = isDarkTheme,
                contrast = contrast,
                transitionSpec = selectedTransitionSpec,
                customTransitionSpec = customTransitionSpec,
                fontFamily = fontFamily,
            ) {
                PropagateImeTheme(isDark = isDarkTheme) {
                    MainScreen(
                        modifier = Modifier.fillMaxSize(),
                        selectedTheme = selectedTheme,
                        onSelectTheme = { selectedTheme = it },
                        selectedThemeMode = selectedThemeMode,
                        onSelectThemeMode = { selectedThemeMode = it },
                        selectedContrastMode = selectedContrastMode,
                        onSelectContrastMode = { selectedContrastMode = it },
                        selectedFont = selectedFont,
                        customFonts = customFonts,
                        onSelectFont = { selectedFont = it },
                        onPickFont = {
                            fontPicker.launch(
                                arrayOf(
                                    "font/ttf",
                                    "font/otf",
                                    "application/x-font-ttf",
                                    "application/x-font-otf",
                                    "application/octet-stream",
                                ),
                            )
                        },
                        selectedTransitionSpec = selectedTransitionSpec,
                        onSelectTransitionSpec = { selectedTransitionSpec = it },
                        customTransitionSpec = customTransitionSpec,
                        onUpdateCustomTransitionSpec = { customTransitionSpec = it },
                        isDarkTheme = isDarkTheme,
                        contrast = contrast,
                    )
                }
            }
        }
    }

    private suspend fun copyFontFromUri(uri: Uri): FontOption.Custom? {
        return withContext(Dispatchers.IO) {
            val cursor = contentResolver.query(
                /* uri = */ uri,
                /* projection = */ arrayOf(OpenableColumns.DISPLAY_NAME),
                /* selection = */ null,
                /* selectionArgs = */ null,
                /* sortOrder = */ null
            )
            val displayName = cursor?.use { cursor ->
                if (!cursor.moveToFirst())
                    return@use null

                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    cursor.getString(index)
                } else {
                    null
                }
            }?.substringBeforeLast('.') ?: "Custom"

            val input = contentResolver.openInputStream(uri)
                ?: return@withContext null

            val dir = File(cacheDir, "picked_fonts").apply {
                mkdirs()
            }
            val file = File(dir, "${displayName}_${uri.toString().hashCode()}.font")
            try {
                input.use { src ->
                    file.outputStream().use { dst ->
                        src.copyTo(dst)
                    }
                }
                FontOption.Custom(label = displayName, file = file)
            } catch (_: IOException) {
                file.delete()
                null
            }
        }
    }
}

@Composable
private fun MainScreen(
    modifier: Modifier = Modifier,
    selectedTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit,
    selectedThemeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    selectedContrastMode: ThemeContrastMode,
    onSelectContrastMode: (ThemeContrastMode) -> Unit,
    selectedFont: FontOption,
    customFonts: List<FontOption.Custom>,
    onSelectFont: (FontOption) -> Unit,
    onPickFont: () -> Unit,
    selectedTransitionSpec: ThemeTransitionSpec,
    onSelectTransitionSpec: (ThemeTransitionSpec) -> Unit,
    customTransitionSpec: CustomTransitionSpec,
    onUpdateCustomTransitionSpec: (CustomTransitionSpec) -> Unit,
    isDarkTheme: Boolean,
    contrast: ThemeContrast,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mode",
                    style = MaterialTheme.typography.titleSmall,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size,
                            ),
                            onClick = { onSelectThemeMode(mode) },
                            selected = mode == selectedThemeMode,
                            label = { Text(mode.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    AppTheme.available.forEach { theme ->
                        val swatchColor = remember(
                            theme,
                            isDarkTheme,
                            contrast,
                            context,
                            configuration,
                        ) {
                            theme.toColorScheme(
                                darkTheme = isDarkTheme,
                                contrast = contrast,
                                context = context,
                            ).primary
                        }
                        FilterChip(
                            selected = theme == selectedTheme,
                            onClick = { onSelectTheme(theme) },
                            label = { Text(theme.label) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape,
                                        ),
                                )
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Contrast",
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    ThemeContrastMode.entries.forEach { contrastMode ->
                        FilterChip(
                            selected = contrastMode == selectedContrastMode,
                            onClick = { onSelectContrastMode(contrastMode) },
                            enabled = selectedTheme != AppTheme.Dynamic,
                            label = { Text(contrastMode.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Font",
                    style = MaterialTheme.typography.titleSmall,
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Built-in",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        listOf(
                            FontOption.System,
                            FontOption.Serif,
                            FontOption.Monospace,
                        ).forEach { font ->
                            FilterChip(
                                selected = selectedFont == font,
                                onClick = { onSelectFont(font) },
                                label = { Text(font.label) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Bundled",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        listOf(
                            FontOption.JetBrainsMono,
                            FontOption.Caveat,
                        ).forEach { font ->
                            FilterChip(
                                selected = selectedFont == font,
                                onClick = { onSelectFont(font) },
                                label = { Text(font.label) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "File",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        customFonts.forEach { font ->
                            FilterChip(
                                selected = selectedFont == font,
                                onClick = { onSelectFont(font) },
                                label = { Text(font.label) },
                            )
                        }
                        AssistChip(
                            onClick = onPickFont,
                            label = { Text("Pick .ttf/.otf") },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Transition",
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    ThemeTransitionSpec.entries.forEach { spec ->
                        FilterChip(
                            selected = spec == selectedTransitionSpec,
                            onClick = { onSelectTransitionSpec(spec) },
                            label = { Text(spec.label) },
                        )
                    }
                }
                AnimatedVisibility(visible = selectedTransitionSpec == ThemeTransitionSpec.Custom) {
                    CustomSpecControls(
                        modifier = Modifier.fillMaxWidth(),
                        spec = customTransitionSpec,
                        onUpdate = onUpdateCustomTransitionSpec,
                    )
                }
            }

            OutlinedTextField(
                state = rememberTextFieldState(),
                label = { Text("Tap here to test") },
                modifier = Modifier
                    .widthIn(max = 488.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CustomSpecControls(
    modifier: Modifier = Modifier,
    spec: CustomTransitionSpec,
    onUpdate: (CustomTransitionSpec) -> Unit,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CustomSpecType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = CustomSpecType.entries.size,
                        ),
                        onClick = { onUpdate(spec.copy(type = type)) },
                        selected = spec.type == type,
                        label = { Text(type.label) },
                    )
                }
            }

            when (spec.type) {
                CustomSpecType.Spring -> {
                    LabeledSlider(
                        label = "Damping ratio",
                        valueText = String.format(Locale.US, "%.2f", spec.dampingRatio),
                        value = spec.dampingRatio,
                        valueRange = 0.2f..1.5f,
                        onValueChange = { onUpdate(spec.copy(dampingRatio = it)) },
                    )
                    LabeledSlider(
                        label = "Stiffness",
                        valueText = "${spec.stiffness.roundToInt()}",
                        value = spec.stiffness,
                        valueRange = 50f..10000f,
                        onValueChange = {
                            onUpdate(spec.copy(stiffness = (it / 50f).roundToInt() * 50f))
                        },
                    )
                }

                CustomSpecType.Tween -> {
                    LabeledSlider(
                        label = "Duration",
                        valueText = "${spec.durationMillis} ms",
                        value = spec.durationMillis.toFloat(),
                        valueRange = 50f..2000f,
                        onValueChange = {
                            onUpdate(spec.copy(durationMillis = (it / 50f).roundToInt() * 50))
                        },
                    )
                    LabeledSlider(
                        label = "Delay",
                        valueText = "${spec.delayMillis} ms",
                        value = spec.delayMillis.toFloat(),
                        valueRange = 0f..500f,
                        onValueChange = {
                            onUpdate(spec.copy(delayMillis = (it / 25f).roundToInt() * 25))
                        },
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Easing",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            CustomEasing.entries.forEach { easing ->
                                FilterChip(
                                    selected = spec.easing == easing,
                                    onClick = { onUpdate(spec.copy(easing = easing)) },
                                    label = { Text(easing.label) },
                                )
                            }
                        }
                    }
                }

                CustomSpecType.Snap -> {
                    LabeledSlider(
                        label = "Delay",
                        valueText = "${spec.delayMillis} ms",
                        value = spec.delayMillis.toFloat(),
                        valueRange = 0f..500f,
                        onValueChange = {
                            onUpdate(spec.copy(delayMillis = (it / 25f).roundToInt() * 25))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    modifier: Modifier = Modifier,
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val sliderState = remember(valueRange) {
            SliderState(value = value, trackRange = valueRange)
        }
        sliderState.value = value
        Slider(
            state = sliderState,
            onValueChange = onValueChange,
        )
    }
}

@Preview(showBackground = true, name = "Light")
@Composable
private fun MainScreenLightPreview() {
    IMEThemeTestTheme(
        theme = AppTheme.BlueberryBlue,
        darkTheme = false,
    ) {
        MainScreen(
            selectedTheme = AppTheme.BlueberryBlue,
            onSelectTheme = {},
            selectedThemeMode = ThemeMode.Light,
            onSelectThemeMode = {},
            selectedContrastMode = ThemeContrastMode.System,
            onSelectContrastMode = {},
            selectedFont = FontOption.System,
            customFonts = emptyList(),
            onSelectFont = {},
            onPickFont = {},
            selectedTransitionSpec = ThemeTransitionSpec.Default,
            onSelectTransitionSpec = {},
            customTransitionSpec = CustomTransitionSpec(),
            onUpdateCustomTransitionSpec = {},
            isDarkTheme = false,
            contrast = ThemeContrast.Standard,
        )
    }
}

@Preview(showBackground = true, name = "Dark")
@Composable
private fun MainScreenDarkPreview() {
    IMEThemeTestTheme(
        theme = AppTheme.BlueberryBlue,
        darkTheme = true,
    ) {
        MainScreen(
            selectedTheme = AppTheme.BlueberryBlue,
            onSelectTheme = {},
            selectedThemeMode = ThemeMode.Dark,
            onSelectThemeMode = {},
            selectedContrastMode = ThemeContrastMode.System,
            onSelectContrastMode = {},
            selectedFont = FontOption.System,
            customFonts = emptyList(),
            onSelectFont = {},
            onPickFont = {},
            selectedTransitionSpec = ThemeTransitionSpec.Custom,
            onSelectTransitionSpec = {},
            customTransitionSpec = CustomTransitionSpec(),
            onUpdateCustomTransitionSpec = {},
            isDarkTheme = true,
            contrast = ThemeContrast.Standard,
        )
    }
}
