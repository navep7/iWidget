package com.belaku.homey

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.belaku.homey.MainActivity.Companion.makeToast
import com.google.android.gms.location.*
import java.time.LocalDate


class SpeedService : Service() {

    companion object {
        var maxSpeed = 0
        const val MAX_REASONABLE_SPEED_KMH = 180
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var lastLocation: Location? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundService()

        makeToast(applicationContext, "⚡")
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(3000L)
            .setMinUpdateDistanceMeters(3f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    onLocationChanged(location)
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            makeToast(applicationContext, "speedEx - ${e.message}")
            e.printStackTrace()
        }

        // Initialize maxSpeed from persistence on start
        NewAppWidget.checkAndHandleDailyReset(applicationContext)
        val sharedPreferences = getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
        val storedMax = sharedPreferences.getInt("maxSpeedToday", 0)
        if (storedMax > MAX_REASONABLE_SPEED_KMH) {
            maxSpeed = 0
            sharedPreferences.edit().putInt("maxSpeedToday", 0).apply()
        } else {
            maxSpeed = storedMax
        }
    }

    private fun onLocationChanged(location: Location) {
        NewAppWidget.checkAndHandleDailyReset(applicationContext)

        // Ignore inaccurate location fixes (accuracy > 50 meters)
        if (location.hasAccuracy() && location.accuracy > 50f) {
            return
        }

        val rawSpeedKmh = if (location.hasSpeed() && location.speed > 0f) {
            (location.speed * 3.6).toInt()
        } else {
            val prev = lastLocation
            if (prev != null && location.time > prev.time) {
                val prevAccOk = !prev.hasAccuracy() || prev.accuracy <= 30f
                val currAccOk = !location.hasAccuracy() || location.accuracy <= 30f
                val timeSeconds = (location.time - prev.time) / 1000.0

                if (prevAccOk && currAccOk && timeSeconds >= 2.0) {
                    val distanceMeters = location.distanceTo(prev)
                    if (distanceMeters >= 5.0) {
                        val speedMps = distanceMeters / timeSeconds
                        (speedMps * 3.6).toInt()
                    } else 0
                } else 0
            } else 0
        }

        lastLocation = location

        val speedKmh = if (rawSpeedKmh > MAX_REASONABLE_SPEED_KMH) 0 else rawSpeedKmh
        updateSpeed(speedKmh)
    }

    private fun updateSpeed(speedKmh: Int) {
        val sharedPreferences = applicationContext.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
        val sharedPreferencesEditor = sharedPreferences.edit()
        
        val safeSpeed = if (speedKmh > MAX_REASONABLE_SPEED_KMH) 0 else speedKmh

        // Save current speed so Widget and ActivityTransitionReceiver can check it
        sharedPreferencesEditor.putInt("current_speed", safeSpeed)
        
        // Sanitize maxSpeedToday if corrupt
        var storedMax = sharedPreferences.getInt("maxSpeedToday", 0)
        if (storedMax > MAX_REASONABLE_SPEED_KMH) {
            storedMax = 0
            sharedPreferencesEditor.putInt("maxSpeedToday", 0)
        }
        maxSpeed = storedMax

        if (safeSpeed in 1..MAX_REASONABLE_SPEED_KMH && safeSpeed > maxSpeed) {
            maxSpeed = safeSpeed
            sharedPreferencesEditor.putInt("maxSpeedToday", maxSpeed)
            val dayName = LocalDate.now().dayOfWeek.name
            sharedPreferencesEditor.putInt("SPEED_$dayName", maxSpeed)
        }
        sharedPreferencesEditor.apply()

        // Notify widget to update. NewAppWidget will read values from SharedPreferences.
        val updateIntent = Intent(applicationContext, NewAppWidget::class.java)
        updateIntent.action = "ACTION_UPDATE_SPEED"
        updateIntent.putExtra("EXTRA_SPEED", safeSpeed.toDouble())
        sendBroadcast(updateIntent)
    }

    override fun onDestroy() {
        if (::fusedLocationClient.isInitialized && ::locationCallback.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        
        val sharedPreferences = applicationContext.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
        
        // Note: Accumulated trip duration is handled centrally in ActivityTransitionReceiver.
        // History archival is managed by NewAppWidget.

        // Reset current speed on stop
        sharedPreferences.edit().putInt("current_speed", 0).apply()
            
        // Final update to widget to clear speed display
        val updateIntent = Intent(applicationContext, NewAppWidget::class.java)
        updateIntent.action = "ACTION_UPDATE_SPEED"
        updateIntent.putExtra("EXTRA_SPEED", 0.0)
        sendBroadcast(updateIntent)
        
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundService() {
        val channelId = "SpeedServiceChannel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "Speed Tracker", NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Tracking Vehicle Speed")
            .setContentText("Reading real-time GPS data for widget")
            .setSmallIcon(R.drawable.in_a_vehicle)
            .setOngoing(true)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(3, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(3, notification)
            }
        } catch (ex: Exception) {
            makeToast(applicationContext, "SpeedServiceEXP - ${ex.message}")
        }
    }
}
