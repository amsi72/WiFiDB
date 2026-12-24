package com.amsi72.wifidb.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val LocalWifiLockColor = staticCompositionLocalOf { Color(0xFFFFC107) }

enum class WifiThemePreset(
    val label: String,
    val dotHex: Long,
    val backgroundHex: Long,
    val surfaceHex: Long,
    val accentHex: Long,
    val lockHex: Long,
    val isDark: Boolean
) {
    SATURNO_ORBITA(
        label = "Saturno Órbita",
        dotHex = 0xFF607D8B,
        backgroundHex = 0xFF0D1626,
        surfaceHex = 0xFF182438,
        accentHex = 0xFF64B5F6,
        lockHex = 0xFFFFC107,
        isDark = true
    ),
    GRAFITE(
        label = "Grafite",
        dotHex = 0xFF2979FF,
        backgroundHex = 0xFF12151C,
        surfaceHex = 0xFF1D222D,
        accentHex = 0xFF448AFF,
        lockHex = 0xFF448AFF,
        isDark = true
    ),
    AMOLED(
        label = "AMOLED",
        dotHex = 0xFF00E676,
        backgroundHex = 0xFF000000,
        surfaceHex = 0xFF121212,
        accentHex = 0xFF00B8D4,
        lockHex = 0xFFFFC107,
        isDark = true
    ),
    CLARO(
        label = "Claro",
        dotHex = 0xFF1565C0,
        backgroundHex = 0xFFF5F7FB,
        surfaceHex = 0xFFFFFFFF,
        accentHex = 0xFF1565C0,
        lockHex = 0xFF1565C0,
        isDark = false
    );

    companion object {
        fun fromName(name: String?): WifiThemePreset =
            entries.firstOrNull { it.name == name } ?: SATURNO_ORBITA
    }
}

data class WifiThemeConfig(
    val preset: WifiThemePreset = WifiThemePreset.CLARO,
    val backgroundHex: Long = preset.backgroundHex,
    val surfaceHex: Long = preset.surfaceHex,
    val accentHex: Long = preset.accentHex,
    val lockHex: Long = preset.lockHex
) {
    val isDark: Boolean
        get() = Color(backgroundHex).luminance() < 0.45f

    val lockColor: Color
        get() = Color(lockHex)

    companion object {
        fun fromPreset(preset: WifiThemePreset): WifiThemeConfig = WifiThemeConfig(
            preset = preset,
            backgroundHex = preset.backgroundHex,
            surfaceHex = preset.surfaceHex,
            accentHex = preset.accentHex,
            lockHex = preset.lockHex
        )

        val backgroundSwatches = listOf(
            0xFF000000, 0xFF0D1626, 0xFF12151C, 0xFF0F241D,
            0xFF1F162B, 0xFF231B16, 0xFFF5F7FB, 0xFFFFFFFF
        )

        val surfaceSwatches = listOf(
            0xFF121212, 0xFF182438, 0xFF1D222D, 0xFF14332A,
            0xFF2A1E3D, 0xFF2E231D, 0xFFEBF0F7, 0xFFFFFFFF
        )

        val accentSwatches = listOf(
            0xFF2979FF, 0xFF00ACC1, 0xFF00C853, 0xFFFFAB00,
            0xFFFF6D00, 0xFFFF1744, 0xFF7C4DFF, 0xFF64B5F6
        )

        val lockSwatches = listOf(
            0xFF1565C0, 0xFF00897B, 0xFF00C853, 0xFFFFC107,
            0xFFE53935, 0xFFE91E63, 0xFF7C4DFF, 0xFF37474F
        )
    }
}

private fun blendColor(base: Color, overlay: Color, factor: Float): Color {
    return Color(
        red = base.red + (overlay.red - base.red) * factor,
        green = base.green + (overlay.green - base.green) * factor,
        blue = base.blue + (overlay.blue - base.blue) * factor,
        alpha = 1f
    )
}

@Composable
fun WiFiDBTheme(
    config: WifiThemeConfig,
    content: @Composable () -> Unit
) {
    val bg = Color(config.backgroundHex)
    val surface = Color(config.surfaceHex)
    val primary = Color(config.accentHex)
    val dark = config.isDark

    val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF0D1626) else Color.White
    val scheme = if (dark) {
        val surfaceVariant = blendColor(surface, Color.White, 0.08f)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = blendColor(bg, primary, 0.25f),
            onPrimaryContainer = Color(0xFFEBF4FF),
            secondary = primary,
            onSecondary = onPrimary,
            background = bg,
            onBackground = Color(0xFFEDF2F7),
            surface = surface,
            onSurface = Color(0xFFEDF2F7),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFFA9B7C9),
            outline = blendColor(surface, primary, 0.35f),
            error = Color(0xFFEF5350)
        )
    } else {
        val surfaceVariant = blendColor(surface, Color(0xFF0F294A), 0.06f)
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = blendColor(Color.White, primary, 0.16f),
            onPrimaryContainer = Color(0xFF001C3B),
            secondary = primary,
            onSecondary = onPrimary,
            background = bg,
            onBackground = Color(0xFF131B26),
            surface = surface,
            onSurface = Color(0xFF131B26),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFF4B586B),
            outline = blendColor(Color.White, Color(0xFF4B586B), 0.45f),
            error = Color(0xFFC62828)
        )
    }

    CompositionLocalProvider(LocalWifiLockColor provides config.lockColor) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
