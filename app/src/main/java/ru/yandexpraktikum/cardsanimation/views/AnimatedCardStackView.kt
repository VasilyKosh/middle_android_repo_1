package ru.yandexpraktikum.cardsanimation.views

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.widget.FrameLayout
import ru.yandexpraktikum.cardsanimation.gestures.SwipeDirection
import ru.yandexpraktikum.cardsanimation.gestures.SWIPE_THRESHOLD_DP
import ru.yandexpraktikum.cardsanimation.gestures.SwipeAction
import ru.yandexpraktikum.cardsanimation.gestures.detectSwipeAction
import ru.yandexpraktikum.cardsanimation.gestures.detectSwipeDirection
import ru.yandexpraktikum.cardsanimation.model.CardData

class AnimatedCardStackView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var cardDataList: List<CardData> = emptyList()
    private val cards = mutableListOf<AnimatedCardView>()
    private var isRotated = false
    private var horizontalDragOffset = 0f
    private var verticalDragOffset = 0f
    private var isDragging = false
    private var isFling = false
    private var swipeDirection: SwipeDirection? = null

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(event: MotionEvent): Boolean = true

            override fun onScroll(
                firstEvent: MotionEvent?,
                currentEvent: MotionEvent,
                distanceX: Float,
                distanceY: Float
            ): Boolean {
                isDragging = true
                horizontalDragOffset -= distanceX
                verticalDragOffset -= distanceY
                swipeDirection = detectSwipeDirection(horizontalDragOffset, verticalDragOffset)
                return true
            }

            override fun onFling(
                firstEvent: MotionEvent?,
                currentEvent: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                isFling = true
                return true
            }
        }
    ).apply {
        setIsLongpressEnabled(false)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            horizontalDragOffset = 0f
            verticalDragOffset = 0f
            isDragging = false
            isFling = false
            swipeDirection = null
        }
        // Считываем события и над кликабельными картами, не отбирая обычные нажатия.
        gestureDetector.onTouchEvent(event)
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP && (isDragging || isFling)) {
            swipeDirection?.let { Log.d("AnimatedCardStackView", "Swipe: $it") }
            handleDragEnd()
        }
        if (event.actionMasked == MotionEvent.ACTION_UP ||
            event.actionMasked == MotionEvent.ACTION_CANCEL
        ) {
            horizontalDragOffset = 0f
            verticalDragOffset = 0f
            isDragging = false
            isFling = false
            swipeDirection = null
        }
        return handled
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        return isDragging || super.onInterceptTouchEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        super.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP && !isDragging) {
            performClick()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun handleDragEnd() {
        val threshold = SWIPE_THRESHOLD_DP * resources.displayMetrics.density
        when (detectSwipeAction(horizontalDragOffset, verticalDragOffset, threshold)) {
            SwipeAction.OPEN_CARDS, SwipeAction.CLOSE_CARDS -> {
                val target = verticalDragOffset < 0
                if (isRotated != target) {
                    isRotated = target
                    updateCardRotations(animate = true)
                }
            }
            SwipeAction.REORDER_CARDS -> {
                if (cards.size > 1) {
                    startCardSwapAnimation(cards.first())
                }
            }
            null -> Unit
        }
    }

    fun setCards(newCardDataList: List<CardData>) {
        cardDataList = newCardDataList
        isRotated = false
        setupCards()
    }

    private fun setupCards() {
        clearCards()
        cardDataList.forEachIndexed { index, cardData ->
            val cardView = AnimatedCardView(context).apply {
                setCardData(cardData)
                setStackPosition(index)
                setOnClickListener {
                    isRotated = !isRotated
                    updateCardRotations(animate = true)
                }
            }
            cards.add(cardView)
            val density = resources.displayMetrics.density
            addView(cardView, LayoutParams((100 * density).toInt(), (160 * density).toInt()))
        }
        updateCardPositions()
        updateCardRotations(animate = false)
    }

    private fun clearCards() {
        cards.clear()
        removeAllViews()
    }

    private fun updateCardPositions() {
        val cardWidth = 100f * resources.displayMetrics.density
        val cardHeight = 160f * resources.displayMetrics.density
        val sharedX = width / 2f - cardWidth / 2f
        val sharedY = height / 2f - cardHeight / 2f

        cards.forEach { cardView ->
            cardView.x = sharedX
            cardView.y = sharedY
        }
    }

    private fun updateCardRotations(animate: Boolean) {
        val cardCount = cards.size
        cards.forEachIndexed { index, cardView ->
            val baseRotation = if (cardCount > 1) {
                val angleStep = 45f / (cardCount - 1)
                22.5f - (index * angleStep)
            } else {
                0f
            }

            val targetRotation = if (isRotated && cardCount > 1) {
                val angleStep = 180f / (cardCount - 1)
                90f - (index * angleStep)
            } else {
                baseRotation
            }

            if (animate) {
                cardView.animateToRotation(targetRotation)
            } else {
                cardView.rotation = targetRotation
            }
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) {
            updateCardPositions()
        }
    }

    private fun startCardSwapAnimation(bottomCard: AnimatedCardView) {
        // TODO: [Задание 5] Добавьте анимацию перетасовки карт
        // На данном этапе просто быстро двигаем нижнюю карту наверх
        cardDataList = reorderCards(cardDataList)
        setupCards()
    }

    // Простая функция перестановки карт
    fun reorderCards(cards: List<CardData>): List<CardData> {
        return cards.drop(1) + cards.first()
    }
}