package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MoonPhaseIcon(
    moonPhaseCycle: Double,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.38f

        // Soft lunar aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x40CBE4FF),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.6f
            ),
            radius = r * 1.6f,
            center = Offset(cx, cy)
        )

        // Unlit dark face of the moon
        drawCircle(
            color = Color(0xFF192A42),
            radius = r,
            center = Offset(cx, cy)
        )

        // Exact illuminated portion
        val cycle = ((moonPhaseCycle % 1.0) + 1.0) % 1.0
        val illum = (1.0 - cos(cycle * 2.0 * PI)) * 0.5
        if (illum > 0.02) {
            val isWaxing = cycle <= 0.5
            val terminatorRx = r * abs(cos(cycle * 2.0 * PI)).toFloat()
            val litPath = Path().apply {
                val steps = 32
                for (s in 0..steps) {
                    val theta = -PI / 2.0 + PI * s / steps
                    val y = (sin(theta) * r).toFloat()
                    val edgeX = (cos(theta) * r).toFloat()
                    val x = if (isWaxing) edgeX else -edgeX
                    if (s == 0) moveTo(cx + x, cy + y) else lineTo(cx + x, cy + y)
                }
                for (s in steps downTo 0) {
                    val theta = -PI / 2.0 + PI * s / steps
                    val y = (sin(theta) * r).toFloat()
                    val termX = (cos(theta) * terminatorRx).toFloat()
                    val signedX = if (illum >= 0.5) {
                        if (isWaxing) -termX else termX
                    } else {
                        if (isWaxing) termX else -termX
                    }
                    lineTo(cx + signedX, cy + y)
                }
                close()
            }
            drawPath(
                path = litPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF6FAFF), Color(0xFFCCE1FF)),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )
            )
        }

        drawCircle(
            color = Color(0x559CC5FF),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.1f)
        )
    }
}
