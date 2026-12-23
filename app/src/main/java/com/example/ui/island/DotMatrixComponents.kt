package com.example.ui.island

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.example.domain.model.ProgressSegmentSpec
import com.example.domain.model.TurnDirection
import com.example.ui.theme.NothingGrayDim
import com.example.ui.theme.NothingWhite
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DotMatrixEqualizer(
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    enableAnimation: Boolean = true,
    spectrumBands: List<Float> = emptyList(),
) {
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val hasRealBands = isPlaying && spectrumBands.isNotEmpty()
    val active = isPlaying && enableAnimation && !reducedMotion && !hasRealBands
    val phase = if (active) {
        val transition = rememberInfiniteTransition(label = "eq")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "eq_phase",
        )
        animated
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val cols = 6
        val rows = 5
        val stepX = size.width / cols
        val stepY = size.height / rows
        val radius = (minOf(stepX, stepY) * 0.30f).coerceAtLeast(1.25f)

        for (c in 0 until cols) {
            val activeRows = when {
                hasRealBands -> {
                    val level = spectrumBands.getOrElse(c) { 0.15f }.coerceIn(0.08f, 1f)
                    (1 + (level * (rows - 1))).toInt().coerceIn(1, rows)
                }
                !isPlaying -> if (c % 2 == 0) 2 else 1
                !active -> if (c % 2 == 0) 3 else 2
                else -> {
                    val primaryWave = sin(phase + c * 1.12f) * 0.5f + 0.5f
                    val secondaryHarmonic = sin(phase * 2f - c * 0.7f) * 0.25f + 0.25f
                    val combined = (primaryWave * 0.72f + secondaryHarmonic * 0.28f).coerceIn(0f, 1f)
                    (1 + (combined * (rows - 1))).toInt().coerceIn(1, rows)
                }
            }
            for (r in 0 until rows) {
                val rowFromBottom = rows - 1 - r
                val isLit = rowFromBottom < activeRows
                val isPeakTip = isLit && rowFromBottom == activeRows - 1 && activeRows >= 3
                val center = Offset(stepX * (c + 0.5f), stepY * (r + 0.5f))
                if (isPeakTip && (active || hasRealBands)) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.26f),
                        radius = radius * 1.85f,
                        center = center,
                    )
                }
                drawCircle(
                    color = when {
                        isPeakTip || (isLit && rowFromBottom == rows - 1) -> accentColor
                        isLit -> NothingWhite
                        else -> NothingGrayDim.copy(alpha = 0.28f)
                    },
                    radius = if (isPeakTip) radius * 1.12f else radius,
                    center = center,
                )
            }
        }
    }
}

@Composable
fun DotMatrixWaveform(
    amplitude: Float,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    enableAnimation: Boolean = true,
) {
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val animate = isActive && enableAnimation && !reducedMotion
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "wave")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 860, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wave_phase",
        )
        animated
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val cols = 13
        val rows = 5
        val stepX = size.width / cols
        val stepY = size.height / rows
        val radius = (minOf(stepX, stepY) * 0.30f).coerceAtLeast(1.2f)
        val centerRow = rows / 2
        val midCol = (cols - 1) / 2f

        for (c in 0 until cols) {
            val envelope = if (isActive) {
                val shape = 1f - abs(c - midCol) / (midCol + 1.2f)
                val pulse = if (animate) {
                    0.42f + 0.58f * (sin(phase + c * 0.78f) * 0.5f + 0.5f)
                } else {
                    0.75f
                }
                (amplitude.coerceIn(0.18f, 1f) * shape * pulse).coerceIn(0.15f, 1f)
            } else {
                0.15f
            }
            val spread = (envelope * 2.45f).toInt()
            for (r in 0 until rows) {
                val dist = abs(r - centerRow)
                val lit = dist <= spread
                val isCenter = dist == 0
                val isEdgePeak = lit && dist == spread && spread >= 2
                drawCircle(
                    color = when {
                        lit && (isCenter || isEdgePeak) -> accentColor
                        lit -> NothingWhite
                        else -> NothingGrayDim.copy(alpha = 0.24f)
                    },
                    radius = if (lit && isCenter) radius * 1.08f else radius,
                    center = Offset(stepX * (c + 0.5f), stepY * (r + 0.5f)),
                )
            }
        }
    }
}

