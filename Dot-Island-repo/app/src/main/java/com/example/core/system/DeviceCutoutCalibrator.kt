package com.example.core.system

import android.os.Build
import com.example.domain.model.CutoutTelemetry
import com.example.ui.i18n.AppLanguage

enum class NothingDevicePreset(
    val id: String,
    val displayName: String,
    val cameraPlacement: String,
    val defaultWidthDp: Float,
    val defaultHeightDp: Float,
    val defaultVerticalOffsetDp: Float,
    val defaultHorizontalOffsetDp: Float,
    val defaultCornerRadiusDp: Float,
    val showCutoutGap: Boolean,
    val modelMatchers: List<String>,
) {
    NOTHING_PHONE_3A(
        id = "phone_3a",
        displayName = "Nothing Phone (3a)",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 136f,
        defaultHeightDp = 36f,
        defaultVerticalOffsetDp = 0f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = listOf("A059", "PHONE (3A)", "TETRA", "24111"),
    ),
    NOTHING_PHONE_3A_PRO(
        id = "phone_3a_pro",
        displayName = "Nothing Phone (3a) Pro",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 138f,
        defaultHeightDp = 36f,
        defaultVerticalOffsetDp = 0f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = listOf("A059P", "PHONE (3A) PRO", "PHONE 3A PRO"),
    ),
    NOTHING_PHONE_2A(
        id = "phone_2a",
        displayName = "Nothing Phone (2a)",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 136f,
        defaultHeightDp = 36f,
        defaultVerticalOffsetDp = 1f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = listOf("A142", "PHONE (2A)", "PACMAN"),
    ),
    NOTHING_PHONE_2A_PLUS(
        id = "phone_2a_plus",
        displayName = "Nothing Phone (2a) Plus",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 136f,
        defaultHeightDp = 36f,
        defaultVerticalOffsetDp = 1f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = listOf("A142P", "PHONE (2A) PLUS", "PACMANPRO"),
    ),
    NOTHING_PHONE_2(
        id = "phone_2",
        displayName = "Nothing Phone (2)",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 138f,
        defaultHeightDp = 36f,
        defaultVerticalOffsetDp = 1f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = listOf("A065", "PHONE (2)", "PONG"),
    ),
    NOTHING_PHONE_1(
        id = "phone_1",
        displayName = "Nothing Phone (1)",
        cameraPlacement = "Top-Left Punch-Hole",
        defaultWidthDp = 134f,
        defaultHeightDp = 35f,
        defaultVerticalOffsetDp = 1f,
        defaultHorizontalOffsetDp = -36f,
        defaultCornerRadiusDp = 22f,
        showCutoutGap = true,
        modelMatchers = listOf("A063", "PHONE (1)", "SPACEWAR"),
    ),
    CMF_PHONE_1(
        id = "cmf_phone_1",
        displayName = "CMF Phone 1",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 136f,
        defaultHeightDp = 36f,
        defaultVerticalOffsetDp = 1f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = listOf("A015", "CMF", "TETRIS"),
    ),
    GOOGLE_PIXEL_9_8(
        id = "pixel_8_9",
        displayName = "Google Pixel 8 / 9",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 138f,
        defaultHeightDp = 37f,
        defaultVerticalOffsetDp = 1f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = listOf("PIXEL 8", "PIXEL 9", "SHIBA", "HUSKY", "TOKAY", "CAIMAN", "KOMODO"),
    ),
    SAMSUNG_GALAXY_S24_S25(
        id = "galaxy_s24_s25",
        displayName = "Galaxy S24 / S25",
        cameraPlacement = "Compact Center Punch-Hole",
        defaultWidthDp = 130f,
        defaultHeightDp = 34f,
        defaultVerticalOffsetDp = 0f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 22f,
        showCutoutGap = true,
        modelMatchers = listOf("SM-S92", "SM-S93", "GALAXY S24", "GALAXY S25"),
    ),
    ONEPLUS_12_13(
        id = "oneplus_12_13",
        displayName = "OnePlus 12 / 13",
        cameraPlacement = "Center Punch-Hole",
        defaultWidthDp = 134f,
        defaultHeightDp = 35f,
        defaultVerticalOffsetDp = 1f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 23f,
        showCutoutGap = true,
        modelMatchers = listOf("ONEPLUS", "CPH258", "CPH265", "PJZ110"),
    ),
    GENERIC_CENTER(
        id = "generic_center",
        displayName = "Standard Center Cutout",
        cameraPlacement = "Centered",
        defaultWidthDp = 136f,
        defaultHeightDp = 36f,
        defaultVerticalOffsetDp = 0f,
        defaultHorizontalOffsetDp = 0f,
        defaultCornerRadiusDp = 24f,
        showCutoutGap = true,
        modelMatchers = emptyList(),
    );

    fun localizedPlacement(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> cameraPlacement
        AppLanguage.SPANISH -> when (this) {
            NOTHING_PHONE_1 -> "Cámara sup. izquierda"
            SAMSUNG_GALAXY_S24_S25 -> "Recorte central compacto"
            GENERIC_CENTER -> "Centrada estándar"
            else -> "Cámara frontal centrada"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            NOTHING_PHONE_1 -> "Câmera sup. esquerda"
            SAMSUNG_GALAXY_S24_S25 -> "Recorte central compacto"
            GENERIC_CENTER -> "Centralizada padrão"
            else -> "Câmera frontal central"
        }
        AppLanguage.FRENCH -> when (this) {
            NOTHING_PHONE_1 -> "Caméra haut gauche"
            SAMSUNG_GALAXY_S24_S25 -> "Poinçon central compact"
            GENERIC_CENTER -> "Centrée standard"
            else -> "Caméra frontale centrée"
        }
        AppLanguage.GERMAN -> when (this) {
            NOTHING_PHONE_1 -> "Kamera oben links"
            SAMSUNG_GALAXY_S24_S25 -> "Kompakt-Lochkamera mittig"
            GENERIC_CENTER -> "Zentriert Standard"
            else -> "Zentrale Frontkamera"
        }
        AppLanguage.ITALIAN -> when (this) {
            NOTHING_PHONE_1 -> "Fotocamera sup. sinistra"
            SAMSUNG_GALAXY_S24_S25 -> "Foro centrale compatto"
            GENERIC_CENTER -> "Centrata standard"
            else -> "Fotocamera frontale centrale"
        }
    }

    companion object {
        fun fromId(id: String): NothingDevicePreset? =
            entries.firstOrNull { it.id == id }

        fun detectHardwareModel(
            model: String = Build.MODEL.orEmpty(),
            device: String = Build.DEVICE.orEmpty(),
            manufacturer: String = Build.MANUFACTURER.orEmpty(),
        ): NothingDevicePreset {
            val combined = "$manufacturer $model $device".uppercase()
            return entries
                .flatMap { preset -> preset.modelMatchers.map { matcher -> preset to matcher } }
                .filter { (_, matcher) -> combined.contains(matcher) }
                .maxByOrNull { (_, matcher) -> matcher.length }
                ?.first
                ?: NOTHING_PHONE_3A
        }
    }
}

