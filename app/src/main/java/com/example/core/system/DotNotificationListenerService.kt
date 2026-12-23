package com.example.core.system

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import androidx.core.app.NotificationCompat
import com.example.DotIslandApplication
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.NotificationSuppressionMode
import com.example.domain.model.CallState
import com.example.domain.model.IslandEvent
import com.example.domain.model.NotificationReplyAction
import com.example.domain.model.SystemExtraKind
import com.example.domain.model.TurnDirection
import com.example.overlay.DotIslandAccessibilityService
import com.example.ui.i18n.AppStringsCatalog
import com.example.ui.i18n.ServiceStrings
import java.util.concurrent.ConcurrentHashMap

class DotNotificationListenerService : NotificationListenerService() {

    private data class PostedFingerprint(
        val contentHash: String,
        val postedAtElapsedMs: Long,
    )

    private val eventManager by lazy { (application as DotIslandApplication).eventManager }
    private val mediaSessionMonitor by lazy { (application as DotIslandApplication).mediaSessionMonitor }
    private val appNameCache = LruCache<String, String>(48)
    private val appIconCache = LruCache<String, Bitmap>(48)
    private val suppressedKeys = ConcurrentHashMap<String, Long>()
    private val snoozedKeysUntilElapsed = ConcurrentHashMap<String, Long>()
    private val recentFingerprints = ConcurrentHashMap<String, PostedFingerprint>()
    private val liveActivityIdsByKey = ConcurrentHashMap<String, String>()
    private val burstHistoryByKey = ConcurrentHashMap<String, MutableList<Long>>()

