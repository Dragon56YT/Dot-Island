package com.example.core.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Build
import android.os.SystemClock
import com.example.core.engine.IslandEventManager
import com.example.domain.model.IslandEvent
import com.example.domain.model.NetworkSpeedSnapshot
import com.example.domain.model.SystemExtraKind
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class NetworkSpeedMonitor(
    private val context: Context,
    private val eventManager: IslandEventManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private fun svc() = AppStringsCatalog.forLanguage(eventManager.preferences.value.appLanguage).service

    private var monitorJob: Job? = null
    private var watcherJob: Job? = null
    private var prevRxBytes: Long = TrafficStats.UNSUPPORTED.toLong()
    private var prevTxBytes: Long = TrafficStats.UNSUPPORTED.toLong()
    private var prevElapsedMs: Long = 0L
    private var highThroughputStreak: Int = 0
    private var idleSamplesStreak: Int = 0
    private var downloadEventActive: Boolean = false
    private var lastEmittedSnapshot: NetworkSpeedSnapshot? = null

    @Volatile
    private var hasNetworkCallbackState: Boolean = false

    @Volatile
    private var cachedNetworkState: Pair<Boolean, String> = false to ""
    private var networkCallbackRegistered: Boolean = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetworkStateFromManager()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            hasNetworkCallbackState = true
            cachedNetworkState = extractConnectionLabel(networkCapabilities)
        }

        override fun onLost(network: Network) {
            refreshNetworkStateFromManager()
        }
    }

    fun start() {
        registerNetworkCallbackIfNeeded()
        if (watcherJob?.isActive == true) return
        watcherJob = scope.launch {
            combine(
                eventManager.preferences.map {
                    Triple(it.islandEnabled && it.enableNetworkSpeedMonitor, it.hideOnLockscreen, Unit)
                }.distinctUntilChanged(),
                eventManager.state.map {
                    Triple(it.isScreenInteractive, it.isCapsulePaused, it.isDeviceLocked)
                }.distinctUntilChanged(),
            ) { (enabled, hideLock, _), (interactive, paused, locked) ->
                enabled && interactive && !paused && !(hideLock && locked)
            }
                .distinctUntilChanged()
                .collect { shouldSample ->
                    if (shouldSample) {
                        startSamplingLoop()
                    } else {
                        stopSamplingLoop()
                    }
                }
        }
    }

    fun stop() {
        watcherJob?.cancel()
        watcherJob = null
        unregisterNetworkCallbackIfNeeded()
        stopSamplingLoop()
    }

    private fun registerNetworkCallbackIfNeeded() {
        val cm = connectivityManager ?: return
        if (networkCallbackRegistered) return
        refreshNetworkStateFromManager()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                cm.registerDefaultNetworkCallback(networkCallback)
                networkCallbackRegistered = true
            }
        }
    }

    private fun unregisterNetworkCallbackIfNeeded() {
        val cm = connectivityManager ?: return
        if (!networkCallbackRegistered) return
        runCatching {
            cm.unregisterNetworkCallback(networkCallback)
        }
        networkCallbackRegistered = false
        hasNetworkCallbackState = false
    }

    private fun refreshNetworkStateFromManager(): Pair<Boolean, String> {
        val state = isNetworkConnected()
        cachedNetworkState = state
        hasNetworkCallbackState = true
        return state
    }

    private fun startSamplingLoop() {
        if (monitorJob?.isActive == true) return
        prevRxBytes = safeTotalRxBytes()
        prevTxBytes = safeTotalTxBytes()
        prevElapsedMs = SystemClock.elapsedRealtime()
        highThroughputStreak = 0
        idleSamplesStreak = 0

        monitorJob = scope.launch {
            while (isActive) {
                val intervalMs = if (downloadEventActive || idleSamplesStreak < IDLE_BACKOFF_SAMPLES) {
                    SAMPLE_INTERVAL_MS
                } else {
                    IDLE_SAMPLE_INTERVAL_MS
                }
                delay(intervalMs)
                sampleOnce()
            }
        }
    }

    private fun stopSamplingLoop() {
        monitorJob?.cancel()
        monitorJob = null
        highThroughputStreak = 0
        idleSamplesStreak = 0
        if (downloadEventActive) {
            downloadEventActive = false
            eventManager.removeEvent(LIVE_NETWORK_EVENT_ID)
        }
        val (connected, netLabel) = if (hasNetworkCallbackState) cachedNetworkState else isNetworkConnected()
        emitSpeedIfChanged(
            NetworkSpeedSnapshot(
                rxBytesPerSec = 0L,
                txBytesPerSec = 0L,
                isConnected = connected,
                networkTypeLabel = netLabel,
            ),
        )
    }

    internal fun sampleOnce() {
        val nowMs = SystemClock.elapsedRealtime()
        val rx = safeTotalRxBytes()
        val tx = safeTotalTxBytes()
        val dtMs = (nowMs - prevElapsedMs).coerceAtLeast(1L)

        val rxRate = if (prevRxBytes >= 0L && rx >= prevRxBytes && prevElapsedMs > 0L) {
            ((rx - prevRxBytes) * 1000L) / dtMs
        } else {
            0L
        }
        val txRate = if (prevTxBytes >= 0L && tx >= prevTxBytes && prevElapsedMs > 0L) {
            ((tx - prevTxBytes) * 1000L) / dtMs
        } else {
            0L
        }

        prevRxBytes = rx
        prevTxBytes = tx
        prevElapsedMs = nowMs

        if (rxRate < ACTIVE_TRAFFIC_THRESHOLD_BPS && txRate < ACTIVE_TRAFFIC_THRESHOLD_BPS) {
            idleSamplesStreak = (idleSamplesStreak + 1).coerceAtMost(100)
        } else {
            idleSamplesStreak = 0
        }

        val (connected, netLabel) = if (hasNetworkCallbackState) {
            cachedNetworkState
        } else {
            isNetworkConnected()
        }
        emitSpeedIfChanged(
            NetworkSpeedSnapshot(
                rxBytesPerSec = rxRate,
                txBytesPerSec = txRate,
                isConnected = connected,
                networkTypeLabel = netLabel,
            ),
        )

        if (rxRate >= HIGH_DOWNLOAD_THRESHOLD_BPS && connected) {
            highThroughputStreak++
            if (highThroughputStreak >= 2) {
                downloadEventActive = true
                val normalizedProgress = (rxRate.toFloat() / (12f * 1024f * 1024f)).coerceIn(0.12f, 1.0f)
                eventManager.upsertEvent(
                    IslandEvent.SystemExtraEvent(
                        id = LIVE_NETWORK_EVENT_ID,
                        kind = SystemExtraKind.NETWORK_SPEED,
                        title = svc().netDownloadTitle(formatSpeed(rxRate)),
                        subtitle = "$netLabel • ↑ ${formatSpeed(txRate)}",
                        progress = normalizedProgress,
                        isPersistent = true,
                    ),
                    autoExpandIfAllowed = false,
                )
            }
        } else {
            highThroughputStreak = 0
            if (downloadEventActive) {
                downloadEventActive = false
                eventManager.removeEvent(LIVE_NETWORK_EVENT_ID)
            }
        }
    }

    private fun emitSpeedIfChanged(snapshot: NetworkSpeedSnapshot) {
        if (lastEmittedSnapshot == snapshot) return
        lastEmittedSnapshot = snapshot
        eventManager.updateNetworkSpeed(snapshot)
    }

    private fun safeTotalRxBytes(): Long = runCatching {
        TrafficStats.getTotalRxBytes().takeIf { it >= 0L } ?: 0L
    }.getOrDefault(0L)

    private fun safeTotalTxBytes(): Long = runCatching {
        TrafficStats.getTotalTxBytes().takeIf { it >= 0L } ?: 0L
    }.getOrDefault(0L)

    private fun isNetworkConnected(): Pair<Boolean, String> {
        val strings = svc()
        val cm = connectivityManager ?: return false to strings.netOffline
        val network = runCatching { cm.activeNetwork }.getOrNull() ?: return false to strings.netOffline
        val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull() ?: return false to strings.netOffline
        return extractConnectionLabel(caps)
    }

    private fun extractConnectionLabel(caps: NetworkCapabilities): Pair<Boolean, String> {
        val strings = svc()
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return false to strings.netOffline
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true to "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true to strings.netCellular
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true to "Ethernet"
            else -> true to "Online"
        }
    }

    companion object {
        const val LIVE_NETWORK_EVENT_ID = "sys_live_network_speed"
        private const val SAMPLE_INTERVAL_MS = 1500L
        private const val IDLE_SAMPLE_INTERVAL_MS = 4000L
        private const val IDLE_BACKOFF_SAMPLES = 3
        private const val ACTIVE_TRAFFIC_THRESHOLD_BPS = 16L * 1024L
        private const val HIGH_DOWNLOAD_THRESHOLD_BPS = 350L * 1024L

        fun formatSpeed(bytesPerSec: Long): String {
            val safe = bytesPerSec.coerceAtLeast(0L)
            return when {
                safe < 1024L -> "${safe} B/s"
                safe < 1024L * 1024L -> "${safe / 1024L} KB/s"
                else -> String.format(Locale.US, "%.1f MB/s", safe / (1024.0 * 1024.0))
            }
        }
    }
}
