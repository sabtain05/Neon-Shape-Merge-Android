package com.sabtain.neonshapemerge.engine

import androidx.compose.ui.graphics.Color

enum class GamePhase { TITLE, PLAYING, GAME_OVER }

data class Orb(
    var x: Float,
    var y: Float,
