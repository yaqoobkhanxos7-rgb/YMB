package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AnimationSettings
import com.example.audio.SoundEffectId
import com.example.audio.VrAudioManager
import com.example.data.PlatformConfigEntity
import com.example.data.UserAccountEntity
import com.example.game.ArcadeGameType
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldVip
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletNeon

@Composable
fun HomeLobbyScreen(
    user: UserAccountEntity,
    platformConfig: PlatformConfigEntity,
    animations: AnimationSettings,
    audioManager: VrAudioManager,
    onOpenMillsNormal: () -> Unit,
    onOpenMillsVip: () -> Unit,
    onOpenArcadeGame: (ArcadeGameType) -> Unit,
    onClaimDailyReward: () -> Unit,
    onOpenDepositWallet: () -> Unit
) {
    val strings = LocalAppStrings.current
    val animatedCoins by animateIntAsState(
        targetValue = user.gameCoins.toInt(),
        animationSpec = tween(if (animations.coinAnimationsEnabled) 600 else 1),
        label = "coinCount"
    )
    val animatedPoints by animateIntAsState(
        targetValue = user.rewardPoints.toInt(),
        animationSpec = tween(if (animations.coinAnimationsEnabled) 600 else 1),
        label = "pointCount"
    )

    val vipInfinite = rememberInfiniteTransition(label = "vipBadge")
    val vipScale by vipInfinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (animations.vipAnimationsEnabled) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "vipScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Announcement Banner
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = platformConfig.announcementBanner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, RoyalGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_vr_arena),
                contentDescription = "VR ORGANISATION Hero",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(ObsidianBg.copy(alpha = 0.92f), ObsidianBg.copy(alpha = 0.35f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(18.dp)
            ) {
                Text("${strings.welcomePrefix} ${user.displayName.uppercase()}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Spacer(Modifier.height(4.dp))
                Text("VR ORGANISATION", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(strings.heroSubtitle, style = MaterialTheme.typography.bodyMedium, color = RoyalGold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onClaimDailyReward,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("daily_reward_button")
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.dailyBtnPrefix}${platformConfig.dailyRewardCoins}", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            audioManager.playSfx(SoundEffectId.OPEN_WALLET)
                            onOpenDepositWallet()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("home_deposit_button")
                    ) {
                        Text(strings.depositFreeBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Dual Points & Balances Summary Card (2 Points Always Clearly Shown!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .clickable {
                        audioManager.playSfx(SoundEffectId.OPEN_WALLET)
                        onOpenDepositWallet()
                    }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(strings.gameCoinsCap, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("$animatedCoins", style = MaterialTheme.typography.headlineMedium, color = RoyalGold)
                    }
                }
            }
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .clickable {
                        audioManager.playSfx(SoundEffectId.OPEN_WALLET)
                        onOpenDepositWallet()
                    }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Stars, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(strings.rewardPtsCap, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("$animatedPoints", style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(strings.flagshipStrategy, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
        Spacer(Modifier.height(10.dp))

        // Normal Mills Card
        Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                .clickable {
                    audioManager.playSfx(SoundEffectId.GAME_SELECT)
                    onOpenMillsNormal()
                }
                .testTag("card_mills_normal")
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_mills_card),
                    contentDescription = "Mills Normal Board",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(94.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(color = ElectricCyan.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                        Text(strings.freePlayNormalBadge, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(strings.millsCardTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(strings.millsCardDesc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // VIP Mills Card
        Card(
            colors = CardDefaults.cardColors(containerColor = EmeraldDark),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .scale(vipScale)
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, RoyalGold, RoundedCornerShape(20.dp))
                .clickable {
                    audioManager.playSfx(SoundEffectId.VIP_INTERACT)
                    audioManager.playSfx(SoundEffectId.GAME_SELECT)
                    onOpenMillsVip()
                }
                .testTag("card_mills_vip")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_vip_crown_banner),
                    contentDescription = "VIP Lounge",
                    contentScale = ContentScale.Crop,
                    alpha = 0.35f,
                    modifier = Modifier.matchParentSize()
                )
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(RoyalGold.copy(alpha = 0.22f))
                            .border(1.5.dp, RoyalGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "VIP Crown", tint = RoyalGold, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.vipGoldBadge, style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                        Text(strings.millsVipTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(strings.millsVipDesc, style = MaterialTheme.typography.bodyMedium, color = EmeraldVip)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(strings.neonArcadeHeader, style = MaterialTheme.typography.titleMedium, color = VioletNeon)
        Spacer(Modifier.height(10.dp))

        // Banner + 3 extra games
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_arcade_games_banner),
                contentDescription = "Neon Arcade Games",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f))))
            )
            Text(
                text = strings.arcadeBannerDesc,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ArcadeMiniCard(
                title = strings.ticTacToeShort,
                subtitle = strings.ticTacToeSub,
                icon = Icons.Default.GridOn,
                accent = ElectricCyan,
                modifier = Modifier.weight(1f),
                onClick = {
                    audioManager.playSfx(SoundEffectId.GAME_SELECT)
                    onOpenArcadeGame(ArcadeGameType.TIC_TAC_TOE)
                }
            )
            ArcadeMiniCard(
                title = strings.diceDuelShort,
                subtitle = strings.diceDuelSub,
                icon = Icons.Default.Casino,
                accent = RoyalGold,
                modifier = Modifier.weight(1f),
                onClick = {
                    audioManager.playSfx(SoundEffectId.GAME_SELECT)
                    onOpenArcadeGame(ArcadeGameType.DICE_ARENA)
                }
            )
            ArcadeMiniCard(
                title = strings.memoryGridShort,
                subtitle = strings.memoryGridSub,
                icon = Icons.Default.Memory,
                accent = EmeraldVip,
                modifier = Modifier.weight(1f),
                onClick = {
                    audioManager.playSfx(SoundEffectId.GAME_SELECT)
                    onOpenArcadeGame(ArcadeGameType.MEMORY_GRID)
                }
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ArcadeMiniCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}
