package com.sabtain.neonshapemerge.engine

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class EngineCallbacks(
    val onDrop: ((Int) -> Unit)? = null,
    val onSwap: (() -> Unit)? = null,
    val onCollision: ((Float, Int) -> Unit)? = null,
    val onMerge: ((Int, Int) -> Unit)? = null,
    val onSupernova: (() -> Unit)? = null,
    val onGameOver: (() -> Unit)? = null,
    val onHighScore: ((Boolean, Int) -> Unit)? = null,
    val onHighTierMerge: ((Int) -> Unit)? = null,
    val onBoardChanged: (() -> Unit)? = null
)

class PhysicsEngine(var callbacks: EngineCallbacks = EngineCallbacks()) {
    var phase: GamePhase = GamePhase.TITLE
    var isDailyMode: Boolean = false
    var activeDaySeed: Int = utcDateSeed()
    val rng = Xoshiro128()

    val orbs = mutableListOf<Orb>()
    val particles = mutableListOf<Particle>()
    val shockwaves = mutableListOf<Shockwave>()
    val floatingTexts = mutableListOf<FloatingText>()

    var currentLevel = 0
    var nextLevel = 0
    var queuedAfterNext = -1
    var holdLevel = -1
    var maxTierReached = 0

    var hoverX = GameConstants.BOX_WIDTH * 0.5f
    var dropTimer = 0f
    var hitstopTimer = 0f
    var score = 0
    var highScoreClassic = 0
    var highScoreDaily = 0
    var combo = 0
    var comboTimer = 0f
    var dangerGlow = 0f
    var screenShake = 0f
    var elapsedTime = 0f
    private var accumulator = 0f

    init {
        seedForMode()
        currentLevel = rng.nextInt(0, 4)
        nextLevel = rng.nextInt(0, 4)
    }

    var activeHighScore: Int
        get() = if (isDailyMode) highScoreDaily else highScoreClassic
        set(value) {
            if (isDailyMode) highScoreDaily = value else highScoreClassic = value
        }

    fun seedForMode(timeMillis: Long = System.currentTimeMillis()) {
        activeDaySeed = utcDateSeed(timeMillis)
        if (isDailyMode) {
            rng.seed(activeDaySeed.toUInt() xor 0x51A7F3C1u)
        } else {
            rng.seed(timeMillis.toUInt() xor 0x9E3779B9u)
        }
    }

    fun setAimX(boxLocalX: Float) {
        val r = GameConstants.LevelRadii[currentLevel]
        hoverX = boxLocalX.coerceIn(r + 5f, GameConstants.BOX_WIDTH - r - 5f)
    }

    fun advanceQueue() {
        currentLevel = nextLevel
        if (queuedAfterNext >= 0) {
            nextLevel = queuedAfterNext
            queuedAfterNext = -1
        } else {
            nextLevel = rng.nextInt(0, 4)
        }
        setAimX(hoverX)
    }

    fun doHoldSwap() {
        if (phase != GamePhase.PLAYING) return
        callbacks.onSwap?.invoke()
        if (holdLevel < 0) {
            holdLevel = currentLevel
            advanceQueue()
        } else {
            val retrieved = holdLevel
            holdLevel = -1
            queuedAfterNext = nextLevel
            nextLevel = currentLevel
            currentLevel = retrieved
            setAimX(hoverX)
        }
        callbacks.onBoardChanged?.invoke()
    }

    fun reset(timeMillis: Long = System.currentTimeMillis()) {
        orbs.clear()
        particles.clear()
        shockwaves.clear()
        floatingTexts.clear()
        score = 0
        combo = 0
        comboTimer = 0f
        dangerGlow = 0f
        dropTimer = 0.15f
        hitstopTimer = 0f
        screenShake = 0f
        accumulator = 0f
        holdLevel = -1
        queuedAfterNext = -1
        maxTierReached = 0
        phase = GamePhase.PLAYING
        seedForMode(timeMillis)
        currentLevel = rng.nextInt(0, 4)
        nextLevel = rng.nextInt(0, 4)
        hoverX = GameConstants.BOX_WIDTH * 0.5f
        callbacks.onBoardChanged?.invoke()
    }

