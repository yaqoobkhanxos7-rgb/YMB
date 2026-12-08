package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.MusicChannel
import com.example.audio.SoundEffectId
import com.example.audio.VrAudioManager
import com.example.data.AudioTrackEntity
import com.example.data.AuditLogEntity
import com.example.data.CoinRequestEntity
import com.example.data.PlatformConfigEntity
import com.example.data.SfxConfigEntity
import com.example.data.UserAccountEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePickerDialog
import com.example.i18n.LocalAppLanguage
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminPanelScreen(
    isUnlocked: Boolean,
    allUsers: List<UserAccountEntity>,
    allRequests: List<CoinRequestEntity>,
    audioLibrary: List<AudioTrackEntity>,
    sfxConfigs: List<SfxConfigEntity>,
    platformConfig: PlatformConfigEntity,
    auditLogs: List<AuditLogEntity>,
    audioManager: VrAudioManager,
    onUnlockAttempt: (String, (Boolean) -> Unit) -> Unit,
    onClaimLeader: (String, String, (String?) -> Unit) -> Unit,
    onLockAdmin: () -> Unit,
    onApproveRequest: (Long, String) -> Unit,
    onRejectRequest: (Long, String) -> Unit,
    onAdjustUserCoins: (String, Long, Long, String) -> Unit,
    onSetUserStatus: (String, String, Boolean) -> Unit,
    onUpdatePlatformConfig: (PlatformConfigEntity, String) -> Unit,
    onChangeAdminPasscode: (String) -> Unit,
    onSaveAudioTrack: (AudioTrackEntity) -> Unit,
    onAssignTrack: (AudioTrackEntity, MusicChannel) -> Unit,
    onToggleTrack: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onSaveSfxConfig: (SfxConfigEntity) -> Unit,
    onRestoreDefaultMusic: () -> Unit,
    onRestoreDefaultSfx: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    var passcodeInput by remember { mutableStateOf("") }
    var unlockError by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val tabs = listOf(strings.tabDeposits, strings.tabUsers, strings.tabAudioSfx, strings.tabRulesAnim, strings.tabAuditLogs)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = {
                    audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = RoyalGold)
                Spacer(Modifier.width(8.dp))
                Text(strings.adminCommandCenter, style = MaterialTheme.typography.titleLarge, color = RoyalGold, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showLanguageDialog = true },
                    modifier = Modifier.testTag("admin_language_button")
                ) {
                    Icon(Icons.Default.Language, contentDescription = strings.languageTitle, tint = ElectricCyan)
                }
                if (isUnlocked) {
                    TextButton(onClick = {
                        audioManager.playSfx(SoundEffectId.MENU_CLOSE)
                        onLockAdmin()
                    }) {
                        Text(strings.lockBtn, color = CrimsonAlert)
                    }
                }
            }
        }

        if (!isUnlocked) {
            Spacer(Modifier.height(36.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, RoyalGold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(strings.protectedAdminTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(
                        text = strings.protectedAdminDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = passcodeInput,
                        onValueChange = { passcodeInput = it; unlockError = null },
                        label = { Text(strings.adminPasscodeLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_passcode_input")
                    )
                    if (!unlockError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(unlockError!!, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onUnlockAttempt(passcodeInput) { ok ->
                                if (!ok) unlockError = "Incorrect Admin Passcode."
                                else passcodeInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_unlock_button")
                    ) {
                        Text(strings.unlockAdminBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (platformConfig.adminLeaderEmail.isNullOrBlank()) {
            // First Sign-Up Sole Admin Leader Claim Gate
            var leaderName by remember { mutableStateOf("") }
            var leaderGmail by remember { mutableStateOf("") }
            var claimError by remember { mutableStateOf<String?>(null) }

            Spacer(Modifier.height(24.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().border(1.5.dp, EmeraldVip.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldVip, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(strings.firstSignUpLeaderTitle, style = MaterialTheme.typography.headlineMedium, color = RoyalGold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.firstSignUpLeaderDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = leaderName,
                        onValueChange = { leaderName = it; claimError = null },
                        label = { Text(strings.leaderNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_leader_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = leaderGmail,
                        onValueChange = { leaderGmail = it; claimError = null },
                        label = { Text(strings.leaderGmailLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_leader_email_input")
                    )
                    if (!claimError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(claimError!!, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onClaimLeader(leaderGmail, leaderName) { err ->
                                claimError = err
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldVip, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("claim_admin_leader_button")
                    ) {
                        Text(strings.signUpLeaderBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Locked Sole Admin Leader Identity Banner
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .border(1.dp, EmeraldVip.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldVip, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${strings.soleLeaderPrefix}: ${platformConfig.adminLeaderName ?: "Leader"} • ${platformConfig.adminLeaderEmail}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldVip
                    )
                }
            }

            // Admin KPI Summary Strip
            val pendingCount = allRequests.count { it.status == "PENDING" }
            val totalCoins = allUsers.sumOf { it.gameCoins }
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiChip("Users: ${allUsers.size}", ElectricCyan, Modifier.weight(1f))
                KpiChip("Pending: $pendingCount", if (pendingCount > 0) RoyalGold else EmeraldVip, Modifier.weight(1f))
                KpiChip("Coins: $totalCoins", EmeraldVip, Modifier.weight(1f))
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianSurface,
                contentColor = RoyalGold,
                edgePadding = 4.dp
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            audioManager.playSfx(SoundEffectId.TAB_SWITCH)
                            selectedTab = idx
                        },
                        text = { Text(title) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                when (selectedTab) {
                    0 -> AdminDepositsTab(allRequests, audioManager, onApproveRequest, onRejectRequest)
                    1 -> AdminUsersTab(allUsers, onAdjustUserCoins, onSetUserStatus)
                    2 -> AdminAudioTab(
                        platformConfig = platformConfig,
                        audioLibrary = audioLibrary,
                        sfxConfigs = sfxConfigs,
                        audioManager = audioManager,
                        onUpdateConfig = onUpdatePlatformConfig,
                        onSaveTrack = onSaveAudioTrack,
                        onAssignTrack = onAssignTrack,
                        onToggleTrack = onToggleTrack,
                        onDeleteTrack = onDeleteTrack,
                        onSaveSfxConfig = onSaveSfxConfig,
                        onRestoreDefaultMusic = onRestoreDefaultMusic,
                        onRestoreDefaultSfx = onRestoreDefaultSfx
                    )
                    3 -> AdminRulesAndAnimTab(
                        platformConfig = platformConfig,
                        onUpdatePlatformConfig = onUpdatePlatformConfig,
                        onChangePasscode = onChangeAdminPasscode,
                        onRestoreDefaults = onRestoreDefaultMusic
                    )
                    4 -> AdminAuditTab(auditLogs)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun KpiChip(label: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun AdminDepositsTab(
    requests: List<CoinRequestEntity>,
    audioManager: VrAudioManager,
    onApprove: (Long, String) -> Unit,
    onReject: (Long, String) -> Unit
) {
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    if (requests.isEmpty()) {
        Surface(color = ObsidianCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "No Deposit or Coin Requests yet. Requests submitted by players appear here for approval.",
                color = TextSecondary,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        requests.forEach { req ->
            val isPending = req.status == "PENDING"
            val border = when (req.status) {
                "APPROVED" -> EmeraldVip
                "REJECTED" -> CrimsonAlert
                else -> RoyalGold
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, border.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${req.userName} (${req.userEmail})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${req.packageTitle} • +${req.coinsRequested} Coins", style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                            Text("Type: ${req.requestType} • Ref: ${req.paymentReference}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("${req.status} • ${fmt.format(Date(req.createdAt))}", style = MaterialTheme.typography.labelSmall, color = border)
                        }
                        if (!req.screenshotPath.isNullOrBlank() && File(req.screenshotPath).exists()) {
                            IconButton(onClick = {
                                audioManager.playSfx(SoundEffectId.MENU_OPEN)
                                previewImagePath = req.screenshotPath
                            }) {
                                AsyncImage(
                                    model = File(req.screenshotPath),
                                    contentDescription = "Tap to inspect screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }

                    if (isPending) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onApprove(req.id, "Approved by Admin") },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVip, contentColor = ObsidianBg),
                                modifier = Modifier.weight(1f).testTag("approve_req_${req.id}")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(LocalAppStrings.current.approveCreditBtn, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onReject(req.id, "Screenshot/request declined") },
                                modifier = Modifier.weight(1f).testTag("reject_req_${req.id}")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(LocalAppStrings.current.rejectBtn, color = CrimsonAlert)
                            }
                        }
                    }
                }
            }
        }
    }

    previewImagePath?.let { path ->
        AlertDialog(
            onDismissRequest = { previewImagePath = null },
            title = { Text("Payment Screenshot Proof") },
            text = {
                AsyncImage(
                    model = File(path),
                    contentDescription = "Full screenshot proof",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(320.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { previewImagePath = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AdminUsersTab(
    users: List<UserAccountEntity>,
    onAdjustCoins: (String, Long, Long, String) -> Unit,
    onSetStatus: (String, String, Boolean) -> Unit
) {
    var adjustTarget by remember { mutableStateOf<UserAccountEntity?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        users.forEach { u ->
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("${u.displayName} (${u.email})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Coins: ${u.gameCoins} • Reward Pts: ${u.rewardPoints} • Status: ${u.accountStatus}", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { adjustTarget = u },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg)
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Adjust Coins", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = {
                            val nextStatus = if (u.accountStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
                            onSetStatus(u.email, nextStatus, u.vipUnlocked)
                        }) {
                            Text(if (u.accountStatus == "ACTIVE") "Suspend" else "Activate")
                        }
                        OutlinedButton(onClick = {
                            onSetStatus(u.email, u.accountStatus, !u.vipUnlocked)
                        }) {
                            Text(if (u.vipUnlocked) "VIP: ON" else "VIP: OFF")
                        }
                    }
                }
            }
        }
    }

    adjustTarget?.let { target ->
        var coinStr by remember { mutableStateOf("100") }
        var reason by remember { mutableStateOf("Admin bonus adjustment") }
        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            title = { Text("Adjust Balance: ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = coinStr, onValueChange = { coinStr = it }, label = { Text("Coins (+/- e.g. 500 or -50)") })
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Audit Reason") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val delta = coinStr.trim().toLongOrNull() ?: 0L
                    onAdjustCoins(target.email, delta, 0L, reason)
                    adjustTarget = null
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { adjustTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminRulesAndAnimTab(
    platformConfig: PlatformConfigEntity,
    onUpdatePlatformConfig: (PlatformConfigEntity, String) -> Unit,
    onChangePasscode: (String) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    var announcement by remember(platformConfig.announcementBanner) { mutableStateOf(platformConfig.announcementBanner) }
    var rulesText by remember(platformConfig.customRulesText) { mutableStateOf(platformConfig.customRulesText) }
    var dailyStr by remember(platformConfig.dailyRewardCoins) { mutableStateOf(platformConfig.dailyRewardCoins.toString()) }
    var newPin by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Animation Management
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Animation Management", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                AnimToggleRow("Game Piece Animations", platformConfig.gamePieceAnimationsEnabled) {
                    onUpdatePlatformConfig(platformConfig.copy(gamePieceAnimationsEnabled = it), "Piece animations=$it")
                }
                AnimToggleRow("Coin & Wallet Animations", platformConfig.coinAnimationsEnabled) {
                    onUpdatePlatformConfig(platformConfig.copy(coinAnimationsEnabled = it), "Coin animations=$it")
                }
                AnimToggleRow("VIP Badge & Lounge Animations", platformConfig.vipAnimationsEnabled) {
                    onUpdatePlatformConfig(platformConfig.copy(vipAnimationsEnabled = it), "VIP animations=$it")
                }
                AnimToggleRow("Victory & Reward Popups", platformConfig.victoryAnimationsEnabled) {
                    onUpdatePlatformConfig(platformConfig.copy(victoryAnimationsEnabled = it), "Victory animations=$it")
                }
                AnimToggleRow("Button Touch Animations", platformConfig.buttonAnimationsEnabled) {
                    onUpdatePlatformConfig(platformConfig.copy(buttonAnimationsEnabled = it), "Button animations=$it")
                }
                Text("Animation Speed: ${String.format(Locale.US, "%.1fx", platformConfig.animationSpeed)}", color = TextSecondary)
                Slider(
                    value = platformConfig.animationSpeed,
                    valueRange = 0.5f..2.0f,
                    onValueChange = { onUpdatePlatformConfig(platformConfig.copy(animationSpeed = it), "Anim speed=$it") }
                )
                OutlinedButton(onClick = onRestoreDefaults, modifier = Modifier.fillMaxWidth()) {
                    Text("Restore Default Animation Settings")
                }
            }
        }

        // Announcement, Daily Reward & Rules Editor
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, RoyalGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Platform Rules & Daily Reward", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Homepage Announcement") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dailyStr, onValueChange = { dailyStr = it }, label = { Text("Daily Check-in Reward Coins") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rulesText, onValueChange = { rulesText = it }, label = { Text("Platform & Game Rules") }, minLines = 5, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val daily = dailyStr.toLongOrNull() ?: 50L
                        onUpdatePlatformConfig(
                            platformConfig.copy(
                                announcementBanner = announcement,
                                dailyRewardCoins = daily,
                                customRulesText = rulesText
                            ),
                            "Updated announcement, daily reward ($daily), and platform rules"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Rules & Announcement", fontWeight = FontWeight.Bold) }
            }
        }

        // Admin Security Passcode Rotation & Single-Leader Lock Info
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sole Admin Leader & Security", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                Text(
                    text = "Registered Leader: ${platformConfig.adminLeaderName ?: "N/A"} (${platformConfig.adminLeaderEmail ?: "N/A"}). Additional admin sign-ups are permanently disabled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldVip
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it },
                    label = { Text("New Admin Passcode (min 4 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { onChangePasscode(newPin); newPin = "" }) {
                    Text("Update Admin Passcode")
                }
            }
        }
    }
}

@Composable
private fun AnimToggleRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextPrimary)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun AdminAuditTab(logs: List<AuditLogEntity>) {
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        logs.forEach { log ->
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.actionCategory, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text(fmt.format(Date(log.timestamp)), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Text("Target: ${log.targetEntity}", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                    Text(log.details, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }
    }
}