@Composable
fun DotMatrixProgressBar(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    dotCount: Int = 24,
    onSeek: ((Float) -> Unit)? = null,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val interactiveModifier = if (onSeek != null) {
        modifier
            .pointerInput(onSeek) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onSeek((offset.x / w).coerceIn(0f, 1f))
                }
            }
            .pointerInput(onSeek) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onSeek((change.position.x / w).coerceIn(0f, 1f))
                }
            }
    } else {
        modifier
    }
    Canvas(modifier = interactiveModifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val count = dotCount.coerceAtLeast(8)
        val stepX = size.width / count
        val radius = (minOf(stepX * 0.34f, size.height * 0.36f)).coerceAtLeast(1.5f)
        val litDots = (clamped * count).toInt().coerceIn(0, count - 1)

        for (i in 0 until count) {
            val isHead = i == litDots && clamped > 0f
            val isLit = i < litDots
            val center = Offset(stepX * (i + 0.5f), size.height / 2f)
            if (isHead) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.28f),
                    radius = radius * 2.0f,
                    center = center,
                )
            }
            drawCircle(
                color = when {
                    isHead -> accentColor
                    isLit -> NothingWhite
                    else -> NothingGrayDim.copy(alpha = 0.34f)
                },
                radius = if (isHead) radius * 1.38f else radius,
                center = center,
            )
        }
    }
}

@Composable
fun DotMatrixLedPulse(
    color: Color,
    isPulsing: Boolean,
    showHalo: Boolean,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val effectivePulsing = isPulsing && !reducedMotion
    val pulse = if (effectivePulsing) {
        val transition = rememberInfiniteTransition(label = "led")
        val animated by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "led_pulse",
        )
        animated
    } else {
        1f
    }

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val c = Offset(size.width / 2f, size.height / 2f)
        val coreR = minOf(size.width, size.height) * 0.27f
        if (showHalo && effectivePulsing) {
            drawCircle(
                color = color.copy(alpha = 0.16f * pulse),
                radius = minOf(size.width, size.height) * (0.44f + 0.14f * pulse),
                center = c,
            )
            drawCircle(
                color = color.copy(alpha = 0.30f * pulse),
                radius = minOf(size.width, size.height) * (0.34f + 0.10f * pulse),
                center = c,
            )
        }
        drawCircle(
            color = if (effectivePulsing) color.copy(alpha = 0.68f + 0.32f * pulse) else color,
            radius = coreR,
            center = c,
        )
    }
}

@Composable
fun DotMatrixCircularRing(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    dots: Int = 24,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val ringR = minOf(size.width, size.height) * 0.39f
        val dotR = (ringR * 0.115f).coerceAtLeast(1.3f)
        val lit = (clamped * dots).toInt()

        for (i in 0 until dots) {
            val angle = (-PI / 2.0) + (2.0 * PI * i / dots)
            val x = cx + (cos(angle) * ringR).toFloat()
            val y = cy + (sin(angle) * ringR).toFloat()
            val center = Offset(x, y)
            val isHead = i == lit && clamped in 0.01f..0.99f
            val isLit = i < lit
            if (isHead) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.28f),
                    radius = dotR * 2.1f,
                    center = center,
                )
            }
            drawCircle(
                color = when {
                    isHead -> accentColor
                    isLit -> NothingWhite
                    else -> NothingGrayDim.copy(alpha = 0.28f)
                },
                radius = if (isHead) dotR * 1.45f else dotR,
                center = center,
            )
        }
    }
}

@Composable
fun DotMatrixTurnGlyph(
    direction: TurnDirection,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val grid = when (direction) {
        TurnDirection.RIGHT -> listOf(
            "0001000",
            "0000100",
            "0111110",
            "0100010",
            "0100100",
            "0100000",
            "0100000",
        )
        TurnDirection.LEFT -> listOf(
            "0001000",
            "0010000",
            "0111110",
            "0100010",
            "0010010",
            "0000010",
            "0000010",
        )
        TurnDirection.STRAIGHT -> listOf(
            "0001000",
            "0011100",
            "0101010",
            "0001000",
            "0001000",
            "0001000",
            "0001000",
        )
        TurnDirection.UTURN -> listOf(
            "0011100",
            "0100010",
            "0100010",
            "0100010",
            "1110010",
            "0100010",
            "0000010",
        )
        TurnDirection.ARRIVE -> listOf(
            "0011100",
            "0100010",
            "0101010",
            "0100010",
            "0011100",
            "0001000",
            "0011100",
        )
    }

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val rows = 7
        val cols = 7
        val stepX = size.width / cols
        val stepY = size.height / rows
        val radius = (minOf(stepX, stepY) * 0.31f).coerceAtLeast(1.2f)

        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in 0 until cols) {
                val lit = rowStr[c] == '1'
                val isTip = lit && r <= 1
                drawCircle(
                    color = when {
                        isTip -> accentColor
                        lit -> NothingWhite
                        else -> NothingGrayDim.copy(alpha = 0.16f)
                    },
                    radius = radius,
                    center = Offset(stepX * (c + 0.5f), stepY * (r + 0.5f)),
                )
            }
        }
    }
}

