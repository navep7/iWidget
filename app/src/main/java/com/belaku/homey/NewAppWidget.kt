package com.belaku.homey


// Weather Key - 9fa8e101240ab18615e3133b051e767e


import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Context.LOCATION_SERVICE
import android.content.Context.MODE_PRIVATE
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
import android.hardware.camera2.CameraManager
import android.icu.text.SimpleDateFormat
import android.location.LocationManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.CountDownTimer
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import kotlinx.coroutines.launch
import android.provider.Settings
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.text.Html
import android.util.DisplayMetrics
import android.util.Log
import android.widget.Toast
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.WindowMetrics
import android.view.accessibility.AccessibilityManager
import android.widget.RemoteViews
import androidx.annotation.RequiresPermission
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import com.belaku.homey.Constants.Companion.stepsToday
import com.belaku.homey.MainActivity.Companion.cityLat
import com.belaku.homey.MainActivity.Companion.cityLng
import com.belaku.homey.MainActivity.Companion.cityname
import com.belaku.homey.MainActivity.Companion.makeToast
import com.belaku.homey.MainActivity.Companion.tempC
import com.belaku.homey.MainActivity.Companion.tempKind
import com.belaku.homey.MainActivity.Companion.weatherIconID
import com.belaku.homey.MusicActivity.Companion.ispDataListInitialized
import com.belaku.homey.MusicActivity.Companion.pDatalistSongs
import com.belaku.homey.MusicService.Companion.boolMusicServiceRunning
import com.belaku.homey.MusicService.Companion.mMediaPlayer
import com.belaku.homey.MusicService.Companion.songIndex
import com.belaku.homey.RemindersActivity.Companion.adapterHabits
import com.belaku.homey.RemindersActivity.Companion.arrayListHabits
import com.belaku.homey.RemindersActivity.Companion.isadapterHabitsInitialized
import com.belaku.homey.SetWallWorker.Companion.appUsageStats
import com.belaku.homey.SetWallWorker.Companion.boolNewLap
import com.belaku.homey.SetWallWorker.Companion.hour
import com.belaku.homey.SetWallWorker.Companion.isPinNoteInitialized
import com.belaku.homey.SetWallWorker.Companion.isSharedPreferencesInitialized
import com.belaku.homey.SetWallWorker.Companion.isWallBitmapInitialized
import com.belaku.homey.SetWallWorker.Companion.ismActInitialized
import com.belaku.homey.SetWallWorker.Companion.lastAppUsageStatsQueryTimeMs
import com.belaku.homey.SetWallWorker.Companion.mAct
import com.belaku.homey.SetWallWorker.Companion.pinNote
import com.belaku.homey.SetWallWorker.Companion.scaledBitmap
import com.belaku.homey.SetWallWorker.Companion.screenHeight
import com.belaku.homey.SetWallWorker.Companion.screenWidth
import com.belaku.homey.SetWallWorker.Companion.sharedPreferences
import com.belaku.homey.SetWallWorker.Companion.sharedPreferencesEditor
import com.belaku.homey.SetWallWorker.Companion.wallBitmap
import com.belaku.homey.StepsService.Companion.choosenApps
import com.belaku.homey.StepsService.Companion.isMyServiceRunning
import com.belaku.homey.StepsService.Companion.isStepsAdapterInitialized
import com.belaku.homey.StepsService.Companion.presentActivityState
import com.belaku.homey.StepsService.Companion.stepsAdapter
import com.belaku.homey.StepsService.Companion.stepsData
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.squareup.picasso.Picasso
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Calendar
import java.util.Collections
import java.util.Date
import java.util.Locale
import androidx.core.content.edit
import com.belaku.AppPrediction
import com.belaku.getCachedAppIcon
import com.belaku.getPredictedAppsForCurrentTimeWindow
import com.belaku.homey.StepsService.Companion.ismLatLngInitialized

data class CalorieSummary(
    val foodCalories: Int,
    val stepCalories: Int,
    val baselineMaintenance: Int,
    val totalExpenditure: Int,
    val netDeficit: Int,
    val deficitText: String
)

class NewAppWidget : AppWidgetProvider() {


    private lateinit var countDownTimer: CountDownTimer
    private var currentCount: CharSequence = "0"
    private lateinit var widgetContext: Context
    private lateinit var activityTransitionRequest: ActivityTransitionRequest
    private lateinit var pendingIntentActivityTransitions: PendingIntent
    private lateinit var activityTransitions: ArrayList<ActivityTransition>
    private var requestCodeAT: Int = 57
    private lateinit var intentActivityTransitionReceiver: Intent
    private var speedReading: String = ""
    private var boolKm: Boolean = false
    private lateinit var cName: String
    private val TAG: String = "NewAppWidget"
    private var wallpColors: ArrayList<Int> = ArrayList()
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private lateinit var clickPendingIntentTemplateContact: PendingIntent
    private lateinit var clickIntentContact: Intent
    private lateinit var clickPendingIntentTemplateApp: PendingIntent
    private lateinit var clickIntentApp: Intent
    private lateinit var serviceIntentContact: Intent
    private lateinit var serviceIntentApp: Intent



    override fun onEnabled(context: Context?) {
        super.onEnabled(context)
        if (context == null) return

        val appContext = context.applicationContext
        widgetContext = appContext
        onEn = true
        ensurePrefs(appContext)

        ensureUnlockReceiver(appContext)

        if (ismActInitialized())
            fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(mAct)
    }

