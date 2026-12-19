package com.belaku.homey

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.belaku.homey.MainActivity.Companion.makeToast

class StackWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return StackRemoteViewsFactory(this.applicationContext)
    }
}

class StackRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private val items = mutableListOf<String>()

    override fun onCreate() {
        // Initialize static or initial data
        items.addAll(listOf("STILL", "ACTIVE", "TRAVEL"))
    }

    override fun onDataSetChanged() {
        // Refresh data here when appWidgetManager.notifyAppWidgetViewDataChanged() is called
    }

    override fun onDestroy() {
        items.clear()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_stack_item)

        makeToast(context, "getViewAt! - $position")
        if (position == 0) {
            rv.setTextViewText(R.id.rl_tx_still_, "STILL!")
            rv.setViewVisibility(R.id.rl_still, View.VISIBLE)
            rv.setViewVisibility(R.id.rl_active, View.GONE)
            rv.setViewVisibility(R.id.rl_speed, View.GONE)
        } else if (position == 1) {
            rv.setTextViewText(R.id.rl_tx_walking_, "ACTIVE!")
            rv.setViewVisibility(R.id.rl_still, View.GONE)
            rv.setViewVisibility(R.id.rl_active, View.VISIBLE)
            rv.setViewVisibility(R.id.rl_speed, View.GONE)
        } else if (position == 2) {
            rv.setTextViewText(R.id.tx_sp_, "TRAVEL")
            rv.setViewVisibility(R.id.rl_still, View.GONE)
            rv.setViewVisibility(R.id.rl_active, View.GONE)
            rv.setViewVisibility(R.id.rl_speed, View.VISIBLE)
        }



       /* rv.setTextViewText(R.id.widget_item_text, items[position])

        // Attach item-specific data to the click template
        val fillInIntent = Intent().apply {
            putExtra(StackWidgetProvider.EXTRA_ITEM_TEXT, items[position])
        }
        rv.setOnClickFillInIntent(R.id.widget_item_container, fillInIntent)*/

        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
