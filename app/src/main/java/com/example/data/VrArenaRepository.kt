package com.example.data

import android.content.Context
import android.net.Uri
import com.example.audio.AnimationSettings
import com.example.audio.MusicChannel
import com.example.audio.SfxOverrideConfig
import com.example.audio.SoundEffectId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class VrArenaRepository(
    private val context: Context,
    private val dao: VrArenaDao,
    val prefsStore: UserPreferencesStore
) {
    val allUsers: Flow<List<UserAccountEntity>> = dao.observeAllUsers()
    val allCoinRequests: Flow<List<CoinRequestEntity>> = dao.observeAllCoinRequests()
    val audioLibrary: Flow<List<AudioTrackEntity>> = dao.observeAudioLibrary()
    val sfxConfigs: Flow<List<SfxConfigEntity>> = dao.observeSfxConfigs()
    val platformConfig: Flow<PlatformConfigEntity?> = dao.observePlatformConfig()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()

    companion object {
        const val GUEST_EMAIL = "guest_player@local.vr"
        const val GUEST_NAME = "Guest Player"
    }

    suspend fun ensureSeeded() {
        val existing = dao.getPlatformConfig()
        if (existing == null) {
            VrArenaDatabase.seedDefaults(dao)
        } else if (dao.observeAudioLibrary().first().isEmpty()) {
            dao.insertAudioTracks(VrArenaDatabase.defaultAudioLibraryTracks())
        }
    }

    suspend fun ensureGuestSession() {
        val currentEmail = prefsStore.prefsFlow.first().activeUserEmail
        if (currentEmail.isNullOrBlank()) {
            switchToGuestSession()
        } else if (dao.getUserByEmail(currentEmail) == null) {
            switchToGuestSession()
        }
    }

    suspend fun switchToGuestSession(): UserAccountEntity {
        val existingGuest = dao.getUserByEmail(GUEST_EMAIL)
        val guest = if (existingGuest != null) {
            existingGuest
        } else {
            val freshGuest = UserAccountEntity(
                email = GUEST_EMAIL,
                displayName = GUEST_NAME,
                gameCoins = 0L,
                rewardPoints = 0L,
                vipUnlocked = false,
                accountStatus = "ACTIVE"
            )
            dao.insertUser(freshGuest)
            freshGuest
        }
        prefsStore.setActiveUserEmail(GUEST_EMAIL)
        return guest
    }

    fun observeUser(email: String): Flow<UserAccountEntity?> = dao.observeUser(email)

    fun observeUserCoinRequests(email: String): Flow<List<CoinRequestEntity>> =
        dao.observeUserCoinRequests(email)

    suspend fun linkOrSwitchGmail(currentEmail: String?, rawEmail: String, rawName: String): Result<UserAccountEntity> {
        val normalizedEmail = rawEmail.trim().lowercase()
        val displayName = rawName.trim()
        if (!normalizedEmail.endsWith("@gmail.com") || normalizedEmail.length < 11 || normalizedEmail.contains(" ")) {
            return Result.failure(IllegalArgumentException("Please enter a valid @gmail.com address."))
        }
        if (displayName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your display name (at least 2 characters)."))
        }

        val existing = dao.getUserByEmail(normalizedEmail)
        if (existing != null) {
            if (existing.accountStatus == "BANNED") {
                return Result.failure(IllegalStateException("This account has been banned by VR ORGANISATION Admin."))
            }
            prefsStore.setActiveUserEmail(existing.email)
            return Result.success(existing)
        }

        val guestAccount = if (currentEmail == GUEST_EMAIL) dao.getUserByEmail(GUEST_EMAIL) else null
        val newAccount = UserAccountEntity(
            email = normalizedEmail,
            displayName = displayName,
            gameCoins = guestAccount?.gameCoins ?: 0L,
            rewardPoints = guestAccount?.rewardPoints ?: 0L,
            vipUnlocked = guestAccount?.vipUnlocked ?: false,
            accountStatus = "ACTIVE",
            totalMatchesPlayed = guestAccount?.totalMatchesPlayed ?: 0,
            totalWins = guestAccount?.totalWins ?: 0,
            lastDailyClaimAt = guestAccount?.lastDailyClaimAt ?: 0L
        )
        dao.insertUser(newAccount)
        if (guestAccount != null) {
            dao.reassignCoinRequestsUser(GUEST_EMAIL, normalizedEmail, displayName)
            // Reset guest row to clean 0 state after transferring progress to linked Gmail
            dao.updateUser(
                guestAccount.copy(
                    gameCoins = 0L,
                    rewardPoints = 0L,
                    totalMatchesPlayed = 0,
                    totalWins = 0,
                    lastDailyClaimAt = 0L
                )
            )
        }
        prefsStore.setActiveUserEmail(normalizedEmail)
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "USER_GMAIL_LINKED",
                targetEntity = normalizedEmail,
                details = "Player linked Gmail ($displayName) from Settings${if (guestAccount != null) " (migrated Guest balances)" else ""}."
            )
        )
        return Result.success(newAccount)
    }

    suspend fun signUpOrLoginWithGmail(rawEmail: String, rawName: String): Result<UserAccountEntity> =
        linkOrSwitchGmail(currentEmail = null, rawEmail = rawEmail, rawName = rawName)

    suspend fun logout() {
        switchToGuestSession()
    }

    suspend fun submitCoinRequest(
        user: UserAccountEntity,
        requestType: String,
        packageTitle: String,
        coinsRequested: Long,
        paymentAmountLabel: String,
        paymentReference: String,
        pickedScreenshotUri: Uri?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val savedPath = pickedScreenshotUri?.let { copyScreenshotToInternalStorage(it) }
            val entity = CoinRequestEntity(
                userEmail = user.email,
                userName = user.displayName,
                requestType = requestType,
                packageTitle = packageTitle,
                coinsRequested = coinsRequested,
                paymentAmountLabel = paymentAmountLabel,
                paymentReference = paymentReference.ifBlank { if (requestType == "FREE_REQUEST") "Free Coin Request" else "Screenshot Submitted" },
                screenshotPath = savedPath,
                status = "PENDING"
            )
            dao.insertCoinRequest(entity)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun copyScreenshotToInternalStorage(uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "deposit_proofs").apply { mkdirs() }
            val outFile = File(dir, "proof_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun recordMatchOutcome(
        email: String,
        stakeCoins: Long,
        won: Boolean,
        draw: Boolean,
        isVip: Boolean
    ): Pair<Long, Long> {
        // Returns (coinDelta, rewardPointDelta)
        val user = dao.getUserByEmail(email) ?: return 0L to 0L
        val coinDelta = when {
            stakeCoins <= 0L && won -> 15L // Free play small win bonus
            stakeCoins <= 0L -> 0L
            won -> stakeCoins // Net profit (+stake; we didn't pre-deduct)
            draw -> 0L
            else -> -stakeCoins.coerceAtMost(user.gameCoins)
        }
        val pointDelta = when {
            won && isVip -> 40L
            won -> 20L
            draw -> 10L
            else -> 5L
        }
        dao.updateUser(
            user.copy(
                gameCoins = (user.gameCoins + coinDelta).coerceAtLeast(0L),
                rewardPoints = user.rewardPoints + pointDelta,
                totalMatchesPlayed = user.totalMatchesPlayed + 1,
                totalWins = user.totalWins + if (won) 1 else 0
            )
        )
        return coinDelta to pointDelta
    }

    suspend fun claimDailyReward(email: String): Result<Long> {
        val user = dao.getUserByEmail(email) ?: return Result.failure(IllegalStateException("User not found"))
        val now = System.currentTimeMillis()
        val cooldownMs = 20L * 60L * 60L * 1000L // 20h
        if (now - user.lastDailyClaimAt < cooldownMs) {
            return Result.failure(IllegalStateException("Daily reward already claimed today! Come back later."))
        }
        val config = dao.getPlatformConfig() ?: PlatformConfigEntity()
        val reward = config.dailyRewardCoins
        dao.updateUser(
            user.copy(
                gameCoins = user.gameCoins + reward,
                rewardPoints = user.rewardPoints + 25L,
                lastDailyClaimAt = now
            )
        )
        return Result.success(reward)
    }

    suspend fun redeemRewardPointsForCoins(email: String, pointsToConvert: Long = 100L): Result<Long> {
        val user = dao.getUserByEmail(email) ?: return Result.failure(IllegalStateException("User not found"))
        if (user.rewardPoints < pointsToConvert) {
            return Result.failure(IllegalStateException("Need at least $pointsToConvert Reward Points to redeem."))
        }
        val coinsGained = pointsToConvert / 2L
        dao.updateUser(
            user.copy(
                gameCoins = user.gameCoins + coinsGained,
                rewardPoints = user.rewardPoints - pointsToConvert
            )
        )
        return Result.success(coinsGained)
    }

    // --- Admin Actions ---
    suspend fun verifyAdminPasscode(passcode: String): Boolean {
        val cfg = dao.getPlatformConfig() ?: PlatformConfigEntity()
        val matched = PlatformConfigEntity.hashPin(passcode.trim()) == cfg.adminPinHash
        if (matched) {
            dao.insertAuditLog(
                AuditLogEntity(
                    actionCategory = "ADMIN_LOGIN",
                    targetEntity = "AdminPanel",
                    details = "Administrator authenticated into Command Center."
                )
            )
        }
        return matched
    }

    suspend fun claimAdminLeader(rawEmail: String, rawName: String): Result<PlatformConfigEntity> {
        val normalizedEmail = rawEmail.trim().lowercase()
        val leaderName = rawName.trim()
        if (!normalizedEmail.endsWith("@gmail.com") || normalizedEmail.length < 11 || normalizedEmail.contains(" ")) {
            return Result.failure(IllegalArgumentException("Please enter a valid @gmail.com address for the Admin Leader."))
        }
        if (leaderName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter Admin Leader name (at least 2 characters)."))
        }
        val cfg = dao.getPlatformConfig() ?: PlatformConfigEntity()
        if (!cfg.adminLeaderEmail.isNullOrBlank()) {
            return Result.failure(
                IllegalStateException("Sole Admin Leader is already locked to ${cfg.adminLeaderName} (${cfg.adminLeaderEmail}). Only one Admin Leader is allowed.")
            )
        }
        val updated = cfg.copy(
            adminLeaderEmail = normalizedEmail,
            adminLeaderName = leaderName
        )
        dao.upsertPlatformConfig(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "ADMIN_LEADER_CLAIMED",
                targetEntity = normalizedEmail,
                details = "First Admin Sign-Up completed: $leaderName ($normalizedEmail) is now locked as Sole Admin Leader."
            )
        )
        return Result.success(updated)
    }

    suspend fun updateAdminPasscode(newPasscode: String) {
        val cfg = dao.getPlatformConfig() ?: PlatformConfigEntity()
        dao.upsertPlatformConfig(cfg.copy(adminPinHash = PlatformConfigEntity.hashPin(newPasscode.trim())))
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "SECURITY_UPDATE",
                targetEntity = "AdminPasscode",
                details = "Admin passcode rotated by administrator."
            )
        )
    }

    suspend fun approveCoinRequest(requestId: Long, note: String): Boolean =
        dao.approveCoinRequestTransaction(requestId, note.ifBlank { "Verified & Credited by Admin" })

    suspend fun rejectCoinRequest(requestId: Long, reason: String): Boolean =
        dao.rejectCoinRequestTransaction(requestId, reason.ifBlank { "Verification failed / Declined" })

    suspend fun adminAdjustUserCoins(email: String, coinDelta: Long, pointDelta: Long, reason: String) {
        val user = dao.getUserByEmail(email) ?: return
        val newCoins = (user.gameCoins + coinDelta).coerceAtLeast(0L)
        val newPoints = (user.rewardPoints + pointDelta).coerceAtLeast(0L)
        dao.updateUser(user.copy(gameCoins = newCoins, rewardPoints = newPoints))
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "COIN_ADJUST",
                targetEntity = email,
                details = "Manual balance update: Coins ${if (coinDelta >= 0) "+$coinDelta" else coinDelta}, Points ${if (pointDelta >= 0) "+$pointDelta" else pointDelta}. Reason: $reason"
            )
        )
    }

    suspend fun adminSetUserStatus(email: String, status: String, vipUnlocked: Boolean) {
        dao.updateUserStatus(email, status)
        dao.updateUserVip(email, vipUnlocked)
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "USER_STATUS",
                targetEntity = email,
                details = "Account status set to $status • VIP Access: $vipUnlocked"
            )
        )
    }

    suspend fun adminUpdatePlatformConfig(updated: PlatformConfigEntity, logDetail: String) {
        dao.upsertPlatformConfig(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "CONFIG_UPDATE",
                targetEntity = "PlatformConfig",
                details = logDetail
            )
        )
    }

    suspend fun adminRestoreDefaultMusicAndAnimations() {
        val current = dao.getPlatformConfig() ?: PlatformConfigEntity()
        dao.upsertPlatformConfig(
            current.copy(
                adminMusicEnabled = true,
                defaultMusicVolume = 0.65f,
                musicLoopEnabled = true,
                gamePieceAnimationsEnabled = true,
                coinAnimationsEnabled = true,
                vipAnimationsEnabled = true,
                victoryAnimationsEnabled = true,
                buttonAnimationsEnabled = true,
                animationSpeed = 1.0f
            )
        )
        dao.clearCustomAudioTracks()
        dao.insertAudioTracks(VrArenaDatabase.defaultAudioLibraryTracks())
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "AUDIO_RESTORE",
                targetEntity = "Music & Animations",
                details = "Restored default BGM tracks, volumes, loops, and animation settings."
            )
        )
    }

    suspend fun adminRestoreDefaultSfx() {
        dao.clearSfxConfigs()
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "SFX_RESTORE",
                targetEntity = "SoundEffects",
                details = "Restored all 33 Sound Effects to factory defaults."
            )
        )
    }

    suspend fun adminSaveAudioTrack(track: AudioTrackEntity) {
        if (!track.assignedChannel.isNullOrBlank()) {
            dao.unassignChannel(track.assignedChannel)
        }
        dao.insertAudioTrack(track)
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "AUDIO_LIBRARY",
                targetEntity = track.fileName,
                details = "Saved track (${track.licenseType}) assigned to ${track.assignedChannel ?: track.category}"
            )
        )
    }

    suspend fun adminToggleTrackActive(track: AudioTrackEntity) {
        dao.updateAudioTrack(track.copy(isActive = !track.isActive))
    }

    suspend fun adminAssignTrackToChannel(track: AudioTrackEntity, channel: MusicChannel) {
        dao.unassignChannel(channel.name)
        dao.updateAudioTrack(track.copy(assignedChannel = channel.name, isActive = true))
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "AUDIO_ASSIGN",
                targetEntity = channel.label,
                details = "Assigned '${track.fileName}' as BGM for ${channel.label}."
            )
        )
    }

    suspend fun adminDeleteAudioTrack(track: AudioTrackEntity) {
        if (!track.isBuiltIn) {
            dao.deleteAudioTrack(track.id)
            dao.insertAuditLog(
                AuditLogEntity(
                    actionCategory = "AUDIO_REMOVE",
                    targetEntity = track.fileName,
                    details = "Removed custom audio track from library."
                )
            )
        }
    }

    suspend fun adminSaveSfxConfig(config: SfxConfigEntity) {
        dao.upsertSfxConfig(config)
        dao.insertAuditLog(
            AuditLogEntity(
                actionCategory = "SFX_UPDATE",
                targetEntity = config.effectIdName,
                details = "Enabled=${config.enabled}, Vol=${(config.volume * 100).toInt()}%, Custom=${config.customUri != null}"
            )
        )
    }

    fun buildChannelSourcesMap(tracks: List<AudioTrackEntity>): Map<MusicChannel, String?> {
        val map = mutableMapOf<MusicChannel, String?>()
        MusicChannel.entries.forEach { channel ->
            val assigned = tracks.firstOrNull { it.isActive && it.assignedChannel == channel.name }
            map[channel] = if (assigned != null && !assigned.sourceUrlOrUri.startsWith("builtin://")) {
                assigned.sourceUrlOrUri
            } else null
        }
        return map
    }

    fun buildSfxOverridesMap(configs: List<SfxConfigEntity>): Map<SoundEffectId, SfxOverrideConfig> {
        return configs.mapNotNull { entity ->
            val enumVal = SoundEffectId.entries.firstOrNull { it.name == entity.effectIdName }
                ?: return@mapNotNull null
            enumVal to SfxOverrideConfig(
                effectId = enumVal,
                enabled = entity.enabled,
                volume = entity.volume,
                customUri = entity.customUri
            )
        }.toMap()
    }

    fun buildAnimationSettings(cfg: PlatformConfigEntity): AnimationSettings = AnimationSettings(
        gamePieceAnimationsEnabled = cfg.gamePieceAnimationsEnabled,
        coinAnimationsEnabled = cfg.coinAnimationsEnabled,
        vipAnimationsEnabled = cfg.vipAnimationsEnabled,
        victoryAnimationsEnabled = cfg.victoryAnimationsEnabled,
        buttonAnimationsEnabled = cfg.buttonAnimationsEnabled,
        speedMultiplier = cfg.animationSpeed
    )
}
