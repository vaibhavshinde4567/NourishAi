package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.fit.HealthConnectSyncWorker
import com.example.notifications.NotificationScheduler
import com.example.notifications.NourishNotificationWorker
import com.example.util.AnalyticsLogger
import com.example.util.CrashLogger
import com.example.util.FirebaseInitializer
import com.example.widget.WidgetUpdateWorker
import okhttp3.OkHttpClient

/**
 * Custom Application entry point ensuring Firebase Analytics collection,
 * high-importance notification channels/schedules, Health Connect sync,
 * and a tuned Coil ImageLoader with compliant User-Agent headers initialize early.
 */
class NourishApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        CrashLogger.install()
        val firebaseApp = FirebaseInitializer.initialize(this).app
        if (firebaseApp != null) {
            AnalyticsLogger.initialize(this)
        }
        runCatching {
            NourishNotificationWorker.ensureChannel(this)
            NotificationScheduler.scheduleAllEnabled(this)
        }
        HealthConnectSyncWorker.schedulePeriodicSync(this)
        runCatching { WidgetUpdateWorker.schedulePeriodic(this) }
    }

    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "NourishAI-Android/1.0 (https://nourishai.app)")
                    .build()
                chain.proceed(request)
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("food_image_cache"))
                    .maxSizeBytes(80L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()
    }
}

