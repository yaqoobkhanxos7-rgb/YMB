package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VrArenaDao {

    // --- Users ---
    @Query("SELECT * FROM user_accounts ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_accounts WHERE email = :email LIMIT 1")
    fun observeUser(email: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: UserAccountEntity): Long

    @Update
    suspend fun updateUser(user: UserAccountEntity)

    @Query("UPDATE user_accounts SET gameCoins = gameCoins + :coinDelta, rewardPoints = rewardPoints + :pointDelta WHERE email = :email")
    suspend fun adjustUserBalances(email: String, coinDelta: Long, pointDelta: Long)

    @Query("UPDATE user_accounts SET accountStatus = :status WHERE email = :email")
    suspend fun updateUserStatus(email: String, status: String)

    @Query("UPDATE user_accounts SET vipUnlocked = :vip WHERE email = :email")
    suspend fun updateUserVip(email: String, vip: Boolean)

    // --- Coin / Deposit Requests ---
    @Query("SELECT * FROM coin_requests ORDER BY createdAt DESC")
    fun observeAllCoinRequests(): Flow<List<CoinRequestEntity>>

    @Query("SELECT * FROM coin_requests WHERE userEmail = :email ORDER BY createdAt DESC")
    fun observeUserCoinRequests(email: String): Flow<List<CoinRequestEntity>>

    @Query("SELECT * FROM coin_requests WHERE id = :requestId LIMIT 1")
    suspend fun getCoinRequestById(requestId: Long): CoinRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoinRequest(request: CoinRequestEntity): Long

    @Update
    suspend fun updateCoinRequest(request: CoinRequestEntity)

    @Query("UPDATE coin_requests SET userEmail = :newEmail, userName = :newName WHERE userEmail = :oldEmail")
    suspend fun reassignCoinRequestsUser(oldEmail: String, newEmail: String, newName: String)

    @Transaction
    suspend fun approveCoinRequestTransaction(requestId: Long, adminNote: String): Boolean {
        val req = getCoinRequestById(requestId) ?: return false
        if (req.status != "PENDING") return false
        updateCoinRequest(
            req.copy(
                status = "APPROVED",
                adminNote = adminNote,
                reviewedAt = System.currentTimeMillis()
            )
        )
        adjustUserBalances(
            email = req.userEmail,
            coinDelta = req.coinsRequested,
            pointDelta = (req.coinsRequested / 10L).coerceAtLeast(5L)
        )
        insertAuditLog(
            AuditLogEntity(
                actionCategory = "DEPOSIT_APPROVE",
                targetEntity = req.userEmail,
                details = "Approved ${req.packageTitle} (+${req.coinsRequested} Coins). Note: $adminNote"
            )
        )
        return true
    }

    @Transaction
    suspend fun rejectCoinRequestTransaction(requestId: Long, adminNote: String): Boolean {
        val req = getCoinRequestById(requestId) ?: return false
        if (req.status != "PENDING") return false
        updateCoinRequest(
            req.copy(
                status = "REJECTED",
                adminNote = adminNote,
                reviewedAt = System.currentTimeMillis()
            )
        )
        insertAuditLog(
            AuditLogEntity(
                actionCategory = "DEPOSIT_REJECT",
                targetEntity = req.userEmail,
                details = "Rejected ${req.packageTitle} (${req.coinsRequested} Coins). Reason: $adminNote"
            )
        )
        return true
    }

    // --- Audio Library ---
    @Query("SELECT * FROM audio_library ORDER BY isBuiltIn DESC, dateAdded DESC")
    fun observeAudioLibrary(): Flow<List<AudioTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudioTrack(track: AudioTrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudioTracks(tracks: List<AudioTrackEntity>)

    @Update
    suspend fun updateAudioTrack(track: AudioTrackEntity)

    @Query("DELETE FROM audio_library WHERE id = :trackId")
    suspend fun deleteAudioTrack(trackId: Long)

    @Query("DELETE FROM audio_library WHERE isBuiltIn = 0")
    suspend fun clearCustomAudioTracks()

    @Query("UPDATE audio_library SET assignedChannel = NULL WHERE assignedChannel = :channel")
    suspend fun unassignChannel(channel: String)

    // --- SFX Config ---
    @Query("SELECT * FROM sfx_configs")
    fun observeSfxConfigs(): Flow<List<SfxConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSfxConfig(config: SfxConfigEntity)

    @Query("DELETE FROM sfx_configs")
    suspend fun clearSfxConfigs()

    // --- Platform Config ---
    @Query("SELECT * FROM platform_config WHERE id = 1")
    fun observePlatformConfig(): Flow<PlatformConfigEntity?>

    @Query("SELECT * FROM platform_config WHERE id = 1")
    suspend fun getPlatformConfig(): PlatformConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlatformConfig(config: PlatformConfigEntity)

    // --- Audit Logs ---
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 150")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AuditLogEntity)
}
