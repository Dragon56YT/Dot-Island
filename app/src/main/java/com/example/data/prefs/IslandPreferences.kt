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

enum class NotificationSuppressionMode(val label: String, val description: String) {
    HEADS_UP_ONLY(
        "Solo Isla (Emergentes)",
        "Intercepta avisos emergentes con el móvil desbloqueado para que no salten a la vez que Dot Island; mantiene llamadas, GPS y música intactos",
    ),
    ALL_STANDARD(
        "Solo Isla (Todas)",
        "Intercepta todas las notificaciones estándar descartables en pantalla desbloqueada y las guarda en el historial de la isla",
    ),
    OFF(
        "Sistema + Isla",
        "Mantiene las notificaciones nativas de Android además de mostrar Dot Island",
    ),
}

enum class AppNotificationRule(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    FOLLOW_GLOBAL(
        "Regla global",
        "Global",
        "Aplica el modo de Solo Isla configurado en Reglas",
    ),
    ISLAND_ONLY(
        "Solo Isla (Ocultar banner)",
        "Solo Isla",
        "Oculta siempre el aviso nativo del sistema y muéstralo únicamente en Dot Island",
    ),
    SYSTEM_AND_ISLAND(
        "Sistema + Isla",
        "Sis+Isla",
        "Mantiene el banner nativo de Android además de mostrarlo en la isla",
    ),
    BLOCKED(
        "Silenciada",
        "Silencio",
        "No mostrar notificaciones de esta aplicación en Dot Island",
    ),
}

enum class QueueBehaviorMode(
    val label: String,
    val description: String,
) {
    LATEST_FIRST(
        "Siempre lo más reciente",
        "Llamadas siempre protegidas arriba; cada nuevo aviso o estado toma el primer plano al instante",
    ),
    PIN_PERSISTENT(
        "Fijar Música / Navegación",
        "Mantiene Música o GPS fijados en la isla principal salvo llamadas entrantes o eventos manuales",
    ),
    CUSTOM_FALLBACK(
        "Orden personalizado",
        "Usa tu orden estricto de categorías para mostrar y alternar entre eventos",
    ),
}

enum class EdgeSwipeControlMode(
    val label: String,
    val description: String,
) {
    OFF(
        "Desactivado",
        "Los deslizamientos verticales solo expanden o contraen la isla",
    ),
    VOLUME_ONLY(
        "Solo Volumen",
        "Desliza verticalmente en los bordes laterales de la isla para subir o bajar el volumen multimedia",
    ),
    VOL_LEFT_BRIGHT_RIGHT(
        "Volumen (Izq) • Brillo (Der)",
        "Borde izquierdo ajusta volumen multimedia; borde derecho ajusta el brillo de pantalla",
    ),
}

object StandbyShortcutCatalog {
    const val TOOL_CAMERA = "tool:camera"
    const val TOOL_TIMER = "tool:timer"
    const val TOOL_RECORDER = "tool:recorder"
    const val TOOL_FLASHLIGHT = "tool:flashlight"
    const val TOOL_SETTINGS = "tool:settings"

    val DEFAULT_SHORTCUTS: List<String> = listOf(
        TOOL_CAMERA,
        TOOL_TIMER,
        TOOL_RECORDER,
        TOOL_FLASHLIGHT,
    )

    val DEFAULT_QUICK_REPLIES: List<String> = listOf(
        "Voy de camino",
        "Te llamo luego",
        "Ok, recibido",
    )

    fun labelFor(id: String): String = when (id) {
        TOOL_CAMERA -> "Cámara"
        TOOL_TIMER -> "Timer 5m"
        TOOL_RECORDER -> "Grabar"
        TOOL_FLASHLIGHT -> "Linterna"
        TOOL_SETTINGS -> "Ajustes"
        else -> id.removePrefix("app:").substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}

data class IslandPreferences(
    val islandEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val overlayRenderMode: OverlayRenderMode = OverlayRenderMode.AUTO_HYBRID,

    // Apariencia y Pulido UI/UX
    val compactWidthDp: Float = 136f,
    val compactHeightDp: Float = 36f,
    val verticalOffsetDp: Float = 0f,
    val horizontalOffsetDp: Float = 0f,
    val cornerRadiusDp: Float = 24f,
    val transparencyAlpha: Float = 0.94f,
    val accentColorId: String = "nothing_red",
    val showCameraCutoutHole: Boolean = true,
    val expandBelowCamera: Boolean = true,
    val enableSplitPill: Boolean = true,
    val enableAlbumArtTinting: Boolean = true,
    val enableMarqueeText: Boolean = true,

    // Animaciones
    val animationProfile: AnimationProfile = AnimationProfile.ULTRA,
    val animationSpeed: Float = 1.0f,
    val animationIntensity: Float = 1.0f,
    val enableDotMatrixEffects: Boolean = true,
    val enableMicroInteractions: Boolean = true,
    val enableHaptics: Boolean = true,
    val enableBounceFeedback: Boolean = true,

    // Comportamiento y Funcionalidades v0.2
    val autoExpandOnEvent: Boolean = true,
    val notificationDurationSec: Int = 5,
    val autoCollapseSec: Int = 6,
    val tapAction: IslandTapAction = IslandTapAction.EXPAND_INTERACTIVE,
    val longPressAction: IslandLongPressAction = IslandLongPressAction.OPEN_FULL_PANEL,
    val multiEventMode: MultiEventMode = MultiEventMode.SHOW_COUNT_BADGE,
    val queueBehaviorMode: QueueBehaviorMode = QueueBehaviorMode.LATEST_FIRST,
    val notificationSuppressionMode: NotificationSuppressionMode = NotificationSuppressionMode.HEADS_UP_ONLY,
    val hideInLandscapeFullscreen: Boolean = true,
    val hideWhenIdle: Boolean = false,
    val privacyMaskNotifications: Boolean = false,
    val privacyMaskOnLockscreen: Boolean = true,
    val hideOnLockscreen: Boolean = false,
    val showSystemModeAlerts: Boolean = true,
    val priorityOrder: List<IslandEventCategory> = IslandEventCategory.DEFAULT_PRIORITY,

    // Nuevas funciones v0.2
    val enableQuickReplies: Boolean = true,
    val quickReplyPresets: List<String> = StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES,
    val edgeSwipeControl: EdgeSwipeControlMode = EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT,
    val standbyShortcuts: List<String> = StandbyShortcutCatalog.DEFAULT_SHORTCUTS,
    val enableGlyphSync: Boolean = false,
    val enableNetworkSpeedMonitor: Boolean = true,

    // Filtro y reglas por aplicación
    val blockedNotificationPackages: Set<String> = emptySet(),
    val appNotificationRules: Map<String, AppNotificationRule> = emptyMap(),
) {
    fun notificationRuleFor(packageName: String): AppNotificationRule {
        appNotificationRules[packageName]?.let { return it }
        if (packageName in blockedNotificationPackages) return AppNotificationRule.BLOCKED
        return AppNotificationRule.FOLLOW_GLOBAL
    }
}
