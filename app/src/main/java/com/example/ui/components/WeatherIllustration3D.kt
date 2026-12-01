package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Volumetric iOS-style 3D glossy weather icon drawn cleanly in Compose Canvas
 * for Clear/Sunny, Partly Cloudy, Cloudy, Light Rain, Heavy Rain, Storm, Snow, and Night.
 */
@Composable
fun WeatherIllustration3D(
    weatherCode: Int,
    isDay: Boolean,
    isWindy: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = size.minDimension

        when (weatherCode) {
            0 -> {
                if (isDay) {
                    drawGlossySun(Offset(w * 0.5f, h * 0.5f), s * 0.30f)
                } else {
                    drawGlossyMoon(Offset(w * 0.5f, h * 0.5f), s * 0.30f)
                }
            }
            1, 2 -> {
                if (isDay) {
                    drawGlossySun(Offset(w * 0.62f, h * 0.36f), s * 0.22f)
                } else {
                    drawGlossyMoon(Offset(w * 0.64f, h * 0.34f), s * 0.20f)
                }
                drawVolumetricCloud(
                    center = Offset(w * 0.46f, h * 0.60f),
                    scale = s * 0.0105f,
                    isStorm = false
                )
            }
            3, 45, 48 -> {
                drawVolumetricCloud(
                    center = Offset(w * 0.56f, h * 0.42f),
                    scale = s * 0.009f,
                    isStorm = true
                )
                drawVolumetricCloud(
                    center = Offset(w * 0.45f, h * 0.56f),
                    scale = s * 0.011f,
                    isStorm = false
                )
                if (isWindy) {
                    drawWindSwirls(w, h, s)
                }
            }
            51, 53, 55, 56, 57, 61, 80 -> {
                // Light rain
                drawVolumetricCloud(
                    center = Offset(w * 0.5f, h * 0.42f),
                    scale = s * 0.0108f,
                    isStorm = false
                )
                drawRainDroplets(w, h, s, heavy = false)
            }
            63, 65, 66, 67, 81, 82 -> {
                // Heavy rain
                drawVolumetricCloud(
                    center = Offset(w * 0.5f, h * 0.40f),
                    scale = s * 0.011f,
                    isStorm = true
                )
                drawRainDroplets(w, h, s, heavy = true)
            }
            71, 73, 75, 77, 85, 86 -> {
                // Snow
                drawVolumetricCloud(
                    center = Offset(w * 0.5f, h * 0.41f),
                    scale = s * 0.0108f,
                    isStorm = false
                )
                drawSnowPellets(w, h, s)
            }
            95, 96, 99 -> {
                // Thunderstorm
                drawVolumetricCloud(
                    center = Offset(w * 0.5f, h * 0.39f),
                    scale = s * 0.011f,
                    isStorm = true
                )
                drawRainDroplets(w, h, s, heavy = false)
                drawGlossyBolt(w, h, s)
            }
            else -> {
                drawVolumetricCloud(
                    center = Offset(w * 0.5f, h * 0.52f),
                    scale = s * 0.011f,
                    isStorm = false
                )
            }
        }

        if (isWindy && weatherCode !in listOf(3, 45, 48)) {
            drawWindSwirls(w, h, s)
        }
    }
}

private fun DrawScope.drawGlossySun(center: Offset, radius: Float) {
    // Soft ambient solar aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x88FFCC4D),
                Color(0x28FFA826),
                Color.Transparent
            ),
            center = center,
            radius = radius * 2.0f
        ),
        radius = radius * 2.0f,
        center = center
    )

    // Subtle crisp rays
    for (i in 0 until 8) {
        val a = i * (PI.toFloat() / 4f)
        drawLine(
            color = Color(0xCCFFD86B),
            start = Offset(center.x + cos(a) * radius * 1.18f, center.y + sin(a) * radius * 1.18f),
            end = Offset(center.x + cos(a) * radius * 1.44f, center.y + sin(a) * radius * 1.44f),
            strokeWidth = radius * 0.14f,
            cap = StrokeCap.Round
        )
    }

    // 3D sphere shading
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF5C0),
                Color(0xFFFFC83D),
                Color(0xFFF58A1F)
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.4f
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawGlossyMoon(center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x44A5CCFF), Color.Transparent),
            center = center,
            radius = radius * 1.9f
        ),
        radius = radius * 1.9f,
        center = center
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF3F8FF), Color(0xFF9BB8E8)),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center
    )
    // Crescent shadow bite
    drawCircle(
        color = Color(0xDD121828),
        radius = radius * 0.82f,
        center = Offset(center.x + radius * 0.42f, center.y - radius * 0.24f)
    )
}

