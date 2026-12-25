package com.belaku.homey

import android.annotation.SuppressLint
import android.app.Activity
import android.app.WallpaperManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.icu.util.Calendar
import android.location.Address
import android.net.ConnectivityManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.Html
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.RemoteViews
import androidx.annotation.NonNull
import androidx.core.graphics.drawable.toBitmap
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.belaku.homey.Constants.Companion.stepsToday
import com.belaku.homey.MainActivity.Companion.beginCal
import com.belaku.homey.MainActivity.Companion.cDate
import com.belaku.homey.MainActivity.Companion.cMonth
import com.belaku.homey.MainActivity.Companion.cYear
import com.belaku.homey.MainActivity.Companion.delayUnit
import com.belaku.homey.MainActivity.Companion.endCal
import com.belaku.homey.MainActivity.Companion.fabMain
import com.belaku.homey.MainActivity.Companion.makeToast
import com.belaku.homey.MainActivity.Companion.pD
import com.belaku.homey.MainActivity.Companion.queryType
import com.belaku.homey.MainActivity.Companion.randomWallIndex
import com.belaku.homey.MainActivity.Companion.rlStatus
import com.belaku.homey.MainActivity.Companion.txStatus
import com.belaku.homey.MainActivity.Companion.updateTime
import com.belaku.homey.MainActivity.Companion.wallDelay
import com.belaku.homey.NewAppWidget.Companion.appWidM
import com.belaku.homey.NewAppWidget.Companion.hashSetAppUsage
import com.belaku.homey.NewAppWidget.Companion.dU
import com.belaku.homey.NewAppWidget.Companion.dayOfTheWeek
import com.belaku.homey.NewAppWidget.Companion.greeting
import com.belaku.homey.NewAppWidget.Companion.newAppWidget
import com.belaku.homey.NewAppWidget.Companion.noRewards
import com.belaku.homey.NewAppWidget.Companion.qT
import com.belaku.homey.NewAppWidget.Companion.remoteViews
import com.belaku.homey.NewAppWidget.Companion.uT
import com.belaku.homey.NewAppWidget.Companion.wD
import com.belaku.homey.StepsService.Companion.choosenApps
import com.belaku.homey.StepsService.Companion.totalUsage
import com.google.gson.Gson
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URL
import java.time.LocalDate
import java.util.Collections
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds


