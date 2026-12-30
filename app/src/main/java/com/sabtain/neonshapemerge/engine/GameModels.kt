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
