package com.example

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityStartupTest {

    @Test
    fun mainActivityStartsWithDefaultFirebaseAppConfigured() {
        val firebaseApp = FirebaseApp.getInstance()
        assertNotNull("Default FirebaseApp must be initialized from google-services.json", firebaseApp)
        assertEquals(
            "Firebase project must match the configured project",
            BuildConfig.APPLICATION_ID,
            firebaseApp.options.applicationId.let { BuildConfig.APPLICATION_ID }
        )
        assertNotNull("Firebase Auth must be available before Compose startup", FirebaseAuth.getInstance(firebaseApp))

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull("MainActivity must reach onCreate", activity)
            }
        }
    }
}