private class DotPointBufferHolder {
    var coords: FloatArray = FloatArray(0)
}

@Composable
fun DotMatrixGridBackdrop(
    modifier: Modifier = Modifier,
    dotColor: Color = NothingGrayDim.copy(alpha = 0.22f),
    spacingPx: Float = 30f,
) {
    val safeSpacing = spacingPx.coerceAtLeast(12f)
    val bufferHolder = remember { DotPointBufferHolder() }
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeWidth = 2.4f
        }
    }
    paint.color = dotColor.toArgb()

    Canvas(modifier = modifier) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas
        val cols = (size.width / safeSpacing).toInt().coerceIn(1, 140)
        val rows = (size.height / safeSpacing).toInt().coerceIn(1, 220)
        val neededFloats = (cols + 1) * (rows + 1) * 2
        if (bufferHolder.coords.size < neededFloats) {
            bufferHolder.coords = FloatArray(neededFloats)
        }
        val buf = bufferHolder.coords
        var idx = 0
        for (x in 0..cols) {
            val px = x * safeSpacing + safeSpacing * 0.5f
            if (px > size.width) break
            for (y in 0..rows) {
                val py = y * safeSpacing + safeSpacing * 0.5f
                if (py > size.height) break
                if (idx + 1 < buf.size) {
                    buf[idx++] = px
                    buf[idx++] = py
                }
            }
        }
        if (idx >= 2) {
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawPoints(buf, 0, idx, paint)
            }
        }
    }
}

@Composable
fun DotMatrixSegmentedProgressBar(
    progress: Float?,
    segments: List<ProgressSegmentSpec>,
    points: List<Float>,
    isIndeterminate: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val marqueePhase = if (isIndeterminate && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "seg_indet")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "seg_indet_phase",
        )
        animated
    } else {
        0.35f
    }

    Canvas(modifier = modifier) {
        if (size.width <= 4f || size.height <= 2f) return@Canvas
        val trackHeight = (size.height * 0.42f).coerceIn(3f, 6f)
        val centerY = size.height / 2f
        val topY = centerY - trackHeight / 2f
        val gapPx = 3f
        val clampedProgress = progress?.coerceIn(0f, 1f) ?: 0f

        val resolvedSegments = if (segments.isNotEmpty()) {
            segments
        } else {
            listOf(ProgressSegmentSpec(weight = 1f, colorArgb = null))
        }
        val totalLen = resolvedSegments.sumOf { it.weight.coerceAtLeast(0.01f).toDouble() }.toFloat().coerceAtLeast(0.01f)
        val totalGap = gapPx * (resolvedSegments.size - 1).coerceAtLeast(0)
        val usableWidth = (size.width - totalGap).coerceAtLeast(4f)

        var cursorX = 0f
        var accFrac = 0f
        for (segment in resolvedSegments) {
            val segFrac = (segment.weight.coerceAtLeast(0.01f) / totalLen)
            val segW = usableWidth * segFrac
            val segColor = segment.colorArgb?.let { Color(it) } ?: accentColor
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            drawRoundRect(
                color = NothingGrayDim.copy(alpha = 0.28f),
                topLeft = Offset(cursorX, topY),
                size = Size(segW, trackHeight),
                cornerRadius = corner,
            )

            if (isIndeterminate) {
                val segStart = accFrac
                val segEnd = accFrac + segFrac
                val bandStart = marqueePhase - 0.18f
                val bandEnd = marqueePhase + 0.18f
                val overlapStart = maxOf(segStart, bandStart)
                val overlapEnd = minOf(segEnd, bandEnd)
                if (overlapEnd > overlapStart) {
                    val localStart = ((overlapStart - segStart) / segFrac).coerceIn(0f, 1f)
                    val localEnd = ((overlapEnd - segStart) / segFrac).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = segColor,
                        topLeft = Offset(cursorX + segW * localStart, topY),
                        size = Size((segW * (localEnd - localStart)).coerceAtLeast(2f), trackHeight),
                        cornerRadius = corner,
                    )
                }
            } else if (clampedProgress > accFrac) {
                val fillRatio = ((clampedProgress - accFrac) / segFrac).coerceIn(0f, 1f)
                drawRoundRect(
                    color = segColor,
                    topLeft = Offset(cursorX, topY),
                    size = Size((segW * fillRatio).coerceAtLeast(2f), trackHeight),
                    cornerRadius = corner,
                )
            }

            cursorX += segW + gapPx
            accFrac += segFrac
        }

        // Milestone markers
        if (size.width > 0f) {
            val markerOuterR = (trackHeight * 0.95f).coerceAtLeast(3.5f)
            val markerInnerR = (trackHeight * 0.45f).coerceAtLeast(1.8f)
            for (pt in points) {
                val clampedPt = pt.coerceIn(0f, 1f)
                val px = computeMilestoneMarkerX(
                    progressFraction = clampedPt,
                    trackWidthPx = size.width,
                    markerRadiusPx = markerOuterR,
                )
                val reached = !isIndeterminate && clampedProgress >= clampedPt
                drawCircle(
                    color = if (reached) accentColor.copy(alpha = 0.34f) else NothingGrayDim.copy(alpha = 0.35f),
                    radius = markerOuterR,
                    center = Offset(px, centerY),
                )
                drawCircle(
                    color = if (reached) NothingWhite else NothingGrayDim.copy(alpha = 0.85f),
                    radius = markerInnerR,
                    center = Offset(px, centerY),
                )
            }
        }
    }
}

