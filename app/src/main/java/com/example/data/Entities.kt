package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val email: String,
    val displayName: String,
    val gameCoins: Long = 0L,
    val rewardPoints: Long = 0L,
    val vipUnlocked: Boolean = false,
    val accountStatus: String = "ACTIVE", // ACTIVE, SUSPENDED, BANNED
    val totalMatchesPlayed: Int = 0,
    val totalWins: Int = 0,
    val lastDailyClaimAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "coin_requests")
data class CoinRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userEmail: String,
    val userName: String,
    val requestType: String, // "DEPOSIT" or "FREE_REQUEST"
    val packageTitle: String,
    val coinsRequested: Long,
    val paymentAmountLabel: String,
    val paymentReference: String,
    val screenshotPath: String? = null,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)

@Entity(tableName = "audio_library")
data class AudioTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fileName: String,
    val artistOrCreator: String,
    val sourceWebsite: String,
    val licenseType: String,
    val licenseInfo: String,
    val attributionRequired: Boolean,
    val attributionText: String,
    val category: String, // BGM_HOMEPAGE, BGM_MILLS_NORMAL, BGM_MILLS_VIP, BGM_ARCADE, SFX
    val assignedChannel: String? = null, // HOMEPAGE, MILLS_NORMAL, MILLS_VIP, ARCADE
    val assignedSfxId: String? = null,
    val sourceUrlOrUri: String,
    val isActive: Boolean = true,
    val isBuiltIn: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis()
)

@Entity(tableName = "sfx_configs")
data class SfxConfigEntity(
    @PrimaryKey val effectIdName: String,
    val enabled: Boolean = true,
    val volume: Float = 1.0f,
    val customUri: String? = null
)

@Entity(tableName = "platform_config")
data class PlatformConfigEntity(
    @PrimaryKey val id: Int = 1,
    val adminMusicEnabled: Boolean = true,
    val defaultMusicVolume: Float = 0.65f,
    val musicLoopEnabled: Boolean = true,
    val gamePieceAnimationsEnabled: Boolean = true,
    val coinAnimationsEnabled: Boolean = true,
    val vipAnimationsEnabled: Boolean = true,
    val victoryAnimationsEnabled: Boolean = true,
    val buttonAnimationsEnabled: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val dailyRewardCoins: Long = 50L,
    val announcementBanner: String = "Welcome to VR ORGANISATION! Play instantly as Guest or link your Gmail in Settings.",
    val customRulesText: String = DEFAULT_PLATFORM_RULES,
    val adminPinHash: String = DEFAULT_ADMIN_PIN_HASH,
    val adminLeaderEmail: String? = null,
    val adminLeaderName: String? = null
) {
    companion object {
        // SHA-256 of 12-digit Admin Lock Code (salted)
        const val DEFAULT_ADMIN_PASSCODE = "849207351629"
        const val PIN_SALT = "VR_ORG_2026_SALT"
        val DEFAULT_ADMIN_PIN_HASH: String by lazy { hashPin(DEFAULT_ADMIN_PASSCODE) }

        fun hashPin(pin: String): String {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("$PIN_SALT:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        const val DEFAULT_PLATFORM_RULES = """1. Fair Play & Sportsmanship: All Mills (Nine Men's Morris) and Arcade matches follow deterministic rule validation. Exploiting or tampering is prohibited.
2. Instant Guest & Gmail Account Integrity: Players enter directly in Guest Mode with 0 Coins and full Free Play access, and can link or switch a valid Gmail address anytime from Settings.
3. Dual Point System: Your header displays two live balances — Game Coins (used for stakes & VIP tables) and Reward Points (earned from every match played and daily check-ins).
4. Deposit & Coin Request Verification: Deposits and Free Coin Requests are routed directly to the VR ORGANISATION Admin Panel with attached payment screenshots. Coins are credited ONLY after manual Admin verification and approval.
5. VIP Arena Guidelines: VIP Mills and VIP Arcade tables feature higher stakes, golden themes, and priority Reward Point multipliers.
6. Audio & Copyright Policy: VR ORGANISATION uses only verified royalty-free, CC0, and properly attributed audio tracks. Unauthorized copyrighted social-media audio is prohibited."""
    }
}

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val actionCategory: String,
    val targetEntity: String,
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)
