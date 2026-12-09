package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.ui.i18n.AppLanguage

// Nothing OS 5.0 Core Palette
val NothingObsidian = Color(0xFF050505)
val NothingPitchBlack = Color(0xFF000000)
val NothingCharcoal = Color(0xFF171717)
val NothingSurfaceElevated = Color(0xFF1F1F1F)
val NothingSurfaceHigh = Color(0xFF262626)
val NothingBorder = Color(0xFF2D2D2D)
val NothingBorderSubtle = Color(0xFF1E1E1E)

val NothingWhite = Color(0xFFFFFFFF)
val NothingOffWhite = Color(0xFFEAEAEA)
val NothingGray = Color(0xFF777777)
val NothingGrayLight = Color(0xFFA3A3A3)
val NothingGrayDim = Color(0xFF4A4A4A)

// Accent Colors
val NothingRed = Color(0xFFE02020)
val NothingRedSoft = Color(0x33E02020)
val NothingSignalAmber = Color(0xFFF59E0B)
val NothingMatrixCyan = Color(0xFF22D3EE)
val NothingEmerald = Color(0xFF10B981)

enum class IslandAccentPreset(
    val id: String,
    val label: String,
    val color: Color,
) {
    NOTHING_RED("nothing_red", "Nothing Red", NothingRed),
    PURE_WHITE("pure_white", "Monochrome", NothingWhite),
    SIGNAL_AMBER("signal_amber", "Signal Amber", NothingSignalAmber),
    MATRIX_CYAN("matrix_cyan", "Matrix Cyan", NothingMatrixCyan),
    EMERALD_PULSE("emerald_pulse", "Emerald Pulse", NothingEmerald);

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            NOTHING_RED -> "Nothing Red"
            PURE_WHITE -> "Monocromo"
            SIGNAL_AMBER -> "Signal Ámbar"
            MATRIX_CYAN -> "Matrix Cyan"
            EMERALD_PULSE -> "Pulso Verde"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            NOTHING_RED -> "Nothing Red"
            PURE_WHITE -> "Monocromático"
            SIGNAL_AMBER -> "Signal Âmbar"
            MATRIX_CYAN -> "Matrix Ciano"
            EMERALD_PULSE -> "Pulso Esmeralda"
        }
        AppLanguage.FRENCH -> when (this) {
            NOTHING_RED -> "Nothing Red"
            PURE_WHITE -> "Monochrome"
            SIGNAL_AMBER -> "Signal Ambre"
            MATRIX_CYAN -> "Matrix Cyan"
            EMERALD_PULSE -> "Impulsion Émeraude"
        }
        AppLanguage.GERMAN -> when (this) {
            NOTHING_RED -> "Nothing Red"
            PURE_WHITE -> "Monochrom"
            SIGNAL_AMBER -> "Signal Bernstein"
            MATRIX_CYAN -> "Matrix Cyan"
            EMERALD_PULSE -> "Smaragd-Puls"
        }
        AppLanguage.ITALIAN -> when (this) {
            NOTHING_RED -> "Nothing Red"
            PURE_WHITE -> "Monocromo"
            SIGNAL_AMBER -> "Signal Ambra"
            MATRIX_CYAN -> "Matrix Ciano"
            EMERALD_PULSE -> "Impulso Smeraldo"
        }
    }

    companion object {
        fun fromId(id: String): IslandAccentPreset =
            entries.firstOrNull { it.id == id } ?: NOTHING_RED
    }
}
