package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.MusicChannel
import com.example.audio.SoundEffectId
import com.example.game.ArcadeGameScreen
import com.example.game.ArcadeGameType
import com.example.game.MillsGameScreen
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePickerDialog
import com.example.i18n.LocalAppStrings
import com.example.i18n.ProvideAppLanguage
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.SettingsAndRulesScreen
import com.example.ui.screens.WalletDepositScreen
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVip
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VrArenaTheme
import com.example.viewmodel.VrMainViewModel

private sealed interface AppScreenRoute {
    data object Home : AppScreenRoute
    data object Wallet : AppScreenRoute
    data object MillsNormal : AppScreenRoute
    data object MillsVip : AppScreenRoute
    data class Arcade(val gameType: ArcadeGameType) : AppScreenRoute
    data object Settings : AppScreenRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VrArenaTheme {
                VrOrganisationApp()
            }
        }
    }
}

@Composable
fun VrOrganisationApp(vm: VrMainViewModel = viewModel()) {
    val activeUser by vm.activeUser.collectAsStateWithLifecycle()
    val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()
    val audioState by vm.audioState.collectAsStateWithLifecycle()
    val animations by vm.animationSettings.collectAsStateWithLifecycle()
    val platformConfig by vm.platformConfig.collectAsStateWithLifecycle()
    val userRequests by vm.userCoinRequests.collectAsStateWithLifecycle()
    val audioLibrary by vm.audioLibrary.collectAsStateWithLifecycle()
    val toastBanner by vm.toastBanner.collectAsStateWithLifecycle()
    val rewardPopup by vm.rewardPopup.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf<AppScreenRoute>(AppScreenRoute.Home) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentLanguage = AppLanguage.fromCode(userPrefs.selectedLanguageCode)

    // Auto-pause background music when app goes to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                vm.audioManager.onAppBackgroundedOrLoggedOut()
            } else if (event == Lifecycle.Event.ON_RESUME && activeUser != null) {
                vm.audioManager.switchMusicChannel(audioState.activeChannel)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(toastBanner) {
        val msg = toastBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    if (activeUser == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ElectricCyan)
        }
        return
    }

    val user = activeUser!!
    val isFullScreenGameOrAdmin = currentRoute is AppScreenRoute.MillsNormal ||
        currentRoute is AppScreenRoute.MillsVip ||
        currentRoute is AppScreenRoute.Arcade

    if (currentRoute != AppScreenRoute.Home) {
        BackHandler {
            vm.audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
            currentRoute = AppScreenRoute.Home
        }
    }

    ProvideAppLanguage(language = currentLanguage) {
        val strings = LocalAppStrings.current

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isFullScreenGameOrAdmin) {
                    Surface(
                        color = ObsidianSurface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("VR ORGANISATION", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("${user.gameCoins} C", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Stars, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("${user.rewardPoints} Pts", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        vm.audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                                        showLanguageDialog = true
                                    },
                                    modifier = Modifier.testTag("header_language_button")
                                ) {
                                    Icon(
                                        Icons.Default.Language,
                                        contentDescription = strings.languageTitle,
                                        tint = RoyalGold
                                    )
                                }
                                IconButton(
                                    onClick = { vm.audioManager.togglePlayPauseMusic() },
                                    modifier = Modifier.testTag("header_music_play_pause")
                                ) {
                                    Icon(
                                        if (audioState.isMusicPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (audioState.isMusicPlaying) strings.pauseMusicDesc else strings.playMusicDesc,
                                        tint = ElectricCyan
                                    )
                                }
                                IconButton(
                                    onClick = { vm.audioManager.toggleMute() },
                                    modifier = Modifier.testTag("header_mute_button")
                                ) {
                                    Icon(
                                        if (audioState.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (audioState.isMuted) strings.unmuteDesc else strings.muteDesc,
                                        tint = if (audioState.isMuted) CrimsonAlert else EmeraldVip
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!isFullScreenGameOrAdmin) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == AppScreenRoute.Home,
                            onClick = {
                                vm.audioManager.playSfx(SoundEffectId.TAB_SWITCH)
                                vm.audioManager.switchMusicChannel(MusicChannel.HOMEPAGE)
                                currentRoute = AppScreenRoute.Home
                            },
                            icon = { Icon(Icons.Default.Home, contentDescription = strings.navArena) },
                            label = { Text(strings.navArena, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = currentRoute == AppScreenRoute.Wallet,
                            onClick = {
                                vm.audioManager.playSfx(SoundEffectId.TAB_SWITCH)
                                currentRoute = AppScreenRoute.Wallet
                            },
                            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = strings.navDeposit) },
                            label = { Text(strings.navDeposit, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = currentRoute == AppScreenRoute.MillsNormal,
                            onClick = {
                                vm.audioManager.playSfx(SoundEffectId.GAME_SELECT)
                                currentRoute = AppScreenRoute.MillsNormal
                            },
                            icon = { Icon(Icons.Default.Extension, contentDescription = strings.navMills) },
                            label = { Text(strings.navMills, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = currentRoute == AppScreenRoute.Settings,
                            onClick = {
                                vm.audioManager.playSfx(SoundEffectId.TAB_SWITCH)
                                currentRoute = AppScreenRoute.Settings
                            },
                            icon = { Icon(Icons.Default.Settings, contentDescription = strings.navSettings) },
                            label = { Text(strings.navSettings, maxLines = 1) }
                        )
                    }
                }
            }
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(innerPadding)
        ) {
            when (val route = currentRoute) {
                AppScreenRoute.Home -> HomeLobbyScreen(
                    user = user,
                    platformConfig = platformConfig,
                    animations = animations,
                    audioManager = vm.audioManager,
                    onOpenMillsNormal = { currentRoute = AppScreenRoute.MillsNormal },
                    onOpenMillsVip = { currentRoute = AppScreenRoute.MillsVip },
                    onOpenArcadeGame = { gameType -> currentRoute = AppScreenRoute.Arcade(gameType) },
                    onClaimDailyReward = vm::claimDailyReward,
                    onOpenDepositWallet = { currentRoute = AppScreenRoute.Wallet }
                )

                AppScreenRoute.Wallet -> WalletDepositScreen(
                    user = user,
                    requests = userRequests,
                    audioManager = vm.audioManager,
                    onSubmitCoinRequest = vm::submitCoinRequest,
                    onRedeemPoints = vm::redeemRewardPoints
                )

                AppScreenRoute.MillsNormal -> MillsGameScreen(
                    isVipMode = false,
                    userCoins = user.gameCoins,
                    audioManager = vm.audioManager,
                    audioState = audioState,
                    animations = animations,
                    onMatchFinished = vm::recordMatchOutcome,
                    onBack = { currentRoute = AppScreenRoute.Home }
                )

                AppScreenRoute.MillsVip -> MillsGameScreen(
                    isVipMode = true,
                    userCoins = user.gameCoins,
                    audioManager = vm.audioManager,
                    audioState = audioState,
                    animations = animations,
                    onMatchFinished = vm::recordMatchOutcome,
                    onBack = { currentRoute = AppScreenRoute.Home }
                )

                is AppScreenRoute.Arcade -> ArcadeGameScreen(
                    gameType = route.gameType,
                    userCoins = user.gameCoins,
                    audioManager = vm.audioManager,
                    audioState = audioState,
                    animations = animations,
                    onMatchFinished = vm::recordMatchOutcome,
                    onBack = { currentRoute = AppScreenRoute.Home }
                )

                AppScreenRoute.Settings -> SettingsAndRulesScreen(
                    user = user,
                    prefs = userPrefs,
                    audioState = audioState,
                    audioLibrary = audioLibrary,
                    platformConfig = platformConfig,
                    audioManager = vm.audioManager,
                    onUpdateAudioPrefs = vm::updateUserAudioSettings,
                    onSelectChannelTrack = vm::selectMusicPreviewChannel,
                    onRestoreDefaults = vm::restoreDefaultUserAudioSettings,
                    onLinkGmail = vm::linkGmailFromSettings,
                    onSwitchToGuest = vm::switchToGuestMode,
                    onSelectLanguage = vm::setAppLanguage
                )
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            onSelectLanguage = vm::setAppLanguage,
            onDismiss = { showLanguageDialog = false }
        )
    }

    // Animated Coin & Daily Reward Popup
    rewardPopup?.let { event ->
        AlertDialog(
            onDismissRequest = vm::dismissRewardPopup,
            containerColor = ObsidianCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(event.title, color = RoyalGold)
                }
            },
            text = {
                AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, EmeraldVip.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (event.coins != 0L) {
                            Text(
                                text = "+${event.coins} ${strings.gameCoinsTitle}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = RoyalGold
                            )
                        }
                        if (event.points != 0L) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${if (event.points > 0) "+" else ""}${event.points} ${strings.rewardPointsTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.audioManager.playSfx(SoundEffectId.CLAIM_COINS)
                        vm.dismissRewardPopup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg)
                ) {
                    Text(strings.awesomeBtn, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
    }
}