    private fun serviceStrings(): ServiceStrings =
        AppStringsCatalog.forLanguage(eventManager.preferences.value.appLanguage).service

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        mediaSessionMonitor.start()
        runCatching {
            val active = activeNotifications.orEmpty()
            val activeKeys = active.mapNotNull { it.key }.toSet()
            eventManager.reconcileActiveNotifications(activeKeys)
            active.forEach { sbn -> processPostedNotification(sbn, rankingMap = null, autoExpand = false) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
        mediaSessionMonitor.stop()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        suppressedKeys.clear()
        snoozedKeysUntilElapsed.clear()
        recentFingerprints.clear()
        liveActivityIdsByKey.clear()
        burstHistoryByKey.clear()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        sbn ?: return
        processPostedNotification(sbn, rankingMap = rankingMap, autoExpand = true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?, reason: Int) {
        sbn ?: return
        val now = SystemClock.elapsedRealtime()
        pruneStaleSuppressedKeys(now)
        val suppressedAt = suppressedKeys.remove(sbn.key)
        val snoozedUntil = snoozedKeysUntilElapsed[sbn.key]
        if (snoozedUntil != null && now < snoozedUntil) {
            clearAllEventsForKey(sbn.key)
            return
        }
        val isOurSuppression = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && reason == REASON_LISTENER_CANCEL) ||
            (suppressedAt != null && now - suppressedAt < SUPPRESSION_GRACE_MS)
        if (isOurSuppression) {
            // Keep the intercepted notification inside Dot Island & history
            return
        }
        recentFingerprints.remove(sbn.key)
        clearAllEventsForKey(sbn.key)
    }

    private fun cancelSystemNotificationSafely(sbnKey: String?) {
        if (sbnKey.isNullOrBlank()) return
        runCatching { cancelNotification(sbnKey) }
    }

    private fun snoozeSystemNotificationSafely(sbnKey: String?, durationMs: Long) {
        if (sbnKey.isNullOrBlank()) return
        snoozedKeysUntilElapsed[sbnKey] = SystemClock.elapsedRealtime() + durationMs.coerceIn(60_000L, 1_800_000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { snoozeNotification(sbnKey, durationMs) }
        } else {
            cancelSystemNotificationSafely(sbnKey)
        }
    }

    private fun clearAllEventsForKey(key: String, exceptPrefix: String? = null) {
        CATEGORY_PREFIXES.forEach { prefix ->
            if (prefix != exceptPrefix) {
                eventManager.removeEvent("$prefix$key")
            }
        }
        val mappedLiveId = liveActivityIdsByKey[key]
        if (mappedLiveId != null && exceptPrefix != "live_") {
            liveActivityIdsByKey.remove(key)
            eventManager.removeEvent(mappedLiveId)
        }
    }

    private fun pruneStaleSuppressedKeys(nowMs: Long) {
        if (suppressedKeys.size > 32) {
            val iterator = suppressedKeys.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (nowMs - entry.value > SUPPRESSION_GRACE_MS) {
                    iterator.remove()
                }
            }
        }
        if (snoozedKeysUntilElapsed.size > 24) {
            val iterator = snoozedKeysUntilElapsed.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (nowMs >= entry.value) {
                    iterator.remove()
                }
            }
        }
    }

    internal fun processPostedNotification(
        sbn: StatusBarNotification,
        rankingMap: RankingMap?,
        autoExpand: Boolean,
    ) {
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val prefs = eventManager.preferences.value
        if (!prefs.islandEnabled) return
        val appRule = prefs.notificationRuleFor(pkg)
        if (appRule == AppNotificationRule.BLOCKED) {
            clearAllEventsForKey(sbn.key)
            return
        }

        val nowMs = SystemClock.elapsedRealtime()
        val snoozedUntil = snoozedKeysUntilElapsed[sbn.key]
        if (snoozedUntil != null) {
            if (nowMs < snoozedUntil) {
                return
            } else {
                snoozedKeysUntilElapsed.remove(sbn.key)
            }
        }

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val ranking = Ranking()
        val hasRanking = rankingMap?.getRanking(sbn.key, ranking) == true
        if (hasRanking) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && ranking.isSuspended) {
                clearAllEventsForKey(sbn.key)
                return
            }
        }

        if (notification.category == Notification.CATEGORY_TRANSPORT) {
            clearAllEventsForKey(sbn.key)
            mediaSessionMonitor.refreshIfPermitted()
            return
        }

        val appName = resolveAppName(pkg)
        val extracted = extractContent(notification, extras)
        val title = extracted.senderOrTitle
        val text = extracted.body

        if (title.isBlank() && text.isBlank()) return
        val svc = serviceStrings()

        // Keyword content filter [S2] — drop noisy statuses like "escribiendo..." or "backup"
        val isCallOrNav = notification.category == Notification.CATEGORY_CALL ||
            notification.category == Notification.CATEGORY_NAVIGATION ||
            pkg in NAVIGATION_PACKAGES
        if (!isCallOrNav && matchesKeywordFilter(title, text, prefs.notificationKeywordFilters)) {
            clearAllEventsForKey(sbn.key)
            return
        }

        // 1. Calls (always kept intact on system bar so telecom/fullscreen answer works)
        if (notification.category == Notification.CATEGORY_CALL) {
            if (!prefs.enableCallsModule) {
                clearAllEventsForKey(sbn.key)
                return
            }
            val actions = notification.actions?.toList().orEmpty()
            val answerAction = actions.firstOrNull {
                val label = it.title?.toString()?.lowercase().orEmpty()
                label.contains("answer") || label.contains("acept") || label.contains("respond") ||
                    label.contains("contestar") || label.contains("pick up")
            }
            val declineAction = actions.firstOrNull {
                val label = it.title?.toString()?.lowercase().orEmpty()
                label.contains("decline") || label.contains("reject") || label.contains("rechaz") ||
                    label.contains("colgar") || label.contains("hang") || label.contains("end") ||
                    label.contains("finalizar") || label.contains("dismiss")
            } ?: actions.lastOrNull { it !== answerAction }

            val callState = if (answerAction != null) CallState.RINGING else CallState.ACTIVE
            val callEventId = "call_${sbn.key}"
            val existingCall = eventManager.state.value.activeEvents
                .firstOrNull { it.id == callEventId } as? IslandEvent.CallEvent
            val startedAtMs = if (existingCall != null && existingCall.callState == callState) {
                existingCall.startedAtElapsedMs
            } else {
                SystemClock.elapsedRealtime()
            }
            clearAllEventsForKey(sbn.key, exceptPrefix = "call_")
            eventManager.upsertEvent(
                IslandEvent.CallEvent(
                    id = callEventId,
                    callerName = title.ifBlank { svc.callDefaultCaller },
                    subtitle = text.ifBlank { if (callState == CallState.RINGING) svc.callRingingSub else svc.callActiveSub },
                    callState = callState,
                    startedAtElapsedMs = startedAtMs,
                    appName = appName,
                    packageName = pkg,
                    answerIntent = answerAction?.actionIntent,
                    declineOrEndIntent = declineAction?.actionIntent,
                    contentIntent = notification.contentIntent,
                    isPersistent = true,
                ),
                autoExpandIfAllowed = autoExpand,
            )
            return
        }

        // 2. Navigation (Maps / Waze / Navigation category)
        if (notification.category == Notification.CATEGORY_NAVIGATION || pkg in NAVIGATION_PACKAGES) {
            if (!prefs.enableNavigationModule) {
                clearAllEventsForKey(sbn.key)
                return
            }
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
            val distanceToken = extractDistanceToken(title, text, svc.navEnRoute)
            val cleanedInstruction = when {
                title.isNotBlank() && !title.equals(distanceToken, ignoreCase = true) -> title
                text.isNotBlank() -> text
                else -> appName
            }
            val etaDisplay = when {
                subText.isNotBlank() -> subText
                text.isNotBlank() && text != cleanedInstruction -> text
                else -> appName
            }
            val turn = inferTurnDirection("$title $text")
            clearAllEventsForKey(sbn.key, exceptPrefix = "nav_")
            eventManager.upsertEvent(
                IslandEvent.NavigationEvent(
                    id = "nav_${sbn.key}",
                    instruction = cleanedInstruction,
                    distanceText = distanceToken,
                    etaText = etaDisplay,
                    turnDirection = turn,
                    appName = appName,
                    packageName = pkg,
                    contentIntent = notification.contentIntent,
                    isPersistent = true,
                ),
                autoExpandIfAllowed = autoExpand,
            )
            return
        }

        // 3. External Timers (Clock apps)
        if (pkg in CLOCK_PACKAGES && notification.isOngoingOrChronometer()) {
            if (!prefs.enableTimersModule) {
                clearAllEventsForKey(sbn.key)
                return
            }
            val actions = notification.actions?.toList().orEmpty()
            val showChrono = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
            val isCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
            } else {
                false
            }
            val eventId = "ext_timer_${sbn.key}"
            val existingTimer = eventManager.state.value.activeEvents
                .firstOrNull { it.id == eventId } as? IslandEvent.TimerEvent
            val nowMs = System.currentTimeMillis()
            val baseWhen = if (showChrono && notification.`when` > 0L) notification.`when` else null
            val initialCurrentMs = if (baseWhen != null) {
                if (isCountDown) (baseWhen - nowMs).coerceAtLeast(0L)
                else (nowMs - baseWhen).coerceAtLeast(0L)
            } else if (existingTimer != null) {
                val prevBase = existingTimer.externalBaseTimeMs
                if (existingTimer.isRunning && prevBase != null) {
                    if (isCountDown) (prevBase - nowMs).coerceAtLeast(0L)
                    else (nowMs - prevBase).coerceAtLeast(0L)
                } else {
                    existingTimer.currentMs
                }
            } else {
                0L
            }
            val preservedTotalMs = when {
                isCountDown && initialCurrentMs > 0L -> maxOf(existingTimer?.totalMs ?: 0L, initialCurrentMs)
                isCountDown -> existingTimer?.totalMs ?: 0L
                else -> 0L
            }
            clearAllEventsForKey(sbn.key, exceptPrefix = "ext_timer_")
            eventManager.upsertEvent(
                IslandEvent.TimerEvent(
                    id = eventId,
                    label = title.ifBlank { svc.extTimerTitle(appName) },
                    isStopwatch = !isCountDown,
                    totalMs = preservedTotalMs,
                    currentMs = initialCurrentMs,
                    isRunning = showChrono,
                    isExternal = true,
                    packageName = pkg,
                    externalBaseTimeMs = baseWhen,
                    externalToggleIntent = actions.firstOrNull()?.actionIntent,
                    externalCancelIntent = actions.getOrNull(1)?.actionIntent,
                    contentIntent = notification.contentIntent,
                    isPersistent = true,
                ),
                autoExpandIfAllowed = autoExpand,
            )
            return
        }

        // 4. Alarms / Progress Downloads
        if (notification.category == Notification.CATEGORY_ALARM) {
            clearAllEventsForKey(sbn.key, exceptPrefix = "sys_")
            eventManager.upsertEvent(
                IslandEvent.SystemExtraEvent(
                    id = "sys_${sbn.key}",
                    kind = SystemExtraKind.ALARM,
                    title = title.ifBlank { svc.alarmTitle },
                    subtitle = text.ifBlank { appName },
                    contentIntent = notification.contentIntent,
                    isPersistent = false,
                ),
                autoExpandIfAllowed = autoExpand,
            )
            return
        }

        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        val isMessaging = notification.category == Notification.CATEGORY_MESSAGE ||
            extras.containsKey(Notification.EXTRA_CONVERSATION_TITLE) ||
            extracted.isMessagingStyle
        if (notification.category in SILENT_NOISE_CATEGORIES) {
            clearAllEventsForKey(sbn.key)
            return
        }
        if (pkg in SYSTEM_NOISE_PACKAGES && !isMessaging) {
            return
        }
        if (hasRanking && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            ranking.importance <= NotificationManager.IMPORTANCE_MIN
        ) {
            clearAllEventsForKey(sbn.key)
            return
        }

        val progressInfo = ProgressNotificationExtractor.extract(notification, extras, context = this)
        val progressFraction = progressInfo.progress
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0

        // 4.5 Live Activities (Sports scores, Deliveries, Flights, Android 16 ProgressStyle updates)
        if (prefs.enableLiveActivities) {
            val subTextForLive = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
            val liveEvent = LiveActivityParser.parse(
                packageName = pkg,
                appName = appName,
                title = title,
                body = text,
                subText = subTextForLive,
                progressFraction = progressFraction,
                progressSegments = progressInfo.progressSegments,
                progressPoints = progressInfo.progressPoints,
                isIndeterminateProgress = progressInfo.isIndeterminate,
                isOngoing = isOngoing,
                contentIntent = notification.contentIntent,
                sbnKey = sbn.key,
                strings = svc,
            )
            if (liveEvent != null) {
                liveActivityIdsByKey[sbn.key] = liveEvent.id
                clearAllEventsForKey(sbn.key, exceptPrefix = "live_")
                eventManager.upsertEvent(
                    liveEvent,
                    autoExpandIfAllowed = autoExpand,
                )
                return
            }
        }

        if (progressInfo.hasAnyProgress) {
            clearAllEventsForKey(sbn.key, exceptPrefix = "sys_")
            val pctText = progressFraction?.let { "${(it * 100f).toInt()}%" } ?: "..."
            val isComplete = progressFraction != null && progressFraction >= 0.999f
            eventManager.upsertEvent(
                IslandEvent.SystemExtraEvent(
                    id = "sys_${sbn.key}",
                    kind = SystemExtraKind.DOWNLOAD,
                    title = title.ifBlank { appName },
                    subtitle = text.ifBlank { pctText },
                    progress = progressFraction,
                    progressSegments = progressInfo.progressSegments,
                    progressPoints = progressInfo.progressPoints,
                    isIndeterminateProgress = progressInfo.isIndeterminate,
                    contentIntent = notification.contentIntent,
                    isPersistent = isOngoing || !isComplete,
                ),
                autoExpandIfAllowed = autoExpand,
            )
            return
        }

        // 5. Ongoing background notifications (not messaging, not Live Activity/Download)
        if (!isMessaging && isOngoing) {
            clearAllEventsForKey(sbn.key)
            return
        }

        val senderDisplay = title.ifBlank { appName }
        val bodyDisplay = text
        val fingerprint = "$senderDisplay|$bodyDisplay"
        val prevFingerprint = recentFingerprints[sbn.key]
        val onlyAlertOnce = (notification.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0
        val currentNotifId = "notif_${sbn.key}"
        val existingNotif = eventManager.state.value.activeEvents
            .firstOrNull { it.id == currentNotifId } as? IslandEvent.NotificationEvent
        val alreadyExistsInIsland = existingNotif != null
        val isIdenticalRapidRepeat = prevFingerprint != null &&
            prevFingerprint.contentHash == fingerprint &&
            (nowMs - prevFingerprint.postedAtElapsedMs) < DUPLICATE_WINDOW_MS

        if (onlyAlertOnce && alreadyExistsInIsland && prevFingerprint?.contentHash == fingerprint) {
            if (existingNotif?.isLocallySuppressed == true && computeShouldSuppressSystem(
                    autoExpand = autoExpand,
                    sbn = sbn,
                    notification = notification,
                    ranking = if (hasRanking) ranking else null,
                    mode = prefs.notificationSuppressionMode,
                    appRule = appRule,
                )
            ) {
                suppressedKeys[sbn.key] = nowMs
                cancelSystemNotificationSafely(sbn.key)
            }
            return
        }
        recentFingerprints[sbn.key] = PostedFingerprint(fingerprint, nowMs)

        // 6. Standard / Messaging App Notification + RemoteInput Quick Reply + OTP + Smart Grouping
        val replyAction = notification.actions
            ?.firstOrNull { action ->
                action.actionIntent != null && !action.remoteInputs.isNullOrEmpty()
            }
            ?.let { action ->
                val inputs = action.remoteInputs.orEmpty().toList()
                val primaryInput = inputs.firstOrNull { it.allowFreeFormInput } ?: inputs.firstOrNull()
                if (primaryInput != null) {
                    NotificationReplyAction(
                        label = action.title?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: svc.notifReplyFallback,
                        actionIntent = action.actionIntent,
                        resultKey = primaryInput.resultKey,
                        remoteInputs = inputs,
                        choices = primaryInput.choices?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }.orEmpty(),
                        allowFreeFormInput = primaryInput.allowFreeFormInput,
                    )
                } else {
                    null
                }
            }

        val quickActions = notification.actions
            ?.filter { action ->
                action.actionIntent != null &&
                    !action.title.isNullOrBlank() &&
                    action.remoteInputs.isNullOrEmpty()
            }
            ?.take(2)
            ?.map { action ->
                com.example.domain.model.NotificationActionItem(
                    label = action.title.toString().trim(),
                    actionIntent = action.actionIntent,
                )
            }
            .orEmpty()

        val displayMessage = if (prefs.privacyMaskNotifications) {
            svc.notifMaskedBody
        } else {
            bodyDisplay
        }

        val otpCode = if (prefs.enableOtpDetector && !prefs.privacyMaskNotifications) {
            OtpCodeExtractor.extractOtpCode(senderDisplay, bodyDisplay)?.also { code ->
                if (prefs.enableClipVault) {
                    eventManager.recordClipVaultItem(
                        text = code,
                        sourceLabel = "OTP • $appName",
                        isOtp = true,
                        isQuickNote = false,
                    )
                }
            }
        } else {
            null
        }

        val isEssentialVip = prefs.isEssentialNotification(pkg, senderDisplay, bodyDisplay)

        // Smart Burst Anti-Spam (30s rolling window)
        val burstKey = "$pkg|${senderDisplay.lowercase()}"
        val burstCount = if (prefs.enableBurstAntiSpam && !isIdenticalRapidRepeat) {
            evaluateBurstWindow(burstHistoryByKey, burstKey, nowMs)
        } else {
            0
        }
        val isBurstSuppressed = prefs.enableBurstAntiSpam && !isEssentialVip && burstCount >= BURST_THRESHOLD

        // Smart Notification Grouping [I2]: coalesce rapid messages from the same pkg + sender
        var groupedCount = 1
        var groupedMessages = if (displayMessage.isNotBlank()) listOf(displayMessage) else emptyList()
        var duplicateGroupEventIdToRemove: String? = null

        if (prefs.enableSmartNotifGrouping && !prefs.privacyMaskNotifications) {
            val sameGroupExisting = existingNotif ?: eventManager.state.value.activeEvents
                .filterIsInstance<IslandEvent.NotificationEvent>()
                .firstOrNull { ev ->
                    !ev.isDemo &&
                        ev.packageName == pkg &&
                        ev.sender.equals(senderDisplay, ignoreCase = true)
                }
            if (sameGroupExisting != null) {
                val msgChanged = sameGroupExisting.message != displayMessage ||
                    sameGroupExisting.id != currentNotifId
                if (msgChanged) {
                    groupedCount = (sameGroupExisting.groupedCount + 1).coerceAtMost(99)
                    groupedMessages = (sameGroupExisting.groupedMessages.ifEmpty {
                        listOf(sameGroupExisting.message).filter { it.isNotBlank() }
                    } + displayMessage)
                        .filter { it.isNotBlank() }
                        .takeLast(3)
                    if (sameGroupExisting.id != currentNotifId) {
                        duplicateGroupEventIdToRemove = sameGroupExisting.id
                    }
                } else {
                    groupedCount = sameGroupExisting.groupedCount
                    groupedMessages = sameGroupExisting.groupedMessages
                }
            }
        }

        val shouldSuppressSystemHeadsUp = isBurstSuppressed || computeShouldSuppressSystem(
            autoExpand = autoExpand,
            sbn = sbn,
            notification = notification,
            ranking = if (hasRanking) ranking else null,
            mode = prefs.notificationSuppressionMode,
            appRule = appRule,
        )

        if (shouldSuppressSystemHeadsUp) {
            suppressedKeys[sbn.key] = nowMs
        }

        clearAllEventsForKey(sbn.key, exceptPrefix = "notif_")
        duplicateGroupEventIdToRemove?.let { eventManager.removeEvent(it) }
        val appIcon = resolveAppIcon(pkg)

        eventManager.upsertEvent(
            IslandEvent.NotificationEvent(
                id = currentNotifId,
                packageName = pkg,
                appName = appName,
                sender = senderDisplay,
                message = displayMessage,
                isMessaging = isMessaging,
                appIcon = appIcon,
                actions = quickActions,
                replyAction = replyAction,
                detectedOtpCode = otpCode,
                groupedCount = if (prefs.enableSmartNotifGrouping || isBurstSuppressed) maxOf(groupedCount, burstCount) else 1,
                groupedMessages = groupedMessages,
                sbnKey = sbn.key,
                isLocallySuppressed = shouldSuppressSystemHeadsUp,
                isEssential = isEssentialVip,
                isBurstSuppressed = isBurstSuppressed,
                burstCount = if (isBurstSuppressed) burstCount else 0,
                contentIntent = notification.contentIntent,
                isPersistent = isEssentialVip,
            ),
            autoExpandIfAllowed = autoExpand && !isIdenticalRapidRepeat && !isBurstSuppressed,
            suppressAlertPulse = isBurstSuppressed,
        )

        if (shouldSuppressSystemHeadsUp) {
            cancelSystemNotificationSafely(sbn.key)
        }
    }

    private fun computeShouldSuppressSystem(
        autoExpand: Boolean,
        sbn: StatusBarNotification,
        notification: Notification,
        ranking: Ranking?,
        mode: NotificationSuppressionMode,
        appRule: AppNotificationRule = AppNotificationRule.FOLLOW_GLOBAL,
    ): Boolean {
        if (!autoExpand) return false
        if (appRule == AppNotificationRule.SYSTEM_AND_ISLAND) return false
        if (appRule == AppNotificationRule.FOLLOW_GLOBAL && mode == NotificationSuppressionMode.OFF) return false
        if (!sbn.isClearable) return false
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return false
        if ((notification.flags and Notification.FLAG_NO_CLEAR) != 0) return false
        val anyOverlayReady = runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false) ||
            DotIslandAccessibilityService.isRunning
        if (!anyOverlayReady) return false

        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isAwakeAndUnlocked = (powerManager?.isInteractive ?: true) &&
            !(keyguardManager?.isKeyguardLocked ?: false)
        if (!isAwakeAndUnlocked) return false

        if (appRule == AppNotificationRule.ISLAND_ONLY) return true
        if (mode == NotificationSuppressionMode.ALL_STANDARD) return true

        val isHeadsUpCandidate = if (ranking != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ranking.importance >= NotificationManager.IMPORTANCE_HIGH ||
                ranking.importance == NotificationManager.IMPORTANCE_UNSPECIFIED
        } else {
            @Suppress("DEPRECATION")
            notification.priority >= Notification.PRIORITY_HIGH || notification.fullScreenIntent != null
        }
        return isHeadsUpCandidate
    }

    private data class ExtractedNotificationContent(
        val senderOrTitle: String,
        val body: String,
        val isMessagingStyle: Boolean = false,
    )

    private fun extractContent(
        notification: Notification,
        extras: Bundle,
    ): ExtractedNotificationContent {
        val messagingStyle = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull()
        val lastMsg = messagingStyle?.messages?.lastOrNull()
        if (lastMsg != null) {
            val convTitle = messagingStyle.conversationTitle?.toString()?.trim().orEmpty()
            val msgSender = lastMsg.person?.name?.toString()?.trim().orEmpty()
            val msgText = lastMsg.text?.toString()?.trim().orEmpty()
            val displaySender = when {
                convTitle.isNotBlank() && msgSender.isNotBlank() && !convTitle.equals(msgSender, ignoreCase = true) ->
                    "$convTitle • $msgSender"
                msgSender.isNotBlank() -> msgSender
                convTitle.isNotBlank() -> convTitle
                else -> extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            }
            if (displaySender.isNotBlank() || msgText.isNotBlank()) {
                return ExtractedNotificationContent(
                    senderOrTitle = displaySender,
                    body = msgText,
                    isMessagingStyle = true,
                )
            }
        }

        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()

        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
            .orEmpty()

        val rawBody = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotBlank() }
            ?: textLines.lastOrNull()
            ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()?.takeIf { it.isNotBlank() }
            ?: ""

        return ExtractedNotificationContent(
            senderOrTitle = rawTitle,
            body = rawBody,
            isMessagingStyle = false,
        )
    }

    private fun Notification.isOngoingOrChronometer(): Boolean {
        return (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            extras?.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) == true
    }

    private fun resolveAppName(pkg: String): String {
        appNameCache.get(pkg)?.let { return it }
        val resolved = runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg)
        appNameCache.put(pkg, resolved)
        return resolved
    }

    private fun resolveAppIcon(pkg: String): Bitmap? {
        appIconCache.get(pkg)?.takeIf { !it.isRecycled }?.let { return it }
        val bitmap = runCatching {
            val drawable = packageManager.getApplicationIcon(pkg)
            InstalledAppsRepository.drawableToBitmap(drawable, 72)
        }.getOrNull()
        if (bitmap != null && !bitmap.isRecycled) {
            appIconCache.put(pkg, bitmap)
        }
        return bitmap
    }

    private fun inferTurnDirection(text: String): TurnDirection {
        val lower = text.lowercase()
        return when {
            lower.contains("izquierd") || lower.contains("left") -> TurnDirection.LEFT
            lower.contains("derech") || lower.contains("right") -> TurnDirection.RIGHT
            lower.contains("cambio de sentido") || lower.contains("u-turn") || lower.contains("retorno") -> TurnDirection.UTURN
            lower.contains("lleg") || lower.contains("destin") || lower.contains("arriv") -> TurnDirection.ARRIVE
            else -> TurnDirection.STRAIGHT
        }
    }

    private fun extractDistanceToken(title: String, text: String, fallback: String): String {
        val regex = Regex("""\b\d+([.,]\d+)?\s?(m|km|mi|ft)\b""", RegexOption.IGNORE_CASE)
        return regex.find(title)?.value ?: regex.find(text)?.value ?: fallback
    }

    companion object {
        @Volatile
        private var instance: DotNotificationListenerService? = null

        fun matchesKeywordFilter(
            title: String,
            body: String,
            filters: List<String>,
        ): Boolean {
            if (filters.isEmpty()) return false
            val combined = "$title $body".lowercase()
            return filters.any { keyword ->
                val clean = keyword.trim().lowercase()
                clean.isNotEmpty() && combined.contains(clean)
            }
        }

        fun dismissSystemNotification(sbnKey: String?) {
            instance?.cancelSystemNotificationSafely(sbnKey)
        }

        fun snoozeSystemNotification(sbnKey: String?, durationMs: Long = 600_000L) {
            instance?.snoozeSystemNotificationSafely(sbnKey, durationMs)
        }

        fun sendRemoteInputReply(
            context: Context,
            replyAction: NotificationReplyAction,
            replyText: String,
        ): Boolean {
            if (replyText.isBlank()) return false
            return runCatching {
                val resultsBundle = Bundle().apply {
                    putCharSequence(replyAction.resultKey, replyText)
                }
                val replyIntent = Intent()
                val inputs = replyAction.remoteInputs.toTypedArray()
                if (inputs.isNotEmpty()) {
                    RemoteInput.addResultsToIntent(inputs, replyIntent, resultsBundle)
                } else {
                    val synthetic = RemoteInput.Builder(replyAction.resultKey).build()
                    RemoteInput.addResultsToIntent(arrayOf(synthetic), replyIntent, resultsBundle)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val bgStartMode = if (Build.VERSION.SDK_INT >= 36) {
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
                    } else {
                        @Suppress("DEPRECATION")
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    }
                    val options = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(bgStartMode)
                    replyAction.actionIntent.send(context, 0, replyIntent, null, null, null, options.toBundle())
                } else {
                    replyAction.actionIntent.send(context, 0, replyIntent)
                }
                true
            }.getOrDefault(false)
        }

        fun evaluateBurstWindow(
            historyMap: MutableMap<String, MutableList<Long>>,
            key: String,
            nowMs: Long,
            windowMs: Long = BURST_WINDOW_MS,
        ): Int {
            val timestamps = historyMap.getOrPut(key) { mutableListOf() }
            synchronized(timestamps) {
                timestamps.removeAll { ts -> nowMs - ts > windowMs }
                timestamps.add(nowMs)
                if (historyMap.size > 48) {
                    val staleKeys = historyMap.entries
                        .filter { it.key != key && (it.value.lastOrNull()?.let { last -> nowMs - last > windowMs } ?: true) }
                        .map { it.key }
                    staleKeys.forEach { historyMap.remove(it) }
                }
                return timestamps.size
            }
        }

        private const val SUPPRESSION_GRACE_MS = 10_000L
        private const val DUPLICATE_WINDOW_MS = 1_800L
        const val BURST_WINDOW_MS = 30_000L
        const val BURST_THRESHOLD = 4
        private val CATEGORY_PREFIXES = listOf("notif_", "call_", "nav_", "ext_timer_", "sys_", "live_")
        private val SILENT_NOISE_CATEGORIES = setOf(
            Notification.CATEGORY_SERVICE,
            Notification.CATEGORY_RECOMMENDATION,
            Notification.CATEGORY_STATUS,
        )
        private val SYSTEM_NOISE_PACKAGES = setOf(
            "android",
            "com.android.systemui",
        )
        private val NAVIGATION_PACKAGES = setOf(
            "com.google.android.apps.maps",
            "com.waze",
            "com.here.app.maps",
        )
        private val CLOCK_PACKAGES = setOf(
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.nothing.deskclock",
        )
    }
}
