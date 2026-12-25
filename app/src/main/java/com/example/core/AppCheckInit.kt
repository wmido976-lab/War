package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val firebaseApp = FirebaseApp.getInstance()
        val appCheck = FirebaseAppCheck.getInstance()

        if (BuildConfig.DEBUG) {
            val persistenceKey = firebaseApp.persistenceKey
            val debugPrefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val incomingToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()
            val storedToken = debugPrefs.getString(DEBUG_SECRET_KEY, null)
            var tokenChanged = false

            if (!incomingToken.isNullOrEmpty()) {
                if (incomingToken != storedToken) {
                    // Synchronous commit ensures the new secret is stored before DebugAppCheckProvider reads it.
                    debugPrefs.edit()
                        .putString(DEBUG_SECRET_KEY, incomingToken)
                        .commit()
                    // Clear any previously cached App Check JWT so the SDK exchanges the new secret immediately.
                    context.getSharedPreferences(
                        "$TOKEN_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    ).edit().clear().commit()
                    tokenChanged = true
                    Log.d(TAG, "App Check debug secret updated from Intent extra; token cache cleared.")
                } else {
                    Log.d(TAG, "App Check debug secret matches previously stored token.")
                }
            } else if (!storedToken.isNullOrEmpty()) {
                Log.d(TAG, "No debug token in Intent extra; reusing previously stored debug secret.")
            } else {
                Log.w(TAG, "No debug token in Intent extra or SharedPreferences; SDK will generate an unregistered token.")
            }

            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed for project ${firebaseApp.options.projectId}.")

            // Refresh asynchronously when a new token is delivered so invalid/unregistered secrets surface immediately in logcat.
            if (tokenChanged) {
                appCheck.getAppCheckToken(true)
                    .addOnSuccessListener {
                        Log.d(TAG, "App Check debug token exchange succeeded.")
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "App Check debug token exchange failed.", e)
                    }
            }
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    appCheck.installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
