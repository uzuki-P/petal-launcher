package dev.uzukip.launcher.ui.drawer

import dev.uzukip.launcher.model.GestureAction

internal object DrawerDragMath {
    const val OPEN_PROGRESS_THRESHOLD = 0.22f
    const val FLING_VELOCITY_THRESHOLD_DP_PER_SEC = 320f
    const val MIN_FLING_PROGRESS = 0.03f
    const val MIN_TRAVEL_DP = 220f
    const val MAX_TRAVEL_DP = 360f
    const val TRAVEL_HEIGHT_FRACTION = 0.38f

    fun isDrawerGestureAction(action: GestureAction): Boolean =
        action == GestureAction.OPEN_DRAWER || action == GestureAction.OPEN_SEARCH

    fun computeTravelPx(
        containerHeightPx: Float,
        minTravelPx: Float,
        maxTravelPx: Float
    ): Float = (containerHeightPx * TRAVEL_HEIGHT_FRACTION).coerceIn(minTravelPx, maxTravelPx)

    fun dragDistanceToProgress(upwardDragPx: Float, travelPx: Float): Float {
        if (travelPx <= 0f) return 0f
        return (upwardDragPx / travelPx).coerceIn(0f, 1f)
    }

    fun shouldOpenDrawerOnRelease(
        progress: Float,
        velocityYPxPerSec: Float,
        flingVelocityThresholdPxPerSec: Float
    ): Boolean {
        val upwardFling = velocityYPxPerSec <= -flingVelocityThresholdPxPerSec
        val downwardFling = velocityYPxPerSec >= flingVelocityThresholdPxPerSec
        return when {
            upwardFling && progress >= MIN_FLING_PROGRESS -> true
            downwardFling -> false
            else -> progress >= OPEN_PROGRESS_THRESHOLD
        }
    }
}