internal fun computeMilestoneMarkerX(
    progressFraction: Float,
    trackWidthPx: Float,
    markerRadiusPx: Float,
): Float {
    val safeWidth = if (trackWidthPx.isFinite()) trackWidthPx.coerceAtLeast(0f) else 0f
    val safeRadius = if (markerRadiusPx.isFinite()) markerRadiusPx.coerceAtLeast(0f) else 0f
    if (safeWidth <= safeRadius * 2f) return safeWidth / 2f
    val clampedPt = if (progressFraction.isFinite()) progressFraction.coerceIn(0f, 1f) else 0f
    return (clampedPt * safeWidth).coerceIn(safeRadius, safeWidth - safeRadius)
}

@Composable
fun ClassicAudioVisualizerBars(
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    enableAnimation: Boolean = true,
    spectrumBands: List<Float> = emptyList(),
) {
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val hasRealBands = isPlaying && spectrumBands.isNotEmpty()
    val active = isPlaying && enableAnimation && !reducedMotion && !hasRealBands
    val phase = if (active) {
        val transition = rememberInfiniteTransition(label = "bars_eq")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 980, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "bars_eq_phase",
        )
        animated
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val barCount = 6
        val slotW = size.width / barCount
        val barW = (slotW * 0.56f).coerceAtLeast(2f)
        val corner = CornerRadius(barW / 2f, barW / 2f)

        for (i in 0 until barCount) {
            val level = when {
                hasRealBands -> spectrumBands.getOrElse(i) { 0.18f }.coerceIn(0.14f, 1f)
                !isPlaying -> if (i % 2 == 0) 0.24f else 0.16f
                !active -> if (i % 2 == 0) 0.55f else 0.35f
                else -> {
                    val primary = sin(phase + i * 1.05f) * 0.5f + 0.5f
                    val secondary = cos(phase * 1.7f - i * 0.65f) * 0.22f + 0.22f
                    (primary * 0.74f + secondary * 0.26f).coerceIn(0.18f, 1f)
                }
            }
            val barH = (size.height * level).coerceAtLeast(barW)
            val leftX = slotW * i + (slotW - barW) / 2f
            val topY = size.height - barH
            drawRoundRect(
                color = if (level >= 0.68f && isPlaying) accentColor else NothingWhite.copy(alpha = if (isPlaying) 0.9f else 0.5f),
                topLeft = Offset(leftX, topY),
                size = Size(barW, barH),
                cornerRadius = corner,
            )
        }
    }
}

