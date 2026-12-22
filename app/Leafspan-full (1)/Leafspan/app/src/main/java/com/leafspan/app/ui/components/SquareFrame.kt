package com.leafspan.app.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val FrameAccent = Color(0xFF81C784)

/** Dims everything outside a square and draws its border with thicker corner marks. */
fun DrawScope.drawSquareFrame(left: Float, top: Float, side: Float) {
    val radius = CornerRadius(16.dp.toPx())

    val shade = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(0f, 0f, size.width, size.height))
        addRoundRect(RoundRect(left, top, left + side, top + side, radius))
    }
    drawPath(shade, Color.Black.copy(alpha = 0.55f))

    drawRoundRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(side, side),
        cornerRadius = radius,
        style = Stroke(width = 2.dp.toPx()),
    )

    val arm = side * 0.14f
    val stroke = 5.dp.toPx()
    val right = left + side
    val bottom = top + side
    fun mark(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(FrameAccent, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke, cap = StrokeCap.Round)
    mark(left, top + arm, left, top); mark(left, top, left + arm, top)
    mark(right - arm, top, right, top); mark(right, top, right, top + arm)
    mark(left, bottom - arm, left, bottom); mark(left, bottom, left + arm, bottom)
    mark(right - arm, bottom, right, bottom); mark(right, bottom, right, bottom - arm)
}
