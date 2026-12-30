package com.sabtain.neonshapemerge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sabtain.neonshapemerge.engine.EngineCallbacks
import com.sabtain.neonshapemerge.engine.GameConstants
import com.sabtain.neonshapemerge.engine.GamePhase
import com.sabtain.neonshapemerge.engine.PhysicsEngine
import com.sabtain.neonshapemerge.engine.utcDateSeed
import com.sabtain.neonshapemerge.rendering.GameCanvas
import com.sabtain.neonshapemerge.services.AudioHapticService
import com.sabtain.neonshapemerge.services.NetworkService
import com.sabtain.neonshapemerge.services.StorageService
import com.sabtain.neonshapemerge.ui.EvolutionRingBar
import com.sabtain.neonshapemerge.ui.NameModalDialog
import com.sabtain.neonshapemerge.ui.NetworkPanel
import com.sabtain.neonshapemerge.ui.TopHudBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GameScreen() }
    }
}

@Composable
fun GameScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storage = remember { StorageService(context) }
    val audio = remember { AudioHapticService(context, storage, scope) }
    val network = remember { NetworkService(storage) }
    val engine = remember { PhysicsEngine() }

    var frameTick by remember { mutableLongStateOf(0L) }
    var isMuted by remember { mutableStateOf(audio.isMuted) }
    var showNameModal by remember { mutableStateOf(false) }
    var nameModalIsEdit by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    fun boardKey(daily: Boolean) = if (daily) "neon_board_daily" else "neon_board_classic"

    fun loadScores() {
        engine.highScoreClassic = storage.getInt("neon_high_classic", 0)
        engine.highScoreDaily = storage.getInt("neon_high_daily_${utcDateSeed()}", 0)
    }

    fun saveScores() {
        storage.setInt("neon_high_classic", engine.highScoreClassic)
        storage.setInt("neon_high_daily_${engine.activeDaySeed}", engine.highScoreDaily)
    }

    fun saveBoard() {
        if (engine.phase == GamePhase.PLAYING) {
            storage.setString(boardKey(engine.isDailyMode), engine.serializeBoard())
        }
    }

    fun switchMode() {
        if (engine.phase == GamePhase.PLAYING) saveBoard()
        engine.isDailyMode = !engine.isDailyMode
        engine.activeDaySeed = utcDateSeed()
        loadScores()
        engine.particles.clear(); engine.shockwaves.clear(); engine.floatingTexts.clear()
        val saved = storage.getString(boardKey(engine.isDailyMode))
        if (saved == null || !engine.deserializeBoard(saved)) engine.reset()
        frameTick++
    }

    fun toBoxX(px: Float): Float {
        if (canvasSize.width == 0 || canvasSize.height == 0) return GameConstants.BOX_WIDTH * 0.5f
        val sc = min(canvasSize.width / GameConstants.BOX_WIDTH, canvasSize.height / GameConstants.BOX_HEIGHT)
        val offX = (canvasSize.width - GameConstants.BOX_WIDTH * sc) * 0.5f
        return (px - offX) / max(sc, 0.001f)
    }

    LaunchedEffect(Unit) {
        engine.callbacks = EngineCallbacks(
            onDrop = { audio.playDrop(it) },
            onSwap = { audio.playSwap() },
            onCollision = { spd, lvl -> audio.playCollision(spd, lvl) },
            onMerge = { lvl, combo -> audio.playMerge(lvl, combo) },
            onSupernova = { audio.playSupernova() },
            onGameOver = {
                audio.playGameOver()
                storage.remove(boardKey(engine.isDailyMode))
            },
            onHighScore = { daily, sc ->
                saveScores()
                scope.launch { network.submitScore(daily, sc) }
            },
            onHighTierMerge = { tier -> scope.launch { network.pushMergeTicker(tier) } },
            onBoardChanged = { saveBoard() }
        )
        loadScores()
        val saved = storage.getString(boardKey(engine.isDailyMode))
        if (saved == null || !engine.deserializeBoard(saved)) engine.phase = GamePhase.TITLE

        val hasName = network.initProfile()
        if (!hasName) {
            nameInput = ""
            nameModalIsEdit = false
            showNameModal = true
        }
        launch {
            while (isActive) {
                network.fetchNetworkData()
                delay(15_000L)
            }
        }
        var lastNs = 0L
        while (isActive) {
            withFrameNanos { nowNs ->
                if (lastNs != 0L) {
                    val dt = (nowNs - lastNs) / 1_000_000_000f
                    engine.update(dt)
                    frameTick++
                }
                lastNs = nowNs
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GameConstants.BgColor)
            .safeDrawingPadding()
    ) {
        TopHudBar(
            score = engine.score,
            highScore = engine.activeHighScore,
            rival = network.computeNextRival(engine.isDailyMode, engine.score),
            isDailyMode = engine.isDailyMode,
            isMuted = isMuted,
            holdLevel = engine.holdLevel,
            nextLevel = engine.nextLevel,
            elapsedTime = engine.elapsedTime,
            onToggleMode = { switchMode() },
            onToggleMute = { isMuted = audio.toggleMute() },
            onRestart = {
                storage.remove(boardKey(engine.isDailyMode))
                engine.reset()
                frameTick++
            },
            onOpenName = {
                nameInput = network.username
                nameModalIsEdit = true
                showNameModal = true
            },
            onHoldSwap = {
                engine.doHoldSwap()
                frameTick++
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .padding(horizontal = 10.dp)
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (engine.phase == GamePhase.PLAYING && !showNameModal) {
                            engine.setAimX(toBoxX(down.position.x))
                        }
                        var current = down
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == current.id } ?: break
                            if (engine.phase == GamePhase.PLAYING && !showNameModal) {
                                engine.setAimX(toBoxX(change.position.x))
                            }
                            if (!change.pressed) {
                                if (engine.phase == GamePhase.PLAYING && !showNameModal) {
                                    engine.dropCurrentOrb()
                                }
                                break
                            }
                            current = change
                        }
                    }
                }
        ) {
            GameCanvas(engine = engine, frameTick = frameTick, modifier = Modifier.fillMaxSize())

            if (engine.phase == GamePhase.TITLE) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)).clickable { engine.reset(); frameTick++ },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("NEON SHAPE-MERGE", color = GameConstants.NeonCyan, fontSize = 28.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("DRAG TO AIM  •  RELEASE TO DROP", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(20.dp))
                        Text("TAP TO START", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else if (engine.phase == GamePhase.GAME_OVER) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.80f)).clickable { storage.remove(boardKey(engine.isDailyMode)); engine.reset(); frameTick++ },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("GAME OVER", color = GameConstants.DangerRed, fontSize = 34.sp, fontWeight = FontWeight.Black)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(if (engine.isDailyMode) "DAILY FINAL SCORE" else "FINAL SCORE", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${engine.score}", color = GameConstants.NeonCyan, fontSize = 34.sp, fontWeight = FontWeight.Black)
                        Spacer(modifier = Modifier.height(18.dp))
                        Text("TAP TO RESTART", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        EvolutionRingBar(maxTierReached = engine.maxTierReached, elapsedTime = engine.elapsedTime)
        NetworkPanel(
            isDailyMode = engine.isDailyMode,
            totalPlayers = network.totalPlayers,
            playerId = network.playerId,
            board = if (engine.isDailyMode) network.dailyBoard else network.classicBoard,
            ticker = network.ticker
        )
    }

    if (showNameModal) {
        NameModalDialog(
            text = nameInput,
            isEdit = nameModalIsEdit,
            onTextChange = { nameInput = it },
            onSave = {
                showNameModal = false
                val chosen = nameInput
                scope.launch { network.registerProfile(chosen) }
            },
            onSecondary = {
                showNameModal = false
                if (!nameModalIsEdit) scope.launch { network.registerProfile("") }
            }
        )
    }
}
