package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.aistudio.sega32x.emulator.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val APPCHECK_META_PREFS = "retroemu_appcheck_meta"
private const val KEY_HAS_EXPLICIT_DEBUG_TOKEN = "has_explicit_intent_debug_token"

@Volatile
private var installedAppCheckMode: String? = null

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val metaPrefs = context.getSharedPreferences(APPCHECK_META_PREFS, Context.MODE_PRIVATE)

        if (BuildConfig.DEBUG && !debugToken.isNullOrEmpty()) {
            // Synchronous commit ensures DebugAppCheckProviderFactory reads the token immediately.
            debugPrefs.edit()
                .putString(DEBUG_SECRET_KEY, debugToken)
                .commit()
            metaPrefs.edit()
                .putBoolean(KEY_HAS_EXPLICIT_DEBUG_TOKEN, true)
                .commit()
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            installedAppCheckMode = "debug_intent"
            Log.d(TAG, "App Check debug secret configured from Intent; DebugAppCheckProviderFactory installed.")
            TelemetryLogger.log("APP_CHECK", "Firebase App Check configurado en modo Debug (token de entorno).")
            return
        }

        if (installedAppCheckMode != null) {
            return
        }

        val hasExplicitDebugToken = BuildConfig.DEBUG &&
            metaPrefs.getBoolean(KEY_HAS_EXPLICIT_DEBUG_TOKEN, false) &&
            !debugPrefs.getString(DEBUG_SECRET_KEY, null).isNullOrBlank()

        if (hasExplicitDebugToken) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            installedAppCheckMode = "debug_persisted"
            Log.d(TAG, "DebugAppCheckProviderFactory installed with persisted Intent token.")
            TelemetryLogger.log("APP_CHECK", "Firebase App Check configurado en modo Debug persistido.")
            return
        }

        // Physical devices running sideloaded APKs (including debug retroemu.apk) and release builds
        // do not receive a harness debug token; use the provisioned reCAPTCHA Enterprise site key.
        val resId = context.resources.getIdentifier(
            RECAPTCHA_SITE_KEY_RES,
            "string",
            context.packageName
        )
        val siteKey = if (resId != 0) context.getString(resId).trim() else ""
        if (siteKey.isNotBlank()) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
            )
            installedAppCheckMode = "recaptcha"
            Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            TelemetryLogger.log("APP_CHECK", "Firebase App Check configurado con reCAPTCHA Enterprise.")
        } else if (BuildConfig.DEBUG) {
            Log.w(TAG, "No debug token in Intent and no recaptcha_site_key; falling back to DebugAppCheckProviderFactory.")
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            installedAppCheckMode = "debug_fallback"
        } else {
            Log.e(TAG, "recaptcha_site_key string resource not found or blank.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        TelemetryLogger.logError("APP_CHECK", "Error inicializando Firebase App Check: ${e.message}", e)
    }
}
