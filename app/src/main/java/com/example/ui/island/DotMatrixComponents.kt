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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import com.example.domain.model.TurnDirection
import com.example.ui.theme.NothingGrayDim
import com.example.ui.theme.NothingWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DotMatrixEqualizer(
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    enableAnimation: Boolean = true,
) {
    val active = isPlaying && enableAnimation
    val phase = if (active) {
        val transition = rememberInfiniteTransition(label = "eq")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "eq_phase",
        )
        animated
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val cols = 5
        val rows = 5
        val stepX = size.width / cols
        val stepY = size.height / rows
        val radius = (minOf(stepX, stepY) * 0.28f).coerceAtLeast(1.2f)

        for (c in 0 until cols) {
            val activeRows = if (!active) {
                if (c % 2 == 0) 2 else 1
            } else {
                val wave = sin(phase + c * 1.15f) * 0.5f + 0.5f
                (1 + (wave * (rows - 1))).toInt().coerceIn(1, rows)
            }
            for (r in 0 until rows) {
                val rowFromBottom = rows - 1 - r
                val isLit = rowFromBottom < activeRows
                val dotColor = when {
                    isLit && rowFromBottom == rows - 1 -> accentColor
                    isLit -> NothingWhite
                    else -> NothingGrayDim.copy(alpha = 0.35f)
                }
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset(stepX * (c + 0.5f), stepY * (r + 0.5f)),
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
    val animate = isActive && enableAnimation
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "wave")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wave_phase",
        )
        animated
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val cols = 9
        val rows = 5
        val stepX = size.width / cols
        val stepY = size.height / rows
        val radius = (minOf(stepX, stepY) * 0.28f).coerceAtLeast(1.2f)
        val centerRow = rows / 2

        for (c in 0 until cols) {
            val envelope = if (isActive) {
                val shape = 1f - kotlin.math.abs(c - 4) / 4.5f
                val pulse = if (animate) {
                    0.45f + 0.55f * (sin(phase + c * 0.85f) * 0.5f + 0.5f)
                } else {
                    0.75f
                }
                (amplitude.coerceIn(0.15f, 1f) * shape * pulse).coerceIn(0.15f, 1f)
            } else {
                0.15f
            }
            val spread = (envelope * 2.4f).toInt()
            for (r in 0 until rows) {
                val dist = kotlin.math.abs(r - centerRow)
                val lit = dist <= spread
                drawCircle(
                    color = when {
                        lit && dist == 0 -> accentColor
                        lit -> NothingWhite
                        else -> NothingGrayDim.copy(alpha = 0.28f)
                    },
                    radius = radius,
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
    dotCount: Int = 22,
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
        val count = dotCount.coerceAtLeast(6)
        val stepX = size.width / count
        val radius = (minOf(stepX * 0.34f, size.height * 0.42f)).coerceAtLeast(1.5f)
        val litDots = (clamped * count).toInt()

        for (i in 0 until count) {
            val isHead = i == litDots && clamped > 0f && clamped < 1f
            val isLit = i < litDots
            drawCircle(
                color = when {
                    isHead -> accentColor
                    isLit -> NothingWhite
                    else -> NothingGrayDim.copy(alpha = 0.38f)
                },
                radius = if (isHead) radius * 1.28f else radius,
                center = Offset(stepX * (i + 0.5f), size.height / 2f),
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
    val pulse = if (isPulsing) {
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
        val c = Offset(size.width / 2f, size.height / 2f)
        val coreR = minOf(size.width, size.height) * 0.28f
        if (showHalo && isPulsing) {
            drawCircle(
                color = color.copy(alpha = 0.28f * pulse),
                radius = minOf(size.width, size.height) * (0.36f + 0.14f * pulse),
                center = c,
            )
        }
        drawCircle(
            color = if (isPulsing) color.copy(alpha = 0.65f + 0.35f * pulse) else color,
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
    dots: Int = 16,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val ringR = minOf(size.width, size.height) * 0.38f
        val dotR = (ringR * 0.14f).coerceAtLeast(1.4f)
        val lit = (clamped * dots).toInt()

        for (i in 0 until dots) {
            val angle = (-PI / 2.0) + (2.0 * PI * i / dots)
            val x = cx + (cos(angle) * ringR).toFloat()
            val y = cy + (sin(angle) * ringR).toFloat()
            val isHead = i == lit && clamped in 0.01f..0.99f
            val isLit = i < lit
            drawCircle(
                color = when {
                    isHead -> accentColor
                    isLit -> NothingWhite
                    else -> NothingGrayDim.copy(alpha = 0.32f)
                },
                radius = if (isHead) dotR * 1.35f else dotR,
                center = Offset(x, y),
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

@Composable
fun DotMatrixGridBackdrop(
    modifier: Modifier = Modifier,
    dotColor: Color = NothingGrayDim.copy(alpha = 0.24f),
    spacingPx: Float = 26f,
) {
    Canvas(modifier = modifier) {
        val cols = (size.width / spacingPx).toInt().coerceAtLeast(1)
        val rows = (size.height / spacingPx).toInt().coerceAtLeast(1)
        for (x in 0..cols) {
            for (y in 0..rows) {
                drawCircle(
                    color = dotColor,
                    radius = 1.25f,
                    center = Offset(x * spacingPx + spacingPx * 0.5f, y * spacingPx + spacingPx * 0.5f),
                )
            }
        }
    }
}
