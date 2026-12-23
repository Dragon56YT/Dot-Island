package com.example.domain.model

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import android.media.AudioManager
import com.example.ui.i18n.AppLanguage

enum class IslandEventCategory(
    val displayName: String,
    val shortCode: String,
) {
    CALL("Calls", "CALL"),
    NAVIGATION("GPS Navigation", "NAV"),
    MEDIA("Music & Media", "MEDIA"),
    LIVE_ACTIVITY("Live Activities", "LIVE"),
    NOTIFICATION("Notifications", "NOTIF"),
    TIMER("Timers", "TIMER"),
    RECORDING("Audio Recording", "REC"),
    BLUETOOTH("Bluetooth", "BT"),
    BATTERY("Battery & Charging", "PWR"),
    SYSTEM_EXTRA("System & Extras", "SYS");

    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> displayName
        AppLanguage.SPANISH -> when (this) {
            CALL -> "Llamadas"
            NAVIGATION -> "Navegación GPS"
            MEDIA -> "Música y Multimedia"
            LIVE_ACTIVITY -> "Actividades en vivo"
            NOTIFICATION -> "Notificaciones"
            TIMER -> "Temporizadores"
            RECORDING -> "Grabación de Audio"
            BLUETOOTH -> "Bluetooth"
            BATTERY -> "Batería y Carga"
            SYSTEM_EXTRA -> "Sistema y Extras"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            CALL -> "Chamadas"
            NAVIGATION -> "Navegação GPS"
            MEDIA -> "Música e Mídia"
            LIVE_ACTIVITY -> "Atividades ao Vivo"
            NOTIFICATION -> "Notificações"
            TIMER -> "Temporizadores"
            RECORDING -> "Gravação de Áudio"
            BLUETOOTH -> "Bluetooth"
            BATTERY -> "Bateria e Carga"
            SYSTEM_EXTRA -> "Sistema e Extras"
        }
        AppLanguage.FRENCH -> when (this) {
            CALL -> "Appels"
            NAVIGATION -> "Navigation GPS"
            MEDIA -> "Musique et Média"
            LIVE_ACTIVITY -> "Activités en direct"
            NOTIFICATION -> "Notifications"
            TIMER -> "Minuteurs"
            RECORDING -> "Enregistrement audio"
            BLUETOOTH -> "Bluetooth"
            BATTERY -> "Batterie et Charge"
            SYSTEM_EXTRA -> "Système et Extras"
        }
        AppLanguage.GERMAN -> when (this) {
            CALL -> "Anrufe"
            NAVIGATION -> "GPS-Navigation"
            MEDIA -> "Musik & Medien"
            LIVE_ACTIVITY -> "Live-Aktivitäten"
            NOTIFICATION -> "Benachrichtigungen"
            TIMER -> "Timer"
            RECORDING -> "Audioaufnahme"
            BLUETOOTH -> "Bluetooth"
            BATTERY -> "Akku & Laden"
            SYSTEM_EXTRA -> "System & Extras"
        }
        AppLanguage.ITALIAN -> when (this) {
            CALL -> "Chiamate"
            NAVIGATION -> "Navigazione GPS"
            MEDIA -> "Musica e Media"
            LIVE_ACTIVITY -> "Attività in diretta"
            NOTIFICATION -> "Notifiche"
            TIMER -> "Timer"
            RECORDING -> "Registrazione Audio"
            BLUETOOTH -> "Bluetooth"
            BATTERY -> "Batteria e Ricarica"
            SYSTEM_EXTRA -> "Sistema ed Extra"
        }
    }

    companion object {
        val DEFAULT_PRIORITY: List<IslandEventCategory> = listOf(
            CALL,
            NAVIGATION,
            MEDIA,
            LIVE_ACTIVITY,
            NOTIFICATION,
            TIMER,
            RECORDING,
            BLUETOOTH,
            BATTERY,
            SYSTEM_EXTRA,
        )
    }
}

enum class IslandStage {
    COMPACT,
    AUTO_EXPANDED,
    INTERACTIVE_EXPANDED,
    FULL_PANEL,
}

enum class CallState {
    RINGING,
    DIALING,
    ACTIVE,
}

enum class TurnDirection {
    STRAIGHT,
    LEFT,
    RIGHT,
    UTURN,
    ARRIVE,
}

enum class BluetoothDeviceKind {
    EARBUDS,
    HEADPHONES,
    WATCH,
    SPEAKER,
    DEVICE,
}

enum class SystemExtraKind {
    ALARM,
    DOWNLOAD,
    USB,
    SCREEN_RECORD,
    FOCUS_POMODORO,
    REMINDER,
    RINGER_MODE,
    FLASHLIGHT,
    NETWORK_SPEED,
    SHELF,
}

enum class AdjustmentHudKind {
    VOLUME,
    BRIGHTNESS,
}

