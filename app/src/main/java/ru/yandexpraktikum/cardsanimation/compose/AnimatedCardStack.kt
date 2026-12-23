package ru.yandexpraktikum.cardsanimation.compose

import android.util.Log
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import ru.yandexpraktikum.cardsanimation.gestures.SwipeDirection
import ru.yandexpraktikum.cardsanimation.gestures.detectSwipeDirection
import ru.yandexpraktikum.cardsanimation.model.CardData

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
    val cardCount = cards.size
    var isRotated by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.pointerInput(Unit) {
            var dragOffset = Offset.Zero
            var swipeDirection: SwipeDirection? = null

            detectDragGestures(
                onDragStart = {
                    dragOffset = Offset.Zero
                    swipeDirection = null
                },
                onDragEnd = {
                    swipeDirection?.let { Log.d("AnimatedCardStack", "Swipe: $it") }
                    // TODO: [Задания 3 и 4] Добавьте обработку свайпа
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
        cards.forEachIndexed { i, cardData ->
            key(cardData.imageResId) {
                val targetRotation = calculateCardRotation(i, cardCount, isRotated)

                AnimatedCard(
                    cardIndex = i,
                    targetRotation = targetRotation,
                    cardData = cardData,
                    onClick = { isRotated = !isRotated }
                    // TODO: [Задание 5] Здесь добавьте параметры анимации карты
                )
            }
        }
    }
}

// Простая функция перестановки карт
fun reorderCards(cards: List<CardData>): List<CardData> {
    return cards.drop(1) + cards.first()
}