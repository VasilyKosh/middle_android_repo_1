package ru.yandexpraktikum.cardsanimation.compose

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import ru.yandexpraktikum.cardsanimation.gestures.SwipeDirection
import ru.yandexpraktikum.cardsanimation.gestures.SWIPE_THRESHOLD_DP
import ru.yandexpraktikum.cardsanimation.gestures.SwipeAction
import ru.yandexpraktikum.cardsanimation.gestures.detectSwipeAction
import ru.yandexpraktikum.cardsanimation.gestures.detectSwipeDirection
import ru.yandexpraktikum.cardsanimation.model.CardData

data class CardSwapAnimationState(
    val isAnimating: Boolean = false,
    val animationStep: Int = 0
)

private data class StackCard(val id: Int, val data: CardData)

/**
 * Метод для вычисления поворота карты в конкретной позиции
 */
fun calculateCardRotation(
    cardIndex: Int,
    cardCount: Int,
    isRotated: Boolean
): Float {
    if (cardCount <= 1) return 0f

    return if (isRotated) {
        val angleStep = 180f / (cardCount - 1)
        90f - (cardIndex * angleStep)
    } else {
        val angleStep = 45f / (cardCount - 1)
        22.5f - (cardIndex * angleStep)
    }
}

@Composable
fun AnimatedCardStack(cards: List<CardData>) {
    var displayedCards by remember(cards) {
        mutableStateOf(cards.mapIndexed { index, card -> StackCard(index, card) })
    }
    val cardCount = displayedCards.size
    var isRotated by remember { mutableStateOf(false) }
    var animationState by remember(cards) { mutableStateOf(CardSwapAnimationState()) }
    val animationProgress = remember(cards) { Animatable(0f) }

    LaunchedEffect(cards, animationState.isAnimating) {
        if (animationState.isAnimating) {
            animationState = CardSwapAnimationState(true, 1)
            animationProgress.snapTo(0f)
            animationProgress.animateTo(1f, tween(300))
            animationState = CardSwapAnimationState(true, 2)
            animationProgress.snapTo(0f)
            animationProgress.animateTo(1f, tween(300))
            animationState = CardSwapAnimationState(true, 3)
            animationProgress.snapTo(0f)
            animationProgress.animateTo(1f, tween(300))
            displayedCards = reorderCards(displayedCards)
            animationState = CardSwapAnimationState()
        }
    }

    Box(
        modifier = Modifier.pointerInput(cards) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (animationState.isAnimating) {
                    down.consume()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }.pointerInput(cards) {
            var dragOffset = Offset.Zero
            var swipeDirection: SwipeDirection? = null
            var acceptDrag = false

            detectDragGestures(
                onDragStart = {
                    dragOffset = Offset.Zero
                    swipeDirection = null
                    acceptDrag = !animationState.isAnimating
                },
                onDragEnd = {
                    swipeDirection?.let { Log.d("AnimatedCardStack", "Swipe: $it") }
                    val threshold = SWIPE_THRESHOLD_DP.dp.toPx()
                    if (acceptDrag && !animationState.isAnimating) {
                        when (detectSwipeAction(dragOffset.x, dragOffset.y, threshold)) {
                            SwipeAction.OPEN_CARDS -> isRotated = true
                            SwipeAction.CLOSE_CARDS -> isRotated = false
                            SwipeAction.REORDER_CARDS -> {
                                if (displayedCards.size > 1) {
                                    animationState = CardSwapAnimationState(true, 1)
                                }
                            }
                            null -> Unit
                        }
                    }
                    dragOffset = Offset.Zero
                    swipeDirection = null
                },
                onDragCancel = {
                    dragOffset = Offset.Zero
                    swipeDirection = null
                }
            ) { change, dragAmount ->
                change.consume()
                dragOffset += dragAmount
                swipeDirection = detectSwipeDirection(dragOffset.x, dragOffset.y)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        displayedCards.forEachIndexed { i, card ->
            key(card.id) {
                val finalIndex = if (i == 0) cardCount - 1 else i - 1
                val targetIndex = if (animationState.animationStep == 3) finalIndex else i

                AnimatedCard(
                    cardIndex = i,
                    targetRotation = calculateCardRotation(targetIndex, cardCount, isRotated),
                    cardData = card.data,
                    animationState = animationState,
                    animationProgress = animationProgress,
                    onClick = { if (!animationState.isAnimating) isRotated = !isRotated }
                )
            }
        }
    }
}

fun <T> reorderCards(cards: List<T>): List<T> {
    return if (cards.isEmpty()) cards else cards.drop(1) + cards.first()
}