package ru.yandexpraktikum.cardsanimation.views

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.cardview.widget.CardView
import ru.yandexpraktikum.cardsanimation.R
import ru.yandexpraktikum.cardsanimation.model.CardData

class AnimatedCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    val cardView: CardView
    private val cardImageView: ImageView
    private var rotationAnimator: ObjectAnimator? = null
    private var movementAnimator: AnimatorSet? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.card_view, this, true)

        cardView = this.getChildAt(0) as CardView
        cardImageView = findViewById(R.id.cardImage)

        pivotX = width / 2f
        pivotY = height.toFloat()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        pivotX = w / 2f
        pivotY = h.toFloat()
    }

    fun setCardData(cardData: CardData) {
        cardImageView.setImageResource(cardData.imageResId)
    }

    fun setStackPosition(index: Int) {
        val stackElevation = (4 + index).toFloat() * resources.displayMetrics.density
        elevation = stackElevation
        cardView.cardElevation = stackElevation
    }

    fun animateToRotation(targetRotation: Float, duration: Long = 300) {
        rotationAnimator?.cancel()
        rotationAnimator = ObjectAnimator.ofFloat(this, View.ROTATION, rotation, targetRotation).apply {
            this.duration = duration
            start()
        }
    }

    fun cancelAnimations() {
        movementAnimator?.cancel()
        movementAnimator = null
        rotationAnimator?.cancel()
        rotationAnimator = null
    }

    fun moveCardRight(onComplete: () -> Unit) {
        val distance = 50f * resources.displayMetrics.density
        val radians = Math.toRadians(rotation.toDouble())
        animateTranslation(
            distance * kotlin.math.cos(radians).toFloat(),
            distance * kotlin.math.sin(radians).toFloat(),
            onComplete
        )
    }

    fun moveCardToTop(onComplete: () -> Unit) {
        animateTranslation(0f, 0f, onComplete)
    }

    private fun animateTranslation(targetX: Float, targetY: Float, onComplete: () -> Unit) {
        movementAnimator?.cancel()
        movementAnimator = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(this@AnimatedCardView, View.TRANSLATION_X, targetX),
                ObjectAnimator.ofFloat(this@AnimatedCardView, View.TRANSLATION_Y, targetY)
            )
            duration = 300
            addListener(completionListener(onComplete))
            start()
        }
    }

    fun adjustToFinalPosition(finalRotation: Float, onComplete: () -> Unit) {
        rotationAnimator?.cancel()
        rotationAnimator = ObjectAnimator.ofFloat(this, View.ROTATION, finalRotation).apply {
            duration = 300
            addListener(completionListener(onComplete))
            start()
        }
    }

    private fun completionListener(onComplete: () -> Unit): AnimatorListenerAdapter {
        return object : AnimatorListenerAdapter() {
            private var cancelled = false

            override fun onAnimationCancel(animation: Animator) {
                cancelled = true
            }

            override fun onAnimationEnd(animation: Animator) {
                if (!cancelled) onComplete()
            }
        }
    }

    override fun onDetachedFromWindow() {
        cancelAnimations()
        super.onDetachedFromWindow()
    }
} 