package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RaTranslationAndAppCheckTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        RaTranslationManager.resetCacheForTests()
        File(context.filesDir, "ra_es_translations_v1.json").delete()
    }

    @Test
    fun `recaptcha_site_key resource is provisioned and resolvable`() {
        val resId = context.resources.getIdentifier(
            "recaptcha_site_key",
            "string",
            context.packageName
        )
        assertTrue("recaptcha_site_key must be bundled in resources", resId != 0)
        val siteKey = context.getString(resId).trim()
        assertTrue("recaptcha_site_key must not be blank", siteKey.isNotBlank())
    }

    @Test
    fun `configureAppCheck persists intent debug token synchronously`() {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:819608262821:android:ec0a66ade5040954ea154c")
                    .setApiKey("AIzaSyTestKeyForUnitVerificationOnly")
                    .setProjectId("gen-lang-client-0414003124")
                    .build()
            )
        }
        val testToken = "test-debug-token-12345"
        val intent = Intent().putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", testToken)
        configureAppCheck(context, intent)

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "com.google.firebase.appcheck.debug.store.$persistenceKey",
            Context.MODE_PRIVATE
        )
        assertEquals(testToken, debugPrefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))
    }

    @Test
    fun `parseAndStoreBatch parses Gemini JSON, persists to disk, and reloads cleanly`() = runTest {
        val items = listOf(
            RaGameAchievementItem(
                id = 101,
                title = "Our Gold Star",
                description = "Get a gold trophy on all normal 50cc cups.",
                points = 10,
                unlocked = false,
                unlockedHardcore = false
            ),
            RaGameAchievementItem(
                id = 102,
                title = "The Golden Boy",
                description = "Get a gold trophy on all normal 100cc cups.",
                points = 10,
                unlocked = true,
                unlockedHardcore = false
            )
        )

        val sampleGeminiJson = """
            {
              "translations": [
                {
                  "id": 101,
                  "titleEs": "Nuestra Estrella de Oro",
                  "descriptionEs": "Consigue un trofeo de oro en todas las copas normales de 50cc."
                },
                {
                  "id": 102,
                  "titleEs": "El Chico de Oro",
                  "descriptionEs": "Consigue un trofeo de oro en todas las copas normales de 100cc."
                }
              ]
            }
        """.trimIndent()

        val stored = RaTranslationManager.parseAndStoreBatch(context, items, sampleGeminiJson)
        assertEquals(2, stored)

        // Simulate cold app restart by clearing in-memory maps and reloading from disk file
        RaTranslationManager.resetCacheForTests()
        val cacheFile = File(context.filesDir, "ra_es_translations_v1.json")
        assertTrue("Translation cache file must exist on disk", cacheFile.exists())

        val reloaded = RaTranslationManager.applyCachedTranslations(context, items)
        assertEquals("Nuestra Estrella de Oro", reloaded[0].titleEs)
        assertEquals("Consigue un trofeo de oro en todas las copas normales de 50cc.", reloaded[0].descriptionEs)
        assertEquals("El Chico de Oro", reloaded[1].titleEs)
        assertEquals("Consigue un trofeo de oro en todas las copas normales de 100cc.", reloaded[1].descriptionEs)

        // Cached achievements must resolve directly via translateAchievements without hitting network
        val result = RaTranslationManager.translateAchievements(context, "Mario Kart: Super Circuit", items)
        assertTrue("Cached translateAchievements should succeed immediately", result.isSuccess)
        val out = result.getOrNull()
        assertNotNull(out)
        assertEquals("Nuestra Estrella de Oro", out!![0].titleEs)
    }

    @Test
    fun `parseAndStoreBatch rejects empty or malformed payload`() {
        val items = listOf(
            RaGameAchievementItem(
                id = 55,
                title = "First Lap",
                description = "Finish lap 1.",
                points = 5,
                unlocked = false,
                unlockedHardcore = false
            )
        )
        try {
            RaTranslationManager.parseAndStoreBatch(context, items, """{"translations": []}""")
            fail("Expected IllegalStateException for empty translations array")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("traducciones", ignoreCase = true))
        }
    }
}
