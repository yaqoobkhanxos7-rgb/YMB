package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserAccountEntity::class,
        CoinRequestEntity::class,
        AudioTrackEntity::class,
        SfxConfigEntity::class,
        PlatformConfigEntity::class,
        AuditLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VrArenaDatabase : RoomDatabase() {
    abstract fun vrArenaDao(): VrArenaDao

    companion object {
        @Volatile
        private var INSTANCE: VrArenaDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE platform_config ADD COLUMN adminLeaderEmail TEXT")
                db.execSQL("ALTER TABLE platform_config ADD COLUMN adminLeaderName TEXT")
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                val oldHash = PlatformConfigEntity.hashPin("VR@2026")
                val newHash = PlatformConfigEntity.DEFAULT_ADMIN_PIN_HASH
                db.execSQL(
                    "UPDATE platform_config SET adminPinHash = ? WHERE id = 1 AND adminPinHash = ?",
                    arrayOf(newHash, oldHash)
                )
            }
        }

        fun getInstance(context: Context): VrArenaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VrArenaDatabase::class.java,
                    "vr_organisation_arena.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { seedDefaults(it.vrArenaDao()) }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedDefaults(dao: VrArenaDao) {
            if (dao.getPlatformConfig() == null) {
                dao.upsertPlatformConfig(PlatformConfigEntity())
            }
            val builtInTracks = defaultAudioLibraryTracks()
            dao.insertAudioTracks(builtInTracks)
        }

        fun defaultAudioLibraryTracks(): List<AudioTrackEntity> = listOf(
            AudioTrackEntity(
                fileName = "VR Lounge Horizon (Built-in Loop)",
                artistOrCreator = "VR Studio Synth Engine",
                sourceWebsite = "VR ORGANISATION Built-in DSP",
                licenseType = "CC0 1.0 Universal (Public Domain)",
                licenseInfo = "Synthesized locally in-app; cleared for unrestricted commercial & gaming use.",
                attributionRequired = false,
                attributionText = "VR Studio Synth Engine — CC0 1.0 Public Domain",
                category = "BGM_HOMEPAGE",
                assignedChannel = "HOMEPAGE",
                sourceUrlOrUri = "builtin://homepage",
                isActive = true,
                isBuiltIn = true
            ),
            AudioTrackEntity(
                fileName = "Mills Focus Pulse (Built-in Loop)",
                artistOrCreator = "VR Studio Synth Engine",
                sourceWebsite = "VR ORGANISATION Built-in DSP",
                licenseType = "CC0 1.0 Universal (Public Domain)",
                licenseInfo = "Synthesized locally in-app; cleared for unrestricted commercial & gaming use.",
                attributionRequired = false,
                attributionText = "VR Studio Synth Engine — CC0 1.0 Public Domain",
                category = "BGM_MILLS_NORMAL",
                assignedChannel = "MILLS_NORMAL",
                sourceUrlOrUri = "builtin://mills_normal",
                isActive = true,
                isBuiltIn = true
            ),
            AudioTrackEntity(
                fileName = "Emerald VIP Velvet (Built-in Loop)",
                artistOrCreator = "VR Studio Synth Engine",
                sourceWebsite = "VR ORGANISATION Built-in DSP",
                licenseType = "CC0 1.0 Universal (Public Domain)",
                licenseInfo = "Synthesized locally in-app; cleared for unrestricted commercial & gaming use.",
                attributionRequired = false,
                attributionText = "VR Studio Synth Engine — CC0 1.0 Public Domain",
                category = "BGM_MILLS_VIP",
                assignedChannel = "MILLS_VIP",
                sourceUrlOrUri = "builtin://mills_vip",
                isActive = true,
                isBuiltIn = true
            ),
            AudioTrackEntity(
                fileName = "Neon Cyber Drift (Built-in Loop)",
                artistOrCreator = "VR Studio Synth Engine",
                sourceWebsite = "VR ORGANISATION Built-in DSP",
                licenseType = "CC0 1.0 Universal (Public Domain)",
                licenseInfo = "Synthesized locally in-app; cleared for unrestricted commercial & gaming use.",
                attributionRequired = false,
                attributionText = "VR Studio Synth Engine — CC0 1.0 Public Domain",
                category = "BGM_ARCADE",
                assignedChannel = "ARCADE",
                sourceUrlOrUri = "builtin://arcade",
                isActive = true,
                isBuiltIn = true
            ),
            AudioTrackEntity(
                fileName = "VR Tactical Sound Pack (33 SFX)",
                artistOrCreator = "VR Studio Synth Engine",
                sourceWebsite = "VR ORGANISATION Built-in DSP",
                licenseType = "CC0 1.0 Universal (Public Domain)",
                licenseInfo = "33 crisp procedural SFX for Mills, Arcade, Wallet, VIP, and UI touch events.",
                attributionRequired = true,
                attributionText = "Sound Design by VR Studio Synth Engine (CC0 1.0) • Gaming Audio Standards Compliant",
                category = "SFX",
                assignedChannel = null,
                sourceUrlOrUri = "builtin://sfx_pack",
                isActive = true,
                isBuiltIn = true
            )
        )
    }
}
