package ru.yandexpraktikum.cardsanimation.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ru.yandexpraktikum.cardsanimation.model.CardData
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedCard(
    cardIndex: Int,
    cardData: CardData,
    targetRotation: Float,
    animationState: CardSwapAnimationState = CardSwapAnimationState(),
    animationProgress: Animatable<Float, AnimationVector1D>,
    onClick: () -> Unit
) {
    val rotation = remember { Animatable(targetRotation) }
    LaunchedEffect(targetRotation, animationState.animationStep) {
        if (!animationState.isAnimating || animationState.animationStep == 3) {
            rotation.animateTo(targetRotation, tween(durationMillis = 300))
        }
    }
    val movingCard = animationState.isAnimating && cardIndex == 0
    val initialRotation = remember(movingCard) { rotation.value }
    val radians = Math.toRadians(initialRotation.toDouble())
    val distance = with(LocalDensity.current) { 50.dp.toPx() }
    val frontCard = movingCard && animationState.animationStep >= 2

    Card(
        modifier = Modifier
            .size(width = 100.dp, height = 160.dp)
            .zIndex(if (frontCard) 1000f else cardIndex.toFloat())
            .graphicsLayer {
                val translationFraction = if (movingCard) {
                    when (animationState.animationStep) {
                        1 -> animationProgress.value
                        2 -> 1f - animationProgress.value
                        else -> 0f
                    }
                } else {
                    0f
                }
                rotationZ = rotation.value
                translationX = distance * cos(radians).toFloat() * translationFraction
                translationY = distance * sin(radians).toFloat() * translationFraction
                transformOrigin = TransformOrigin(0.5f, 1.0f)
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = (4 + cardIndex).dp
        )
    ) {
        Image(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(cardData.imageResId),
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
    }
}