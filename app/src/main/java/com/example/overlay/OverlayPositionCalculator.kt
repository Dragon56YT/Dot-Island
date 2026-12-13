package com.example.overlay

import android.view.Gravity
import android.view.Surface
import com.example.data.prefs.LandscapeBehavior
import com.example.domain.model.CutoutDockSide
import kotlin.math.roundToInt

data class OverlayPositionResult(
    val xPx: Int,
    val yPx: Int,
    val maxAvailableWidthDp: Float,
    val maxAvailableHeightDp: Float,
    val gravity: Int = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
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
        landscapeBehavior: LandscapeBehavior = LandscapeBehavior.HIDE,
        cutoutLeftWidth: Int = 0,
        cutoutRightWidth: Int = 0,
        cutoutSideCenterY: Int? = null,
        displayRotation: Int = Surface.ROTATION_0,
        cutoutDockSide: CutoutDockSide = CutoutDockSide.CENTER,
        rotationDegrees: Int? = null,
    ): OverlayPositionResult {
        val safeDensity = density.coerceAtLeast(1f)
        val safeWidthPx = displayWidthPx.coerceAtLeast((320f * safeDensity).roundToInt())
        val safeHeightPx = displayHeightPx.coerceAtLeast((320f * safeDensity).roundToInt())

        val pillHeightPx = (compactHeightDp * safeDensity).roundToInt().coerceAtLeast(1)
        val manualOffsetYPx = (verticalOffsetDp * safeDensity).roundToInt()
        val manualOffsetXPx = (horizontalOffsetDp * safeDensity).roundToInt()
        val minTopMarginPx = (4f * safeDensity).roundToInt()

        val effectiveRotation = when (rotationDegrees) {
            90 -> Surface.ROTATION_90
            270 -> Surface.ROTATION_270
            180 -> Surface.ROTATION_180
            0 -> Surface.ROTATION_0
            else -> displayRotation
        }

        // Landscape side-cutout docking mode
        if (isLandscape && landscapeBehavior == LandscapeBehavior.MOVE_SIDE_CUTOUT) {
            val sideInset = maxOf(cutoutLeftWidth, cutoutRightWidth)
            val dockPaddingPx = (8f * safeDensity).roundToInt()
            val resolvedSide = when {
                cutoutRightWidth > cutoutLeftWidth -> CutoutDockSide.RIGHT
                cutoutLeftWidth > cutoutRightWidth -> CutoutDockSide.LEFT
                cutoutDockSide != CutoutDockSide.CENTER -> cutoutDockSide
                effectiveRotation == Surface.ROTATION_270 -> CutoutDockSide.RIGHT
                effectiveRotation == Surface.ROTATION_90 -> CutoutDockSide.LEFT
                else -> CutoutDockSide.LEFT
            }
            @Suppress("RtlHardcoded")
            val dockGravity = if (resolvedSide == CutoutDockSide.RIGHT) {
                Gravity.TOP or Gravity.RIGHT
            } else {
                Gravity.TOP or Gravity.LEFT
            }
            val sideBaseY = if (!isExpanded && cutoutSideCenterY != null && cutoutSideCenterY > 0) {
                (cutoutSideCenterY - pillHeightPx / 2).coerceAtLeast(minTopMarginPx)
            } else if (statusBarTopInset > 0) {
                statusBarTopInset + minTopMarginPx
            } else {
                (10f * safeDensity).roundToInt()
            }
            val maxDockY = (safeHeightPx / 3).coerceAtLeast(sideBaseY)
            val finalDockY = (sideBaseY + manualOffsetYPx).coerceIn(minTopMarginPx, maxDockY)
            val baseDockX = if (sideInset > 0) sideInset + dockPaddingPx else (12f * safeDensity).roundToInt()
            val maxDockX = (safeWidthPx / 4).coerceAtLeast(baseDockX)
            val signedOffsetX = if (resolvedSide == CutoutDockSide.RIGHT) -manualOffsetXPx else manualOffsetXPx
            val finalDockX = (baseDockX + signedOffsetX).coerceIn(dockPaddingPx, maxDockX)

            val usableHeightPx = (safeHeightPx - finalDockY - navigationBarBottomInset - (12f * safeDensity).roundToInt())
                .coerceAtLeast((140f * safeDensity).roundToInt())
            val maxWidthDp = ((safeWidthPx - sideInset) / safeDensity - 24f).coerceIn(220f, 380f)
            val maxHeightDp = (usableHeightPx / safeDensity).coerceIn(140f, 340f)
            return OverlayPositionResult(
                xPx = finalDockX,
                yPx = finalDockY,
                maxAvailableWidthDp = maxWidthDp,
                maxAvailableHeightDp = maxHeightDp,
                gravity = dockGravity,
            )
        }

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
            statusBarTopInset > 0 -> statusBarTopInset + minTopMarginPx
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
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
        )
    }
}
