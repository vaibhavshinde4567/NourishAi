package com.example

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityStartupTest {

    @Test
    fun mainActivityStartsWithDefaultFirebaseAppConfigured() {
        val firebaseApp = FirebaseApp.getInstance()
        assertNotNull("Default FirebaseApp must be initialized from google-services.json", firebaseApp)
        assertEquals(
            "Firebase configuration must be packaged for the installed application ID",
            BuildConfig.APPLICATION_ID,
            InstrumentationRegistry.getInstrumentation().targetContext.packageName
        )
        assertTrue(
            "Firebase Android App ID must be generated from the supplied configuration",
            firebaseApp.options.applicationId.startsWith("1:")
        )
        val googleAppIdResource = InstrumentationRegistry.getInstrumentation().targetContext
            .resources.getIdentifier("google_app_id", "string", BuildConfig.APPLICATION_ID)
        assertTrue("google-services.json must generate google_app_id", googleAppIdResource != 0)
        assertEquals(
            "Firebase runtime options must match the generated APK resource",
            firebaseApp.options.applicationId,
            InstrumentationRegistry.getInstrumentation().targetContext.getString(googleAppIdResource)
        )
        val projectIdResource = InstrumentationRegistry.getInstrumentation().targetContext
            .resources.getIdentifier("project_id", "string", BuildConfig.APPLICATION_ID)
        assertTrue("google-services.json must generate project_id", projectIdResource != 0)
        assertEquals(
            "Firebase runtime project must match the generated APK resource",
            firebaseApp.options.projectId,
            InstrumentationRegistry.getInstrumentation().targetContext.getString(projectIdResource)
        )
        assertNotNull(
            "Firebase Auth must be available before Compose startup",
            FirebaseAuth.getInstance(firebaseApp)
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull("MainActivity must reach onCreate", activity)
            }
        }
    }
}