    fun dropCurrentOrb(): Boolean {
        if (phase != GamePhase.PLAYING || dropTimer > 0f) return false
        val r = GameConstants.LevelRadii[currentLevel]
        val cx = hoverX.coerceIn(r + 5f, GameConstants.BOX_WIDTH - r - 5f)
        orbs.add(
            Orb(
                x = cx, y = GameConstants.SPAWN_OFFSET_Y,
                level = currentLevel, radius = r, mass = r * r,
                angVel = Random.nextInt(-15, 16) * 0.05f,
                squash = 0.18f, flash = 0.25f
            )
        )
        if (currentLevel > maxTierReached) maxTierReached = currentLevel
        callbacks.onDrop?.invoke(currentLevel)
        dropTimer = GameConstants.DROP_COOLDOWN
        advanceQueue()
        callbacks.onBoardChanged?.invoke()
        return true
    }

    fun computeGhostY(x: Float, r: Float): Float {
        var bestY = GameConstants.BOX_HEIGHT - r
        for (orb in orbs) {
            if (orb.dead) continue
            val dx = x - orb.x
            val rSum = r + orb.radius
            if (abs(dx) < rSum) {
                val dy = sqrt(max(0f, rSum * rSum - dx * dx))
                val candY = orb.y - dy
                if (candY < bestY) bestY = candY
            }
        }
        return bestY.coerceIn(GameConstants.SPAWN_OFFSET_Y, GameConstants.BOX_HEIGHT - r)
    }

    fun triggerGameOver() {
        if (phase == GamePhase.GAME_OVER) return
        phase = GamePhase.GAME_OVER
        dangerGlow = 1f
        screenShake = 14f
        callbacks.onGameOver?.invoke()
        if (score > activeHighScore) {
            activeHighScore = score
            callbacks.onHighScore?.invoke(isDailyMode, score)
        } else if (score > 0) {
            callbacks.onHighScore?.invoke(isDailyMode, score)
        }
    }

    fun update(dt: Float) {
        val cdt = dt.coerceIn(0f, 0.1f)
        elapsedTime += cdt
        if (phase != GamePhase.PLAYING) return

        if (screenShake > 0f) screenShake = max(0f, screenShake - cdt * 55f)
        if (comboTimer > 0f) {
            comboTimer -= cdt
            if (comboTimer <= 0f) combo = 0
        }
        if (dropTimer > 0f) dropTimer = max(0f, dropTimer - cdt)

        if (hitstopTimer > 0f) {
            hitstopTimer -= cdt
        } else {
            accumulator += cdt
            while (accumulator >= GameConstants.FIXED_DT) {
                stepPhysics(GameConstants.FIXED_DT)
                accumulator -= GameConstants.FIXED_DT
            }
        }

        var closestDist = 999f
        var hitRedLine = false
        for (orb in orbs) {
            if (orb.scaleAnim < 1f) orb.scaleAnim = min(1f, orb.scaleAnim + cdt * 6.5f)
            orb.squash = if (orb.squash > 0.001f) orb.squash * exp(-12f * cdt) else 0f
            orb.flash = if (orb.flash > 0.001f) orb.flash * exp(-9f * cdt) else 0f
            if (!orb.dead) {
                if (!orb.armed && orb.y - orb.radius > GameConstants.DANGER_OFFSET_Y + 4f) {
                    orb.armed = true
                }
                if (orb.armed) {
                    val dLine = (orb.y - orb.radius) - GameConstants.DANGER_OFFSET_Y
                    if (dLine < closestDist) closestDist = dLine
                    if (orb.y - orb.radius <= GameConstants.DANGER_OFFSET_Y) hitRedLine = true
                }
            }
        }

        if (hitRedLine) {
            triggerGameOver()
            return
        }

        val targetGlow = (1f - closestDist / 120f).coerceIn(0f, 1f)
        dangerGlow += (targetGlow - dangerGlow) * (cdt * 8f)
        updateVfx(cdt)
    }