data class CutoutCalibrationSuggestion(
    val preset: NothingDevicePreset,
    val compactWidthDp: Float,
    val compactHeightDp: Float,
    val verticalOffsetDp: Float,
    val horizontalOffsetDp: Float,
    val showCameraCutoutHole: Boolean,
    val measuredFromHardware: Boolean,
)

object DeviceCutoutCalibrator {

    fun suggestCalibration(
        cutout: CutoutTelemetry,
        requestedPresetId: String = "auto",
        model: String = Build.MODEL.orEmpty(),
        device: String = Build.DEVICE.orEmpty(),
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
    ): CutoutCalibrationSuggestion {
        val detectedPreset = NothingDevicePreset.fromId(requestedPresetId)
            ?: NothingDevicePreset.detectHardwareModel(model, device, manufacturer)

        if (!cutout.hasCutout || cutout.screenWidthPx <= 0 || cutout.density <= 0f || cutout.cutoutWidthPx <= 0) {
            return CutoutCalibrationSuggestion(
                preset = detectedPreset,
                compactWidthDp = detectedPreset.defaultWidthDp,
                compactHeightDp = detectedPreset.defaultHeightDp,
                verticalOffsetDp = detectedPreset.defaultVerticalOffsetDp,
                horizontalOffsetDp = detectedPreset.defaultHorizontalOffsetDp,
                showCameraCutoutHole = detectedPreset.showCutoutGap,
                measuredFromHardware = false,
            )
        }

        val density = cutout.density.coerceAtLeast(1f)
        val screenCenterX = cutout.screenWidthPx / 2f
        val cutoutCenterX = cutout.cutoutLeftPx + (cutout.cutoutWidthPx / 2f)
        val horizontalOffsetDp = ((cutoutCenterX - screenCenterX) / density).coerceIn(-60f, 60f)

        val cutoutWidthDp = cutout.cutoutWidthPx / density
        val cutoutHeightDp = cutout.cutoutHeightPx / density
        val safeWidthDp = (cutoutWidthDp + 106f).coerceIn(118f, 180f)
        val safeHeightDp = (cutoutHeightDp + 10f).coerceIn(32f, 44f)

        // Vertical offset aligns capsule center nicely with the physical lens band
        val cutoutCenterYDp = (cutout.cutoutTopPx + cutout.cutoutHeightPx / 2f) / density
        val baselineTopDp = 18f
        val verticalOffsetDp = (cutoutCenterYDp - baselineTopDp).coerceIn(-12f, 20f)

        return CutoutCalibrationSuggestion(
            preset = detectedPreset,
            compactWidthDp = kotlin.math.round(safeWidthDp),
            compactHeightDp = kotlin.math.round(safeHeightDp),
            verticalOffsetDp = (kotlin.math.round(verticalOffsetDp * 2f) / 2f),
            horizontalOffsetDp = (kotlin.math.round(horizontalOffsetDp * 2f) / 2f),
            showCameraCutoutHole = true,
            measuredFromHardware = true,
        )
    }
}
