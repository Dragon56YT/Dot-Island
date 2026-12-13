package com.example.core.system

import android.app.PendingIntent
import com.example.domain.model.IslandEvent
import com.example.domain.model.LiveActivityKind
import com.example.domain.model.ProgressSegmentSpec
import com.example.ui.i18n.AppStringsEn
import com.example.ui.i18n.ServiceStrings
import java.util.Locale

/**
 * Parser determinístico para convertir notificaciones persistentes/en curso
 * de marcadores deportivos, seguimiento de paquetes o vuelos en Live Activities
 * visuales dedicadas dentro de Dot Island.
 */
object LiveActivityParser {

    private val sportsPackages = setOf(
        "com.sofascore.results",
        "com.fotmob.android",
        "com.flashscore.flashscore",
        "com.livescore",
        "com.espn.score_center",
        "com.besoccer.android",
        "com.onefootball.android",
        "com.marca.marcaapp",
        "com.dazn",
        "com.google.android.googlequicksearchbox",
    )

    private val deliveryPackages = setOf(
        "com.amazon.mShop.android.shopping",
        "es.amazon.mShop.android.shopping",
        "com.aliexpress.hd",
        "com.correos.correosapp",
        "com.dhl.mobile",
        "com.ups.mobile.android",
        "com.fedex.ida.android",
        "com.gls.package.tracker",
        "com.seurnext.app",
        "com.glovoapp.android",
        "com.ubereats.eats",
        "com.justeat.app.es",
        "com.wallapop",
        "com.vinted",
    )

    private val flightPackages = setOf(
        "com.flightradar24free",
        "com.flightaware.android.liveFlightTracker",
        "com.iberia.android",
        "com.ryanair.cheapflights",
        "com.vueling.android",
        "com.airbnb.android",
        "com.google.android.apps.walletnfcrel",
        "com.booking",
    )

    private val scoreLineRegex = Regex(
        """(?i)\b([A-Za-zÀ-ÿ0-9 .]{2,22}?)\s+(\d{1,2})\s*[-–:]\s*(\d{1,2})\s+([A-Za-zÀ-ÿ0-9 .]{2,22})\b""",
    )
    private val minuteOrPeriodRegex = Regex(
        """(?i)(?:\b(\d{1,3}(?:\+\d{1,2})?\s*['′])(?!\w)|\b(HT|FT|ET|Q[1-4]|P[1-3]|[12][ºª°]?\s*(?:P|T|M|Parte)|Descanso|Final)\b)""",
    )
    private val flightNumberRegex = Regex("""\b([A-Z]{2}\s?-?\d{3,4})\b""")
    private val airportRouteRegex = Regex("""\b([A-Z]{3})\s*(?:->|→|–|-|a|to)\s*([A-Z]{3})\b""")
    private val gateRegex = Regex("""(?i)(?:puerta|gate)\s*[:#]?\s*([A-Z]?\d{1,3}[A-Z]?)""")
    private val etaTimeRegex = Regex("""\b(\d{1,2}:\d{2})\b""")

    fun parse(
        packageName: String,
        appName: String,
        title: String,
        body: String,
        subText: String = "",
        progressFraction: Float? = null,
        progressSegments: List<ProgressSegmentSpec> = emptyList(),
        progressPoints: List<Float> = emptyList(),
        isIndeterminateProgress: Boolean = false,
        isOngoing: Boolean = false,
        contentIntent: PendingIntent? = null,
        sbnKey: String? = null,
        strings: ServiceStrings = AppStringsEn.service,
    ): IslandEvent.LiveActivityEvent? {
        val combined = listOf(title, body, subText)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
        if (combined.isBlank()) return null

        parseSports(
            packageName = packageName,
            appName = appName,
            title = title,
            body = body,
            combined = combined,
            isOngoing = isOngoing,
            contentIntent = contentIntent,
            sbnKey = sbnKey,
            strings = strings,
        )?.let { return it }

        parseFlight(
            packageName = packageName,
            appName = appName,
            title = title,
            body = body,
            combined = combined,
            progressFraction = progressFraction,
            progressSegments = progressSegments,
            progressPoints = progressPoints,
            isIndeterminateProgress = isIndeterminateProgress,
            isOngoing = isOngoing,
            contentIntent = contentIntent,
            sbnKey = sbnKey,
            strings = strings,
        )?.let { return it }

        parseDelivery(
            packageName = packageName,
            appName = appName,
            title = title,
            body = body,
            combined = combined,
            progressFraction = progressFraction,
            progressSegments = progressSegments,
            progressPoints = progressPoints,
            isIndeterminateProgress = isIndeterminateProgress,
            isOngoing = isOngoing,
            contentIntent = contentIntent,
            sbnKey = sbnKey,
            strings = strings,
        )?.let { return it }

        return null
    }

