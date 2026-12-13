package com.belaku

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.util.Calendar
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AppPrediction(val packageName: String, val launchCount: Int)

private var cachedPredictions: ArrayList<AppPrediction> = arrayListOf()
private var lastPredictionTimestamp: Long = 0L
private var lastTimeBucket: Int = -1
private const val CACHE_VALIDITY_MS = 15 * 60 * 1000L // 15 minutes

private val iconCache = object : LruCache<String, Bitmap>(20) {}

fun getCachedAppIcon(context: Context, packageName: String): Bitmap? {
    iconCache.get(packageName)?.let {
        if (!it.isRecycled) return it
    }
    return try {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        val bitmap = drawable.toBitmap(96, 96, Bitmap.Config.ARGB_8888)
        iconCache.put(packageName, bitmap)
        bitmap
    } catch (_: Exception) {
        null
    }
}

fun getPredictedAppsForCurrentTimeWindow(
    context: Context,
    forceRefresh: Boolean = false
): ArrayList<AppPrediction> {
    val currentTime = System.currentTimeMillis()
    val currentCal = Calendar.getInstance()
    val currentMinutesOfDay = (currentCal.get(Calendar.HOUR_OF_DAY) * 60) + currentCal.get(Calendar.MINUTE)
    val currentBucket = currentMinutesOfDay / 15 // 15-minute slot index (0..95)

    if (!forceRefresh && cachedPredictions.isNotEmpty() &&
        (currentTime - lastPredictionTimestamp < CACHE_VALIDITY_MS) &&
        (lastTimeBucket == currentBucket)
    ) {
        return cachedPredictions
    }

    val prefs = context.applicationContext.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
    val lastTs = prefs.getLong("predicted_apps_timestamp", 0L)
    val savedBucket = prefs.getInt("predicted_apps_bucket", -1)

    if (!forceRefresh && cachedPredictions.isEmpty() &&
        (currentTime - lastTs < CACHE_VALIDITY_MS) &&
        (savedBucket == currentBucket)
    ) {
        val json = prefs.getString("predicted_apps_json", "")
        if (!json.isNullOrEmpty()) {
            try {
                val type = object : TypeToken<ArrayList<AppPrediction>>() {}.type
                val parsed: ArrayList<AppPrediction>? = Gson().fromJson(json, type)
                if (parsed != null && parsed.isNotEmpty()) {
                    cachedPredictions = ArrayList(parsed)
                    lastPredictionTimestamp = lastTs
                    lastTimeBucket = savedBucket
                    return cachedPredictions
                }
            } catch (_: Exception) {}
        }
    }

    val results = computePredictedApps(context)
    cachedPredictions = results
    lastPredictionTimestamp = currentTime
    lastTimeBucket = currentBucket

    try {
        prefs.edit().apply {
            putLong("predicted_apps_timestamp", currentTime)
            putInt("predicted_apps_bucket", currentBucket)
            putString("predicted_apps_json", Gson().toJson(results))
            apply()
        }
    } catch (_: Exception) {}

    return results
}

