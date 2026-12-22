package com.apvpw.contour

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
internal fun SphereBadge(index: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(44.dp).background(SphereStyles[index].fill.copy(alpha = .23f), ButtonShape),
        contentAlignment = Alignment.Center) {
        SphereIcon(index, SphereStyles[index].ink)
    }
}

@Composable
internal fun SphereIcon(index: Int, color: Color = Ink, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val scale = size.width / 24f
        val stroke = Stroke(width = 1.65f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * scale, y * scale)
        fun line(x: Float, y: Float, x2: Float, y2: Float) =
            drawLine(color, p(x,y), p(x2,y2), stroke.width, StrokeCap.Round)
        fun circle(x: Float, y: Float, r: Float) = drawCircle(color, r * scale, p(x,y), style = stroke)
        fun rect(x: Float, y: Float, w: Float, h: Float) =
            drawRoundRect(color, p(x,y), Size(w*scale,h*scale),
                androidx.compose.ui.geometry.CornerRadius(1.7f * scale), style = stroke)
        fun path(commands: Path.() -> Unit) = drawPath(Path().apply(commands), color, style = stroke)
        when (index) {
            0 -> path {
                moveTo(12f*scale,20f*scale)
                cubicTo(9f*scale,17f*scale,2.5f*scale,12f*scale,2.5f*scale,7.6f*scale)
                cubicTo(2.5f*scale,3f*scale,8.5f*scale,2f*scale,12f*scale,6f*scale)
                cubicTo(15.5f*scale,2f*scale,21.5f*scale,3f*scale,21.5f*scale,7.6f*scale)
                cubicTo(21.5f*scale,12f*scale,15f*scale,17f*scale,12f*scale,20f*scale)
                close()
            }
            1 -> {
                rect(3f,7f,18f,13f); rect(9f,3.8f,6f,3.2f)
                line(3f,12f,21f,12f); line(12f,11f,12f,14f)
            }
            2 -> {
                drawOval(color, p(4f,3f), Size(16f*scale,7f*scale), style = stroke)
                line(4f,6.5f,4f,17.5f); line(20f,6.5f,20f,17.5f)
                for (y in listOf(9f,13f,17f)) drawArc(color, 0f,180f,false,
                    p(4f,y-3f),Size(16f*scale,7f*scale),style=stroke)
            }
            3 -> {
                circle(8f,7f,3f); circle(17f,8f,2.6f)
                path { moveTo(2f*scale,20f*scale); lineTo(2f*scale,16f*scale)
                    quadraticTo(2f*scale,12f*scale,8f*scale,12f*scale)
                    quadraticTo(14f*scale,12f*scale,14f*scale,16f*scale); lineTo(14f*scale,20f*scale) }
                path { moveTo(16f*scale,13f*scale); quadraticTo(22f*scale,13f*scale,22f*scale,17f*scale); lineTo(22f*scale,20f*scale) }
            }
            4 -> {
                circle(12f,12f,5f)
                for (step in 0 until 8) {
                    val angle = step * kotlin.math.PI / 4
                    val dx = kotlin.math.cos(angle).toFloat(); val dy = kotlin.math.sin(angle).toFloat()
                    line(12+dx*8,12+dy*8,12+dx*10,12+dy*10)
                }
            }
            5 -> {
                rect(3f,14f,4f,7f); rect(10f,9f,4f,12f); rect(17f,3f,4f,18f)
            }
            6 -> {
                path { moveTo(2f*scale,11f*scale); lineTo(12f*scale,2.5f*scale); lineTo(22f*scale,11f*scale) }
                path { moveTo(5f*scale,9f*scale); lineTo(5f*scale,21f*scale); lineTo(19f*scale,21f*scale); lineTo(19f*scale,9f*scale) }
                rect(9.5f,14f,5f,7f)
            }
            7 -> {
                circle(12f,12f,9.5f)
                circle(8.5f,9f,.55f); circle(15.5f,9f,.55f)
                drawArc(color, 14f,152f,false,p(7f,11f),Size(10f*scale,6.5f*scale),style=stroke)
            }
        }
    }
}
