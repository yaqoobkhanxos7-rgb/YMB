package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSettingsState
import com.example.audio.MusicChannel
import com.example.audio.SoundEffectId
import com.example.audio.VrAudioManager
import com.example.data.AudioTrackEntity
import com.example.data.PlatformConfigEntity
import com.example.data.UserAccountEntity
import com.example.data.UserPrefsSnapshot
import com.example.data.VrArenaRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePickerDialog
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldVip
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndRulesScreen(
    user: UserAccountEntity,
    prefs: UserPrefsSnapshot,
    audioState: AudioSettingsState,
    audioLibrary: List<AudioTrackEntity>,
    platformConfig: PlatformConfigEntity,
    audioManager: VrAudioManager,
    onUpdateAudioPrefs: (Boolean, Boolean, Float, Float, String) -> Unit,
    onSelectChannelTrack: (MusicChannel) -> Unit,
    onRestoreDefaults: () -> Unit,
    onLinkGmail: (String, String) -> Unit,
    onSwitchToGuest: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val isGuest = user.email == VrArenaRepository.GUEST_EMAIL
    var showGmailDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Player Account Card (Guest by default, optional Gmail linking here in Settings)
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, if (isGuest) RoyalGold.copy(alpha = 0.5f) else EmeraldVip.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (isGuest) Icons.Default.PersonOutline else Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = if (isGuest) RoyalGold else EmeraldVip
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            text = if (isGuest) strings.guestAccountStatus else user.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isGuest) RoyalGold else ElectricCyan
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${strings.matchesLabel}: ${user.totalMatchesPlayed} • ${strings.winsLabel}: ${user.totalWins} • ${strings.statusLabel}: ${user.accountStatus}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                            showGmailDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        modifier = Modifier.weight(1f).testTag("settings_link_gmail_button")
                    ) {
                        Icon(Icons.Default.MailOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGuest) strings.addGmailBtn else strings.switchGmailBtn, fontWeight = FontWeight.Bold)
                    }
                    if (!isGuest) {
                        OutlinedButton(
                            onClick = onSwitchToGuest,
                            modifier = Modifier.weight(1f).testTag("settings_guest_button")
                        ) {
                            Icon(Icons.Default.PersonOutline, contentDescription = null, tint = RoyalGold)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.guestModeBtn, color = RoyalGold)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // App Language Selection Card (English, Urdu, Hindi, Persian, Pashto + All Languages)
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, RoyalGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = RoyalGold)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.languageTitle, style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                    }
                    TextButton(
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier.testTag("settings_all_languages_button")
                    ) {
                        Text(currentLanguage.nativeName, color = ElectricCyan)
                    }
                }
                Text(
                    text = strings.selectLanguageSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = currentLanguage == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.nativeName) },
                            modifier = Modifier.testTag("settings_lang_chip_${lang.code}")
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // User Audio Settings Section
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.userAudioSettings, style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                }
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.backgroundMusicLabel, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Switch(
                        checked = prefs.musicEnabled,
                        onCheckedChange = { enabled ->
                            audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                            onUpdateAudioPrefs(enabled, prefs.sfxEnabled, prefs.musicVolume, prefs.sfxVolume, prefs.preferredMusicStyle)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.gameSfxLabel, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Switch(
                        checked = prefs.sfxEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateAudioPrefs(prefs.musicEnabled, enabled, prefs.musicVolume, prefs.sfxVolume, prefs.preferredMusicStyle)
                            if (enabled) audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("${strings.musicVolumeLabel}: ${(prefs.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Slider(
                    value = prefs.musicVolume,
                    onValueChange = { vol ->
                        onUpdateAudioPrefs(prefs.musicEnabled, prefs.sfxEnabled, vol, prefs.sfxVolume, prefs.preferredMusicStyle)
                    }
                )

                Text("${strings.sfxVolumeLabel}: ${(prefs.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Slider(
                    value = prefs.sfxVolume,
                    onValueChange = { vol ->
                        onUpdateAudioPrefs(prefs.musicEnabled, prefs.sfxEnabled, prefs.musicVolume, vol, prefs.preferredMusicStyle)
                    },
                    onValueChangeFinished = { audioManager.playSfx(SoundEffectId.CLAIM_COINS) }
                )

                Spacer(Modifier.height(8.dp))
                Text(strings.chooseMusicChannelLabel, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MusicChannel.entries.take(2).forEach { ch ->
                        FilterChip(
                            selected = audioState.activeChannel == ch,
                            onClick = {
                                audioManager.playSfx(SoundEffectId.TAB_SWITCH)
                                onSelectChannelTrack(ch)
                            },
                            label = { Text(ch.label, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MusicChannel.entries.drop(2).forEach { ch ->
                        FilterChip(
                            selected = audioState.activeChannel == ch,
                            onClick = {
                                audioManager.playSfx(SoundEffectId.TAB_SWITCH)
                                onSelectChannelTrack(ch)
                            },
                            label = { Text(ch.label, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRestoreDefaults,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.restoreDefaultAudioBtn)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Platform & Game Rules Card
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, RoyalGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = RoyalGold)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.rulesTitle, style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = platformConfig.customRulesText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Audio Credits & Licensing Transparency Section
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = EmeraldVip)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.audioCreditsTitle, style = MaterialTheme.typography.titleLarge, color = EmeraldVip)
                }
                Spacer(Modifier.height(10.dp))
                val activeTracks = audioLibrary.filter { it.isActive }
                activeTracks.forEach { track ->
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(track.fileName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Artist: ${track.artistOrCreator} • Source: ${track.sourceWebsite}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("License: ${track.licenseType}", style = MaterialTheme.typography.labelSmall, color = EmeraldVip)
                            if (track.attributionRequired && track.attributionText.isNotBlank()) {
                                Text("Credit: ${track.attributionText}", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showGmailDialog) {
        var nameInput by remember { mutableStateOf(if (isGuest) "" else user.displayName) }
        var gmailInput by remember { mutableStateOf(if (isGuest) "" else user.email) }
        var localErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showGmailDialog = false },
            containerColor = ObsidianCard,
            title = {
                Text(
                    text = if (isGuest) strings.linkGmailDialogTitle else strings.switchGmailDialogTitle,
                    color = ElectricCyan
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isGuest) strings.linkGmailDialogDesc else strings.switchGmailDialogDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it; localErr = null },
                        label = { Text(strings.displayNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_gmail_name_input")
                    )
                    OutlinedTextField(
                        value = gmailInput,
                        onValueChange = { gmailInput = it; localErr = null },
                        label = { Text(strings.gmailAddressLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_gmail_email_input")
                    )
                    if (!localErr.isNullOrBlank()) {
                        Text(localErr!!, color = CrimsonAlert, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedMail = gmailInput.trim().lowercase()
                        val trimmedName = nameInput.trim()
                        if (trimmedName.length < 2) {
                            localErr = "Enter at least 2 characters for your name."
                        } else if (!trimmedMail.endsWith("@gmail.com") || trimmedMail.length < 11 || trimmedMail.contains(" ")) {
                            localErr = "Enter a valid @gmail.com address."
                        } else {
                            onLinkGmail(trimmedMail, trimmedName)
                            showGmailDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                    modifier = Modifier.testTag("settings_confirm_link_gmail")
                ) {
                    Text(strings.saveGmailBtn, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGmailDialog = false }) {
                    Text(strings.cancelBtn, color = TextSecondary)
                }
            }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLanguage,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showLanguageDialog = false }
        )
    }
}
