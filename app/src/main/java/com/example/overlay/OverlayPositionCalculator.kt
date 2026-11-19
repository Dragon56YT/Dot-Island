package com.example.overlay

import kotlin.math.roundToInt

data class OverlayPositionResult(
    val xPx: Int,
    val yPx: Int,
    val maxAvailableWidthDp: Float,
    val maxAvailableHeightDp: Float,
)

object OverlayPositionCalculator {

    fun calculate(
        displayWidthPx: Int,
        displayHeightPx: Int,
        density: Float,
        verticalOffsetDp: Float,
        horizontalOffsetDp: Float,
        compactHeightDp: Float,
        cutoutTopRectCenterY: Int?,
        cutoutTopRectCenterX: Int?,
        cutoutTopRectHeight: Int,
        cutoutTopRectBottom: Int? = null,
        safeInsetTop: Int,
        statusBarTopInset: Int,
        navigationBarBottomInset: Int,
        isLandscape: Boolean,
        anchorBelowStatusBar: Boolean = false,
        isExpanded: Boolean = false,
        expandBelowCamera: Boolean = true,
    ): OverlayPositionResult {
        val safeDensity = density.coerceAtLeast(1f)
        val safeWidthPx = displayWidthPx.coerceAtLeast((320f * safeDensity).roundToInt())
        val safeHeightPx = displayHeightPx.coerceAtLeast((320f * safeDensity).roundToInt())

        val pillHeightPx = (compactHeightDp * safeDensity).roundToInt().coerceAtLeast(1)
        val manualOffsetYPx = (verticalOffsetDp * safeDensity).roundToInt()
        val manualOffsetXPx = (horizontalOffsetDp * safeDensity).roundToInt()
        val minTopMarginPx = (4f * safeDensity).roundToInt()

        val statusBarClearancePx = (
            statusBarTopInset.takeIf { it > 0 }
                ?: safeInsetTop.takeIf { it > 0 }
                ?: (28f * safeDensity).roundToInt()
            ) + minTopMarginPx

        val compactBaseTopPx = when {
            anchorBelowStatusBar -> statusBarClearancePx
            !isLandscape && cutoutTopRectHeight > 0 && cutoutTopRectCenterY != null -> {
                (cutoutTopRectCenterY - pillHeightPx / 2).coerceAtLeast(minTopMarginPx)
            }
            !isLandscape && safeInsetTop > 0 -> {
                val centeredInInset = safeInsetTop / 2 - pillHeightPx / 2
                if (centeredInInset >= minTopMarginPx) centeredInInset else (safeInsetTop + minTopMarginPx)
            }
            statusBarTopInset > 0 -> {
                // On devices without a top cutout (tablets, bezel phones, or landscape),
                // place the capsule cleanly below the status bar to avoid covering system icons.
                statusBarTopInset + minTopMarginPx
            }
            else -> (8f * safeDensity).roundToInt()
        }

        val cutoutBottomPx = when {
            cutoutTopRectBottom != null && cutoutTopRectBottom > 0 -> cutoutTopRectBottom
            cutoutTopRectHeight > 0 && cutoutTopRectCenterY != null -> cutoutTopRectCenterY + cutoutTopRectHeight / 2
            safeInsetTop > 0 -> safeInsetTop
            else -> 0
        }
        val expandedClearancePx = (6f * safeDensity).roundToInt()
        val baseTopPx = if (
            isExpanded &&
            expandBelowCamera &&
            !anchorBelowStatusBar &&
            !isLandscape &&
            cutoutBottomPx > 0
        ) {
            maxOf(compactBaseTopPx, cutoutBottomPx + expandedClearancePx)
        } else {
            compactBaseTopPx
        }

        val minTopYPx = when {
            anchorBelowStatusBar && statusBarTopInset > 0 -> statusBarTopInset + (2f * safeDensity).roundToInt()
            isExpanded && expandBelowCamera && !isLandscape && cutoutBottomPx > 0 -> cutoutBottomPx + (2f * safeDensity).roundToInt()
            else -> 0
        }
        val maxTopYPx = (safeHeightPx / 3).coerceAtLeast(minTopYPx.coerceAtLeast(minTopMarginPx))
        val finalYPx = (baseTopPx + manualOffsetYPx).coerceIn(minTopYPx, maxTopYPx)

        // Align horizontally with the front camera cutout center in portrait when slightly off-center,
        // while keeping within safe screen boundaries.
        val cutoutCenterOffsetPx = if (!isLandscape && cutoutTopRectHeight > 0 && cutoutTopRectCenterX != null) {
            cutoutTopRectCenterX - (safeWidthPx / 2)
        } else {
            0
        }
        val maxHorizontalShiftPx = (safeWidthPx / 6).coerceAtLeast(0)
        val finalXPx = (cutoutCenterOffsetPx + manualOffsetXPx).coerceIn(-maxHorizontalShiftPx, maxHorizontalShiftPx)

        val totalWidthDp = safeWidthPx / safeDensity
        val usableVerticalPx = (safeHeightPx - finalYPx - navigationBarBottomInset - (16f * safeDensity).roundToInt())
            .coerceAtLeast((140f * safeDensity).roundToInt())
        val maxWidthDp = (totalWidthDp - 16f).coerceIn(220f, 440f)
        val maxHeightDp = (usableVerticalPx / safeDensity).coerceIn(140f, 420f)

        return OverlayPositionResult(
            xPx = finalXPx,
            yPx = finalYPx,
            maxAvailableWidthDp = maxWidthDp,
            maxAvailableHeightDp = maxHeightDp,
        )
    }
}
