package com.belaku.homey

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.media.MediaRecorder
import android.os.CountDownTimer
import android.os.Environment
import android.provider.AlarmClock
import java.io.File
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.pm.PackageManager
import android.content.pm.PackageManager.NameNotFoundException
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.Editable
import android.text.TextWatcher
import android.text.method.ScrollingMovementMethod
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import android.util.Base64
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.belaku.FinnhubApiService
import com.belaku.Stock
import com.belaku.getCachedAppIcon
import com.belaku.getPredictedAppsForCurrentTimeWindow
import io.finnhub.api.apis.DefaultApi
import io.finnhub.api.infrastructure.ApiClient
import com.belaku.homey.Constants.Companion.stepsToday
import com.belaku.homey.MainActivity.Companion.beginCal
import com.belaku.homey.MainActivity.Companion.endCal
import com.belaku.homey.MainActivity.Companion.listTweets
import com.belaku.homey.MainActivity.Companion.makeToast
import com.belaku.homey.MainActivity.Companion.predictedApps
import com.belaku.homey.MusicActivity.Companion.dataListSongs
import com.belaku.homey.MusicActivity.Companion.isDataListInitialized
import com.belaku.homey.MusicService.Companion.songIndex

import com.belaku.homey.NewAppWidget.Companion.appWidM
import com.belaku.homey.NewAppWidget.Companion.hashSetAppUsage
import com.belaku.homey.NewAppWidget.Companion.newAppWidget
import com.belaku.homey.NewAppWidget.Companion.noRewards
import com.belaku.homey.NewAppWidget.Companion.remoteViews
import com.belaku.homey.SetWallWorker.Companion.appUsageStats
import com.belaku.homey.SetWallWorker.Companion.getForegroundAppAtTime
import com.belaku.homey.SetWallWorker.Companion.hour
import com.belaku.homey.SetWallWorker.Companion.isSharedPreferencesInitialized
import com.belaku.homey.SetWallWorker.Companion.pinNote
import com.belaku.homey.SetWallWorker.Companion.sharedPreferences
import com.belaku.homey.SetWallWorker.Companion.sharedPreferencesEditor
import com.belaku.homey.StepsService.Companion.speedInKmph
import com.belaku.homey.StepsService.Companion.stepsAdapter
import com.belaku.homey.StepsService.Companion.speedData
import com.belaku.homey.StepsService.Companion.stepsData
import com.belaku.homey.StepsService.Companion.totalUsage
import com.belaku.homey.StepsService.Companion.twitterProfileName
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.google.android.material.tabs.TabLayout
import com.google.gson.Gson
import com.google.gson.GsonBuilder

