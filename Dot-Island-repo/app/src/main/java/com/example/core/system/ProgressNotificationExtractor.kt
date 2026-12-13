package com.example.core.system

import android.app.Notification
import android.content.Context
import android.os.Build
import android.os.Bundle
import com.example.domain.model.ProgressSegmentSpec

data class ExtractedProgressInfo(
    val progress: Float? = null,
    val progressSegments: List<ProgressSegmentSpec> = emptyList(),
    val progressPoints: List<Float> = emptyList(),
    val isIndeterminate: Boolean = false,
) {
    val fraction: Float?
        get() = progress

    val segments: List<ProgressSegmentSpec>
        get() = progressSegments

    val points: List<Float>
        get() = progressPoints

    val hasAnyProgress: Boolean
        get() = progress != null || progressSegments.isNotEmpty() || isIndeterminate
}

/**
 * Extracts unified progress metadata from standard Android notifications as well as
 * Android 16 (API 36) Live Updates (`Notification.ProgressStyle`), reading segments,
 * milestone points, and indeterminate state safely via `recoverBuilder` and Bundle extras.
 */
object ProgressNotificationExtractor {

    fun normalize(
        progress: Int,
        maxProgress: Int,
        isIndeterminate: Boolean = false,
        rawSegments: List<Pair<Int, Int?>> = emptyList(),
        rawPoints: List<Int> = emptyList(),
    ): ExtractedProgressInfo {
        val normalizedFraction = when {
            maxProgress > 0 && progress >= 0 -> (progress.toFloat() / maxProgress.toFloat()).coerceIn(0f, 1f)
            isIndeterminate -> 0.5f
            else -> null
        }

        val validSegments = rawSegments.filter { it.first > 0 }
        val totalWeight = validSegments.sumOf { it.first }.toFloat()
        val normalizedSegments = if (totalWeight > 0f) {
            validSegments.map { (weight, colorArgb) ->
                ProgressSegmentSpec(
                    weight = (weight.toFloat() / totalWeight).coerceIn(0f, 1f),
                    colorArgb = colorArgb,
                )
            }
        } else {
            emptyList()
        }

        val denom = maxProgress.takeIf { it > 0 }?.toFloat() ?: 100f
        val normalizedPoints = rawPoints
            .map { (it.toFloat() / denom).coerceIn(0f, 1f) }
            .sorted()
            .distinct()

        return ExtractedProgressInfo(
            progress = normalizedFraction,
            progressSegments = normalizedSegments,
            progressPoints = normalizedPoints,
            isIndeterminate = isIndeterminate,
        )
    }

    fun extract(
        notification: Notification?,
        extras: Bundle?,
        context: Context? = null,
    ): ExtractedProgressInfo {
        if (notification == null && extras == null) return ExtractedProgressInfo()

        val standardMax = extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0
        val api36Max = extras?.getInt("android.progressMax", 0) ?: 0
        val maxProgress = standardMax.takeIf { it > 0 } ?: api36Max
        val curProgress = if (extras?.containsKey(Notification.EXTRA_PROGRESS) == true) {
            extras.getInt(Notification.EXTRA_PROGRESS, -1)
        } else if (extras?.containsKey("android.progress") == true) {
            extras.getInt("android.progress", -1)
        } else {
            -1
        }
        var indeterminate = (extras?.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false) == true) ||
            (extras?.getBoolean("android.progressIndeterminate", false) == true)

