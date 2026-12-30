package com.leafspan.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leafspan.app.ui.components.FadeSlideIn
import com.leafspan.app.ui.components.drawSquareFrame
import com.leafspan.app.ui.components.pressScale
import com.leafspan.app.data.PlantChoice
import com.leafspan.app.ui.components.PlantPicker
import com.leafspan.app.ui.theme.InkSoft
import com.leafspan.app.ui.theme.LeafGreen

/** How much of the crop area's width the square takes up. */
private const val FRAME_FRACTION = 0.86f
private const val MAX_ZOOM = 5f

/**
 * Lets the user move and zoom the photo under a fixed square, then crops exactly what is inside it.
 * Used for photos from the phone's camera and from the gallery.
 */
@Composable
fun CropScreen(photo: Bitmap, onCancel: () -> Unit, onCropped: (Bitmap) -> Unit) {
    val image = remember(photo) { photo.asImageBitmap() }
    val iw = photo.width.toFloat()
    val ih = photo.height.toFloat()

    var area by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // The square and the scale at which the photo exactly covers it
    val side = minOf(area.width, area.height) * FRAME_FRACTION
    val baseScale = if (side > 0f) side / minOf(iw, ih) else 1f
    val scale = baseScale * zoom

    // Keeps the photo covering the whole square so there are no empty edges
    fun clamp(o: Offset, sc: Float): Offset {
        val maxX = ((iw * sc - side) / 2f).coerceAtLeast(0f)
        val maxY = ((ih * sc - side) / 2f).coerceAtLeast(0f)
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    fun cropToSquare(): Bitmap {
        val sidePx = side / scale
        val left = iw / 2f - sidePx / 2f - offset.x / scale
        val top = ih / 2f - sidePx / 2f - offset.y / scale
        val s = sidePx.toInt().coerceIn(1, minOf(photo.width, photo.height))
        val l = left.toInt().coerceIn(0, photo.width - s)
        val t = top.toInt().coerceIn(0, photo.height - s)
        return Bitmap.createBitmap(photo, l, t, s, s)
    }

    val cancelSource = remember { MutableInteractionSource() }
    val useSource = remember { MutableInteractionSource() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LeafGreen)
            }
            Text("Adjust Photo", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }

        FadeSlideIn(0, Modifier.fillMaxWidth()) {
            Text(
                "Drag and pinch so the leaf fills the square",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                textAlign = TextAlign.Center,
                color = InkSoft,
                fontSize = 13.sp,
            )
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { area = it }
                    .pointerInput(side, photo) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(1f, MAX_ZOOM)
                            val ratio = newZoom / zoom
                            zoom = newZoom
                            offset = clamp(offset * ratio + pan, baseScale * newZoom)
                        }
                    },
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                withTransform({
                    translate(cx + offset.x, cy + offset.y)
                    scale(scale, scale, pivot = Offset.Zero)
                }) {
                    drawImage(
                        image,
                        topLeft = Offset(-iw / 2f, -ih / 2f),
                    )
                }
                drawSquareFrame(cx - side / 2f, cy - side / 2f, side)
            }
        }

        PlantPicker()

        FadeSlideIn(2, Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    interactionSource = cancelSource,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .pressScale(cancelSource),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
                Button(
                    onClick = { onCropped(cropToSquare()) },
                    enabled = PlantChoice.selected != null,
                    interactionSource = useSource,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .pressScale(useSource),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LeafGreen),
                ) {
                    Text("Use Photo", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}