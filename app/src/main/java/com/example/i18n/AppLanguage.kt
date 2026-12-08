package com.example.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean
) {
    ENGLISH("en", "English", "English", false),
    URDU("ur", "اردو", "Urdu", true),
    HINDI("hi", "हिन्दी", "Hindi", false),
    PERSIAN("fa", "فارسی", "Persian", true),
    PASHTO("ps", "پښتو", "Pashto", true),
    ARABIC("ar", "العربية", "Arabic", true),
    TURKISH("tr", "Türkçe", "Turkish", false),
    BENGALI("bn", "বাংলা", "Bengali", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

data class AppStrings(
    // Navigation & Header
    val navArena: String,
    val navDeposit: String,
    val navMills: String,
    val navSettings: String,
    val pauseMusicDesc: String,
    val playMusicDesc: String,
    val muteDesc: String,
    val unmuteDesc: String,
    val languageTitle: String,
    val selectLanguageTitle: String,
    val selectLanguageSubtitle: String,

    // Home Lobby
    val welcomePrefix: String,
    val heroSubtitle: String,
    val dailyBtnPrefix: String,
    val depositFreeBtn: String,
    val gameCoinsCap: String,
    val rewardPtsCap: String,
    val flagshipStrategy: String,
    val freePlayNormalBadge: String,
    val millsCardTitle: String,
    val millsCardDesc: String,
    val vipGoldBadge: String,
    val millsVipTitle: String,
    val millsVipDesc: String,
    val neonArcadeHeader: String,
    val arcadeBannerDesc: String,
    val ticTacToeShort: String,
    val ticTacToeSub: String,
    val diceDuelShort: String,
    val diceDuelSub: String,
    val memoryGridShort: String,
    val memoryGridSub: String,
    val awesomeBtn: String,

    // Settings & Account
    val guestAccountStatus: String,
    val matchesLabel: String,
    val winsLabel: String,
    val statusLabel: String,
    val addGmailBtn: String,
    val switchGmailBtn: String,
    val guestModeBtn: String,
    val linkGmailDialogTitle: String,
    val switchGmailDialogTitle: String,
    val linkGmailDialogDesc: String,
    val switchGmailDialogDesc: String,
    val displayNameLabel: String,
    val gmailAddressLabel: String,
    val saveGmailBtn: String,
    val cancelBtn: String,
    val userAudioSettings: String,
    val backgroundMusicLabel: String,
    val gameSfxLabel: String,
    val musicVolumeLabel: String,
    val sfxVolumeLabel: String,
    val chooseMusicChannelLabel: String,
    val restoreDefaultAudioBtn: String,
    val rulesTitle: String,
    val audioCreditsTitle: String,

    // Wallet & Deposit
    val walletHeader: String,
    val gameCoinsTitle: String,
    val rewardPointsTitle: String,
    val redeemPointsBtn: String,
    val depositHeading: String,
    val depositDescription: String,
    val msgToAdminLabel: String,
    val txIdLabel: String,
    val uploadScreenshotBtn: String,
    val changeScreenshotBtn: String,
    val sendFreeReqBtn: String,
    val sendDepositReqBtn: String,
    val yourRequestsTitle: String,
    val noRequestsYet: String,

    // Mills & Arcade
    val millsArenaTitle: String,
    val millsVipLoungeTitle: String,
    val chooseModeNormal: String,
    val chooseModeVip: String,
    val entryStakeLabel: String,
    val freeLabel: String,
    val playLabel: String,
    val coinsLabel: String,
    val startFreeMillsBtn: String,
    val rematchBtn: String,
    val offerDrawBtn: String,
    val changeModeBtn: String,
    val victoryTitle: String,
    val defeatTitle: String,
    val drawTitle: String,
    val playAgainBtn: String,
    val millsRulesTitle: String,
    val gotItBtn: String,
    val youP1Label: String,
    val rollDiceBtn: String,
    val rollingLabel: String,
    val newRoundBtn: String,
    val shuffleBoardBtn: String,

    // Admin Panel
    val adminCommandCenter: String,
    val lockBtn: String,
    val protectedAdminTitle: String,
    val protectedAdminDesc: String,
    val adminPasscodeLabel: String,
    val unlockAdminBtn: String,
    val firstSignUpLeaderTitle: String,
    val firstSignUpLeaderDesc: String,
    val leaderNameLabel: String,
    val leaderGmailLabel: String,
    val signUpLeaderBtn: String,
    val soleLeaderPrefix: String,
    val tabDeposits: String,
    val tabUsers: String,
    val tabAudioSfx: String,
    val tabRulesAnim: String,
    val tabAuditLogs: String,
    val approveCreditBtn: String,
    val rejectBtn: String
)

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { englishStrings() }
val LocalAppLanguage = staticCompositionLocalOf<AppLanguage> { AppLanguage.ENGLISH }

@Composable
fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val strings = stringsFor(language)
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
        content = content
    )
}
