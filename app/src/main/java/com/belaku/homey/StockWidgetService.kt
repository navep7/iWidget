package com.belaku.homey

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class StockWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return StockRemoteViewsFactory(this.applicationContext)
    }
}

class StockRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private val stocksList = mutableListOf<com.belaku.Stock>()

    override fun onCreate() {
        loadStocks()
    }

    override fun onDataSetChanged() {
        loadStocks()
    }

    private fun loadStocks() {
        stocksList.clear()
        val prefs = context.getSharedPreferences("UserPreferences", Context.MODE_PRIVATE)
        val jsonStocks = prefs.getString("listStocks", "")
        if (!jsonStocks.isNullOrEmpty()) {
            try {
                val type = object : TypeToken<ArrayList<com.belaku.Stock>>() {}.type
                val parsed: ArrayList<com.belaku.Stock>? = Gson().fromJson(jsonStocks, type)
                if (parsed != null) {
                    stocksList.addAll(parsed.filterNotNull())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        // Always append an "Add Stocks!" card at the end so users can flip to it and add more stocks
        stocksList.add(com.belaku.Stock("", "Add Stocks!", 0.0, 0.0))

        NewAppWidget.prefetchStockLogos(context, stocksList)
    }

    override fun onDestroy() {
        stocksList.clear()
    }

    override fun getCount(): Int = if (stocksList.isEmpty()) 0 else 10000

    override fun getViewAt(position: Int): RemoteViews {
        if (stocksList.isEmpty()) {
            val stock = com.belaku.Stock("", "Add Stocks!", 0.0, 0.0)
            return NewAppWidget.createStockItemRemoteViews(context, stock)
        }
        val safePosition = position % stocksList.size
        val stock = stocksList.getOrElse(safePosition) { com.belaku.Stock("", "Add Stocks!", 0.0, 0.0) }
        return NewAppWidget.createStockItemRemoteViews(context, stock)
    }

    override fun getLoadingView(): RemoteViews? {
        val stock = com.belaku.Stock("", "Add Stocks!", 0.0, 0.0)
        return NewAppWidget.createStockItemRemoteViews(context, stock)
    }

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        if (stocksList.isEmpty()) return position.toLong()
        return (position % stocksList.size).toLong()
    }

    override fun hasStableIds(): Boolean = false
}
