package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.i18n.AppLanguage
import com.example.i18n.ProvideAppLanguage
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VrArenaTheme
import com.example.viewmodel.VrMainViewModel

/**
 * Dedicated Admin Panel Application Entry (VR Admin).
 * Exported as a separate launcher app icon on the device so Admin Panel & Normal Player App
 * operate cleanly as two dedicated experiences while sharing real-time Room persistence.
 */
class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VrArenaTheme {
                VrAdminStandaloneApp(
                    onSwitchToPlayerApp = {
                        val intent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        startActivity(intent)
                        finish()
                    }
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun VrAdminStandaloneApp(
    onSwitchToPlayerApp: () -> Unit,
    vm: VrMainViewModel = viewModel()
) {
    val allUsers by vm.allUsers.collectAsStateWithLifecycle()
    val allRequests by vm.allCoinRequests.collectAsStateWithLifecycle()
    val audioLibrary by vm.audioLibrary.collectAsStateWithLifecycle()
    val sfxConfigs by vm.sfxConfigs.collectAsStateWithLifecycle()
    val platformConfig by vm.platformConfig.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val toastBanner by vm.toastBanner.collectAsStateWithLifecycle()
    val isAdminUnlocked by vm.isAdminUnlocked.collectAsStateWithLifecycle()
    val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentLanguage = AppLanguage.fromCode(userPrefs.selectedLanguageCode)

    LaunchedEffect(toastBanner) {
        val msg = toastBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    ProvideAppLanguage(language = currentLanguage) {
        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg)
                    .padding(innerPadding)
            ) {
                AdminPanelScreen(
                    isUnlocked = isAdminUnlocked,
                    allUsers = allUsers,
                    allRequests = allRequests,
                    audioLibrary = audioLibrary,
                    sfxConfigs = sfxConfigs,
                    platformConfig = platformConfig,
                    auditLogs = auditLogs,
                    audioManager = vm.audioManager,
                    onUnlockAttempt = vm::unlockAdminPanel,
                    onClaimLeader = vm::claimAdminLeader,
                    onLockAdmin = vm::lockAdminPanel,
                    onApproveRequest = vm::approveCoinRequest,
                    onRejectRequest = vm::rejectCoinRequest,
                    onAdjustUserCoins = vm::adminAdjustCoins,
                    onSetUserStatus = vm::adminSetUserStatus,
                    onUpdatePlatformConfig = vm::adminSavePlatformConfig,
                    onChangeAdminPasscode = vm::adminChangePasscode,
                    onSaveAudioTrack = vm::adminSaveAudioTrack,
                    onAssignTrack = vm::adminAssignTrack,
                    onToggleTrack = vm::adminToggleTrack,
                    onDeleteTrack = vm::adminDeleteTrack,
                    onSaveSfxConfig = vm::adminSaveSfxConfig,
                    onRestoreDefaultMusic = vm::adminRestoreDefaultMusicAndAnim,
                    onRestoreDefaultSfx = vm::adminRestoreDefaultSfx,
                    onSelectLanguage = vm::setAppLanguage,
                    onBack = onSwitchToPlayerApp
                )
            }
        }
    }
}
