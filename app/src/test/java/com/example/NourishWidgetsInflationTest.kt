package com.example

import android.content.Context
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import com.example.widget.WidgetBitmapRenderer
import com.example.widget.WidgetRingSpec
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NourishWidgetsInflationTest {

    @Test
    fun allLiveAndPreviewWidgetLayoutsInflateViaRemoteViews() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parent = FrameLayout(context)

        val layouts = listOf(
            "widget_live_daily_health" to R.layout.widget_live_daily_health,
            "widget_live_wellness" to R.layout.widget_live_wellness,
            "widget_live_fitness" to R.layout.widget_live_fitness,
            "widget_live_nutrition" to R.layout.widget_live_nutrition,
            "widget_preview_daily_health" to R.layout.widget_preview_daily_health,
            "widget_preview_wellness" to R.layout.widget_preview_wellness,
            "widget_preview_fitness" to R.layout.widget_preview_fitness,
            "widget_preview_nutrition" to R.layout.widget_preview_nutrition,
            "widget_initial_loading" to R.layout.widget_initial_loading,
            "widget_fallback_error" to R.layout.widget_fallback_error
        )

        val failures = mutableListOf<String>()
        layouts.forEach { (name, layoutId) ->
            try {
                val rv = RemoteViews(context.packageName, layoutId)
                val applied = rv.apply(context, parent)
                assertNotNull("Null view for $name", applied)
            } catch (t: Throwable) {
                failures.add("$name -> ${t::class.java.simpleName}: ${t.message} (cause: ${t.cause?.message})")
            }
        }
        assertTrue("RemoteViews inflation failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun allWidgetBitmapRenderersProduceCompactValidBitmaps() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val ring = WidgetBitmapRenderer.renderCircularRing(
            context = context,
            sizeDp = 72f,
            progress = 0.65f,
            accentColor = 0xFFD4A94F.toInt(),
            trackColor = 0x35D4A94F.toInt(),
            centerPrimary = "65%",
            centerSecondary = "kcal"
        )
        assertTrue(ring.width > 0 && ring.height > 0 && ring.byteCount < 250_000)

        val concentric = WidgetBitmapRenderer.renderConcentricRings(
            context = context,
            sizeDp = 76f,
            rings = listOf(
                WidgetRingSpec(0.5f, 0xFF34D399.toInt(), 0x3534D399.toInt()),
                WidgetRingSpec(0.3f, 0xFFD4A94F.toInt(), 0x35D4A94F.toInt()),
                WidgetRingSpec(0.8f, 0xFF38BDF8.toInt(), 0x3538BDF8.toInt())
            ),
            centerPrimary = "50%",
            centerSecondary = "goal"
        )
        assertTrue(concentric.width > 0 && concentric.height > 0 && concentric.byteCount < 250_000)

        val bottle = WidgetBitmapRenderer.renderHydrationBottle(
            context = context,
            widthDp = 56f,
            heightDp = 76f,
            progress = 0.4f,
            percent = 40
        )
        assertTrue(bottle.width > 0 && bottle.height > 0 && bottle.byteCount < 250_000)

        val macroBar = WidgetBitmapRenderer.renderMacroBar(
            context = context,
            widthDp = 140f,
            heightDp = 7f,
            proteinGrams = 40,
            carbsGrams = 60,
            fatGrams = 20,
            proteinColor = 0xFFA8BFA0.toInt(),
            carbsColor = 0xFF38BDF8.toInt(),
            fatColor = 0xFFD4A94F.toInt(),
            trackColor = 0xFF1A2D24.toInt()
        )
        assertTrue(macroBar.width > 0 && macroBar.height > 0 && macroBar.byteCount < 100_000)
    }
}