    private fun parseSports(
        packageName: String,
        appName: String,
        title: String,
        body: String,
        combined: String,
        isOngoing: Boolean,
        contentIntent: PendingIntent?,
        sbnKey: String?,
        strings: ServiceStrings,
    ): IslandEvent.LiveActivityEvent? {
        val match = scoreLineRegex.find(combined) ?: return null
        val lower = combined.lowercase(Locale.ROOT)
        val hasSportsHint = packageName in sportsPackages ||
            minuteOrPeriodRegex.containsMatchIn(combined) ||
            listOf("gol", "goal", "laliga", "champions", "nba", "f1", "partido", "match", "vs", "en vivo", "live")
                .any { it in lower }
        if (!hasSportsHint && !isOngoing) return null

        val teamA = match.groupValues[1].trim()
        val scoreA = match.groupValues[2].trim()
        val scoreB = match.groupValues[3].trim()
        val teamB = match.groupValues[4].trim()
        if (teamA.equals(teamB, ignoreCase = true)) return null

        val period = minuteOrPeriodRegex.find(combined)?.let { m ->
            m.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() }
                ?: m.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
        }?.trim() ?: if ("descanso" in lower) strings.liveBadgeHt else strings.liveBadgeLive
        val cleanSubtitle = body.ifBlank { title }.take(64)