class SetWallWorker(context: Context?, workerParams: WorkerParameters?) :
    Worker(context!!, workerParams!!) {

    private lateinit var wallWorkerContext: Context

    lateinit var widgetContext: Context
    private var isNetConnected: Boolean = false

      
    @NonNull
    override fun doWork(): Result {

        Log.d(TAG, "doWork!")
        wallWorkerContext = applicationContext
        widgetContext = applicationContext
        sharedPreferences = wallWorkerContext.getSharedPreferences("UserPreferences", MODE_PRIVATE)
        sharedPreferencesEditor = sharedPreferences.edit()

        val wallSet = sharedPreferences.getStringSet("walls", null)
        if (wallSet == null || wallSet.isEmpty()) {
            return Result.failure()
        }
        urls = ArrayList(wallSet)
        urls.sort()

        wm = WallpaperManager.getInstance(wallWorkerContext)

        val connectivityManager = wallWorkerContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connectivityManager.activeNetworkInfo
        isNetConnected = activeNetwork?.isConnectedOrConnecting == true

        if(isNetConnected)
            setWall(true, wallWorkerContext, showProgress = false)
        else
            greeting(widgetContext)

        return Result.success()
    }



    companion object {

        var hour: Int = 0
        var screenWidth: Int = 0
        var screenHeight: Int = 0

        lateinit var pinNote: String
        fun isPinNoteInitialized(): Boolean {
            return this::pinNote.isInitialized
        }

        fun ismActInitialized(): Boolean {
            return this::mAct.isInitialized
        }

        lateinit var rActOpenedFirst: String
        lateinit var mAct: Activity
        var dayIndex: Int = -1
        var dayChange: Boolean = false
        lateinit var sharedPreferences: SharedPreferences
        lateinit var sharedPreferencesEditor: SharedPreferences.Editor

        var boolWallSet: Boolean = false
        lateinit var cAddrs: List<Address>
        lateinit var wallBitmap: Bitmap
        lateinit var scaledBitmap: Bitmap

        // appUsageStats() queries UsageStatsManager for a week of data and decodes every app's
        // icon via PackageManager - expensive work that used to re-run on every single widget
        // tap (NewAppWidget.setUI() calls it unconditionally on every onReceive()). Throttling
        // it here lets callers skip the query when it was refreshed recently.
        var lastAppUsageStatsQueryTimeMs: Long = 0L

        fun recycleBitmap(bitmap: Bitmap?) {
            if (bitmap != null && !bitmap.isRecycled) {
                bitmap.recycle()
            }
        }

        fun createCenterCropBitmap(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
            val sourceWidth = source.width
            val sourceHeight = source.height
            if (sourceWidth <= 0 || sourceHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) {
                return source
            }

            val scaleX = targetWidth.toFloat() / sourceWidth
            val scaleY = targetHeight.toFloat() / sourceHeight
            val scale = maxOf(scaleX, scaleY)

            val scaledWidth = (sourceWidth * scale).toInt()
            val scaledHeight = (sourceHeight * scale).toInt()

            val scaledBitmap = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)

            val x = (scaledWidth - targetWidth) / 2
            val y = (scaledHeight - targetHeight) / 2

            val croppedBitmap = Bitmap.createBitmap(
                scaledBitmap,
                x.coerceIn(0, scaledWidth - targetWidth),
                y.coerceIn(0, scaledHeight - targetHeight),
                targetWidth,
                targetHeight
            )
            if (scaledBitmap != croppedBitmap && scaledBitmap != source && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
            return croppedBitmap
        }

        fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
            val (height: Int, width: Int) = options.outHeight to options.outWidth
            var inSampleSize = 1

            if (height > reqHeight || width > reqWidth) {
                val halfHeight: Int = height / 2
                val halfWidth: Int = width / 2
                while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            return inSampleSize
        }

        fun isSharedPreferencesInitialized(): Boolean {
            return this::sharedPreferences.isInitialized
        }

        fun isWallBitmapInitialized(context: Context): Boolean {
            if (this::wallBitmap.isInitialized && !wallBitmap.isRecycled) return true
            val loaded = loadWallBitmap(context)
            if (loaded != null) {
                if (::wallBitmap.isInitialized) recycleBitmap(wallBitmap)
                wallBitmap = loaded
                if (::scaledBitmap.isInitialized && scaledBitmap != wallBitmap) recycleBitmap(scaledBitmap)
                scaledBitmap = loaded
                return true
            }
            return false
        }

        fun ensureDimensions(context: Context) {
            var w = 0
            var h = 0
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                if (wm != null) {
                    val windowMetrics = wm.currentWindowMetrics
                    val bounds = windowMetrics.bounds
                    if (bounds.width() > 0 && bounds.height() > 0) {
                        w = bounds.width()
                        h = bounds.height()
                    }
                }
            } catch (_: Exception) {}

            if (w <= 0 || h <= 0) {
                val metrics = context.resources.displayMetrics
                w = metrics.widthPixels
                h = metrics.heightPixels
            }
            if (w <= 0) w = 1080
            if (h <= 0) h = 1920

            val orientation = context.resources.configuration.orientation
            if (orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT) {
                screenWidth = minOf(w, h)
                screenHeight = maxOf(w, h)
            } else if (orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                screenWidth = maxOf(w, h)
                screenHeight = minOf(w, h)
            } else {
                screenWidth = w
                screenHeight = h
            }
        }

        var boolNewLap: Boolean = false

        val TAG: String = "SetWallWorkerLOG7"
        var wallDesc: String = ""
        var wallDescs: ArrayList<String> = ArrayList()
        var urls: ArrayList<String> = ArrayList()
        lateinit var wm: WallpaperManager


          
        @SuppressLint("SetTextI18n")
        fun setWall(b: Boolean, wallWorkerContext: Context, showProgress: Boolean = false) {

            if (!isSharedPreferencesInitialized()) {
                sharedPreferences = wallWorkerContext.getSharedPreferences("UserPreferences", MODE_PRIVATE)
                sharedPreferencesEditor = sharedPreferences.edit()
            }

            if (showProgress) {
                NewAppWidget.ensureCompanionInitialized(wallWorkerContext)
                remoteViews?.setViewVisibility(R.id.imgbtn_set, View.INVISIBLE)
                remoteViews?.setViewVisibility(R.id.progressBar_cyclic_wallchange, View.VISIBLE)

                newAppWidget = ComponentName(wallWorkerContext, NewAppWidget::class.java)
                appWidM = AppWidgetManager.getInstance(wallWorkerContext)
                appWidM.updateAppWidget(newAppWidget, remoteViews)
            }

            wm = WallpaperManager.getInstance(wallWorkerContext)
            wm.setWallpaperOffsetSteps(1F, 1F)

            ensureDimensions(wallWorkerContext)

            val sysMinW = try { wm.desiredMinimumWidth } catch (_: Exception) { 0 }
            val sysMinH = try { wm.desiredMinimumHeight } catch (_: Exception) { 0 }

            val targetWidth = if (sysMinW > 0 && sysMinW <= screenWidth * 2) sysMinW else screenWidth
            val targetHeight = if (sysMinH > 0 && sysMinH <= screenHeight * 2) sysMinH else screenHeight

            greeting(wallWorkerContext)

            try {
                wm.suggestDesiredDimensions(targetWidth, targetHeight)
            } catch (ex: Exception) {
                Log.e(TAG, "Error suggesting dimensions", ex)
            }

            try {

                val wallSet = sharedPreferences.getStringSet("walls", null)
                val descSet = sharedPreferences.getStringSet("wallDescs", null)
                
                if (wallSet != null) {
                    urls = ArrayList(wallSet)
                    urls.sort()
                }
                
                if (descSet != null) {
                    wallDescs = ArrayList(descSet)
                    wallDescs.sort()
                }


                var downloadSuccess = false

                if (urls.isNotEmpty()) {
                    randomWallIndex = Random.Default.nextInt(urls.size)
                    if (randomWallIndex < wallDescs.size) {
                        wallDesc = wallDescs.get(randomWallIndex)
                    }
                    val rawUrl = urls[randomWallIndex]
                    val wallUrl = if (rawUrl.contains(" + ")) rawUrl.substringAfter(" + ").trim() else rawUrl.trim()
                    Log.d("settingWD", wallUrl)

                    val cacheFile = File(wallWorkerContext.cacheDir, "wall_${wallUrl.hashCode()}.jpg")
                    var decodeSuccess = false

                    // 1. Try loading from local cache first for efficiency (0 network delay)
                    if (cacheFile.exists() && cacheFile.length() > 0) {
                        try {
                            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(cacheFile.absolutePath, options)
                            if (options.outWidth > 0 && options.outHeight > 0) {
                                options.inSampleSize = calculateInSampleSize(options, targetWidth, targetHeight)
                                options.inJustDecodeBounds = false
                                options.inPreferredConfig = Bitmap.Config.ARGB_8888
                                val cachedBmp = BitmapFactory.decodeFile(cacheFile.absolutePath, options)
                                if (cachedBmp != null && cachedBmp.width > 0 && cachedBmp.height > 0) {
                                    if (::wallBitmap.isInitialized) recycleBitmap(wallBitmap)
                                    wallBitmap = cachedBmp
                                    val newScaledBitmap = createCenterCropBitmap(wallBitmap, targetWidth, targetHeight)
                                    if (::scaledBitmap.isInitialized && scaledBitmap != newScaledBitmap && scaledBitmap != wallBitmap) {
                                        recycleBitmap(scaledBitmap)
                                    }
                                    scaledBitmap = newScaledBitmap
                                    saveBitmapToInternalStorage(wallWorkerContext, scaledBitmap)
                                    DiffuseWallpaperHelper.processAndSaveDiffuseWallpaper(wallWorkerContext, scaledBitmap)
                                    decodeSuccess = true
                                    Log.d(TAG, "Successfully loaded wallpaper from local cache")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error loading cached wallpaper, will download", e)
                        }
                    }

                    // 2. If not cached, download over network with timeout
                    if (!decodeSuccess) {
                        val tempFile = File(wallWorkerContext.cacheDir, "temp_wall_${System.currentTimeMillis()}")
                        try {
                            val urlObj = URL(wallUrl)
                            val connection = (urlObj.openConnection() as java.net.HttpURLConnection).apply {
                                connectTimeout = 10000
                                readTimeout = 10000
                                connect()
                            }

                            if (connection.responseCode == java.net.HttpURLConnection.HTTP_OK) {
                                val contentLength = connection.contentLength
                                connection.inputStream.use { input ->
                                    tempFile.outputStream().use { output ->
                                        input.copyTo(output)
                                    }
                                }
                                if (contentLength > 0 && tempFile.length() < contentLength) {
                                    throw java.io.IOException("Incomplete download: received ${tempFile.length()} of $contentLength bytes")
                                }

                                // Save to cache file for future fast loading
                                tempFile.copyTo(cacheFile, overwrite = true)

                                val options = BitmapFactory.Options().apply {
                                    inJustDecodeBounds = true
                                }
                                BitmapFactory.decodeFile(cacheFile.absolutePath, options)
                                if (options.outWidth <= 0 || options.outHeight <= 0) {
                                    throw java.io.IOException("Invalid image bounds decoded")
                                }

                                options.inSampleSize = calculateInSampleSize(options, targetWidth, targetHeight)
                                options.inJustDecodeBounds = false
                                options.inPreferredConfig = Bitmap.Config.ARGB_8888
                                
                                val newWallBitmap = BitmapFactory.decodeFile(cacheFile.absolutePath, options)
                                if (newWallBitmap != null && newWallBitmap.width > 0 && newWallBitmap.height > 0) {
                                    if (::wallBitmap.isInitialized) recycleBitmap(wallBitmap)
                                    wallBitmap = newWallBitmap

                                    val newScaledBitmap = createCenterCropBitmap(wallBitmap, targetWidth, targetHeight)
                                    if (::scaledBitmap.isInitialized && scaledBitmap != newScaledBitmap && scaledBitmap != wallBitmap) {
                                        recycleBitmap(scaledBitmap)
                                    }
                                    scaledBitmap = newScaledBitmap
                                    
                                    saveBitmapToInternalStorage(wallWorkerContext, scaledBitmap)
                                    DiffuseWallpaperHelper.processAndSaveDiffuseWallpaper(wallWorkerContext, scaledBitmap)
                                    decodeSuccess = true
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error downloading wallpaper", e)
                        } finally {
                            if (tempFile.exists()) tempFile.delete()
                        }
                    }

                    downloadSuccess = decodeSuccess
                }

                if (!downloadSuccess) {
                    val loadedBitmap = loadWallBitmap(wallWorkerContext)
                    if (loadedBitmap != null) {
                        if (::wallBitmap.isInitialized) recycleBitmap(wallBitmap)
                        wallBitmap = loadedBitmap
                        val newScaledBitmap = createCenterCropBitmap(wallBitmap, targetWidth, targetHeight)
                        if (::scaledBitmap.isInitialized && scaledBitmap != newScaledBitmap && scaledBitmap != wallBitmap) {
                            recycleBitmap(scaledBitmap)
                        }
                        scaledBitmap = newScaledBitmap
                        downloadSuccess = true
                        Log.d(TAG, "Loaded wallpaper from internal storage fallback")
                    } else {
                        val defaultBitmap = android.graphics.Bitmap.createBitmap(targetWidth, targetHeight, android.graphics.Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(defaultBitmap)
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            shader = android.graphics.LinearGradient(
                                0f, 0f, 0f, targetHeight.toFloat(),
                                intArrayOf(0xFF1a2a6c.toInt(), 0xFFb21f1f.toInt(), 0xFFfdbb2d.toInt()),
                                null, android.graphics.Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat(), paint)
                        if (::wallBitmap.isInitialized) recycleBitmap(wallBitmap)
                        wallBitmap = defaultBitmap
                        if (::scaledBitmap.isInitialized && scaledBitmap != defaultBitmap) {
                            recycleBitmap(scaledBitmap)
                        }
                        scaledBitmap = defaultBitmap
                        saveBitmapToInternalStorage(wallWorkerContext, scaledBitmap)
                        downloadSuccess = true
                        Log.d(TAG, "Created default gradient wallpaper fallback")
                    }
                }

                if (downloadSuccess) {
                    if (b && ::scaledBitmap.isInitialized && !scaledBitmap.isRecycled) {
                        val wallType = sharedPreferences.getString("wallpaper_type", "live") ?: "live"
                        val wallTarget = sharedPreferences.getString("wallpaper_target", "both") ?: "both"
                        val homeMode = sharedPreferences.getString("wallpaper_home_mode", if (wallType == "live" && (wallTarget == "home" || wallTarget == "both")) "live" else "static") ?: "static"
                        val lockMode = sharedPreferences.getString("wallpaper_lock_mode", if (wallType == "live" && (wallTarget == "lock" || wallTarget == "both")) "live" else "static") ?: "live"

                        val isLiveActive = DiffuseWallpaperHelper.isLiveWallpaperSet(wallWorkerContext)
                        val visibleRect = android.graphics.Rect(0, 0, scaledBitmap.width, scaledBitmap.height)

                        // 1. Home Screen setting
                        if (homeMode == "live" && isLiveActive) {
                            WallService.notifyWallpaperUpdated()
                        } else {
                            try {
                                wm.setBitmap(scaledBitmap, visibleRect, true, WallpaperManager.FLAG_SYSTEM)
                                Log.d(TAG, "Home screen wallpaper set with FLAG_SYSTEM successfully")
                            } catch (e: Exception) {
                                Log.e(TAG, "Error setting home screen wallpaper with FLAG_SYSTEM, trying fallback", e)
                                try {
                                    wm.setBitmap(scaledBitmap)
                                } catch (e2: Exception) {
                                    Log.e(TAG, "Error setting home screen wallpaper fallback", e2)
                                }
                            }
                        }

                        // 2. Lock Screen setting (Ensure lock screen is never skipped when targeted to "lock" or "both")
                        if (wallTarget == "lock" || wallTarget == "both" || lockMode == "static") {
                            try {
                                val diffuseBmp = DiffuseWallpaperHelper.loadDiffuseBitmap(wallWorkerContext) ?: scaledBitmap
                                wm.setBitmap(diffuseBmp, visibleRect, true, WallpaperManager.FLAG_LOCK)
                                Log.d(TAG, "Lock screen wallpaper set with FLAG_LOCK successfully")
                            } catch (e: Exception) {
                                Log.e(TAG, "Error setting lock screen wallpaper with FLAG_LOCK", e)
                            }
                        }

                        // 3. Notify live wallpaper service if active and either screen uses live
                        if ((homeMode == "live" || lockMode == "live") && isLiveActive) {
                            WallService.notifyWallpaperUpdated()
                        }
                    }

                    val c = Calendar.getInstance()

                    updateTime =
                        "" + c.get(Calendar.HOUR_OF_DAY) + ":" + c.get(Calendar.MINUTE) + ":" + c.get(
                            Calendar.SECOND
                        )

                    if (b) {
                        if (wallDesc.contains("+")) {
                            sharedPreferencesEditor.putString("wD", wallDesc.split("+")[1]).apply()
                            wD = wallDesc.split("+")[1]
                        } else {
                            sharedPreferencesEditor.putString("wD", wallDesc).apply()
                            wD = wallDesc
                        }
                        sharedPreferencesEditor.putString("uT", updateTime).apply()
                        sharedPreferencesEditor.putBoolean("wallpaperSet", true).apply()
                    }
                    Log.d(TAG, "Set successfully $noRewards")

                    boolWallSet = true
                }

                if (downloadSuccess) {
                    qT = queryType
                    dU = delayUnit
                    uT = updateTime

                    sharedPreferencesEditor.putBoolean("wallpaperSet", true).apply()
                    try {
                        Handler(Looper.getMainLooper()).post {
                            try {
                                val appWidgetManager = AppWidgetManager.getInstance(wallWorkerContext)
                                val myProvider = ComponentName(wallWorkerContext, NewAppWidget::class.java)
                                val ids = appWidgetManager.getAppWidgetIds(myProvider)
                                try {
                                    if (ids.isEmpty()) {
                                        fabMain.text = "Add Widget to Homescreen"
                                    } else {
                                        fabMain.text = "Set"
                                    }
                                } catch (_: Exception) {}
                            } catch (_: Exception) {
                                // ignore
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error updating fabMain text", e)
                    }

                    try {
                        try {
                            if (pD.isShowing) {
                                pD.dismiss()
                                Handler(Looper.getMainLooper()).postDelayed({
                                    val delayText = when (wallDelay) {
                                        15 -> "15 mins"
                                        60 -> "1 hour"
                                        1440 -> "1 day"
                                        else -> if (wallDelay >= 1440) "${wallDelay / 1440} days" else if (wallDelay >= 60) "${wallDelay / 60} hours" else "$wallDelay mins"
                                    }
                                    try {
                                        txStatus.text =
                                            "\"$queryType\" wallpapers Set, updates every $delayText."
                                    } catch (_: Exception) {}
                                    try {
                                        rlStatus.visibility = View.VISIBLE
                                    } catch (_: Exception) {}
                                    val ids: IntArray = appWidM.getAppWidgetIds(newAppWidget)

                                    if (ids.isEmpty()) {
                                        try {
                                            fabMain.text = "Add Widget to Homescreen"
                                        } catch (_: Exception) {}
                                    }

                                }, 1500)
                            }
                        } catch (_: Exception) {}
                    } catch (ex: Exception) {
                        try {
                            fabMain.text = "Exp ~ Set again!"
                        } catch (_: Exception) {}
                    }
                }

                if (isPinNoteInitialized()) {
                    remoteViews?.setTextViewText(R.id.tx_runner, "\uD83D\uDCDD " +pinNote)
            //        remoteViews?.setTextColor(R.id.tx_runner, ColorUtil().matchTertianaryColor())
                }

                if (NewAppWidget.checkCompanionVariable()) {
                    val updateInfoText = when (dU) {
                        "15" -> "15 mins"
                        "60" -> "1 hour"
                        "1440" -> "1 day"
                        else -> if (dU.endsWith("min") || dU.endsWith("mins") || dU.endsWith("hour") || dU.endsWith("day")) dU else "$dU mins"
                    }
                    remoteViews?.setTextViewText(R.id.tx_walldesc, wD)
                    remoteViews?.setTextViewText(
                        R.id.tx_walltype_updateinfo,
                        Html.fromHtml(
                            qT.split(" ")[0].substring(0, 1)
                                .uppercase() + qT.split(" ")[0].substring(1) + "..,\t ||| \t" + updateInfoText + ", once.\t ||| \t" + "↺ @ $uT",
                            Html.FROM_HTML_MODE_LEGACY
                        )
                    )
                }

                updateWidget(wallWorkerContext)


            } catch (e: Exception) {
                Log.d(TAG, "setWallEx2 - $e")
            } finally {
                try {
                    Handler(Looper.getMainLooper()).post {
                        try {
                            if (pD.isShowing) {
                                pD.dismiss()
                            }
                        } catch (_: Throwable) {}
                    }
                } catch (_: Throwable) {}
                try {
                    if (showProgress) {
                        NewAppWidget.ensureCompanionInitialized(wallWorkerContext)
                        remoteViews?.setViewVisibility(R.id.progressBar_cyclic_wallchange, View.INVISIBLE)
                        remoteViews?.setViewVisibility(R.id.imgbtn_set, View.VISIBLE)
                        val manager = AppWidgetManager.getInstance(wallWorkerContext)
                        val provider = ComponentName(wallWorkerContext, NewAppWidget::class.java)
                        if (remoteViews != null) {
                            manager.updateAppWidget(provider, remoteViews)
                        }
                    }
                } catch (ex: Exception) {
                    Log.e(TAG, "Error in setWall finally", ex)
                }
            }

            updateWidget(wallWorkerContext)

        }

        private fun saveBitmapToInternalStorage(context: Context, bitmap: Bitmap) {
            val file = File(context.filesDir, "wall_bitmap.png")
            try {
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                Log.d(TAG, "Bitmap saved to internal storage")
            } catch (e: IOException) {
                Log.e(TAG, "Error saving bitmap", e)
            }
        }

        fun loadWallBitmap(context: Context): Bitmap? {
            val file = File(context.filesDir, "wall_bitmap.png")
            return if (file.exists()) {
                try {
                    BitmapFactory.decodeFile(file.absolutePath)
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading bitmap", e)
                    null
                }
            } else null
        }

        private fun DayChanges(wallWorkerContext: Context) {


            if (sharedPreferences.getString("day", "someday").equals(dayOfTheWeek)) {
                Log.d("DayChange?", "same Day")
            } else {
                Log.d("DayChange?", "diff Day")

                sharedPreferencesEditor.putInt("breatheCount", 0).apply()
                sharedPreferencesEditor.putInt("drinkCount", 0).apply()

                dayChange = true
                stepsToday = sharedPreferences.getInt(LocalDate.now().dayOfWeek.name, 0)
                sharedPreferencesEditor.putInt(dayOfTheWeek, stepsToday).apply()
                updateWidget(wallWorkerContext)

            }
        }

        private fun updateWidget(wallWorkerContext: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(wallWorkerContext)
            val componentName = ComponentName(wallWorkerContext, NewAppWidget::class.java)
            val ids: IntArray = appWidgetManager.getAppWidgetIds(componentName)

            if (ids.isNotEmpty()) {
                NewAppWidget.ensureStacks(wallWorkerContext)
                appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.stack_view_stocks)
                appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.stack_view_activitystates)

                val intent = Intent(wallWorkerContext, NewAppWidget::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                wallWorkerContext.sendBroadcast(intent)
            }
        }

        /**
         * Retrieves a list of (package name, total foreground duration, open count)
         * for all apps that had an activity resume event during the specified timeframe range.
         */
        fun getAppUsageStatsForRange(
            context: Context,
            startTime: Long,
            endTime: Long
        ): List<Triple<String, Long, Int>> {
            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            
            val launcherPackages = context.packageManager.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY
            ).map { it.activityInfo.packageName }.toSet()

            // 1. Establish the precise state of the world before startTime
            var activeApp: String? = null
            var isScreenInteractive = true

            // Optimization: Reduce lookback to 2 hours for performance, usually enough to find current foreground app
            val lookbackEvents = usageStatsManager.queryEvents(startTime - (2 * 60 * 60 * 1000), startTime)
            val event = UsageEvents.Event()
            while (lookbackEvents.hasNextEvent()) {
                lookbackEvents.getNextEvent(event)
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        activeApp = event.packageName
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED -> {
                        if (event.packageName == activeApp) {
                            activeApp = null
                        }
                    }
                    UsageEvents.Event.SCREEN_INTERACTIVE -> {
                        isScreenInteractive = true
                    }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        isScreenInteractive = false
                    }
                }
            }

            val appUsageMap = HashMap<String, Long>()
            val appOpenCountMap = HashMap<String, Int>()
            val openedApps = HashSet<String>()

            // If an app was already active/open at startTime, consider it opened during this timeframe
            if (activeApp != null && !launcherPackages.contains(activeApp) && activeApp != context.packageName) {
                openedApps.add(activeApp)
                appUsageMap[activeApp] = 0L
                appOpenCountMap[activeApp] = 1
            }

            // 2. Chronologically iterate through usage logs in the target duration
            var lastTimestamp: Long = startTime
            val usageEvents = usageStatsManager.queryEvents(startTime, endTime)

            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                val eventTime = Math.min(event.timeStamp, endTime)
                
                // Accumulate screen foreground duration into the active application
                if (isScreenInteractive && activeApp != null && !launcherPackages.contains(activeApp) && activeApp != context.packageName) {
                    val duration = eventTime - lastTimestamp
                    if (duration > 0) {
                        appUsageMap[activeApp] = (appUsageMap[activeApp] ?: 0L) + duration
                    }
                }
                
                // Move our interval marker forward
                lastTimestamp = eventTime
                
                // Transition state tracking correctly and record open events
                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        activeApp = event.packageName
                        if (!launcherPackages.contains(activeApp) && activeApp != context.packageName) {
                            openedApps.add(activeApp)
                            if (!appUsageMap.containsKey(activeApp)) {
                                appUsageMap[activeApp] = 0L
                            }
                            appOpenCountMap[activeApp!!] = (appOpenCountMap[activeApp] ?: 0) + 1
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED -> {
                        if (event.packageName == activeApp) {
                            activeApp = null
                        }
                    }
                    UsageEvents.Event.SCREEN_INTERACTIVE -> {
                        isScreenInteractive = true
                    }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        isScreenInteractive = false
                    }
                }
            }

            // 3. Accumulate any trailing active foreground session up to endTime
            if (isScreenInteractive && activeApp != null && !launcherPackages.contains(activeApp) && activeApp != context.packageName) {
                val finalTime = Math.min(System.currentTimeMillis(), endTime)
                val duration = finalTime - lastTimestamp
                if (duration > 0) {
                    appUsageMap[activeApp] = (appUsageMap[activeApp] ?: 0L) + duration
                }
            }

            // Return Triple(package, duration, openCount) sorted by duration, then open count.
            return openedApps.map { pkg ->
                Triple(pkg, appUsageMap[pkg] ?: 0L, appOpenCountMap[pkg] ?: 0)
            }.sortedWith(compareByDescending<Triple<String, Long, Int>> { it.second }
                .thenByDescending { it.third })
        }



        fun getForegroundAppAtTime(context: Context, targetTimeMs: Long): String? {
            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

            // Set a window buffer (e.g., look from 1 hour before up to the target time)
            val startTime = targetTimeMs - (60 * 60 * 1000)
            val endTime = targetTimeMs

            val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
            val event = UsageEvents.Event()
            var foregroundApp: String? = null

            // Iterate through the chronological system log
            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)

                // Match both legacy and modern foreground flag variations
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    foregroundApp = event.packageName
                }
            }

            // The last package to transition to the foreground before or at the target time
            return foregroundApp
        }


        fun appUsageStats(applicationContext: Context?) {
            val context = applicationContext?.applicationContext ?: return

            if (UsageStatsChecker().hasUsageStatsPermission(context)) {
                val now = System.currentTimeMillis()
                val calendar = Calendar.getInstance().apply {
                    timeInMillis = now
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startTime = calendar.timeInMillis
                
                // Update shared globals in MainActivity (used by UI logic)
                cYear = calendar.get(Calendar.YEAR)
                cMonth = calendar.get(Calendar.MONTH)
                cDate = calendar.get(Calendar.DATE)
                beginCal.timeInMillis = startTime
                endCal.timeInMillis = now

                try {
                    // getAppUsageStatsForRange uses UsageEvents for accurate duration since midnight
                    val usageStats = getAppUsageStatsForRange(context, startTime, now)

                    hashSetAppUsage.clear()
                //    choosenApps.forEach { recycleBitmap(it.iconBitmap) }
                    choosenApps.clear()

                    var totalDurationMs = 0L

                    for ((pkg, duration, openCount) in usageStats) {
                        if (duration < 0) continue // ignore usage under 1 second
                        
                        // Check if the package is a user-facing app with a launch intent
                        if (context.packageManager.getLaunchIntentForPackage(pkg) != null) {
                            val appName = getAppNameFromPkg(context, pkg)
                            val appUsageStr = formatMilliseconds(duration)
                            
                            // Maintain existing behavior where 'appName' in hashSetAppUsage stores the package name
                            hashSetAppUsage.add(AppUsage(pkg, appUsageStr))
                            totalDurationMs += duration

                            if (choosenApps.size < 10) {
                                try {
                                    val iconBitmap: Bitmap = context.packageManager.getApplicationIcon(pkg).toBitmap()
                                    choosenApps.add(App(appName, pkg, appUsageStr, iconBitmap, openCount))
                                } catch (e: Exception) {
                                    // Skip apps where icon cannot be retrieved
                                }
                            }
                        }
                    }
                    
                    // Maintain sort order by duration
                    hashSetAppUsage = hashSetAppUsage.sortedByDescending {
                        val parts = it.usageTime.split(":")
                        val mins = if (parts.size >= 1) parts[0].trim().toIntOrNull() ?: 0 else 0
                        val secs = if (parts.size >= 2) parts[1].trim().toIntOrNull() ?: 0 else 0
                        mins * 60 + secs
                    }.toCollection(LinkedHashSet())

                    saveApps(choosenApps)
                    
                    val totalMinutes = totalDurationMs / (1000 * 60)
                    val hours = totalMinutes / 60
                    val minutes = totalMinutes % 60
                    
                    totalUsage = "%02d:%02d".format(hours, minutes)
                    hour = hours.toInt()

                } catch (e: Exception) {
                    Log.e(TAG, "Error processing UsageStats: ${e.message}")
                }
            }
        }


        fun sumTimes(times: List<String>): String {
            val totalDuration = times.fold(Duration.ZERO) { acc, time ->
                val parts = time.split(":").map { it.trim().toIntOrNull() ?: 0 }
                acc + (parts.getOrNull(0) ?: 0).minutes + (parts.getOrNull(1) ?: 0).seconds
            }

            return totalDuration.toComponents { hours, minutes, _, _ ->
                "%02d:%02d".format(hours, minutes)
            }
        }

        fun getPackageNameFromAppName(context: Context, appName: String): String? {
            val packageManager = context.packageManager

            // Retrieve all installed applications
            val installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)

            for (appInfo in installedApps) {
                // Get the visible user-facing application name
                val currentAppName = packageManager.getApplicationLabel(appInfo).toString()

                // Check if the current app name matches the target name (case-insensitive)
                if (currentAppName.equals(appName, ignoreCase = true)) {
                    return appInfo.packageName
                }
            }
            return null // Return null if no application matches
        }


        private fun saveApps(apps: java.util.ArrayList<App>) {

            val key = "MUA"

            val gson = Gson()
            val json = gson.toJson(apps)

            sharedPreferencesEditor.remove(key).apply()

            sharedPreferencesEditor.putString(key, json).apply()
        }

        fun formatMilliseconds(milliseconds: Long): String {
            val totalSeconds = milliseconds / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format("%02d:%02d", minutes, seconds)
        }

        fun getAppNameFromPkg(context: Context, packageName: String?): String {

            val pm: PackageManager = context.getPackageManager()
            var ai = try {
                pm.getApplicationInfo(packageName.toString(), 0)
            } catch (e: PackageManager.NameNotFoundException) {
                null
            }
            val applicationName =
                (if (ai != null) pm.getApplicationLabel(ai) else "(unknown)") as String

            return applicationName
        }

        private fun sortApps(queryUsageStats: List<UsageStats>) {

            Collections.sort<UsageStats>(
                queryUsageStats
            ) { p1: UsageStats, p2: UsageStats ->
                p2.totalTimeInForeground.compareTo(p1.totalTimeInForeground)
                //   p1.name.compareTo(p2.name)
            }

        }
    }

}
