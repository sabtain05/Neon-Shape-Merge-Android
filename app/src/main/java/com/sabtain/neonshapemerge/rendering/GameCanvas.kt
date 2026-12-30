package com.sabtain.neonshapemerge.rendering

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.sabtain.neonshapemerge.engine.GameConstants
import com.sabtain.neonshapemerge.engine.GamePhase
import com.sabtain.neonshapemerge.engine.PhysicsEngine
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameCanvas(
    engine: PhysicsEngine,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (frameTick < 0L) return@Canvas
        val scale = min(size.width / GameConstants.BOX_WIDTH, size.height / GameConstants.BOX_HEIGHT)
        val offsetX = (size.width - GameConstants.BOX_WIDTH * scale) * 0.5f
        val offsetY = (size.height - GameConstants.BOX_HEIGHT * scale) * 0.5f
        val shakeX = if (engine.screenShake > 0.01f) (Random.nextFloat() * 2f - 1f) * engine.screenShake else 0f
        val shakeY = if (engine.screenShake > 0.01f) (Random.nextFloat() * 2f - 1f) * engine.screenShake else 0f

        translate(offsetX + shakeX * scale, offsetY + shakeY * scale) {
            scale(scale, scale, pivot = Offset.Zero) {
                val boxPath = Path().apply {
                    addRoundRect(RoundRect(Rect(0f, 0f, GameConstants.BOX_WIDTH, GameConstants.BOX_HEIGHT), CornerRadius(14f, 14f)))
                }
                clipPath(boxPath) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF0A1024), Color(0xFF050814)),
                            center = Offset(GameConstants.BOX_WIDTH * 0.5f, GameConstants.BOX_HEIGHT * 0.5f),
                            radius = GameConstants.BOX_HEIGHT * 0.7f
                        ),
                        size = Size(GameConstants.BOX_WIDTH, GameConstants.BOX_HEIGHT)
                    )

                    val gridColor = GameConstants.NeonCyan.copy(alpha = 0.08f)
                    for (i in 1 until 12) {
                        val x = i * (GameConstants.BOX_WIDTH / 12f)
                        drawLine(gridColor, Offset(x, 0f), Offset(x, GameConstants.BOX_HEIGHT), strokeWidth = 1.2f)
                    }
                    for (j in 1 until 15) {
                        val y = j * (GameConstants.BOX_HEIGHT / 15f)
                        drawLine(gridColor, Offset(0f, y), Offset(GameConstants.BOX_WIDTH, y), strokeWidth = 1.2f)
                    }

                    for (sw in engine.shockwaves.takeLast(4)) {
                        val a = (sw.life / sw.maxLife).coerceIn(0f, 1f)
                        drawCircle(
                            color = GameConstants.NeonCyan.copy(alpha = 0.16f * a),
                            radius = sw.radius,
                            center = Offset(sw.x, sw.y),
                            style = Stroke(width = 14f * a)
                        )
                    }

                    if (engine.dangerGlow > 0.01f) {
                        val pulse = 0.35f + 0.25f * sin(engine.elapsedTime * 10f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(GameConstants.DangerRed.copy(alpha = (engine.dangerGlow * pulse).coerceIn(0f, 0.7f)), Color.Transparent),
                                startY = 0f,
                                endY = GameConstants.BOX_HEIGHT * 0.24f
                            ),
                            size = Size(GameConstants.BOX_WIDTH, GameConstants.BOX_HEIGHT * 0.24f)
                        )
                    }

                    val dangerAlpha = (0.5f + 0.45f * sin(engine.elapsedTime * (4f + engine.dangerGlow * 10f))).coerceIn(0f, 1f)
                    var dx = 0f
                    while (dx < GameConstants.BOX_WIDTH) {
                        drawLine(
                            color = GameConstants.DangerRed.copy(alpha = dangerAlpha),
                            start = Offset(dx, GameConstants.DANGER_OFFSET_Y),
                            end = Offset(min(dx + 12f, GameConstants.BOX_WIDTH), GameConstants.DANGER_OFFSET_Y),
                            strokeWidth = 2.5f + engine.dangerGlow * 1.5f,
                            cap = StrokeCap.Round
                        )
                        dx += 22f
                    }

                    if (engine.phase == GamePhase.PLAYING && engine.dropTimer <= 0f) {
                        val r = GameConstants.LevelRadii[engine.currentLevel]
                        val ghostY = engine.computeGhostY(engine.hoverX, r)
                        val curCol = GameConstants.LevelColors[engine.currentLevel]
                        var ly = GameConstants.SPAWN_OFFSET_Y + r
                        while (ly < ghostY - r) {
                            drawLine(
                                color = curCol.copy(alpha = 0.38f),
                                start = Offset(engine.hoverX, ly),
                                end = Offset(engine.hoverX, min(ly + 9f, ghostY - r)),
                                strokeWidth = 2.2f,
                                cap = StrokeCap.Round
                            )
                            ly += 18f
                        }
                        drawCircle(curCol.copy(alpha = 0.34f), radius = r, center = Offset(engine.hoverX, ghostY), style = Stroke(width = 2.2f))
                    }

                    for (orb in engine.orbs) {
                        drawNeonOrb(Offset(orb.x, orb.y), orb.radius, orb.level, orb.scaleAnim, orb.angle, orb.squash, orb.flash)
                    }

                    if (engine.phase == GamePhase.PLAYING && engine.dropTimer <= 0f) {
                        drawNeonOrb(
                            center = Offset(engine.hoverX, GameConstants.SPAWN_OFFSET_Y),
                            radius = GameConstants.LevelRadii[engine.currentLevel],
                            level = engine.currentLevel,
                            angleRad = engine.elapsedTime * 0.8f,
                            flash = 0.08f
                        )
                    }

                    for (sw in engine.shockwaves) {
                        val a = (sw.life / sw.maxLife).coerceIn(0f, 1f)
                        drawCircle(
                            color = sw.color.copy(alpha = a * 0.78f),
                            radius = sw.radius,
                            center = Offset(sw.x, sw.y),
                            style = Stroke(width = max(1.5f, 5f * a)),
                            blendMode = BlendMode.Plus
                        )
                    }

                    for (p in engine.particles) {
                        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
                        val pos = Offset(p.x, p.y)
                        val tail = Offset(p.x - p.vx * 0.025f, p.y - p.vy * 0.025f)
                        drawLine(p.color.copy(alpha = a * 0.6f), pos, tail, strokeWidth = max(1f, p.radius * a * 0.9f), cap = StrokeCap.Round, blendMode = BlendMode.Plus)
                        drawCircle(Color.White.copy(alpha = a * 0.72f), radius = p.radius * a, center = pos, blendMode = BlendMode.Plus)
                        drawCircle(p.color.copy(alpha = a * 0.55f), radius = p.radius * a * 1.4f, center = pos, blendMode = BlendMode.Plus)
                    }

                    val textPaint = Paint().apply {
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                        textSize = 24f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    for (t in engine.floatingTexts) {
                        val a = (t.life / t.maxLife).coerceIn(0f, 1f)
                        textPaint.color = t.color.copy(alpha = a).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(t.text, t.x, t.y, textPaint)
                    }
                }

                val borderCol = if (engine.isDailyMode) GameConstants.NeonGold else GameConstants.NeonCyan
                drawRoundRect(
                    color = borderCol.copy(alpha = 0.65f),
                    size = Size(GameConstants.BOX_WIDTH, GameConstants.BOX_HEIGHT),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 3f)
                )
            }
        }
    }
}

@Composable
fun MiniOrb(level: Int, radiusDp: Float, alpha: Float = 1f, angleRad: Float = 0f) {
    val dim = (radiusDp * 2.6f).dp
    Canvas(modifier = Modifier.size(dim)) {
        drawNeonOrb(
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = radiusDp.dp.toPx(),
            level = level,
            angleRad = angleRad,
            alpha = alpha
        )
    }
}
