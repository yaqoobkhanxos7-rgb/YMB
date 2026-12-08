package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AnimationSettings
import com.example.audio.AudioSettingsState
import com.example.audio.MusicChannel
import com.example.audio.SoundEffectId
import com.example.audio.VrAudioManager
import com.example.data.AudioTrackEntity
import com.example.data.AuditLogEntity
import com.example.data.CoinRequestEntity
import com.example.data.PlatformConfigEntity
import com.example.data.SfxConfigEntity
import com.example.data.UserAccountEntity
import com.example.data.UserPreferencesStore
import com.example.data.VrArenaDatabase
import com.example.data.VrArenaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RewardPopupEvent(
    val title: String,
    val coins: Long,
    val points: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class VrMainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = VrArenaDatabase.getInstance(application)
    private val prefsStore = UserPreferencesStore(application)
    val repository = VrArenaRepository(application, database.vrArenaDao(), prefsStore)
    val audioManager = VrAudioManager(application)

    val audioState: StateFlow<AudioSettingsState> = audioManager.audioState
    val animationSettings: StateFlow<AnimationSettings> = audioManager.animationSettings

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    private val _rewardPopup = MutableStateFlow<RewardPopupEvent?>(null)
    val rewardPopup: StateFlow<RewardPopupEvent?> = _rewardPopup.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    val userPrefs = prefsStore.prefsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000L), com.example.data.UserPrefsSnapshot()
    )

    val activeUser: StateFlow<UserAccountEntity?> = prefsStore.prefsFlow
        .flatMapLatest { prefs ->
            val email = prefs.activeUserEmail
            if (email.isNullOrBlank()) flowOf(null)
            else repository.observeUser(email)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val userCoinRequests: StateFlow<List<CoinRequestEntity>> = prefsStore.prefsFlow
        .flatMapLatest { prefs ->
            val email = prefs.activeUserEmail
            if (email.isNullOrBlank()) flowOf(emptyList())
            else repository.observeUserCoinRequests(email)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allUsers: StateFlow<List<UserAccountEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allCoinRequests: StateFlow<List<CoinRequestEntity>> = repository.allCoinRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val audioLibrary: StateFlow<List<AudioTrackEntity>> = repository.audioLibrary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sfxConfigs: StateFlow<List<SfxConfigEntity>> = repository.sfxConfigs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val platformConfig: StateFlow<PlatformConfigEntity> = repository.platformConfig
        .map { it ?: PlatformConfigEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfigEntity())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.ensureGuestSession()
        }
        // Keep AudioManager synced with Admin Config + Audio Library + User DataStore preferences
        viewModelScope.launch {
            combine(
                repository.platformConfig,
                repository.audioLibrary,
                repository.sfxConfigs
            ) { cfg, tracks, sfxList ->
                Triple(cfg ?: PlatformConfigEntity(), tracks, sfxList)
            }.collect { (cfg, tracks, sfxList) ->
                audioManager.applyAdminAudioConfig(
                    adminMusicEnabled = cfg.adminMusicEnabled,
                    adminDefaultVolume = cfg.defaultMusicVolume,
                    loopEnabled = cfg.musicLoopEnabled,
                    channelSources = repository.buildChannelSourcesMap(tracks),
                    sfxConfigMap = repository.buildSfxOverridesMap(sfxList),
                    animations = repository.buildAnimationSettings(cfg)
                )
            }
        }
        viewModelScope.launch {
            prefsStore.prefsFlow.collect { prefs ->
                audioManager.applyUserAudioPrefs(
                    musicEnabled = prefs.musicEnabled,
                    sfxEnabled = prefs.sfxEnabled,
                    musicVolume = prefs.musicVolume,
                    sfxVolume = prefs.sfxVolume
                )
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearBanner() {
        _toastBanner.value = null
    }

    fun dismissRewardPopup() {
        _rewardPopup.value = null
    }

    fun signInWithGmail(email: String, displayName: String) {
        linkGmailFromSettings(email, displayName)
    }

    fun linkGmailFromSettings(email: String, displayName: String) {
        val currentEmail = activeUser.value?.email
        viewModelScope.launch {
            audioManager.markUserInteraction()
            val result = repository.linkOrSwitchGmail(currentEmail, email, displayName)
            result.onSuccess { linked ->
                _authError.value = null
                audioManager.playSfx(SoundEffectId.CLAIM_COINS)
                _toastBanner.value = "Gmail linked: ${linked.displayName} (${linked.email})"
            }.onFailure { err ->
                audioManager.playSfx(SoundEffectId.INVALID_MOVE)
                _authError.value = err.message ?: "Unable to link Gmail"
                _toastBanner.value = err.message ?: "Unable to link Gmail"
            }
        }
    }

    fun switchToGuestMode() {
        viewModelScope.launch {
            audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
            _isAdminUnlocked.value = false
            repository.switchToGuestSession()
            _toastBanner.value = "Switched to Guest Account."
        }
    }

    fun logout() {
        switchToGuestMode()
    }

    fun recordMatchOutcome(stakeCoins: Long, won: Boolean, draw: Boolean, isVip: Boolean) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            val (coinDelta, pointDelta) = repository.recordMatchOutcome(
                email = user.email,
                stakeCoins = stakeCoins,
                won = won,
                draw = draw,
                isVip = isVip
            )
            if (won && coinDelta > 0) {
                audioManager.playSfx(SoundEffectId.BONUS_RECEIVED)
                _rewardPopup.value = RewardPopupEvent("Match Victory Bonus!", coinDelta, pointDelta)
            }
        }
    }

    fun claimDailyReward() {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            repository.claimDailyReward(user.email)
                .onSuccess { reward ->
                    audioManager.playSfx(SoundEffectId.DAILY_REWARD)
                    audioManager.playSfx(SoundEffectId.CLAIM_COINS)
                    _rewardPopup.value = RewardPopupEvent("Daily Reward Claimed!", reward, 25L)
                }
                .onFailure {
                    audioManager.playSfx(SoundEffectId.INVALID_MOVE)
                    _toastBanner.value = it.message
                }
        }
    }

    fun redeemRewardPoints() {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            repository.redeemRewardPointsForCoins(user.email, 100L)
                .onSuccess { coins ->
                    audioManager.playSfx(SoundEffectId.CLAIM_COINS)
                    _rewardPopup.value = RewardPopupEvent("Points Redeemed!", coins, -100L)
                }
                .onFailure {
                    audioManager.playSfx(SoundEffectId.INVALID_MOVE)
                    _toastBanner.value = it.message
                }
        }
    }

    fun submitCoinRequest(
        requestType: String,
        packageTitle: String,
        coinsRequested: Long,
        paymentAmountLabel: String,
        paymentReference: String,
        screenshotUri: Uri?
    ) {
        val user = activeUser.value ?: return
        viewModelScope.launch {
            repository.submitCoinRequest(
                user = user,
                requestType = requestType,
                packageTitle = packageTitle,
                coinsRequested = coinsRequested,
                paymentAmountLabel = paymentAmountLabel,
                paymentReference = paymentReference,
                pickedScreenshotUri = screenshotUri
            ).onSuccess {
                audioManager.playSfx(SoundEffectId.DEPOSIT_SUBMIT)
                _toastBanner.value = "Request sent to Admin Panel! Coins will appear once approved."
            }.onFailure {
                audioManager.playSfx(SoundEffectId.INVALID_MOVE)
                _toastBanner.value = "Failed to submit request: ${it.message}"
            }
        }
    }

    // --- User Audio Settings ---
    fun updateUserAudioSettings(
        musicEnabled: Boolean,
        sfxEnabled: Boolean,
        musicVolume: Float,
        sfxVolume: Float,
        preferredStyle: String
    ) {
        viewModelScope.launch {
            prefsStore.saveAudioPreferences(musicEnabled, sfxEnabled, musicVolume, sfxVolume, preferredStyle)
        }
    }

    fun selectMusicPreviewChannel(channel: MusicChannel) {
        audioManager.switchMusicChannel(channel)
    }

    fun restoreDefaultUserAudioSettings() {
        viewModelScope.launch {
            prefsStore.restoreDefaultAudioPreferences()
            audioManager.playSfx(SoundEffectId.CLAIM_COINS)
            _toastBanner.value = "Audio settings restored to defaults."
        }
    }

    fun setAppLanguage(language: com.example.i18n.AppLanguage) {
        viewModelScope.launch {
            audioManager.playSfx(SoundEffectId.BUTTON_CLICK)
            prefsStore.setLanguageCode(language.code)
        }
    }

    // --- Admin Actions ---
    fun unlockAdminPanel(passcode: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.verifyAdminPasscode(passcode)
            _isAdminUnlocked.value = ok
            if (ok) {
                audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
            } else {
                audioManager.playSfx(SoundEffectId.INVALID_MOVE)
            }
            onResult(ok)
        }
    }

    fun lockAdminPanel() {
        _isAdminUnlocked.value = false
    }

    fun claimAdminLeader(email: String, name: String, onError: (String?) -> Unit) {
        viewModelScope.launch {
            val result = repository.claimAdminLeader(email, name)
            result.onSuccess {
                audioManager.playSfx(SoundEffectId.CLAIM_COINS)
                _toastBanner.value = "Sole Admin Leader locked! You are now the Admin Panel Leader."
                onError(null)
            }.onFailure { err ->
                audioManager.playSfx(SoundEffectId.INVALID_MOVE)
                onError(err.message ?: "Unable to claim Admin Leader.")
            }
        }
    }

    fun approveCoinRequest(requestId: Long, note: String) {
        viewModelScope.launch {
            val ok = repository.approveCoinRequest(requestId, note)
            if (ok) {
                audioManager.playSfx(SoundEffectId.CLAIM_COINS)
                _toastBanner.value = "Deposit approved and Coins credited to user!"
            }
        }
    }

    fun rejectCoinRequest(requestId: Long, reason: String) {
        viewModelScope.launch {
            val ok = repository.rejectCoinRequest(requestId, reason)
            if (ok) {
                audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
                _toastBanner.value = "Request rejected."
            }
        }
    }

    fun adminAdjustCoins(email: String, coinDelta: Long, pointDelta: Long, reason: String) {
        viewModelScope.launch {
            repository.adminAdjustUserCoins(email, coinDelta, pointDelta, reason)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
            _toastBanner.value = "Updated balance for $email."
        }
    }

    fun adminSetUserStatus(email: String, status: String, vipUnlocked: Boolean) {
        viewModelScope.launch {
            repository.adminSetUserStatus(email, status, vipUnlocked)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
            _toastBanner.value = "Updated $email ($status, VIP=$vipUnlocked)."
        }
    }

    fun adminSavePlatformConfig(updated: PlatformConfigEntity, detail: String) {
        viewModelScope.launch {
            repository.adminUpdatePlatformConfig(updated, detail)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
        }
    }

    fun adminChangePasscode(newPasscode: String) {
        viewModelScope.launch {
            if (newPasscode.trim().length < 4) {
                _toastBanner.value = "Passcode must be at least 4 characters."
                return@launch
            }
            repository.updateAdminPasscode(newPasscode)
            audioManager.playSfx(SoundEffectId.CLAIM_COINS)
            _toastBanner.value = "Admin passcode updated successfully."
        }
    }

    fun adminSaveAudioTrack(track: AudioTrackEntity) {
        viewModelScope.launch {
            repository.adminSaveAudioTrack(track)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
            _toastBanner.value = "Audio track saved to Library."
        }
    }

    fun adminAssignTrack(track: AudioTrackEntity, channel: MusicChannel) {
        viewModelScope.launch {
            repository.adminAssignTrackToChannel(track, channel)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
            _toastBanner.value = "${track.fileName} set for ${channel.label}."
        }
    }

    fun adminToggleTrack(track: AudioTrackEntity) {
        viewModelScope.launch {
            repository.adminToggleTrackActive(track)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
        }
    }

    fun adminDeleteTrack(track: AudioTrackEntity) {
        viewModelScope.launch {
            repository.adminDeleteAudioTrack(track)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
        }
    }

    fun adminSaveSfxConfig(config: SfxConfigEntity) {
        viewModelScope.launch {
            repository.adminSaveSfxConfig(config)
            audioManager.playSfx(SoundEffectId.ADMIN_INTERACT)
        }
    }

    fun adminRestoreDefaultMusicAndAnim() {
        viewModelScope.launch {
            repository.adminRestoreDefaultMusicAndAnimations()
            audioManager.playSfx(SoundEffectId.CLAIM_COINS)
            _toastBanner.value = "Default music and animation settings restored."
        }
    }

    fun adminRestoreDefaultSfx() {
        viewModelScope.launch {
            repository.adminRestoreDefaultSfx()
            audioManager.playSfx(SoundEffectId.CLAIM_COINS)
            _toastBanner.value = "Default 33 SFX restored."
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
