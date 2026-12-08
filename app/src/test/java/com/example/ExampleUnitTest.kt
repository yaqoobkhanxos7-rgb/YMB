package com.example

import com.example.audio.MusicChannel
import com.example.audio.PcmSynthEngine
import com.example.data.PlatformConfigEntity
import com.example.game.MillsEngine
import com.example.game.MillsGameState
import com.example.game.MillsPhase
import com.example.game.PlayerSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun millsEngine_detectsMillAndRemovalPhase() {
        var state = MillsGameState()
        state = MillsEngine.handleNodeTap(state, 0).newState
        state = MillsEngine.handleNodeTap(state, 8).newState
        state = MillsEngine.handleNodeTap(state, 1).newState
        state = MillsEngine.handleNodeTap(state, 9).newState
        val outcome = MillsEngine.handleNodeTap(state, 2)
        assertEquals(MillsPhase.REMOVING, outcome.newState.phase)
        assertEquals(PlayerSide.P1, outcome.newState.currentTurn)
    }

    @Test
    fun pcmSynthEngine_generatesNonEmptyMusicLoops() {
        MusicChannel.entries.forEach { channel ->
            val pcm = PcmSynthEngine.synthesizeMusicLoop(channel)
            assertTrue(pcm.isNotEmpty())
        }
    }

    @Test
    fun platformConfig_hashesDefaultAdminPasscodeConsistently() {
        val code = PlatformConfigEntity.DEFAULT_ADMIN_PASSCODE
        assertEquals(12, code.length)
        assertTrue(code.all { it.isDigit() })
        val hash = PlatformConfigEntity.hashPin(code)
        assertEquals(PlatformConfigEntity.DEFAULT_ADMIN_PIN_HASH, hash)
        assertEquals(null, PlatformConfigEntity().adminLeaderEmail)
        assertEquals("guest_player@local.vr", com.example.data.VrArenaRepository.GUEST_EMAIL)
    }

    @Test
    fun appLanguage_supportsUrduHindiPersianPashtoAndRtl() {
        val codes = com.example.i18n.AppLanguage.entries.map { it.code }.toSet()
        assertTrue(setOf("en", "ur", "hi", "fa", "ps", "ar", "tr", "bn").all { it in codes })
        assertTrue(com.example.i18n.AppLanguage.URDU.isRtl)
        assertTrue(com.example.i18n.AppLanguage.PERSIAN.isRtl)
        assertTrue(com.example.i18n.AppLanguage.PASHTO.isRtl)
        assertTrue(!com.example.i18n.AppLanguage.HINDI.isRtl)
        assertTrue(!com.example.i18n.AppLanguage.ENGLISH.isRtl)
        com.example.i18n.AppLanguage.entries.forEach { lang ->
            val s = com.example.i18n.stringsFor(lang)
            assertTrue(s.navArena.isNotBlank())
            assertTrue(s.languageTitle.isNotBlank())
            assertTrue(s.adminCommandCenter.isNotBlank())
        }
    }
}