    private fun updateVfx(dt: Float) {
        val drag = exp(-2.6f * dt)
        for (p in particles) {
            p.vx *= drag; p.vy *= drag
            p.x += p.vx * dt; p.y += p.vy * dt
            p.life -= dt
        }
        particles.removeAll { it.life <= 0f }

        for (sw in shockwaves) {
            sw.life -= dt
            val prog = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
            sw.radius = 14f + (sw.maxRadius - 14f) * (1f - (1f - prog).pow(2.5f))
        }
        shockwaves.removeAll { it.life <= 0f }

        for (t in floatingTexts) {
            t.y -= 36f * dt
            t.life -= dt
        }
        floatingTexts.removeAll { it.life <= 0f }
    }

    fun stepPhysics(dt: Float) {
        val sdt = dt / GameConstants.SUBSTEPS
        val merges = mutableListOf<MergeEvent>()
        var maxImpact = 0f
        var maxImpactLvl = 0

        repeat(GameConstants.SUBSTEPS) {
            for (c in orbs) {
                if (c.dead) continue
                c.vy += GameConstants.GRAVITY * sdt
                c.x += c.vx * sdt
                c.y += c.vy * sdt
                c.angle += c.angVel * sdt
                c.angVel *= 0.997f

                if (c.x - c.radius < 0f) {
                    val imp = abs(c.vx)
                    c.x = c.radius
                    c.vx *= -GameConstants.RESTITUTION
                    c.vy *= GameConstants.FRICTION
                    c.angVel -= c.vy / max(c.radius * 2.5f, 12f) * 0.2f
                    if (imp > 85f) {
                        c.squash = min(0.22f, imp / 1400f)
                        if (imp > maxImpact) { maxImpact = imp; maxImpactLvl = c.level }
                    }
                } else if (c.x + c.radius > GameConstants.BOX_WIDTH) {
                    val imp = abs(c.vx)
                    c.x = GameConstants.BOX_WIDTH - c.radius
                    c.vx *= -GameConstants.RESTITUTION
                    c.vy *= GameConstants.FRICTION
                    c.angVel += c.vy / max(c.radius * 2.5f, 12f) * 0.2f
                    if (imp > 85f) {
                        c.squash = min(0.22f, imp / 1400f)
                        if (imp > maxImpact) { maxImpact = imp; maxImpactLvl = c.level }
                    }
                }

                if (c.y + c.radius > GameConstants.BOX_HEIGHT) {
                    val imp = abs(c.vy)
                    c.y = GameConstants.BOX_HEIGHT - c.radius
                    c.vy *= -GameConstants.RESTITUTION
                    c.vx *= GameConstants.FRICTION
                    c.armed = true
                    c.angVel += (c.vx / max(c.radius, 12f) - c.angVel) * 0.15f
                    if (imp > 95f) {
                        c.squash = min(0.26f, imp / 1300f)
                        if (imp > maxImpact) { maxImpact = imp; maxImpactLvl = c.level }
                    }
                }
            }

            for (i in 0 until orbs.size) {
                val a = orbs[i]
                if (a.dead) continue
                for (j in i + 1 until orbs.size) {
                    val b = orbs[j]
                    if (b.dead) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist2 = dx * dx + dy * dy
                    val rSum = a.radius + b.radius
                    if (dist2 < rSum * rSum) {
                        val dist = max(0.1f, sqrt(dist2))
                        a.armed = true; b.armed = true
                        if (a.level == b.level) {
                            a.dead = true; b.dead = true
                            merges.add(MergeEvent((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f, a.level + 1, a.vx, a.vy, b.vx, b.vy))
                            continue
                        }
                        val nx = dx / dist; val ny = dy / dist
                        val overlap = rSum - dist
                        val totalM = a.mass + b.mass
                        a.x -= nx * overlap * (b.mass / totalM)
                        a.y -= ny * overlap * (b.mass / totalM)
                        b.x += nx * overlap * (a.mass / totalM)
                        b.y += ny * overlap * (a.mass / totalM)

                        val relVx = b.vx - a.vx; val relVy = b.vy - a.vy
                        val vn = relVx * nx + relVy * ny
                        if (vn < 0f) {
                            val jImp = -(1f + GameConstants.RESTITUTION) * vn / ((1f / a.mass) + (1f / b.mass))
                            a.vx -= (nx * jImp) / a.mass; a.vy -= (ny * jImp) / a.mass
                            b.vx += (nx * jImp) / b.mass; b.vy += (ny * jImp) / b.mass
                            val vt = relVx * (-ny) + relVy * nx
                            a.angVel += (vt / max(a.radius, 12f)) * 0.08f
                            b.angVel -= (vt / max(b.radius, 12f)) * 0.08f
                            val imp = abs(vn)
                            if (imp > 85f) {
                                val sq = min(0.22f, imp / 1450f)
                                a.squash = max(a.squash, sq); b.squash = max(b.squash, sq)
                                if (imp > maxImpact) { maxImpact = imp; maxImpactLvl = max(a.level, b.level) }
                            }
                        }
                    }
                }
            }
        }

        if (maxImpact > 85f) callbacks.onCollision?.invoke(maxImpact, maxImpactLvl)
        orbs.removeAll { it.dead }

        if (merges.isNotEmpty()) {
            for (m in merges) {
                combo++; comboTimer = 1.15f
                val pts = m.nextLevel * m.nextLevel * 10 * combo
                score += pts
                val mCol = GameConstants.LevelColors[min(m.nextLevel - 1, 9)]
                spawnParticles(m.x, m.y, mCol, 18 + m.nextLevel * 3, 1f + m.nextLevel * 0.06f)
                spawnShockwave(m.x, m.y, GameConstants.LevelRadii[min(m.nextLevel, 9)] * 2.5f + 40f, mCol, 0.42f + m.nextLevel * 0.03f)
                floatingTexts.add(FloatingText(m.x, m.y, "+$pts${if (combo > 1) " (x$combo)" else ""}", mCol, 1f, 1f))
                if (m.nextLevel >= 6 || combo >= 3) hitstopTimer = max(hitstopTimer, 0.038f)
                if (m.nextLevel >= 7) {
                    screenShake += (m.nextLevel - 6) * 4.5f
                    callbacks.onHighTierMerge?.invoke(m.nextLevel + 1)
                }
                if (m.nextLevel < 10) {
                    if (m.nextLevel > maxTierReached) maxTierReached = m.nextLevel
                    callbacks.onMerge?.invoke(m.nextLevel, combo)
                    val r = GameConstants.LevelRadii[m.nextLevel]
                    orbs.add(
                        Orb(
                            x = m.x, y = m.y,
                            vx = (m.v1x + m.v2x) * 0.5f, vy = (m.v1y + m.v2y) * 0.5f - 220f,
                            level = m.nextLevel, radius = r, mass = r * r, armed = true,
                            scaleAnim = 0.25f, angVel = Random.nextInt(-20, 21) * 0.08f,
                            squash = 0.28f, flash = 0.95f
                        )
                    )
                } else {
                    maxTierReached = 9
                    callbacks.onSupernova?.invoke()
                    hitstopTimer = 0.065f; screenShake += 22f; score += 10000
                    floatingTexts.add(FloatingText(m.x, m.y, "SUPERNOVA! +10000", Color.White, 1.2f, 1.2f))
                    spawnParticles(m.x, m.y, Color.White, 64, 1.6f)
                    spawnShockwave(m.x, m.y, 380f, GameConstants.NeonCyan, 0.75f)
                }
            }
            if (score > activeHighScore) {
                activeHighScore = score
                callbacks.onHighScore?.invoke(isDailyMode, score)
            }
            callbacks.onBoardChanged?.invoke()
        }
    }

    private fun spawnParticles(x: Float, y: Float, color: Color, count: Int, speedScale: Float) {
        repeat(count) {
            val ang = Random.nextFloat() * (2f * PI.toFloat())
            val spd = (70f + Random.nextFloat() * 190f) * speedScale
            val life = 0.45f + Random.nextFloat() * 0.5f
            particles.add(Particle(x, y, cos(ang) * spd, sin(ang) * spd, color, life, life, 3f + Random.nextFloat() * 4f))
        }
    }

    private fun spawnShockwave(x: Float, y: Float, maxR: Float, color: Color, life: Float) {
        shockwaves.add(Shockwave(x, y, 12f, maxR, color, life, life))
    }

    fun serializeBoard(): String {
        val sb = StringBuilder()
        sb.append("$activeDaySeed|$score|$currentLevel|$nextLevel|$holdLevel|")
        sb.append("$queuedAfterNext|$maxTierReached|")
        sb.append("${rng.state[0]}|${rng.state[1]}|${rng.state[2]}|${rng.state[3]}|${orbs.size}|")
        for (c in orbs) {
            if (c.dead) continue
            sb.append("${c.x},${c.y},${c.vx},${c.vy},${c.level},${c.angle},${c.angVel},${if (c.armed) 1 else 0};")
        }
        return sb.toString()
    }

    fun deserializeBoard(raw: String): Boolean {
        val parts = raw.split("|")
        if (parts.size < 13) return false
        val savedDay = parts[0].toIntOrNull() ?: 0
        if (isDailyMode && savedDay != activeDaySeed) return false
        val savedCount = parts[11].toIntOrNull() ?: 0
        if (savedCount <= 0 || savedCount > 120) return false

        val loaded = mutableListOf<Orb>()
        for (entry in parts[12].split(";")) {
            if (entry.isEmpty()) continue
            val f = entry.split(",")
            if (f.size != 8) continue
            val rx = f[0].toFloatOrNull() ?: continue
            val ry = f[1].toFloatOrNull() ?: continue
            val vx = f[2].toFloatOrNull() ?: continue
            val vy = f[3].toFloatOrNull() ?: continue
            val lvl = f[4].toIntOrNull() ?: continue
            val ang = f[5].toFloatOrNull() ?: continue
            val angV = f[6].toFloatOrNull() ?: continue
            val armedInt = f[7].toIntOrNull() ?: continue
            if (lvl in 0..9) {
                val r = GameConstants.LevelRadii[lvl]
                loaded.add(Orb(rx, ry, vx, vy, lvl, r, r * r, armed = armedInt != 0, scaleAnim = 1f, angle = ang, angVel = angV))
            }
        }
        if (loaded.isEmpty()) return false

        orbs.clear(); orbs.addAll(loaded)
        score = max(0, parts[1].toIntOrNull() ?: 0)
        currentLevel = (parts[2].toIntOrNull() ?: 0).coerceIn(0, 4)
        nextLevel = (parts[3].toIntOrNull() ?: 0).coerceIn(0, 4)
        holdLevel = (parts[4].toIntOrNull() ?: -1).let { if (it in -1..4) it else -1 }
        queuedAfterNext = (parts[5].toIntOrNull() ?: -1).let { if (it in -1..4) it else -1 }
        maxTierReached = (parts[6].toIntOrNull() ?: 0).coerceIn(0, 9)
        for (i in 0 until 4) rng.state[i] = parts[7 + i].toUIntOrNull() ?: 0u
        phase = GamePhase.PLAYING
        return true
    }
}