        var progressFraction: Float? = if (maxProgress > 0 && curProgress in 0..maxProgress) {
            (curProgress.toFloat() / maxProgress.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }

        val segments = mutableListOf<ProgressSegmentSpec>()
        val points = mutableListOf<Float>()

        // 1. Inspect Android 16 Notification.ProgressStyle instance via Notification.Builder.recoverBuilder
        val styleTemplate = extras?.getString("android.template").orEmpty()
        val isProgressStyleTemplate = styleTemplate.contains("ProgressStyle", ignoreCase = true)

        if (Build.VERSION.SDK_INT >= 36 && notification != null) {
            extractFromApi36StyleReflection(
                context = context,
                notification = notification,
                extras = extras,
                outSegments = segments,
                outPoints = points,
                onProgressFraction = { fraction ->
                    if (progressFraction == null) progressFraction = fraction
                },
                onIndeterminate = { ind ->
                    if (ind) indeterminate = true
                },
            )
        }

        // 2. Fallback / direct Bundle extraction (Android 16 Parcelable Bundles + Float/Int arrays)
        var bundleTotalSegmentWeight = 0f
        if (segments.isEmpty() && extras != null) {
            bundleTotalSegmentWeight = extractSegmentsFromBundle(extras, segments)
        }
        if (points.isEmpty() && extras != null) {
            val effectivePointMax = maxProgress.takeIf { it > 0 }
                ?: bundleTotalSegmentWeight.takeIf { it > 0f }?.toInt()
                ?: 100
            extractPointsFromBundle(extras, effectivePointMax, points)
        }
        if (progressFraction == null && extras != null && curProgress >= 0 && bundleTotalSegmentWeight > 0f) {
            progressFraction = (curProgress.toFloat() / bundleTotalSegmentWeight).coerceIn(0f, 1f)
        }

        if (isProgressStyleTemplate && segments.isEmpty() && progressFraction != null) {
            segments += ProgressSegmentSpec(weight = 1f)
        }

        return ExtractedProgressInfo(
            progress = progressFraction,
            progressSegments = segments.toList(),
            progressPoints = points.sorted().distinct(),
            isIndeterminate = indeterminate,
        )
    }