private fun DrawScope.drawVolumetricCloud(
    center: Offset,
    scale: Float,
    isStorm: Boolean
) {
    val topColor = if (isStorm) Color(0xFFD6E2F5) else Color(0xFFFFFFFF)
    val midColor = if (isStorm) Color(0xFF93A6C4) else Color(0xFFD7E7F8)
    val baseColor = if (isStorm) Color(0xFF536585) else Color(0xFF8EA9CD)

    // Soft ambient shadow beneath cloud
    drawOval(
        color = Color(0x38050812),
        topLeft = Offset(center.x - 32f * scale, center.y + 11f * scale),
        size = Size(64f * scale, 12f * scale)
    )

    val puffs = listOf(
        Triple(-18f, 3f, 15f),
        Triple(19f, 4f, 14f),
        Triple(-4f, -10f, 19f),
        Triple(10f, -6f, 16f)
    )

    for ((ox, oy, r) in puffs) {
        val c = Offset(center.x + ox * scale, center.y + oy * scale)
        val rad = r * scale
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, midColor, baseColor),
                startY = c.y - rad,
                endY = c.y + rad
            ),
            radius = rad,
            center = c
        )
    }

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(midColor, baseColor),
            startY = center.y - 4f * scale,
            endY = center.y + 18f * scale
        ),
        topLeft = Offset(center.x - 32f * scale, center.y - 2f * scale),
        size = Size(64f * scale, 20f * scale),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f * scale, 12f * scale)
    )

    // Subtle specular top rim on main cloud crown
    drawCircle(
        color = Color(0x55FFFFFF),
        radius = 8f * scale,
        center = Offset(center.x - 7f * scale, center.y - 16f * scale)
    )
}

private fun DrawScope.drawRainDroplets(w: Float, h: Float, s: Float, heavy: Boolean) {
    val cols = if (heavy) {
        listOf(0.28f, 0.41f, 0.54f, 0.67f, 0.34f, 0.47f, 0.60f)
    } else {
        listOf(0.35f, 0.50f, 0.65f, 0.43f, 0.58f)
    }
    val rows = if (heavy) {
        listOf(0.66f, 0.68f, 0.66f, 0.68f, 0.80f, 0.82f, 0.80f)
    } else {
        listOf(0.68f, 0.70f, 0.68f, 0.82f, 0.82f)
    }

    cols.forEachIndexed { idx, xf ->
        val cx = w * xf
        val cy = h * rows[idx]
        val rx = s * (if (heavy) 0.036f else 0.030f)
        val ry = s * (if (heavy) 0.068f else 0.055f)
        val path = Path().apply {
            moveTo(cx + rx * 0.45f, cy - ry)
            lineTo(cx - rx, cy + ry * 0.35f)
            quadraticTo(cx - rx * 0.3f, cy + ry * 1.1f, cx + rx * 0.45f, cy + ry * 0.75f)
            quadraticTo(cx + rx * 0.95f, cy + ry * 0.3f, cx + rx * 0.45f, cy - ry)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF8BE4FF), Color(0xFF1EA8FF)),
                startY = cy - ry,
                endY = cy + ry
            )
        )
    }
}

private fun DrawScope.drawGlossyBolt(w: Float, h: Float, s: Float) {
    val path = Path().apply {
        moveTo(w * 0.54f, h * 0.53f)
        lineTo(w * 0.43f, h * 0.71f)
        lineTo(w * 0.52f, h * 0.71f)
        lineTo(w * 0.45f, h * 0.90f)
        lineTo(w * 0.62f, h * 0.66f)
        lineTo(w * 0.52f, h * 0.66f)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF3A1), Color(0xFFFFB703))
        )
    )
    drawPath(
        path = path,
        color = Color(0x66FFFFFF),
        style = Stroke(width = s * 0.015f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawSnowPellets(w: Float, h: Float, s: Float) {
    val pts = listOf(
        Offset(w * 0.34f, h * 0.70f),
        Offset(w * 0.50f, h * 0.74f),
        Offset(w * 0.66f, h * 0.70f),
        Offset(w * 0.42f, h * 0.84f),
        Offset(w * 0.58f, h * 0.84f)
    )
    for (p in pts) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFB7DCFF)),
                center = p,
                radius = s * 0.045f
            ),
            radius = s * 0.04f,
            center = p
        )
    }
}

private fun DrawScope.drawWindSwirls(w: Float, h: Float, s: Float) {
    val p1 = Path().apply {
        moveTo(w * 0.16f, h * 0.70f)
        lineTo(w * 0.64f, h * 0.70f)
        cubicTo(w * 0.78f, h * 0.70f, w * 0.78f, h * 0.56f, w * 0.65f, h * 0.58f)
    }
    val p2 = Path().apply {
        moveTo(w * 0.24f, h * 0.82f)
        lineTo(w * 0.70f, h * 0.82f)
        cubicTo(w * 0.82f, h * 0.82f, w * 0.82f, h * 0.94f, w * 0.68f, h * 0.92f)
    }
    drawPath(
        path = p1,
        color = Color(0xDD84E0FF),
        style = Stroke(width = s * 0.055f, cap = StrokeCap.Round)
    )
    drawPath(
        path = p2,
        color = Color(0xBB5AB2FF),
        style = Stroke(width = s * 0.045f, cap = StrokeCap.Round)
    )
}
