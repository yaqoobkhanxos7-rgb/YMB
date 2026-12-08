package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.MusicChannel
import com.example.audio.SoundEffectId
import com.example.audio.VrAudioManager
import com.example.data.AudioTrackEntity
import com.example.data.PlatformConfigEntity
import com.example.data.SfxConfigEntity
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

@Composable
fun AdminAudioTab(
    platformConfig: PlatformConfigEntity,
    audioLibrary: List<AudioTrackEntity>,
    sfxConfigs: List<SfxConfigEntity>,
    audioManager: VrAudioManager,
    onUpdateConfig: (PlatformConfigEntity, String) -> Unit,
    onSaveTrack: (AudioTrackEntity) -> Unit,
    onAssignTrack: (AudioTrackEntity, MusicChannel) -> Unit,
    onToggleTrack: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onSaveSfxConfig: (SfxConfigEntity) -> Unit,
    onRestoreDefaultMusic: () -> Unit,
    onRestoreDefaultSfx: () -> Unit
) {
    val context = LocalContext.current
    var showAddTrackDialog by remember { mutableStateOf(false) }
    var targetSfxForUpload by remember { mutableStateOf<SoundEffectId?>(null) }
    var pickedMusicUri by remember { mutableStateOf("") }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            val sfxTarget = targetSfxForUpload
            if (sfxTarget != null) {
                val existing = sfxConfigs.firstOrNull { it.effectIdName == sfxTarget.name }
                onSaveSfxConfig(
                    SfxConfigEntity(
                        effectIdName = sfxTarget.name,
                        enabled = existing?.enabled ?: true,
                        volume = existing?.volume ?: 1.0f,
                        customUri = uri.toString()
                    )
                )
                targetSfxForUpload = null
            } else {
                pickedMusicUri = uri.toString()
                showAddTrackDialog = true
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Global BGM Controls
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Background Music Controls", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                Spacer(Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable BGM Globally", color = TextPrimary)
                    Switch(
                        checked = platformConfig.adminMusicEnabled,
                        onCheckedChange = { onUpdateConfig(platformConfig.copy(adminMusicEnabled = it), "Global BGM enabled=$it") }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Seamless Music Looping", color = TextPrimary)
                    Switch(
                        checked = platformConfig.musicLoopEnabled,
                        onCheckedChange = { onUpdateConfig(platformConfig.copy(musicLoopEnabled = it), "Music loop=$it") }
                    )
                }

                Text("Default Music Volume: ${(platformConfig.defaultMusicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Slider(
                    value = platformConfig.defaultMusicVolume,
                    onValueChange = { vol -> onUpdateConfig(platformConfig.copy(defaultMusicVolume = vol), "Default BGM volume=${(vol * 100).toInt()}%") }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            targetSfxForUpload = null
                            pickedMusicUri = ""
                            showAddTrackDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Track / URL", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            targetSfxForUpload = null
                            audioFilePicker.launch(arrayOf("audio/*"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Upload Audio")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onRestoreDefaultMusic, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Restore, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Restore Default Music & Animations")
                }
            }
        }

        // Audio Library & License Registry
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, RoyalGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Audio Library & License Registry", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                Text("Only royalty-free, CC0, or licensed tracks permitted.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(Modifier.height(10.dp))

                audioLibrary.forEach { track ->
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.fileName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${track.artistOrCreator} • ${track.sourceWebsite}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Text("License: ${track.licenseType}", style = MaterialTheme.typography.labelSmall, color = EmeraldVip)
                                    if (!track.assignedChannel.isNullOrBlank()) {
                                        Text("Assigned: ${track.assignedChannel}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                    }
                                }
                                Switch(checked = track.isActive, onCheckedChange = { onToggleTrack(track) })
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val ch = MusicChannel.entries.firstOrNull { it.name == track.assignedChannel } ?: MusicChannel.HOMEPAGE
                                        val url = if (track.sourceUrlOrUri.startsWith("builtin://")) null else track.sourceUrlOrUri
                                        audioManager.previewMusicSource(url, ch)
                                    }
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Preview", modifier = Modifier.size(16.dp))
                                    Text("Preview")
                                }
                                OutlinedButton(onClick = { audioManager.stopPreview() }) {
                                    Icon(Icons.Default.Stop, contentDescription = "Stop", modifier = Modifier.size(16.dp))
                                }
                                if (!track.isBuiltIn) {
                                    IconButton(onClick = { onDeleteTrack(track) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Track", tint = CrimsonAlert)
                                    }
                                }
                            }
                            if (track.category.startsWith("BGM")) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    MusicChannel.entries.forEach { ch ->
                                        FilterChip(
                                            selected = track.assignedChannel == ch.name,
                                            onClick = { onAssignTrack(track, ch) },
                                            label = { Text(ch.name.replace("MILLS_", ""), maxLines = 1) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sound Effects (33 Actions) Management
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sound Effects (${SoundEffectId.entries.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = onRestoreDefaultSfx) {
                        Text("Restore All SFX", color = RoyalGold)
                    }
                }
                Spacer(Modifier.height(6.dp))

                SoundEffectId.entries.forEach { sfx ->
                    val cfg = sfxConfigs.firstOrNull { it.effectIdName == sfx.name }
                    val enabled = cfg?.enabled ?: true
                    var sliderVol by remember(cfg?.volume) { mutableFloatStateOf(cfg?.volume ?: 1.0f) }

                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sfx.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text("${sfx.category}${if (cfg?.customUri != null) " • Custom Audio" else " • Default Synth"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { audioManager.playSfx(sfx) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Preview ${sfx.title}", tint = ElectricCyan)
                                    }
                                    IconButton(onClick = {
                                        targetSfxForUpload = sfx
                                        audioFilePicker.launch(arrayOf("audio/*"))
                                    }) {
                                        Icon(Icons.Default.FileUpload, contentDescription = "Replace ${sfx.title}", tint = RoyalGold)
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { next ->
                                            onSaveSfxConfig(SfxConfigEntity(sfx.name, next, sliderVol, cfg?.customUri))
                                        }
                                    )
                                }
                            }
                            Slider(
                                value = sliderVol,
                                onValueChange = { sliderVol = it },
                                onValueChangeFinished = {
                                    onSaveSfxConfig(SfxConfigEntity(sfx.name, enabled, sliderVol, cfg?.customUri))
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddTrackDialog) {
        AddAudioTrackDialog(
            initialUrlOrUri = pickedMusicUri,
            onDismiss = { showAddTrackDialog = false },
            onSave = { track ->
                onSaveTrack(track)
                showAddTrackDialog = false
            }
        )
    }
}

@Composable
private fun AddAudioTrackDialog(
    initialUrlOrUri: String,
    onDismiss: () -> Unit,
    onSave: (AudioTrackEntity) -> Unit
) {
    var fileName by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var sourceSite by remember { mutableStateOf("Pixabay Music") }
    var licenseType by remember { mutableStateOf("Pixabay Content License / CC0") }
    var licenseInfo by remember { mutableStateOf("Cleared for commercial & gaming website/app use.") }
    var attributionReq by remember { mutableStateOf(false) }
    var attributionText by remember { mutableStateOf("") }
    var urlOrUri by remember { mutableStateOf(initialUrlOrUri) }
    var selectedChannel by remember { mutableStateOf(MusicChannel.HOMEPAGE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Licensed Music Track") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("Track Name") }, singleLine = true)
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist / Creator") }, singleLine = true)
                OutlinedTextField(value = sourceSite, onValueChange = { sourceSite = it }, label = { Text("Source (Pixabay / YouTube Audio Lib)") }, singleLine = true)
                OutlinedTextField(value = licenseType, onValueChange = { licenseType = it }, label = { Text("License Type (CC0 / CC BY 4.0)") }, singleLine = true)
                OutlinedTextField(value = licenseInfo, onValueChange = { licenseInfo = it }, label = { Text("License Info") })
                OutlinedTextField(value = urlOrUri, onValueChange = { urlOrUri = it }, label = { Text("Permitted Audio URL or File URI") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Attribution Required?")
                    Switch(checked = attributionReq, onCheckedChange = { attributionReq = it })
                }
                if (attributionReq) {
                    OutlinedTextField(value = attributionText, onValueChange = { attributionText = it }, label = { Text("Attribution Credit Line") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MusicChannel.entries.forEach { ch ->
                        FilterChip(
                            selected = selectedChannel == ch,
                            onClick = { selectedChannel = ch },
                            label = { Text(ch.name.take(6)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = fileName.isNotBlank() && artist.isNotBlank() && licenseType.isNotBlank() && urlOrUri.isNotBlank(),
                onClick = {
                    onSave(
                        AudioTrackEntity(
                            fileName = fileName.trim(),
                            artistOrCreator = artist.trim(),
                            sourceWebsite = sourceSite.trim(),
                            licenseType = licenseType.trim(),
                            licenseInfo = licenseInfo.trim(),
                            attributionRequired = attributionReq,
                            attributionText = attributionText.trim(),
                            category = "BGM_${selectedChannel.name}",
                            assignedChannel = selectedChannel.name,
                            sourceUrlOrUri = urlOrUri.trim(),
                            isActive = true,
                            isBuiltIn = false
                        )
                    )
                }
            ) { Text("Publish to Library") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
