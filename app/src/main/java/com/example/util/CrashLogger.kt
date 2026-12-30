package com.example.util

import android.util.Log

object CrashLogger {
    private const val TAG = "NourishCrash"

    @Volatile
    private var installed = false

    @Synchronized
    fun install() {
        if (installed) return

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e(TAG, "Uncaught exception on thread ${thread.name}", throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
        installed = true
    }
}
