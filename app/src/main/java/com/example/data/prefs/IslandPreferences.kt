package com.example.data.prefs

import com.example.domain.model.IslandEventCategory
import com.example.ui.i18n.AppLanguage

enum class AnimationProfile(
    val label: String,
    val subtitle: String,
    val dampingRatio: Float,
    val stiffness: Float,
) {
    BALANCED(
        label = "Balanced",
        subtitle = "Fast, crisp spring physics tuned for Nothing OS",
        dampingRatio = 0.78f,
        stiffness = 460f,
    ),
    SMOOTH(
        label = "Smooth",
        subtitle = "Gentle organic glide with minimal bounce",
        dampingRatio = 0.88f,
        stiffness = 320f,
    ),
    ULTRA(
        label = "Ultra",
        subtitle = "Expressive elastic springs, dot-matrix halos, and liquid drop",
        dampingRatio = 0.68f,
        stiffness = 390f,
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            BALANCED -> "Equilibrado"
            SMOOTH -> "Suave"
            ULTRA -> "Ultra"
        }
    }

    fun subtitle(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> subtitle
        AppLanguage.SPANISH -> when (this) {
            BALANCED -> "Respuesta rápida y precisa estilo Nothing OS"
            SMOOTH -> "Desplazamiento orgánico suave sin rebote marcado"
            ULTRA -> "Física elástica avanzada, halos dot-matrix y gota líquida"
        }
    }
}

enum class CapsuleDensity(
    val label: String,
    val scaleFactor: Float,
) {
    MINI("Mini", 0.86f),
    STANDARD("Standard", 1.0f),
    XL("XL", 1.15f);

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            MINI -> "Mini"
            STANDARD -> "Estándar"
            XL -> "XL"
        }
    }
}

enum class LandscapeBehavior(
    val label: String,
    val description: String,
) {
    HIDE(
        "Hide",
        "Automatically hides the capsule in landscape mode",
    ),
    MOVE_SIDE_CUTOUT(
        "Side Cutout",
        "Moves the island beside the left or right camera cutout",
    ),
    STAY_TOP(
        "Stay on Top",
        "Keeps the island centered at the top even in landscape",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            HIDE -> "Ocultar"
            MOVE_SIDE_CUTOUT -> "Junto a cámara"
            STAY_TOP -> "Mantener arriba"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            HIDE -> "Oculta la cápsula automáticamente al girar a horizontal"
            MOVE_SIDE_CUTOUT -> "Mueve la isla al lateral izquierdo/derecho junto al recorte de cámara"
            STAY_TOP -> "Mantiene la isla centrada en la parte superior también en horizontal"
        }
    }
}

enum class DismissSwipeBehavior(
    val label: String,
    val description: String,
) {
    DISMISS_BOTH(
        "Island + System",
        "Swiping away from the island also clears the Android notification",
    ),
    ISLAND_ONLY(
        "Island Only",
        "Dismisses the card inside Dot Island while keeping the system notification",
    ),
    SNOOZE_10M(
        "Snooze 10 min",
        "Snoozes the alert for 10 minutes so it returns later",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            DISMISS_BOTH -> "Isla + Sistema"
            ISLAND_ONLY -> "Solo Isla"
            SNOOZE_10M -> "Posponer 10 min"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            DISMISS_BOTH -> "Descartar desde la isla también limpia el aviso de Android"
            ISLAND_ONLY -> "Cierra la tarjeta en Dot Island manteniendo el aviso del sistema"
            SNOOZE_10M -> "Pospone el aviso 10 minutos para retomarlo más tarde"
        }
    }
}

