package com.example.data.prefs

import com.example.domain.model.IslandEventCategory

enum class AnimationProfile(
    val label: String,
    val subtitle: String,
    val dampingRatio: Float,
    val stiffness: Float,
) {
    BALANCED(
        label = "Balanced",
        subtitle = "Respuesta rápida y precisa estilo Nothing OS",
        dampingRatio = 0.78f,
        stiffness = 460f,
    ),
    SMOOTH(
        label = "Smooth",
        subtitle = "Desplazamiento orgánico suave sin rebote marcado",
        dampingRatio = 0.88f,
        stiffness = 320f,
    ),
    ULTRA(
        label = "Ultra",
        subtitle = "Física elástica avanzada, halos dot-matrix y micro-pulsos",
        dampingRatio = 0.68f,
        stiffness = 390f,
    );
}

enum class IslandTapAction(val label: String) {
    EXPAND_INTERACTIVE("Expandir controles"),
    OPEN_FULL_PANEL("Abrir panel completo"),
    OPEN_SOURCE_APP("Abrir aplicación origen"),
}

enum class IslandLongPressAction(val label: String) {
    OPEN_FULL_PANEL("Abrir panel completo"),
    DISMISS_EVENT("Descartar evento actual"),
    OPEN_DOT_ISLAND_APP("Abrir ajustes de Dot Island"),
}

enum class MultiEventMode(val label: String, val description: String) {
    PRIORITY_STACK("Pila por prioridad", "Muestra siempre el evento de mayor rango y permite cambiar en el panel"),
    SHOW_COUNT_BADGE("Indicador múltiple", "Muestra el evento principal con insignia +N de eventos en espera"),
    CYCLE_CAROUSEL("Rotación contextual", "Alterna entre eventos secundarios al deslizar la cápsula"),
}

enum class OverlayRenderMode(val label: String, val description: String) {
    AUTO_HYBRID(
        "Híbrido inteligente",
        "Usa Accesibilidad encima de la barra si está activa; si no, superposición estándar",
    ),
    ACCESSIBILITY_TOP(
        "Sobre barra (Accesibilidad)",
        "Dibuja sobre los iconos del sistema y recibe toques directamente sobre la cámara",
    ),
    BELOW_STATUS_BAR(
        "Bajo barra (Sin Accesibilidad)",
        "Sitúa la cápsula justo debajo de la barra de estado para evitar que intercepte toques",
    ),
}

data class IslandPreferences(
    val islandEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val overlayRenderMode: OverlayRenderMode = OverlayRenderMode.AUTO_HYBRID,

    // Apariencia
    val compactWidthDp: Float = 136f,
    val compactHeightDp: Float = 36f,
    val verticalOffsetDp: Float = 0f,
    val horizontalOffsetDp: Float = 0f,
    val cornerRadiusDp: Float = 24f,
    val transparencyAlpha: Float = 0.94f,
    val accentColorId: String = "nothing_red",
    val showCameraCutoutHole: Boolean = true,

    // Animaciones
    val animationProfile: AnimationProfile = AnimationProfile.ULTRA,
    val animationSpeed: Float = 1.0f,
    val animationIntensity: Float = 1.0f,
    val enableDotMatrixEffects: Boolean = true,
    val enableMicroInteractions: Boolean = true,
    val enableHaptics: Boolean = true,

    // Comportamiento
    val autoExpandOnEvent: Boolean = true,
    val notificationDurationSec: Int = 5,
    val autoCollapseSec: Int = 6,
    val tapAction: IslandTapAction = IslandTapAction.EXPAND_INTERACTIVE,
    val longPressAction: IslandLongPressAction = IslandLongPressAction.OPEN_FULL_PANEL,
    val multiEventMode: MultiEventMode = MultiEventMode.SHOW_COUNT_BADGE,
    val hideInLandscapeFullscreen: Boolean = true,
    val hideWhenIdle: Boolean = false,
    val privacyMaskNotifications: Boolean = false,
    val showSystemModeAlerts: Boolean = true,
    val priorityOrder: List<IslandEventCategory> = IslandEventCategory.DEFAULT_PRIORITY,

    // Filtro de aplicaciones para notificaciones
    val blockedNotificationPackages: Set<String> = emptySet(),
)
