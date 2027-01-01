package com.belaku.homey

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class CabEstimate(
    val providerName: String,
    val categoryName: String,
    val exactFare: String,
    val minFare: Int,
    val etaMins: Int,
    val packageName: String,
    val fallbackIconRes: Int,
    val isInstalled: Boolean,
    val deepLinkUris: List<String> = emptyList(),
) {
    val fareRange: String get() = exactFare
    val deepLinkUri: String get() = deepLinkUris.firstOrNull() ?: ""
}

class CabEstimateAdapter(
    private val estimates: List<CabEstimate>,
    private val onItemClick: (CabEstimate) -> Unit,
) : RecyclerView.Adapter<CabEstimateAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgvCabLogo: ImageView = view.findViewById(R.id.imgv_cab_logo)
        val txCabName: TextView = view.findViewById(R.id.tx_cab_name)
        val txCabInstalledBadge: TextView = view.findViewById(R.id.tx_cab_installed_badge)
        val txCabDetails: TextView = view.findViewById(R.id.tx_cab_details)
        val txCabFare: TextView = view.findViewById(R.id.tx_cab_fare)
        val txCabAction: TextView = view.findViewById(R.id.tx_cab_action)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cab_estimate, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = estimates[position]
        val context = holder.itemView.context

        holder.txCabName.text = item.providerName
        holder.txCabDetails.text = "${item.etaMins} mins away • ${item.categoryName}"
        holder.txCabFare.text = item.exactFare

        if (item.isInstalled) {
            holder.txCabInstalledBadge.visibility = View.VISIBLE
            holder.txCabAction.text = "Book Now >"
        } else {
            holder.txCabInstalledBadge.visibility = View.GONE
            holder.txCabAction.text = "Install / View >"
        }

        holder.imgvCabLogo.setImageResource(item.fallbackIconRes)
        if (item.packageName.isNotEmpty()) {
            try {
                val iconDrawable = context.packageManager.getApplicationIcon(item.packageName)
                holder.imgvCabLogo.setImageDrawable(iconDrawable)
            } catch (_: Exception) {
            }
        }

        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = estimates.size
}