enum class NothingThemePreset(
    val id: String,
    val label: String,
    val description: String,
    val accentColorId: String,
    val transparencyAlpha: Float,
    val cornerRadiusDp: Float,
    val density: CapsuleDensity,
    val showCameraCutoutHole: Boolean,
    val enableLiquidMetaball: Boolean,
) {
    NOTHING_PURE(
        id = "nothing_pure",
        label = "Phone (3a) Pure",
        description = "Pure OLED black, Nothing Red accent, and exact punch-hole cutout",
        accentColorId = "nothing_red",
        transparencyAlpha = 0.94f,
        cornerRadiusDp = 24f,
        density = CapsuleDensity.STANDARD,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    ),
    MONOCHROME_PAPER(
        id = "stealth",
        label = "Monochrome Paper",
        description = "Compact high-contrast monochrome minimalism",
        accentColorId = "pure_white",
        transparencyAlpha = 0.98f,
        cornerRadiusDp = 22f,
        density = CapsuleDensity.MINI,
        showCameraCutoutHole = false,
        enableLiquidMetaball = false,
    ),
    FROSTED_GLASS(
        id = "glass",
        label = "Frosted Glass",
        description = "Translucent XL capsule with native blur and liquid fusion",
        accentColorId = "nothing_red",
        transparencyAlpha = 0.80f,
        cornerRadiusDp = 26f,
        density = CapsuleDensity.XL,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    ),
    MATRIX_CYBER(
        id = "cyber",
        label = "Matrix Cyber",
        description = "Electric cyan aesthetic with sharp technical corners",
        accentColorId = "matrix_cyan",
        transparencyAlpha = 0.90f,
        cornerRadiusDp = 18f,
        density = CapsuleDensity.STANDARD,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    ),
    AMBER_OLED(
        id = "amber",
        label = "Amber OLED",
        description = "Warm night-friendly Glyph amber with crisp legibility",
        accentColorId = "signal_amber",
        transparencyAlpha = 0.93f,
        cornerRadiusDp = 24f,
        density = CapsuleDensity.STANDARD,
        showCameraCutoutHole = true,
        enableLiquidMetaball = true,
    );

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            NOTHING_PURE -> "Negro OLED puro, acento Nothing Red y recorte físico exacto"
            MONOCHROME_PAPER -> "Minimalismo monocromo compacto de alto contraste"
            FROSTED_GLASS -> "Cápsula XL translúcida con blur nativo y fusión líquida"
            MATRIX_CYBER -> "Estética cian eléctrica con esquinas técnicas marcadas"
            AMBER_OLED -> "Ámbar cálido estilo Glyph nocturno con alta legibilidad"
        }
    }

    companion object {
        fun fromId(id: String): NothingThemePreset =
            entries.firstOrNull { it.id == id } ?: NOTHING_PURE
    }
}

enum class IslandTapAction(val label: String) {
    EXPAND_INTERACTIVE("Expand controls"),
    OPEN_FULL_PANEL("Open full dashboard"),
    OPEN_SOURCE_APP("Open source app");

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            EXPAND_INTERACTIVE -> "Expandir controles"
            OPEN_FULL_PANEL -> "Abrir panel completo"
            OPEN_SOURCE_APP -> "Abrir aplicación origen"
        }
    }
}

enum class IslandLongPressAction(val label: String) {
    OPEN_FULL_PANEL("Open full dashboard"),
    DISMISS_EVENT("Dismiss current event"),
    OPEN_DOT_ISLAND_APP("Open Dot Island settings");

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            OPEN_FULL_PANEL -> "Abrir panel completo"
            DISMISS_EVENT -> "Descartar evento actual"
            OPEN_DOT_ISLAND_APP -> "Abrir ajustes de Dot Island"
        }
    }
}

enum class MultiEventMode(val label: String, val description: String) {
    PRIORITY_STACK(
        "Priority Stack",
        "Always highlights the highest-ranked event and lets you switch in the panel",
    ),
    SHOW_COUNT_BADGE(
        "Multi-Event Badge",
        "Shows the primary event with a +N counter badge for queued items",
    ),
    CYCLE_CAROUSEL(
        "Swipe Carousel",
        "Cycles cleanly between active events when swiping horizontally",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            PRIORITY_STACK -> "Pila por prioridad"
            SHOW_COUNT_BADGE -> "Indicador múltiple"
            CYCLE_CAROUSEL -> "Rotación contextual"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            PRIORITY_STACK -> "Muestra siempre el evento de mayor rango y permite cambiar en el panel"
            SHOW_COUNT_BADGE -> "Muestra el evento principal con insignia +N de eventos en espera"
            CYCLE_CAROUSEL -> "Alterna entre eventos secundarios al deslizar la cápsula"
        }
    }
}

enum class OverlayRenderMode(val label: String, val description: String) {
    AUTO_HYBRID(
        "Smart Hybrid",
        "Uses Accessibility above the status bar when active; otherwise standard overlay",
    ),
    ACCESSIBILITY_TOP(
        "Above Status Bar (Accessibility)",
        "Draws over system status icons and accepts taps directly over the camera",
    ),
    BELOW_STATUS_BAR(
        "Below Status Bar (Standard)",
        "Places the capsule just under the status bar to avoid intercepting status icons",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            AUTO_HYBRID -> "Híbrido inteligente"
            ACCESSIBILITY_TOP -> "Sobre barra (Accesibilidad)"
            BELOW_STATUS_BAR -> "Bajo barra (Sin Accesibilidad)"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            AUTO_HYBRID -> "Usa Accesibilidad encima de la barra si está activa; si no, superposición estándar"
            ACCESSIBILITY_TOP -> "Dibuja sobre los iconos del sistema y recibe toques directamente sobre la cámara"
            BELOW_STATUS_BAR -> "Sitúa la cápsula justo debajo de la barra de estado para evitar que intercepte toques"
        }
    }
}

