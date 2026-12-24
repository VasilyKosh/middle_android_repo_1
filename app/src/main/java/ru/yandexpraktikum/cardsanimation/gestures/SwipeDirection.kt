package ru.yandexpraktikum.cardsanimation.gestures

import kotlin.math.abs

internal enum class SwipeDirection {
    VERTICAL,
    HORIZONTAL
}

internal const val SWIPE_THRESHOLD_DP = 50f

internal enum class SwipeAction {
    OPEN_CARDS,
    CLOSE_CARDS,
    REORDER_CARDS
}

internal fun detectSwipeDirection(
    horizontalMovement: Float,
    verticalMovement: Float
): SwipeDirection? {
    return when {
        abs(verticalMovement) > abs(horizontalMovement) -> SwipeDirection.VERTICAL
        abs(horizontalMovement) > abs(verticalMovement) -> SwipeDirection.HORIZONTAL
        else -> null
    }
}

internal fun verticalSwipeTarget(
    horizontalMovement: Float,
    verticalDragOffset: Float,
    threshold: Float
): Boolean? {
    if (detectSwipeDirection(horizontalMovement, verticalDragOffset) != SwipeDirection.VERTICAL) {
        return null
    }

    return when {
        verticalDragOffset < -threshold -> true
        verticalDragOffset > threshold -> false
        else -> null
    }
}

internal fun detectSwipeAction(
    horizontalDragOffset: Float,
    verticalDragOffset: Float,
    threshold: Float
): SwipeAction? {
    return when (detectSwipeDirection(horizontalDragOffset, verticalDragOffset)) {
        SwipeDirection.VERTICAL -> when (verticalSwipeTarget(horizontalDragOffset, verticalDragOffset, threshold)) {
            true -> SwipeAction.OPEN_CARDS
            false -> SwipeAction.CLOSE_CARDS
            null -> null
        }
        SwipeDirection.HORIZONTAL ->
            if (abs(horizontalDragOffset) > threshold) SwipeAction.REORDER_CARDS else null
        null -> null
    }
}
