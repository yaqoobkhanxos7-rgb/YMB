package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AnimationSettings
import com.example.audio.MusicChannel
import com.example.audio.VrAudioManager
import com.example.game.MillsEngine
import com.example.game.MillsGameState
import com.example.game.MillsPhase
import com.example.game.PlayerSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("VR Arena", appName)
    }

    @Test
    fun `audioManager applyAdminAudioConfig handles null built-in channels safely`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = VrAudioManager(app)
        val channelSources = MusicChannel.entries.associateWith { null as String? }
        manager.applyAdminAudioConfig(
            adminMusicEnabled = true,
            adminDefaultVolume = 0.65f,
            loopEnabled = true,
            channelSources = channelSources,
            sfxConfigMap = emptyMap(),
            animations = AnimationSettings()
        )
        assertNotNull(manager.audioState.value)
        manager.release()
    }

    @Test
    fun `millsEngine detects mill formation and enters removal phase`() {
        var state = MillsGameState()
        state = MillsEngine.handleNodeTap(state, 0).newState
        state = MillsEngine.handleNodeTap(state, 8).newState
        state = MillsEngine.handleNodeTap(state, 1).newState
        state = MillsEngine.handleNodeTap(state, 9).newState
        val outcome = MillsEngine.handleNodeTap(state, 2)
        assertEquals(MillsPhase.REMOVING, outcome.newState.phase)
        assertEquals(PlayerSide.P1, outcome.newState.currentTurn)
    }
}
