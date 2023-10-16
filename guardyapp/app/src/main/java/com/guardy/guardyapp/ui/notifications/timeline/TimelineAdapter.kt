package com.guardy.guardyapp.ui.notifications.timeline

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.EVENT
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.model.UserLiveDataEvent
import java.text.SimpleDateFormat
import java.util.Locale

class TimelineAdapter(private val timelineData: List<UserLiveData>) : RecyclerView.Adapter<TimelineAdapter.TimelineViewHolder>() {

    class TimelineViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val timeText: TextView = itemView.findViewById(R.id.time_text)
        val batteryEventLayout: LinearLayout = itemView.findViewById(R.id.battery_event_layout)
        val batteryEventText: TextView = itemView.findViewById(R.id.battery_event_text)

        val locationEventLayout: LinearLayout = itemView.findViewById(R.id.location_event_layout)
        val locationEventText: TextView = itemView.findViewById(R.id.location_event_text)

        val actualEventLayout: LinearLayout = itemView.findViewById(R.id.actual_event_layout)
        val actualEventText: TextView = itemView.findViewById(R.id.actual_event_text)
        val actualEventIcon: ImageView = itemView.findViewById(R.id.actual_event_icon)

        // ... Other ViewHolder properties for your timeline details ...
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TimelineViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(R.layout.timeline_item, parent, false)
        return TimelineViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: TimelineViewHolder, position: Int) {
        val currentItem = timelineData[position]
        holder.timeText.text = formatTimestamp(currentItem.timestamp)

        //val event = currentItem.events
        val event = UserLiveDataEvent(type = currentItem.eventType!!, data = currentItem.eventData!!)
        when(event.type){
            EVENT.WIFI -> showWifiEvent(event, holder)
            EVENT.INTERNET_CONNECTION -> showInternetConnectionEvent(event, holder)
            EVENT.BATTERY_CHARGING -> showBatteryChargingEvent(event, holder)
            EVENT.CALL -> showCallEvent(event, holder)
        }

        holder.locationEventText.text = "Lat: ${currentItem.latitude} Long: ${currentItem.longitude}"
        holder.batteryEventText.text = "Bateria: ${currentItem.batteryPercentage}%"

    }

    private fun showCallEvent(event: UserLiveDataEvent, holder: TimelineAdapter.TimelineViewHolder) {
        holder.actualEventLayout.visibility = View.VISIBLE
        holder.actualEventText.text = "Llamada: ${event.data}"
    }

    private fun showBatteryChargingEvent(event: UserLiveDataEvent, holder: TimelineAdapter.TimelineViewHolder) {
    }

    private fun showInternetConnectionEvent(event: UserLiveDataEvent, holder: TimelineAdapter.TimelineViewHolder) {
    }

    private fun showWifiEvent(event: UserLiveDataEvent, holder: TimelineAdapter.TimelineViewHolder) {
    }

    override fun getItemCount() = timelineData.size

    private fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(timestamp)
    }
}
