package com.example

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserConfigExtensionsTest {

    private lateinit var context: Context
    private lateinit var tempUserFolder: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempUserFolder = File(context.cacheDir, "user_cfg_test_${System.nanoTime()}").apply {
            mkdirs()
        }
        UserConfigManager.activeUserConfigFolderUri = tempUserFolder.absolutePath
        RaTranslationManager.resetCacheForTests()
        File(context.filesDir, "ra_es_translations_v1.json").delete()
        File(context.filesDir, "ra_rom_badge_cache_v1.json").delete()
        BiosManager.getSystemDir(context).deleteRecursively()
        runBlocking {
            context.dataStore.edit { it.clear() }
        }
    }

    @After
    fun tearDown() {
        UserConfigManager.activeUserConfigFolderUri = null
        tempUserFolder.deleteRecursively()
        BiosManager.getSystemDir(context).deleteRecursively()
    }

    @Test
    fun `app settings and paths export and restore cleanly while keeping separation`() = runBlocking {
        context.dataStore.edit { prefs ->
            prefs[stringPreferencesKey("display_filter")] = "CRT_SCANLINES"
            prefs[intPreferencesKey("palette_id")] = 3
            prefs[floatPreferencesKey("controls_opacity")] = 0.65f
            prefs[booleanPreferencesKey("ra_hardcore_mode")] = true
            prefs[stringSetPreferencesKey("ignored_gamepad_devices")] = setOf("PadA", "PadB")
            prefs[stringPreferencesKey("roms_root_path")] = "file:///storage/emulated/0/Roms"
            prefs[stringPreferencesKey("secondary_roms_root_path")] = "file:///storage/sdcard/Roms2"
            prefs[stringPreferencesKey("last_global_saves_folder_uri")] = "file:///storage/emulated/0/Saves"
            // Dedicated secret key must NOT be exported in app_settings.json or paths_config.json
            prefs[stringPreferencesKey("ra_token")] = "secret_token_should_not_leak"
        }

        val (settingsOk, _) = UserConfigExtensions.exportAppSettings(context, tempUserFolder.absolutePath)
        val (pathsOk, _) = UserConfigExtensions.exportPathsConfig(context, tempUserFolder.absolutePath)
        assertTrue(settingsOk)
        assertTrue(pathsOk)

        val settingsFile = File(tempUserFolder, UserConfigManager.FILE_APP_SETTINGS)
        val pathsFile = File(tempUserFolder, UserConfigManager.FILE_PATHS_CONFIG)
        assertTrue(settingsFile.exists())
        assertTrue(pathsFile.exists())
        assertFalse("ra_token must not be exported into app_settings.json", settingsFile.readText().contains("secret_token_should_not_leak"))
        assertFalse("ra_token must not be exported into paths_config.json", pathsFile.readText().contains("secret_token_should_not_leak"))

        // Wipe local DataStore (simulating app uninstall/reinstall)
        context.dataStore.edit { it.clear() }

        val restoredSettings = UserConfigExtensions.importAppSettings(context, tempUserFolder.absolutePath)
        val restoredPaths = UserConfigExtensions.importPathsConfig(context, tempUserFolder.absolutePath)
        assertEquals(5, restoredSettings)
        assertEquals(3, restoredPaths)

        val restoredPrefs = context.dataStore.data.first()
        assertEquals("CRT_SCANLINES", restoredPrefs[stringPreferencesKey("display_filter")])
        assertEquals(3, restoredPrefs[intPreferencesKey("palette_id")])
        assertEquals(0.65f, restoredPrefs[floatPreferencesKey("controls_opacity")] ?: 0f, 0.001f)
        assertEquals(true, restoredPrefs[booleanPreferencesKey("ra_hardcore_mode")])
        assertEquals(setOf("PadA", "PadB"), restoredPrefs[stringSetPreferencesKey("ignored_gamepad_devices")])
        assertEquals("file:///storage/emulated/0/Roms", restoredPrefs[stringPreferencesKey("roms_root_path")])
        assertEquals("file:///storage/sdcard/Roms2", restoredPrefs[stringPreferencesKey("secondary_roms_root_path")])
        assertEquals("file:///storage/emulated/0/Saves", restoredPrefs[stringPreferencesKey("last_global_saves_folder_uri")])
    }

    @Test
    fun `recents export and import roundtrip works`() {
        val sampleRecents = """[{"uri":"file:///roms/sonic.md","fileName":"sonic.md","internalTitle":"Sonic","sizeBytes":524288,"isColor":true,"extension":"md","systemTag":"MD"}]"""
        val (ok, _) = UserConfigExtensions.exportRecents(context, tempUserFolder.absolutePath, sampleRecents)
        assertTrue(ok)
        val imported = UserConfigExtensions.importRecents(context, tempUserFolder.absolutePath)
        assertNotNull(imported)
        assertTrue(imported!!.contains("sonic.md"))
    }

    @Test
    fun `RA translation and ROM badge caches mirror to user folder and survive internal wipe`() {
        val item = RaGameAchievementItem(
            id = 777,
            title = "Speed Demon",
            description = "Beat stage 1 in under 30 seconds.",
            points = 15,
            unlocked = false,
            unlockedHardcore = false
        )
        val json = """{"translations":[{"id":777,"titleEs":"Demonio de Velocidad","descriptionEs":"Supera la fase 1 en menos de 30 segundos."}]}"""
        assertEquals(1, RaTranslationManager.parseAndStoreBatch(context, listOf(item), json))

        val romKey = "genesis|sonic.md|524288"
        val badgeEntry = RaRomBadgeSummary(
            romKey = romKey,
            systemTag = "MD",
            hash = "abc123md5",
            matchStatus = RaGameMatchStatus.ACTIVE,
            raGameId = 42,
            raGameTitle = "Sonic the Hedgehog",
            unlockedCount = 5,
            totalCount = 25,
            earnedPoints = 40,
            totalPoints = 200,
            isLoggedIn = true,
            updatedAtMs = 1_700_000_000_000L
        )
        RaRomCacheManager.saveAll(context, mapOf(romKey to badgeEntry))

        assertTrue(File(tempUserFolder, UserConfigManager.FILE_RA_TRANSLATIONS).exists())
        assertTrue(File(tempUserFolder, UserConfigManager.FILE_RA_BADGE_CACHE).exists())

        // Wipe internal filesDir caches (simulating reinstall)
        RaTranslationManager.resetCacheForTests()
        File(context.filesDir, "ra_es_translations_v1.json").delete()
        File(context.filesDir, "ra_rom_badge_cache_v1.json").delete()

        val (txCount, badges) = UserConfigExtensions.importRaCaches(context, tempUserFolder.absolutePath)
        assertEquals(1, txCount)
        assertEquals(1, badges.size)
        assertEquals(25, badges[romKey]?.totalCount)

        val applied = RaTranslationManager.applyCachedTranslations(context, listOf(item))
        assertEquals("Demonio de Velocidad", applied.first().titleEs)
    }

    @Test
    fun `BIOS folder syncs bidirectionally including nested subdirectories`() {
        val internalSysDir = BiosManager.getSystemDir(context)
        File(internalSysDir, "scph5501.bin").writeBytes(ByteArray(256) { it.toByte() })
        val dcDir = File(internalSysDir, "dc").apply { mkdirs() }
        File(dcDir, "dc_boot.bin").writeBytes(ByteArray(512) { (it * 3).toByte() })

        val (exportOk, _) = UserConfigExtensions.exportBiosFolder(context, tempUserFolder.absolutePath)
        assertTrue(exportOk)

        val userBiosDir = File(tempUserFolder, UserConfigManager.DIR_BIOS)
        assertTrue(File(userBiosDir, "scph5501.bin").exists())
        assertTrue(File(userBiosDir, "dc/dc_boot.bin").exists())

        // Wipe internal BIOS directory (simulating reinstall)
        internalSysDir.deleteRecursively()
        assertFalse(File(internalSysDir, "scph5501.bin").exists())

        val importSummary = UserConfigExtensions.importBiosFolder(context, tempUserFolder.absolutePath)
        assertEquals(2, importSummary.copiedFiles)
        assertEquals(2, importSummary.totalFiles)
        assertEquals(256L, File(internalSysDir, "scph5501.bin").length())
        assertEquals(512L, File(internalSysDir, "dc/dc_boot.bin").length())

        // Running import again skips identical files
        val secondImport = UserConfigExtensions.importBiosFolder(context, tempUserFolder.absolutePath)
        assertEquals(0, secondImport.copiedFiles)
        assertEquals(2, secondImport.skippedFiles)

        val status = UserConfigManager.getStatus(context, tempUserFolder.absolutePath)
        assertTrue(status.biosFolder.exists)
        assertTrue(status.biosFolder.detailSummary.contains("2 archivos BIOS"))
    }
}