    private fun ensureUnlockReceiver(context: Context) {
        if (unlockReceiver != null) return

        val appContext = context.applicationContext
        unlockReceiver = object : BroadcastReceiver() {
            @SuppressLint("UseKtx")
            override fun onReceive(ctx: Context, intent: Intent) {
                if (Intent.ACTION_USER_PRESENT == intent.action) {
                    val appContextInside = ctx.applicationContext
                    val prefs = appContextInside.getSharedPreferences("UserPreferences", MODE_PRIVATE)
                    val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                    val todayKey = "unlocks_$todayStr"

                    val currentTodayUnlocks = prefs.getInt(todayKey, prefs.getInt("unlockCount", 0))
                    val newTodayUnlocks = currentTodayUnlocks + 1

                    prefs.edit {
                        putInt(todayKey, newTodayUnlocks)
                        putInt("unlockCount", newTodayUnlocks)
                        if (prefs.getBoolean("boolWallSet", false)) {
                            putBoolean("boolWallSet", false)
                        }
                    }

                    // Trigger a refresh. We use a fresh instance to avoid stale property captures.
                    val appWidgetManager = AppWidgetManager.getInstance(appContextInside)
                    val componentName = ComponentName(appContextInside, NewAppWidget::class.java)
                    val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

                    onUpdate(context, appWidgetManager, appWidgetIds)

                   /* val appWidgetManager = AppWidgetManager.getInstance(context)
                    val thisAppWidgetComponentName = ComponentName(context.packageName, javaClass.name)
                    val appWidgetIds = appWidgetManager.getAppWidgetIds(thisAppWidgetComponentName)

                    onUpdate(context, appWidgetManager, appWidgetIds)*/
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(unlockReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            appContext.registerReceiver(unlockReceiver, filter)
        }
    }

    /** Ensures the shared companion [sharedPreferences] / editor are usable from any entry point. */
    private fun ensurePrefs(context: Context) {
        if (!isSharedPreferencesInitialized()) {
            sharedPreferences = context.applicationContext
                .getSharedPreferences("UserPreferences", MODE_PRIVATE)
            sharedPreferencesEditor = sharedPreferences.edit()
        }
    }

    /** Ensures [remoteViews] is freshly created before any setters are invoked on it, preventing action/bitmap buildup across updates. */
    private fun ensureRemoteViews(context: Context) {
        remoteViews = RemoteViews(context.packageName, R.layout.new_app_widget)
        adaptersConfigured = false
        if (cachedStreetBitmap == null) {
            cachedStreetBitmap = loadStreetBitmapFromFile(context)
        }
        if (cachedMapBitmap == null) {
            cachedMapBitmap = loadMapBitmapFromFile(context)
        }
        val prefs = context.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
        val savedLat = prefs.getFloat("cityLat", 0f).toDouble()
        val savedLng = prefs.getFloat("cityLng", 0f).toDouble()
        val savedCity = prefs.getString("cityname", "") ?: ""
        if (savedLat != 0.0 && savedLng != 0.0) {
            if (cityname.isBlank()) cityname = savedCity
            if (!ismLatLngInitialized()) {
                StepsService.mLatLng = LatLng(savedLat, savedLng)
            }
            try {
                StepsService.loadStaticStreetView(context, StepsService.mLatLng)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading static street view from saved location", e)
            }
        } else if (ismLatLngInitialized()) {
            try {
                StepsService.loadStaticStreetView(context, StepsService.mLatLng)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading static street view from mLatLng", e)
            }
        }
        if (cachedStreetBitmap != null) {
            remoteViews?.setImageViewBitmap(R.id.imgv_street_icon, cachedStreetBitmap)
        }
        if (cachedMapBitmap != null) {
            remoteViews?.setImageViewBitmap(R.id.imgv_map_icon, cachedMapBitmap)
        }
        ensureStacks(context)
    }

    @SuppressLint("MissingPermission")
    private fun recognizeActivityTransitions() {
        if (ContextCompat.checkSelfPermission(widgetContext, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED) {
            ActivityTransitionReceiver.requestUpdates(widgetContext)
        }
    }

    @RequiresPermission(Manifest.permission.ACTIVITY_RECOGNITION)
    override fun onDisabled(context: Context?) {
        super.onDisabled(context)
        if (context == null) return
        val appContext = context.applicationContext
        widgetContext = appContext

        unlockReceiver?.let {
            try {
                appContext.unregisterReceiver(it)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to unregister unlockReceiver", e)
            }
            unlockReceiver = null
        }

        // Clean up everything registered in onEnabled, otherwise the receiver leaks.
        try {
            if (::pendingIntentActivityTransitions.isInitialized) {
                ActivityRecognition.getClient(widgetContext)
                    .removeActivityTransitionUpdates(pendingIntentActivityTransitions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "removeActivityTransitionUpdates failed", e)
        }
        activityTransitionsRegistered = false

        remoteViews = null
        onEn = false
    }


    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)

        widgetContext = context.applicationContext
        Log.d(TAG, "!onUpdate")

        ensureUnlockReceiver(widgetContext)
        ensureCompanionInitialized(widgetContext)

        try {
            remoteViews = RemoteViews(context.packageName, R.layout.new_app_widget)
            newAppWidget = ComponentName(context, NewAppWidget::class.java)
            appWidM = appWidgetManager
            i_appWidgetIds = appWidgetIds
            mAppWidgetIds = i_appWidgetIds

            ensurePrefs(widgetContext)

            getScreenDimens()

            setUI()

            mAppWidgetIds = appWidgetIds
            for (appWidgetId in appWidgetIds) {
                appWidM.updateAppWidget(appWidgetId, remoteViews)
            }
            appWidM.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.stack_view_stocks)
            appWidM.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.stack_view_activitystates)
        } catch (e: Exception) {
            // Never let an exception escape a BroadcastReceiver callback: it kills the host process.
            Log.e(TAG, "onUpdate failed", e)
        }
    }

    private fun getScreenDimens() {
        try {
            val wm = widgetContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            if (wm != null) {
                val metrics: WindowMetrics = wm.currentWindowMetrics
                val bounds: Rect = metrics.bounds
                if (bounds.width() > 0 && bounds.height() > 0) {
                    screenWidth = bounds.width()
                    screenHeight = bounds.height()
                    return
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "getScreenDimens via WindowManager failed", e)
        }

        // Fallback so downstream Bitmap.createScaledBitmap() never receives 0/negative sizes.
        val dm: DisplayMetrics = widgetContext.resources.displayMetrics
        screenWidth = dm.widthPixels.coerceAtLeast(1)
        screenHeight = dm.heightPixels.coerceAtLeast(1)
    }


    private fun setOnClickPendingIntents(context: Context) {


        // Intent to launch ScanAndPayActivity
        val intent = Intent(context, ScanAndPayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            500,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        remoteViews?.setOnClickPendingIntent(R.id.imgbtn_qr, pendingIntent)

        remoteViews?.setOnClickPendingIntent(R.id.imgv_app1, getPendingSelfIntent(widgetContext, APP1_CLICK))
        remoteViews?.setOnClickPendingIntent(R.id.imgv_app2, getPendingSelfIntent(widgetContext, APP2_CLICK))
        remoteViews?.setOnClickPendingIntent(R.id.imgv_app3, getPendingSelfIntent(widgetContext, APP3_CLICK))
        remoteViews?.setOnClickPendingIntent(R.id.imgv_app4, getPendingSelfIntent(widgetContext, APP4_CLICK))
        remoteViews?.setOnClickPendingIntent(R.id.imgv_app5, getPendingSelfIntent(widgetContext, APP5_CLICK))



        remoteViews?.setOnClickPendingIntent(R.id.imgbtn_close_activities, getPendingSelfIntent(context, CLOSE_ACTIVITIES))
        remoteViews?.setOnClickPendingIntent(R.id.imgbtn_fab, getPendingSelfIntent(context, ASSISTIVE_TOUCH))


        val dummyIntent = PendingIntent.getActivity(
            context,
            100,
            Intent(), // Empty intent does nothing
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        remoteViews?.setOnClickPendingIntent(R.id.rl_widget_layout, dummyIntent)


        val intentMain = Intent(context, MainActivity::class.java)
        val pendingIntentMain = PendingIntent.getActivity(
            context,
            0,
            intentMain,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE // Use FLAG_IMMUTABLE with modern Android
        )

        // Set the click listener on the widget button
        remoteViews?.setOnClickPendingIntent(R.id.imgv_conf, pendingIntentMain)



        remoteViews?.setOnClickPendingIntent(
            R.id.clock,
            getPendingSelfIntent(context, TIME_CLICK)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_day_date,
            getPendingSelfIntent(context, DATE_CLICK)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.rl_battery,
            getPendingSelfIntent(context, BATTERY_INFO)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_place,
            getPendingSelfIntent(context, PLACE_CLICK)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_place_permission_hint,
            getPendingSelfIntent(context, LOC_P_REQ)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_weather,
            getPendingSelfIntent(context, WEATHER_CLICK)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_weather_permission_hint,
            getPendingSelfIntent(context, LOC_P_REQ)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_refresh_weather,
            getPendingSelfIntent(context, GET_WEATHER)
        )



        remoteViews?.setOnClickPendingIntent(
            R.id.tx_time_announcement,
            getPendingSelfIntent(context, Time_A_CLICKED)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.tx_time_announcement_permission_hint,
            getPendingSelfIntent(context, NOT_P_REQ)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_dialler,
            getPendingSelfIntent(context, DIAL_CLICK)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_albumcover,
            getPendingSelfIntent(context, P_THUMBNAIL_CLICK)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_playpause,
            getPendingSelfIntent(context, PLAYPAUSE_CLICK)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_ps,
            getPendingSelfIntent(context, PS_CLICK)
        )


        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_contacts,
            getPendingSelfIntent(context, C_CLICKED)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.rl_player, PendingIntent.getActivity(
                context, 2,
                Intent(context, MusicActivity::class.java).putExtra("songIndex", songIndex),
                PendingIntent.FLAG_IMMUTABLE
            )
        )



        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_apps,
            getPendingSelfIntent(context, A_CLICKED)
        )


        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_speech, PendingIntent.getActivity(
                context, 5,
                Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "StT"),
                PendingIntent.FLAG_IMMUTABLE
            )
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.tx_runner, PendingIntent.getActivity(
                context, 6,
                Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "AddNote"),
                PendingIntent.FLAG_IMMUTABLE
            )
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_stock, PendingIntent.getActivity(
                context, 21,
                Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "AddStock"),
                PendingIntent.FLAG_IMMUTABLE
            )
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.tx_wish, PendingIntent.getActivity(
                context, 7,
                Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "ST"),
                PendingIntent.FLAG_IMMUTABLE
            )
        )


        /*remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_twitter, PendingIntent.getActivity(
                context, 8,
                Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "STH"),
                PendingIntent.FLAG_IMMUTABLE
            )
        )*/




        val launcherIntentGaps = Intent(context, GapsActivity::class.java)
        launcherIntentGaps.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
        launcherIntentGaps.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val launcherPendingIntentGaps = PendingIntent.getActivity(
            context,
            11,
            launcherIntentGaps,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_g_apps,
            launcherPendingIntentGaps
        )

        val launcherIntentNPs = Intent(context, MySpaceActivity::class.java)
        launcherIntentNPs.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
        launcherIntentNPs.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val launcherPendingIntentNPs = PendingIntent.getActivity(
            context,
            12,
            launcherIntentNPs,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.tx_myspace,
            launcherPendingIntentNPs
        )




        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_scr_time,
            getPendingSelfIntent(context, SCRTIME_CLICK)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.tx_scrtime_permission_hint,
            getPendingSelfIntent(context, APP_USAGE_P_REQ)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_activity_state,
            getPendingSelfIntent(context, ACTINFO_CLICK)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.rl_activity_states,
            getPendingSelfIntent(context, ACTINFO_CLICK)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.tx_act_permission_hint,
            getPendingSelfIntent(context, ACT_RECOGNITION_P_REQ)
        )



        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_lock,
            getPendingSelfIntent(context, LOCK_PHONE)
        )


        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_set,
            getPendingSelfIntent(context, SET_CLICKED)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_wallpaper_config_close,
            getPendingSelfIntent(context, WALL_CONFIG_CLOSE)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.imgbtn_wallpaper_config_refresh,
            getPendingSelfIntent(context, WALL_CONFIG_REFRESH)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_wall_mode_static,
            getPendingSelfIntent(context, WALL_MODE_STATIC)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_wall_mode_live,
            getPendingSelfIntent(context, WALL_MODE_LIVE)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_wall_mode_pixelate,
            getPendingSelfIntent(context, WALL_MODE_PIXELATE)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.tx_wall_mode_cinematic,
            getPendingSelfIntent(context, WALL_MODE_CINEMATIC)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.ll_wall_target_home,
            getPendingSelfIntent(context, WALL_TARGET_HOME)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.ll_wall_target_lock,
            getPendingSelfIntent(context, WALL_TARGET_LOCK)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.ll_wall_target_both,
            getPendingSelfIntent(context, WALL_TARGET_BOTH)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.btn_wall_config_badge,
            getPendingSelfIntent(context, WALL_OPEN_CONFIG)
        )
        remoteViews?.setOnClickPendingIntent(
            R.id.btn_wall_post_tap_change,
            getPendingSelfIntent(context, WALL_OPEN_CONFIG)
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.tx_rewards_count, PendingIntent.getActivity(
                widgetContext,
                18,
                Intent(widgetContext, DialogActivity::class.java).putExtra(
                    "DialogIntent",
                    "AD"
                ),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )


        val mapsIntent = Intent(context, MapsActivity::class.java).putExtra("keyMap", "Map")
        val mapsPendingIntent = PendingIntent.getActivity(
            context,
            17,
            mapsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val streetsIntent = Intent(context, MapsActivity::class.java).putExtra("keyMap", "Street")
        val streetsPendingIntent = PendingIntent.getActivity(
            context,
            19,
            streetsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_street_icon,
            streetsPendingIntent
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.imgv_map_icon,
            mapsPendingIntent
        )

        remoteViews?.setOnClickPendingIntent(
            R.id.rl_water_reminder,
            getPendingSelfIntent(context, WATER_REMINDER_CLICK)
        )


        remoteViews?.setOnClickPendingIntent(
            R.id.tx_act_plus,
            getPendingSelfIntent(context, WATER_REMINDER_CLICK)
        )

        val menuPendingIntent = PendingIntent.getActivity(
            context, 55,
            Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "Menu"),
            PendingIntent.FLAG_IMMUTABLE
        )
        remoteViews?.setOnClickPendingIntent(R.id.imgv_menu, menuPendingIntent)
        remoteViews?.setOnClickPendingIntent(R.id.rl_menu, menuPendingIntent)


        remoteViews?.setOnClickPendingIntent(R.id.imgv_act_info, PendingIntent.getActivity(
            context, 56,
            Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "WALKING"),
            PendingIntent.FLAG_IMMUTABLE
        )
        )

        remoteViews?.setOnClickPendingIntent(R.id.imgv_act_info, PendingIntent.getActivity(
            context, 58,
            Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "SPEED"),
            PendingIntent.FLAG_IMMUTABLE
        )
        )

        val timerPendingIntent = PendingIntent.getActivity(
            context,
            59,
            Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "AddTimer"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        remoteViews?.setOnClickPendingIntent(R.id.imgbtn_add_timer, timerPendingIntent)
        remoteViews?.setOnClickPendingIntent(R.id.rl_timer, timerPendingIntent)

        val unlocksPendingIntent = PendingIntent.getActivity(
            context,
            60,
            Intent(context, DialogActivity::class.java).putExtra("DialogIntent", "UnlocksHistory"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        remoteViews?.setOnClickPendingIntent(R.id.imgv_unlocks, unlocksPendingIntent)
        remoteViews?.setOnClickPendingIntent(R.id.rl_unlocks, unlocksPendingIntent)
        remoteViews?.setOnClickPendingIntent(R.id.tx_unlocks, unlocksPendingIntent)





    }

    private fun updateLastTransactionInfo(context: Context) {
        val prefs = context.getSharedPreferences("upi_prefs", Context.MODE_PRIVATE)
        val json = prefs.getString("transactions_list", null)

        var merchant = prefs.getString("last_txn_merchant", "") ?: ""
        var amount = prefs.getString("last_txn_amount", "") ?: ""
        var note = prefs.getString("last_txn_note", "") ?: ""
        var place = prefs.getString("last_txn_place", "") ?: ""

        if (merchant.isBlank() && !json.isNullOrBlank()) {
            try {
                val type = object : TypeToken<ArrayList<UpiTransaction>>() {}.type
                val savedList: ArrayList<UpiTransaction>? = Gson().fromJson(json, type)
                if (!savedList.isNullOrEmpty()) {
                    val first = savedList[0]
                    merchant = first.payeeName
                    amount = first.amount
                    note = first.description
                    place = first.place
                }
            } catch (_: Exception) {
            }
        }

        if (place.isBlank()) {
            place = cityname.ifBlank {
                val userPrefs = context.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
                userPrefs.getString("cityname", "") ?: ""
            }
        }

        val textToDisplay = if (merchant.isNotBlank() || amount.isNotBlank()) {
            val noteStr = if (note.isNotBlank()) " ($note)" else ""
            val placeStr = if (place.isNotBlank()) " @ $place" else ""
            "💳 $merchant: $amount$noteStr$placeStr"
        } else {
            "💳 Pay with UPI"
        }

    }

    private fun locationTxUpdate(context: Context) {

        if (!isLocationEnabled(context)) {
            remoteViews?.setTextViewText(R.id.tx_place, "Please Enable Location services!")
        } else {

            cName = cityname.ifBlank { "⚠ Place Information" }

            remoteViews?.setTextViewText(R.id.tx_place, cName)


            if (cityname.isNotBlank() && ismLatLngInitialized())
                StepsService.loadStaticStreetView(widgetContext, StepsService.mLatLng)

            // tempC may still be empty before the first weather response; split()[0] on an
            // empty string yields "" and rendered a stray "° " label.
            if (tempC.isNotBlank()) {
                remoteViews?.setTextViewText(
                    R.id.tx_weather,
                    tempC.substringBefore(".") + "° " + tempKind
                )
            } else remoteViews?.setTextViewText(R.id.tx_weather, "⚠ Weather Information")
     //       remoteViews?.setTextColor(R.id.tx_weather, ColorUtil().matchPrimaryColor())
            when {
                weatherIconID.startsWith("5") ->
                    remoteViews?.setImageViewResource(R.id.imgv_weather_icon, R.drawable.rain)

                weatherIconID == "800" ->
                    remoteViews?.setImageViewResource(R.id.imgv_weather_icon, R.drawable.clear_sky)

                weatherIconID in setOf("801", "802", "803", "804") ->
                    remoteViews?.setImageViewResource(R.id.imgv_weather_icon, R.drawable.clouds)
            }
        }
    }


    fun isLocationEnabled(context: Context): Boolean {
        return try {
            val locationManager = context.getSystemService(LOCATION_SERVICE) as? LocationManager
                ?: return false
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) {
            Log.e(TAG, "isLocationEnabled failed", e)
            false
        }
    }

    private fun updateWallpaperConfigUi(remoteViews: RemoteViews?) {
        if (remoteViews == null) return
        val type = sharedPreferences.getString("wallpaper_type", "live") ?: "live"
        val liveStyle = sharedPreferences.getString("wallpaper_live_style", "cinematic") ?: "cinematic"
        val target = sharedPreferences.getString("wallpaper_target", "both") ?: "both"

        val activeColor = Color.parseColor("#00E676")
        val inactiveColor = Color.WHITE

        val isStatic = type == "static"
        val isLive = !isStatic

        // Main top-level options: Static vs Live
        remoteViews.setInt(R.id.tx_wall_mode_static, "setBackgroundResource", if (isStatic) R.drawable.bg_wall_option_selected else R.drawable.bg_wall_option_unselected)
        remoteViews.setTextColor(R.id.tx_wall_mode_static, if (isStatic) activeColor else inactiveColor)

        remoteViews.setInt(R.id.tx_wall_mode_live, "setBackgroundResource", if (isLive) R.drawable.bg_wall_option_selected else R.drawable.bg_wall_option_unselected)
        remoteViews.setTextColor(R.id.tx_wall_mode_live, if (isLive) activeColor else inactiveColor)

        // Live sub-options (Pixelate, Cinematic) visible only when Live is selected
        remoteViews.setViewVisibility(R.id.ll_wall_live_styles_container, if (isLive) View.VISIBLE else View.GONE)

        if (isLive) {
            val styleKey = liveStyle.lowercase()
            val isPixelate = styleKey == "pixelate"
            val isCinematic = !isPixelate

            remoteViews.setInt(R.id.tx_wall_mode_pixelate, "setBackgroundResource", if (isPixelate) R.drawable.bg_wall_option_selected else R.drawable.bg_wall_option_unselected)
            remoteViews.setTextColor(R.id.tx_wall_mode_pixelate, if (isPixelate) activeColor else inactiveColor)

            remoteViews.setInt(R.id.tx_wall_mode_cinematic, "setBackgroundResource", if (isCinematic) R.drawable.bg_wall_option_selected else R.drawable.bg_wall_option_unselected)
            remoteViews.setTextColor(R.id.tx_wall_mode_cinematic, if (isCinematic) activeColor else inactiveColor)
        }

        // Target options: Home, Lock, Both
        val isHome = target == "home"
        remoteViews.setInt(R.id.ll_wall_target_home, "setBackgroundResource", if (isHome) R.drawable.bg_wall_option_selected else R.drawable.bg_wall_option_unselected)
        remoteViews.setTextColor(R.id.tx_wall_target_home, if (isHome) activeColor else inactiveColor)
        remoteViews.setInt(R.id.img_wall_target_home, "setColorFilter", if (isHome) activeColor else inactiveColor)

        val isLock = target == "lock"
        remoteViews.setInt(R.id.ll_wall_target_lock, "setBackgroundResource", if (isLock) R.drawable.bg_wall_option_selected else R.drawable.bg_wall_option_unselected)
        remoteViews.setTextColor(R.id.tx_wall_target_lock, if (isLock) activeColor else inactiveColor)
        remoteViews.setInt(R.id.img_wall_target_lock, "setColorFilter", if (isLock) activeColor else inactiveColor)

        val isBoth = target == "both"
        remoteViews.setInt(R.id.ll_wall_target_both, "setBackgroundResource", if (isBoth) R.drawable.bg_wall_option_selected else R.drawable.bg_wall_option_unselected)
        remoteViews.setTextColor(R.id.tx_wall_target_both, if (isBoth) activeColor else inactiveColor)
        remoteViews.setInt(R.id.img_wall_target_both, "setColorFilter", if (isBoth) activeColor else inactiveColor)
    }

    private fun applyWallpaperTarget(targetKey: String) {
        val type = sharedPreferences.getString("wallpaper_type", "live") ?: "live"
        val liveStyle = sharedPreferences.getString("wallpaper_live_style", "cinematic") ?: "cinematic"

        val homeMode = when (targetKey) {
            "home", "both" -> type
            else -> "static"
        }
        val lockMode = when (targetKey) {
            "lock", "both" -> type
            else -> "static"
        }

        sharedPreferencesEditor
            .putString("wallpaper_target", targetKey)
            .putString("wallpaper_home_mode", homeMode)
            .putString("wallpaper_lock_mode", lockMode)
            .putBoolean("isWallpaperConfigured", true)
            .putBoolean("showWallpaperConfigUI", false)
            .apply()

        remoteViews?.setViewVisibility(R.id.rl_wallpaper_config, View.GONE)

        val styleDisplay = when (liveStyle.lowercase()) {
            "pixelate" -> "Pixelate"
            else -> "Cinematic"
        }
        val typeStr = if (type == "live") "$styleDisplay Live" else "Static"
        val targetStr = when (targetKey) {
            "home" -> "Home Screen"
            "lock" -> "Lock Screen"
            else -> "Both Screens"
        }
        val infoText = "\u26AA $typeStr \u2022 $targetStr"

        remoteViews?.setTextViewText(R.id.tx_wall_post_tap_info, infoText)
        remoteViews?.setViewVisibility(R.id.rl_wallpaper_post_tap_strip, View.VISIBLE)
        val manager = AppWidgetManager.getInstance(widgetContext)
        val provider = ComponentName(widgetContext, NewAppWidget::class.java)
        remoteViews?.let { manager.updateAppWidget(provider, it) }

        if (type == "live") {
            DiffuseWallpaperHelper.ensureLiveWallpaper(widgetContext)
        }

        Thread { SetWallWorker.setWall(true, widgetContext, showProgress = true) }.start()

        val toastMsg = "Wallpaper Configured: $typeStr for $targetStr"
        Toast.makeText(widgetContext, toastMsg, Toast.LENGTH_LONG).show()

        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        handler.postDelayed({
            try {
                remoteViews?.setViewVisibility(R.id.rl_wallpaper_post_tap_strip, View.GONE)
                remoteViews?.setViewVisibility(R.id.progressBar_cyclic_wallchange, View.INVISIBLE)
                remoteViews?.setViewVisibility(R.id.imgbtn_set, View.VISIBLE)
                remoteViews?.let { manager.updateAppWidget(provider, it) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to hide post-tap strip", e)
            }
        }, 2500L)
    }

    @SuppressLint("SuspiciousIndentation")
    private fun setUI() {


        // setUI() is reachable from several receiver paths; make sure the shared state it
        // relies on exists, otherwise lateinit access throws UninitializedPropertyAccessException.
        ensureRemoteViews(widgetContext)
        ensurePrefs(widgetContext)
        ensureStacks(widgetContext)

        checkAndHandleDailyReset(widgetContext)

        val showConfigUI = sharedPreferences.getBoolean("showWallpaperConfigUI", false)
        remoteViews?.setViewVisibility(R.id.rl_wallpaper_config, if (showConfigUI) View.VISIBLE else View.GONE)
        if (showConfigUI) {
            updateWallpaperConfigUi(remoteViews)
        }

        DialogActivity.refreshAllStocks(widgetContext)

        // SharedPreferences is the source of truth: ActivityTransitionReceiver persists the state
        // before requesting this redraw. Only trusting the static when it was blank meant a stale
        // in-memory value (e.g. left over from an earlier process) shadowed the real state.
        presentActivityState = sharedPreferences.getString("presentActivityState", "")?.ifBlank { "STILL" } ?: "STILL"

        if (penNote.isNotEmpty())
            remoteViews?.setTextViewText(R.id.tx_runner, "\uD83D\uDCDD " + penNote)

        updateLastTransactionInfo(widgetContext)

        remoteViews?.setTextViewText(R.id.tx_act_state, presentActivityState)

        val rlIds = intArrayOf(R.id.rl_app1, R.id.rl_app2, R.id.rl_app3, R.id.rl_app4, R.id.rl_app5)
        val imgvIds = intArrayOf(R.id.imgv_app1, R.id.imgv_app2, R.id.imgv_app3, R.id.imgv_app4, R.id.imgv_app5)

        val preds = getOrUpdatePredictedApps(forceRefresh = false)

        if (preds.isNotEmpty()) {
            var count = 0
            for (i in preds) {
                if (count >= 5) break
                try {
                    val bitmap = getCachedAppIcon(widgetContext, i.packageName)
                    if (bitmap != null) {
                        remoteViews?.setImageViewBitmap(imgvIds[count], bitmap)
                        remoteViews?.setViewVisibility(rlIds[count], View.VISIBLE)
                        count++
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error setting predicted app icon for ${i.packageName}", e)
                }
            }
            for (j in count until 5) {
                remoteViews?.setViewVisibility(rlIds[j], View.GONE)
            }
        } else {
            for (id in rlIds) {
                remoteViews?.setViewVisibility(id, View.GONE)
            }
        }

        remoteViews?.setTextViewText(R.id.tx_unlocks, sharedPreferences.getInt("unlockCount", 0).toString())

        val dayKey = LocalDate.now().dayOfWeek.name.toUpperCase()
        val dWalk = sharedPreferences.getLong(dayKey + "_walk_duration", 0L)
        val dRun = sharedPreferences.getLong(dayKey + "_run_duration", 0L)
        val dCycle = sharedPreferences.getLong(dayKey + "_cycle_duration", 0L)

        val isWalk = presentActivityState == "WALKING"
        val isRun = presentActivityState == "RUNNING"
        val isCycle = presentActivityState == "CYCLING"
        val isStill = presentActivityState == "STILL"
        val isTravel = presentActivityState == "TRAVEL"

        val walkChrActive = sharedPreferences.getLong("walkChr", 0L)
        val walkBase = getSafeChronometerBase(walkChrActive, dWalk, isWalk)

        val runChrActive = sharedPreferences.getLong("runChr", 0L)
        val runBase = getSafeChronometerBase(runChrActive, dRun, isRun)

        val cycleChrActive = sharedPreferences.getLong("cycleChr", 0L)
        val cycleBase = getSafeChronometerBase(cycleChrActive, dCycle, isCycle)

        remoteViews?.setViewVisibility(R.id.walk_chronometer, if (isWalk) View.VISIBLE else View.GONE)
        if (isWalk) remoteViews?.setChronometer(R.id.walk_chronometer, walkBase, null, true)

        remoteViews?.setViewVisibility(R.id.run_chronometer, if (isRun) View.VISIBLE else View.GONE)
        if (isRun) remoteViews?.setChronometer(R.id.run_chronometer, runBase, null, true)

        remoteViews?.setViewVisibility(R.id.cycle_chronometer, if (isCycle) View.VISIBLE else View.GONE)
        if (isCycle) remoteViews?.setChronometer(R.id.cycle_chronometer, cycleBase, null, true)

        val redColor = android.graphics.Color.RED
        val whiteColor = android.graphics.Color.WHITE
        remoteViews?.setTextColor(R.id.tx_label_walk, if (presentActivityState == "WALKING") redColor else whiteColor)
        remoteViews?.setTextColor(R.id.tx_label_run, if (presentActivityState == "RUNNING") redColor else whiteColor)
        remoteViews?.setTextColor(R.id.tx_label_cycle, if (presentActivityState == "CYCLING") redColor else whiteColor)

        val nowCal = Calendar.getInstance()
        val noonBoundaryCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (nowCal.get(Calendar.HOUR_OF_DAY) < 12) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        val expectedBoundaryMillis = noonBoundaryCal.timeInMillis
        val lastBoundaryMillis = sharedPreferences.getLong("lastNoonResetBoundaryMillis", 0L)

        if (expectedBoundaryMillis > lastBoundaryMillis) {
            sharedPreferencesEditor.putLong("lastNoonResetBoundaryMillis", expectedBoundaryMillis).apply()
            sharedPreferencesEditor.putLong("still_duration_noon", 0L).apply()
            if (presentActivityState == "STILL") {
                sharedPreferencesEditor.putLong("stillChr", SystemClock.elapsedRealtime()).apply()
            } else {
                sharedPreferencesEditor.putLong("stillChr", 0L).apply()
            }
        }

        val storedStillDuration = sharedPreferences.getLong("still_duration_noon", 0L)
        val stillChrActive = sharedPreferences.getLong("stillChr", 0L)
        val currentStillSession = if (presentActivityState == "STILL" && stillChrActive != 0L) {
            SystemClock.elapsedRealtime() - stillChrActive
        } else {
            0L
        }
        val totalStillToday = storedStillDuration + currentStillSession
        remoteViews?.setTextViewText(R.id.tx_duration, " ~ " + formatDuration(totalStillToday))


        if (presentActivityState == "STILL") {

            val baseTime = getSafeChronometerBase(stillChrActive, 0L, true)
            remoteViews?.setViewVisibility(R.id.still_chronometer, View.VISIBLE)
            remoteViews?.setChronometer(R.id.still_chronometer, baseTime, null, true)

            remoteViews?.setViewVisibility(R.id.tx_active_duration, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.speed_chronometer, View.INVISIBLE)
            remoteViews?.setViewVisibility(R.id.imgv_act_info, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.imgv_act_info, View.VISIBLE)

            remoteViews?.setTextViewText(R.id.tx_act_count, sharedPreferences.getInt("waterCountToday", 0).toString() + "\uD800\uDCEF" )
            remoteViews?.setImageViewResource(R.id.imgv_activity_state, R.drawable.still)
            remoteViews?.setViewVisibility(R.id.rl_still, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.tx_act_plus, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.rl_active, View.GONE)
            remoteViews?.setViewVisibility(R.id.rl_speed, View.GONE)


        } else if (presentActivityState == "WALKING" || presentActivityState == "RUNNING" || presentActivityState == "CYCLING") {


            remoteViews?.setViewVisibility(R.id.tx_active_duration, View.GONE)

            var boolWalk = presentActivityState == "WALKING"
            var boolRun = presentActivityState == "RUNNING"
            var boolCycle = presentActivityState == "CYCLING"

            remoteViews?.setChronometer(R.id.walk_chronometer, walkBase, null, boolWalk)
            remoteViews?.setChronometer(R.id.run_chronometer, runBase, null, boolRun)
            remoteViews?.setChronometer(R.id.cycle_chronometer, cycleBase, null, boolCycle)

            remoteViews?.setChronometer(R.id.still_chronometer, SystemClock.elapsedRealtime(), null, false)
            remoteViews?.setChronometer(R.id.speed_chronometer, SystemClock.elapsedRealtime(), null, false)
            remoteViews?.setViewVisibility(R.id.still_chronometer, View.INVISIBLE)
            remoteViews?.setViewVisibility(R.id.speed_chronometer, View.INVISIBLE)



         //   remoteViews?.setTextViewText(R.id.rl_tx_walking_, presentActivityState)
            // Text colors set universally above
            remoteViews?.setImageViewResource(R.id.imgv_activity_state, R.drawable.steps)
            remoteViews?.setTextViewText(R.id.tx_act_count, stepsToday.toString())
            remoteViews?.setViewVisibility(R.id.rl_still, View.GONE)
            remoteViews?.setViewVisibility(R.id.tx_act_plus, View.GONE)
            remoteViews?.setViewVisibility(R.id.rl_active, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.rl_speed, View.GONE)

        } else if (presentActivityState == "TRAVEL") {

            val speedChrActive = sharedPreferences.getLong("speedChr", 0L)
            val baseTime = getSafeChronometerBase(speedChrActive, 0L, true)
            remoteViews?.setViewVisibility(R.id.speed_chronometer, View.VISIBLE)
            remoteViews?.setChronometer(R.id.speed_chronometer, baseTime, null, true)

            remoteViews?.setViewVisibility(R.id.tx_active_duration, View.VISIBLE)
            remoteViews?.setChronometer(R.id.still_chronometer, SystemClock.elapsedRealtime(), null, false)
            remoteViews?.setViewVisibility(R.id.still_chronometer, View.INVISIBLE)


            remoteViews?.setImageViewResource(R.id.imgv_activity_state, R.drawable.in_a_vehicle)
            val currentSpeedVal = sharedPreferences.getInt("current_speed", 0)
            val safeCurrentSpeed = if (currentSpeedVal > 180) 0 else currentSpeedVal
            remoteViews?.setTextViewText(R.id.tx_act_count, safeCurrentSpeed.toString())
            remoteViews?.setViewVisibility(R.id.rl_still, View.GONE)
            remoteViews?.setViewVisibility(R.id.tx_act_plus, View.GONE)
            remoteViews?.setViewVisibility(R.id.rl_active, View.GONE)
            remoteViews?.setViewVisibility(R.id.rl_speed, View.VISIBLE)

        }


        locationTxUpdate(widgetContext)

        remoteViews?.setTextViewText(R.id.tx_speed, speedReading)
        val maxSpeed = sharedPreferences.getInt("maxSpeedToday", 0)
        val safeMaxSpeed = if (maxSpeed > 180) 0 else maxSpeed
        if (safeMaxSpeed > 0)
            remoteViews?.setTextViewText(R.id.tx_max_speed, safeMaxSpeed.toString())



        remoteViews?.setTextViewText(
            R.id.rl_tx_steps,
            "$stepsToday"
        )
        remoteViews?.setTextViewText(
            R.id.rl_tx_steps_in_km,
            " ~ " + String.format(Locale.getDefault(), "%.1f", (stepsToday * 74f) / 100000f)
        )
        // The previous formula used integer division `(80 / 70)` which always evaluated to 1,
        // silently discarding the weight factor.
        val weightKg = sharedPreferences.getInt("userWeightKg", 70).toDouble()
        val heightCm = sharedPreferences.getInt("userHeightCm", 170).toDouble()
        remoteViews?.setTextViewText(
            R.id.rl_tx_cals,
            calculateCaloriesFromSteps(stepsToday, weightKg, heightCm).toInt().toString()
        )
        sharedPreferencesEditor.putInt(LocalDate.now().dayOfWeek.name, stepsToday).apply()


        val hasUsagePermission = hasFeaturePermission(widgetContext, FeaturePermission.USAGE_STATS)
        if (hasUsagePermission) {
            // appUsageStats() queries a week of UsageStatsManager data and decodes every app's
            // icon bitmap - setUI() runs synchronously on the main thread for every widget tap
            // (via onReceive()), so re-running this on each click was a major source of the
            // perceived click delay. The underlying usage data changes on the order of minutes,
            // not clicks, so throttle it instead of dropping it entirely.
            val now = SystemClock.elapsedRealtime()
            if (now - lastAppUsageStatsQueryTimeMs >= APP_USAGE_STATS_MIN_REFRESH_INTERVAL_MS) {
                lastAppUsageStatsQueryTimeMs = now
                appUsageStats(widgetContext)
            }

        }

        if (hasUsagePermission || hour != 0) {
            val usageState = when {
                hour < 2 -> "LOW"
                hour in 2..< 5 -> "MODERATE"
                hour in 5..< 8 -> "HIGH"
                else -> "EXCESSIVE"
            }
            remoteViews?.setTextViewText(R.id.tx_screenusage_state, usageState)
            remoteViews?.setTextViewText(R.id.tx_screentime, "$hour+")
        }

        val hasStepsPermission = hasFeaturePermission(widgetContext, FeaturePermission.STEPS)
        if (hasStepsPermission) {
            recognizeActivityTransitions()
        }
        val showActivityControls = sharedPreferences.getBoolean("activitiesORcontrols", true)
        updateActivityUi(remoteViews, showActivityControls)

        val spkServiceRunning = sharedPreferences.getBoolean("SPKSERVICE", false)
        applyTimeAnnouncementState(spkServiceRunning, ColorUtil().isColorDark(primaryColor))

        val isLocalPlaying = boolMusicServiceRunning || (mMediaPlayer?.isPlaying == true)
        val spotifyInstalled = isSpotifyInstalled(widgetContext)

        if (isLocalPlaying && ispDataListInitialized() && songIndex >= 0 && pDatalistSongs.size > songIndex) {
            val song = pDatalistSongs[songIndex]
            remoteViews?.setTextViewText(
                R.id.tx_music_details,
                song.title + " | " + song.album.title + " | " + song.artist.name
            )
            val albumArtPath = song.album.cover
            if (!albumArtPath.isNullOrBlank() && isAppWidgetIdsInitialized()) {
                try {
                    Picasso.get()
                        .load(albumArtPath)
                        .into(remoteViews!!, R.id.imgbtn_albumcover, i_appWidgetIds)
                } catch (e: Exception) {
                    Log.e(TAG, "album art load failed", e)
                    remoteViews?.setImageViewResource(R.id.imgbtn_albumcover, R.drawable.launch)
                }
            } else {
                remoteViews?.setImageViewResource(R.id.imgbtn_albumcover, R.drawable.launch)
            }

            mMediaPlayer?.let {
                if (it.isPlaying)
                    remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.pause_m)
                else remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.play_m)
            }

            val musicIntent = Intent(widgetContext, MusicActivity::class.java).putExtra("songIndex", songIndex)
            val pIntent = PendingIntent.getActivity(widgetContext, 2, musicIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            remoteViews?.setOnClickPendingIntent(R.id.rl_player, pIntent)

        } else if (spotifyInstalled) {
            val spTrack = sharedPreferences.getString("spotify_track", null)
            val spArtist = sharedPreferences.getString("spotify_artist", null)
            val spAlbum = sharedPreferences.getString("spotify_album", null)
            val spIsPlaying = sharedPreferences.getBoolean("spotify_is_playing", false)

            val detailsText = when {
                !spTrack.isNullOrBlank() && !spArtist.isNullOrBlank() && !spAlbum.isNullOrBlank() ->
                    "$spTrack | $spAlbum | $spArtist"
                !spTrack.isNullOrBlank() && !spArtist.isNullOrBlank() ->
                    "$spTrack | $spArtist"
                !spTrack.isNullOrBlank() -> spTrack
                else -> "Spotify | Tap to play"
            }
            remoteViews?.setTextViewText(R.id.tx_music_details, detailsText)

            if (spIsPlaying) {
                remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.pause_m)
            } else {
                remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.play_m)
            }

            val bitmap = cachedSpotifyBitmap ?: run {
                val coverFile = java.io.File(widgetContext.cacheDir, "spotify_cover.jpg")
                if (coverFile.exists()) {
                    try {
                        val b = android.graphics.BitmapFactory.decodeFile(coverFile.absolutePath)
                        cachedSpotifyBitmap = b
                        b
                    } catch (_: Exception) { null }
                } else null
            }

            if (bitmap != null) {
                remoteViews?.setImageViewBitmap(R.id.imgbtn_albumcover, bitmap)
            } else {
                remoteViews?.setImageViewResource(R.id.imgbtn_albumcover, R.drawable.media)
            }

            val spotifyLaunchIntent = widgetContext.packageManager.getLaunchIntentForPackage("com.spotify.music")
            if (spotifyLaunchIntent != null) {
                spotifyLaunchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val pendingSpotify = PendingIntent.getActivity(
                    widgetContext, 2,
                    spotifyLaunchIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                remoteViews?.setOnClickPendingIntent(R.id.rl_player, pendingSpotify)
                remoteViews?.setOnClickPendingIntent(R.id.tx_music_details, pendingSpotify)
                remoteViews?.setOnClickPendingIntent(R.id.imgbtn_albumcover, pendingSpotify)
            }
        } else if (ispDataListInitialized() && songIndex >= 0 && pDatalistSongs.size > songIndex) {
            val song = pDatalistSongs[songIndex]
            remoteViews?.setTextViewText(
                R.id.tx_music_details,
                song.title + " | " + song.album.title + " | " + song.artist.name
            )
            // Previously indexed dataListSongs after bounds-checking pDatalistSongs, which
            // could throw IndexOutOfBoundsException / UninitializedPropertyAccessException.
            val albumArtPath = song.album.cover
            if (!albumArtPath.isNullOrBlank() && isAppWidgetIdsInitialized()) {
                try {
                    Picasso.get()
                        .load(albumArtPath)
                        .into(remoteViews!!, R.id.imgbtn_albumcover, i_appWidgetIds)
                } catch (e: Exception) {
                    Log.e(TAG, "album art load failed", e)
                    remoteViews?.setImageViewResource(R.id.imgbtn_albumcover, R.drawable.launch)
                }
            } else {
                remoteViews?.setImageViewResource(R.id.imgbtn_albumcover, R.drawable.launch)
            }

            mMediaPlayer?.let {
                if (it.isPlaying)
                    remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.pause_m)
                else remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.play_m)
            }

        }

        if (isPinNoteInitialized()) {
            remoteViews?.setTextViewText(R.id.tx_runner, "\uD83D\uDCDD " +pinNote)
      //      remoteViews?.setTextColor(R.id.tx_runner, ColorUtil().matchTertianaryColor())
        }

        getPreciseEnergyCounter(widgetContext)
        seekWifiBluetoothState()
        todaysDate(widgetContext)
        loadStepsData() // Always refresh stepsData from disk to ensure persistence
        setSomeTwAndWallDescUI()

        var durationMillisWalk = sharedPreferences.getLong(dayKey + "_walk_duration", 0L)
        val baseTimeW = sharedPreferences.getLong("walkChr", 0L)
        if (baseTimeW != 0L) durationMillisWalk += (SystemClock.elapsedRealtime() - baseTimeW)

        var durationMillisRun = sharedPreferences.getLong(dayKey + "_run_duration", 0L)
        val baseTimeR = sharedPreferences.getLong("runChr", 0L)
        if (baseTimeR != 0L) durationMillisRun += (SystemClock.elapsedRealtime() - baseTimeR)

        var durationMillisCycle = sharedPreferences.getLong(dayKey + "_cycle_duration", 0L)
        val baseTimeC = sharedPreferences.getLong("cycleChr", 0L)
        if (baseTimeC != 0L) durationMillisCycle += (SystemClock.elapsedRealtime() - baseTimeC)

        val foodCaloriesToday = getFoodCaloriesToday(widgetContext)
        val burntCalories = calculateCaloriesFromSteps(stepsToday, weightKg, heightCm).toInt()
        remoteViews?.setTextViewText(R.id.tx_active_duration, " Inn | Out: $foodCaloriesToday | $burntCalories kcal")

        var durationMillisTravel = sharedPreferences.getLong(dayKey + "_travel_duration", 0L)
        val baseTimeT = sharedPreferences.getLong("speedChr", 0L)
        if (baseTimeT != 0L) {
            // Show sum of all walking streaks in a day by adding current streak to the stored total
            durationMillisTravel += (SystemClock.elapsedRealtime() - baseTimeT)
        }
        remoteViews?.setTextViewText(R.id.tx_duration, " ~ " + formatDuration(durationMillisTravel))


        if (isMyServiceRunning(widgetContext, SpeedService::class.java)) {
            remoteViews?.setViewVisibility(R.id.tx_speed, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.tx_max_speed, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.speed_chronometer, View.VISIBLE)

        }

        val waterCount = sharedPreferences.getInt("waterCountToday", 0)
        remoteViews?.setTextViewText(R.id.tx_water_count, waterCount.toString())

        updatePermissionHints(widgetContext, remoteViews!!)

        remoteViews?.setViewVisibility(R.id.ll_right, View.VISIBLE)
        remoteViews?.setViewVisibility(R.id.stack_view_stocks, View.VISIBLE)


        setOnClickPendingIntents(widgetContext)


    }


    private fun formatDuration(millis: Long): String {
        val safeMillis = millis.coerceAtLeast(0L)
        val seconds = (safeMillis / 1000) % 60
        val minutes = (safeMillis / (1000 * 60)) % 60
        val hours = (safeMillis / (1000 * 60 * 60))
        return if (hours > 0) {
            String.format("%02dh %02dm", hours, minutes)
        } else {
            String.format("%02dm %02ds", minutes, seconds)
        }
    }


    private fun updatePermissionHints(context: Context, rv: RemoteViews) {
        val showPlaceHint = !hasFeaturePermission(context, FeaturePermission.PLACE_INFO)
        rv.setViewVisibility(R.id.tx_place_permission_hint, if (showPlaceHint) View.VISIBLE else View.GONE)
        rv.setViewVisibility(R.id.tx_weather_permission_hint, if (showPlaceHint) View.VISIBLE else View.GONE)

        val showTimeHint = !hasFeaturePermission(context, FeaturePermission.NOTIFICATIONS)
        rv.setViewVisibility(R.id.tx_time_announcement_permission_hint, if (showTimeHint) View.VISIBLE else View.GONE)

        val showStepsHint = !hasFeaturePermission(context, FeaturePermission.STEPS)
        rv.setViewVisibility(R.id.tx_act_permission_hint, if (showStepsHint) View.VISIBLE else View.GONE)

        val showUsageHint = !hasFeaturePermission(context, FeaturePermission.USAGE_STATS)
        rv.setViewVisibility(R.id.tx_scrtime_permission_hint, if (showUsageHint) View.VISIBLE else View.GONE)
    }

    private fun updateActivityUi(rv: RemoteViews?, show: Boolean) {
        rv?.apply {
            setViewVisibility(
                R.id.rl_controls,
                if (show) View.GONE else View.VISIBLE
            )
            setViewVisibility(
                R.id.imgbtn_close_activities,
                if (show) View.VISIBLE else View.GONE
            )
            setViewVisibility(
                R.id.frame_activity_states,
                if (show) View.VISIBLE else View.GONE
            )
            setViewVisibility(
                R.id.stack_view_activitystates,
                if (show) View.VISIBLE else View.GONE
            )

            if (show) {
                val displayedAct = sharedPreferences.getString("displayedAct", presentActivityState) ?: presentActivityState
                setViewVisibility(
                    R.id.rl_still,
                    if (displayedAct == "STILL") View.VISIBLE else View.GONE
                )
                setViewVisibility(
                    R.id.rl_active,
                    if (displayedAct == "WALKING" || displayedAct == "RUNNING" || displayedAct == "CYCLING") View.VISIBLE else View.GONE
                )
                setViewVisibility(
                    R.id.rl_speed,
                    if (displayedAct == "TRAVEL") View.VISIBLE else View.GONE
                )
            }
        }
    }


    private fun applyThinFilmOverlay(
        originalBitmap: Bitmap,
        filmColor: Int,
        filmAlpha: Int
    ): Bitmap {
        // Create a mutable bitmap for drawing
        val resultBitmap = Bitmap.createBitmap(
            originalBitmap.width,
            originalBitmap.height,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(resultBitmap)

        // Draw the original bitmap
        canvas.drawBitmap(originalBitmap, 0f, 0f, null)

        // Create a paint object for the "film" effect
        val paint = Paint()
        paint.color = filmColor
        // Set the transparency (0 = fully transparent, 255 = fully opaque)
        paint.alpha = filmAlpha

        // Draw the semi-transparent color over the entire canvas
        canvas.drawRect(
            0f,
            0f,
            originalBitmap.width.toFloat(),
            originalBitmap.height.toFloat(),
            paint
        )

        return resultBitmap
    }


    private fun seekWifiBluetoothState() {
        val wifiState = sharedPreferences.getBoolean("WifiState", false)
        val wifiConnectionState = sharedPreferences.getBoolean("WifiConnectionState", false)
        val blState = sharedPreferences.getBoolean("BluetoothState", false)
        val blConnectionState = sharedPreferences.getBoolean("BluetoothConnectionState", false)

        val wifiIcon = when {
            wifiState && wifiConnectionState -> R.drawable.wifi_on
            wifiState -> R.drawable.wifi_on_but_not_connected
            else -> R.drawable.wifi_off
        }
        remoteViews?.setImageViewResource(R.id.menu_wifi, wifiIcon)

        val blIcon = when {
            blState && blConnectionState -> R.drawable.blue_on
            blState -> R.drawable.blue_red
            else -> R.drawable.blue_off
        }
        remoteViews?.setImageViewResource(R.id.menu_blue, blIcon)

        val menuIcon = when {
            wifiState && !wifiConnectionState -> R.drawable.wifi_on_but_not_connected
            blState && !blConnectionState -> R.drawable.blue_red
            else -> R.drawable.menu_more
        }
        remoteViews?.setImageViewResource(R.id.imgv_menu, menuIcon)
    }


    fun getInvertedColor(color: Int): Int {
        // 0x00FFFFFF represents a mask for the RGB components (ignoring alpha).
        // XORing with this value inverts the bits of the R, G, and B components.
        return color xor 0x00FFFFFF
    }

    /**
     * Keeps the shaded panels readable over any wallpaper.
     *
     * The place/weather cards and the steps, unlocks and screen-time stats panels contrast against
     * the wallpaper - light shaded plates on dark wallpapers, dark shaded plates on light ones - and
     * keep their existing 15dp glass look via
     * [R.drawable.gradient_glass_light]/[R.drawable.gradient_glass_dark].
     *
     * The controls panel is deliberately inverted: it matches the wallpaper's own tone rather than
     * contrasting with it, using the 24dp
     * [R.drawable.rounded_panel_light]/[R.drawable.rounded_panel_dark] pair. Its icon pills therefore
     * contrast against that plate ([R.drawable.rounded_corner_light] on the dark plate,
     * [R.drawable.rounded_corner_gray] on the light one), and the icons sitting on those pills are
     * re-tinted to contrast with the pill in turn.
     *
     * All labels sitting on a glass plate are inverted against that plate, otherwise the default
     * white text would wash out on the light plate that a dark wallpaper produces. The accent glyphs
     * ([R.id.tx_open_maps], [R.id.tx_refresh_weather]) follow the same rule but stay tinted, using a
     * darkened or lightened shade of [tertianaryColor] instead of plain black/white.
     *
     * [R.id.tx_time_announcement] is tinted from [tertianaryColor] too, but shifted the opposite way:
     * it sits directly on the wallpaper rather than on a plate, so it lightens over dark wallpapers.
     *
     * RemoteViews has no setBackgroundResource helper, so the setter is invoked reflectively.
     */
    private fun applyAdaptivePanelBackgrounds(isWallpaperDark: Boolean) {
        try {
            // Intentionally inverted relative to the glass panels: the controls plate follows the
            // wallpaper's own tone instead of contrasting against it.
            val controlsBackground =
                if (isWallpaperDark) R.drawable.rounded_panel_dark
                else R.drawable.rounded_panel_light

            val glassBackground =
                if (isWallpaperDark) R.drawable.gradient_glass_light
                else R.drawable.gradient_glass_dark

            // Every panel that sits directly on the wallpaper and needs a readable backdrop.
            val glassPanelIds = listOf(
                R.id.rl_activity_states,
                R.id.rl_unlocks,
                R.id.rl_scrtime,
            )

     //       remoteViews?.setInt(R.id.rl_controls, "setBackgroundResource", controlsBackground)

            glassPanelIds.forEach { panelId ->
                remoteViews?.setInt(panelId, "setBackgroundResource", glassBackground)
            }
            remoteViews?.setInt(R.id.stack_view_stocks, "setBackgroundColor", Color.TRANSPARENT)
            if (isWallpaperDark) {
                remoteViews?.setTextColor(R.id.tx_place, Color.WHITE)
                remoteViews?.setTextColor(R.id.tx_weather, Color.WHITE)
                remoteViews?.setTextColor(R.id.tx_stockprice, Color.WHITE)
                remoteViews?.setTextColor(R.id.tx_stockname, Color.WHITE)
            } else {
                remoteViews?.setTextColor(R.id.tx_place, Color.BLACK)
                remoteViews?.setTextColor(R.id.tx_weather, Color.BLACK)
                remoteViews?.setTextColor(R.id.tx_stockprice, Color.BLACK)
                remoteViews?.setTextColor(R.id.tx_stockname, Color.BLACK)
            }


            // The controls plate matches the wallpaper tone, so its pills must contrast with the
            // plate: light pills on the dark plate, the original dark pills on the light plate.
            val pillBackground =
                if (isWallpaperDark) R.drawable.rounded_corner_light
                else R.drawable.rounded_corner_gray

            // imgbtn_g_apps takes the adaptive pill like its siblings, but is deliberately left out
            // of the tint loop below: a colour filter would flatten the Google logo's brand colours.
            listOf(
                R.id.imgbtn_g_apps,
                R.id.imgv_conf,
                R.id.imgbtn_speech,
                R.id.imgbtn_qr,
                R.id.rl_setwall,
                R.id.imgbtn_lock,
                R.id.imgv_ps,
                R.id.imgv_dialler,
                R.id.tx_myspace
            ).forEach { pillId ->
                remoteViews?.setInt(pillId, "setBackgroundResource", pillBackground)
            }

            // Icons sit on the pill, so they invert against it rather than against the wallpaper.
            val pillContentColor = if (isWallpaperDark) Color.BLACK else Color.WHITE

            listOf(
                R.id.imgv_conf,
                R.id.imgbtn_speech,
                R.id.imgbtn_qr,
                R.id.imgbtn_lock,
                R.id.imgv_ps,
                R.id.imgv_dialler,
                R.id.imgbtn_set
            ).forEach { iconId ->
                remoteViews?.setInt(iconId, "setColorFilter", pillContentColor)
            }

            remoteViews?.setTextColor(R.id.tx_myspace, pillContentColor)

            // Contrast against the glass plate, not against the wallpaper: a dark wallpaper
            // yields a light plate, which needs dark text.
            val glassTextColor = if (isWallpaperDark) Color.BLACK else Color.WHITE

            val glassLabelIds = listOf(
                R.id.tx_place,
                R.id.tx_weather,
                R.id.tx_stockprice,
                R.id.tx_stockname,
                R.id.tx_act_state,
                R.id.tx_act_count,
                R.id.tx_act_plus,
                R.id.tx_unlocks,
                R.id.tx_screenusage_state,
                R.id.tx_screentime
            )

            glassLabelIds.forEach { textViewId ->
                remoteViews?.setTextColor(textViewId, glassTextColor)
            }

            // Accent glyphs keep the tertiary hue but shift shade so they stay visible on the
            // plate: darker shade on the light plate, lighter shade on the dark plate.
            // darkenColor preserves the source alpha, so force full opacity - a translucent
            // tertianaryColor would otherwise render the glyphs faded.
            val accentShade =
                if (isWallpaperDark) ColorUtil().darkenColor(tertianaryColor, 0.45f)
                else ColorUtil().lightenColor(tertianaryColor, 0.35f)
            val accentColor = ColorUtils.setAlphaComponent(accentShade, 255)

            listOf(R.id.tx_refresh_weather).forEach { glyphId ->
                remoteViews?.setTextColor(glyphId, accentColor)
            }

            // The time-announcement glyph sits straight on the wallpaper instead of a plate and is
            // also a service indicator, so its glyph and colour are set together by the shared
            // helper: wallpaper accent while speaking, muted grey when off.
            applyTimeAnnouncementState(
                sharedPreferences.getBoolean("SPKSERVICE", false),
                isWallpaperDark
            )
        } catch (e: Exception) {
            Log.e("wallColors", "Unable to apply adaptive panel backgrounds", e)
        }
    }

    @SuppressLint("ResourceAsColor")
    private fun wallColors() {
        try {
            val metrics = widgetContext.resources.displayMetrics
            if (screenWidth == 0 || screenHeight == 0) {
                screenWidth = metrics.widthPixels
                screenHeight = metrics.heightPixels
            }

            if (ismActInitialized()) {
                mAct.windowManager.defaultDisplay.getMetrics(metrics)
                screenHeight = metrics.heightPixels
                screenWidth = metrics.widthPixels
            }

            val maxWidgetImageWidth = 360
            val widgetImageScale =
                if (screenWidth > maxWidgetImageWidth) {
                    maxWidgetImageWidth.toFloat() / screenWidth.coerceAtLeast(1)
                } else 1f
            val widgetImgWidth = Math.round(screenWidth * widgetImageScale).coerceAtLeast(1)
            val widgetImgHeight = Math.round(screenHeight * widgetImageScale).coerceAtLeast(1)

            val currentWallBitmap = if (isWallBitmapInitialized(widgetContext)) {
                wallBitmap
            } else {
                SetWallWorker.loadWallBitmap(widgetContext)
            }

            val wallpaperManager = WallpaperManager.getInstance(widgetContext)
            var wallpaperColors: WallpaperColors? = null
            try {
                wallpaperColors = wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            } catch (e: Exception) {
                Log.e("wallColors", "getWallpaperColors failed", e)
            }

            if (wallpaperColors == null && currentWallBitmap != null && !currentWallBitmap.isRecycled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        wallpaperColors = WallpaperColors.fromBitmap(currentWallBitmap)
                    } catch (e: Exception) {
                        Log.e("wallColors", "WallpaperColors.fromBitmap failed", e)
                    }
                }
            }

            if (wallpaperColors != null) {
                Log.d("wallColors", "Wallpaper colors extracted")
                primaryColor = wallpaperColors.primaryColor.toArgb()
                secondaryColor = wallpaperColors.secondaryColor?.toArgb()
                    ?: ColorUtil().lightenColor(primaryColor, 0.2f)
                tertianaryColor = wallpaperColors.tertiaryColor?.toArgb()
                    ?: ColorUtil().darkenColor(primaryColor, 0.2f)

                wallpColors.clear()
                wallpColors.add(primaryColor)
                wallpColors.add(secondaryColor)
                wallpColors.add(tertianaryColor)

                applyAdaptivePanelBackgrounds(ColorUtil().isColorDark(primaryColor))
            } else if (currentWallBitmap != null && !currentWallBitmap.isRecycled) {
                Log.d("wallColors", "Sampling dominant color from bitmap")
                primaryColor = sampleDominantColor(currentWallBitmap)
                secondaryColor = ColorUtil().lightenColor(primaryColor, 0.2f)
                tertianaryColor = ColorUtil().darkenColor(primaryColor, 0.2f)

                wallpColors.clear()
                wallpColors.add(primaryColor)
                wallpColors.add(secondaryColor)
                wallpColors.add(tertianaryColor)

                applyAdaptivePanelBackgrounds(ColorUtil().isColorDark(primaryColor))
            } else {
                Log.d("wallColors", "NULL wallpaper colors, using defaults")
                applyAdaptivePanelBackgrounds(true)
            }

            remoteViews?.setImageViewBitmap(
                R.id.imgv_player,
                createGradientBitmap(2 * widgetImgWidth, 80, primaryColor, tertianaryColor)
            )

            val wallBitmapToDraw = currentWallBitmap ?: Bitmap.createBitmap(widgetImgWidth, widgetImgHeight, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.DKGRAY)
            }

            if (!wallBitmapToDraw.isRecycled) {
                val cacheHit = cachedWidgetBackgroundBitmap != null &&
                        lastWallColorsSourceBitmap === wallBitmapToDraw &&
                        !wallBitmapToDraw.isRecycled

                if (cacheHit) {
                    remoteViews?.setImageViewBitmap(R.id.imgv_widget_layout, cachedWidgetBackgroundBitmap)
                } else {
                    scaledBitmap = Bitmap.createScaledBitmap(
                        wallBitmapToDraw,
                        widgetImgWidth,
                        widgetImgHeight,
                        true
                    )

                    if (!scaledBitmap.isRecycled) {
                        val cropX = Math.round(10 * widgetImageScale).coerceAtLeast(1)
                        val cropY = Math.round(25 * widgetImageScale).coerceAtLeast(1)
                        val cropW = (widgetImgWidth - cropX * 2).coerceAtLeast(1)
                        val cropH = (widgetImgHeight - Math.round(150 * widgetImageScale).coerceAtLeast(1)).coerceAtLeast(1)

                        if (cropX + cropW <= scaledBitmap.width && cropY + cropH <= scaledBitmap.height) {
                            val croppedBitmap = Bitmap.createBitmap(scaledBitmap, cropX, cropY, cropW, cropH)
                            val blurredBitmap = BitmapBlurHelper.blurBitmap(widgetContext, croppedBitmap)
                            val roundedDrawable = RoundedBitmapDrawableFactory.create(widgetContext.resources, blurredBitmap)
                            val finalBitmap = drawableToBitmap(widgetContext, roundedDrawable)

                            remoteViews?.setImageViewBitmap(
                                R.id.imgv_widget_layout,
                                finalBitmap
                            )

                            val previousCached = cachedWidgetBackgroundBitmap
                            cachedWidgetBackgroundBitmap = finalBitmap
                            lastWallColorsSourceBitmap = wallBitmapToDraw
                            if (previousCached != null && previousCached != finalBitmap && !previousCached.isRecycled) {
                                previousCached.recycle()
                            }

                            if (croppedBitmap != blurredBitmap) croppedBitmap.recycle()
                        }
                    }

                    if (!wallBitmapToDraw.isRecycled) {
                        blurWallBitmap = blur(widgetContext, wallBitmapToDraw)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("wallColors", "Error in wallColors", e)
        }
    }


    fun createGradientBitmap(width: Int, height: Int, startColor: Int, endColor: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Define the gradient
        val gradient = LinearGradient(
            0f,
            0f,
            0f,
            height.toFloat(),
            startColor,
            endColor,
            Shader.TileMode.CLAMP
        )

        // Use ShapeDrawable to apply the gradient
        val shapeDrawable = ShapeDrawable(RectShape())
        shapeDrawable.paint.shader = gradient
        shapeDrawable.setBounds(0, 0, width, height)

        // Draw the shape onto the canvas
        shapeDrawable.draw(canvas)

        return bitmap
    }


    private fun setSomeTwAndWallDescUI() {

        if (checkCompanionVariable()) {
            remoteViews?.setTextViewText(R.id.tx_walldesc, wD)
         //   wallColors()

            // qT may be blank or start with a space; substring(0, 1) threw
            // StringIndexOutOfBoundsException in that case.
            val firstToken = qT.trim().substringBefore(" ")
            if (firstToken.isNotEmpty()) {
                val label = firstToken.replaceFirstChar { it.uppercase() }
                val updateInfoText = when (dU) {
                    "15" -> "15 mins"
                    "60" -> "1 hour"
                    "1440" -> "1 day"
                    else -> if (dU.endsWith("min") || dU.endsWith("mins") || dU.endsWith("hour") || dU.endsWith("day")) dU else "$dU mins"
                }
                remoteViews?.setTextViewText(
                    R.id.tx_walltype_updateinfo,
                    Html.fromHtml(
                        "$label..,\t ||| \t$updateInfoText, once.\t ||| \t↺ @ $uT",
                        Html.FROM_HTML_MODE_LEGACY
                    )
                )
            }
            noRewards = sharedPreferences.getInt("noRewards", 7)

            if (noRewards > 1) {
                wallColors()
                remoteViews?.setViewVisibility(R.id.imgbtn_set, View.VISIBLE)
                remoteViews?.setViewVisibility(R.id.progressBar_cyclic_wallchange, View.INVISIBLE)
                remoteViews?.setTextViewText(R.id.tx_rewards_count, "$noRewards")
            } else {
                remoteViews?.setViewVisibility(R.id.imgbtn_set, View.INVISIBLE)
                remoteViews?.setViewVisibility(R.id.progressBar_cyclic_wallchange, View.INVISIBLE)
                remoteViews?.setTextViewText(R.id.tx_rewards_count, "\uD83D\uDC41\uFE0FAD!")
             /*   remoteViews?.setOnClickPendingIntent(
                    R.id.imgbtn_set, PendingIntent.getActivity(
                        widgetContext,
                        18,
                        Intent(widgetContext, DialogActivity::class.java).putExtra(
                            "DialogIntent",
                            "AD"
                        ),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )*/
            }

        }

    }



    @SuppressLint("ResourceAsColor", "ResourceType")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d(TAG, "onReceive: $action")

        ensureUnlockReceiver(context)
        ensureCompanionInitialized(context)

        if (action == "android.appwidget.action.APPWIDGET_ENABLED") {
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            handler.postDelayed({
                context.startActivity(Intent(context, DialogActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("DialogIntent", "Permissions"))
                makeToast(context, "Allow permissions by clicking on yellow triangles to see the Infos")

            }, 1000)
        }


        try {
            widgetContext = context.applicationContext
            ensurePrefs(widgetContext)
            newAppWidget = ComponentName(context, NewAppWidget::class.java)
            appWidM = AppWidgetManager.getInstance(context)
            i_appWidgetIds = appWidM.getAppWidgetIds(newAppWidget)
            mAppWidgetIds = i_appWidgetIds

            // Handle specific system broadcasts
            when (action) {
                Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                    // Starting a foreground service from a background broadcast can throw
                    // ForegroundServiceStartNotAllowedException; never let it escape.
                    try {
                        context.startForegroundService(Intent(context, StepsService::class.java))
                    } catch (e: Exception) {
                        Log.e(TAG, "startForegroundService(StepsService) failed", e)
                    }
                    try {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED) {
                            ActivityTransitionReceiver.requestUpdates(context)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "re-register activity transitions failed", e)
                    }
                }

                "ACTION_UPDATE_SPEED" -> {
                    val speed = intent.getDoubleExtra("EXTRA_SPEED", 0.0)
                    var speedInt = Math.round(speed).toInt()
                    if (speedInt > 180) speedInt = 0
                    speedReading = speedInt.toString()
                    if (isSharedPreferencesInitialized()) {
                        sharedPreferencesEditor.putInt("current_speed", speedInt).apply()
                    }
                    if (isAppWidMInitialized() && isAppWidgetIdsInitialized()) {
                        appWidM.notifyAppWidgetViewDataChanged(i_appWidgetIds, R.id.stack_view_activitystates)
                    }
                }

                "com.spotify.music.metadatachanged",
                "com.spotify.music.playbackstatechanged",
                "com.spotify.music.queuechanged",
                "ACTION_SPOTIFY_UPDATE" -> {
                    ensurePrefs(context)
                    val track = intent.getStringExtra("track")
                    val artist = intent.getStringExtra("artist")
                    val album = intent.getStringExtra("album")
                    if (intent.hasExtra("playing")) {
                        val isPlaying = intent.getBooleanExtra("playing", false)
                        sharedPreferencesEditor.putBoolean("spotify_is_playing", isPlaying).apply()
                    }
                    if (!track.isNullOrBlank()) {
                        sharedPreferencesEditor.putString("spotify_track", track).apply()
                    }
                    if (!artist.isNullOrBlank()) {
                        sharedPreferencesEditor.putString("spotify_artist", artist).apply()
                    }
                    if (!album.isNullOrBlank()) {
                        sharedPreferencesEditor.putString("spotify_album", album).apply()
                    }
                }
            }

            // Standard AppWidgetProvider handling
            super.onReceive(context, intent)

            // For custom actions and speed updates, perform a unified UI refresh.
            // Standard actions like ACTION_APPWIDGET_UPDATE are already handled by onUpdate
            // via super.onReceive.
            if (action !in STANDARD_WIDGET_ACTIONS) {
                ensureRemoteViews(context)
                getScreenDimens()
                setUI()
                handleIntentActions(intent)
                remoteViews?.let {
                    appWidM.updateAppWidget(newAppWidget, it)
                    if (isAppWidgetIdsInitialized() && i_appWidgetIds.isNotEmpty()) {
                        appWidM.notifyAppWidgetViewDataChanged(i_appWidgetIds, R.id.stack_view_stocks)
                        appWidM.notifyAppWidgetViewDataChanged(i_appWidgetIds, R.id.stack_view_activitystates)
                    }
                }
            }
        } catch (e: Exception) {
            // An exception escaping a BroadcastReceiver crashes the hosting process.
            Log.e(TAG, "onReceive($action) failed", e)
        }
    }

    @SuppressLint("InflateParams", "ResourceAsColor")

    private fun handleIntentActions(intent: Intent) {
        val action = intent.action ?: return
        ensureCompanionInitialized(widgetContext)

        when (action) {

            "ACTION_STOCK_CLICK" -> {
                val dialogType = intent.getStringExtra("DialogIntent") ?: "AddAnotherStock"
                val dialogIntent = Intent(widgetContext, DialogActivity::class.java).apply {
                    putExtra("DialogIntent", dialogType)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    widgetContext.startActivity(dialogIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch DialogActivity from stock click", e)
                }
            }

            "ACTION_ACTIVITY_STACK_CLICK", "5053" -> {
                val clickType = intent.getStringExtra("click_type") ?: "CARD_CLICK"
                val position = intent.getIntExtra("position", -1)

                when (clickType) {
                    "STEPS_INFO" -> {
                        val dialogIntent = Intent(widgetContext, DialogActivity::class.java).apply {
                            putExtra("DialogIntent", "stepsInfo")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            widgetContext.startActivity(dialogIntent)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to launch stepsInfo dialog from stack click", e)
                        }
                    }
                    "SPEED_INFO" -> {
                        val dialogIntent = Intent(widgetContext, DialogActivity::class.java).apply {
                            putExtra("DialogIntent", "SPEED")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            widgetContext.startActivity(dialogIntent)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to launch SPEED dialog from stack click", e)
                        }
                    }
                    "WATER_INCREMENT" -> {
                        val currentCount = sharedPreferences.getInt("waterCountToday", 0)
                        sharedPreferencesEditor.putInt("waterCountToday", currentCount + 1).apply()
                        makeToast(widgetContext, "💧 Water added: ${currentCount + 1}")
                        setUI()
                        remoteViews?.let { appWidM.updateAppWidget(newAppWidget, it) }
                        if (isAppWidgetIdsInitialized()) {
                            appWidM.notifyAppWidgetViewDataChanged(i_appWidgetIds, R.id.stack_view_activitystates)
                        }
                    }
                    else -> {
                        val dialogType = when (position) {
                            0 -> "waterCountInfo"
                            1 -> "stepsInfo"
                            2 -> "SPEED"
                            else -> "activitiesInfo"
                        }
                        val dialogIntent = Intent(widgetContext, DialogActivity::class.java).apply {
                            putExtra("DialogIntent", dialogType)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        try {
                            widgetContext.startActivity(dialogIntent)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to launch activity dialog from stack click", e)
                        }
                    }
                }
            }


            LOC_P_REQ -> {
                    requestFeaturePermission(widgetContext, FeaturePermission.PLACE_INFO)
            }
            NOT_P_REQ -> {
                requestFeaturePermission(widgetContext, FeaturePermission.NOTIFICATIONS)
            }
            APP_USAGE_P_REQ -> {
                requestFeaturePermission(widgetContext, FeaturePermission.USAGE_STATS)

                var attempts = 0
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                handler.post(object : Runnable {
                    override fun run() {
                        attempts++
                        if (hasFeaturePermission(widgetContext, FeaturePermission.USAGE_STATS)) {
                            val intent = Intent(widgetContext, DialogActivity::class.java).apply {
                                putExtra("DialogIntent", "screenTimeInfoWithoutDialog")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            widgetContext.startActivity(intent)
                            remoteViews?.setViewVisibility(R.id.tx_scrtime_permission_hint, View.GONE)
                        } else if (attempts < 10) {
                            handler.postDelayed(this, 1000)
                        }
                    }
                })
            }
            ACT_RECOGNITION_P_REQ -> {
                sharedPreferencesEditor.putBoolean("activitiesORcontrols", true).apply()
                requestFeaturePermission(widgetContext, FeaturePermission.STEPS)
            }
            C_CLICKED -> {
                val intentContacts = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                intentContacts.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                widgetContext.startActivity(intentContacts)
            }
            DIAL_CLICK -> {
                val intentDial = Intent(Intent.ACTION_DIAL).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    widgetContext.startActivity(intentDial)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to open dialer", e)
                }
            }
            ACTINFO_CLICK -> {
                val actState = presentActivityState.ifBlank { "STILL" }
                sharedPreferencesEditor.putBoolean("activitiesORcontrols", true)
                    .putString("displayedAct", actState)
                    .apply()
                remoteViews?.setViewVisibility(R.id.stack_view_activitystates, View.VISIBLE)
                remoteViews?.setViewVisibility(R.id.rl_controls, View.GONE)
                if (actState == "STILL")
                    remoteViews?.setDisplayedChild(R.id.stack_view_activitystates, 0)
                else if (actState == "TRAVEL")
                    remoteViews?.setDisplayedChild(R.id.stack_view_activitystates, 2)
                else remoteViews?.setDisplayedChild(R.id.stack_view_activitystates, 1)
                updateActivityUi(remoteViews, true)
            }
            NEXT_STATE -> {
                val displayedAct = sharedPreferences.getString("displayedAct", presentActivityState)
                val next = when (displayedAct) {
                    "STILL" -> "WALKING"
                    "WALKING" -> "RUNNING"
                    "RUNNING" -> "CYCLING"
                    "CYCLING" -> "TRAVEL"
                    else -> "STILL"
                }
                sharedPreferencesEditor.putString("displayedAct", next).apply()
                remoteViews?.apply {
                    setViewVisibility(R.id.rl_still, if (next == "STILL") View.VISIBLE else View.GONE)
                    setViewVisibility(R.id.rl_active, if (next == "WALKING" || next == "RUNNING" || next == "CYCLING") View.VISIBLE else View.GONE)
                    setViewVisibility(R.id.rl_speed, if (next == "TRAVEL") View.VISIBLE else View.GONE)
                }
            }
            PREV_STATE -> {
                val displayedAct = sharedPreferences.getString("displayedAct", presentActivityState)
                val prev = when (displayedAct) {
                    "STILL" -> "TRAVEL"
                    "TRAVEL" -> "CYCLING"
                    "CYCLING" -> "RUNNING"
                    "RUNNING" -> "WALKING"
                    else -> "STILL"
                }
                sharedPreferencesEditor.putString("displayedAct", prev).apply()
                remoteViews?.apply {
                    setViewVisibility(R.id.rl_still, if (prev == "STILL") View.VISIBLE else View.GONE)
                    setViewVisibility(R.id.rl_active, if (prev == "WALKING" || prev == "RUNNING" || prev == "CYCLING") View.VISIBLE else View.GONE)
                    setViewVisibility(R.id.rl_speed, if (prev == "TRAVEL") View.VISIBLE else View.GONE)
                }
            }
            CLOSE_ACTIVITIES -> {
                sharedPreferencesEditor.putBoolean("activitiesORcontrols", false).apply()
                remoteViews?.setViewVisibility(R.id.rl_controls, View.VISIBLE)
                updateActivityUi(remoteViews, false)
            }
            ASSISTIVE_TOUCH -> {
                val current = sharedPreferences.getBoolean("rlControls", false)
                sharedPreferencesEditor.putBoolean("rlControls", !current).apply()
                val show = !current

                if (show) {
                    sharedPreferencesEditor.putBoolean("activitiesORcontrols", false).apply()
                    updateActivityUi(remoteViews, false)
                } else {
                    val hasSteps = hasFeaturePermission(widgetContext, FeaturePermission.STEPS)
                    if (hasSteps) {
                        sharedPreferencesEditor.putBoolean("activitiesORcontrols", true).apply()
                        updateActivityUi(remoteViews, true)
                    }
                }
            }
            TODO_CLICK -> makeToast(widgetContext, "inc")
            TIME_CLICK -> {
                val mClockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                widgetContext.startActivity(mClockIntent)
            }
            DATE_CLICK -> {
                val startMillis = System.currentTimeMillis()
                val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                ContentUris.appendId(builder, startMillis)
                val intentCalendar = Intent(Intent.ACTION_VIEW).setData(builder.build())
                intentCalendar.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                widgetContext.startActivity(intentCalendar)
            }
            STEPS_CLICK -> {
                // Without ACTIVITY_RECOGNITION the count is always 0, so ask for it
                // here – at the moment the user shows interest in the steps tile.
                if (!hasFeaturePermission(widgetContext, FeaturePermission.STEPS)) {
                    requestFeaturePermission(widgetContext, FeaturePermission.STEPS)
                    return
                }
                makeToast(widgetContext, "$stepsToday ~ " + String.format("%.1f", stepsToday * 74f / 100000f) + " Km")
                remoteViews?.setTextViewText(R.id.tx_act_count, "$stepsToday")
                widgetContext.startActivity(Intent(widgetContext, DialogActivity::class.java)
                    .putExtra("DialogIntent", "stepsInfo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            NEXT_ACT_CLICK -> {
                makeToast(widgetContext, "  $presentActivityState")
                widgetContext.startActivity(Intent(widgetContext, DialogActivity::class.java)
                    .putExtra("DialogIntent", "activitiesInfo").setFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            BATTERY_INFO -> {
                val powerUsageIntent = Intent("android.intent.action.POWER_USAGE_SUMMARY")
                if (powerUsageIntent.resolveActivity(widgetContext.packageManager) != null) {
                    powerUsageIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    widgetContext.startActivity(powerUsageIntent)
                }
            }
            SPEED_CHECK -> {
                if (!hasFeaturePermission(widgetContext, FeaturePermission.PLACE_INFO)) {
                    requestFeaturePermission(widgetContext, FeaturePermission.PLACE_INFO)
                    return
                }
                if (isMyServiceRunning(widgetContext, SpeedService::class.java)) {
                    if (widgetContext.stopService(Intent(widgetContext, SpeedService::class.java))) {
                        makeToast(widgetContext, "  ⃠  ")
                        presentActivityState = "STILL"
                        if (isSharedPreferencesInitialized()) {
                            sharedPreferencesEditor.putString("presentActivityState", "STILL").putInt("current_speed", 0).apply()
                        }
                    }
                } else {
                    val baseTime = SystemClock.elapsedRealtime()
                    presentActivityState = "TRAVEL"
                    if (isSharedPreferencesInitialized()) {
                        sharedPreferencesEditor.putString("presentActivityState", "TRAVEL")
                            .putLong("speedChr", baseTime)
                            .putLong("speed_trip_start_time", baseTime)
                            .apply()
                    }
                    try {
                        widgetContext.startForegroundService(Intent(widgetContext, SpeedService::class.java))
                    } catch (e: Exception) {
                        Log.e(TAG, "startForegroundService(SpeedService) failed", e)
                    }
                }
                ensureRemoteViews(widgetContext)
                getScreenDimens()
                setUI()
                remoteViews?.let { appWidM.updateAppWidget(newAppWidget, it) }
                if (isAppWidgetIdsInitialized()) {
                    appWidM.notifyAppWidgetViewDataChanged(i_appWidgetIds, R.id.stack_view_activitystates)
                }
            }
            GET_WEATHER -> {
                // cityLat/cityLng are only meaningful with location access, otherwise the
                // spinner would spin forever – ask for the permission instead.
                if (!hasFeaturePermission(widgetContext, FeaturePermission.PLACE_INFO)) {
                    requestFeaturePermission(widgetContext, FeaturePermission.PLACE_INFO)
                    return
                }
                remoteViews?.setViewVisibility(R.id.progressBar_cyclic_weather, View.VISIBLE)
                remoteViews?.setViewVisibility(R.id.tx_refresh_weather, View.INVISIBLE)
                appWidM.updateAppWidget(newAppWidget, remoteViews)
                StepsService.getWeatherData(LatLng(cityLat, cityLng))
            }
            PLACE_CLICK -> {
                 if (!isLocationEnabled(widgetContext)) {
                    val locIntent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    widgetContext.startActivity(locIntent)
                } else {

                    if (cityname.isNotBlank())
                        remoteViews?.setTextViewText(R.id.tx_place, cityname)
               //     else remoteViews?.setTextViewText(R.id.tx_place, "fetching..,")
                }
            }
            SCRTIME_CLICK -> {
                if (!hasFeaturePermission(widgetContext, FeaturePermission.USAGE_STATS)) {
                    requestFeaturePermission(widgetContext, FeaturePermission.USAGE_STATS)
                } else {
                    val intent = Intent(widgetContext, DialogActivity::class.java).apply {
                        putExtra("DialogIntent", "screenTimeInfo")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    widgetContext.startActivity(intent)
                }
            }
            WEATHER_CLICK -> {
                if (!hasFeaturePermission(widgetContext, FeaturePermission.PLACE_INFO)) {
                    requestFeaturePermission(widgetContext, FeaturePermission.PLACE_INFO)
                } else if (!isLocationEnabled(widgetContext)) {
                    val locIntent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    widgetContext.startActivity(locIntent)
                } else {
                    makeToast(widgetContext, "Weather: $tempC $tempKind")
                }
            }
            PLAYPAUSE_CLICK -> {
                if (boolMusicServiceRunning || (mMediaPlayer?.isPlaying == true)) {
                    try {
                        mMediaPlayer?.let {
                            if (it.isPlaying) {
                                it.pause()
                                remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.play_m)
                            } else {
                                it.play()
                                remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.pause_m)
                            }
                        } ?: startMusicActivity(songIndex)
                    } catch (ex: Exception) {
                        remoteViews?.setTextViewText(R.id.tx_runner, ex.message)
                        startMusicActivity(0)
                    }
                } else if (isSpotifyInstalled(widgetContext)) {
                    ensurePrefs(widgetContext)
                    toggleSpotifyPlayback(widgetContext)
                    val currentPlaying = sharedPreferences.getBoolean("spotify_is_playing", false)
                    val newPlaying = !currentPlaying
                    sharedPreferencesEditor.putBoolean("spotify_is_playing", newPlaying).apply()
                    if (newPlaying) {
                        remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.pause_m)
                    } else {
                        remoteViews?.setImageViewResource(R.id.imgbtn_playpause, R.drawable.play_m)
                    }
                    appWidM.updateAppWidget(newAppWidget, remoteViews)
                } else {
                    startMusicActivity(songIndex)
                }
            }
            P_THUMBNAIL_CLICK -> {
                widgetContext.startActivity(Intent(widgetContext, DialogActivity::class.java)
                    .putExtra("DialogIntent", "SongCover").setFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            FAB_SHARE -> {
                val inflater = widgetContext.getSystemService(Context.LAYOUT_INFLATER_SERVICE) as? LayoutInflater
                if (inflater != null) {
                    val appWidgetView = inflater.inflate(R.layout.new_app_widget, null)
                    val measureW = screenWidth.coerceAtLeast(1)
                    val measureH = (screenHeight - 725).coerceAtLeast(1)
                    appWidgetView.measure(
                        View.MeasureSpec.makeMeasureSpec(measureW, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(measureH, View.MeasureSpec.EXACTLY)
                    )
                    appWidgetView.layout(0, 0, appWidgetView.measuredWidth, appWidgetView.measuredHeight)

                    // view.width/height are 0 for a detached, manually measured view, which made
                    // Bitmap.createBitmap() throw "width and height must be > 0".
                    val bmpW = appWidgetView.measuredWidth.coerceAtLeast(1)
                    val bmpH = appWidgetView.measuredHeight.coerceAtLeast(1)
                    var bitmapWidget = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    appWidgetView.draw(Canvas(bitmapWidget))
                    bitmapWidget = Bitmap.createScaledBitmap(
                        bitmapWidget,
                        Math.round(bmpW * 0.5f).coerceAtLeast(1),
                        Math.round(bmpH * 0.5f).coerceAtLeast(1),
                        true
                    )
                    Thread { shareBitmap(bitmapWidget) }.start()
                }
            }
            WIFI_AUTO -> {
                widgetContext.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            TORCH_STATE -> {
                if (widgetContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
                    val cameraManager = widgetContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                    try {
                        // cameraIdList[0] threw ArrayIndexOutOfBoundsException on devices that
                        // report the flash feature but expose no camera ids.
                        val cameraId = cameraManager?.cameraIdList?.firstOrNull()
                        if (cameraId != null) {
                            val isTorchOn = sharedPreferences.getBoolean("Torch", false)
                            cameraManager.setTorchMode(cameraId, !isTorchOn)
                            remoteViews?.setImageViewResource(R.id.menu_torch, if (isTorchOn) R.drawable.torch_off else R.drawable.torch_on)
                            sharedPreferencesEditor.putBoolean("Torch", !isTorchOn).apply()
                        }
                    } catch (ex: Exception) {
                        remoteViews?.setTextViewText(R.id.tx_runner, ex.message)
                    }
                }
            }
            STEPS_NOW -> {
                boolNewLap = !boolNewLap
                sharedPreferencesEditor.putBoolean("newLap", boolNewLap).apply()
            }
            LOCK_PHONE -> {
                if (isAccessibilityServiceEnabled(widgetContext, LockAccessibilityService::class.java)) {
                    LockAccessibilityService.lockScreenAccessibility(widgetContext)
                } else {
                    widgetContext.startActivity(Intent(widgetContext, DialogActivity::class.java)
                        .putExtra("DialogIntent", "AccessibilityPermDialog").setFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            SET_CLICKED -> {
                val isWallConfigured = sharedPreferences.getBoolean("isWallpaperConfigured", false)
                if (!isWallConfigured) {
                    val currentVisibility = sharedPreferences.getBoolean("showWallpaperConfigUI", false)
                    val newVisibility = !currentVisibility
                    sharedPreferencesEditor.putBoolean("showWallpaperConfigUI", newVisibility).apply()
                    remoteViews?.setViewVisibility(R.id.rl_wallpaper_config, if (newVisibility) View.VISIBLE else View.GONE)
                    if (newVisibility) {
                        updateWallpaperConfigUi(remoteViews)
                    }
                } else {
                    noRewards = sharedPreferences.getInt("noRewards", 7)
                    if (noRewards > 1) {
                        sharedPreferencesEditor.putInt("noRewards", --noRewards).apply()
                        sharedPreferencesEditor.putBoolean("boolWallSet", true).apply()
                        Thread { SetWallWorker.setWall(true, widgetContext, showProgress = true) }.start()
                        getPredictedAppsForCurrentTimeWindow(widgetContext)
                    }
                }
            }
            WALL_OPEN_CONFIG -> {
                sharedPreferencesEditor.putBoolean("showWallpaperConfigUI", true).apply()
                remoteViews?.setViewVisibility(R.id.rl_wallpaper_config, View.VISIBLE)
                remoteViews?.setViewVisibility(R.id.rl_wallpaper_post_tap_strip, View.GONE)
                updateWallpaperConfigUi(remoteViews)
                remoteViews?.let { appWidM.updateAppWidget(newAppWidget, it) }
            }
            WALL_CONFIG_CLOSE -> {
                sharedPreferencesEditor.putBoolean("showWallpaperConfigUI", false).apply()
                remoteViews?.setViewVisibility(R.id.rl_wallpaper_config, View.GONE)
                remoteViews?.let { appWidM.updateAppWidget(newAppWidget, it) }
            }
            WALL_CONFIG_REFRESH -> {
                Thread { SetWallWorker.setWall(true, widgetContext, showProgress = true) }.start()
            }
            WALL_MODE_STATIC -> {
                sharedPreferencesEditor.putString("wallpaper_type", "static").apply()
                updateWallpaperConfigUi(remoteViews)
                WallService.notifyWallpaperUpdated()
            }
            WALL_MODE_LIVE -> {
                val currentStyle = sharedPreferences.getString("wallpaper_live_style", "cinematic") ?: "cinematic"
                sharedPreferencesEditor.putString("wallpaper_type", "live")
                    .putString("wallpaper_live_style", currentStyle).apply()
                updateWallpaperConfigUi(remoteViews)
                WallService.notifyWallpaperUpdated()
            }
            WALL_MODE_PIXELATE -> {
                sharedPreferencesEditor.putString("wallpaper_type", "live")
                    .putString("wallpaper_live_style", "pixelate").apply()
                updateWallpaperConfigUi(remoteViews)
                WallService.notifyWallpaperUpdated()
            }
            WALL_MODE_CINEMATIC -> {
                sharedPreferencesEditor.putString("wallpaper_type", "live")
                    .putString("wallpaper_live_style", "cinematic").apply()
                updateWallpaperConfigUi(remoteViews)
                WallService.notifyWallpaperUpdated()
            }
            WALL_TARGET_HOME -> {
                applyWallpaperTarget("home")
            }
            WALL_TARGET_LOCK -> {
                applyWallpaperTarget("lock")
            }
            WALL_TARGET_BOTH -> {
                applyWallpaperTarget("both")
            }
            A_CLICKED -> {
                widgetContext.startActivity(Intent(widgetContext, AppsActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PS_CLICK -> {
                widgetContext.packageManager.getLaunchIntentForPackage("com.android.vending")?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    widgetContext.startActivity(it)
                }
            }
            Time_A_CLICKED -> {
                if (!hasFeaturePermission(widgetContext, FeaturePermission.NOTIFICATIONS)) {
                    requestFeaturePermission(widgetContext, FeaturePermission.NOTIFICATIONS)
                    return
                } else {
                    val current = sharedPreferences.getBoolean("SPKSERVICE", false)
                    val speakIntent = Intent(widgetContext, SpeakService::class.java)
                    if (!current) {
                        widgetContext.startService(speakIntent)
                        applyTimeAnnouncementState(true, ColorUtil().isColorDark(primaryColor))
                        sharedPreferencesEditor.putBoolean("SPKSERVICE", true).apply()
                        makeToast(
                            widgetContext,
                            "Incoming notifications and hour changes will be read out loud."
                        )
                    } else {
                        widgetContext.stopService(speakIntent)
                        applyTimeAnnouncementState(false, ColorUtil().isColorDark(primaryColor))
                        sharedPreferencesEditor.putBoolean("SPKSERVICE", false).apply()
                    }
                }
            }
            ADD_TODO_CLICK -> makeToast(widgetContext, "Add Todo Clicked!")
            WATER_REMINDER_CLICK -> {
                val waterCount = sharedPreferences.getInt("waterCountToday", 0) + 1
                sharedPreferencesEditor.putInt("waterCountToday", waterCount).apply()
                remoteViews?.setTextViewText(R.id.tx_water_count, waterCount.toString())
                if (presentActivityState == "STILL")
                remoteViews?.setTextViewText(R.id.tx_act_count, waterCount.toString() + "\uD800\uDCEF")
            }

            APP1_CLICK -> launchPredictedAppAt(0)
            APP2_CLICK -> launchPredictedAppAt(1)
            APP3_CLICK -> launchPredictedAppAt(2)
            APP4_CLICK -> launchPredictedAppAt(3)
            APP5_CLICK -> launchPredictedAppAt(4)
        }
    }





    private fun startMusicActivity(songIndex: Int) {
        val intentMusic = Intent(widgetContext, MusicActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra("songIndex", songIndex)
        try {
            widgetContext.startActivity(intentMusic)
        } catch (e: Exception) {
            Log.e(TAG, "startMusicActivity failed", e)
        }
    }







    @SuppressLint("ResourceAsColor")

    fun getPreciseEnergyCounter(context: Context) {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return

        // getLongProperty() returns Integer.MIN_VALUE for unsupported properties, which produced
        // a nonsensical label and a negative ProgressBar value.
        val raw = batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val energy = if (raw in 0..100) raw.toInt() else 0

        remoteViews?.setTextViewText(R.id.tx_battery, energy.toString())
        remoteViews?.setProgressBar(R.id.progressBar_battery, 100, energy, false)

        val greenColor =
            ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.holo_green_light))
        val redColor =
            ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.holo_red_light))
        val amberColor =
            ColorStateList.valueOf(ContextCompat.getColor(context, android.R.color.holo_orange_light))

        if (energy > 70) {
            setColorStateList(greenColor)
            remoteViews?.setTextColor(
                R.id.tx_battery,
                ContextCompat.getColor(context, android.R.color.holo_green_dark)
            )
        } else if (energy < 30) {
            setColorStateList(redColor)
            remoteViews?.setTextColor(
                R.id.tx_battery,
                ContextCompat.getColor(context, android.R.color.holo_red_dark)
            )
        } else {
            setColorStateList(amberColor)
            remoteViews?.setTextColor(
                R.id.tx_battery,
                ContextCompat.getColor(context, android.R.color.holo_orange_dark)
            )
        }
    }

    private fun setColorStateList(color: ColorStateList) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            remoteViews?.setColorStateList(
                R.id.progressBar_battery,
                "setProgressTintList",
                color
            )
        } else {
            // Fallback for Android 11 and below (e.g., using a solid int color if applicable)
          //yet2impl  remoteViews?.setInt(R.id.progressBar_battery, "setTint", color)
        }
    }

    fun isWifiEnabled(context: Context): Boolean {
        // The unchecked `as WifiManager` cast threw instead of producing null, making the
        // former null-check dead code.
        val wifiManager =
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        return wifiManager?.isWifiEnabled == true
    }



    private fun shareBitmap(bitmapWidget: Bitmap) {

        val cachePath = File(widgetContext.cacheDir, "images")
        if (!cachePath.exists() && !cachePath.mkdirs()) {
            showException("Unable to create cache directory for sharing")
            return
        }
        val imageFile = File(cachePath, "image_to_share.png")

        try {
            // use {} guarantees the stream is closed even when compress() throws.
            FileOutputStream(imageFile).use { outputStream ->
                bitmapWidget.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                outputStream.flush()
            }
        } catch (ex: Exception) {
            showException(ex.message.toString())
            return  // Handle the error appropriately
        }

        try {
            // getUriForFile() throws IllegalArgumentException if the file is outside the
            // paths declared for the provider, and the chooser can fail on its own.
            val contentUri = FileProvider.getUriForFile(
                widgetContext,
                widgetContext.packageName + ".fileprovider",
                imageFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND)
                .setType("image/*")
                .putExtra(Intent.EXTRA_STREAM, contentUri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) // Grant temporary read permission

            widgetContext.startActivity(
                Intent.createChooser(shareIntent, "Share Image Using")
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (ex: Exception) {
            showException(ex.message.toString())
        }
    }




    fun isAccessibilityServiceEnabled(
        context: Context,
        service: Class<out AccessibilityService?>
    ): Boolean {
        val am: AccessibilityManager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices: List<AccessibilityServiceInfo> =
            am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)

        for (enabledService in enabledServices) {
            val enabledServiceInfo: ServiceInfo = enabledService.resolveInfo.serviceInfo
            if (enabledServiceInfo.packageName.equals(context.packageName) && enabledServiceInfo.name.equals(
                    service.name
                )
            ) return true
        }

        return false
    }

    fun dialPhoneNumber(context: Context, phoneNumber: String) {
        if (phoneNumber.isBlank()) return

        // ACTION_CALL throws SecurityException without the CALL_PHONE runtime permission;
        // ACTION_DIAL needs none, so use it as the fallback.
        val canCall = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val intent = Intent(if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL).apply {
            data = Uri.fromParts("tel", phoneNumber, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "dialPhoneNumber failed", e)
        }
    }


    /**
     * True when every runtime permission backing [feature] is granted.
     * An empty group (permission not applicable on this API level) counts as granted.
     */
    private fun hasFeaturePermission(context: Context, feature: FeaturePermission): Boolean {
        return when (feature) {
            FeaturePermission.USAGE_STATS -> UsageStatsChecker().hasUsageStatsPermission(context)
            FeaturePermission.NOTIFICATIONS -> isNotificationListenerPermissionGranted(context)
            else -> feature.permissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    private fun isNotificationListenerPermissionGranted(context: Context): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
        val componentName = ComponentName(context, NotificationService::class.java)
        return enabledListeners?.contains(componentName.flattenToString()) ?: false
    }

    /**
     * A widget cannot request runtime permissions itself, so bounce through
     * MainActivity, which shows the rationale and the system dialog for just
     * this one feature.
     */
    private fun requestFeaturePermission(context: Context, feature: FeaturePermission) {
        try {
            context.startActivity(
                Intent(context, DialogActivity::class.java)
                    .putExtra("requestFeature", feature.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            // Must never escape a BroadcastReceiver – that kills the widget host.
            Log.e(TAG, "requestFeaturePermission(${feature.name}) failed", e)
        }
    }


    private fun getOrUpdatePredictedApps(forceRefresh: Boolean = false): ArrayList<AppPrediction> {
        val preds = getPredictedAppsForCurrentTimeWindow(widgetContext, forceRefresh)
        try {
            MainActivity.predictedApps = preds
        } catch (_: Exception) {}
        return preds
    }

    private fun launchPredictedAppAt(index: Int) {
        val preds = getOrUpdatePredictedApps(forceRefresh = false)
        if (index in 0 until preds.size) {
            launchApp(widgetContext, preds[index].packageName)
        }
    }

    private fun launchApp(context: Context, pkgName: String) {
        // getLaunchIntentForPackage() returns null for packages with no launcher activity,
        // so the previous !! threw NullPointerException.
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkgName)
        if (launchIntent == null) {
            Log.w(TAG, "No launch intent for $pkgName")
            return
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(launchIntent)
        } catch (e: Exception) {
            Log.e(TAG, "launchApp($pkgName) failed", e)
        }
    }


    private fun readApps() {
        if (!isSharedPreferencesInitialized()) return

        val response: String = sharedPreferences.getString("MUA", "").orEmpty()
        if (response.isNotEmpty()) {
            try {
                // fromJson() throws JsonSyntaxException on corrupt prefs payloads; the old
                // List<App?> token also allowed null elements that NPE'd downstream.
                val parsed: ArrayList<App>? = Gson().fromJson(
                    response,
                    object : TypeToken<ArrayList<App>>() {}.type
                )
                if (parsed != null) {
                    choosenApps = ArrayList(parsed.filterNotNull())
                }
            } catch (ex: Exception) {
                Log.e(TAG, "readApps: unable to parse stored apps", ex)
            }
        }

        sortApps(choosenApps)

        appIndex = 0

    }


    private fun sortApps(apps: List<App>) {
        try {
            // Collections.sort() throws UnsupportedOperationException on immutable lists and
            // ConcurrentModificationException if another thread mutates choosenApps.
            Collections.sort(apps) { p0, p1 -> p1.usage.compareTo(p0.usage) }
        } catch (ex: Exception) {
            Log.e(TAG, "sortApps failed", ex)
        }
    }


    private fun showAppsDialog(context: Context) {

        context.startActivity(
            Intent(
                context,
                AppChooserDialog::class.java
            ).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )

    }


    protected fun getPendingSelfIntent(context: Context?, action: String?): PendingIntent {
        val intent = Intent(context, javaClass)
        intent.setAction(action)
        val requestCode = action?.hashCode() ?: 0
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {

        private var adaptersConfigured = false

        fun getSafeChronometerBase(storedBase: Long, accumulatedDuration: Long, isActive: Boolean): Long {
            val now = SystemClock.elapsedRealtime()
            val safeAccumulated = accumulatedDuration.coerceAtLeast(0L)
            if (isActive) {
                if (storedBase in 1..now && (now - storedBase) <= 86400000L) {
                    return storedBase
                }
                return (now - safeAccumulated).coerceAtMost(now)
            } else {
                return (now - safeAccumulated).coerceAtMost(now)
            }
        }

        fun formatDuration(millis: Long): String {
            val safeMillis = millis.coerceAtLeast(0L)
            val seconds = (safeMillis / 1000) % 60
            val minutes = (safeMillis / (1000 * 60)) % 60
            val hours = (safeMillis / (1000 * 60 * 60))
            return if (hours > 0) {
                String.format("%02dh %02dm", hours, minutes)
            } else {
                String.format("%02dm %02ds", minutes, seconds)
            }
        }

        var cachedStreetBitmap: Bitmap? = null
        var cachedMapBitmap: Bitmap? = null

        fun saveStreetBitmapToFile(context: Context, bitmap: Bitmap) {
            try {
                val file = java.io.File(context.filesDir, "street_icon.png")
                java.io.FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Error saving street bitmap to file", e)
            }
        }

        fun loadStreetBitmapFromFile(context: Context): Bitmap? {
            return try {
                val file = java.io.File(context.filesDir, "street_icon.png")
                if (file.exists()) {
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                } else null
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Error loading street bitmap from file", e)
                null
            }
        }

        fun saveMapBitmapToFile(context: Context, bitmap: Bitmap) {
            try {
                val file = java.io.File(context.filesDir, "map_icon.png")
                java.io.FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Error saving map bitmap to file", e)
            }
        }

        fun loadMapBitmapFromFile(context: Context): Bitmap? {
            return try {
                val file = java.io.File(context.filesDir, "map_icon.png")
                if (file.exists()) {
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                } else null
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Error loading map bitmap from file", e)
                null
            }
        }

        fun updateStreetBitmap(context: Context, bitmap: Bitmap) {
            try {
                if (bitmap.isRecycled) return
                val width = bitmap.width
                val height = bitmap.height
                if (width <= 0 || height <= 0) return

                val size = Math.min(width, height)
                val x = (width - size) / 2
                val y = (height - size) / 2
                val cropped = Bitmap.createBitmap(bitmap, x, y, size, size)
                val scaledBitmap = Bitmap.createScaledBitmap(cropped, 250, 250, true)

                cachedStreetBitmap = scaledBitmap
                saveStreetBitmapToFile(context, scaledBitmap)

                ensureCompanionInitialized(context)
                if (isAppWidMInitialized()) {
                    if (remoteViews == null) {
                        remoteViews = RemoteViews(context.packageName, R.layout.new_app_widget)
                        ensureStacks(context)
                    }
                    remoteViews?.setImageViewBitmap(R.id.imgv_street_icon, scaledBitmap)
                    if (::newAppWidget.isInitialized) {
                        appWidM.updateAppWidget(newAppWidget, remoteViews)
                        if (isAppWidgetIdsInitialized()) {
                            appWidM.updateAppWidget(i_appWidgetIds, remoteViews)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Error updating street icon bitmap in widget", e)
            }
        }
        private var unlockReceiver: BroadcastReceiver? = null
        var penNote: String = ""
        lateinit var blurWallBitmap: Bitmap
        lateinit var i_appWidgetIds: IntArray
        lateinit var gpBitmap: Bitmap
        var totalScreenTimeInHours: Long = 0
        lateinit var wD: String
        lateinit var qT: String
        lateinit var uT: String
        lateinit var dU: String

        lateinit var formattedDate: String
        lateinit var timeOfDay: String
        var timelyWish: String = ""
        var gpName: String = ""
        var hashSetAppUsage: HashSet<AppUsage> = HashSet()
        lateinit var dayOfTheWeek: String
        var vpStepsPos: Int = 0
        var noRewards: Int = 0
        var tW: String = "..."
        lateinit var appWidM: AppWidgetManager
        lateinit var mAppWidgetIds: IntArray

        fun calculateCaloriesFromSteps(steps: Int, weightKg: Double, heightCm: Double): Double {
            if (steps <= 0 || weightKg <= 0.0 || heightCm <= 0.0) return 0.0

            val strideLengthCm = heightCm * 0.414
            val distanceKm = (steps * strideLengthCm) / 100_000.0
            val distanceMiles = distanceKm * 0.621371
            val weightLbs = weightKg * 2.20462
            val caloriesPerMilePerLb = 0.57

            return distanceMiles * weightLbs * caloriesPerMilePerLb
        }

        fun calculateBmr(weightKg: Double, heightCm: Double): Double {
            return (10.0 * weightKg) + (6.25 * heightCm) - 78.0
        }

        fun calculateBaselineMaintenance(weightKg: Double, heightCm: Double): Int {
            val bmr = calculateBmr(weightKg, heightCm)
            return (bmr * 1.2).toInt()
        }

        fun calculateCalorieSummary(context: Context, foodCalories: Int, steps: Int): CalorieSummary {
            val prefs = context.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
            val weightKg = prefs.getInt("userWeightKg", 70).toDouble()
            val heightCm = prefs.getInt("userHeightCm", 170).toDouble()

            val baselineMaintenance = calculateBaselineMaintenance(weightKg, heightCm)
            val stepCalories = calculateCaloriesFromSteps(steps, weightKg, heightCm).toInt()
            val totalExpenditure = baselineMaintenance + stepCalories
            val netDeficit = totalExpenditure - foodCalories

            val weightGrams = (kotlin.math.abs(netDeficit) / 7.7f).toInt()
            val deficitText = if (netDeficit >= 0) {
                "Deficit: ${netDeficit} kcal (~${weightGrams}g loss)"
            } else {
                "Surplus: ${-netDeficit} kcal (~${weightGrams}g gain)"
            }

            return CalorieSummary(
                foodCalories = foodCalories,
                stepCalories = stepCalories,
                baselineMaintenance = baselineMaintenance,
                totalExpenditure = totalExpenditure,
                netDeficit = netDeficit,
                deficitText = deficitText
            )
        }

        fun sampleDominantColor(bitmap: Bitmap): Int {
            if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
                return Color.parseColor("#FF01579B")
            }
            var redSum = 0L
            var greenSum = 0L
            var blueSum = 0L
            var count = 0
            val stepX = (bitmap.width / 16).coerceAtLeast(1)
            val stepY = (bitmap.height / 16).coerceAtLeast(1)
            for (x in 0 until bitmap.width step stepX) {
                for (y in 0 until bitmap.height step stepY) {
                    val pixel = bitmap.getPixel(x, y)
                    redSum += Color.red(pixel)
                    greenSum += Color.green(pixel)
                    blueSum += Color.blue(pixel)
                    count++
                }
            }
            if (count == 0) return Color.parseColor("#FF01579B")
            return Color.rgb((redSum / count).toInt(), (greenSum / count).toInt(), (blueSum / count).toInt())
        }

        fun getFoodCaloriesForDate(context: Context, date: LocalDate): Int {
            val prefs = context.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
            val key = "food_calories_" + date.toString()
            return prefs.getInt(key, 0)
        }

        fun getFoodCaloriesToday(context: Context): Int {
            return getFoodCaloriesForDate(context, LocalDate.now())
        }

        fun isblurWallBitmapInitialized(): Boolean {
            if (::blurWallBitmap.isInitialized && !blurWallBitmap.isRecycled)
                return true
            else
                return false

        }

        fun getSafeBlurWallBitmap(context: Context): Bitmap {
            if (::blurWallBitmap.isInitialized && !blurWallBitmap.isRecycled) {
                return blurWallBitmap
            }
            return try {
                val appContext = context.applicationContext
                if (SetWallWorker.isWallBitmapInitialized(appContext)) {
                    blurWallBitmap = blur(appContext, SetWallWorker.wallBitmap)
                    blurWallBitmap
                } else {
                    val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.DKGRAY)
                    blurWallBitmap = bmp
                    blurWallBitmap
                }
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Error generating safe blur wall bitmap", e)
                val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.DKGRAY)
                blurWallBitmap = bmp
                blurWallBitmap
            }
        }

        fun blur(context: Context?, image: Bitmap): Bitmap {
            val bitmapScale = 0.1f
            val blurRadius = 25f

            val width = Math.round(image.width * bitmapScale).coerceAtLeast(1)
            val height = Math.round(image.height * bitmapScale).coerceAtLeast(1)

            val inputBitmap = Bitmap.createScaledBitmap(image, width, height, false)
            val outputBitmap = Bitmap.createBitmap(inputBitmap)

            var rs: RenderScript? = null
            var theIntrinsic: ScriptIntrinsicBlur? = null
            var tmpIn: Allocation? = null
            var tmpOut: Allocation? = null
            try {
                rs = RenderScript.create(context)
                theIntrinsic = ScriptIntrinsicBlur.create(rs, Element.U8_4(rs))
                tmpIn = Allocation.createFromBitmap(rs, inputBitmap)
                tmpOut = Allocation.createFromBitmap(rs, outputBitmap)

                theIntrinsic.setRadius(blurRadius)
                theIntrinsic.setInput(tmpIn)
                theIntrinsic.forEach(tmpOut)
                tmpOut.copyTo(outputBitmap)
            } finally {
                tmpIn?.destroy()
                tmpOut?.destroy()
                theIntrinsic?.destroy()
                rs?.destroy()
                if (!inputBitmap.isRecycled) inputBitmap.recycle()
            }

            return outputBitmap
        }


        fun ensureCompanionInitialized(context: Context? = null) {
            try {
                val ctx = context ?: try { NHApp.instance } catch (e: Exception) { null } ?: return
                val appContext = ctx.applicationContext
                if (!::appWidM.isInitialized) {
                    appWidM = AppWidgetManager.getInstance(appContext)
                }
                if (!::newAppWidget.isInitialized) {
                    newAppWidget = ComponentName(appContext, NewAppWidget::class.java)
                }
                if (remoteViews == null) {
                    remoteViews = RemoteViews(appContext.packageName, R.layout.new_app_widget)
                    ensureStacks(appContext)
                }
                if (!isAppWidgetIdsInitialized()) {
                    i_appWidgetIds = appWidM.getAppWidgetIds(newAppWidget)
                }
            } catch (e: Exception) {
                Log.e("NewAppWidget", "ensureCompanionInitialized failed", e)
            }
        }

        fun isAppWidMInitialized(): Boolean {
            if (::appWidM.isInitialized) {
                return true
            } else {
                ensureCompanionInitialized()
                return ::appWidM.isInitialized
            }
        }

        /** True when [i_appWidgetIds] has been assigned and holds at least one widget id. */
        fun isAppWidgetIdsInitialized(): Boolean =
            ::i_appWidgetIds.isInitialized && i_appWidgetIds.isNotEmpty()

        var selectedApps: ArrayList<SelectedApp> = ArrayList()
        lateinit var selectedApp: Bitmap

        // These must hold resolved ARGB ints, never R.color.* resource ids: every consumer
        // (ColorUtil shading, createGradientBitmap, RemoteViews.setTextColor) reads them as colors.
        // Defaults mirror light_blue_900 / bg_light / bg_dark until wallColors() overwrites them.
        var primaryColor = Color.parseColor("#FF01579B")
        var secondaryColor = Color.parseColor("#75FFFFFF")
        var tertianaryColor = Color.parseColor("#75000000")


        var favContacts: ArrayList<Contact> = ArrayList()
        var onEn: Boolean = false
        var remoteViews: RemoteViews? = null
        var lapCount: Int = 0

        // Cache for the expensive scale/crop/blur/round pipeline in wallColors() that produces
        // the imgv_widget_layout background. Without this, every widget tap (which redraws via
        // setUI() -> wallColors()) re-ran two RenderScript blur passes synchronously on the main
        // thread, which is what made onClick feedback feel delayed. Both fields are invalidated
        // together whenever the source wallBitmap reference changes (i.e. a new wallpaper is set).
        private var cachedWidgetBackgroundBitmap: Bitmap? = null
        private var lastWallColorsSourceBitmap: Bitmap? = null

        /** Minimum time between appUsageStats() calls triggered from setUI() on every click. */
        private const val APP_USAGE_STATS_MIN_REFRESH_INTERVAL_MS = 60_000L

        /**
         * True once [recognizeActivityTransitions] has successfully registered with
         * ActivityRecognition. Reset in [onDisabled] so re-enabling the widget re-registers.
         */
        private var activityTransitionsRegistered: Boolean = false


        fun drawableToBitmap(context: Context, drawable: Drawable): Bitmap {

            if (drawable is BitmapDrawable) {
                if (drawable.bitmap != null) {
                    return drawable.bitmap
                } else return drawableToBitmap(
                    context,
                    AppCompatResources.getDrawable(context, R.drawable.face_holder)!!
                )
            }

            val bitmap: Bitmap =
                if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) {
                    Bitmap.createBitmap(
                        1,
                        1,
                        Bitmap.Config.ARGB_8888
                    ) // Single color bitmap will be created of 1x1 pixel
                } else {
                    Bitmap.createBitmap(
                        drawable.intrinsicWidth,
                        drawable.intrinsicHeight,
                        Bitmap.Config.ARGB_8888
                    )
                }

            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            return bitmap
        }

        @SuppressLint("Range")
        fun greeting(context: Context) {

            val currentHour = Calendar.getInstance()[Calendar.HOUR_OF_DAY]

            timeOfDay = when {
                currentHour < 6 -> "Night!"
                currentHour < 12 -> "Morni!"
                currentHour < 17 -> "Noon!"
                currentHour < 21 -> "Eve!"
                else -> "Night!"
            }

            timelyWish = timeOfDay

            // The Profile query throws SecurityException without READ_CONTACTS, and the old
            // `c!!.close()` threw NPE whenever query() returned null.
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                try {
                    context.contentResolver.query(
                        ContactsContract.Profile.CONTENT_URI, null, null, null, null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            val nameIndex = c.getColumnIndex("display_name")
                            // getColumnIndex() returns -1 when the column is absent.
                            if (nameIndex != -1) {
                                gpName = c.getString(nameIndex).orEmpty()
                            }
                        }
                    }
                } catch (ex: Exception) {
                    showException(ex.message.toString())
                }
            } //else DialogActivity().requestFeaturePermission(FeaturePermission.CONTACTS)

            Log.d("gpName - ", gpName)

            timelyWish = when (timeOfDay) {
                "Morni!" -> "$timeOfDay \uD83C\uDF3B"//, ${gpName.split(" ").get(0)}!"
                "Noon!" -> "$timeOfDay ☀\uFE0F"//, ${gpName.split(" ").get(0)}!"
                "Eve!" -> "$timeOfDay \uD83C\uDF41"//, ${gpName.split(" ").get(0)}!"
                "Night!" -> "$timeOfDay \uD83D\uDCA4"//, ${gpName.split(" ").get(0)}!"
                else -> timelyWish
            }

        }

        private fun showException(exp: String) {
            remoteViews?.setTextViewText(R.id.tx_runner, exp)
        }

        fun loadSpeedData(context: Context) {
            StepsService.speedData.clear()
            val prefs = context.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
            val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
            val currentDayName = LocalDate.now().dayOfWeek.name
            val rawMaxSpeedToday = prefs.getInt("maxSpeedToday", 0)
            val maxSpeedToday = if (rawMaxSpeedToday > 180) 0 else rawMaxSpeedToday
            for (day in days) {
                val speedVal = if (day == currentDayName) {
                    maxSpeedToday
                } else {
                    val s = prefs.getInt("SPEED_$day", 0)
                    if (s > 180) 0 else s
                }
                StepsService.speedData.add(speedVal.toString())
            }
        }

        fun loadStepsData() {
            stepsData.clear()
            val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
            val currentDay = LocalDate.now().dayOfWeek.name
            // sharedPreferences is lateinit and may not be set yet when a service calls this
            // after a process restart, which threw UninitializedPropertyAccessException.
            val prefsReady = isSharedPreferencesInitialized()
            for (dayKey in days) {
                val count = when {
                    dayKey == currentDay -> stepsToday
                    prefsReady -> sharedPreferences.getInt(dayKey, 0)
                    else -> 0
                }
                stepsData.add(count.toString())
            }
        }

        @Synchronized
        fun checkAndHandleDailyReset(context: Context) {
            val appContext = context.applicationContext
            val prefs = appContext.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
            val editor = prefs.edit()

            if (!isSharedPreferencesInitialized()) {
                sharedPreferences = prefs
                sharedPreferencesEditor = editor
            }

            val today = LocalDate.now()
            val todayStr = today.toString()
            val lastSavedDateStr = prefs.getString("lastSavedDate", null)

            val c: Date = Calendar.getInstance().time
            val dfDate = SimpleDateFormat("d", Locale.getDefault())
            val dfMonth = SimpleDateFormat("MMM", Locale.getDefault())
            val todayFormatted = dfDate.format(c) + " " + dfMonth.format(c)

            if (lastSavedDateStr == null) {
                editor.putString("lastSavedDate", todayStr)
                editor.putString("fD", todayFormatted)
                editor.apply()
                formattedDate = todayFormatted
                loadStepsData()
                loadSpeedData(appContext)
                return
            }

            if (lastSavedDateStr != todayStr) {
                val prevDate = try { LocalDate.parse(lastSavedDateStr) } catch (_: Exception) { today.minusDays(1) }
                val prevDayName = prevDate.dayOfWeek.name.uppercase(Locale.ROOT)
                val newDayName = today.dayOfWeek.name.uppercase(Locale.ROOT)

                // 1. SAVE YESTERDAY'S END-OF-DAY DATA
                editor.putInt(prevDayName, stepsToday)

                val currentMaxSpeed = prefs.getInt("maxSpeedToday", 0)
                editor.putInt("SPEED_$prevDayName", currentMaxSpeed)

                val nowRealtime = SystemClock.elapsedRealtime()
                val currentActState = prefs.getString("presentActivityState", "STILL") ?: "STILL"

                val stillChr = prefs.getLong("stillChr", 0L)
                if (currentActState == "STILL" && stillChr != 0L) {
                    val session = nowRealtime - stillChr
                    val currentStillTotal = prefs.getLong("still_duration_noon", 0L)
                    editor.putLong("still_duration_noon", currentStillTotal + session)
                }

                val walkChr = prefs.getLong("walkChr", 0L)
                if (currentActState == "WALKING" && walkChr != 0L) {
                    val session = nowRealtime - walkChr
                    val prevWalkKey = "${prevDayName}_walk_duration"
                    val currentWalkTotal = prefs.getLong(prevWalkKey, 0L)
                    editor.putLong(prevWalkKey, currentWalkTotal + session)
                }

                val runChr = prefs.getLong("runChr", 0L)
                if (currentActState == "RUNNING" && runChr != 0L) {
                    val session = nowRealtime - runChr
                    val prevRunKey = "${prevDayName}_run_duration"
                    val currentRunTotal = prefs.getLong(prevRunKey, 0L)
                    editor.putLong(prevRunKey, currentRunTotal + session)
                }

                val cycleChr = prefs.getLong("cycleChr", 0L)
                if (currentActState == "CYCLING" && cycleChr != 0L) {
                    val session = nowRealtime - cycleChr
                    val prevCycleKey = "${prevDayName}_cycle_duration"
                    val currentCycleTotal = prefs.getLong(prevCycleKey, 0L)
                    editor.putLong(prevCycleKey, currentCycleTotal + session)
                }

                val speedChr = prefs.getLong("speedChr", 0L)
                if (currentActState == "TRAVEL" && speedChr != 0L) {
                    val session = nowRealtime - speedChr
                    val prevTravelKey = "${prevDayName}_travel_duration"
                    val currentTravelTotal = prefs.getLong(prevTravelKey, 0L)
                    editor.putLong(prevTravelKey, currentTravelTotal + session)
                }

                // 2. RESET DATA FOR NEW DAY
                stepsToday = 0
                com.belaku.homey.Constants.stepsToday = 0
                editor.putInt(newDayName, 0)

                SpeedService.maxSpeed = 0
                editor.putInt("maxSpeedToday", 0)
                editor.putString("maxSpeedDate", todayStr)
                editor.putInt("SPEED_$newDayName", 0)

                editor.putInt("unlockCount", 0)
                editor.putInt("waterCountToday", 0)
                editor.putLong("still_duration_noon", 0L)

                editor.putLong("stillChr", if (currentActState == "STILL") nowRealtime else 0L)
                editor.putLong("walkChr", if (currentActState == "WALKING") nowRealtime else 0L)
                editor.putLong("runChr", if (currentActState == "RUNNING") nowRealtime else 0L)
                editor.putLong("cycleChr", if (currentActState == "CYCLING") nowRealtime else 0L)
                if (currentActState == "TRAVEL") {
                    editor.putLong("speedChr", nowRealtime)
                    editor.putLong("speed_trip_start_time", nowRealtime)
                } else {
                    editor.putLong("speedChr", 0L)
                }

                editor.putLong("${newDayName}_walk_duration", 0L)
                editor.putLong("${newDayName}_run_duration", 0L)
                editor.putLong("${newDayName}_cycle_duration", 0L)
                editor.putLong("${newDayName}_travel_duration", 0L)

                for (i in arrayListHabits) {
                    i.isChecked = false
                }
                if (isadapterHabitsInitialized()) {
                    try { adapterHabits.notifyDataSetChanged() } catch (_: Exception) {}
                }

                // 3. WEEKLY RESET LOGIC (MONDAY MIDNIGHT)
                if (today.dayOfWeek == java.time.DayOfWeek.MONDAY) {
                    val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
                    for (day in days) {
                        if (day != newDayName) {
                            editor.putInt(day, 0)
                            editor.putInt("SPEED_$day", 0)
                            editor.putLong("${day}_walk_duration", 0L)
                            editor.putLong("${day}_run_duration", 0L)
                            editor.putLong("${day}_cycle_duration", 0L)
                            editor.putLong("${day}_travel_duration", 0L)
                        }
                    }
                    for (i in arrayListHabits) {
                        i.isChecked = false
                        editor.putBoolean("${i.name}StateSu", false)
                        editor.putBoolean("${i.name}StateTu", false)
                        editor.putBoolean("${i.name}StateW", false)
                        editor.putBoolean("${i.name}StateTh", false)
                        editor.putBoolean("${i.name}StateF", false)
                        editor.putBoolean("${i.name}StateS", false)
                    }
                    if (isadapterHabitsInitialized()) {
                        try { adapterHabits.notifyDataSetChanged() } catch (_: Exception) {}
                    }
                }

                formattedDate = todayFormatted
                editor.putString("lastSavedDate", todayStr)
                editor.putString("fD", formattedDate)
                editor.apply()

                try { SetWallWorker.appUsageStats(appContext) } catch (_: Exception) {}

                loadStepsData()
                loadSpeedData(appContext)
                if (isStepsAdapterInitialized()) {
                    try { stepsAdapter.notifyDataSetChanged() } catch (_: Exception) {}
                }

                try {
                    val appWidgetManager = AppWidgetManager.getInstance(appContext)
                    val componentName = ComponentName(appContext, NewAppWidget::class.java)
                    val ids = appWidgetManager.getAppWidgetIds(componentName)
                    if (ids.isNotEmpty()) {
                        val updateIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                            component = componentName
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                        }
                        appContext.sendBroadcast(updateIntent)
                        appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.stack_view_activitystates)
                        appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.stack_view_stocks)
                    }
                } catch (e: Exception) {
                    Log.e("NewAppWidget", "Failed to refresh widget/stack on daily reset", e)
                }
            }
        }

        @SuppressLint("ResourceAsColor")
        fun todaysDate(context: Context) {
            checkAndHandleDailyReset(context)

            val c: Date = Calendar.getInstance().time
            val dfDate = SimpleDateFormat("d", Locale.getDefault())
            val dfMonth = SimpleDateFormat("MMM", Locale.getDefault())

            val dayOfMonthText = dfDate.format(c)
            val dayOfMonth = dayOfMonthText.trim().toIntOrNull() ?: 0

            val postFixDate = when (dayOfMonth) {
                1, 21, 31 -> "ˢᵗ"
                2, 22 -> "ⁿᵈ"
                3, 23 -> "ʳᵈ"
                else -> "ᵗʰ"
            }

            if (!::formattedDate.isInitialized) {
                formattedDate = dayOfMonthText + " " + dfMonth.format(c)
            }

            if (isSharedPreferencesInitialized()) {
                sharedPreferencesEditor.putBoolean("DateSet", true).apply()
                sharedPreferencesEditor.putString("fD", formattedDate).apply()
            }

            remoteViews?.setTextViewText(
                R.id.tx_day_date,
                SimpleDateFormat("EEE", Locale.getDefault()).format(c) +
                        " " + formattedDate
            )

            greeting(context)
            remoteViews?.setTextViewText(R.id.tx_wish, "\t\t" + timelyWish)

            try {
                if (gpName.isNotEmpty())
                    remoteViews?.setTextViewText(
                        R.id.tx_myspace,
                        gpName.split(" ").get(0).substring(0, 1) + gpName.split(" ").get(1).substring(0, 1)
                    )
            } catch (ex: Exception) {
                gpName = ""
                showException(ex.message.toString())
            }
        }


        /**
         * Single source of truth for the speech-service indicator: keeps the glyph and its colour
         * in sync so the on/off state stays readable at a glance.
         *
         * Active uses the wallpaper's tertiary accent, shaded to contrast with the wallpaper it sits
         * on. Inactive falls back to a muted grey, so the state is not conveyed by shape alone.
         */
        fun applyTimeAnnouncementState(isSpeaking: Boolean, isWallpaperDark: Boolean) {
            try {
                val glyph = if (isSpeaking) "\uD83D\uDDE3" else "⊘"

                val color = if (isSpeaking) {
                    val accentShade =
                        if (isWallpaperDark) ColorUtil().lightenColor(tertianaryColor, 0.35f)
                        else ColorUtil().darkenColor(tertianaryColor, 0.45f)
                    ColorUtils.setAlphaComponent(accentShade, 255)
                } else {
                    if (isWallpaperDark) Color.LTGRAY else Color.DKGRAY
                }

                remoteViews?.setTextViewText(R.id.tx_time_announcement, glyph)
                remoteViews?.setTextColor(R.id.tx_time_announcement, color)
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Unable to apply time announcement state", e)
            }
        }

        fun interpolateColor(color1: Int, color2: Int, ratio: Float): Int {
            val r = (Color.red(color1) + ratio * (Color.red(color2) - Color.red(color1))).toInt()
            val g = (Color.green(color1) + ratio * (Color.green(color2) - Color.green(color1))).toInt()
            val b = (Color.blue(color1) + ratio * (Color.blue(color2) - Color.blue(color1))).toInt()
            return Color.rgb(r, g, b)
        }

        fun checkCompanionVariable(): Boolean {
            if (::wD.isInitialized && ::qT.isInitialized && ::uT.isInitialized && ::dU.isInitialized) {
                return true
            } else {
                return false
            }
        }

        fun ensureStacks(widgetContext: Context) {
            if (remoteViews == null) {
                remoteViews = RemoteViews(widgetContext.packageName, R.layout.new_app_widget)
                adaptersConfigured = false
            }

            val appWidgetManager = AppWidgetManager.getInstance(widgetContext)
            val appWidgetIds = if (isAppWidgetIdsInitialized() && i_appWidgetIds.isNotEmpty()) {
                i_appWidgetIds
            } else {
                appWidgetManager.getAppWidgetIds(ComponentName(widgetContext, NewAppWidget::class.java))
            }
            val widgetId = appWidgetIds.firstOrNull() ?: AppWidgetManager.INVALID_APPWIDGET_ID

            val showActivities = sharedPreferences.getBoolean("activitiesORcontrols", true)
            remoteViews?.setViewVisibility(R.id.rl_controls, if (showActivities) View.GONE else View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.imgbtn_close_activities, if (showActivities) View.VISIBLE else View.GONE)
            remoteViews?.setViewVisibility(R.id.frame_activity_states, if (showActivities) View.VISIBLE else View.GONE)
            remoteViews?.setViewVisibility(R.id.stack_view_activitystates, if (showActivities) View.VISIBLE else View.GONE)
            remoteViews?.setViewVisibility(R.id.ll_right, View.VISIBLE)
            remoteViews?.setViewVisibility(R.id.stack_view_stocks, View.VISIBLE)

            if (!adaptersConfigured) {
                val serviceIntent = Intent(widgetContext, StackWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse("content://com.belaku.homey.stackwidget/widget/$widgetId")
                }
                remoteViews?.setRemoteAdapter(R.id.stack_view_activitystates, serviceIntent)
                val clickIntent = Intent(widgetContext, NewAppWidget::class.java).apply {
                    action = "ACTION_ACTIVITY_STACK_CLICK"
                }
                val clickPendingIntent = PendingIntent.getBroadcast(
                    widgetContext,
                    10101,
                    clickIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                remoteViews?.setPendingIntentTemplate(R.id.stack_view_activitystates, clickPendingIntent)

                // Bind Stock Stack View (always visible in right column)
                val stockServiceIntent = Intent(widgetContext, StockWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse("content://com.belaku.homey.stockwidget/widget/$widgetId")
                }
                remoteViews?.setRemoteAdapter(R.id.stack_view_stocks, stockServiceIntent)

                val stockClickIntent = Intent(widgetContext, NewAppWidget::class.java).apply {
                    action = "ACTION_STOCK_CLICK"
                }
                val stockClickPendingIntent = PendingIntent.getBroadcast(
                    widgetContext,
                    10102,
                    stockClickIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                remoteViews?.setPendingIntentTemplate(R.id.stack_view_stocks, stockClickPendingIntent)

                adaptersConfigured = true
            }

            if (appWidgetIds.isNotEmpty()) {
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.stack_view_stocks)
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.stack_view_activitystates)
            }
        }

        fun createItemRemoteViews(
            context: Context,
            position: Int,
            text: String
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_stack_item)
            val prefs = context.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
            val dayKey = LocalDate.now().dayOfWeek.name.toUpperCase()
            val presentActivityState = prefs.getString("presentActivityState", "")?.ifBlank { "STILL" } ?: "STILL"

            val cardFillInIntent = Intent().apply {
                putExtra("click_type", "CARD_CLICK")
                putExtra("position", position)
            }
            rv.setOnClickFillInIntent(R.id.rl_card_root, cardFillInIntent)

            if (position == 0) {
                // STILL CARD
                rv.setTextViewText(R.id.tx_act_name, "STILL")
                rv.setViewVisibility(R.id.rl_still, View.VISIBLE)
                rv.setViewVisibility(R.id.rl_active, View.GONE)
                rv.setViewVisibility(R.id.rl_speed, View.GONE)

                val waterCount = prefs.getInt("waterCountToday", 0)
                rv.setTextViewText(R.id.tx_water_count, waterCount.toString())

                val stillChrActive = prefs.getLong("stillChr", 0L)
                val isStill = presentActivityState == "STILL"
                val stillBase = getSafeChronometerBase(stillChrActive, 0L, isStill)

                if (isStill) {
                    rv.setChronometer(R.id.still_chronometer, stillBase, null, true)
                } else {
                    rv.setChronometer(R.id.still_chronometer, SystemClock.elapsedRealtime(), null, false)
                }

                val storedStillDuration = prefs.getLong("still_duration_noon", 0L)
                val currentStillSession = if (isStill && stillChrActive != 0L) {
                    SystemClock.elapsedRealtime() - stillBase
                } else 0L
                val totalStillToday = storedStillDuration + currentStillSession
                rv.setTextViewText(R.id.tx_duration, " ~ " + formatDuration(totalStillToday))

                val waterFillIn = Intent().apply {
                    putExtra("click_type", "WATER_INCREMENT")
                    putExtra("position", 0)
                }
                rv.setOnClickFillInIntent(R.id.rl_water_reminder, waterFillIn)
                rv.setOnClickFillInIntent(R.id.imgv_water_glass, waterFillIn)

            } else if (position == 1) {
                // ACTIVE CARD
                rv.setTextViewText(R.id.tx_act_name, "ACTIVE")
                rv.setViewVisibility(R.id.rl_still, View.GONE)
                rv.setViewVisibility(R.id.rl_active, View.VISIBLE)
                rv.setViewVisibility(R.id.rl_speed, View.GONE)

                val stepsToday = prefs.getInt(dayKey, 0)
                rv.setTextViewText(R.id.rl_tx_steps, stepsToday.toString())
                rv.setTextViewText(R.id.rl_tx_steps_in_km, " ~ " + String.format(Locale.getDefault(), "%.1f", (stepsToday * 74f) / 100000f))

                val weightKg = prefs.getInt("userWeightKg", 70).toDouble()
                val heightCm = prefs.getInt("userHeightCm", 170).toDouble()
                rv.setTextViewText(R.id.rl_tx_cals, calculateCaloriesFromSteps(stepsToday, weightKg, heightCm).toInt().toString())

                val dWalk = prefs.getLong("${dayKey}_walk_duration", 0L)
                val dRun = prefs.getLong("${dayKey}_run_duration", 0L)
                val dCycle = prefs.getLong("${dayKey}_cycle_duration", 0L)

                val isWalk = presentActivityState == "WALKING"
                val isRun = presentActivityState == "RUNNING"
                val isCycle = presentActivityState == "CYCLING"

                val walkChrActive = prefs.getLong("walkChr", 0L)
                val runChrActive = prefs.getLong("runChr", 0L)
                val cycleChrActive = prefs.getLong("cycleChr", 0L)

                val walkBase = getSafeChronometerBase(walkChrActive, dWalk, isWalk)
                val runBase = getSafeChronometerBase(runChrActive, dRun, isRun)
                val cycleBase = getSafeChronometerBase(cycleChrActive, dCycle, isCycle)

                if (isWalk) {
                    rv.setChronometer(R.id.walk_chronometer, walkBase, null, true)
                } else {
                    rv.setTextViewText(R.id.walk_chronometer, formatDuration(dWalk))
                }

                if (isRun) {
                    rv.setChronometer(R.id.run_chronometer, runBase, null, true)
                } else {
                    rv.setTextViewText(R.id.run_chronometer, formatDuration(dRun))
                }

                if (isCycle) {
                    rv.setChronometer(R.id.cycle_chronometer, cycleBase, null, true)
                } else {
                    rv.setTextViewText(R.id.cycle_chronometer, formatDuration(dCycle))
                }

                val redColor = android.graphics.Color.RED
                val whiteColor = android.graphics.Color.WHITE
                rv.setTextColor(R.id.tx_label_walk, if (isWalk) redColor else whiteColor)
                rv.setTextColor(R.id.tx_label_run, if (isRun) redColor else whiteColor)
                rv.setTextColor(R.id.tx_label_cycle, if (isCycle) redColor else whiteColor)

                val activeDurationMillis = when (presentActivityState) {
                    "WALKING" -> SystemClock.elapsedRealtime() - walkBase
                    "RUNNING" -> SystemClock.elapsedRealtime() - runBase
                    "CYCLING" -> SystemClock.elapsedRealtime() - cycleBase
                    else -> dWalk + dRun + dCycle
                }
                rv.setTextViewText(R.id.tx_active_duration, "Active : " + formatDuration(activeDurationMillis))
                rv.setTextViewText(R.id.tx_duration, " ~ " + formatDuration(activeDurationMillis))

                val stepsFillIn = Intent().apply {
                    putExtra("click_type", "STEPS_INFO")
                    putExtra("position", 1)
                }
                rv.setOnClickFillInIntent(R.id.imgv_act_info, stepsFillIn)

            } else if (position == 2) {
                // TRAVEL CARD
                rv.setTextViewText(R.id.tx_act_name, "TRAVEL")
                rv.setViewVisibility(R.id.rl_still, View.GONE)
                rv.setViewVisibility(R.id.rl_active, View.GONE)
                rv.setViewVisibility(R.id.rl_speed, View.VISIBLE)

                val rawCurrentSpeed = prefs.getInt("current_speed", 0)
                val currentSpeed = if (rawCurrentSpeed > 180) 0 else rawCurrentSpeed
                val rawMaxSpeed = prefs.getInt("maxSpeedToday", 0)
                val maxSpeed = if (rawMaxSpeed > 180) 0 else rawMaxSpeed
                val isTravel = presentActivityState == "TRAVEL"
                val speedChrActive = prefs.getLong("speedChr", 0L)
                val speedBase = getSafeChronometerBase(speedChrActive, 0L, isTravel)

                var durationMillisTravel = prefs.getLong("${dayKey}_travel_duration", 0L)
                if (isTravel && speedBase != 0L) {
                    durationMillisTravel += (SystemClock.elapsedRealtime() - speedBase)
                }

                rv.setTextViewText(R.id.tx_speed, currentSpeed.toString())
                rv.setTextViewText(R.id.tx_max_speed, if (maxSpeed > 0) maxSpeed.toString() else "Max")
                if (isTravel) {
                    rv.setViewVisibility(R.id.speed_chronometer, View.VISIBLE)
                    rv.setChronometer(R.id.speed_chronometer, speedBase, null, true)
                } else {
                    rv.setTextViewText(R.id.speed_chronometer, formatDuration(durationMillisTravel))
                    rv.setViewVisibility(R.id.speed_chronometer, View.INVISIBLE)
                }
                rv.setTextViewText(R.id.tx_duration, " ~ " + formatDuration(durationMillisTravel))

                val speedFillIn = Intent().apply {
                    putExtra("click_type", "SPEED_INFO")
                    putExtra("position", 2)
                }
                rv.setOnClickFillInIntent(R.id.imgv_act_info, speedFillIn)
            }

            return rv
        }

        fun createStockItemRemoteViews(context: Context, stock: com.belaku.Stock): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_stock_card)

            val isRealStock = stock.symbol.isNotBlank() || (stock.sname.isNotBlank() && stock.sname != "Add Stocks" && stock.sname != "Add Stocks!")

            if (isRealStock) {
                val nameToShow = stock.sname.ifBlank { stock.symbol }
                rv.setTextViewText(R.id.tx_stockname, nameToShow)

                val priceStr = if (stock.s_cprice > 0) {
                    String.format(Locale.US, "%.2f $", stock.s_cprice)
                } else {
                    "0.00 $"
                }
                rv.setTextViewText(R.id.tx_stockprice, priceStr)

                val diff = stock.s_cprice - stock.s_pprice
                val changeInt = Math.round(kotlin.math.abs(diff)).toInt()
                val changeStr = "($changeInt$)"
                rv.setTextViewText(R.id.tx_stockchange, changeStr)
                rv.setViewVisibility(R.id.tx_stockchange, View.VISIBLE)

                rv.setViewVisibility(R.id.imgbtn_stock, View.VISIBLE)
                if (stock.s_cprice > stock.s_pprice) {
                    rv.setImageViewResource(R.id.imgbtn_stock, R.drawable.ic_stock_up)
                    rv.setTextColor(R.id.tx_stockprice, android.graphics.Color.parseColor("#4CAF50"))
                    rv.setTextColor(R.id.tx_stockchange, android.graphics.Color.parseColor("#4CAF50"))
                } else if (stock.s_cprice < stock.s_pprice) {
                    rv.setImageViewResource(R.id.imgbtn_stock, R.drawable.ic_stock_down)
                    rv.setTextColor(R.id.tx_stockprice, android.graphics.Color.parseColor("#F44336"))
                    rv.setTextColor(R.id.tx_stockchange, android.graphics.Color.parseColor("#F44336"))
                } else {
                    rv.setImageViewResource(R.id.imgbtn_stock, R.drawable.ic_stock_up)
                    rv.setTextColor(R.id.tx_stockprice, android.graphics.Color.WHITE)
                    rv.setTextColor(R.id.tx_stockchange, android.graphics.Color.WHITE)
                }
            } else {
                rv.setImageViewResource(R.id.imgbtn_stock, android.R.drawable.ic_input_add)
                rv.setTextViewText(R.id.tx_stockname, "Stocks!")

                rv.setTextViewText(R.id.tx_stockprice, "Tap to Add")
                rv.setTextColor(R.id.tx_stockprice, android.graphics.Color.WHITE)

                rv.setTextViewText(R.id.tx_stockchange, "")
                rv.setViewVisibility(R.id.tx_stockchange, View.GONE)
            }

            val fillInIntent = Intent().apply {
                putExtra("EXTRA_CLICK_TARGET", "DIALOG_INFO")
                putExtra("DialogIntent", if (isRealStock) "AddAnotherStock" else "AddStock")
            }
            rv.setOnClickFillInIntent(R.id.ll_stock_item, fillInIntent)

            return rv
        }

        private val downloadingLogos = java.util.Collections.synchronizedSet(HashSet<String>())

        fun generateStockLogoBitmap(symbol: String): Bitmap {
            val width = 200
            val height = 200
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            val paintBg = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#30FFFFFF")
                isAntiAlias = true
            }
            canvas.drawCircle(width / 2f, height / 2f, width / 2f - 10f, paintBg)

            val paintText = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = if (symbol.length > 3) 36f else 48f
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            val xPos = width / 2f
            val yPos = (height / 2f) - ((paintText.descent() + paintText.ascent()) / 2f)
            canvas.drawText(symbol.uppercase(Locale.ROOT), xPos, yPos, paintText)
            return bitmap
        }

        fun getCachedStockLogo(context: Context, symbol: String): Bitmap? {
            if (symbol.isBlank()) return null
            val file = java.io.File(context.filesDir, "stock_logo_${symbol.trim().lowercase(Locale.ROOT)}.png")
            if (file.exists() && file.length() > 0) {
                try {
                    val bmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                    if (bmp != null) return bmp
                } catch (_: Exception) {}
            }
            return generateStockLogoBitmap(symbol)
        }

        fun prefetchStockLogos(context: Context, stocks: List<com.belaku.Stock>) {
            val symbolsToDownload = stocks.map { it.symbol.trim() }
                .filter { it.isNotBlank() && it != "Add Stocks" }
                .filter { symbol ->
                    val file = java.io.File(context.filesDir, "stock_logo_${symbol.lowercase(Locale.ROOT)}.png")
                    (!file.exists() || file.length() == 0L) && downloadingLogos.add(symbol.lowercase(Locale.ROOT))
                }

            if (symbolsToDownload.isEmpty()) return

            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                var anyDownloaded = false
                for (symbol in symbolsToDownload) {
                    val downloaded = downloadAndSaveStockLogo(context, symbol)
                    if (downloaded) anyDownloaded = true
                    downloadingLogos.remove(symbol.lowercase(Locale.ROOT))
                }
                if (anyDownloaded) {
                    try {
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        val componentName = ComponentName(context, NewAppWidget::class.java)
                        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
                        if (appWidgetIds.isNotEmpty()) {
                            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.stack_view_stocks)
                        }
                    } catch (e: Exception) {
                        Log.e("NewAppWidget", "Error notifying stock stack view after logo prefetch", e)
                    }
                }
            }
        }

        private fun downloadAndSaveStockLogo(context: Context, symbol: String): Boolean {
            if (symbol.isBlank()) return false
            val cleanSymbol = symbol.trim().uppercase(Locale.ROOT)
            val lowerSymbol = symbol.trim().lowercase(Locale.ROOT)
            val file = java.io.File(context.filesDir, "stock_logo_$lowerSymbol.png")
            val urls = listOf(
                "https://assets.parqet.com/logos/symbol/$cleanSymbol?format=png",
                "https://raw.githubusercontent.com/polygon-io/ticker-logos/main/logos/$lowerSymbol/logo.png",
                "https://images.financialmodelingprep.com/symbol/$cleanSymbol.png"
            )
            for (urlString in urls) {
                try {
                    val url = java.net.URL(urlString)
                    val conn = url.openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 5000
                    conn.readTimeout = 5000
                    conn.instanceFollowRedirects = true
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
                    conn.setRequestProperty("Accept", "image/png,image/jpeg,image/*")
                    if (conn.responseCode == 200) {
                        conn.inputStream.use { input ->
                            val bitmap = android.graphics.BitmapFactory.decodeStream(input)
                            if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
                                java.io.FileOutputStream(file).use { out ->
                                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                                }
                                return true
                            }
                        }
                    }
                } catch (e: Exception) {
                    // try next URL
                }
            }
            return false
        }

        var cachedSpotifyBitmap: Bitmap? = null

        fun isSpotifyInstalled(context: Context): Boolean {
            return try {
                context.packageManager.getPackageInfo("com.spotify.music", 0)
                true
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }
        }

        fun toggleSpotifyPlayback(context: Context) {
            try {
                ensureCompanionInitialized(context)
                if (!isSharedPreferencesInitialized()) {
                    sharedPreferences = context.applicationContext
                        .getSharedPreferences("UserPreferences", MODE_PRIVATE)
                    sharedPreferencesEditor = sharedPreferences.edit()
                }

                var controlled = false

                // 1. Try controlling Spotify via MediaSessionManager if an active MediaSession controller exists
                val mediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? android.media.session.MediaSessionManager
                if (mediaSessionManager != null) {
                    try {
                        val componentName = ComponentName(context, NotificationService::class.java)
                        val controllers = mediaSessionManager.getActiveSessions(componentName)
                        val spotifyController = controllers.firstOrNull { it.packageName == "com.spotify.music" }
                        if (spotifyController != null) {
                            val state = spotifyController.playbackState?.state
                            if (state == android.media.session.PlaybackState.STATE_PLAYING) {
                                spotifyController.transportControls.pause()
                            } else {
                                spotifyController.transportControls.play()
                            }
                            controlled = true
                        }
                    } catch (e: Exception) {
                        Log.d("NewAppWidget", "MediaSessionManager query failed: ${e.message}")
                    }
                }

                // 2. Fallback: Send a single targeted media key event sequence if no active MediaSession controller was found
                if (!controlled) {
                    val isPlaying = sharedPreferences.getBoolean("spotify_is_playing", false)
                    val keyCode = if (isPlaying) KeyEvent.KEYCODE_MEDIA_PAUSE else KeyEvent.KEYCODE_MEDIA_PLAY
                    val downEvent = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
                    val upEvent = KeyEvent(KeyEvent.ACTION_UP, keyCode)

                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                    if (audioManager != null && audioManager.isMusicActive) {
                        audioManager.dispatchMediaKeyEvent(downEvent)
                        audioManager.dispatchMediaKeyEvent(upEvent)
                    } else {
                        val mediaIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                            setPackage("com.spotify.music")
                            putExtra(Intent.EXTRA_KEY_EVENT, downEvent)
                        }
                        context.sendOrderedBroadcast(mediaIntent, null)
                        mediaIntent.putExtra(Intent.EXTRA_KEY_EVENT, upEvent)
                        context.sendOrderedBroadcast(mediaIntent, null)
                    }
                }
            } catch (e: Exception) {
                Log.e("NewAppWidget", "Error toggling Spotify playback", e)
            }
        }

        private var appIndex: Int = 0

        lateinit var newAppWidget: ComponentName

        /** Framework actions already handled by super.onReceive() -> onUpdate()/onDeleted() etc. */
        private val STANDARD_WIDGET_ACTIONS = setOf(
            AppWidgetManager.ACTION_APPWIDGET_UPDATE,
            AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED,
            AppWidgetManager.ACTION_APPWIDGET_DELETED,
            AppWidgetManager.ACTION_APPWIDGET_DISABLED,
            AppWidgetManager.ACTION_APPWIDGET_ENABLED
        )

        private const val FAB_SHARE = "fabShare"
        private const val WIFI_AUTO = "wifiAuto"
        private const val TORCH_STATE = "torch"

        private const val CLOSE_ACTIVITIES = "closeActivities"
        private const val ASSISTIVE_TOUCH = "assistiveTouch"
        //    private const val RL_INVERT = "rlInvert"
        private const val NEXT_STATE = "nextState"
        private const val PREV_STATE = "prevState"
        private const val ARROW_PAGES = "arrowUp"
        private const val SPEED_INFO = "sppedInfo"
        private const val TODO_CLICK = "todo1Click"
        private const val TIME_CLICK = "timeClick"
        private const val DATE_CLICK = "dateClick"
        private const val PLACE_CLICK = "placeClick"
        private const val WEATHER_CLICK = "weatherClick"
        private const val SCRTIME_CLICK = "scrtimeClick"
        private const val ACTINFO_CLICK = "actinfoClick"
        private const val STEPS_CLICK = "stepsClick"
        private const val NEXT_ACT_CLICK = "nextActlick"
        private const val BATTERY_INFO = "batteryInfo"
        private const val GET_WEATHER = "getWeather"
        private const val SPEED_CHECK = "speedCheck"
        private const val STEPS_NOW = "newSteps"
        private const val LOCK_PHONE = "lockPhone"
        private const val SET_CLICKED = "setButtonClick"
        private const val BREATHE_INC = "breatheInc"
        private const val DRINK_INC = "drinkInc"

        private const val LOC_P_REQ = "locPrequest"
        private const val NOT_P_REQ = "notPrequest"
        private const val APP_USAGE_P_REQ = "appUsagePrequest"
        private const val ACT_RECOGNITION_P_REQ = "actRecognitionPrequest"

        private const val P_THUMBNAIL_CLICK = "p_album_click"
        private const val PLAYPAUSE_CLICK = "pp_click"
        private const val Time_A_CLICKED = "ta_click"
        private const val PS_CLICK = "psClick"
        private const val DIAL_CLICK = "dialClick"
        private const val C_CLICKED = "CClicked"
        private const val A_CLICKED = "AClicked"
        private const val ADD_TODO_CLICK = "addTodoClick"
        private const val WATER_REMINDER_CLICK = "waterReminderClick"

        private const val WALL_CONFIG_CLOSE = "wallConfigClose"
        private const val WALL_CONFIG_REFRESH = "wallConfigRefresh"
        private const val WALL_MODE_STATIC = "wallModeStatic"
        private const val WALL_MODE_LIVE = "wallModeLive"
        private const val WALL_MODE_PIXELATE = "wallModePixelate"
        private const val WALL_MODE_CINEMATIC = "wallModeCinematic"
        private const val WALL_MODE_PARALLAX = "wallModeParallax"
        private const val WALL_MODE_FADE = "wallModeFade"
        private const val WALL_TARGET_HOME = "wallTargetHome"
        private const val WALL_TARGET_LOCK = "wallTargetLock"
        private const val WALL_TARGET_BOTH = "wallTargetBoth"
        private const val WALL_OPEN_CONFIG = "wallConfig"


        private const val APP1_CLICK = "app1_click"
        private const val APP2_CLICK = "app2_click"
        private const val APP3_CLICK = "app3_click"
        private const val APP4_CLICK = "app4_click"
        private const val APP5_CLICK = "app5_click"

    }


}

