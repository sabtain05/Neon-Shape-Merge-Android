package com.sabtain.neonshapemerge.engine

import androidx.compose.ui.graphics.Color

object GameConstants {
    const val BOX_WIDTH = 600f
    const val BOX_HEIGHT = 750f
    const val DANGER_OFFSET_Y = 88f
    const val SPAWN_OFFSET_Y = 26f
    const val GRAVITY = 2000f
    const val FIXED_DT = 1f / 120f
    const val SUBSTEPS = 8
    const val RESTITUTION = 0.2f
    const val FRICTION = 0.99f
    const val DROP_COOLDOWN = 0.45f

    const val FIREBASE_DB_URL = "https://neonshapemerge-default-rtdb.firebaseio.com"

    val BgColor = Color(0xFF0A0F1E)
    val PanelBg = Color(0xFF0F1428)
    val NeonCyan = Color(0xFF00FFFF)
    val NeonGold = Color(0xFFFFD700)
    val DangerRed = Color(0xFFFF1E38)

    val LevelColors = listOf(
        Color(0xFF00FFFF),
        Color(0xFFFF00FF),
        Color(0xFF00FF6E),
        Color(0xFFFFF028),
        Color(0xFFFF9100),
        Color(0xFFFF55AF),
        Color(0xFF9B46FF),
        Color(0xFF00FAAA),
        Color(0xFFFFD700),
        Color(0xFFFFFFFF)
    )

    val LevelRadii = floatArrayOf(
        16f, 21f, 27f, 35f, 46f, 60f, 78f, 101f, 131f, 170f
    )
}
