package com.belaku.homey

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.belaku.homey.Constants.Companion.stepsToday
import com.belaku.homey.DialogActivity.Companion.dialogIntentStr
import com.belaku.homey.MainActivity.Companion.makeToast
import com.belaku.homey.NewAppWidget.Companion.appWidM
import com.belaku.homey.NewAppWidget.Companion.newAppWidget
import com.belaku.homey.NewAppWidget.Companion.remoteViews
import com.belaku.homey.SetWallWorker.Companion.sharedPreferences
import com.belaku.homey.StepsService.Companion.presentActivityState
import com.belaku.homey.StepsService.Companion.strDurationTravel
import com.belaku.homey.StepsService.Companion.strDurationWalk
import java.time.LocalDate

class StepsAdapter(
    strType: String,
    private val stepsData: ArrayList<String>,
) : RecyclerView.Adapter<StepsViewHolder>() {

    var strT = strType
    lateinit var contx: Context
    private val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    // Using a large number to simulate infinite scrolling
    private val MAX_COUNT = 7000 

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StepsViewHolder {
        contx = parent.context
        return StepsViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.steps_list_item, parent, false),
        )
    }

    @SuppressLint("DefaultLocale", "SetTextI18n")
    override fun onBindViewHolder(holder: StepsViewHolder, position: Int) {
        if (stepsData.isEmpty()) return

        val realPosition = position % stepsData.size
        val steps = stepsData[realPosition].trim().toIntOrNull() ?: 0

        // Update widget if it's today
        val currentDayIndex = (LocalDate.now().dayOfWeek.value + 6) % 7 // Monday = 0
        
        val dayKey = days[realPosition].uppercase()
        var durationMillisWalk = sharedPreferences.getLong(dayKey + "_walk_duration", 0L)
        var durationMillisRun = sharedPreferences.getLong(dayKey + "_run_duration", 0L)
        var durationMillisCycle = sharedPreferences.getLong(dayKey + "_cycle_duration", 0L)
        var durationMillisTravel = sharedPreferences.getLong(dayKey + "_travel_duration", 0L)

        if (realPosition == currentDayIndex) {
            stepsToday = sharedPreferences.getInt(LocalDate.now().dayOfWeek.name, 0)
            remoteViews?.setTextViewText(R.id.tx_act_count, "$stepsToday")
            appWidM.updateAppWidget(newAppWidget, remoteViews)
            
            if (presentActivityState == "WALKING") {
                val baseTime = sharedPreferences.getLong("walkChr", 0L)
                if (baseTime != 0L) durationMillisWalk += (SystemClock.elapsedRealtime() - baseTime)
            } else if (presentActivityState == "RUNNING") {
                val baseTime = sharedPreferences.getLong("runChr", 0L)
                if (baseTime != 0L) durationMillisRun += (SystemClock.elapsedRealtime() - baseTime)
            } else if (presentActivityState == "CYCLING") {
                val baseTime = sharedPreferences.getLong("cycleChr", 0L)
                if (baseTime != 0L) durationMillisCycle += (SystemClock.elapsedRealtime() - baseTime)
            }

            if (presentActivityState == "TRAVEL") {
                val baseTime = sharedPreferences.getLong("speedChr", 0L)
                if (baseTime != 0L) {
                    durationMillisTravel += (SystemClock.elapsedRealtime() - baseTime)
                }
            }
        }

        val km = if (steps != 0) String.format("%.1f", (steps * 74f) / 100000f) else "0"
        val kCal = (steps * 0.04 * (80 / 70)).toInt()
        val strDurationWalk = formatDuration(durationMillisWalk)
        val strDurationRun = formatDuration(durationMillisRun)
        val strDurationCycle = formatDuration(durationMillisCycle)
        strDurationTravel = formatDuration(durationMillisTravel)

        val targetDate = LocalDate.now().plusDays((realPosition - currentDayIndex).toLong())
        val foodCaloriesForDay = NewAppWidget.getFoodCaloriesForDate(contx, targetDate)
        holder.txTitle.text = days[realPosition]
       // makeToast(contx, "StA ~ " + strT)
        val calorieBalance = foodCaloriesForDay - kCal
        val netDeficit = -calorieBalance
        val weightGrams = (kotlin.math.abs(netDeficit) / 7.7f).toInt()
        val deficitText = if (netDeficit >= 0) "Deficit: ${netDeficit} kcal (~${weightGrams}g loss)" else "Surplus: ${-netDeficit} kcal (~${weightGrams}g gain)"

        if (strT == "walk") {
            holder.txSteps.text = "$steps steps\n~ $km km\n~ $kCal kCal\nWalk: $strDurationWalk\nRun: $strDurationRun\nCycle: $strDurationCycle"
            holder.txActiveDuration.visibility = View.VISIBLE
            holder.txActiveDuration.text = " Inn | Out: $foodCaloriesForDay | $kCal kcal\n$deficitText"
            holder.progressSteps.max = 10000
        }
        else {
            holder.txSteps.text = "Max ~ ${stepsData[realPosition]} KmpH"
            holder.txActiveDuration.visibility = View.VISIBLE
            holder.txActiveDuration.text = " Inn | Out: $foodCaloriesForDay | $kCal kcal\n$deficitText"
            holder.progressSteps.max = 125
        }

        // Material-like progress
         // Standard daily goal
        holder.progressSteps.progress = steps

        // Trip Info Shortcut
        holder.imgbtnTripInfo.setOnClickListener {
            val intent = Intent(contx, DialogActivity::class.java).apply {
                putExtra("DialogIntent", "activitiesInfo")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            contx.startActivity(intent)
        }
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

    override fun getItemCount(): Int = if (stepsData.isEmpty()) 0 else MAX_COUNT
}