data class AdjustmentHudState(
    val kind: AdjustmentHudKind,
    val levelPercent: Int,
    val label: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

data class NetworkSpeedSnapshot(
    val rxBytesPerSec: Long = 0L,
    val txBytesPerSec: Long = 0L,
    val isConnected: Boolean = false,
    val networkTypeLabel: String = "Offline",
)

enum class CutoutDockSide {
    CENTER,
    LEFT,
    RIGHT,
}

data class ProgressSegmentSpec(
    val weight: Float,
    val colorArgb: Int? = null,
)

data class TimedLyricLine(
    val timestampMs: Long?,
    val text: String,
)

data class MediaHistoryEntry(
    val id: String = "",
    val title: String,
    val artist: String,
    val album: String = "",
    val packageName: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
)

data class CutoutTelemetry(
    val hasCutout: Boolean = false,
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val density: Float = 1f,
    val cutoutLeftPx: Int = 0,
    val cutoutTopPx: Int = 0,
    val cutoutWidthPx: Int = 0,
    val cutoutHeightPx: Int = 0,
    val safeTopInsetPx: Int = 0,
    val displayRotation: Int = 0,
    val cutoutSide: CutoutDockSide = CutoutDockSide.CENTER,
)

enum class LiveActivityKind(val label: String) {
    SPORTS("Sports"),
    DELIVERY("Delivery"),
    FLIGHT("Flight");

    fun label(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> label
        AppLanguage.SPANISH -> when (this) {
            SPORTS -> "Deportes"
            DELIVERY -> "Paquete"
            FLIGHT -> "Vuelo"
        }
        AppLanguage.PORTUGUESE_BR -> when (this) {
            SPORTS -> "Esportes"
            DELIVERY -> "Entrega"
            FLIGHT -> "Voo"
        }
        AppLanguage.FRENCH -> when (this) {
            SPORTS -> "Sports"
            DELIVERY -> "Livraison"
            FLIGHT -> "Vol"
        }
        AppLanguage.GERMAN -> when (this) {
            SPORTS -> "Sport"
            DELIVERY -> "Lieferung"
            FLIGHT -> "Flug"
        }
        AppLanguage.ITALIAN -> when (this) {
            SPORTS -> "Sport"
            DELIVERY -> "Consegna"
            FLIGHT -> "Volo"
        }
    }
}

data class ClipVaultItem(
    val id: String,
    val text: String,
    val sourceLabel: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isOtp: Boolean = false,
    val isQuickNote: Boolean = false,
)

data class NotificationActionItem(
    val label: String,
    val actionIntent: PendingIntent,
)

data class NotificationReplyAction(
    val label: String,
    val actionIntent: PendingIntent,
    val resultKey: String,
    val remoteInputs: List<RemoteInput> = emptyList(),
    val choices: List<String> = emptyList(),
    val allowFreeFormInput: Boolean = true,
)

sealed interface IslandEvent {
    val id: String
    val category: IslandEventCategory
    val timestampMs: Long
    val isPersistent: Boolean
    val isDemo: Boolean
    val contentIntent: PendingIntent?

    data class CallEvent(
        override val id: String,
        val callerName: String,
        val subtitle: String,
        val callState: CallState,
        val startedAtElapsedMs: Long,
        val appName: String,
        val packageName: String = "",
        val answerIntent: PendingIntent? = null,
        val declineOrEndIntent: PendingIntent? = null,
        val isMicMuted: Boolean = false,
        val isSpeakerOn: Boolean = false,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = true,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.CALL
    }

    data class NavigationEvent(
        override val id: String,
        val instruction: String,
        val distanceText: String,
        val etaText: String,
        val turnDirection: TurnDirection,
        val appName: String,
        val packageName: String = "",
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = true,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.NAVIGATION
    }

    data class MediaEvent(
        override val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        val packageName: String,
        val albumArt: Bitmap? = null,
        val albumAccentArgb: Int? = null,
        val outputDeviceName: String? = null,
        val outputBatteryPercent: Int? = null,
        val lyricsLine: String? = null,
        val lyricsLines: List<TimedLyricLine> = emptyList(),
        val fullLyricsText: String? = null,
        val hasSyncedLyrics: Boolean = false,
        val isFavorite: Boolean = false,
        val queueTitle: String? = null,
        val queueCount: Int = 0,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = true,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.MEDIA
    }

    data class NotificationEvent(
        override val id: String,
        val packageName: String,
        val appName: String,
        val sender: String,
        val message: String,
        val isMessaging: Boolean = false,
        val appIcon: Bitmap? = null,
        val actions: List<NotificationActionItem> = emptyList(),
        val replyAction: NotificationReplyAction? = null,
        val replySentPreview: String? = null,
        val detectedOtpCode: String? = null,
        val groupedCount: Int = 1,
        val groupedMessages: List<String> = emptyList(),
        val sbnKey: String? = null,
        val isLocallySuppressed: Boolean = false,
        val isEssential: Boolean = false,
        val isBurstSuppressed: Boolean = false,
        val burstCount: Int = 0,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = false,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.NOTIFICATION
    }

    data class TimerEvent(
        override val id: String,
        val label: String,
        val isStopwatch: Boolean,
        val totalMs: Long,
        val currentMs: Long,
        val isRunning: Boolean,
        val isFinishedAlert: Boolean = false,
        val isExternal: Boolean = false,
        val packageName: String = "",
        val externalBaseTimeMs: Long? = null,
        val externalToggleIntent: PendingIntent? = null,
        val externalCancelIntent: PendingIntent? = null,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = true,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.TIMER
    }

    data class RecordingEvent(
        override val id: String,
        val label: String,
        val elapsedMs: Long,
        val isRecording: Boolean,
        val isPaused: Boolean,
        val amplitude: Float,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = true,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.RECORDING
    }

    data class BluetoothEvent(
        override val id: String,
        val deviceName: String,
        val deviceKind: BluetoothDeviceKind,
        val isConnected: Boolean,
        val batteryPercent: Int? = null,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = false,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.BLUETOOTH
    }

    data class BatteryEvent(
        override val id: String,
        val levelPercent: Int,
        val isCharging: Boolean,
        val isFastCharging: Boolean,
        val isFull: Boolean,
        val temperatureC: Float? = null,
        val reachedTargetPercent: Int? = null,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = false,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.BATTERY
    }

    data class LiveActivityEvent(
        override val id: String,
        val kind: LiveActivityKind,
        val title: String,
        val subtitle: String,
        val primaryMetric: String,
        val secondaryTag: String = "",
        val teamAName: String = "",
        val teamAScore: String = "",
        val teamBName: String = "",
        val teamBScore: String = "",
        val progress: Float? = null,
        val progressSegments: List<ProgressSegmentSpec> = emptyList(),
        val progressPoints: List<Float> = emptyList(),
        val isIndeterminateProgress: Boolean = false,
        val statusBadge: String = "LIVE",
        val appName: String = "",
        val packageName: String = "",
        val sbnKey: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = true,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.LIVE_ACTIVITY
    }

    data class SystemExtraEvent(
        override val id: String,
        val kind: SystemExtraKind,
        val title: String,
        val subtitle: String,
        val progress: Float? = null,
        val progressSegments: List<ProgressSegmentSpec> = emptyList(),
        val progressPoints: List<Float> = emptyList(),
        val isIndeterminateProgress: Boolean = false,
        val actionUrl: String? = null,
        override val contentIntent: PendingIntent? = null,
        override val timestampMs: Long = System.currentTimeMillis(),
        override val isPersistent: Boolean = false,
        override val isDemo: Boolean = false,
    ) : IslandEvent {
        override val category: IslandEventCategory = IslandEventCategory.SYSTEM_EXTRA
    }
}

data class IslandState(
    val stage: IslandStage = IslandStage.COMPACT,
    val activeEvents: List<IslandEvent> = emptyList(),
    val selectedEventId: String? = null,
    val userPinnedEventId: String? = null,
    val recentNotifications: List<IslandEvent.NotificationEvent> = emptyList(),
    val mediaHistory: List<MediaHistoryEntry> = emptyList(),
    val clipVault: List<ClipVaultItem> = emptyList(),
    val batteryLevel: Int = 100,
    val isCharging: Boolean = false,
    val isTorchOn: Boolean = false,
    val torchStrengthLevel: Int = 1,
    val torchMaxStrengthLevel: Int = 1,
    val isTorchSosActive: Boolean = false,
    val isScreenInteractive: Boolean = true,
    val isDeviceLocked: Boolean = false,
    val isFullscreenMediaOrGame: Boolean = false,
    val networkSpeed: NetworkSpeedSnapshot = NetworkSpeedSnapshot(),
    val adjustmentHud: AdjustmentHudState? = null,
    val isGlyphSyncPulsing: Boolean = false,
    val feedbackShakeNonce: Int = 0,
    val audioVisualizerBands: List<Float> = emptyList(),
    val audioRingerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    val isDndActive: Boolean = false,
    val foregroundPackage: String? = null,
    val cutoutTelemetry: CutoutTelemetry = CutoutTelemetry(),
    val capsulePausedUntilMs: Long = 0L,
    val pendingClipVaultUndo: List<ClipVaultItem> = emptyList(),
    val isExpandedPinned: Boolean = false,
    val lastTimerDurationSec: Long = 0L,
    val lastTimerLabel: String = "",
) {
    val isCapsulePaused: Boolean
        get() = capsulePausedUntilMs > System.currentTimeMillis()

    val primaryEvent: IslandEvent?
        get() = activeEvents.firstOrNull { it.id == selectedEventId } ?: activeEvents.firstOrNull()

    val secondaryEvent: IslandEvent?
        get() {
            val primaryId = primaryEvent?.id ?: return null
            return activeEvents.firstOrNull { it.id != primaryId }
        }

    val secondaryEventsCount: Int
        get() = (activeEvents.size - 1).coerceAtLeast(0)

    val hasDemoEvents: Boolean
        get() = activeEvents.any { it.isDemo }

    val hasEssentialNotification: Boolean
        get() = activeEvents.any { it is IslandEvent.NotificationEvent && it.isEssential }
}
