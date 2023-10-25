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
        val batteryEventIcon: ImageView = itemView.findViewById(R.id.battery_event_icon)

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

        val event = currentItem.event!! // I can assume there is an event because I'm filtering the list before
        when(event.type){
            EVENT.WIFI -> showWifiEvent(event, holder)
            EVENT.INTERNET_CONNECTION -> showInternetConnectionEvent(event, holder)
            EVENT.BATTERY_CHARGING -> showBatteryChargingEvent(event, holder)
            EVENT.CALL -> showCallEvent(event, holder)
            EVENT.SCREEN -> showScreenEvent(event, holder)
            EVENT.ROUTINE -> showRoutineEvent(event, holder)
            EVENT.PHOTO -> showPhotoEvent(event, holder)
        }

        holder.locationEventText.text = "Lat: ${currentItem.latitude} Long: ${currentItem.longitude}"
        holder.batteryEventText.text = "Bateria restante: ${currentItem.batteryPercentage}%"

        // Set battery icon based on battery percentage
        val batteryIconResource = when {
            currentItem.batteryPercentage >= 85 -> R.drawable.baseline_battery_6_bar_24
            currentItem.batteryPercentage >= 70 -> R.drawable.baseline_battery_5_bar_24
            currentItem.batteryPercentage >= 55 -> R.drawable.baseline_battery_4_bar_24
            currentItem.batteryPercentage >= 40 -> R.drawable.baseline_battery_3_bar_24
            currentItem.batteryPercentage >= 25 -> R.drawable.baseline_battery_2_bar_24
            currentItem.batteryPercentage >= 10 -> R.drawable.baseline_battery_1_bar_24
            else -> R.drawable.baseline_battery_0_bar_24
        }
        holder.batteryEventIcon.setImageResource(batteryIconResource)

    }

    private fun showPhotoEvent(event: UserLiveDataEvent, holder: TimelineViewHolder) {
        holder.actualEventLayout.visibility = View.VISIBLE
        holder.actualEventText.text = "Nueva imagen capturada"
        holder.actualEventIcon.setImageResource(R.drawable.baseline_photo_camera_24)

    }

    private fun showRoutineEvent(event: UserLiveDataEvent, holder: TimelineViewHolder) {
        holder.actualEventLayout.visibility = View.VISIBLE
        holder.actualEventText.text = event.data

        if (event.subType.equals("START")) {
            holder.actualEventIcon.setImageResource(R.drawable.baseline_start_24)
        } else{
            if (event.subType.equals("END")){
                holder.actualEventIcon.setImageResource(R.drawable.baseline_last_page_24)
            }
        }
    }

    private fun showScreenEvent(event: UserLiveDataEvent, holder: TimelineViewHolder) {
        holder.actualEventLayout.visibility = View.VISIBLE
        holder.actualEventText.text = event.data

        if (event.subType.equals("ON") ) {
            holder.actualEventIcon.setImageResource(R.drawable.baseline_toggle_on_24)
        } else{
            if (event.subType.equals("OFF")){
                holder.actualEventIcon.setImageResource(R.drawable.baseline_toggle_off_24)
            } else{
                if (event.subType.equals("UNLOCKED")){
                    holder.actualEventIcon.setImageResource(R.drawable.baseline_lock_open_24)
                }
            }
        }


    }

    private fun showCallEvent(event: UserLiveDataEvent, holder: TimelineViewHolder) {
        holder.actualEventLayout.visibility = View.VISIBLE
        holder.actualEventText.text = event.data

        if (event.subType.equals("Entrante")) {
            holder.actualEventIcon.setImageResource(R.drawable.baseline_phone_callback_24)
        } else{
            if (event.subType.equals("Saliente")){
                holder.actualEventIcon.setImageResource(R.drawable.baseline_phone_forwarded_24)
            } else{
                if (event.subType.equals("Perdida")){
                    holder.actualEventIcon.setImageResource(R.drawable.baseline_phone_missed_24)
                } else{
                    holder.actualEventIcon.setImageResource(R.drawable.baseline_phone_24)
                }
            }
        }
    }

    private fun showBatteryChargingEvent(event: UserLiveDataEvent, holder: TimelineViewHolder) {
        holder.actualEventLayout.visibility = View.VISIBLE
        holder.actualEventText.text = event.data

        if (event.subType.equals("CHARGING")) {
            holder.actualEventIcon.setImageResource(R.drawable.baseline_battery_charging_full_24)
        } else{
            if (event.subType.equals("NOT_CHARGING") || event.subType.equals("PERC_CHANGE")){
                holder.actualEventIcon.setImageResource(R.drawable.baseline_battery_alert_24)
            }
        }
    }

    private fun showInternetConnectionEvent(event: UserLiveDataEvent, holder: TimelineViewHolder) {
    }

    private fun showWifiEvent(event: UserLiveDataEvent, holder: TimelineViewHolder) {
    }

    override fun getItemCount() = timelineData.size

    private fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(timestamp)
    }
}