enum class NotificationSuppressionMode(val label: String, val description: String) {
    HEADS_UP_ONLY(
        "Solo Island (Heads-up)",
        "Intercepts pop-up banners while unlocked so they don't overlap Dot Island; keeps calls, GPS, and music intact",
    ),
    ALL_STANDARD(
        "Solo Island (All Alerts)",
        "Intercepts all dismissible standard notifications when unlocked and keeps them in island history",
    ),
    OFF(
        "System + Island",
        "Keeps native Android notification banners alongside Dot Island",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            HEADS_UP_ONLY -> "Solo Isla (Emergentes)"
            ALL_STANDARD -> "Solo Isla (Todas)"
            OFF -> "Sistema + Isla"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            HEADS_UP_ONLY -> "Intercepta avisos emergentes con el móvil desbloqueado para que no salten a la vez que Dot Island; mantiene llamadas, GPS y música intactos"
            ALL_STANDARD -> "Intercepta todas las notificaciones estándar descartables en pantalla desbloqueada y las guarda en el historial de la isla"
            OFF -> "Mantiene las notificaciones nativas de Android además de mostrar Dot Island"
        }
    }
}

enum class AppNotificationRule(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    FOLLOW_GLOBAL(
        "Global Rule",
        "Global",
        "Follows the Solo Island mode configured in Behavior",
    ),
    ISLAND_ONLY(
        "Island Only (Hide Banner)",
        "Island",
        "Always hides the native system banner and shows alerts exclusively in Dot Island",
    ),
    SYSTEM_AND_ISLAND(
        "System + Island",
        "Sys+Isl",
        "Keeps the native Android banner in addition to Dot Island",
    ),
    BLOCKED(
        "Muted",
        "Muted",
        "Do not show notifications from this app in Dot Island",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Regla global"
            ISLAND_ONLY -> "Solo Isla (Ocultar banner)"
            SYSTEM_AND_ISLAND -> "Sistema + Isla"
            BLOCKED -> "Silenciada"
        }
    }

    fun shortLabel(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> shortLabel
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Global"
            ISLAND_ONLY -> "Solo Isla"
            SYSTEM_AND_ISLAND -> "Sis+Isla"
            BLOCKED -> "Silencio"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            FOLLOW_GLOBAL -> "Aplica el modo de Solo Isla configurado en Reglas"
            ISLAND_ONLY -> "Oculta siempre el aviso nativo del sistema y muéstralo únicamente en Dot Island"
            SYSTEM_AND_ISLAND -> "Mantiene el banner nativo de Android además de mostrarlo en la isla"
            BLOCKED -> "No mostrar notificaciones de esta aplicación en Dot Island"
        }
    }
}

enum class QueueBehaviorMode(
    val label: String,
    val description: String,
) {
    LATEST_FIRST(
        "Latest Event First",
        "Calls stay pinned at the top; every incoming alert or state takes focus right away",
    ),
    PIN_PERSISTENT(
        "Pin Music / Navigation",
        "Keeps active music or GPS pinned unless an incoming call or manual tool arrives",
    ),
    CUSTOM_FALLBACK(
        "Strict Priority Order",
        "Uses your custom category hierarchy to rank and switch between events",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            LATEST_FIRST -> "Siempre lo más reciente"
            PIN_PERSISTENT -> "Fijar Música / Navegación"
            CUSTOM_FALLBACK -> "Orden personalizado"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            LATEST_FIRST -> "Llamadas siempre protegidas arriba; cada nuevo aviso o estado toma el primer plano al instante"
            PIN_PERSISTENT -> "Mantiene Música o GPS fijados en la isla principal salvo llamadas entrantes o eventos manuales"
            CUSTOM_FALLBACK -> "Usa tu orden estricto de categorías para mostrar y alternar entre eventos"
        }
    }
}

