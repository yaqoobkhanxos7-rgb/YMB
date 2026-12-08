package com.example.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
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
import kotlinx.coroutines.delay
import kotlin.math.hypot

@Composable
fun MillsGameScreen(
    isVipMode: Boolean,
    userCoins: Long,
    audioManager: VrAudioManager,
    audioState: AudioSettingsState,
    animations: AnimationSettings,
    onMatchFinished: (stakeCoins: Long, won: Boolean, draw: Boolean, isVip: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedStake by remember { mutableLongStateOf(0L) } // 0 = Free Play!
    var opponentType by remember { mutableStateOf(MillsOpponentType.SMART_AI) }
    var matchStarted by remember { mutableStateOf(false) }
    var isMatchmaking by remember { mutableStateOf(false) }
    var opponentName by remember { mutableStateOf("VR Bot Master") }
    var showRulesDialog by remember { mutableStateOf(false) }
    var gameState by remember { mutableStateOf(MillsGameState()) }
    var matchRewardReported by remember { mutableStateOf(false) }
    var joinBannerVisible by remember { mutableStateOf(false) }

    val stakes = if (isVipMode) listOf(0L, 500L, 1000L, 2500L, 5000L) else listOf(0L, 25L, 50L, 100L, 250L)
    val accentColor = if (isVipMode) RoyalGold else ElectricCyan
    val secondaryColor = if (isVipMode) EmeraldVip else RoyalGold

    // Switch music channel on enter, restore Homepage BGM on leave
    LaunchedEffect(isVipMode) {
        audioManager.playSfx(SoundEffectId.MILLS_OPEN)
        audioManager.switchMusicChannel(if (isVipMode) MusicChannel.MILLS_VIP else MusicChannel.MILLS_NORMAL)
    }
    DisposableEffect(Unit) {
        onDispose {
            audioManager.switchMusicChannel(MusicChannel.HOMEPAGE)
        }
    }

    // Simulated matchmaking flow for ARENA_MATCH
    LaunchedEffect(isMatchmaking) {
        if (isMatchmaking) {
            delay(1600L)
            val names = listOf("Aarav_Pro", "ZoyaQueen", "KabirX", "Neha_VIP", "RohanMills")
            opponentName = names.random()
            isMatchmaking = false
            matchStarted = true
            joinBannerVisible = true
            gameState = MillsGameState()
            matchRewardReported = false
            audioManager.playSfx(SoundEffectId.OPPONENT_JOIN)
            audioManager.playSfx(SoundEffectId.MATCH_JOIN)
            delay(2600L)
            joinBannerVisible = false
        }
    }

    // Handle AI turns cleanly without blocking UI responsiveness
    LaunchedEffect(
        gameState.currentTurn,
        gameState.phase,
        gameState.selectedNode,
        matchStarted,
        opponentType
    ) {
        if (matchStarted &&
            opponentType != MillsOpponentType.LOCAL_DUEL &&
            gameState.currentTurn == PlayerSide.P2 &&
            gameState.phase != MillsPhase.FINISHED
        ) {
            val aiDelay = (550L / animations.speedMultiplier).toLong().coerceIn(250L, 900L)
            delay(aiDelay)
            val node = MillsEngine.chooseAiNode(gameState)
            if (node != null) {
                val outcome = MillsEngine.handleNodeTap(gameState, node)
                gameState = outcome.newState
                triggerMillsOutcomeSfx(audioManager, outcome)
            }
        }
    }

    // Report finished match outcome once
    LaunchedEffect(gameState.phase) {
        if (gameState.phase == MillsPhase.FINISHED && !matchRewardReported) {
            matchRewardReported = true
            val winner = gameState.result?.winner
            onMatchFinished(
                selectedStake,
                winner == PlayerSide.P1,
                winner == null,
                isVipMode
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (isVipMode) listOf(Color(0xFF061A17), ObsidianBg, Color(0xFF141106))
                    else listOf(Color(0xFF09132B), ObsidianBg)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Top Header with visible Mute + Rules + Back
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                        onBack()
                    },
                    modifier = Modifier.testTag("mills_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isVipMode) strings.millsVipLoungeTitle else strings.millsArenaTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = accentColor
                        )
                        if (isVipMode) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.AutoAwesome, contentDescription = "VIP", tint = RoyalGold, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = "${strings.millsCardTitle} • $userCoins ${strings.coinsLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Row {
                IconButton(
                    onClick = {
                        audioManager.playSfx(SoundEffectId.MENU_OPEN)
                        showRulesDialog = true
                    },
                    modifier = Modifier.testTag("mills_rules_button")
                ) {
                    Icon(Icons.Default.HelpOutline, contentDescription = "Mills Rules", tint = accentColor)
                }
                IconButton(
                    onClick = { audioManager.toggleMute() },
                    modifier = Modifier.testTag("mills_mute_button")
                ) {
                    Icon(
                        if (audioState.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (audioState.isMuted) "Unmute Audio" else "Mute Audio",
                        tint = if (audioState.isMuted) CrimsonAlert else EmeraldVip
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (!matchStarted && !isMatchmaking) {
            // Lobby & Entry Stake Selection Card
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (isVipMode) strings.chooseModeVip else strings.chooseModeNormal,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MillsOpponentType.entries.forEach { type ->
                            val selected = opponentType == type
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    audioManager.playSfx(SoundEffectId.TAB_SWITCH)
                                    opponentType = type
                                },
                                label = { Text(type.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                    selectedLabelColor = accentColor
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = strings.entryStakeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stakes.forEach { stake ->
                            val selected = selectedStake == stake
                            val affordable = stake == 0L || userCoins >= stake
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    selected -> accentColor.copy(alpha = 0.24f)
                                    affordable -> ObsidianSurface
                                    else -> ObsidianSurface.copy(alpha = 0.4f)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accentColor else ObsidianBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = affordable) {
                                        audioManager.playSfx(SoundEffectId.ENTRY_AMOUNT_SELECT)
                                        if (isVipMode) audioManager.playSfx(SoundEffectId.VIP_INTERACT)
                                        selectedStake = stake
                                    }
                                    .testTag("stake_chip_$stake")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (stake == 0L) strings.freeLabel else "$stake",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (affordable) (if (selected) accentColor else TextPrimary) else TextSecondary.copy(alpha = 0.45f)
                                    )
                                    Text(
                                        text = if (stake == 0L) strings.playLabel else strings.coinsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = {
                            if (opponentType == MillsOpponentType.ARENA_MATCH) {
                                audioManager.playSfx(SoundEffectId.NEW_MATCH)
                                isMatchmaking = true
                            } else {
                                opponentName = if (opponentType == MillsOpponentType.LOCAL_DUEL) "Player 2" else "VR Grandmaster AI"
                                gameState = MillsGameState()
                                matchRewardReported = false
                                matchStarted = true
                                audioManager.playSfx(SoundEffectId.MATCH_JOIN)
                                if (isVipMode) audioManager.playSfx(SoundEffectId.VIP_INTERACT)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_mills_match_button")
                    ) {
                        Text(
                            text = if (selectedStake == 0L) strings.startFreeMillsBtn else "$selectedStake ${strings.coinsLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else if (isMatchmaking) {
            // Smooth Matchmaking Loader
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp)
                    .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = accentColor, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = if (isVipMode) "Matching in VIP Lounge..." else "Finding Online Arena Opponent...",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Entry Stake: ${if (selectedStake == 0L) "Free Play" else "$selectedStake Coins"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = {
                        isMatchmaking = false
                        audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                    }) {
                        Text("Cancel")
                    }
                }
            }
        } else {
            // Opponent Joined Visual Banner
            AnimatedVisibility(visible = joinBannerVisible, enter = fadeIn() + scaleIn()) {
                Surface(
                    color = EmeraldDark,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .border(1.dp, EmeraldVip, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = EmeraldVip)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "$opponentName joined the match!",
                            color = EmeraldVip,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Active Player Turn Indicators + Piece Counts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerStatusPill(
                    name = strings.youP1Label,
                    color = ElectricCyan,
                    toPlace = gameState.p1ToPlace,
                    onBoard = MillsEngine.countOnBoard(gameState.board, PlayerSide.P1),
                    isActive = gameState.currentTurn == PlayerSide.P1 && gameState.phase != MillsPhase.FINISHED,
                    animatePulse = animations.gamePieceAnimationsEnabled,
                    modifier = Modifier.weight(1f)
                )
                PlayerStatusPill(
                    name = opponentName,
                    color = RoyalGold,
                    toPlace = gameState.p2ToPlace,
                    onBoard = MillsEngine.countOnBoard(gameState.board, PlayerSide.P2),
                    isActive = gameState.currentTurn == PlayerSide.P2 && gameState.phase != MillsPhase.FINISHED,
                    animatePulse = animations.gamePieceAnimationsEnabled,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Status Banner
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = gameState.statusBanner,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (gameState.phase == MillsPhase.REMOVING) CrimsonAlert else accentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Animated Mills Game Board
            MillsBoardCanvas(
                state = gameState,
                isVipMode = isVipMode,
                animations = animations,
                onNodeTapped = { node ->
                    // Block user taps while AI is thinking
                    val isAiTurn = opponentType != MillsOpponentType.LOCAL_DUEL && gameState.currentTurn == PlayerSide.P2
                    if (!isAiTurn) {
                        val outcome = MillsEngine.handleNodeTap(gameState, node)
                        gameState = outcome.newState
                        triggerMillsOutcomeSfx(audioManager, outcome)
                    }
                }
            )

            Spacer(Modifier.height(14.dp))

            // Match Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        audioManager.playSfx(SoundEffectId.REMATCH_REQUEST)
                        gameState = MillsGameState()
                        matchRewardReported = false
                    },
                    modifier = Modifier.weight(1f).testTag("mills_rematch_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.rematchBtn)
                }

                if (opponentType == MillsOpponentType.ARENA_MATCH && gameState.phase != MillsPhase.FINISHED) {
                    OutlinedButton(
                        onClick = {
                            audioManager.playSfx(SoundEffectId.OPPONENT_DISCONNECT)
                            gameState = gameState.copy(
                                phase = MillsPhase.FINISHED,
                                result = MillsMatchResult(null, strings.drawTitle),
                                statusBanner = strings.drawTitle
                            )
                            audioManager.playSfx(SoundEffectId.GAME_DRAW)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.offerDrawBtn)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                            matchStarted = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.changeModeBtn)
                    }
                }
            }

            // Victory / Defeat / Draw Result Banner
            AnimatedVisibility(
                visible = gameState.phase == MillsPhase.FINISHED && gameState.result != null,
                enter = fadeIn() + scaleIn()
            ) {
                val res = gameState.result
                if (res != null) {
                    val won = res.winner == PlayerSide.P1
                    val draw = res.winner == null
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                won -> EmeraldDark
                                draw -> ObsidianCard
                                else -> Color(0xFF2B101A)
                            }
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .border(
                                1.5.dp,
                                when {
                                    won -> EmeraldVip
                                    draw -> RoyalGold
                                    else -> CrimsonAlert
                                },
                                RoundedCornerShape(18.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (won) Icons.Default.EmojiEvents else Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (won) RoyalGold else if (draw) ElectricCyan else CrimsonAlert,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = when {
                                    won -> strings.victoryTitle
                                    draw -> strings.drawTitle
                                    else -> if (opponentType == MillsOpponentType.LOCAL_DUEL) "PLAYER 2!" else strings.defeatTitle
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(res.reason, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = when {
                                    won && selectedStake == 0L -> "+15 ${strings.coinsLabel} • +${if (isVipMode) 40 else 20} ${strings.rewardPtsCap}"
                                    won -> "+$selectedStake ${strings.coinsLabel} • +${if (isVipMode) 40 else 20} ${strings.rewardPtsCap}"
                                    draw -> "+10 ${strings.rewardPtsCap}"
                                    else -> "+5 ${strings.rewardPtsCap}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = secondaryColor
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    audioManager.playSfx(SoundEffectId.NEW_MATCH)
                                    gameState = MillsGameState()
                                    matchRewardReported = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianBg)
                            ) {
                                Text(strings.playAgainBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = {
                audioManager.playSfx(SoundEffectId.MENU_CLOSE)
                showRulesDialog = false
            },
            title = { Text(strings.millsRulesTitle) },
            text = {
                Text(
                    "1. Placing Phase: Each player has 9 pieces. Take turns placing on any empty intersection.\n\n" +
                        "2. Forming a Mill: Align 3 of your pieces horizontally or vertically to form a Mill and remove 1 opponent piece (non-mill pieces first).\n\n" +
                        "3. Moving Phase: Slide pieces to adjacent connected intersections.\n\n" +
                        "4. Flying Phase: When reduced to 3 pieces, jump to ANY empty node!\n\n" +
                        "5. Win: Reduce opponent to 2 pieces or block all their legal moves."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    audioManager.playSfx(SoundEffectId.MENU_CLOSE)
                    showRulesDialog = false
                }) { Text(strings.gotItBtn) }
            }
        )
    }
}

private fun triggerMillsOutcomeSfx(audioManager: VrAudioManager, outcome: MillsEngine.StepOutcome) {
    when (outcome.feedback) {
        MillsEngine.ActionFeedback.PLACED -> {
            audioManager.playSfx(if (outcome.actingPlayer == PlayerSide.P1) SoundEffectId.PIECE_PLACE_P1 else SoundEffectId.PIECE_PLACE_P2)
            audioManager.playSfx(SoundEffectId.TURN_COMPLETE)
        }
        MillsEngine.ActionFeedback.MOVED -> {
            audioManager.playSfx(if (outcome.actingPlayer == PlayerSide.P1) SoundEffectId.PIECE_MOVE_P1 else SoundEffectId.PIECE_MOVE_P2)
            audioManager.playSfx(SoundEffectId.TURN_COMPLETE)
        }
        MillsEngine.ActionFeedback.SELECTED -> audioManager.playSfx(SoundEffectId.PIECE_SELECT)
        MillsEngine.ActionFeedback.MILL_FORMED -> audioManager.playSfx(SoundEffectId.MILL_FORMED)
        MillsEngine.ActionFeedback.REMOVED -> audioManager.playSfx(SoundEffectId.PIECE_REMOVE)
        MillsEngine.ActionFeedback.INVALID -> audioManager.playSfx(SoundEffectId.INVALID_MOVE)
        MillsEngine.ActionFeedback.WIN -> audioManager.playSfx(SoundEffectId.GAME_WIN)
        MillsEngine.ActionFeedback.LOSE -> audioManager.playSfx(SoundEffectId.GAME_LOSE)
        MillsEngine.ActionFeedback.DRAW -> audioManager.playSfx(SoundEffectId.GAME_DRAW)
    }
}

@Composable
private fun PlayerStatusPill(
    name: String,
    color: Color,
    toPlace: Int,
    onBoard: Int,
    isActive: Boolean,
    animatePulse: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "turn_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    val borderAlpha = if (isActive && animatePulse) pulseAlpha else if (isActive) 0.9f else 0.2f

    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(
            width = if (isActive) 1.5.dp else 1.dp,
            color = color.copy(alpha = borderAlpha),
            shape = RoundedCornerShape(14.dp)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
                Text(
                    text = "Hand: $toPlace • Board: $onBoard",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MillsBoardCanvas(
    state: MillsGameState,
    isVipMode: Boolean,
    animations: AnimationSettings,
    onNodeTapped: (Int) -> Unit
) {
    val moveProgress = remember { Animatable(1f) }
    val removeProgress = remember { Animatable(1f) }
    val animDuration = (280 / animations.speedMultiplier).toInt().coerceIn(120, 600)

    LaunchedEffect(state.lastMoveAnim?.timestamp) {
        if (state.lastMoveAnim != null && animations.gamePieceAnimationsEnabled) {
            moveProgress.snapTo(0f)
            moveProgress.animateTo(1f, tween(animDuration, easing = FastOutSlowInEasing))
        } else {
            moveProgress.snapTo(1f)
        }
    }

    LaunchedEffect(state.lastRemoveAnim?.timestamp) {
        if (state.lastRemoveAnim != null && animations.gamePieceAnimationsEnabled) {
            removeProgress.snapTo(0f)
            removeProgress.animateTo(1f, tween(animDuration, easing = FastOutSlowInEasing))
        } else {
            removeProgress.snapTo(1f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "board_glow")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glowPulse"
    )

    val boardLineColor = if (isVipMode) RoyalGold.copy(alpha = 0.65f) else ElectricCyan.copy(alpha = 0.50f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.radialGradient(
                    if (isVipMode) listOf(Color(0xFF14241E), ObsidianSurface)
                    else listOf(Color(0xFF121E3D), ObsidianSurface)
                )
            )
            .border(1.5.dp, boardLineColor, RoundedCornerShape(22.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state) {
                    detectTapGestures { tapOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        var bestIdx = -1
                        var bestDist = Float.MAX_VALUE
                        MillsEngine.nodeCoords.forEachIndexed { idx, norm ->
                            val px = norm.x * w
                            val py = norm.y * h
                            val d = hypot(tapOffset.x - px, tapOffset.y - py)
                            if (d < bestDist) {
                                bestDist = d
                                bestIdx = idx
                            }
                        }
                        if (bestIdx != -1 && bestDist <= w * 0.095f) {
                            onNodeTapped(bestIdx)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            fun toPx(idx: Int) = Offset(
                MillsEngine.nodeCoords[idx].x * w,
                MillsEngine.nodeCoords[idx].y * h
            )

            // Draw board lines
            MillsEngine.edges.forEach { (a, b) ->
                drawLine(
                    color = boardLineColor,
                    start = toPx(a),
                    end = toPx(b),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Highlight recently formed mill line
            state.lastFormedMill?.let { mill ->
                if (mill.size == 3) {
                    val pulseAlpha = if (animations.gamePieceAnimationsEnabled) glowPulse else 0.9f
                    drawLine(
                        color = EmeraldVip.copy(alpha = pulseAlpha),
                        start = toPx(mill[0]),
                        end = toPx(mill[2]),
                        strokeWidth = 9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Draw intersections & valid targets
            MillsEngine.nodeCoords.forEachIndexed { idx, _ ->
                val center = toPx(idx)
                val isTarget = idx in state.validTargets
                val isRemovable = idx in state.removableNodes
                drawCircle(
                    color = if (isTarget) EmeraldVip else boardLineColor,
                    radius = if (isTarget) 9.dp.toPx() else 5.5.dp.toPx(),
                    center = center
                )
                if (isTarget) {
                    drawCircle(
                        color = EmeraldVip.copy(alpha = if (animations.gamePieceAnimationsEnabled) glowPulse * 0.45f else 0.4f),
                        radius = 18.dp.toPx(),
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
                if (isRemovable) {
                    drawCircle(
                        color = CrimsonAlert.copy(alpha = if (animations.gamePieceAnimationsEnabled) glowPulse else 0.9f),
                        radius = 22.dp.toPx(),
                        center = center,
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                }
            }

            // Draw removal fade-out animation
            val removeAnim = state.lastRemoveAnim
            if (removeAnim != null && removeProgress.value < 1f) {
                val center = toPx(removeAnim.node)
                val alpha = 1f - removeProgress.value
                val radius = (18.dp.toPx()) * (1f + removeProgress.value * 0.8f)
                val color = if (removeAnim.removedPlayer == PlayerSide.P1) ElectricCyan else RoyalGold
                drawCircle(
                    color = color.copy(alpha = alpha * 0.7f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )
            }

            // Draw pieces (with smooth spring movement & placement scaling)
            state.board.forEachIndexed { idx, owner ->
                if (owner != null) {
                    val anim = state.lastMoveAnim
                    val isMovingTarget = anim != null && anim.toNode == idx && moveProgress.value < 1f
                    val drawCenter = if (isMovingTarget && anim?.fromNode != null) {
                        val start = toPx(anim.fromNode)
                        val end = toPx(anim.toNode)
                        Offset(
                            start.x + (end.x - start.x) * moveProgress.value,
                            start.y + (end.y - start.y) * moveProgress.value
                        )
                    } else {
                        toPx(idx)
                    }

                    val scale = if (isMovingTarget && anim?.fromNode == null) {
                        0.35f + 0.65f * moveProgress.value
                    } else 1f

                    val baseColor = if (owner == PlayerSide.P1) ElectricCyan else RoyalGold
                    val innerColor = if (owner == PlayerSide.P1) Color(0xFFE0FCFF) else Color(0xFFFFF4D2)
                    val pieceRadius = 15.dp.toPx() * scale

                    if (state.selectedNode == idx) {
                        drawCircle(
                            color = baseColor.copy(alpha = if (animations.gamePieceAnimationsEnabled) glowPulse * 0.55f else 0.5f),
                            radius = 23.dp.toPx(),
                            center = drawCenter
                        )
                    }

                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = pieceRadius + 2.dp.toPx(),
                        center = drawCenter + Offset(0f, 3.dp.toPx())
                    )
                    drawCircle(
                        color = baseColor,
                        radius = pieceRadius,
                        center = drawCenter
                    )
                    drawCircle(
                        color = innerColor.copy(alpha = 0.75f),
                        radius = pieceRadius * 0.45f,
                        center = drawCenter
                    )
                }
            }
        }
    }
}
