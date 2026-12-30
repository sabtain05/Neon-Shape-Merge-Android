package com.sabtain.neonshapemerge.engine

import androidx.compose.ui.graphics.Color

enum class GamePhase { TITLE, PLAYING, GAME_OVER }

data class Orb(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var level: Int,
    var radius: Float,
    var mass: Float,
    var dead: Boolean = false,
    var armed: Boolean = false,
    var scaleAnim: Float = 0f,
    var angle: Float = 0f,
    var angVel: Float = 0f,
    var squash: Float = 0f,
    var flash: Float = 0f
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val radius: Float
)

data class Shockwave(
    val x: Float,
    val y: Float,
    var radius: Float,
    val maxRadius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class FloatingText(
    val x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class MergeEvent(
    val x: Float,
    val y: Float,
    val nextLevel: Int,
    val v1x: Float,
    val v1y: Float,
    val v2x: Float,
    val v2y: Float
)

data class LeaderboardEntry(
    val id: String,
    val name: String,
    val score: Int
)

data class RivalInfo(
    val name: String? = null,
    val pointsNeeded: Int = 0,
    val isRankOne: Boolean = false
)