    private fun extractFromApi36StyleReflection(
        context: Context?,
        notification: Notification,
        extras: Bundle?,
        outSegments: MutableList<ProgressSegmentSpec>,
        outPoints: MutableList<Float>,
        onProgressFraction: (Float) -> Unit,
        onIndeterminate: (Boolean) -> Unit,
    ) {
        runCatching {
            val styleClass = Class.forName("android.app.Notification\$ProgressStyle")
            val recoveredStyle = if (context != null) {
                runCatching {
                    val builder = Notification.Builder.recoverBuilder(context, notification)
                    val style = builder.javaClass.getMethod("getStyle").invoke(builder)
                    if (style != null && styleClass.isInstance(style)) style else null
                }.getOrNull()
            } else {
                null
            } ?: extras?.let {
                runCatching {
                    @Suppress("DEPRECATION")
                    val styleObj = it.get("android.style")
                    if (styleObj != null && styleClass.isInstance(styleObj)) styleObj else null
                }.getOrNull()
            }

            val styleInstance = recoveredStyle ?: return

            runCatching {
                (styleClass.getMethod("isProgressIndeterminate").invoke(styleInstance) as? Boolean) == true
            }.getOrNull()?.let(onIndeterminate)

            val progressVal = runCatching {
                (styleClass.getMethod("getProgress").invoke(styleInstance) as? Number)?.toFloat()
            }.getOrNull()
            val maxVal = runCatching {
                (styleClass.getMethod("getProgressMax").invoke(styleInstance) as? Number)?.toFloat()
            }.getOrNull()
            if (progressVal != null && maxVal != null && maxVal > 0f) {
                onProgressFraction((progressVal / maxVal).coerceIn(0f, 1f))
            }

            val rawSegments = runCatching {
                styleClass.getMethod("getProgressSegments").invoke(styleInstance) as? List<*>
            }.getOrNull().orEmpty()
            var totalSegmentLength = 0f
            val parsedSegs = rawSegments.mapNotNull { segObj ->
                if (segObj == null) return@mapNotNull null
                val len = runCatching {
                    (segObj.javaClass.getMethod("getLength").invoke(segObj) as? Number)?.toFloat()
                }.getOrNull() ?: return@mapNotNull null
                if (len <= 0f) return@mapNotNull null
                val color = runCatching {
                    (segObj.javaClass.getMethod("getColor").invoke(segObj) as? Number)?.toInt()
                }.getOrNull()?.takeIf { it != 0 }
                totalSegmentLength += len
                len to color
            }
            if (totalSegmentLength > 0f) {
                parsedSegs.forEach { (len, color) ->
                    outSegments += ProgressSegmentSpec(
                        weight = (len / totalSegmentLength).coerceIn(0.02f, 1f),
                        colorArgb = color,
                    )
                }
            }

            val effectiveMax = maxVal?.takeIf { it > 0f } ?: totalSegmentLength.takeIf { it > 0f } ?: 100f
            val rawPoints = runCatching {
                styleClass.getMethod("getProgressPoints").invoke(styleInstance) as? List<*>
            }.getOrNull().orEmpty()
            rawPoints.forEach { ptObj ->
                if (ptObj == null) return@forEach
                val pos = runCatching {
                    (ptObj.javaClass.getMethod("getPosition").invoke(ptObj) as? Number)?.toFloat()
                }.getOrNull() ?: return@forEach
                outPoints += (pos / effectiveMax).coerceIn(0f, 1f)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSegmentsFromBundle(
        extras: Bundle,
        outSegments: MutableList<ProgressSegmentSpec>,
    ): Float {
        val rawObj = extras.get("android.progressSegments") ?: extras.get("dotisland.progressSegments")
        when (rawObj) {
            is List<*> -> {
                val parsed = rawObj.mapNotNull { item ->
                    val b = item as? Bundle ?: return@mapNotNull null
                    val len = when {
                        b.containsKey("length") -> b.getInt("length", 0).toFloat()
                        b.containsKey("weight") -> b.getFloat("weight", 0f)
                        else -> 0f
                    }
                    if (!len.isFinite() || len <= 0f) return@mapNotNull null
                    val color = (if (b.containsKey("colorInt")) b.getInt("colorInt", 0) else b.getInt("color", 0))
                        .takeIf { it != 0 }
                    len to color
                }
                val total = parsed.sumOf { it.first.toDouble() }.toFloat()
                if (total > 0f) {
                    parsed.forEach { (len, color) ->
                        outSegments += ProgressSegmentSpec(weight = len / total, colorArgb = color)
                    }
                    return total
                }
            }
            is FloatArray -> {
                val total = rawObj.filter { it.isFinite() && it > 0f }.sum()
                if (total > 0f) {
                    val colors = extras.getIntArray("android.progressSegmentColors")
                        ?: extras.getIntArray("dotisland.progressSegmentColors")
                    rawObj.forEachIndexed { idx, w ->
                        if (w.isFinite() && w > 0f) {
                            val c = colors?.getOrNull(idx)?.takeIf { it != 0 }
                            outSegments += ProgressSegmentSpec(weight = w / total, colorArgb = c)
                        }
                    }
                    return total
                }
            }
            is IntArray -> {
                val total = rawObj.filter { it > 0 }.sum().toFloat()
                if (total > 0f) {
                    val colors = extras.getIntArray("android.progressSegmentColors")
                        ?: extras.getIntArray("dotisland.progressSegmentColors")
                    rawObj.forEachIndexed { idx, w ->
                        if (w > 0) {
                            val c = colors?.getOrNull(idx)?.takeIf { it != 0 }
                            outSegments += ProgressSegmentSpec(weight = w / total, colorArgb = c)
                        }
                    }
                    return total
                }
            }
        }
        return 0f
    }

    @Suppress("DEPRECATION")
    private fun extractPointsFromBundle(
        extras: Bundle,
        maxProgress: Int,
        outPoints: MutableList<Float>,
    ) {
        val rawObj = extras.get("android.progressPoints") ?: extras.get("dotisland.progressPoints")
        val denom = maxProgress.takeIf { it > 0 }?.toFloat() ?: 100f
        when (rawObj) {
            is List<*> -> {
                rawObj.forEach { item ->
                    val b = item as? Bundle ?: return@forEach
                    if (b.containsKey("position")) {
                        val pos = b.getInt("position", -1)
                        if (pos >= 0) {
                            outPoints += (pos.toFloat() / denom).coerceIn(0f, 1f)
                        }
                    }
                }
            }
            is FloatArray -> {
                rawObj.forEach { p ->
                    if (p.isFinite()) {
                        val normalized = if (p > 1f && maxProgress > 0) p / maxProgress.toFloat() else p
                        outPoints += normalized.coerceIn(0f, 1f)
                    }
                }
            }
            is IntArray -> {
                rawObj.forEach { p ->
                    outPoints += (p.toFloat() / denom).coerceIn(0f, 1f)
                }
            }
        }
    }
}