enum class EdgeSwipeControlMode(
    val label: String,
    val description: String,
) {
    OFF(
        "Disabled",
        "Vertical swipes only expand or collapse the island",
    ),
    VOLUME_ONLY(
        "Volume Only",
        "Swipe vertically on the side edges of the island to adjust media volume",
    ),
    VOL_LEFT_BRIGHT_RIGHT(
        "Volume (Left) • Brightness (Right)",
        "Left edge adjusts media volume; right edge adjusts screen brightness",
    );

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            OFF -> "Desactivado"
            VOLUME_ONLY -> "Solo Volumen"
            VOL_LEFT_BRIGHT_RIGHT -> "Volumen (Izq) • Brillo (Der)"
        }
    }

    fun description(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> description
        AppLanguage.SPANISH -> when (this) {
            OFF -> "Los deslizamientos verticales solo expanden o contraen la isla"
            VOLUME_ONLY -> "Desliza verticalmente en los bordes laterales de la isla para subir o bajar el volumen multimedia"
            VOL_LEFT_BRIGHT_RIGHT -> "Borde izquierdo ajusta volumen multimedia; borde derecho ajusta el brillo de pantalla"
        }
    }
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
        "On my way",
        "I'll call you later",
        "Got it",
    )

    val DEFAULT_QUICK_REPLIES_ES: List<String> = listOf(
        "Voy de camino",
        "Te llamo luego",
        "Ok, recibido",
    )

    val KEYWORD_FILTER_PRESETS: List<String> = listOf(
        "typing",
        "online",
        "backing up",
        "active chat",
        "live",
    )

    val KEYWORD_FILTER_PRESETS_ES: List<String> = listOf(
        "escribiendo",
        "en línea",
        "copia de seguridad",
        "chat activo",
        "en directo",
    )

    fun defaultQuickReplies(language: AppLanguage): List<String> = when (language) {
        AppLanguage.ENGLISH -> DEFAULT_QUICK_REPLIES
        AppLanguage.SPANISH -> DEFAULT_QUICK_REPLIES_ES
    }

    fun keywordFilterPresets(language: AppLanguage): List<String> = when (language) {
        AppLanguage.ENGLISH -> KEYWORD_FILTER_PRESETS
        AppLanguage.SPANISH -> KEYWORD_FILTER_PRESETS_ES
    }

    val ALL_BUILT_IN_TOOLS: List<String> = listOf(
        TOOL_CAMERA,
        TOOL_TIMER,
        TOOL_RECORDER,
        TOOL_FLASHLIGHT,
        TOOL_SETTINGS,
    )

    fun labelFor(
        id: String,
        resolvedAppLabels: Map<String, String> = emptyMap(),
        language: AppLanguage = AppLanguage.ENGLISH,
    ): String = when {
        id == TOOL_CAMERA -> if (language == AppLanguage.SPANISH) "Cámara" else "Camera"
        id == TOOL_TIMER -> if (language == AppLanguage.SPANISH) "Timer 5m" else "5m Timer"
        id == TOOL_RECORDER -> if (language == AppLanguage.SPANISH) "Grabar" else "Record"
        id == TOOL_FLASHLIGHT -> if (language == AppLanguage.SPANISH) "Linterna" else "Flashlight"
        id == TOOL_SETTINGS -> if (language == AppLanguage.SPANISH) "Ajustes" else "Settings"
        id.startsWith("app:") -> {
            val pkg = id.removePrefix("app:")
            resolvedAppLabels[pkg]
                ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifBlank { "App" }
        }
        else -> id.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}