        return IslandEvent.LiveActivityEvent(
            id = "live_sports_${packageName}_${teamA.take(6)}_${teamB.take(6)}",
            kind = LiveActivityKind.SPORTS,
            title = "$teamA $scoreA - $scoreB $teamB",
            subtitle = cleanSubtitle,
            primaryMetric = "$scoreA-$scoreB",
            secondaryTag = period.uppercase(Locale.ROOT),
            teamAName = teamA,
            teamAScore = scoreA,
            teamBName = teamB,
            teamBScore = scoreB,
            progress = null,
            statusBadge = period.uppercase(Locale.ROOT),
            appName = appName,
            packageName = packageName,
            sbnKey = sbnKey,
            contentIntent = contentIntent,
            isPersistent = true,
            isDemo = false,
        )
    }

    private fun parseFlight(
        packageName: String,
        appName: String,
        title: String,
        body: String,
        combined: String,
        progressFraction: Float?,
        progressSegments: List<ProgressSegmentSpec>,
        progressPoints: List<Float>,
        isIndeterminateProgress: Boolean,
        isOngoing: Boolean,
        contentIntent: PendingIntent?,
        sbnKey: String?,
        strings: ServiceStrings,
    ): IslandEvent.LiveActivityEvent? {
        val lower = combined.lowercase(Locale.ROOT)
        val hasFlightCode = flightNumberRegex.find(combined)?.groupValues?.getOrNull(1)
        val routeMatch = airportRouteRegex.find(combined)
        val hasFlightKeywords = packageName in flightPackages ||
            listOf("vuelo", "flight", "embarque", "boarding", "puerta", "gate", "aterrizaje", "terminal")
                .any { it in lower }

        if (!hasFlightKeywords || (hasFlightCode == null && routeMatch == null && !isOngoing)) return null

        val flightLabel = hasFlightCode?.replace(" ", "") ?: appName.uppercase(Locale.ROOT).take(6)
        val routeLabel = if (routeMatch != null) {
            "${routeMatch.groupValues[1]} → ${routeMatch.groupValues[2]}"
        } else {
            title.take(28)
        }
        val gate = gateRegex.find(combined)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)
        val eta = etaTimeRegex.find(combined)?.groupValues?.getOrNull(1)
        val badge = when {
            "embarcando" in lower || "boarding" in lower -> strings.liveBadgeBoarding
            "retras" in lower || "delay" in lower -> strings.liveBadgeDelayed
            "aterriz" in lower || "landed" in lower -> strings.liveBadgeLanded
            "en vuelo" in lower || "in flight" in lower -> strings.liveBadgeInFlight
            else -> strings.liveBadgeOnTime
        }

        return IslandEvent.LiveActivityEvent(
            id = "live_flight_${packageName}_${flightLabel.lowercase(Locale.ROOT)}",
            kind = LiveActivityKind.FLIGHT,
            title = if (routeMatch != null) "$flightLabel • $routeLabel" else routeLabel,
            subtitle = body.ifBlank { title }.take(68),
            primaryMetric = gate?.let { "${strings.liveGatePrefix}$it" } ?: (eta ?: flightLabel),
            secondaryTag = badge,
            progress = progressFraction?.coerceIn(0f, 1f),
            progressSegments = progressSegments,
            progressPoints = progressPoints,
            isIndeterminateProgress = isIndeterminateProgress,
            statusBadge = badge,
            appName = appName,
            packageName = packageName,
            sbnKey = sbnKey,
            contentIntent = contentIntent,
            isPersistent = true,
            isDemo = false,
        )
    }

    private fun parseDelivery(
        packageName: String,
        appName: String,
        title: String,
        body: String,
        combined: String,
        progressFraction: Float?,
        progressSegments: List<ProgressSegmentSpec>,
        progressPoints: List<Float>,
        isIndeterminateProgress: Boolean,
        isOngoing: Boolean,
        contentIntent: PendingIntent?,
        sbnKey: String?,
        strings: ServiceStrings,
    ): IslandEvent.LiveActivityEvent? {
        val lower = combined.lowercase(Locale.ROOT)
        val hasDeliveryKeywords = listOf(
            "en reparto", "out for delivery", "en camino", "llega hoy", "pedido", "paquete",
            "repartidor", "paradas", "stops away", "entregado", "tracking", "envío", "glovo", "rider",
        ).any { it in lower }

        if (!hasDeliveryKeywords && packageName !in deliveryPackages) return null
        if (packageName !in deliveryPackages && !isOngoing && progressFraction == null) return null

        val stageFraction = progressFraction?.coerceIn(0f, 1f) ?: when {
            "entregado" in lower || "delivered" in lower -> 1.0f
            "llegando" in lower || "cerca" in lower || "paradas" in lower -> 0.85f
            "en reparto" in lower || "out for delivery" in lower || "en camino" in lower -> 0.7f
            "enviado" in lower || "shipped" in lower || "en tránsito" in lower -> 0.45f
            else -> 0.25f
        }
        val pct = (stageFraction * 100f).toInt().coerceIn(5, 100)
        val eta = etaTimeRegex.find(combined)?.groupValues?.getOrNull(1)
        val badge = when {
            stageFraction >= 0.99f -> strings.liveBadgeDelivered
            "cerca" in lower || "paradas" in lower -> strings.liveBadgeNearby
            "reparto" in lower || "camino" in lower || "delivery" in lower -> strings.liveBadgeDelivering
            else -> strings.liveBadgeInTransit
        }
        val discriminant = (sbnKey ?: title.trim().lowercase(Locale.ROOT))
            .hashCode()
            .toUInt()
            .toString(16)

        return IslandEvent.LiveActivityEvent(
            id = "live_delivery_${packageName}_$discriminant",
            kind = LiveActivityKind.DELIVERY,
            title = title.ifBlank { strings.liveDeliveryOrderTitle(appName) }.take(38),
            subtitle = body.ifBlank { title }.take(68),
            primaryMetric = eta ?: "$pct%",
            secondaryTag = badge,
            progress = stageFraction,
            progressSegments = progressSegments,
            progressPoints = progressPoints,
            isIndeterminateProgress = isIndeterminateProgress,
            statusBadge = badge,
            appName = appName,
            packageName = packageName,
            sbnKey = sbnKey,
            contentIntent = contentIntent,
            isPersistent = true,
            isDemo = false,
        )
    }
}
