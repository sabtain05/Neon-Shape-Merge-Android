package com.sabtain.neonshapemerge.rendering

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.sabtain.neonshapemerge.engine.GameConstants
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

fun DrawScope.drawNeonOrb(
    center: Offset,
    radius: Float,
    level: Int,
    scaleFactor: Float = 1f,
    angleRad: Float = 0f,
    squash: Float = 0f,
    flash: Float = 0f,
    alpha: Float = 1f
) {
    val sr = radius * scaleFactor
    if (sr < 1f || alpha <= 0.01f) return
    val baseCol = GameConstants.LevelColors[level.coerceIn(0, 9)]
    val sqX = 1f + squash
    val sqY = 1f - squash * 0.75f

    translate(center.x, center.y) {
        scale(sqX, sqY, pivot = Offset.Zero) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(baseCol.copy(alpha = 0.42f * alpha), Color.Transparent),
                    center = Offset.Zero,
                    radius = sr * 1.38f
                ),
                radius = sr * 1.38f,
                center = Offset.Zero
            )

            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFF0A0F21).copy(alpha = alpha),
                    0.72f to baseCol.copy(alpha = 0.48f * alpha),
                    1f to baseCol.copy(alpha = 0.95f * alpha),
                    center = Offset.Zero,
                    radius = sr
                ),
                radius = sr,
                center = Offset.Zero
            )

            val specPos = Offset(-sr * 0.30f, -sr * 0.32f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.58f * alpha), Color.Transparent),
                    center = specPos,
                    radius = sr * 0.38f
                ),
                radius = sr * 0.38f,
                center = specPos
            )

            rotate(degrees = (angleRad * 180f / PI.toFloat()), pivot = Offset.Zero) {
                drawTierGlyph(sr, level, alpha)
            }

            val rimWidth = max(1.4f, sr * 0.075f)
            drawCircle(
                color = Color.White.copy(alpha = 0.75f * alpha),
                radius = sr - rimWidth * 0.4f,
                center = Offset.Zero,
                style = Stroke(width = rimWidth)
            )

            if (flash > 0.01f) {
                drawCircle(
                    color = Color.White.copy(alpha = (flash.coerceIn(0f, 1f) * alpha)),
                    radius = sr,
                    center = Offset.Zero
                )
            }
        }
    }
}

private fun DrawScope.drawTierGlyph(r: Float, level: Int, alpha: Float) {
    val col = Color.White.copy(alpha = 0.92f * alpha)
    val sw = max(1.2f, r * 0.085f)
    val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (level) {
        0 -> drawCircle(color = col, radius = r * 0.24f, center = Offset.Zero, style = stroke)
        1 -> {
            drawCircle(color = col, radius = r * 0.12f, center = Offset(-r * 0.25f, 0f))
            drawCircle(color = col, radius = r * 0.12f, center = Offset(r * 0.25f, 0f))
        }
        2 -> drawPath(polygonPath(r * 0.38f, 3), color = col, style = stroke)
        3 -> drawPath(polygonPath(r * 0.40f, 4), color = col, style = stroke)
        4 -> drawPath(polygonPath(r * 0.42f, 5), color = col, style = stroke)
        5 -> drawPath(polygonPath(r * 0.44f, 6), color = col, style = stroke)
        6 -> drawPath(starPath(r * 0.48f, r * 0.24f, 4), color = col, style = stroke)
        7 -> {
            drawPath(starPath(r * 0.48f, r * 0.25f, 6), color = col, style = stroke)
            drawCircle(color = col, radius = r * 0.58f, center = Offset.Zero, style = Stroke(width = sw * 0.7f))
        }
        8 -> {
            drawPath(polygonPath(r * 0.50f, 8), color = col, style = stroke)
            drawPath(polygonPath(r * 0.26f, 4), color = col, style = stroke)
        }
        else -> {
            drawPath(starPath(r * 0.54f, r * 0.28f, 8), color = col, style = stroke)
            drawCircle(color = col, radius = r * 0.18f, center = Offset.Zero)
        }
    }
}

private fun polygonPath(radius: Float, sides: Int): Path {
    val path = Path()
    for (i in 0 until sides) {
        val a = (i * 2f * PI.toFloat() / sides) - PI.toFloat() * 0.5f
        val x = cos(a) * radius
        val y = sin(a) * radius
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun starPath(outerR: Float, innerR: Float, points: Int): Path {
    val path = Path()
    val total = points * 2
    for (i in 0 until total) {
        val r = if (i % 2 == 0) outerR else innerR
        val a = (i * PI.toFloat() / points) - PI.toFloat() * 0.5f
        val x = cos(a) * r
        val y = sin(a) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
