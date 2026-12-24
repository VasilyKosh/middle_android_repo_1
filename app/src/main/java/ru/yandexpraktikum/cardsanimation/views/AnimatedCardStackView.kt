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
    private var isAnimating = false
    private var animationStep = 0
    private var blockTouchSequence = false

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
            blockTouchSequence = isAnimating
            horizontalDragOffset = 0f
            verticalDragOffset = 0f
            isDragging = false
            isFling = false
            swipeDirection = null
        }
        if (blockTouchSequence) {
            if (event.actionMasked == MotionEvent.ACTION_UP ||
                event.actionMasked == MotionEvent.ACTION_CANCEL
            ) {
                blockTouchSequence = false
            }
            return true
        }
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
        if (isAnimating) return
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
        cancelCardSwap()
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
                    if (!isAnimating) {
                        isRotated = !isRotated
                        updateCardRotations(animate = true)
                    }
                }
            }
            cards.add(cardView)
            val density = resources.displayMetrics.density
            addView(cardView, LayoutParams((100 * density).toInt(), (160 * density).toInt()))
        }
        updateCardRotations(animate = false)
    }

    private fun clearCards() {
        cards.clear()
        removeAllViews()
    }

    private fun updateCardPositions() {
        cards.forEach { cardView ->
            val left = (width - cardView.measuredWidth) / 2
            val top = (height - cardView.measuredHeight) / 2
            cardView.layout(left, top, left + cardView.measuredWidth, top + cardView.measuredHeight)
        }
    }

    private fun updateCardRotations(animate: Boolean) {
        cards.forEachIndexed { index, cardView ->
            val targetRotation = calculateFinalRotation(index)
            if (animate) {
                cardView.animateToRotation(targetRotation)
            } else {
                cardView.rotation = targetRotation
            }
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        updateCardPositions()
    }

    private fun startCardSwapAnimation(bottomCard: AnimatedCardView) {
        if (isAnimating || cards.size < 2) return
        isAnimating = true
        animationStep = 1
        cards.forEach { it.cancelAnimations() }
        bottomCard.moveCardRight {
            animationStep = 2
            bringCardToFront(bottomCard)
            bottomCard.moveCardToTop {
                animationStep = 3
                cardDataList = reorderCards(cardDataList)
                cards.add(cards.removeAt(0))
                animateAllCardsToFinalPositions()
            }
        }
    }

    private fun bringCardToFront(card: AnimatedCardView) {
        card.bringToFront()
        card.setStackPosition(cards.size)
    }

    private fun animateAllCardsToFinalPositions() {
        var completed = 0
        cards.forEachIndexed { index, card ->
            card.adjustToFinalPosition(calculateFinalRotation(index)) {
                completed++
                if (completed == cards.size) finalizeCardPositions()
            }
        }
    }

    private fun calculateFinalRotation(index: Int): Float {
        if (cards.size <= 1) return 0f
        val spread = if (isRotated) 180f else 45f
        return spread / 2f - index * spread / (cards.size - 1)
    }

    private fun finalizeCardPositions() {
        cards.forEachIndexed { index, card ->
            card.translationX = 0f
            card.translationY = 0f
            card.rotation = calculateFinalRotation(index)
            card.setStackPosition(index)
            card.bringToFront()
        }
        animationStep = 0
        isAnimating = false
    }

    private fun cancelCardSwap() {
        if (!isAnimating) return
        cards.forEach { it.cancelAnimations() }
        finalizeCardPositions()
    }

    override fun onDetachedFromWindow() {
        cancelCardSwap()
        super.onDetachedFromWindow()
    }

    fun reorderCards(cards: List<CardData>): List<CardData> {
        return cards.drop(1) + cards.first()
    }
}