data class IslandPreferences(
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val islandEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val overlayRenderMode: OverlayRenderMode = OverlayRenderMode.AUTO_HYBRID,

    // Appearance & Visual Customization
    val capsuleDensity: CapsuleDensity = CapsuleDensity.STANDARD,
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
    val enableLiquidMetaball: Boolean = true,
    val enableRealAudioVisualizer: Boolean = true,
    val enableAlbumArtTinting: Boolean = true,
    val enableMarqueeText: Boolean = true,

    // Animations
    val animationProfile: AnimationProfile = AnimationProfile.ULTRA,
    val animationSpeed: Float = 1.0f,
    val animationIntensity: Float = 1.0f,
    val enableDotMatrixEffects: Boolean = true,
    val enableMicroInteractions: Boolean = true,
    val enableHaptics: Boolean = true,
    val enableBounceFeedback: Boolean = true,

    // Behavior, Fullscreen & Privacy
    val autoExpandOnEvent: Boolean = true,
    val notificationDurationSec: Int = 5,
    val autoCollapseSec: Int = 6,
    val tapAction: IslandTapAction = IslandTapAction.EXPAND_INTERACTIVE,
    val longPressAction: IslandLongPressAction = IslandLongPressAction.OPEN_FULL_PANEL,
    val dismissSwipeBehavior: DismissSwipeBehavior = DismissSwipeBehavior.DISMISS_BOTH,
    val multiEventMode: MultiEventMode = MultiEventMode.SHOW_COUNT_BADGE,
    val queueBehaviorMode: QueueBehaviorMode = QueueBehaviorMode.LATEST_FIRST,
    val notificationSuppressionMode: NotificationSuppressionMode = NotificationSuppressionMode.HEADS_UP_ONLY,
    val hideInLandscapeFullscreen: Boolean = true,
    val landscapeBehavior: LandscapeBehavior = LandscapeBehavior.HIDE,
    val hideWhenStatusBarHidden: Boolean = true,
    val hideWhenIdle: Boolean = false,
    val privacyMaskNotifications: Boolean = false,
    val privacyMaskOnLockscreen: Boolean = true,
    val hideOnLockscreen: Boolean = false,
    val showSystemModeAlerts: Boolean = true,
    val priorityOrder: List<IslandEventCategory> = IslandEventCategory.DEFAULT_PRIORITY,

    // Smart Features
    val enableQuickReplies: Boolean = true,
    val enableVoiceQuickReply: Boolean = true,
    val enableOtpDetector: Boolean = true,
    val enableSmartNotifGrouping: Boolean = true,
    val autoDndOnPomodoro: Boolean = true,
    val showBluetoothAudioBattery: Boolean = true,
    val quickReplyPresets: List<String> = StandbyShortcutCatalog.DEFAULT_QUICK_REPLIES,
    val edgeSwipeControl: EdgeSwipeControlMode = EdgeSwipeControlMode.VOL_LEFT_BRIGHT_RIGHT,
    val standbyShortcuts: List<String> = StandbyShortcutCatalog.DEFAULT_SHORTCUTS,
    val enableGlyphSync: Boolean = false,
    val enableGlyphProgressBar: Boolean = true,
    val essentialPackages: Set<String> = emptySet(),
    val essentialSenders: List<String> = emptyList(),
    val enableOptimalChargeAlarm: Boolean = true,
    val optimalChargeTargetPercent: Int = 80,
    val enableClipVault: Boolean = true,
    val enableBurstAntiSpam: Boolean = true,
    val enableLiveActivities: Boolean = true,
    val enableNetworkSpeedMonitor: Boolean = true,
    val updateRepoSlug: String = "Dragon56YT/Dot-Island",
    val autoCheckUpdates: Boolean = true,
    val dismissedUpdateVersion: String = "",
    val githubUpdateToken: String = "",

    // Per-app & Content Filters
    val blockedNotificationPackages: Set<String> = emptySet(),
    val appNotificationRules: Map<String, AppNotificationRule> = emptyMap(),
    val notificationKeywordFilters: List<String> = emptyList(),
) {
    fun notificationRuleFor(packageName: String): AppNotificationRule {
        appNotificationRules[packageName]?.let { return it }
        if (packageName in blockedNotificationPackages) return AppNotificationRule.BLOCKED
        return AppNotificationRule.FOLLOW_GLOBAL
    }

    fun isEssentialNotification(
        packageName: String,
        sender: String,
        extraText: String = "",
    ): Boolean {
        if (packageName.isNotBlank() && packageName in essentialPackages) return true
        if (essentialSenders.isEmpty()) return false
        val haystacks = listOf(sender, extraText).filter { it.isNotBlank() }
        return essentialSenders.any { needle ->
            val clean = needle.trim()
            clean.isNotBlank() && haystacks.any { it.contains(clean, ignoreCase = true) }
        }
    }

    fun effectiveLandscapeBehavior(): LandscapeBehavior = when {
        landscapeBehavior != LandscapeBehavior.HIDE -> landscapeBehavior
        !hideInLandscapeFullscreen -> LandscapeBehavior.STAY_TOP
        else -> LandscapeBehavior.HIDE
    }

    fun shouldHideForLandscape(isLandscape: Boolean): Boolean =
        isLandscape && effectiveLandscapeBehavior() == LandscapeBehavior.HIDE

    fun scaledCompactWidthDp(): Float =
        (compactWidthDp * capsuleDensity.scaleFactor).coerceIn(96f, 220f)

    fun scaledCompactHeightDp(): Float =
        (compactHeightDp * capsuleDensity.scaleFactor).coerceIn(28f, 48f)
}
