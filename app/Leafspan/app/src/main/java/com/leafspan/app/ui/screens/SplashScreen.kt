package com.leafspan.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.leafspan.app.ui.components.LogoCircle
import com.leafspan.app.ui.theme.LeafGreen
import com.leafspan.app.ui.theme.LeafMint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Logo intro: the circle pops in, the leaf spins and grows into place, a ring ripples
 * outward, then the name and tagline rise in. After about 2.2 seconds it moves on to Home.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val circle = remember { Animatable(0f) }
    val leaf = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            circle.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
        }
        launch {
            delay(250)
            leaf.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow))
        }
        launch {
            delay(300)
            ring.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing))
        }
        launch {
            delay(750)
            text.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        }
        delay(2200)
        onFinished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LeafMint))),
        contentAlignment = Alignment.Center,
    ) {
        // Ripple ring that expands and fades behind the logo
        Box(
            Modifier
                .size(240.dp)
                .graphicsLayer {
                    val s = 1f + ring.value * 0.5f
                    scaleX = s
                    scaleY = s
                    alpha = (1f - ring.value) * 0.5f
                }
                .border(3.dp, LeafGreen, CircleShape),
        )
        LogoCircle(
            leafProgress = leaf.value,
            textProgress = text.value,
            modifier = Modifier.graphicsLayer {
                val s = circle.value
                scaleX = s
                scaleY = s
                alpha = s.coerceIn(0f, 1f)
            },
        )
    }
}
