package com.example.util

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp

data class FirebaseInitializationResult(
    val app: FirebaseApp?,
    val errorMessage: String?
)

object FirebaseInitializer {
    private const val TAG = "FirebaseInitializer"

    fun initialize(context: Context): FirebaseInitializationResult {
        return try {
            val app = FirebaseApp.getApps(context)
                .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
                ?: FirebaseApp.initializeApp(context)

            if (app == null) {
                Log.e(TAG, "Firebase options are missing; no default FirebaseApp was initialized.")
                FirebaseInitializationResult(
                    app = null,
                    errorMessage = "This APK is missing Firebase configuration for this app."
                )
            } else {
                FirebaseInitializationResult(app = app, errorMessage = null)
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Unable to initialize the default FirebaseApp.", exception)
            FirebaseInitializationResult(
                app = null,
                errorMessage = "Firebase could not be initialized for this APK."
            )
        }
    }
}