private fun computePredictedApps(context: Context): ArrayList<AppPrediction> {
    val resultsList = mutableListOf<AppPrediction>()
    val addedPackages = mutableSetOf<String>()

    val launcherPackages = getLauncherPackages(context)
    fun isValidApp(pkg: String?): Boolean {
        return pkg != null &&
                pkg != context.packageName &&
                !launcherPackages.contains(pkg) &&
                !isDefaultApp(pkg) &&
                isAppLaunchable(context, pkg) &&
                isAppInstalled(context, pkg)
    }

    val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    if (usageStatsManager != null) {
        val currentCalendar = Calendar.getInstance()
        val currentMinutesOfDay = (currentCalendar.get(Calendar.HOUR_OF_DAY) * 60) + currentCalendar.get(Calendar.MINUTE)

        val windowStartMinutes = currentMinutesOfDay - 15
        val windowEndMinutes = currentMinutesOfDay + 15

        val timeWindowCounts = mutableMapOf<String, Int>()
        val overallCounts = mutableMapOf<String, Int>()

        val endTime = System.currentTimeMillis()
        val startTime = endTime - (7 * 24 * 60 * 60 * 1000L)

        try {
            val events = usageStatsManager.queryEvents(startTime, endTime)
            val event = UsageEvents.Event()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)

                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    val pkg = event.packageName
                    if (isValidApp(pkg)) {
                        overallCounts[pkg!!] = (overallCounts[pkg] ?: 0) + 1

                        val eventCalendar = Calendar.getInstance().apply { timeInMillis = event.timeStamp }
                        val eventMinutesOfDay = (eventCalendar.get(Calendar.HOUR_OF_DAY) * 60) + eventCalendar.get(Calendar.MINUTE)

                        val matchesWindow = if (windowStartMinutes >= 0 && windowEndMinutes <= 1440) {
                            eventMinutesOfDay in windowStartMinutes..windowEndMinutes
                        } else {
                            val normalizedStart = (windowStartMinutes + 1440) % 1440
                            val normalizedEnd = (windowEndMinutes + 1440) % 1440
                            eventMinutesOfDay >= normalizedStart || eventMinutesOfDay <= normalizedEnd
                        }

                        if (matchesWindow) {
                            timeWindowCounts[pkg] = (timeWindowCounts[pkg] ?: 0) + 1
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        // Stage 1: Add top apps for current time window
        timeWindowCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .forEach {
                resultsList.add(AppPrediction(it.key, it.value))
                addedPackages.add(it.key)
            }

        // Stage 2: Fill remaining slots up to 5 with overall most frequently used apps
        if (resultsList.size < 5) {
            overallCounts.entries
                .sortedByDescending { it.value }
                .forEach {
                    if (resultsList.size < 5 && !addedPackages.contains(it.key)) {
                        resultsList.add(AppPrediction(it.key, it.value))
                        addedPackages.add(it.key)
                    }
                }
        }
    }

    // Stage 3: If still fewer than 5 apps, fill with installed launchable 3rd party apps
    if (resultsList.size < 5) {
        val installedApps = getFallbackInstalledApps(context, launcherPackages, addedPackages)
        for (pkg in installedApps) {
            if (resultsList.size >= 5) break
            resultsList.add(AppPrediction(pkg, 1))
            addedPackages.add(pkg)
        }
    }

    return ArrayList(resultsList)
}

private fun getFallbackInstalledApps(
    context: Context,
    launcherPackages: Set<String>,
    alreadyAdded: Set<String>
): List<String> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
    }

    val list = mutableListOf<String>()
    for (ri in resolveInfos) {
        val pkg = ri.activityInfo?.packageName ?: continue
        if (pkg != context.packageName &&
            !launcherPackages.contains(pkg) &&
            !isDefaultApp(pkg) &&
            !alreadyAdded.contains(pkg)
        ) {
            list.add(pkg)
        }
    }
    return list
}

/**
 * Filters out common default system apps that are usually excluded from suggestions.
 */
private fun isDefaultApp(packageName: String): Boolean {
    val defaultPackages = setOf(
        "com.android.settings",            // Settings
        "com.android.vending",             // Play Store
        "com.android.chrome",              // Chrome
        "com.android.dialer",              // Phone (AOSP)
        "com.google.android.dialer",       // Phone (Google)
        "com.android.contacts",            // Contacts (AOSP)
        "com.google.android.contacts",     // Contacts (Google)
        "com.google.android.apps.messaging", // Messages (Google)
        "com.android.mms",                  // Messages (AOSP)
        "com.android.phone",               // Phone process
        "com.google.android.googlequicksearchbox", // Google Search
        "com.android.camera",               // Camera (General)
        "com.google.android.GoogleCamera"   // Google Camera
    )
    return defaultPackages.contains(packageName)
}

private fun isAppLaunchable(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getLaunchIntentForPackage(packageName) != null
    } catch (_: Exception) {
        false
    }
}

private fun isAppInstalled(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}

fun getLauncherPackages(context: Context): Set<String> {
    val pm = context.packageManager
    val launcherPackages = mutableSetOf<String>()

    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
    }

    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    }

    for (resolveInfo in resolveInfos) {
        resolveInfo.activityInfo?.packageName?.let {
            launcherPackages.add(it)
        }
    }

    return launcherPackages
}
