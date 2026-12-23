package ru.yandexpraktikum.cardsanimation.gestures

import kotlin.math.abs

internal enum class SwipeDirection {
    VERTICAL,
    HORIZONTAL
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
