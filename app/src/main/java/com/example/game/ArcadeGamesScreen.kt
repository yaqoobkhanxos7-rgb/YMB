package com.example.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.AnimationSettings
import com.example.audio.AudioSettingsState
import com.example.audio.MusicChannel
import com.example.audio.SoundEffectId
import com.example.audio.VrAudioManager
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldVip
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletNeon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ArcadeGameType(val title: String, val subtitle: String) {
    TIC_TAC_TOE("Tic-Tac-Toe Royal", "Neon 3x3 Strategy vs AI"),
    DICE_ARENA("Neon Dice Duel", "High-Low & Lucky 7 Roll"),
    MEMORY_GRID("Cyber Memory Grid", "Match 6 Pairs for Rewards")
}

@Composable
fun ArcadeGameScreen(
    gameType: ArcadeGameType,
    userCoins: Long,
    audioManager: VrAudioManager,
    audioState: AudioSettingsState,
    animations: AnimationSettings,
    onMatchFinished: (stakeCoins: Long, won: Boolean, draw: Boolean, isVip: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    LaunchedEffect(gameType) {
        audioManager.playSfx(SoundEffectId.GAME_SELECT)
        audioManager.switchMusicChannel(MusicChannel.ARCADE)
    }
    DisposableEffect(Unit) {
        onDispose { audioManager.switchMusicChannel(MusicChannel.HOMEPAGE) }
    }

    var stake by remember { mutableLongStateOf(0L) }
    val stakes = listOf(0L, 20L, 50L, 150L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF140B29), ObsidianBg)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text(gameType.title, style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    Text("${gameType.subtitle} • Coins: $userCoins", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            IconButton(onClick = { audioManager.toggleMute() }) {
                Icon(
                    if (audioState.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Mute",
                    tint = if (audioState.isMuted) CrimsonAlert else EmeraldVip
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Stake bar
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stakes.forEach { s ->
                val enabled = s == 0L || userCoins >= s
                val selected = stake == s
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) VioletNeon.copy(alpha = 0.25f) else ObsidianCard,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, if (selected) VioletNeon else ObsidianBorder, RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) {
                            audioManager.playSfx(SoundEffectId.ENTRY_AMOUNT_SELECT)
                            stake = s
                        }
                ) {
                    Text(
                        text = if (s == 0L) strings.freeLabel else "$s C",
                        textAlign = TextAlign.Center,
                        color = if (enabled) (if (selected) VioletNeon else TextPrimary) else TextSecondary.copy(alpha = 0.4f),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (gameType) {
            ArcadeGameType.TIC_TAC_TOE -> TicTacToeContent(stake, audioManager, animations, onMatchFinished)
            ArcadeGameType.DICE_ARENA -> DiceArenaContent(stake, audioManager, animations, onMatchFinished)
            ArcadeGameType.MEMORY_GRID -> MemoryGridContent(stake, audioManager, animations, onMatchFinished)
        }
    }
}

@Composable
private fun TicTacToeContent(
    stake: Long,
    audioManager: VrAudioManager,
    animations: AnimationSettings,
    onMatchFinished: (Long, Boolean, Boolean, Boolean) -> Unit
) {
    var cells by remember { mutableStateOf(List(9) { "" }) }
    var status by remember { mutableStateOf("Your Turn (X) • Tap any cell") }
    var finished by remember { mutableStateOf(false) }
    var winLine by remember { mutableStateOf<List<Int>>(emptyList()) }
    val scope = rememberCoroutineScope()

    val lines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun checkWinner(b: List<String>): Pair<String?, List<Int>> {
        lines.forEach { l ->
            if (b[l[0]].isNotEmpty() && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) {
                return b[l[0]] to l
            }
        }
        return null to emptyList()
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GridOn, contentDescription = null, tint = ElectricCyan)
                Spacer(Modifier.width(8.dp))
                Text(status, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (r in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            val valStr = cells[idx]
                            val isWinCell = idx in winLine
                            val scale by animateFloatAsState(
                                targetValue = if (valStr.isNotEmpty()) 1f else 0.94f,
                                animationSpec = tween(if (animations.gamePieceAnimationsEnabled) 220 else 1),
                                label = "tttScale"
                            )
                            Surface(
                                color = if (isWinCell) EmeraldDark else ObsidianSurface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .size(88.dp)
                                    .scale(scale)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        1.5.dp,
                                        when {
                                            isWinCell -> EmeraldVip
                                            valStr == "X" -> ElectricCyan
                                            valStr == "O" -> RoyalGold
                                            else -> ObsidianBorder
                                        },
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable(enabled = !finished && valStr.isEmpty()) {
                                        val next = cells.toMutableList()
                                        next[idx] = "X"
                                        cells = next
                                        audioManager.playSfx(SoundEffectId.PIECE_PLACE_P1)
                                        val (w, l) = checkWinner(next)
                                        if (w == "X") {
                                            winLine = l
                                            finished = true
                                            status = "You Win!"
                                            audioManager.playSfx(SoundEffectId.GAME_WIN)
                                            onMatchFinished(stake, true, false, false)
                                        } else if (next.none { it.isEmpty() }) {
                                            finished = true
                                            status = "Draw Match!"
                                            audioManager.playSfx(SoundEffectId.GAME_DRAW)
                                            onMatchFinished(stake, false, true, false)
                                        } else {
                                            status = "AI Thinking..."
                                            scope.launch {
                                                delay(420L)
                                                val empty = next.indices.filter { next[it].isEmpty() }
                                                val aiMove = empty.firstOrNull { cand ->
                                                    val t = next.toMutableList().apply { this[cand] = "O" }
                                                    checkWinner(t).first == "O"
                                                } ?: empty.firstOrNull { cand ->
                                                    val t = next.toMutableList().apply { this[cand] = "X" }
                                                    checkWinner(t).first == "X"
                                                } ?: if (4 in empty) 4 else empty.random()
                                                next[aiMove] = "O"
                                                cells = next.toList()
                                                audioManager.playSfx(SoundEffectId.PIECE_PLACE_P2)
                                                val (w2, l2) = checkWinner(next)
                                                if (w2 == "O") {
                                                    winLine = l2
                                                    finished = true
                                                    status = "AI Wins!"
                                                    audioManager.playSfx(SoundEffectId.GAME_LOSE)
                                                    onMatchFinished(stake, false, false, false)
                                                } else if (next.none { it.isEmpty() }) {
                                                    finished = true
                                                    status = "Draw Match!"
                                                    audioManager.playSfx(SoundEffectId.GAME_DRAW)
                                                    onMatchFinished(stake, false, true, false)
                                                } else {
                                                    status = "Your Turn (X)"
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = valStr,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (valStr == "X") ElectricCyan else RoyalGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = {
                audioManager.playSfx(SoundEffectId.NEW_MATCH)
                cells = List(9) { "" }
                winLine = emptyList()
                finished = false
                status = "Your Turn (X)"
            }) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(LocalAppStrings.current.newRoundBtn)
            }
        }
    }
}

@Composable
private fun DiceArenaContent(
    stake: Long,
    audioManager: VrAudioManager,
    animations: AnimationSettings,
    onMatchFinished: (Long, Boolean, Boolean, Boolean) -> Unit
) {
    var yourRoll by remember { mutableIntStateOf(0) }
    var dealerRoll by remember { mutableIntStateOf(0) }
    var isRolling by remember { mutableStateOf(false) }
    var outcomeText by remember { mutableStateOf("Roll 2D6 vs Arena Dealer — Higher total wins!") }
    val scope = rememberCoroutineScope()

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Casino, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(8.dp))
            Text(outcomeText, style = MaterialTheme.typography.titleMedium, color = TextPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("YOU", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(86.dp).border(2.dp, ElectricCyan, RoundedCornerShape(16.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(if (yourRoll == 0) "?" else "$yourRoll", style = MaterialTheme.typography.displayLarge, color = ElectricCyan)
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DEALER", style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(86.dp).border(2.dp, RoyalGold, RoundedCornerShape(16.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(if (dealerRoll == 0) "?" else "$dealerRoll", style = MaterialTheme.typography.displayLarge, color = RoyalGold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                enabled = !isRolling,
                onClick = {
                    isRolling = true
                    audioManager.playSfx(SoundEffectId.DICE_ROLL)
                    scope.launch {
                        val steps = if (animations.gamePieceAnimationsEnabled) 7 else 1
                        repeat(steps) {
                            yourRoll = Random.nextInt(2, 13)
                            dealerRoll = Random.nextInt(2, 13)
                            delay(65L)
                        }
                        val finalYou = Random.nextInt(1, 7) + Random.nextInt(1, 7)
                        val finalDealer = Random.nextInt(1, 7) + Random.nextInt(1, 7)
                        yourRoll = finalYou
                        dealerRoll = finalDealer
                        isRolling = false
                        when {
                            finalYou > finalDealer -> {
                                outcomeText = "You Rolled $finalYou vs $finalDealer — YOU WIN!"
                                audioManager.playSfx(SoundEffectId.GAME_WIN)
                                onMatchFinished(stake, true, false, false)
                            }
                            finalYou == finalDealer -> {
                                outcomeText = "Tie $finalYou vs $finalDealer — DRAW!"
                                audioManager.playSfx(SoundEffectId.GAME_DRAW)
                                onMatchFinished(stake, false, true, false)
                            }
                            else -> {
                                outcomeText = "Dealer Rolled $finalDealer vs $finalYou — Try Again!"
                                audioManager.playSfx(SoundEffectId.GAME_LOSE)
                                onMatchFinished(stake, false, false, false)
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                val strings = LocalAppStrings.current
                Text(if (isRolling) strings.rollingLabel else strings.rollDiceBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MemoryGridContent(
    stake: Long,
    audioManager: VrAudioManager,
    animations: AnimationSettings,
    onMatchFinished: (Long, Boolean, Boolean, Boolean) -> Unit
) {
    val symbols = remember { listOf("◆", "★", "▲", "●", "✦", "❖") }
    var cards by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    var flipped by remember { mutableStateOf(listOf<Int>()) }
    var moves by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Memory, contentDescription = null, tint = EmeraldVip)
                Spacer(Modifier.width(8.dp))
                Text("Pairs: ${matched.size / 2}/6 • Moves: $moves", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0..3) {
                            val idx = r * 4 + c
                            val isFaceUp = idx in matched || idx in flipped
                            Surface(
                                color = if (idx in matched) EmeraldDark else if (isFaceUp) ObsidianSurface else Color(0xFF1E294A),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        1.5.dp,
                                        if (idx in matched) EmeraldVip else if (isFaceUp) ElectricCyan else ObsidianBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = !locked && !isFaceUp && !won) {
                                        audioManager.playSfx(SoundEffectId.TILE_FLIP)
                                        val nextFlip = flipped + idx
                                        flipped = nextFlip
                                        if (nextFlip.size == 2) {
                                            moves++
                                            val first = nextFlip[0]
                                            val second = nextFlip[1]
                                            if (cards[first] == cards[second]) {
                                                val nextMatched = matched + first + second
                                                matched = nextMatched
                                                flipped = emptyList()
                                                audioManager.playSfx(SoundEffectId.CLAIM_COINS)
                                                if (nextMatched.size == 12) {
                                                    won = true
                                                    audioManager.playSfx(SoundEffectId.GAME_WIN)
                                                    onMatchFinished(stake, true, false, false)
                                                }
                                            } else {
                                                locked = true
                                                scope.launch {
                                                    delay(if (animations.gamePieceAnimationsEnabled) 600L else 250L)
                                                    flipped = emptyList()
                                                    locked = false
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isFaceUp) cards[idx] else "VR",
                                        style = if (isFaceUp) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.labelLarge,
                                        color = if (isFaceUp) ElectricCyan else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = won, enter = fadeIn() + scaleIn()) {
                Text(
                    text = "All 6 Pairs Cleared in $moves Moves! Reward Credited!",
                    color = EmeraldVip,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = {
                audioManager.playSfx(SoundEffectId.NEW_MATCH)
                cards = (symbols + symbols).shuffled()
                matched = emptySet()
                flipped = emptyList()
                moves = 0
                won = false
                locked = false
            }) {
                Text(LocalAppStrings.current.shuffleBoardBtn)
            }
        }
    }
}
