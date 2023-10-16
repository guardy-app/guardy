package com.guardy.guardyapp.ui.notifications.timeline

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.model.EVENT
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.model.UserLiveDataEvent


class TimelineFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_timeline, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Assume this is your data
        val timelineData = getMockedTimelineData()

        val filteredTimelineData = filterInterestingEvents(timelineData)

        val timeline_recycler_view = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.timeline_recycler_view)

        // Set up the RecyclerView
        timeline_recycler_view.layoutManager = LinearLayoutManager(requireContext())
        timeline_recycler_view.adapter = TimelineAdapter(filteredTimelineData)
    }

    private fun getMockedTimelineData(): List<UserLiveData> {

        return listOf(
            UserLiveData(
                latitude = -34.603722,
                longitude = -58.381592,
                timestamp = System.currentTimeMillis() - 7_200_000,  // 2 hours ago
                alarm_id = "alarm1",
                battery_percentage = 80,
                events = listOf(
                    UserLiveDataEvent(type = EVENT.WIFI, data = "Connected to WiFi 'Cafe Buenos Aires'")
                )
            ),
            UserLiveData(
                latitude = -34.609722,
                longitude = -58.385592,
                timestamp = System.currentTimeMillis() - 3_600_000,  // 1 hour ago
                alarm_id = "alarm2",
                battery_percentage = 75,
                events = listOf(
                    UserLiveDataEvent(type = EVENT.BATTERY_CHARGING, data = "Battery charging started"),
                    UserLiveDataEvent(type = EVENT.INTERNET_CONNECTION, data = "Internet connection lost")
                )
            ),
            UserLiveData(
                latitude = -34.616722,
                longitude = -58.380592,
                timestamp = System.currentTimeMillis(),  // Now
                alarm_id = "alarm3",
                battery_percentage = 90,
                events = listOf(
                    UserLiveDataEvent(type = EVENT.BATTERY_CHARGING, data = "Battery fully charged"),
                    UserLiveDataEvent(type = EVENT.WIFI, data = "Disconnected from WiFi 'Cafe Buenos Aires'")
                )
            )
        )
    }


    private fun filterInterestingEvents(userLiveDataList: List<UserLiveData>): List<UserLiveData> {
        return userLiveDataList.filter { it.events?.isNotEmpty() == true }
    }

}
