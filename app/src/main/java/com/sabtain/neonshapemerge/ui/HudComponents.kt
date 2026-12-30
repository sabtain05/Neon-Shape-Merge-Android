package com.sabtain.neonshapemerge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sabtain.neonshapemerge.engine.GameConstants
import com.sabtain.neonshapemerge.engine.LeaderboardEntry
import com.sabtain.neonshapemerge.engine.RivalInfo
import com.sabtain.neonshapemerge.rendering.MiniOrb

@Composable
fun TopHudBar(
    score: Int,
    highScore: Int,
    rival: RivalInfo,
    isDailyMode: Boolean,
    isMuted: Boolean,
    holdLevel: Int,
    nextLevel: Int,
    elapsedTime: Float,
    onToggleMode: () -> Unit,
    onToggleMute: () -> Unit,
    onRestart: () -> Unit,
    onOpenName: () -> Unit,
    onHoldSwap: () -> Unit
) {
    val modeCol = if (isDailyMode) GameConstants.NeonGold else GameConstants.NeonCyan
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("SCORE ", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("$score", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Text("HIGH: $highScore", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            when {
                rival.name != null -> Text("RIVAL: +${rival.pointsNeeded} to pass ${rival.name}", color = GameConstants.NeonGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                rival.isRankOne -> Text("RANK #1 IN ARENA!", color = GameConstants.NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                else -> Spacer(modifier = Modifier.height(13.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                PillButton(if (isDailyMode) "DAILY" else "CLASSIC", modeCol, onToggleMode)
                PillButton(if (isMuted) "SFX OFF" else "SFX ON", if (isMuted) GameConstants.DangerRed else GameConstants.NeonCyan, onToggleMute)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                PillButton("RESTART", Color(0xFFFF6E6E), onRestart)
                PillButton("NAME", Color.White, onOpenName)
            }
        }

        Spacer(modifier = Modifier.width(6.dp))
        SlotBox(if (holdLevel >= 0) "USE" else "HOLD", if (holdLevel >= 0) GameConstants.NeonGold else GameConstants.NeonCyan, holdLevel, elapsedTime * 0.5f, onHoldSwap)
        Spacer(modifier = Modifier.width(5.dp))
        SlotBox("NEXT", Color.White.copy(alpha = 0.4f), nextLevel, elapsedTime * 0.6f, null)
    }
}

@Composable
private fun PillButton(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(label, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SlotBox(label: String, borderCol: Color, orbLevel: Int, angle: Float, onClick: (() -> Unit)?) {
    val mod = Modifier
        .size(width = 50.dp, height = 56.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(GameConstants.PanelBg.copy(alpha = 0.92f))
        .border(1.2.dp, borderCol.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Column(modifier = mod, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(label, color = borderCol, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(2.dp))
        if (orbLevel >= 0) MiniOrb(orbLevel, 12.5f, angleRad = angle)
        else Text("TAP", color = Color.White.copy(alpha = 0.35f), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EvolutionRingBar(maxTierReached: Int, elapsedTime: Float) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..9) {
            val unlocked = i <= maxTierReached
            MiniOrb(i, 5.5f + i * 0.72f, alpha = if (unlocked) 1f else 0.25f, angleRad = if (unlocked) elapsedTime * 0.5f else 0f)
        }
    }
}

@Composable
fun NetworkPanel(
    isDailyMode: Boolean,
    totalPlayers: Int,
    playerId: String,
    board: List<LeaderboardEntry>,
    ticker: List<String>
) {
    val modeCol = if (isDailyMode) GameConstants.NeonGold else GameConstants.NeonCyan
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GameConstants.PanelBg)
            .border(1.dp, GameConstants.NeonCyan.copy(alpha = 0.35f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(5f)) {
                Text("GLOBAL NETWORK", color = GameConstants.NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text("Players: $totalPlayers", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(3.dp))
                Text("LIVE FEED", color = GameConstants.NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                if (ticker.isEmpty()) {
                    Text("Waiting for Tier 8+ merges...", color = Color.White.copy(alpha = 0.45f), fontSize = 10.sp)
                } else {
                    ticker.take(3).forEach { line ->
                        Text(line, color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Column(modifier = Modifier.weight(6f)) {
                Text(if (isDailyMode) "DAILY TOP 5" else "CLASSIC TOP 5", color = modeCol, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                if (board.isEmpty()) {
                    Text("No scores yet", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                } else {
                    board.take(5).forEachIndexed { i, entry ->
                        val isSelf = entry.id == playerId
                        val rowCol = when {
                            isSelf -> GameConstants.NeonCyan
                            i == 0 -> GameConstants.NeonGold
                            else -> Color.White.copy(alpha = 0.9f)
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("${i + 1}. ${entry.name}", color = rowCol, fontSize = 11.sp, fontWeight = if (isSelf || i == 0) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${entry.score}", color = rowCol, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("A Sabtain Ali production", color = Color.White.copy(alpha = 0.42f), fontSize = 10.sp)
    }
}

@Composable
fun NameModalDialog(
    text: String,
    isEdit: Boolean,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onSecondary: () -> Unit
) {
    Dialog(onDismissRequest = { if (isEdit) onSecondary() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xF50F162C))
                .border(1.2.dp, GameConstants.NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("NEON NETWORK", color = GameConstants.NeonCyan, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Enter your username for Global & Daily Leaderboards", color = Color.White.copy(alpha = 0.68f), fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 15) onTextChange(it) },
                singleLine = true,
                placeholder = { Text("Type username...", color = Color.White.copy(alpha = 0.35f)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onSecondary) { Text(if (isEdit) "CANCEL" else "GUEST", color = Color.White) }
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(containerColor = GameConstants.NeonCyan, contentColor = Color(0xFF06101F)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("SAVE & PLAY", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
