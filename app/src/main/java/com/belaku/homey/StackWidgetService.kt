package com.belaku.homey

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class StackWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return StackRemoteViewsFactory(this.applicationContext)
    }
}

class StackRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private val items = mutableListOf<String>()

    override fun onCreate() {
        items.addAll(listOf("STILL", "ACTIVE", "TRAVEL"))
    }

    override fun onDataSetChanged() {
    }

    override fun onDestroy() {
        items.clear()
    }

    override fun getCount(): Int {
        if (items.isEmpty()) return 0
        val size = items.size
        val multiplier = (15 + size - 1) / size
        return size * multiplier
    }

    override fun getViewAt(position: Int): RemoteViews? {
        if (items.isEmpty() || position < 0) return null
        val safePosition = position % items.size
        return NewAppWidget.createItemRemoteViews(context, safePosition, items.getOrElse(safePosition) { "" })
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long {
        if (items.isEmpty() || position < 0) return 0L
        return (position % items.size).toLong()
    }
    override fun hasStableIds(): Boolean = false
}

