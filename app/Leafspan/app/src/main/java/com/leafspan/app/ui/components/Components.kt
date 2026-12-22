package com.leafspan.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.ui.theme.LeafDark
import com.leafspan.app.ui.theme.LeafGreen
import com.leafspan.app.ui.theme.LeafMint
import kotlinx.coroutines.delay

/** Shrinks slightly with a small bounce while the element is pressed. */
@Composable
fun Modifier.pressScale(source: InteractionSource, pressedScale: Float = 0.95f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Fades in and slides up when it first appears. [index] staggers items one after another. */
@Composable
fun FadeSlideIn(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 80L)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(450)) +
            slideInVertically(tween(450, easing = FastOutSlowInEasing)) { it / 5 },
    ) {
        content()
    }
}

/** Small leaf mark plus the app name, as in the home screen header. */
@Composable
fun LeafspanWordmark(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Eco, contentDescription = null, tint = LeafGreen, modifier = Modifier.size(26.dp))
        Spacer(Modifier.size(6.dp))
        Text("Leafspan", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LeafDark)
    }
}

/** Rounded mint tile holding an icon, used in the guide and quick shortcuts. */
@Composable
fun IconTile(icon: ImageVector, size: Dp = 56.dp, tint: Color = LeafGreen, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(LeafMint),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/**
 * Circular logo used on the splash screen.
 * [leafProgress] and [textProgress] go from 0 to 1 and drive the intro animation.
 */
@Composable
fun LogoCircle(
    leafProgress: Float = 1f,
    textProgress: Float = 1f,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(240.dp)
            .clip(CircleShape)
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Eco,
                contentDescription = null,
                tint = LeafGreen,
                modifier = Modifier
                    .size(84.dp)
                    .graphicsLayer {
                        val s = 0.3f + 0.7f * leafProgress
                        scaleX = s
                        scaleY = s
                        rotationZ = (1f - leafProgress) * -45f
                        alpha = leafProgress.coerceIn(0f, 1f)
                    },
            )
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.graphicsLayer {
                    alpha = textProgress
                    translationY = (1f - textProgress) * 30f
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Leafspan", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = LeafDark)
                Text(
                    "Early Plant Disease Detector",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
