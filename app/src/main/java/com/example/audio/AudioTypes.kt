package com.example.audio

enum class MusicChannel(val label: String) {
    HOMEPAGE("Homepage Lounge"),
    MILLS_NORMAL("Mills Normal Arena"),
    MILLS_VIP("Mills VIP Lounge"),
    ARCADE("Neon Arcade")
}

enum class SoundEffectId(
    val title: String,
    val category: String,
    val defaultCooldownMs: Long = 55L
) {
    GAME_SELECT("Select Game Card", "Navigation", 80L),
    MILLS_OPEN("Open Mills Game", "Mills Core", 120L),
    ENTRY_AMOUNT_SELECT("Select Entry Stake", "Match Setup", 65L),
    MATCH_JOIN("Join Match", "Match Setup", 120L),
    PIECE_PLACE_P1("Place Piece (Player 1)", "Mills Action", 40L),
    PIECE_PLACE_P2("Place Piece (Player 2)", "Mills Action", 40L),
    PIECE_MOVE_P1("Move Piece (Player 1)", "Mills Action", 40L),
    PIECE_MOVE_P2("Move Piece (Player 2)", "Mills Action", 40L),
    PIECE_SELECT("Select Piece", "Mills Action", 45L),
    MILL_FORMED("Form a Mill!", "Mills Milestone", 150L),
    PIECE_REMOVE("Remove Opponent Piece", "Mills Action", 65L),
    TURN_COMPLETE("Turn Complete", "Mills Action", 60L),
    INVALID_MOVE("Invalid Move / Error", "Feedback", 120L),
    GAME_WIN("Victory Fanfare", "Match Outcome", 300L),
    GAME_LOSE("Defeat Cadence", "Match Outcome", 300L),
    GAME_DRAW("Draw Result", "Match Outcome", 300L),
    NEW_MATCH("Start New Match", "Match Setup", 120L),
    REMATCH_REQUEST("Rematch Request", "Match Setup", 120L),
    OPPONENT_JOIN("Opponent Joined", "Lobby", 150L),
    OPPONENT_DISCONNECT("Opponent Disconnected", "Lobby", 150L),
    BONUS_RECEIVED("Bonus Received", "Rewards", 150L),
    DAILY_REWARD("Daily Reward Popup", "Rewards", 150L),
    CLAIM_COINS("Claim Coins", "Rewards", 120L),
    OPEN_WALLET("Open Coin Wallet", "Navigation", 80L),
    BUTTON_CLICK("Button Press", "UI Touch", 75L),
    TAB_SWITCH("Tab Switch", "UI Touch", 75L),
    MENU_OPEN("Menu Open", "UI Touch", 80L),
    MENU_CLOSE("Menu Close", "UI Touch", 80L),
    DEPOSIT_SUBMIT("Deposit Request Sent", "Wallet", 150L),
    VIP_INTERACT("VIP Interaction", "VIP", 80L),
    ADMIN_INTERACT("Admin Panel Click", "Admin", 75L),
    DICE_ROLL("Dice Roll", "Arcade", 90L),
    TILE_FLIP("Memory Tile Flip", "Arcade", 45L)
}

data class SfxOverrideConfig(
    val effectId: SoundEffectId,
    val enabled: Boolean = true,
    val volume: Float = 1.0f,
    val customUri: String? = null
)

data class AnimationSettings(
    val gamePieceAnimationsEnabled: Boolean = true,
    val coinAnimationsEnabled: Boolean = true,
    val vipAnimationsEnabled: Boolean = true,
    val victoryAnimationsEnabled: Boolean = true,
    val buttonAnimationsEnabled: Boolean = true,
    val speedMultiplier: Float = 1.0f
)

data class AudioSettingsState(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val isMuted: Boolean = false,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val loopEnabled: Boolean = true,
    val isMusicPlaying: Boolean = false,
    val activeChannel: MusicChannel = MusicChannel.HOMEPAGE,
    val selectedTrackIdByChannel: Map<MusicChannel, String> = emptyMap(),
    val adminMusicEnabled: Boolean = true,
    val adminDefaultMusicVolume: Float = 0.65f
)