import com.squareup.picasso.Picasso
import kotlinx.coroutines.CoroutineScope

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DialogActivity : AppCompatActivity() {

    private var fetchedTweets = ArrayList<String>()
    var bluetoothLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { _ ->

        }
    private var bluetoothAdapter: BluetoothAdapter? = null

    /** Asks for Nearby Devices access only when the Bluetooth tile is actually tapped. */
    private val permissionRequester = JitPermissionRequester(this)


    val wifiPanelIntent = Intent(Settings.Panel.ACTION_WIFI)
    private lateinit var twProfilePic: ImageView
    private lateinit var twSwitchUser: ImageView
    private lateinit var imgbtnAddAnotherStock: ImageButton
    private lateinit var imgbtnRefreshStocks: ImageButton
    private lateinit var pbRefreshStocks: ProgressBar
    private lateinit var llMenu: LinearLayout
    private var countDownTimer: CountDownTimer? = null
    private lateinit var glStocks: GridLayout
    private var selectedStockIndex: Int = -1
    private lateinit var dialogActContext: Context
    private lateinit var parentLayoutDialog: View


    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private lateinit var llDialog: RelativeLayout
    private lateinit var imgvSongCover: ImageView
    private lateinit var txTitle: TextView
    private lateinit var txContent: TextView
    private lateinit var edtxDialog: EditText
    private lateinit var llButtons: LinearLayout

    private lateinit var btnOk: Button
    private lateinit var btnCancel: Button
    private lateinit var btnFoodHistoryBubble: TextView

    private lateinit var imgbtnShare: ImageButton
    private lateinit var menuReminders: ImageButton
    private lateinit var menuTorch: ImageButton
    private lateinit var menuWifi: ImageButton
    private lateinit var menuBlue: ImageButton
    private lateinit var menuAi: ImageButton
    private lateinit var menu2AugmentedMeasurement: ImageButton
    private lateinit var menu2MeasureCalories: ImageButton
    private lateinit var menu2Record: ImageButton
    private lateinit var menu2Cabfare: ImageButton
    private var foodPhotoUri: Uri? = null
    private val expandedFoodEntries = mutableSetOf<Int>()

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val granted = permissions.entries.any { it.value }
            if (granted) {
                fetchCurrentLocation()
            } else {
                Toast.makeText(this, "Location permission is required to get current location", Toast.LENGTH_SHORT).show()
            }
        }

    private val recordAudioPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                startDirectRecording()
            } else {
                Toast.makeText(this, "Microphone permission is required for voice recording", Toast.LENGTH_SHORT).show()
            }
        }

    private val foodCameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchFoodCamera()
            } else {
                Toast.makeText(this, "Camera permission is required to capture food photo", Toast.LENGTH_SHORT).show()
            }
        }

    private val takeFoodPhotoLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && foodPhotoUri != null) {
                analyzeFoodCalories(foodPhotoUri!!)
            }
        }


    @SuppressLint("ResourceAsColor", "SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        supportRequestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.activity_dialog)

        parentLayoutDialog = findViewById(android.R.id.content)
        dialogActContext = applicationContext

        ensurePrefs()

        val jsonStocksInit = sharedPreferences.getString("listStocks", "")
        if (!jsonStocksInit.isNullOrEmpty()) {
            try {
                val type = object : com.google.gson.reflect.TypeToken<ArrayList<Stock>>() {}.type
                val parsed: ArrayList<Stock>? = Gson().fromJson(jsonStocksInit, type)
                if (parsed != null) {
                    listStocks = ArrayList(parsed.filterNotNull())
                }
            } catch (e: Exception) {
                Log.e("DialogActivity", "Error loading stocks", e)
            }
        }

        NewAppWidget.checkAndHandleDailyReset(this)

        if (stepsData.isEmpty()) {
            val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
            val currentDayName = LocalDate.now().dayOfWeek.name
            for (day in days) {
                val stepVal = if (day == currentDayName) stepsToday else sharedPreferences.getInt(day, 0)
                stepsData.add(stepVal.toString())
            }
        }

        if (speedData.isEmpty()) {
            NewAppWidget.loadSpeedData(this)
        }

        rewardedInterstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedInterstitialAd = null
            }
        }

        twProfilePic = findViewById(R.id.tw_profile_pic)
        twSwitchUser = findViewById(R.id.tw_switch_user)
        imgbtnAddAnotherStock = findViewById(R.id.imgbtn_addanother_stock)
        imgbtnRefreshStocks = findViewById(R.id.imgbtn_refresh_stocks)
        pbRefreshStocks = findViewById(R.id.pb_refresh_stocks)
        glStocks = findViewById(R.id.gl_stocks)

        twProfilePic.visibility = View.GONE
        twSwitchUser.visibility = View.GONE
        imgbtnAddAnotherStock.visibility = View.GONE
        imgbtnRefreshStocks.visibility = View.GONE
        pbRefreshStocks.visibility = View.GONE
        glStocks.visibility = View.GONE
        llMenu = findViewById(R.id.ll_menu)
        llDialog = findViewById(R.id.dialog_layout)
        imgvSongCover = findViewById(R.id.dialog_imgv_cover)
        txTitle = findViewById(R.id.tx_dialog_title)
        txContent = findViewById(R.id.tx_dialog_content)


        edtxDialog = findViewById(R.id.edtx_dialog)
        llButtons = findViewById(R.id.ll_buttons)
        btnOk = findViewById(R.id.btn_dialog_ok)
        btnCancel = findViewById(R.id.btn_dialog_cancel)
        imgbtnShare = findViewById(R.id.imgbtn_dialog_share)

        menuReminders = findViewById(R.id.menu_reminders)
        menuTorch = findViewById(R.id.menu_torch)
        menuWifi = findViewById(R.id.menu_wifi)
        menuBlue = findViewById(R.id.menu_blue)
        menuAi = findViewById(R.id.menu_ai)
        menu2AugmentedMeasurement = findViewById(R.id.menu2_imgbtn_augmented_measurement)
        menu2MeasureCalories = findViewById(R.id.menu2_imgbtn_measure_calories)
        btnFoodHistoryBubble = findViewById(R.id.btn_food_history_bubble)
        menu2Record = findViewById(R.id.menu2_imgbtn_record)
        menu2Cabfare = findViewById(R.id.menu2_imgbtn_cabfare)

         val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
         bluetoothAdapter = bluetoothManager.adapter

        checkWifiState(applicationContext)
        checkBluetoothState(applicationContext)
        checkTorchState()

        btnCancel.setOnClickListener {
            finish()
        }

        imgbtnAddAnotherStock.setOnClickListener {
            addStock()
        }

        imgbtnRefreshStocks.setOnClickListener {
            showMultipleInterstitialAdsThen(2) {
                refreshAllStocks()
            }
        }

        btnOk.setOnClickListener {
            finish()
        }


        imgbtnShare.setOnClickListener {
            if (txContent.text != "listening...") {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, txContent.text)
                }
                startActivity(Intent.createChooser(shareIntent, "Share via..."))
            }
        }

        menuReminders.setOnClickListener {
            val remindersIntent = Intent(this, RemindersActivity::class.java)
            remindersIntent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or FLAG_ACTIVITY_NEW_TASK)
            startActivity(remindersIntent)
            finish()
        }

        menuTorch.setOnClickListener {
            toggleTorch()
        }

        menuWifi.setOnClickListener {
            startActivity(wifiPanelIntent)
            finish()
        }

        menuBlue.setOnClickListener {
            // No finish() here: toggleBluetooth may first show a permission rationale
            // dialog, and finishing now would tear it down. It finishes itself instead.
            toggleBluetooth()
        }

        menuAi.setOnClickListener {
            showInterstitialAdThen {
                val aiIntent = Intent(this, AiActivity::class.java)
                aiIntent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or FLAG_ACTIVITY_NEW_TASK)
                startActivity(aiIntent)
            }
        }

        menu2AugmentedMeasurement.setOnClickListener {
            val arIntent = Intent(this, ArMeasurementActivity::class.java)
            arIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(arIntent)
        }

        menu2MeasureCalories.setOnClickListener {
            showInterstitialAdThen {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    launchFoodCamera()
                } else {
                    foodCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }

        btnFoodHistoryBubble.setOnClickListener {
            showInterstitialAdThen {
                showFoodHistory()
            }
        }

        menu2Record.setOnClickListener {
            if (isRecordingAudio) {
                stopVoiceRecordingAndConfirmSave()
            } else {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    startDirectRecording()
                } else {
                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }

        menu2Cabfare.setOnClickListener {
            showCabFareContainer()
        }



        dialogIntentStr = intent.getStringExtra("DialogIntent")?.toString() ?: ""
   //     makeToast(applicationContext,dialogIntentStr.toString())

        handleFeatureRequest(intent)

        try {
            when (dialogIntentStr) {
                "CabFare" -> {
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    showCabFareContainer()
                }
                "UnlocksHistory" -> {
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    showUnlocksHistoryContainer()
                }
                "Record" -> {
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    if (isRecordingAudio) {
                        stopVoiceRecordingAndConfirmSave()
                    } else {
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            startDirectRecording()
                        } else {
                            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }
                "MeasureCalories" -> {
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        launchFoodCamera()
                    } else {
                        foodCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
                "Menu" -> {
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    val prefs = if (isSharedPreferencesInitialized()) sharedPreferences else getSharedPreferences("UserPreferences", MODE_PRIVATE)
                    val wifiState = prefs.getBoolean("WifiState", false)
                    val wifiConnectionState = prefs.getBoolean("WifiConnectionState", false)
                    val blState = prefs.getBoolean("BluetoothState", false)
                    val blConnectionState = prefs.getBoolean("BluetoothConnectionState", false)

                    txTitle.text = when {
                        wifiState && !wifiConnectionState -> "Turn off WIFI"
                        blState && !blConnectionState -> "Turn off Bluetooth"
                        else -> "Menu"
                    }
                    llMenu.visibility = View.VISIBLE
                    imgbtnShare.visibility = View.GONE
                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE
                }
                "appPredictions" -> {
                    appPredictions()
                    finish()
                }
                "AddTimer" -> {
                    showTimerQuickAccessDialog()
                }
                "SongCover" -> {
                    txTitle.visibility = View.VISIBLE
                    imgvSongCover.visibility = View.VISIBLE
                    imgbtnShare.visibility = View.GONE
                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    if (isDataListInitialized()) {
                        txTitle.text = dataListSongs[songIndex].title
                        val albumArtPath = dataListSongs[songIndex].album.cover
                        if (!albumArtPath.isNullOrBlank()) {
                            Picasso.get().load(albumArtPath).into(imgvSongCover)
                        } else {
                            imgvSongCover.setImageResource(R.drawable.launch)
                        }
                    }
                }
                "WCh" -> {
                    noRewards = sharedPreferences.getInt("noRewards", 7)
                    if (noRewards > 1) {
                        sharedPreferencesEditor.putInt("noRewards", --noRewards).apply()
                        sharedPreferencesEditor.putBoolean("boolWallSet", true).apply()
                        Thread { SetWallWorker.setWall(true, dialogActContext, showProgress = true) }.start()
                        appPredictions()
                        finish()
                    }

                }
                "AD" -> {
                    makeToast(applicationContext, "loading Advertisement, please wait...")
                    llDialog.visibility = View.GONE
                    RewardedInterstitialAd.load(this, getString(R.string.admob_ri_ad), AdRequest.Builder().build(),
                        object : RewardedInterstitialAdLoadCallback() {
                            override fun onAdLoaded(rewardedAd: RewardedInterstitialAd) {
                                rewardedInterstitialAd = rewardedAd
                                rewardedInterstitialAd?.show(this@DialogActivity) { _ ->
                                    sharedPreferencesEditor.putInt("noRewards", 7).apply()
                                    noRewards = 7
                                    remoteViews?.setViewVisibility(R.id.imgbtn_set, View.VISIBLE)
                                    remoteViews?.setTextViewText(R.id.tx_rewards_count, "7")
                                    appWidM.updateAppWidget(newAppWidget, remoteViews)
                                    finish()
                                }
                            }
                            override fun onAdFailedToLoad(adError: LoadAdError) {
                                rewardedInterstitialAd = null
                                finish()
                            }
                        })
                }

                "StT" -> {
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE
                    llButtons.visibility = View.VISIBLE
                    imgbtnShare.visibility = View.INVISIBLE
                    txContent.visibility = View.VISIBLE
                    txContent.movementMethod = ScrollingMovementMethod()
                    txTitle.text = "Speech to Text"
                    txContent.text = "listening..."
                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...")
                    startActivityForResult(intent, REQUEST_CODE_SPEECH_INPUT)

                }

                "Permissions" -> {
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE
                    llButtons.visibility = View.VISIBLE
                    imgbtnShare.visibility = View.INVISIBLE
                    ydayApp(applicationContext)
                    txContent.visibility = View.VISIBLE
                    txTitle.text = "Allow Permissions!"
                    txContent.text = "Click on the Yellow triangles to allow permissions \n\n 1. or 3. Location permission to show current location and weather info! \n 2. Notification permission to notify you of Apps with incoming notifications and Hourly TIME readouts \n 4. Activity state permission to display whether you're sitting STILL/WALKING/TRAVELLING, and since how long, the time. \n 5. ScreenTime prmission to know how long you've been using the phone for Today!"


                }
                "ST" -> {
                    llButtons.visibility = View.VISIBLE
                    btnOk.visibility = View.INVISIBLE
                    btnCancel.visibility = View.INVISIBLE
                    imgbtnShare.visibility = View.VISIBLE
                    ydayApp(applicationContext)
                    txContent.visibility = View.VISIBLE
                    val savedProfile = sharedPreferences.getString("twitterProfileName", "")
                    if (!savedProfile.isNullOrEmpty()) {
                        twitterProfileName = savedProfile
                    }
                    txTitle.text = " $twitterProfileName"
                    twSwitchUser.visibility = View.VISIBLE
                    twSwitchUser.setOnClickListener { showTwitterUsernameInputDialog() }
                    twProfilePic.visibility = View.VISIBLE
                    Picasso.get()
                        .load("https://unavatar.io/twitter/$twitterProfileName")
                        .placeholder(R.drawable.fact)
                        .error(R.drawable.fact)
                        .into(twProfilePic)

                    if (fetchedTweets.isEmpty()) {
                        ensurePrefs()
                        val jsonTweets = sharedPreferences.getString("fetchedTweetsJson", "")
                        if (!jsonTweets.isNullOrEmpty()) {
                            try {
                                val type = object : com.google.gson.reflect.TypeToken<ArrayList<String>>() {}.type
                                val parsed: ArrayList<String>? = Gson().fromJson(jsonTweets, type)
                                if (parsed != null) {
                                    fetchedTweets.clear()
                                    fetchedTweets.addAll(parsed.filterNotNull())
                                    listTweets.clear()
                                    listTweets.addAll(fetchedTweets)
                                }
                            } catch (e: Exception) {
                                Log.e("DialogActivity", "Error loading fetched tweets", e)
                            }
                        }
                    }

                    if (fetchedTweets.isEmpty()) {
                        rawTweets()
                    }

                    if (fetchedTweets.isNotEmpty()) {
                        val tw = fetchedTweets.random()
                        txContent.text = tw
                        updateWidget()
                    } else {
                        txContent.text = "No tweets available"
                    }
                }
                "SPEED" -> {
                    txTitle.text = "Weekly Speed"
                    val vpSteps = findViewById<ViewPager2>(R.id.vp_dialog)
                    val tabLayout = findViewById<TabLayout>(R.id.tab_layout)
                    vpSteps.visibility = View.VISIBLE
                    tabLayout.visibility = View.VISIBLE
                    imgbtnShare.visibility = View.GONE
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE

                    val currentDay = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7
                    val rawMaxSpeedToday = sharedPreferences.getInt("maxSpeedToday", 0)
                    val maxSpeedToday = if (rawMaxSpeedToday > 180) 0 else rawMaxSpeedToday

                    speedData.clear()
                    val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
                    val currentDayName = LocalDate.now().dayOfWeek.name
                    for (day in days) {
                        val speedVal = if (day == currentDayName) {
                            maxSpeedToday
                        } else {
                            val s = sharedPreferences.getInt("SPEED_$day", 0)
                            if (s > 180) 0 else s
                        }
                        speedData.add(speedVal.toString())
                    }

                    stepsMapsAdapter("speed", speedData)

                    // Set to a middle position for circular scrolling
                    val mid = 3500 - (3500 % 7) + currentDay
                    vpSteps.setCurrentItem(mid, false)

                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                }
                "WALKING", "stepsInfo" -> {
                    txTitle.text = "Active Sessions"
                    val vpSteps = findViewById<ViewPager2>(R.id.vp_dialog)
                    val tabLayout = findViewById<TabLayout>(R.id.tab_layout)
                    vpSteps.visibility = View.VISIBLE
                    tabLayout.visibility = View.VISIBLE
                    imgbtnShare.visibility = View.GONE
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE

                    val currentDay = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7
                    stepsData[currentDay] = stepsToday.toString()

                    stepsMapsAdapter("walk", stepsData)

                    // Set to a middle position for circular scrolling
                    val mid = 3500 - (3500 % 7) + currentDay
                    vpSteps.setCurrentItem(mid, false)

                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                }
                "screenTimeInfoWithoutDialog" -> {
                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    imgbtnShare.visibility = View.GONE

                    hashSetAppUsage.clear()
                    appUsageStats(applicationContext)
                    appPredictions()

                    val displayList = hashSetAppUsage
                        .sortedByDescending { it.usageTime.split(":")[0].trim().toIntOrNull() ?: 0 }
                        .map { AppUsage(getAppNameFromPkg(dialogActContext, it.appName), it.usageTime, it.appName) }

                    val rvScreenTime = findViewById<RecyclerView>(R.id.rv_screen_time)
                    val txAvgUsage = findViewById<TextView>(R.id.tx_avg_usage)

                    rvScreenTime.visibility = View.GONE
                    txAvgUsage.visibility = View.GONE

                    val maxUsage = displayList.firstOrNull()?.usageTime?.split(":")?.get(0)?.trim()?.toIntOrNull() ?: 1
                    rvScreenTime.layoutManager = LinearLayoutManager(this)
                    rvScreenTime.adapter = ScreenTimeAdapter(displayList, maxUsage)

                    totalUsage = sumTimes(hashSetAppUsage.map { it.usageTime })
                    val sT = totalUsage.split(":")
                    hour = sT[0].toIntOrNull() ?: 0
                    val min = sT.getOrElse(1) { "00" }
                    txAvgUsage.text = "Usage Today ~ $hour Hours : $min Mins"

                    if (hour != 0) {
                        if (hour < 2) {
                            remoteViews?.setTextViewText(R.id.tx_screenusage_state, "LOW")
                        } else if (hour in 2 until 5) {
                            remoteViews?.setTextViewText(R.id.tx_screenusage_state, "MODERATE")
                        } else if (hour in 5 until 8) {
                            remoteViews?.setTextViewText(R.id.tx_screenusage_state, "HIGH")
                        } else {
                            remoteViews?.setTextViewText(R.id.tx_screenusage_state, "EXCESSIVE")
                        }
                        remoteViews?.setTextViewText(R.id.tx_screentime, "$hour+")
                    }
                    remoteViews?.setTextViewText(R.id.tx_screentime, "$hour+")
                    appWidM.updateAppWidget(newAppWidget, remoteViews)
                }
                "screenTimeInfo" -> {
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    txTitle.text = "App Usage Analysis"
                    txContent.text = "Stats from ${beginCal.get(Calendar.DAY_OF_MONTH)}/${beginCal.get(Calendar.MONTH) + 1} to ${endCal.get(Calendar.DAY_OF_MONTH)}/${endCal.get(Calendar.MONTH) + 1}"

                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    imgbtnShare.visibility = View.GONE

                    hashSetAppUsage.clear()
                    appUsageStats(applicationContext)

                    val displayList = hashSetAppUsage
                        .sortedByDescending { it.usageTime.split(":")[0].trim().toIntOrNull() ?: 0 }
                        .map { AppUsage(getAppNameFromPkg(dialogActContext, it.appName), it.usageTime, it.appName) }

                    val rvScreenTime = findViewById<RecyclerView>(R.id.rv_screen_time)
                    val txAvgUsage = findViewById<TextView>(R.id.tx_avg_usage)

                    rvScreenTime.visibility = View.VISIBLE
                    txAvgUsage.visibility = View.VISIBLE

                    val maxUsage = displayList.firstOrNull()?.usageTime?.split(":")?.get(0)?.trim()?.toIntOrNull() ?: 1
                    rvScreenTime.layoutManager = LinearLayoutManager(this)
                    rvScreenTime.adapter = ScreenTimeAdapter(displayList, maxUsage)

                    totalUsage = sumTimes(hashSetAppUsage.map { it.usageTime })
                    val sT = totalUsage.split(":")
                    hour = sT[0].toIntOrNull() ?: 0
                    val min = sT.getOrElse(1) { "00" }
                    txAvgUsage.text = "Usage Today ~ $hour Hours : $min Mins"

                    remoteViews?.setTextViewText(R.id.tx_screentime, "$hour+")
                    appWidM.updateAppWidget(newAppWidget, remoteViews)
                }
                "AddNote" -> {
                    txTitle.text = "Add Note"
                    llButtons.visibility = View.VISIBLE
                    edtxDialog.visibility = View.VISIBLE
                    btnOk.visibility = View.VISIBLE
                    btnCancel.visibility = View.VISIBLE
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE
                    imgbtnShare.visibility = View.GONE
                    edtxDialog.hint = "Enter Note to be Pinned..."
                    edtxDialog.requestFocus()
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
                    btnOk.setOnClickListener {
                        if (edtxDialog.text.toString().isNotEmpty()) {
                            pinNote = edtxDialog.text.toString()
                            Thread { SetWallWorker.setWall(true, dialogActContext, showProgress = true) }.start()
                            finish()
                        }
                    }
                }
                "AddAnotherStock" -> {
                    window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    txTitle.text = "All Stocks"
                    edtxDialog.setBackgroundColor(android.R.color.darker_gray)
                    txContent.setBackgroundColor(android.R.color.white)
                    imgbtnAddAnotherStock.visibility = View.VISIBLE
                    imgbtnRefreshStocks.visibility = View.VISIBLE
                    glStocks.visibility = View.VISIBLE
                    populateStocksGrid()
                }
                "AddStock" -> {
                    imgbtnAddAnotherStock.visibility = View.VISIBLE
                    imgbtnRefreshStocks.visibility = View.VISIBLE
                    addStock()
                }
                "activitiesInfo" -> {
                    imgbtnRefreshStocks.visibility = View.INVISIBLE
                    imgbtnAddAnotherStock.visibility = View.INVISIBLE
                    txTitle.text = "Activity Details"
                    val container = findViewById<LinearLayout>(R.id.ll_activity_container)
                    container.visibility = View.VISIBLE
                    btnOk.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    val inflater = LayoutInflater.from(this)
                    val widgetView = inflater.inflate(R.layout.new_app_widget, container, false)

                    val stillLayout = widgetView.findViewById<RelativeLayout>(R.id.rl_still)
                    val walkingLayout = widgetView.findViewById<RelativeLayout>(R.id.rl_active)
                    val speedLayout = widgetView.findViewById<RelativeLayout>(R.id.rl_speed)

                    listOf(stillLayout, walkingLayout, speedLayout).forEach { layout ->
                        (layout.parent as? ViewGroup)?.removeView(layout)
                        layout.visibility = View.VISIBLE
                        container.addView(layout)
                    }

                   
                  /*  val txWalking = walkingLayout.findViewById<TextView>(R.id.rl_tx_walking_)

                    txWalking.text = "ACTIVE"


                    walkingLayout.findViewById<TextView>(R.id.rl_tx_steps).text = stepsToday.toString()
                    val weightKgAct = sharedPreferences.getInt("userWeightKg", 70).toDouble()
                    val heightCmAct = sharedPreferences.getInt("userHeightCm", 170).toDouble()
                    walkingLayout.findViewById<TextView>(R.id.rl_tx_cals).text = NewAppWidget.calculateCaloriesFromSteps(stepsToday, weightKgAct, heightCmAct).toInt().toString()
                    speedLayout.findViewById<TextView>(R.id.tx_speed).text = speedInKmph.toString()
                    speedLayout.findViewById<TextView>(R.id.tx_max_speed).text = sharedPreferences.getInt("maxSpeedToday", 0).toString()
                    stillLayout.findViewById<TextView>(R.id.tx_water_count).text = sharedPreferences.getInt("waterCount", 0).toString()*/
                }
                "AccessibilityPermDialog" -> {
                    AlertDialog.Builder(this)
                        .setTitle("Accessibility Permission Required")
                        .setMessage("Please enable Accessibility Service to lock the screen from the widget.")
                        .setPositiveButton("OK") { _, _ ->
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                addFlags(FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
                            })
                        }
                        .setNegativeButton("Not Now") { _, _ -> finish() }
                        .show()
                }
                "qrClick" -> {
                    makeToast(applicationContext, "yet2Impl")
                    finish()
                }
            }
        } catch (e: Exception) {
            Log.e("DialogActivity", "Error handling DialogIntent: $dialogIntentStr", e)
        }
    }

    private fun appPredictions() {
        val widgetScope = CoroutineScope(Dispatchers.Main)
        widgetScope.launch {
            predictedApps = withContext(Dispatchers.IO) {
                getPredictedAppsForCurrentTimeWindow(applicationContext, forceRefresh = true)
            }

            val rlIds = intArrayOf(R.id.rl_app1, R.id.rl_app2, R.id.rl_app3, R.id.rl_app4, R.id.rl_app5)
            val imgvIds = intArrayOf(R.id.imgv_app1, R.id.imgv_app2, R.id.imgv_app3, R.id.imgv_app4, R.id.imgv_app5)

            if (predictedApps.isNotEmpty()) {
                var count = 0
                for (i in predictedApps) {
                    if (count >= 5) break
                    try {
                        val bitmap = getCachedAppIcon(applicationContext, i.packageName)
                        if (bitmap != null) {
                            remoteViews?.setImageViewBitmap(imgvIds[count], bitmap)
                            remoteViews?.setViewVisibility(rlIds[count], View.VISIBLE)
                            count++
                        }
                    } catch (e: Exception) {
                        Log.e("DialogActivity", "Error setting predicted app icon for ${i.packageName}", e)
                    }
                }
                for (j in count until 5) {
                    remoteViews?.setViewVisibility(rlIds[j], View.GONE)
                }

                // 3. Trigger Widget Update
                appWidM.updateAppWidget(newAppWidget, remoteViews)
            } else {
                for (id in rlIds) {
                    remoteViews?.setViewVisibility(id, View.GONE)
                }
                appWidM.updateAppWidget(newAppWidget, remoteViews)
            }
        }
    }

    private fun ensurePrefs() {
        if (!isSharedPreferencesInitialized()) {
            sharedPreferences = getSharedPreferences("UserPreferences", MODE_PRIVATE)
            sharedPreferencesEditor = sharedPreferences.edit()
        }
    }



// Initialize client



    private fun addStock() {
        ensurePrefs()
        ApiClient.apiKey["token"] = "db5ndcpr01qv1n8vo4p0db5ndcpr01qv1n8vo4pg"
        val apiClient = DefaultApi()


        txTitle.text = "Add Stock"
        llButtons.visibility = View.VISIBLE
        edtxDialog.visibility = View.VISIBLE
        txContent.visibility = View.VISIBLE
        txContent.text = ""
        btnOk.visibility = View.GONE
        btnCancel.visibility = View.VISIBLE
        imgbtnShare.visibility = View.GONE
        edtxDialog.hint = "Enter the Stock, you're interested inn..."
        edtxDialog.requestFocus()

        var textWatcherJob: Job? = null
        edtxDialog.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                textWatcherJob?.cancel()
                val query = s?.toString()?.trim() ?: ""
                if (query.isNotEmpty()) {
                    textWatcherJob = lifecycleScope.launch(Dispatchers.IO) {
                        try {
                            delay(500)
                            val searchResult =
                                apiClient.symbolSearch(query, "").result?.getOrNull(0)
                            val symbol = searchResult?.symbol
                            val desc = searchResult?.description
                            withContext(Dispatchers.Main) {
                                if (symbol != null) {
                                    txContent.text = "Symbol: $symbol ($desc)"
                                    txContent.setOnClickListener {
                                        val baseUrlStr = "https://finnhub.io/api/v1/"
                                        val gson = GsonBuilder()
                                            .setLenient()
                                            .create()
                                        val retrofit = Retrofit.Builder()
                                            .baseUrl(baseUrlStr)
                                            .addConverterFactory(GsonConverterFactory.create(gson))
                                            .build()

                                        val apiService =
                                            retrofit.create(FinnhubApiService::class.java)

                                        lifecycleScope.launch(Dispatchers.IO) {
                                            try {
                                                val response = apiService.getQuote(
                                                    symbol,
                                                    "db5ndcpr01qv1n8vo4p0db5ndcpr01qv1n8vo4pg"
                                                )
                                                Log.d(
                                                    "FinnhubResult",
                                                    "Current $symbol Price: $${response.c}"
                                                )

                                                ensurePrefs()
                                                if (listStocks.isEmpty()) {
                                                    val jsonCurrent = sharedPreferences.getString("listStocks", "")
                                                    if (!jsonCurrent.isNullOrEmpty()) {
                                                        try {
                                                            val type = object : com.google.gson.reflect.TypeToken<ArrayList<Stock>>() {}.type
                                                            val parsed: ArrayList<Stock>? = Gson().fromJson(jsonCurrent, type)
                                                            if (parsed != null) {
                                                                listStocks = ArrayList(parsed.filterNotNull())
                                                            }
                                                        } catch (_: Exception) {}
                                                    }
                                                }

                                                listStocks.removeAll { it.symbol == symbol }
                                                listStocks.add(
                                                    Stock(
                                                        symbol,
                                                        desc.toString(),
                                                        response.c,
                                                        response.pc
                                                    )
                                                )
                                                sharedPreferencesEditor.putString("listStocks", Gson().toJson(listStocks)).commit()
                                                sharedPreferencesEditor.putString("selectedStockSymbol", symbol).commit()

                                                withContext(Dispatchers.Main) {
                                                    updateWidget()
                                                    finish()
                                                }
                                            } catch (e: Exception) {
                                                Log.e(
                                                    "FinnhubError",
                                                    "Error fetching data: ${e.message}"
                                                )
                                                withContext(Dispatchers.Main) {
                                                    makeToast(applicationContext, "Error adding stock: ${e.message.toString()}")
                                                    finish()
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    txContent.text = "No symbol found"
                                    txContent.setOnClickListener(null)
                                }
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                txContent.text = ""
                                txContent.setOnClickListener(null)
                            }
                        }
                    }
                } else {
                    txContent.text = ""
                    txContent.setOnClickListener(null)
                }
            }
        })

        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
    }



    private fun populateStocksGrid() {
        glStocks.removeAllViews()
        glStocks.columnCount = 2
        if (listStocks.isEmpty()) return

        ensurePrefs()
        val savedSymbol = sharedPreferences.getString("selectedStockSymbol", "")
        if (!savedSymbol.isNullOrEmpty()) {
            val idx = listStocks.indexOfFirst { it.symbol == savedSymbol }
            if (idx != -1) {
                selectedStockIndex = idx
            }
        }

        if (selectedStockIndex < 0 || selectedStockIndex >= listStocks.size) {
            selectedStockIndex = listStocks.lastIndex
        }

        for ((index, stock) in listStocks.withIndex()) {
            val isSelected = (index == selectedStockIndex)
            val row = index / 2
            val col = index % 2

            val itemLayout = RelativeLayout(this).apply {
                setPadding(16, 16, 16, 16)
                setBackgroundResource(if (isSelected) R.drawable.rounded_corner_selected else R.drawable.rounded_corner_gray)
                isClickable = true
                isFocusable = true

                val params = GridLayout.LayoutParams(
                    GridLayout.spec(row, 1f),
                    GridLayout.spec(col, 1f)
                ).apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    setMargins(8, 8, 8, 8)
                    gravity = Gravity.FILL_HORIZONTAL
                }
                layoutParams = params
            }

            val CLOSE_BUTTON_ID = View.generateViewId()

            val btnClose = ImageView(this).apply {
                id = CLOSE_BUTTON_ID
                setImageResource(android.R.drawable.ic_notification_clear_all)
                setColorFilter(android.graphics.Color.GRAY)
                isClickable = true
                isFocusable = true
                val btnSize = (24 * resources.displayMetrics.density).toInt()
                val btnParams = RelativeLayout.LayoutParams(btnSize, btnSize).apply {
                    addRule(RelativeLayout.ALIGN_PARENT_TOP)
                    addRule(RelativeLayout.ALIGN_PARENT_END)
                }
                layoutParams = btnParams
            }

            val contentLayout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                val contentParams = RelativeLayout.LayoutParams(
                    RelativeLayout.LayoutParams.MATCH_PARENT,
                    RelativeLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    addRule(RelativeLayout.LEFT_OF, CLOSE_BUTTON_ID)
                    addRule(RelativeLayout.CENTER_HORIZONTAL)
                    // Optional: add a small margin so it's not touching the button
                    topMargin = 8
                }
                layoutParams = contentParams
            }

            val tvName = TextView(this).apply {
                text = stock.sname
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(android.graphics.Color.WHITE)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }

            val tvPrice = TextView(this).apply {
                val diff = stock.s_cprice - stock.s_pprice
                val changeInt = Math.round(abs(diff)).toInt()
                val diffPercent = if (stock.s_pprice != 0.0) (abs(diff) / stock.s_pprice) * 100 else 0.0
                val changeStr = "($changeInt$)"
                text = "${stock.s_cprice} $ $changeStr (${String.format(java.util.Locale.US, "%.2f", diffPercent)}%)"
                if (stock.s_cprice > stock.s_pprice) {
                    setTextColor(android.graphics.Color.GREEN)
                } else if (stock.s_cprice < stock.s_pprice) {
                    setTextColor(android.graphics.Color.RED)
                } else {
                    setTextColor(android.graphics.Color.WHITE)
                }
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }

            contentLayout.addView(tvName)
            contentLayout.addView(tvPrice)



            itemLayout.addView(contentLayout)
            itemLayout.addView(btnClose)

            itemLayout.setOnClickListener {
                selectedStockIndex = index
                for (i in 0 until glStocks.childCount) {
                    val child = glStocks.getChildAt(i)
                    if (i == selectedStockIndex) {
                        child.setBackgroundResource(R.drawable.rounded_corner_selected)
                    } else {
                        child.setBackgroundResource(R.drawable.rounded_corner_gray)
                    }
                }

                ensurePrefs()
                sharedPreferencesEditor.putString("selectedStockSymbol", stock.symbol).apply()
                updateWidget()
                makeToast(applicationContext, "Selected ${stock.sname}")
            }

            btnClose.setOnClickListener {
                if (index in listStocks.indices) {
                    val removedStock = listStocks.removeAt(index)
                    ensurePrefs()
                    sharedPreferencesEditor.putString("listStocks", Gson().toJson(listStocks)).commit()

                    val savedSymbol = sharedPreferences.getString("selectedStockSymbol", "")
                    if (removedStock.symbol == savedSymbol) {
                        val newSymbol = listStocks.getOrNull(index.coerceAtMost(listStocks.lastIndex))?.symbol ?: ""
                        sharedPreferencesEditor.putString("selectedStockSymbol", newSymbol).commit()
                    }

                    updateWidget()
                    populateStocksGrid()
                    makeToast(applicationContext, "Removed ${removedStock.sname}")
                }
            }

            glStocks.addView(itemLayout)
        }
    }

    fun refreshAllStocks() {
        refreshAllStocks(this, pbRefreshStocks, imgbtnRefreshStocks) {
            populateStocksGrid()
            makeToast(applicationContext, "Stocks refreshed")
        }
    }

    private fun ydayApp(context: Context) {
        // Get yesterday's date
        val yesterday = LocalDate.now().minusDays(1)

// Combine with 6:00 PM (18:00) and current time zone
        val yesterday6Pm: ZonedDateTime = yesterday.atTime(LocalTime.now()).atZone(ZoneId.systemDefault())

// Get epoch milliseconds if needed
        val timestampMillis = yesterday6Pm.toInstant().toEpochMilli()
        val ydayAppName = getForegroundAppAtTime(context, timestampMillis)

        /*makeToast(context, "ydaY - " + SetWallWorker.getAppNameFromPkg(
            context,
            ydayAppName
        )
        )*/
    }

    fun checkBluetoothState(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        if (bluetoothAdapter == null) return
        if (!bluetoothAdapter!!.isEnabled) {
            menuBlue.setImageResource(R.drawable.blue_off)
            menuBlue.setBackgroundResource(R.drawable.rounded_corner_gray)
            return
        }
        val isConnected = isProfileConnected(bluetoothAdapter!!, android.bluetooth.BluetoothProfile.GATT) ||
                isProfileConnected(bluetoothAdapter!!, android.bluetooth.BluetoothProfile.A2DP) ||
                isProfileConnected(bluetoothAdapter!!, android.bluetooth.BluetoothProfile.HEADSET)
        
        if (isConnected) {
            menuBlue.setImageResource(R.drawable.blue_on)
            menuBlue.setBackgroundResource(R.drawable.rounded_corner_gray)
        } else {
            menuBlue.setImageResource(R.drawable.blue_red)
            menuBlue.setBackgroundResource(R.drawable.rounded_corner_light)
        }
    }

    @SuppressLint("MissingPermission", "WrongConstant")
    private fun isProfileConnected(adapter: BluetoothAdapter, profileType: Int): Boolean {
        return adapter.getProfileConnectionState(profileType) == android.bluetooth.BluetoothProfile.STATE_CONNECTED
        return adapter.getProfileConnectionState(profileType) == android.bluetooth.BluetoothProfile.STATE_CONNECTED
    }

    fun checkWifiState(context: Context)  {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        val isConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

        if (!wifiManager.isWifiEnabled) {
            menuWifi.setImageResource(R.drawable.wifi_off)
        } else {
            menuWifi.setImageResource(if (isConnected) R.drawable.wifi_on else R.drawable.wifi_on_but_not_connected)
        }
    }

    private fun checkTorchState() {
        menuTorch.setImageResource(if (sharedPreferences.getBoolean("Torch", false)) R.drawable.torch_on else R.drawable.torch_off)
    }

    private fun toggleTorch() {
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            // Devices without a camera report an empty list -> [0] would throw.
            val cameraId = cameraManager.cameraIdList.firstOrNull() ?: return
            val isTorchOn = sharedPreferences.getBoolean("Torch", false)
            cameraManager.setTorchMode(cameraId, !isTorchOn)
            sharedPreferencesEditor.putBoolean("Torch", !isTorchOn).apply()
            checkTorchState()
            remoteViews?.setImageViewResource(R.id.menu_torch, if (!isTorchOn) R.drawable.torch_on else R.drawable.torch_off)
            appWidM.updateAppWidget(newAppWidget, remoteViews)
        } catch (e: Exception) {
            Log.w("DialogActivity", "toggleTorch failed", e)
        }
    }

    fun sumTimes(times: List<String>): String {
        val totalDuration = times.fold(Duration.ZERO) { acc, time ->
            val parts = time.split(":").map { it.trim().toIntOrNull() ?: 0 }
            acc + (parts.getOrNull(0) ?: 0).minutes + (parts.getOrNull(1) ?: 0).seconds
        }
        return totalDuration.toComponents { hours, minutes, _, _ -> "%02d:%02d".format(hours, minutes) }
    }

    private fun stepsMapsAdapter(strType: String, stepsData: ArrayList<String>) {
    //    makeToast(applicationContext, "DA ~ " + strType)
        stepsAdapter = StepsAdapter(strType, stepsData)
        val vpSteps = findViewById<ViewPager2>(R.id.vp_dialog)
        vpSteps.adapter = stepsAdapter
        val tabLayout = findViewById<TabLayout>(R.id.tab_layout)

        tabLayout.removeAllTabs()
        for (i in 0 until 7) {
            tabLayout.addTab(tabLayout.newTab())
        }

        vpSteps.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                tabLayout.getTabAt(position % 7)?.select()
            }
        })

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val currentPos = vpSteps.currentItem
                val currentDay = currentPos % 7
                val targetDay = tab.position
                val diff = targetDay - currentDay
                vpSteps.setCurrentItem(currentPos + diff, true)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun updateWidget() {
        NewAppWidget.ensureStacks(applicationContext)
        val appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        val ids = appWidgetManager.getAppWidgetIds(ComponentName(applicationContext, NewAppWidget::class.java))
        if (ids.isNotEmpty() && NewAppWidget.remoteViews != null) {
            appWidgetManager.updateAppWidget(ids, NewAppWidget.remoteViews)
            appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.stack_view_stocks)
        }
        val intent = Intent(applicationContext, NewAppWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        sendBroadcast(intent)
    }

    private fun getAppNameFromPkg(context: Context, packageName: String?): String {
        if (packageName == null) return "Unknown"
        val pm = context.packageManager
        return try {
            val ai = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(ai).toString()
        } catch (e: NameNotFoundException) {
            packageName
        }
    }

    /**
     * Handles the "requestFeature" extra sent by a widget tile whose permission is
     * missing. The extra is consumed so a rotation or resume cannot replay the request.
     */
    private fun handleFeatureRequest(fromIntent: Intent?) {
        val featureName = fromIntent?.getStringExtra("requestFeature") ?: return
        fromIntent.removeExtra("requestFeature")

        // Hide the default dialog UI since we are only here to show a permission prompt.
        llDialog.visibility = View.INVISIBLE

        val feature = runCatching { FeaturePermission.valueOf(featureName) }.getOrNull()
        if (feature == null) {
            Log.e("DialogActivity", "Unknown requestFeature: $featureName")
            return
        }
        requestFeaturePermission(feature)
    }

    @SuppressLint("MissingPermission")
    private fun requestActTransitions() {
        ActivityTransitionReceiver.requestUpdates(applicationContext)
    }

    /**
     * Shows a rationale (if needed) and ensures the user is prompted for the permission
     * needed, then doing that feature's follow-up work.
     */
    fun requestFeaturePermission(feature: FeaturePermission) {
        if (feature == FeaturePermission.USAGE_STATS) {
            usageStatsPermissionDialog()
            return
        }
        if (feature == FeaturePermission.NOTIFICATIONS) {
            readNotificationsPermissionDialog()
            return
        }
        permissionRequester.ensure(
            feature,
            onDenied = { finish() }
        ) {
            when (feature) {
                FeaturePermission.STEPS -> {
                    try {
                        startForegroundService(Intent(this, StepsService::class.java))
                        requestActTransitions()
                } catch (_: Exception) {
                }
                }
                else -> Unit
            }
            updateWidget()
            finish()
        }
    }


    private fun usageStatsPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permission Request for App Usage Stats")
            .setMessage("App needs permission to get Usage stats to suggest apps to use, based on previously used App stats.. ")
            .setPositiveButton("OK") { dialog, _ ->
                UsageStatsChecker().requestUsageStatsPermission(this)
                dialog.dismiss()
                finish()
            }
            .setNegativeButton("Not now") { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            .show()
    }

    private fun readNotificationsPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Permission Request to Read all incoming notifications")
            .setMessage("App needs permission to Read all incoming notifications to notify you with Voice..")
            .setPositiveButton("OK") { dialog, _ ->
                if (!isNotificationListenerPermissionGranted()) {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                        addFlags(FLAG_ACTIVITY_NEW_TASK)
                    })
                }
                dialog.dismiss()
                finish()
            }
            .setNegativeButton("Not now") { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            .show()
    }

    private fun isNotificationListenerPermissionGranted(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        )
        val componentName = ComponentName(this, NotificationService::class.java)
        return enabledListeners?.contains(componentName.flattenToString()) ?: false
    }

    private fun toggleBluetooth() {
        // BLUETOOTH_CONNECT is required to read adapter.isEnabled and to toggle the
        // adapter on Android 12+. Below API 31 FeaturePermission.BLUETOOTH carries an
        // empty array, which the requester treats as already granted, so older devices
        // keep the original behaviour.
        permissionRequester.ensure(
            FeaturePermission.BLUETOOTH,
            onDenied = {
                makeToast(applicationContext, "Nearby Devices access is needed to switch Bluetooth")
                finish()
            }
        ) {
            bluetoothAdapter?.let { adapter ->
                val action = if (!adapter.isEnabled) BluetoothAdapter.ACTION_REQUEST_ENABLE else "android.bluetooth.adapter.action.REQUEST_DISABLE"
                bluetoothLauncher.launch(Intent(action))
            } ?: makeToast(applicationContext, "Bluetooth not supported")
            finish()
        }
    }



    override fun onResume() {
        super.onResume()
        if (isRecordingAudio) {
            menu2Record.setBackgroundResource(R.drawable.rounded_corner_selected)
        } else {
            menu2Record.setBackgroundResource(R.drawable.rounded_corner_gray)
        }
    }

    private fun startDirectRecording() {
        if (startVoiceRecording(applicationContext)) {
            isRecordingAudio = true
            Toast.makeText(this, "Voice recording started. Dialog will now close.", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "Failed to start voice recording", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopVoiceRecordingAndConfirmSave() {
        val stoppedSuccessfully = stopMediaRecorder()
        isRecordingAudio = false
        menu2Record.setBackgroundResource(R.drawable.rounded_corner_gray)

        val fileToSave = audioOutputFile
        if (!stoppedSuccessfully || fileToSave == null || !fileToSave.exists() || fileToSave.length() == 0L) {
            Toast.makeText(this, "Recording failed or empty", Toast.LENGTH_SHORT).show()
            fileToSave?.delete()
            audioOutputFile = null
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Save Recording")
            .setMessage("Recording stopped. Do you want to save this voice recording?")
            .setPositiveButton("Save") { dialog, _ ->
                makeToast(applicationContext, "Recording saved to: ${fileToSave.absolutePath}")
                audioOutputFile = null
                dialog.dismiss()
            }
            .setNegativeButton("Discard") { dialog, _ ->
                fileToSave.delete()
                audioOutputFile = null
                Toast.makeText(this, "Recording discarded", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
            .setOnCancelListener {
                fileToSave.delete()
                audioOutputFile = null
                Toast.makeText(this, "Recording discarded", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showTwitterUsernameInputDialog() {
        val input = EditText(this).apply {
            hint = "Enter Twitter username (e.g. NASA)"
            setText(twitterProfileName)
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle("Set Twitter Username")
            .setMessage("Enter a Twitter/X username to fetch tweets using Python (for free):")
            .setView(input)
            .setPositiveButton("Fetch") { _, _ ->
                val handle = input.text.toString().trim().removePrefix("@")
                if (handle.isNotEmpty()) {
                    twitterProfileName = handle
                    ensurePrefs()
                    sharedPreferencesEditor.putString("twitterProfileName", handle).apply()
                    txTitle.text = " $twitterProfileName"
                    fetchTweetsWithPython(handle)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun fetchTweetsWithPython(username: String) {
        txContent.text = "Fetching tweets for @$username via Python..."

        val fallbackAvatarUrl = "https://unavatar.io/twitter/$username"
        Picasso.get()
            .load(fallbackAvatarUrl)
            .placeholder(R.drawable.fact)
            .error(R.drawable.fact)
            .into(twSwitchUser)
        Picasso.get()
            .load(fallbackAvatarUrl)
            .placeholder(R.drawable.fact)
            .error(R.drawable.fact)
            .into(twProfilePic)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(applicationContext))
                }
                val py = Python.getInstance()
                val pyModule = py.getModule("twitter_scraper")
                val pyResult = pyModule.callAttr("get_user_tweets", username, 1000)

                var avatarUrl = ""

                val pyFetched = ArrayList<String>()

                if (pyResult.asMap().containsKey(PyObject.fromJava("tweets"))) {
                    val map = pyResult.asMap()
                    avatarUrl = map[PyObject.fromJava("avatar")]?.toString().orEmpty()
                    val pyList = map[PyObject.fromJava("tweets")]?.asList()
                    if (pyList != null) {
                        for (obj in pyList) {
                            val tweetText = obj.toString()
                            if (tweetText.isNotBlank()) {
                                pyFetched.add(tweetText)
                            }
                        }
                    }
                } else if (pyResult.asList() != null) {
                    val pyList = pyResult.asList()
                    for (obj in pyList) {
                        val tweetText = obj.toString()
                        if (tweetText.isNotBlank()) {
                            pyFetched.add(tweetText)
                        }
                    }
                }

                withContext(Dispatchers.Main) {
                    val finalAvatarUrl = if (avatarUrl.isNotBlank()) avatarUrl else fallbackAvatarUrl
                    Picasso.get()
                        .load(finalAvatarUrl)
                        .placeholder(R.drawable.fact)
                        .error(R.drawable.fact)
                        .into(twSwitchUser)
                    Picasso.get()
                        .load(finalAvatarUrl)
                        .placeholder(R.drawable.fact)
                        .error(R.drawable.fact)
                        .into(twProfilePic)

                    if (pyFetched.isNotEmpty() && !pyFetched[0].startsWith("Error") && !pyFetched[0].startsWith("Scraper initialization") && !pyFetched[0].startsWith("No tweets found") && !pyFetched[0].startsWith("Python Execution Error")) {
                        fetchedTweets.clear()
                        fetchedTweets.addAll(pyFetched)
                        listTweets.clear()
                        listTweets.addAll(fetchedTweets)
                        makeToast(applicationContext, "Total - ${fetchedTweets.size} tweets fetched!")
                        ensurePrefs()
                        sharedPreferencesEditor.putBoolean("TweetsFetched", true).apply()
                        sharedPreferencesEditor.putString("fetchedTweetsJson", Gson().toJson(fetchedTweets)).apply()
                        if (fetchedTweets.isNotEmpty()) {
                            txContent.text = fetchedTweets.random()
                        } else {
                            txContent.text = "No tweets available"
                        }
                        updateWidget()
                    } else {
                        val errMsg = pyFetched.firstOrNull() ?: "No tweets found."
                        txContent.text = errMsg
                        if (fetchedTweets.isEmpty()) {
                            rawTweets()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.d("Tw21", "Python tweet fetch error: ${e.message}")
                withContext(Dispatchers.Main) {
                    makeToast(applicationContext, "Python error: ${e.message}")
                    if (fetchedTweets.isEmpty()) {
                        rawTweets()
                    }
                    if (fetchedTweets.isNotEmpty()) {
                        txContent.text = fetchedTweets.random()
                    } else {
                        txContent.text = "No tweets available"
                    }
                }
            }
        }
    }

    private fun rawTweets() {
        val dataArray = TweetsJsonParser.parseJsonArrayFromRaw(this, R.raw.np_tweets) ?: return
        for (i in 0 until dataArray.length()) {
            // opt* accessors avoid JSONException on malformed entries.
            val text = dataArray.optJSONObject(i)?.optString("text").orEmpty()
            if (text.isNotEmpty() && !fetchedTweets.contains(text)) {
                fetchedTweets.add(text)
            }
        }
        listTweets.clear()
        listTweets.addAll(fetchedTweets)
        if (listTweets.isNotEmpty()) {
            val tw = listTweets.random()
            txContent.text = tw
            updateWidget()
        } else {
            txContent.text = "No tweets available"
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_SPEECH_INPUT && resultCode == RESULT_OK) {
            data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {
                txContent.text = it
                llButtons.visibility = View.VISIBLE
                imgbtnShare.visibility = View.VISIBLE
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_SPEECH_INPUT = 100
        lateinit var dialogIntentStr: String
        var listStocks: ArrayList<Stock> = ArrayList()
        private var lastStocksRefreshTimeMs: Long = 0

        var isRecordingAudio = false
        private var mediaRecorder: MediaRecorder? = null
        private var audioOutputFile: File? = null

        fun startVoiceRecording(context: Context): Boolean {
            return try {
                val recordingsDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
                if (!recordingsDir.exists()) {
                    recordingsDir.mkdirs()
                }
                val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
                audioOutputFile = File(recordingsDir, "Recording_$timestamp.m4a")

                mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context.applicationContext)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }

                mediaRecorder?.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioSamplingRate(44100)
                    setAudioEncodingBitRate(128000)
                    setOutputFile(audioOutputFile?.absolutePath)
                    setOnErrorListener { _, what, extra ->
                        Log.e("DialogActivity", "MediaRecorder error: what=$what, extra=$extra")
                    }
                    setOnInfoListener { _, what, extra ->
                        Log.i("DialogActivity", "MediaRecorder info: what=$what, extra=$extra")
                    }
                    prepare()
                    start()
                }
                true
            } catch (e: Exception) {
                Log.e("DialogActivity", "Error starting MediaRecorder", e)
                audioOutputFile?.delete()
                audioOutputFile = null
                try {
                    mediaRecorder?.release()
                } catch (ex: Exception) {
                    Log.e("DialogActivity", "Error releasing MediaRecorder", ex)
                }
                mediaRecorder = null
                false
            }
        }

        fun stopMediaRecorder(): Boolean {
            var success = true
            try {
                mediaRecorder?.stop()
            } catch (e: Exception) {
                Log.e("DialogActivity", "Error stopping MediaRecorder", e)
                success = false
            } finally {
                try {
                    mediaRecorder?.release()
                } catch (e: Exception) {
                    Log.e("DialogActivity", "Error releasing MediaRecorder", e)
                }
                mediaRecorder = null
            }
            return success
        }

        fun refreshAllStocks(
            context: Context,
            pb: ProgressBar? = null,
            btn: ImageButton? = null,
            onComplete: (() -> Unit)? = null
        ) {
            val now = android.os.SystemClock.elapsedRealtime()
            // Throttle: 10 mins for background (widget) refreshes, skip if UI buttons are provided (manual refresh)
            if (pb == null && btn == null && now - lastStocksRefreshTimeMs < 10 * 60 * 1000) return
            lastStocksRefreshTimeMs = now

            if (!isSharedPreferencesInitialized()) {
                sharedPreferences = context.getSharedPreferences("UserPreferences", MODE_PRIVATE)
                sharedPreferencesEditor = sharedPreferences.edit()
            }

            val jsonStocks = sharedPreferences.getString("listStocks", "")
            if (jsonStocks.isNullOrEmpty()) return

            val type = object : com.google.gson.reflect.TypeToken<ArrayList<Stock>>() {}.type
            val stocks: ArrayList<Stock> = Gson().fromJson(jsonStocks, type) ?: return

            pb?.visibility = View.VISIBLE
            btn?.visibility = View.GONE

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val apiService = Retrofit.Builder()
                        .baseUrl("https://finnhub.io/api/v1/")
                        .addConverterFactory(GsonConverterFactory.create(GsonBuilder().setLenient().create()))
                        .build()
                        .create(FinnhubApiService::class.java)

                    val updatedList = ArrayList<Stock>()
                    for (stock in stocks) {
                        try {
                            val response = apiService.getQuote(stock.symbol, "db5ndcpr01qv1n8vo4p0db5ndcpr01qv1n8vo4pg")
                            updatedList.add(Stock(stock.symbol, stock.sname, response.c, response.pc))
                        } catch (e: Exception) {
                            updatedList.add(stock)
                        }
                    }
                    listStocks.clear()
                    listStocks.addAll(updatedList)
                    sharedPreferencesEditor.putString("listStocks", Gson().toJson(listStocks)).commit()

                    withContext(Dispatchers.Main) {
                        NewAppWidget.ensureStacks(context)
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, NewAppWidget::class.java))
                        if (ids.isNotEmpty()) {
                            appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.stack_view_stocks)
                        }
                        val intent = Intent(context, NewAppWidget::class.java).apply {
                            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                        }
                        context.sendBroadcast(intent)
                        onComplete?.invoke()
                    }
                } catch (e: Exception) {
                    Log.e("DialogActivity", "Error refreshing stocks", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        pb?.visibility = View.GONE
                        btn?.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    private fun showTimerQuickAccessDialog() {
        val prefs = getSharedPreferences("UserPreferences", MODE_PRIVATE)
        val recentJson = prefs.getString("recent_timers", null)
        val recentTimers = ArrayList<Int>()
        if (!recentJson.isNullOrBlank()) {
            try {
                val type = object : com.google.gson.reflect.TypeToken<ArrayList<Int>>() {}.type
                val list: ArrayList<Int>? = Gson().fromJson(recentJson, type)
                if (list != null) recentTimers.addAll(list)
            } catch (_: Exception) {}
        }

        val defaultPresets = listOf(60, 300, 600, 900, 1800, 3600) // 1m, 5m, 10m, 15m, 30m, 1h
        val combinedTimers = LinkedHashSet<Int>()
        combinedTimers.addAll(recentTimers)
        combinedTimers.addAll(defaultPresets)

        val timerList = ArrayList(combinedTimers)
        val displayItems = ArrayList<String>()
        for (seconds in timerList) {
            displayItems.add(formatTimerDuration(seconds))
        }
        displayItems.add("+ Custom Timer...")

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Quick Timers")
        builder.setItems(displayItems.toTypedArray()) { _, which ->
            if (which == displayItems.size - 1) {
                showTimerPickerDialog()
            } else {
                val selectedSeconds = timerList[which]
                startTimerWithSeconds(selectedSeconds)
            }
        }
        builder.setOnCancelListener { finish() }
        builder.show()
    }

    private fun formatTimerDuration(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return when {
            hours > 0 && mins > 0 -> "$hours hr $mins min"
            hours > 0 -> "$hours hr"
            mins > 0 -> "$mins min"
            else -> "$secs sec"
        }
    }

    private fun startTimerWithSeconds(totalSeconds: Int) {
        if (totalSeconds > 0) {
            val triggerTimeMs = System.currentTimeMillis() + (totalSeconds * 1000L)

            saveRecentTimer(totalSeconds)

            // 1. Schedule AlarmManager broadcast for notification when countdown finishes
            try {
                val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val alarmIntent = Intent(this, AlarmBroadcastReceiver::class.java).apply {
                    putExtra("alertSub", "Timer Finished! (${formatTimerDuration(totalSeconds)})")
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    this,
                    (System.currentTimeMillis() % 10000).toInt(),
                    alarmIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMs,
                    pendingIntent
                )
            } catch (e: Exception) {
                Log.e("DialogActivity", "Error setting alarm timer", e)
            }

            // 2. Launch system AlarmClock timer if available
            try {
                val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, totalSeconds)
                    putExtra(AlarmClock.EXTRA_MESSAGE, "Timer")
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                if (intent.resolveActivity(packageManager) != null) {
                    startActivity(intent)
                }
            } catch (e: Exception) {
                Log.e("DialogActivity", "Error launching system timer intent", e)
            }

            // 3. Speak out passed minutes if less than 11 minutes
            if (totalSeconds < 660 && totalSeconds >= 60) {
                val totalMinutes = totalSeconds / 60
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    val millis = totalSeconds * 1000L
                    object : CountDownTimer(millis, 1000L) {
                        private var lastAnnouncedMinute = 0

                        override fun onTick(millisUntilFinished: Long) {
                            val elapsedSeconds = (millis - millisUntilFinished) / 1000
                            val passedMinutes = (elapsedSeconds / 60).toInt()
                            if (passedMinutes > lastAnnouncedMinute && passedMinutes <= totalMinutes) {
                                lastAnnouncedMinute = passedMinutes
                              //  val phrase = if (passedMinutes == 1) "1" else "$passedMinutes"
                                SpeakService.speakOut("" + passedMinutes)
                            }
                        }

                        override fun onFinish() {}
                    }.start()
                }
            }

            makeToast(applicationContext, "Timer set for ${formatTimerDuration(totalSeconds)}")
        } else {
            makeToast(applicationContext, "Please select a valid timer duration")
        }
        finish()
    }

    private fun saveRecentTimer(seconds: Int) {
        val prefs = getSharedPreferences("UserPreferences", MODE_PRIVATE)
        val recentJson = prefs.getString("recent_timers", null)
        val recentTimers = ArrayList<Int>()
        if (!recentJson.isNullOrBlank()) {
            try {
                val type = object : com.google.gson.reflect.TypeToken<ArrayList<Int>>() {}.type
                val list: ArrayList<Int>? = Gson().fromJson(recentJson, type)
                if (list != null) recentTimers.addAll(list)
            } catch (_: Exception) {}
        }
        recentTimers.remove(seconds)
        recentTimers.add(0, seconds)
        if (recentTimers.size > 5) {
            recentTimers.subList(5, recentTimers.size).clear()
        }
        prefs.edit().putString("recent_timers", Gson().toJson(recentTimers)).apply()
    }

    private fun showTimerPickerDialog() {
        val timePickerDialog = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                val totalSeconds = (hourOfDay * 3600) + (minute * 60)
                startTimerWithSeconds(totalSeconds)
            },
            0,
            0,
            true
        )
        timePickerDialog.setTitle("Set Countdown Timer")
        timePickerDialog.setOnCancelListener { finish() }
        timePickerDialog.show()
    }

    private fun launchFoodCamera() {
        try {
            val imageDir = File(cacheDir, "images").apply { mkdirs() }
            val photoFile = File.createTempFile("food_photo_", ".jpg", imageDir)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", photoFile)
            foodPhotoUri = uri
            takeFoodPhotoLauncher.launch(uri)
        } catch (e: Exception) {
            makeToast(applicationContext, "Error preparing camera: ${e.message}")
        }
    }

    private fun showFoodHistory() {
        setFinishOnTouchOutside(false)
        llMenu.visibility = View.GONE
        txTitle.text = "Food Calorie History"
        txTitle.visibility = View.VISIBLE

        txContent.visibility = View.VISIBLE
        txContent.gravity = Gravity.START or Gravity.TOP
        txContent.movementMethod = ScrollingMovementMethod()
        val contentParams = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            addRule(RelativeLayout.BELOW, R.id.tx_dialog_title)
            setMargins(16, 8, 16, 16)
        }
        txContent.layoutParams = contentParams

        llButtons.visibility = View.VISIBLE
        btnOk.visibility = View.VISIBLE
        imgbtnShare.visibility = View.VISIBLE
        btnCancel.visibility = View.GONE

        val prefs = getSharedPreferences("UserPreferences", MODE_PRIVATE)
        val todayStr = java.time.LocalDate.now().toString()
        val entriesKey = "food_entries_$todayStr"
        val gson = com.google.gson.Gson()
        val type = object : com.google.gson.reflect.TypeToken<ArrayList<FoodEntry>>() {}.type
        val existingJson = prefs.getString(entriesKey, null)
        val entries: ArrayList<FoodEntry> = if (existingJson != null) {
            gson.fromJson(existingJson, type) ?: ArrayList()
        } else {
            ArrayList()
        }

        val totalCalories = entries.sumOf { it.calories }
        val weightKgInt = prefs.getInt("userWeightKg", 70)
        val heightCmInt = prefs.getInt("userHeightCm", 170)

        val ssb = android.text.SpannableStringBuilder()
        val settingsPrompt = "⚙️ Update Weight & Height (${weightKgInt}kg, ${heightCmInt}cm)\n"
        val settingsStart = ssb.length
        ssb.append(settingsPrompt)
        ssb.setSpan(object : android.text.style.ClickableSpan() {
            override fun onClick(widget: View) {
                showWeightHeightDialog()
            }
            override fun updateDrawState(ds: android.text.TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = true
                ds.color = resources.getColor(android.R.color.holo_blue_light, theme)
            }
        }, settingsStart, settingsStart + settingsPrompt.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        ssb.append("📅 Today's Food Log ($todayStr)\n\n")
        if (entries.isEmpty()) {
            ssb.append("No food items logged yet today.\n\n")
        } else {
            for ((index, entry) in entries.withIndex()) {
                val isExpanded = expandedFoodEntries.contains(index)
                val headerText = "${index + 1}. [${entry.timestamp}] +${entry.calories} kcal  ${if (isExpanded) "▲" else "▼"}\n"
                val start = ssb.length
                ssb.append(headerText)
                if (isExpanded) {
                    val indentedDetails = entry.description.lines().joinToString("\n") { "   $it" }
                    ssb.append("$indentedDetails\n\n")
                } else {
                    ssb.append("\n")
                }

                ssb.setSpan(object : android.text.style.ClickableSpan() {
                    override fun onClick(widget: View) {
                        if (expandedFoodEntries.contains(index)) {
                            expandedFoodEntries.remove(index)
                        } else {
                            expandedFoodEntries.add(index)
                        }
                        showFoodHistory()
                    }
                    override fun updateDrawState(ds: android.text.TextPaint) {
                        super.updateDrawState(ds)
                        ds.isUnderlineText = false
                        ds.color = resources.getColor(android.R.color.white, theme)
                    }
                }, start, start + headerText.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        val summary = NewAppWidget.calculateCalorieSummary(this, totalCalories, stepsToday)
        val burntCalories = summary.stepCalories
        val weightChangeKg = java.lang.Math.abs(summary.netDeficit) / 7700.0

        val weightChangeText = if (summary.netDeficit >= 0) {
            "Deficit: ${summary.netDeficit} kcal (-${String.format(java.util.Locale.getDefault(), "%.2f", weightChangeKg)} kg Loss)"
        } else {
            "Surplus: +${-summary.netDeficit} kcal (+${String.format(java.util.Locale.getDefault(), "%.2f", weightChangeKg)} kg Gain)"
        }

        ssb.append("🔥 Total Consumed: $totalCalories kcal | Burnt: $burntCalories kcal\n")
        ssb.append("⚖️ Daily Balance: $weightChangeText")
        txContent.text = ssb
        txContent.movementMethod = android.text.method.LinkMovementMethod.getInstance()
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun showWeightHeightDialog() {
        val prefs = getSharedPreferences("UserPreferences", MODE_PRIVATE)
        val currentWeight = prefs.getInt("userWeightKg", 70)
        val currentHeight = prefs.getInt("userHeightCm", 170)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
        }

        val weightInput = EditText(this).apply {
            hint = "Weight (kg)"
            setText(currentWeight.toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val heightInput = EditText(this).apply {
            hint = "Height (cm)"
            setText(currentHeight.toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        layout.addView(weightInput)
        layout.addView(heightInput)

        AlertDialog.Builder(this)
            .setTitle("Set Weight & Height")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val w = weightInput.text.toString().toIntOrNull() ?: currentWeight
                val h = heightInput.text.toString().toIntOrNull() ?: currentHeight
                prefs.edit()
                    .putInt("userWeightKg", w)
                    .putInt("userHeightCm", h)
                    .apply()
                makeToast(this, "Updated: ${w}kg, ${h}cm")
                showFoodHistory()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun analyzeFoodCalories(uri: Uri) {
        setFinishOnTouchOutside(false)
        llMenu.visibility = View.GONE
        txTitle.text = "Food Calorie Analysis"
        txTitle.visibility = View.VISIBLE

        val pbFoodLoading = findViewById<ProgressBar>(R.id.pb_food_loading)
        pbFoodLoading?.visibility = View.VISIBLE

        val bitmap = loadOrientedBitmap(uri)
        if (bitmap != null) {
            imgvSongCover.setImageBitmap(bitmap)
            imgvSongCover.visibility = View.VISIBLE
            val sizePx = (80 * resources.displayMetrics.density).toInt()
            val params = RelativeLayout.LayoutParams(sizePx, sizePx).apply {
                addRule(RelativeLayout.ALIGN_PARENT_TOP)
                addRule(RelativeLayout.ALIGN_PARENT_END)
                setMargins(16, 16, 16, 16)
            }
            imgvSongCover.layoutParams = params
            imgvSongCover.scaleType = ImageView.ScaleType.CENTER_CROP
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                imgvSongCover.outlineProvider = object : android.view.ViewOutlineProvider() {
                    override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, 16f * resources.displayMetrics.density)
                    }
                }
                imgvSongCover.clipToOutline = true
            }
        }

        txContent.text = "Analyzing food image using Gemini AI...\nPlease wait a moment."
        txContent.visibility = View.VISIBLE
        txContent.gravity = Gravity.START or Gravity.TOP
        txContent.movementMethod = ScrollingMovementMethod()
        val contentParams = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            addRule(RelativeLayout.BELOW, R.id.pb_food_loading)
            setMargins(16, 8, 16, 16)
        }
        txContent.layoutParams = contentParams

        llButtons.visibility = View.VISIBLE
        btnOk.visibility = View.VISIBLE
        imgbtnShare.visibility = View.VISIBLE
        btnCancel.visibility = View.GONE

        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        lifecycleScope.launch {
            try {
                val currentBitmap = bitmap ?: loadOrientedBitmap(uri)
                if (currentBitmap == null) {
                    pbFoodLoading?.visibility = View.GONE
                    txContent.text = "Failed to load captured food image."
                    return@launch
                }

                val scaledBitmap = scaleBitmapDown(currentBitmap, 512)
                val prompt = "Identify the food item(s) in this photo. Estimate portion size, calculate total calories, and provide a breakdown of macronutrients (protein, carbs, fat). Present the response clearly with bullet points."

                val responseText = callGeminiApi(scaledBitmap, prompt)

                pbFoodLoading?.visibility = View.GONE
                val loadedParams = RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    addRule(RelativeLayout.BELOW, R.id.tx_dialog_title)
                    setMargins(16, 8, 16, 16)
                }
                txContent.layoutParams = loadedParams

                if (!responseText.isNullOrEmpty()) {
                    val calories = parseCalories(responseText)
                    val summarizedText = summarizeFoodResponse(responseText, calories)
                    txContent.text = summarizedText

                    val prefs = getSharedPreferences("UserPreferences", MODE_PRIVATE)
                    val todayStr = java.time.LocalDate.now().toString()
                    val entriesKey = "food_entries_$todayStr"
                    val gson = com.google.gson.Gson()
                    val type = object : com.google.gson.reflect.TypeToken<ArrayList<FoodEntry>>() {}.type
                    val existingJson = prefs.getString(entriesKey, null)
                    val entries: ArrayList<FoodEntry> = if (existingJson != null) {
                        gson.fromJson(existingJson, type) ?: ArrayList()
                    } else {
                        ArrayList()
                    }

                    val timeStr = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                    val fullResponseText = summarizedText
                    
                    val isDuplicate = entries.any { it.description == fullResponseText && it.calories == (if (calories > 0) calories else 0) }
                    if (!isDuplicate) {
                        entries.add(FoodEntry(timeStr, fullResponseText, if (calories > 0) calories else 0))
                        val updatedJson = gson.toJson(entries)
                        prefs.edit().putString(entriesKey, updatedJson).apply()

                        val totalCalories = entries.sumOf { it.calories }
                        prefs.edit().putInt("food_calories_$todayStr", totalCalories).apply()
                    }
                } else {
                    txContent.text = "Unable to estimate calories for this image."
                }
            } catch (ex: Exception) {
                ex.printStackTrace()
                pbFoodLoading?.visibility = View.GONE
                val loadedParams = RelativeLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    addRule(RelativeLayout.BELOW, R.id.tx_dialog_title)
                    setMargins(16, 8, 16, 16)
                }
                txContent.layoutParams = loadedParams

                val msg = ex.message ?: ""
                if (msg.contains("403") || msg.contains("Permission denied")) {
                    txContent.text = "Gemini API Access Denied (HTTP 403).\n\nTo resolve this:\n1. Go to Google Cloud Console or Google AI Studio.\n2. Enable the 'Generative Language API' for your project/API key."
                } else if (msg.contains("high demand") || msg.contains("overloaded") || msg.contains("503") || msg.contains("resource_exhausted")) {
                    txContent.text = "The AI model is currently experiencing high demand.\n\nPlease try again in a few moments."
                } else {
                    txContent.text = "Error analyzing food: ${ex.localizedMessage ?: ex.message}"
                }
                makeToast(applicationContext, "Error: ${ex.message}")
            }
        }
    }

    private fun parseCalories(text: String): Int {
        val patterns = listOf(
            Regex("(?i)(?:total\\s+calories|estimated\\s+calories|calories|kcal|cal)[:\\s]*(\\d+)"),
            Regex("(?i)(\\d+)\\s*(?:kcal|calories|cal|kCal)"),
            Regex("(?i)(?:approx\\.?|around)\\s*(\\d+)\\s*(?:kcal|calories|cal)")
        )
        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                val value = match.groupValues[1].toIntOrNull()
                if (value != null && value > 0) return value
            }
        }
        val fallback = Regex("(\\d{2,4})").find(text)
        return fallback?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    private fun cleanFoodName(raw: String): String {
        var name = raw
            .replace(Regex("#{1,6}\\s*"), "")
            .replace(Regex("\\*\\*|__|\\*|_"), "")
            .replace(Regex("(?i)^(food\\s*item[s]?|identified\\s*food\\s*item[s]?|food|portion\\s*size|item|description)\\s*[:\\-\\s]*"), "")
            .trim()

        if (name.isEmpty() || name.length < 2 || name.lowercase().contains("food item") || name.lowercase().contains("identified food")) {
            return ""
        }
        return name
    }

    private fun summarizeFoodResponse(text: String, calories: Int): String {
        val lines = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { line ->
                val lower = line.lowercase()
                !lower.startsWith("based on") &&
                !lower.startsWith("here is") &&
                !lower.startsWith("sure") &&
                !lower.startsWith("i can") &&
                !lower.startsWith("the image")
            }

        var foodItem = ""
        for (line in lines) {
            val cleaned = cleanFoodName(line.removePrefix("-").removePrefix("*").removePrefix("•").trim())
            if (cleaned.isNotEmpty() && !cleaned.lowercase().contains("calories") && !cleaned.lowercase().contains("macronutrient")) {
                foodItem = cleaned
                break
            }
        }
        if (foodItem.isEmpty()) {
            foodItem = lines.firstOrNull()?.let { cleanFoodName(it.removePrefix("-").removePrefix("*").removePrefix("•").trim()) } ?: "Food Item"
            if (foodItem.isEmpty()) foodItem = "Food Item"
        }

        return buildString {
            append("🍽️ Food: $foodItem\n")
            if (calories > 0) {
                append("🔥 Estimated Calories: $calories kcal\n")
            }
            for (line in lines) {
                val cleanLine = line.removePrefix("-").removePrefix("*").removePrefix("•").trim()
                val cleanedName = cleanFoodName(cleanLine)
                if (cleanedName.isNotEmpty() && !cleanedName.equals(foodItem, ignoreCase = true) && !cleanedName.lowercase().contains("calories")) {
                    append("• $cleanedName\n")
                }
            }
        }.trim()
    }

    private fun getSigningCertSha1(): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                packageInfo.signatures
            }
            if (signatures != null && signatures.isNotEmpty()) {
                val md = java.security.MessageDigest.getInstance("SHA1")
                val digest = md.digest(signatures[0].toByteArray())
                digest.joinToString("") { "%02x".format(it) }.uppercase()
            } else {
                ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    private suspend fun callGeminiApi(bitmap: Bitmap, prompt: String): String = withContext(Dispatchers.IO) {
        val modelsToTry = listOf("gemini-3.8-flash", "gemini-3.7-flash", "gemini-3.5-flash-lite")
        var lastException: Exception? = null

        val waitingTexts = listOf(
            "almost there, pls wait a bit..",
            "analyzing food nutrients, almost done...",
            "switching AI engine, give us a moment...",
            "crunching numbers and calories, hang on...",
            "refining analysis with secondary model..."
        )
        var msgIndex = 0

        for (modelName in modelsToTry) {
            if (modelName != modelsToTry.first()) {
                val msg = waitingTexts[msgIndex % waitingTexts.size]
                msgIndex++
                withContext(Dispatchers.Main) {
                    Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
                }
            }

            val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                .generativeModel(modelName)

            for (attempt in 1..3) {
                try {
                    val contentPrompt = content {
                        image(bitmap)
                        text(prompt)
                    }

                    val response = model.generateContent(contentPrompt)
                    val textRes = response.text
                    if (!textRes.isNullOrEmpty()) {
                        return@withContext textRes
                    }
                } catch (ex: Exception) {
                    lastException = ex
                    val errMessage = (ex.message ?: "").lowercase()
                    val isHighDemand = errMessage.contains("high demand") || errMessage.contains("overloaded") || errMessage.contains("503") || errMessage.contains("resource_exhausted")

                    if (isHighDemand && attempt < 3) {
                        val msg = waitingTexts[msgIndex % waitingTexts.size]
                        msgIndex++
                        withContext(Dispatchers.Main) {
                            Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
                        }
                        kotlinx.coroutines.delay(1000L * attempt)
                        continue
                    }
                    break
                }
            }
        }
        throw lastException ?: Exception("This model is currently experiencing high demand.")
    }

    private fun loadOrientedBitmap(uri: Uri): Bitmap? {
        return try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val bitmap = BitmapFactory.decodeStream(inputStream) ?: return null
                contentResolver.openInputStream(uri)?.use { exifStream ->
                    val exif = android.media.ExifInterface(exifStream)
                    val orientation = exif.getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )
                    val matrix = Matrix()
                    when (orientation) {
                        android.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                        android.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                        android.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                    }
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                } ?: bitmap
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) {
            return bitmap
        }
        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (width > height) {
            newWidth = maxDimension
            newHeight = (maxDimension / ratio).toInt()
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * ratio).toInt()
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun showInterstitialAdThen(onAdDismissed: () -> Unit) {

        makeToast(applicationContext, "loading Ad.. pls Wait!")
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(
            this,
            getString(R.string.admob_interestial_ad),
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(interstitialAd: InterstitialAd) {
                    if (isFinishing || isDestroyed) {
                        onAdDismissed()
                        return
                    }
                    interstitialAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            onAdDismissed()
                        }

                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            onAdDismissed()
                        }
                    }
                    interstitialAd.show(this@DialogActivity)
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    onAdDismissed()
                }
            }
        )
    }

    private fun showMultipleInterstitialAdsThen(count: Int, onComplete: () -> Unit) {
        if (count <= 0) {
            onComplete()
            return
        }
        showInterstitialAdThen {
            showMultipleInterstitialAdsThen(count - 1, onComplete)
        }
    }

    private fun getWeeklyUnlocksData(context: Context): List<DailyUnlockInfo> {
        val prefs = context.getSharedPreferences("UserPreferences", MODE_PRIVATE)
        val result = mutableListOf<DailyUnlockInfo>()
        val cal = java.util.Calendar.getInstance()
        val todayDateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)

        cal.add(java.util.Calendar.DAY_OF_YEAR, -6)

        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val dayNameFormat = java.text.SimpleDateFormat("EEE", java.util.Locale.US)
        val displayDateFormat = java.text.SimpleDateFormat("dd MMM", java.util.Locale.US)

        for (i in 0..6) {
            val dateStr = dateFormat.format(cal.time)
            val dayName = dayNameFormat.format(cal.time)
            val formattedDate = displayDateFormat.format(cal.time)
            val isToday = (dateStr == todayDateStr)

            val count = if (isToday) {
                prefs.getInt("unlocks_$dateStr", prefs.getInt("unlockCount", 0))
            } else {
                prefs.getInt("unlocks_$dateStr", 0)
            }

            result.add(DailyUnlockInfo(dateStr, dayName, formattedDate, count, isToday))
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    private fun showUnlocksHistoryContainer() {
        setFinishOnTouchOutside(true)
        llMenu.visibility = View.GONE

        val llUnlocksContainer = findViewById<LinearLayout>(R.id.ll_unlocks_container)
        llUnlocksContainer.visibility = View.VISIBLE

        txTitle.text = "Screen Unlocks (Last 7 Days)"
        txTitle.visibility = View.VISIBLE

        imgbtnShare.visibility = View.GONE
        btnOk.visibility = View.GONE
        btnCancel.visibility = View.GONE
        imgbtnRefreshStocks.visibility = View.GONE
        imgbtnAddAnotherStock.visibility = View.GONE

        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val tvTotal = findViewById<TextView>(R.id.tx_unlocks_summary_total)
        val tvAvg = findViewById<TextView>(R.id.tx_unlocks_summary_avg)
        val llDaysList = findViewById<LinearLayout>(R.id.ll_unlocks_days_list)

        llDaysList.removeAllViews()

        val weeklyData = getWeeklyUnlocksData(this)
        val totalUnlocks = weeklyData.sumOf { it.unlockCount }
        val avgUnlocks = if (weeklyData.isNotEmpty()) totalUnlocks.toDouble() / weeklyData.size else 0.0

        tvTotal.text = "Total Unlocks (Week): $totalUnlocks"
        tvAvg.text = String.format(java.util.Locale.US, "Daily Average: %.1f unlocks/day", avgUnlocks)

        for (item in weeklyData) {
            val rowView = layoutInflater.inflate(R.layout.item_unlock_day, llDaysList, false)
            val tvDayName = rowView.findViewById<TextView>(R.id.tx_day_name)
            val tvDate = rowView.findViewById<TextView>(R.id.tx_day_date)
            val tvCount = rowView.findViewById<TextView>(R.id.tx_day_count)
            val pbBar = rowView.findViewById<ProgressBar>(R.id.pb_day_unlocks)
            val badgeToday = rowView.findViewById<View>(R.id.badge_today)

            val count = item.unlockCount
            val barColor = when {
                count < 35 -> android.graphics.Color.parseColor("#4CAF50") // Green (< 35)
                count in 35..90 -> android.graphics.Color.parseColor("#FFEB3B") // Yellow (35 - 90)
                count in 91..125 -> android.graphics.Color.parseColor("#FF9800") // Orange (90 - 125)
                else -> android.graphics.Color.parseColor("#F44336") // Red (> 125)
            }

            tvDayName.text = if (item.isToday) "${item.dayName} (Today)" else item.dayName
            tvDate.text = item.formattedDate
            tvCount.text = "$count unlocks"
            tvCount.setTextColor(barColor)

            pbBar.max = 150
            pbBar.progress = count.coerceAtMost(150)
            pbBar.progressTintList = android.content.res.ColorStateList.valueOf(barColor)

            if (item.isToday) {
                badgeToday.visibility = View.VISIBLE
                tvDayName.setTextColor(android.graphics.Color.parseColor("#00E676"))
            } else {
                badgeToday.visibility = View.GONE
                tvDayName.setTextColor(android.graphics.Color.WHITE)
            }

            llDaysList.addView(rowView)
        }
    }

    private fun showCabFareContainer() {
        setFinishOnTouchOutside(true)
        llMenu.visibility = View.GONE

        val llCabFareContainer = findViewById<LinearLayout>(R.id.ll_cabfare_container)
        llCabFareContainer.visibility = View.VISIBLE

        txTitle.text = "Cab Fare Estimates"
        txTitle.visibility = View.VISIBLE

        imgbtnShare.visibility = View.GONE
        btnOk.visibility = View.GONE
        btnCancel.visibility = View.GONE
        imgbtnRefreshStocks.visibility = View.GONE
        imgbtnAddAnotherStock.visibility = View.GONE

        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val edtxSource = findViewById<EditText>(R.id.edtx_cab_source)
        val edtxDest = findViewById<EditText>(R.id.edtx_cab_destination)
        val btnUseCurrentLocation = findViewById<ImageButton>(R.id.btn_use_current_location)
        val btnCheckEstimates = findViewById<Button>(R.id.btn_check_cab_estimates)
        val pbCabLoading = findViewById<ProgressBar>(R.id.pb_cab_loading)
        val tvCabRouteInfo = findViewById<TextView>(R.id.tx_cab_route_info)
        val rvCabEstimates = findViewById<RecyclerView>(R.id.rv_cab_estimates)

        btnUseCurrentLocation.setOnClickListener {
            fetchCurrentLocation()
        }

        btnCheckEstimates.setOnClickListener {
            val src = edtxSource.text.toString().trim()
            val dest = edtxDest.text.toString().trim()
            if (src.isEmpty() || dest.isEmpty()) {
                Toast.makeText(this, "Please enter both source and destination", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            fetchCabEstimates(src, dest, pbCabLoading, tvCabRouteInfo, rvCabEstimates)
        }
    }

    private fun fetchCurrentLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
            return
        }

        val edtxSource = findViewById<EditText>(R.id.edtx_cab_source)
        edtxSource.hint = "Fetching current location..."

        try {
            val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this)
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        var resolvedAddress = ""
                        try {
                            val geocoder = android.location.Geocoder(this@DialogActivity, java.util.Locale.getDefault())
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val countDownLatch = java.util.concurrent.CountDownLatch(1)
                                geocoder.getFromLocation(location.latitude, location.longitude, 1) { addrs ->
                                    if (addrs.isNotEmpty()) {
                                        val addr = addrs[0]
                                        val subLoc = addr.subLocality?.trim()
                                        val loc = addr.locality?.trim()
                                        resolvedAddress = when {
                                            !subLoc.isNullOrBlank() && !loc.isNullOrBlank() && !subLoc.equals(loc, ignoreCase = true) -> "$subLoc, $loc"
                                            !subLoc.isNullOrBlank() -> subLoc
                                            !loc.isNullOrBlank() -> loc
                                            else -> addr.thoroughfare ?: addr.getAddressLine(0) ?: ""
                                        }
                                    }
                                    countDownLatch.countDown()
                                }
                                countDownLatch.await(2, java.util.concurrent.TimeUnit.SECONDS)
                            } else {
                                @Suppress("DEPRECATION")
                                val addrs = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                                if (!addrs.isNullOrEmpty()) {
                                    val addr = addrs[0]
                                    val subLoc = addr.subLocality?.trim()
                                    val loc = addr.locality?.trim()
                                    resolvedAddress = when {
                                        !subLoc.isNullOrBlank() && !loc.isNullOrBlank() && !subLoc.equals(loc, ignoreCase = true) -> "$subLoc, $loc"
                                        !subLoc.isNullOrBlank() -> subLoc
                                        !loc.isNullOrBlank() -> loc
                                        else -> addr.thoroughfare ?: addr.getAddressLine(0) ?: ""
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("DialogActivity", "Geocoder location error", e)
                        }

                        withContext(Dispatchers.Main) {
                            if (resolvedAddress.isNotBlank()) {
                                edtxSource.setText(resolvedAddress)
                            } else {
                                edtxSource.setText("Current Location (${String.format(java.util.Locale.US, "%.3f, %.3f", location.latitude, location.longitude)})")
                            }
                        }
                    }
                } else {
                    edtxSource.setText("Current Location")
                }
            }.addOnFailureListener {
                edtxSource.setText("Current Location")
            }
        } catch (e: Exception) {
            edtxSource.setText("Current Location")
        }
    }

    data class CabRouteInfo(
        val distanceKm: Double,
        val durationMins: Int,
        val srcLatLng: Pair<Double, Double>?,
        val destLatLng: Pair<Double, Double>?
    )

    private suspend fun geocodeCabLocation(context: Context, locationName: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        if (locationName.isBlank()) return@withContext null

        if (locationName.contains("Current Location", ignoreCase = true)) {
            val match = Regex("""\((-?\d+\.\d+),\s*(-?\d+\.\d+)\)""").find(locationName)
            if (match != null) {
                val lat = match.groupValues[1].toDoubleOrNull()
                val lng = match.groupValues[2].toDoubleOrNull()
                if (lat != null && lng != null) return@withContext Pair(lat, lng)
            }
            if (com.belaku.homey.MainActivity.currentLocation != null) {
                val loc = com.belaku.homey.MainActivity.currentLocation
                if (loc != null && loc.latitude != 0.0 && loc.longitude != 0.0) {
                    return@withContext Pair(loc.latitude, loc.longitude)
                }
            }
            if (com.belaku.homey.MainActivity.cityLat != 0.0 && com.belaku.homey.MainActivity.cityLng != 0.0) {
                return@withContext Pair(com.belaku.homey.MainActivity.cityLat, com.belaku.homey.MainActivity.cityLng)
            }
        }

        val searchName = if (locationName.contains("Bengaluru", ignoreCase = true) || locationName.contains("Bangalore", ignoreCase = true) || locationName.contains("India", ignoreCase = true)) {
            locationName
        } else {
            "$locationName, Bengaluru, Karnataka, India"
        }

        try {
            val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val latch = java.util.concurrent.CountDownLatch(1)
                var result: Pair<Double, Double>? = null
                geocoder.getFromLocationName(searchName, 1) { addrs ->
                    if (addrs.isNotEmpty()) {
                        result = Pair(addrs[0].latitude, addrs[0].longitude)
                    }
                    latch.countDown()
                }
                latch.await(3, java.util.concurrent.TimeUnit.SECONDS)
                if (result != null) return@withContext result
            } else {
                @Suppress("DEPRECATION")
                val addrs = geocoder.getFromLocationName(searchName, 1)
                if (!addrs.isNullOrEmpty()) {
                    return@withContext Pair(addrs[0].latitude, addrs[0].longitude)
                }
            }
        } catch (e: Exception) {
            Log.e("DialogActivity", "Android Geocoder error for $searchName", e)
        }

        try {
            val encodedQuery = Uri.encode(searchName)
            val url = java.net.URL("https://nominatim.openstreetmap.org/search?format=json&q=$encodedQuery&limit=1")
            val conn = url.openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.setRequestProperty("User-Agent", "HomeyApp/1.0 (${context.packageName})")
            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = org.json.JSONArray(responseText)
                if (jsonArray.length() > 0) {
                    val obj = jsonArray.getJSONObject(0)
                    val lat = obj.getDouble("lat")
                    val lon = obj.getDouble("lon")
                    return@withContext Pair(lat, lon)
                }
            }
        } catch (e: Exception) {
            Log.e("DialogActivity", "Nominatim Geocoder error for $searchName", e)
        }

        return@withContext null
    }

    private suspend fun getDrivingRouteInfo(context: Context, sourceStr: String, destStr: String): CabRouteInfo = withContext(Dispatchers.IO) {
        val srcLatLng = geocodeCabLocation(context, sourceStr)
        val destLatLng = geocodeCabLocation(context, destStr)

        if (srcLatLng != null && destLatLng != null) {
            try {
                val urlStr = "https://router.project-osrm.org/route/v1/driving/${srcLatLng.second},${srcLatLng.first};${destLatLng.second},${destLatLng.first}?overview=false"
                val url = java.net.URL(urlStr)
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                conn.setRequestProperty("User-Agent", "HomeyApp/1.0 (${context.packageName})")
                if (conn.responseCode == 200) {
                    val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                    val jsonObj = org.json.JSONObject(responseText)
                    if (jsonObj.optString("code") == "Ok") {
                        val routes = jsonObj.getJSONArray("routes")
                        if (routes.length() > 0) {
                            val route = routes.getJSONObject(0)
                            val distanceMeters = route.getDouble("distance")
                            val durationSeconds = route.getDouble("duration")
                            val distKm = distanceMeters / 1000.0
                            val durationMins = (durationSeconds / 60.0).roundToInt().coerceAtLeast(3)
                            if (distKm > 0.1) {
                                return@withContext CabRouteInfo(distKm, durationMins, srcLatLng, destLatLng)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("DialogActivity", "OSRM routing error", e)
            }

            val results = FloatArray(1)
            android.location.Location.distanceBetween(srcLatLng.first, srcLatLng.second, destLatLng.first, destLatLng.second, results)
            val distKm = (results[0] / 1000.0) * 1.35
            val durationMins = (distKm / 22.0 * 60).roundToInt().coerceAtLeast(3)
            return@withContext CabRouteInfo(distKm, durationMins, srcLatLng, destLatLng)
        }

        val fallbackDist = 5.0
        val fallbackDuration = 15
        return@withContext CabRouteInfo(fallbackDist, fallbackDuration, srcLatLng, destLatLng)
    }

    private fun getSurgeMultiplier(): Double {
        val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            currentHour in 8..10 -> 1.20
            currentHour in 17..20 -> 1.25
            currentHour >= 23 || currentHour < 5 -> 1.30
            else -> 1.0
        }
    }

    private fun calculateCabFare(
        baseFare: Double,
        baseKm: Double,
        perKmRate: Double,
        perMinRate: Double,
        bookingFee: Double,
        surgeMultiplier: Double,
        includesGst: Boolean,
        minFare: Double,
        distanceKm: Double,
        durationMins: Int
    ): Int {
        val extraKm = (distanceKm - baseKm).coerceAtLeast(0.0)
        var cost = baseFare + (extraKm * perKmRate) + (durationMins * perMinRate) + bookingFee
        cost *= surgeMultiplier
        if (includesGst) {
            cost *= 1.05
        }
        return cost.roundToInt().coerceAtLeast(minFare.toInt())
    }

    private fun getInstalledCabPackage(possiblePackages: List<String>): String? {
        for (pkg in possiblePackages) {
            if (isPackageInstalled(pkg)) return pkg
        }
        return null
    }

    private fun fetchCabEstimates(
        source: String,
        destination: String,
        pbLoading: ProgressBar,
        tvRouteInfo: TextView?,
        rvEstimates: RecyclerView
    ) {
        pbLoading.visibility = View.VISIBLE
        tvRouteInfo?.visibility = View.GONE
        rvEstimates.visibility = View.GONE

        lifecycleScope.launch(Dispatchers.IO) {
            val routeInfo = getDrivingRouteInfo(applicationContext, source, destination)
            val surgeMultiplier = getSurgeMultiplier()
            val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val isNightTime = currentHour >= 22 || currentHour < 5

            val yatriPkg = getInstalledCabPackage(listOf("in.yatri.customer", "in.juspay.nammayatri", "in.nammayatri.customer")) ?: "in.yatri.customer"
            val inDrivePkg = getInstalledCabPackage(listOf("com.inDriver.app", "com.indrive.passenger")) ?: "com.inDriver.app"

            val uberInstalled = isPackageInstalled("com.ubercab")
            val olaInstalled = isPackageInstalled("com.olacabs.customer")
            val rapidoInstalled = isPackageInstalled("com.rapido.passenger")
            val yatriInstalled = isPackageInstalled("in.yatri.customer") || isPackageInstalled("in.juspay.nammayatri") || isPackageInstalled("in.nammayatri.customer")
            val inDriveInstalled = isPackageInstalled("com.inDriver.app") || isPackageInstalled("com.indrive.passenger")
            val bluSmartInstalled = isPackageInstalled("com.blusmart.customer")

            val srcLat = routeInfo.srcLatLng?.first
            val srcLng = routeInfo.srcLatLng?.second
            val destLat = routeInfo.destLatLng?.first
            val destLng = routeInfo.destLatLng?.second

            // Fetch live exact pricing via ONDC Mobility API (Beckn Protocol TRV11)
            val ondcFares = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                OndcApiClient.fetchOndcRideEstimates(srcLat, srcLng, destLat, destLng)
            } else {
                emptyMap()
            }

            val uberDeepLinksMoto = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "uber://?action=setPickup&product_id=moto&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&product_id=moto&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}"
                )
            } else {
                listOf(
                    "uber://?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}"
                )
            }

            val uberDeepLinksAuto = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "uber://?action=setPickup&product_id=auto&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&product_id=auto&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}"
                )
            } else {
                listOf(
                    "uber://?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}"
                )
            }

            val uberDeepLinksGo = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "uber://?action=setPickup&product_id=go&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&product_id=go&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}"
                )
            } else {
                listOf(
                    "uber://?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}"
                )
            }

            val uberDeepLinksPremier = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "uber://?action=setPickup&product_id=premier&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&product_id=premier&pickup[latitude]=$srcLat&pickup[longitude]=$srcLng&pickup[nickname]=${Uri.encode(source)}&dropoff[latitude]=$destLat&dropoff[longitude]=$destLng&dropoff[nickname]=${Uri.encode(destination)}"
                )
            } else {
                listOf(
                    "uber://?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}",
                    "https://m.uber.com/ul/?action=setPickup&pickup[formatted_address]=${Uri.encode(source)}&dropoff[formatted_address]=${Uri.encode(destination)}"
                )
            }

            val olaDeepLinksBike = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=bike&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "olacabs://drive?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng"
                )
            } else {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=bike&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}"
                )
            }

            val olaDeepLinksAuto = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=auto&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "olacabs://drive?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng"
                )
            } else {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=auto&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}"
                )
            }

            val olaDeepLinksMini = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=mini&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "olacabs://drive?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng"
                )
            } else {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=mini&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}"
                )
            }

            val olaDeepLinksPrime = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=sedan&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "olacabs://drive?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}&lat=$srcLat&lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng"
                )
            } else {
                listOf(
                    "olacabs://app/launch?landing_page=bk&category=sedan&drop_name=${Uri.encode(destination)}&pickup_name=${Uri.encode(source)}",
                    "https://book.olacabs.com/?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}"
                )
            }

            val rapidoDeepLinksBike = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "rapido://ride?service_type=bike&pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_address=${Uri.encode(source)}&drop_address=${Uri.encode(destination)}",
                    "rapido://booking?type=bike&pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng",
                    "rapido://"
                )
            } else {
                listOf(
                    "rapido://ride?pickup_address=${Uri.encode(source)}&drop_address=${Uri.encode(destination)}",
                    "rapido://"
                )
            }

            val rapidoDeepLinksAuto = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "rapido://ride?service_type=auto&pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_address=${Uri.encode(source)}&drop_address=${Uri.encode(destination)}",
                    "rapido://booking?type=auto&pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng",
                    "rapido://"
                )
            } else {
                listOf(
                    "rapido://ride?pickup_address=${Uri.encode(source)}&drop_address=${Uri.encode(destination)}",
                    "rapido://"
                )
            }

            val yatriDeepLinks = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "yatri://booking?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "nammayatri://booking?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng",
                    "https://nammayatri.in/open?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng"
                )
            } else {
                listOf(
                    "yatri://booking?pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "yatri://"
                )
            }

            val bluSmartDeepLinks = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "blusmart://booking?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "blusmart://ride?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng",
                    "blusmart://"
                )
            } else {
                listOf(
                    "blusmart://"
                )
            }

            val inDriveDeepLinks = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                listOf(
                    "indriver://booking?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng&pickup_name=${Uri.encode(source)}&drop_name=${Uri.encode(destination)}",
                    "indrive://booking?pickup_lat=$srcLat&pickup_lng=$srcLng&drop_lat=$destLat&drop_lng=$destLng",
                    "indriver://"
                )
            } else {
                listOf(
                    "indriver://"
                )
            }

            val rawList = ArrayList<CabEstimate>()

            // 1. Rapido Bike
            val rapidoBikeCalc = calculateCabFare(20.0, 1.5, 8.5, 0.75, 4.0, surgeMultiplier, true, 25.0, routeInfo.distanceKm, routeInfo.durationMins)
            val rapidoBikeMin = ondcFares["Rapido Bike"] ?: ondcFares["Rapido"] ?: rapidoBikeCalc
            rawList.add(
                CabEstimate(
                    providerName = "Rapido Bike",
                    categoryName = "Motorbike • 1 seat",
                    exactFare = "₹$rapidoBikeMin",
                    minFare = rapidoBikeMin,
                    etaMins = (routeInfo.durationMins * 0.7).roundToInt().coerceIn(2, 10),
                    packageName = "com.rapido.passenger",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = rapidoInstalled,
                    deepLinkUris = rapidoDeepLinksBike
                )
            )

            // 2. Uber Moto
            val uberMotoCalc = calculateCabFare(25.0, 1.5, 9.0, 1.0, 5.0, surgeMultiplier, true, 30.0, routeInfo.distanceKm, routeInfo.durationMins)
            val uberMotoMin = ondcFares["Uber Moto"] ?: uberMotoCalc
            rawList.add(
                CabEstimate(
                    providerName = "Uber Moto",
                    categoryName = "Motorbike • 1 seat",
                    exactFare = "₹$uberMotoMin",
                    minFare = uberMotoMin,
                    etaMins = (routeInfo.durationMins * 0.75).roundToInt().coerceIn(3, 10),
                    packageName = "com.ubercab",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = uberInstalled,
                    deepLinkUris = uberDeepLinksMoto
                )
            )

            // 3. Ola Bike
            val olaBikeCalc = calculateCabFare(25.0, 1.5, 9.0, 1.0, 5.0, surgeMultiplier, true, 30.0, routeInfo.distanceKm, routeInfo.durationMins)
            val olaBikeMin = ondcFares["Ola Bike"] ?: olaBikeCalc
            rawList.add(
                CabEstimate(
                    providerName = "Ola Bike",
                    categoryName = "Motorbike • 1 seat",
                    exactFare = "₹$olaBikeMin",
                    minFare = olaBikeMin,
                    etaMins = (routeInfo.durationMins * 0.75).roundToInt().coerceIn(3, 10),
                    packageName = "com.olacabs.customer",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = olaInstalled,
                    deepLinkUris = olaDeepLinksBike
                )
            )

            // 4. Namma Yatri Auto
            val yatriNightMultiplier = if (isNightTime) 1.5 else 1.0
            val yatriAutoCalc = calculateCabFare(30.0, 2.0, 15.0, 0.0, 10.0, yatriNightMultiplier, false, 40.0, routeInfo.distanceKm, routeInfo.durationMins)
            val yatriOndcFare = ondcFares["Namma Yatri Auto"] ?: ondcFares["Namma Yatri"] ?: ondcFares["yatri"]
            val yatriAutoMin = yatriOndcFare ?: yatriAutoCalc
            val yatriCategoryText = if (yatriOndcFare != null) "Direct Driver • Zero Commission • ONDC Verified" else "Direct Driver • Zero Commission • Govt Fare"

            rawList.add(
                CabEstimate(
                    providerName = "Namma Yatri Auto",
                    categoryName = yatriCategoryText,
                    exactFare = "₹$yatriAutoMin",
                    minFare = yatriAutoMin,
                    etaMins = 3,
                    packageName = yatriPkg,
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = yatriInstalled,
                    deepLinkUris = yatriDeepLinks
                )
            )

            // 5. Uber Auto
            val uberAutoCalc = calculateCabFare(35.0, 1.5, 14.5, 1.2, 12.0, surgeMultiplier.coerceAtMost(1.2), false, 40.0, routeInfo.distanceKm, routeInfo.durationMins)
            val uberAutoMin = ondcFares["Uber Auto"] ?: uberAutoCalc
            rawList.add(
                CabEstimate(
                    providerName = "Uber Auto",
                    categoryName = "Auto • 3 seats",
                    exactFare = "₹$uberAutoMin",
                    minFare = uberAutoMin,
                    etaMins = 4,
                    packageName = "com.ubercab",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = uberInstalled,
                    deepLinkUris = uberDeepLinksAuto
                )
            )

            // 6. Ola Auto
            val olaAutoCalc = calculateCabFare(35.0, 1.5, 15.0, 1.2, 12.0, surgeMultiplier.coerceAtMost(1.2), false, 40.0, routeInfo.distanceKm, routeInfo.durationMins)
            val olaAutoMin = ondcFares["Ola Auto"] ?: olaAutoCalc
            rawList.add(
                CabEstimate(
                    providerName = "Ola Auto",
                    categoryName = "Auto • 3 seats",
                    exactFare = "₹$olaAutoMin",
                    minFare = olaAutoMin,
                    etaMins = 4,
                    packageName = "com.olacabs.customer",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = olaInstalled,
                    deepLinkUris = olaDeepLinksAuto
                )
            )

            // 7. Rapido Auto
            val rapidoAutoCalc = calculateCabFare(30.0, 1.5, 14.0, 1.0, 8.0, surgeMultiplier.coerceAtMost(1.2), false, 35.0, routeInfo.distanceKm, routeInfo.durationMins)
            val rapidoAutoMin = ondcFares["Rapido Auto"] ?: rapidoAutoCalc
            rawList.add(
                CabEstimate(
                    providerName = "Rapido Auto",
                    categoryName = "Auto • 3 seats",
                    exactFare = "₹$rapidoAutoMin",
                    minFare = rapidoAutoMin,
                    etaMins = 3,
                    packageName = "com.rapido.passenger",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = rapidoInstalled,
                    deepLinkUris = rapidoDeepLinksAuto
                )
            )

            // 8. Uber Go
            val uberGoCalc = calculateCabFare(60.0, 2.0, 16.0, 1.8, 15.0, surgeMultiplier, true, 80.0, routeInfo.distanceKm, routeInfo.durationMins)
            val uberGoMin = ondcFares["Uber Go"] ?: uberGoCalc
            rawList.add(
                CabEstimate(
                    providerName = "Uber Go",
                    categoryName = "Hatchback • 4 seats",
                    exactFare = "₹$uberGoMin",
                    minFare = uberGoMin,
                    etaMins = 4,
                    packageName = "com.ubercab",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = uberInstalled,
                    deepLinkUris = uberDeepLinksGo
                )
            )

            // 9. Ola Mini
            val olaMiniCalc = calculateCabFare(65.0, 2.0, 16.5, 1.8, 15.0, surgeMultiplier, true, 85.0, routeInfo.distanceKm, routeInfo.durationMins)
            val olaMiniMin = ondcFares["Ola Mini"] ?: olaMiniCalc
            rawList.add(
                CabEstimate(
                    providerName = "Ola Mini",
                    categoryName = "Compact Hatchback • 4 seats",
                    exactFare = "₹$olaMiniMin",
                    minFare = olaMiniMin,
                    etaMins = 5,
                    packageName = "com.olacabs.customer",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = olaInstalled,
                    deepLinkUris = olaDeepLinksMini
                )
            )

            // 10. BluSmart EV
            val bluSmartCalc = calculateCabFare(75.0, 2.0, 16.0, 1.5, 0.0, 1.0, true, 95.0, routeInfo.distanceKm, routeInfo.durationMins)
            val bluSmartMin = ondcFares["BluSmart EV"] ?: bluSmartCalc
            rawList.add(
                CabEstimate(
                    providerName = "BluSmart EV",
                    categoryName = "Electric Sedan • Zero Emissions • No Surge",
                    exactFare = "₹$bluSmartMin",
                    minFare = bluSmartMin,
                    etaMins = 7,
                    packageName = "com.blusmart.customer",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = bluSmartInstalled,
                    deepLinkUris = bluSmartDeepLinks
                )
            )

            // 11. Uber Premier
            val uberPremierCalc = calculateCabFare(90.0, 2.0, 21.0, 2.5, 20.0, surgeMultiplier, true, 125.0, routeInfo.distanceKm, routeInfo.durationMins)
            val uberPremierMin = ondcFares["Uber Premier"] ?: uberPremierCalc
            rawList.add(
                CabEstimate(
                    providerName = "Uber Premier",
                    categoryName = "Sedan / SUV • 4-6 seats",
                    exactFare = "₹$uberPremierMin",
                    minFare = uberPremierMin,
                    etaMins = 6,
                    packageName = "com.ubercab",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = uberInstalled,
                    deepLinkUris = uberDeepLinksPremier
                )
            )

            // 12. Ola Prime Sedan
            val olaPremierCalc = calculateCabFare(95.0, 2.0, 21.5, 2.5, 20.0, surgeMultiplier, true, 130.0, routeInfo.distanceKm, routeInfo.durationMins)
            val olaPremierMin = ondcFares["Ola Prime Sedan"] ?: olaPremierCalc
            rawList.add(
                CabEstimate(
                    providerName = "Ola Prime Sedan",
                    categoryName = "Sedan • 4 seats",
                    exactFare = "₹$olaPremierMin",
                    minFare = olaPremierMin,
                    etaMins = 6,
                    packageName = "com.olacabs.customer",
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = olaInstalled,
                    deepLinkUris = olaDeepLinksPrime
                )
            )

            // 13. InDrive
            val inDriveCalc = (50.0 + routeInfo.distanceKm * 14.0).roundToInt().coerceAtLeast(60)
            val inDriveMin = ondcFares["InDrive"] ?: inDriveCalc
            rawList.add(
                CabEstimate(
                    providerName = "InDrive",
                    categoryName = "Flexible Price • Bid your fare",
                    exactFare = "₹$inDriveMin",
                    minFare = inDriveMin,
                    etaMins = 5,
                    packageName = inDrivePkg,
                    fallbackIconRes = android.R.drawable.ic_menu_directions,
                    isInstalled = inDriveInstalled,
                    deepLinkUris = inDriveDeepLinks
                )
            )

            // Sort: Installed apps first, then by minFare
            val sortedList = rawList.sortedWith(
                compareByDescending<CabEstimate> { it.isInstalled }
                    .thenBy { it.minFare }
            )

            withContext(Dispatchers.Main) {
                pbLoading.visibility = View.GONE
                tvRouteInfo?.text = "Distance: ~${String.format(java.util.Locale.US, "%.1f", routeInfo.distanceKm)} km • Est. Duration: ~${routeInfo.durationMins} mins"
                tvRouteInfo?.visibility = View.VISIBLE
                rvEstimates.visibility = View.VISIBLE
                rvEstimates.layoutManager = LinearLayoutManager(this@DialogActivity)
                rvEstimates.adapter = CabEstimateAdapter(sortedList) { item ->
                    launchCabBookingScreen(item, source, destination, routeInfo)
                }
            }
        }
    }

    private fun launchCabBookingScreen(item: CabEstimate, source: String, destination: String, routeInfo: CabRouteInfo? = null) {
        var launched = false

        val srcLat = routeInfo?.srcLatLng?.first
        val srcLng = routeInfo?.srcLatLng?.second
        val destLat = routeInfo?.destLatLng?.first
        val destLng = routeInfo?.destLatLng?.second

        // Identify installed package
        val actualPkg = when (item.providerName) {
            "Namma Yatri Auto" -> getInstalledCabPackage(listOf("in.yatri.customer", "in.juspay.nammayatri", "in.nammayatri.customer"))
            "InDrive" -> getInstalledCabPackage(listOf("com.inDriver.app", "com.indrive.passenger"))
            else -> getInstalledCabPackage(listOf(item.packageName))
        }

        // STEP 1: Attempt deep links in order
        for (uriStr in item.deepLinkUris) {
            if (uriStr.isEmpty()) continue
            val deepLinkUri = Uri.parse(uriStr)
            val isHttp = uriStr.startsWith("http://", ignoreCase = true) || uriStr.startsWith("https://", ignoreCase = true)

            // 1a. Try targeted ACTION_VIEW deep link intent if app package is installed
            if (actualPkg != null) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
                        setPackage(actualPkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (isHttp) {
                            addCategory(Intent.CATEGORY_BROWSABLE)
                        }
                        if (srcLat != null && srcLng != null) {
                            putExtra("pickup_lat", srcLat)
                            putExtra("pickup_lng", srcLng)
                            putExtra("lat", srcLat)
                            putExtra("lng", srcLng)
                        }
                        if (destLat != null && destLng != null) {
                            putExtra("drop_lat", destLat)
                            putExtra("drop_lng", destLng)
                            putExtra("dropoff_lat", destLat)
                            putExtra("dropoff_lng", destLng)
                        }
                        putExtra("pickup_name", source)
                        putExtra("drop_name", destination)
                        putExtra("source", source)
                        putExtra("destination", destination)
                        putExtra("action", "setPickup")
                        putExtra("landing_page", "bk")
                    }
                    startActivity(intent)
                    launched = true
                    Log.d("DialogActivity", "Targeted deep link launch succeeded: $uriStr for $actualPkg")
                    break
                } catch (e: Exception) {
                    Log.w("DialogActivity", "Targeted deep link failed ($actualPkg, $uriStr): ${e.message}")
                }
            }

            // 1b. Try implicit ACTION_VIEW deep link intent without setPackage
            try {
                val implicitIntent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (isHttp) {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                    }
                    if (srcLat != null && srcLng != null) {
                        putExtra("pickup_lat", srcLat)
                        putExtra("pickup_lng", srcLng)
                        putExtra("lat", srcLat)
                        putExtra("lng", srcLng)
                    }
                    if (destLat != null && destLng != null) {
                        putExtra("drop_lat", destLat)
                        putExtra("drop_lng", destLng)
                        putExtra("dropoff_lat", destLat)
                        putExtra("dropoff_lng", destLng)
                    }
                    putExtra("pickup_name", source)
                    putExtra("drop_name", destination)
                    putExtra("source", source)
                    putExtra("destination", destination)
                    putExtra("action", "setPickup")
                    putExtra("landing_page", "bk")
                }
                startActivity(implicitIntent)
                launched = true
                Log.d("DialogActivity", "Implicit deep link launch succeeded: $uriStr")
                break
            } catch (e: Exception) {
                Log.w("DialogActivity", "Implicit deep link failed ($uriStr): ${e.message}")
            }
        }

        // STEP 2: Fallback package launch if deep links fail but package is installed
        if (!launched && actualPkg != null) {
            try {
                val launchIntent = packageManager.getLaunchIntentForPackage(actualPkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launchIntent)
                    launched = true
                }
            } catch (e: Exception) {
                Log.e("DialogActivity", "Package launch fallback failed for $actualPkg", e)
            }
        }

        // STEP 3: Fallback if app is not installed at all: open Play Store or Google Maps navigation
        if (!launched) {
            val targetPkg = actualPkg ?: item.packageName
            if (targetPkg.isNotEmpty()) {
                try {
                    val storeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$targetPkg")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(storeIntent)
                } catch (e: Exception) {
                    val webStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$targetPkg")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(webStoreIntent)
                }
            } else {
                val mapsUrl = if (srcLat != null && srcLng != null && destLat != null && destLng != null) {
                    "https://www.google.com/maps/dir/?api=1&origin=$srcLat,$srcLng&destination=$destLat,$destLng&travelmode=driving"
                } else {
                    "https://www.google.com/maps/dir/?api=1&origin=${Uri.encode(source)}&destination=${Uri.encode(destination)}&travelmode=driving"
                }
                val mapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(mapsIntent)
            }
        }
    }

    private fun isPackageInstalled(pkgName: String): Boolean {
        return try {
            packageManager.getPackageInfo(pkgName, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}

data class FoodEntry(
    val timestamp: String,
    val description: String,
    val calories: Int
)

data class DailyUnlockInfo(
    val dateStr: String,
    val dayName: String,
    val formattedDate: String,
    val unlockCount: Int,
    val isToday: Boolean
)