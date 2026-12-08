package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.SoundEffectId
import com.example.audio.VrAudioManager
import com.example.data.CoinRequestEntity
import com.example.data.UserAccountEntity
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

private data class CoinPackageOption(
    val id: String,
    val title: String,
    val coins: Long,
    val requestType: String,
    val priceLabel: String,
    val tag: String
)

@Composable
fun WalletDepositScreen(
    user: UserAccountEntity,
    requests: List<CoinRequestEntity>,
    audioManager: VrAudioManager,
    onSubmitCoinRequest: (
        requestType: String,
        packageTitle: String,
        coinsRequested: Long,
        paymentAmountLabel: String,
        paymentReference: String,
        screenshotUri: Uri?
    ) -> Unit,
    onRedeemPoints: () -> Unit
) {
    val strings = LocalAppStrings.current
    LaunchedEffect(Unit) {
        audioManager.playSfx(SoundEffectId.OPEN_WALLET)
    }

    val packages = remember {
        listOf(
            CoinPackageOption("free", "Free Coin Request", 100L, "FREE_REQUEST", "FREE (Rs. 0)", "100% FREE"),
            CoinPackageOption("starter", "Starter Coin Pack", 250L, "DEPOSIT", "Rs. 250 / $3", "POPULAR"),
            CoinPackageOption("pro", "Pro Arena Pack", 500L, "DEPOSIT", "Rs. 500 / $5", "BEST VALUE"),
            CoinPackageOption("elite", "Elite Tournament Pack", 1000L, "DEPOSIT", "Rs. 950 / $10", "+BONUS"),
            CoinPackageOption("vip", "VIP Royal Vault", 5000L, "DEPOSIT", "Rs. 4,500 / $45", "VIP TIER")
        )
    }

    var selectedPackage by remember { mutableStateOf(packages.first()) }
    var paymentNote by remember { mutableStateOf("") }
    var pickedScreenshotUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedScreenshotUri = uri
            audioManager.playSfx(SoundEffectId.CLAIM_COINS)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Wallet Dual Balance Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, RoyalGold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = RoyalGold)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.walletHeader, style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(color = ObsidianSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.gameCoinsTitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("${user.gameCoins}", style = MaterialTheme.typography.headlineMedium, color = RoyalGold)
                        }
                    }
                    Surface(color = ObsidianSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Stars, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.rewardPointsTitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("${user.rewardPoints}", style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onRedeemPoints,
                    modifier = Modifier.fillMaxWidth().testTag("redeem_points_button")
                ) {
                    Icon(Icons.Default.Redeem, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.redeemPointsBtn, color = ElectricCyan)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Dedicated DEPOSIT & Coin System Section
        Text(strings.depositHeading, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text(
            text = strings.depositDescription,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(Modifier.height(12.dp))

        // Separate Coin Packages below Deposit header
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            packages.forEach { pkg ->
                val isSelected = selectedPackage.id == pkg.id
                val borderColor = when {
                    isSelected && pkg.requestType == "FREE_REQUEST" -> EmeraldVip
                    isSelected -> RoyalGold
                    else -> ObsidianBorder
                }
                Surface(
                    color = if (isSelected) ObsidianCard else ObsidianSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                        .clickable {
                            audioManager.playSfx(SoundEffectId.ENTRY_AMOUNT_SELECT)
                            selectedPackage = pkg
                        }
                        .testTag("coin_pkg_${pkg.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(pkg.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = if (pkg.requestType == "FREE_REQUEST") EmeraldDark else RoyalGold.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = pkg.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pkg.requestType == "FREE_REQUEST") EmeraldVip else RoyalGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(pkg.priceLabel, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Text(
                            text = "+${pkg.coins} C",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (pkg.requestType == "FREE_REQUEST") EmeraldVip else RoyalGold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Screenshot & Request Submission Card
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Submit ${selectedPackage.title} (+${selectedPackage.coins} Coins)",
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricCyan
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = paymentNote,
                    onValueChange = { paymentNote = it },
                    label = {
                        Text(
                            if (selectedPackage.requestType == "FREE_REQUEST")
                                strings.msgToAdminLabel
                            else
                                strings.txIdLabel
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("deposit_reference_input")
                )

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("attach_screenshot_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RoyalGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pickedScreenshotUri == null) strings.uploadScreenshotBtn
                        else strings.changeScreenshotBtn,
                        color = RoyalGold
                    )
                }

                pickedScreenshotUri?.let { uri ->
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected deposit screenshot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, EmeraldVip, RoundedCornerShape(12.dp))
                    )
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        onSubmitCoinRequest(
                            selectedPackage.requestType,
                            selectedPackage.title,
                            selectedPackage.coins,
                            selectedPackage.priceLabel,
                            paymentNote,
                            pickedScreenshotUri
                        )
                        paymentNote = ""
                        pickedScreenshotUri = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedPackage.requestType == "FREE_REQUEST") EmeraldVip else RoyalGold,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_coin_request_button")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedPackage.requestType == "FREE_REQUEST")
                            strings.sendFreeReqBtn
                        else
                            strings.sendDepositReqBtn,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(strings.yourRequestsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))

        if (requests.isEmpty()) {
            Surface(color = ObsidianCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.noRequestsYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                requests.forEach { req ->
                    val statusColor = when (req.status) {
                        "APPROVED" -> EmeraldVip
                        "REJECTED" -> CrimsonAlert
                        else -> RoyalGold
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (req.status == "APPROVED") Icons.Default.CheckCircle else Icons.Default.HourglassTop,
                                contentDescription = req.status,
                                tint = statusColor
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${req.packageTitle} (+${req.coinsRequested} Coins)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${req.status} • ${fmt.format(Date(req.createdAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                                if (req.adminNote.isNotBlank()) {
                                    Text("Admin: ${req.adminNote}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                            if (!req.screenshotPath.isNullOrBlank()) {
                                val file = File(req.screenshotPath)
                                if (file.exists()) {
                                    AsyncImage(
                                        model = file,
                                        contentDescription = "Proof thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
