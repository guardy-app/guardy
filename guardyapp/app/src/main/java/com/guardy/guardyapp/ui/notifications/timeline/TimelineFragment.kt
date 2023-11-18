package com.guardy.guardyapp.ui.notifications.timeline

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.model.active_routine.EVENT
import com.guardy.guardyapp.model.active_routine.INVALID_LOCATION_VALUE
import com.guardy.guardyapp.model.active_routine.UserLiveData
import com.guardy.guardyapp.model.active_routine.UserLiveDataEvent
import com.guardy.guardyapp.ui.notifications.NotificationsViewModel


class TimelineFragment : Fragment() {
    private val navigationArgs: TimelineFragmentArgs by navArgs()
    private val viewModel: NotificationsViewModel by activityViewModels()


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_timeline, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val id = navigationArgs.alertId

        // Trigger the fetchLocation method from your ViewModel

        val progressBar: ProgressBar = view.findViewById(R.id.progress_bar)

        viewModel.fetchUserLiveData(id)


        viewModel.getUserLiveDataForAlarm(id).observe(viewLifecycleOwner) {
            if (it.isNullOrEmpty()) {
                Toast.makeText(
                    context,
                    "No hay datos disponibles para mostrar",
                    Toast.LENGTH_LONG
                ).show()
                return@observe
            }
            setupTimeline(it, view)
        }

        viewModel.retrieveStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Error -> {
                    progressBar.visibility = View.GONE
                    Toast.makeText(
                        context,
                        "Hubo un error al obtener la informacion",
                        Toast.LENGTH_LONG
                    ).show()
                }

                is GuardyTransactionResult.Loading -> {
                    progressBar.visibility = View.VISIBLE
                }

                is GuardyTransactionResult.Success -> {
                    progressBar.visibility = View.GONE
                }

                is GuardyTransactionResult.UserError -> Log.d(
                    "TimelineFragment",
                    "UserError: ${result.reason}"
                )

                else -> {
                    progressBar.visibility = View.GONE
                    Toast.makeText(
                        context,
                        "Hubo un error al obtener la informacion",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

    }

    private fun setupTimeline(data: List<UserLiveData>, view: View) {
        var filteredTimelineData = filterInterestingEvents(data)

        if (data.first().event == null) {
            filteredTimelineData = listOf(
                UserLiveData(
                    latitude = data.first().latitude,
                    longitude = data.first().longitude,
                    timestamp = data.first().timestamp,
                    alarmId = data.first().alarmId,
                    batteryPercentage = data.first().batteryPercentage,
                    event = UserLiveDataEvent(
                        type = EVENT.ROUTINE,
                        subType = "START",
                        data = "Primer envio de datos disponible",
                    )
                )
            ) + filteredTimelineData
        }

        if (data.last().event == null) {
            filteredTimelineData = filteredTimelineData + listOf(
                UserLiveData(
                    latitude = data.last().latitude,
                    longitude = data.last().longitude,
                    timestamp = data.last().timestamp,
                    alarmId = data.last().alarmId,
                    batteryPercentage = data.last().batteryPercentage,
                    event = UserLiveDataEvent(
                        type = EVENT.ROUTINE,
                        subType = "END",
                        data = "Ultimo envio de datos disponible",
                    )
                )
            )
        }

        val files = viewModel.getFilesForAlarm(data.first().alarmId)
        Log.d("TimelineFragment", "Files: $files")
        files.forEach {
            if (it.metadata?.timestamp != null) {
                filteredTimelineData = filteredTimelineData + listOf(
                    UserLiveData(
                        latitude = it.metadata.latitude ?: INVALID_LOCATION_VALUE,
                        longitude = it.metadata.longitude ?: INVALID_LOCATION_VALUE,
                        timestamp = it.metadata.timestamp,
                        alarmId = data.first().alarmId,
                        batteryPercentage = data.first().batteryPercentage,
                        event = UserLiveDataEvent(
                            type = EVENT.PHOTO,
                            subType = "PHOTO",
                            data = "Foto capturada",
                        )
                    )
                )
            }
        }

        filteredTimelineData = filteredTimelineData.sortedBy { it.timestamp }

        val timelineRecyclerView = view.findViewById<RecyclerView>(R.id.timeline_recycler_view)

        if (timelineRecyclerView.adapter == null) {
            timelineRecyclerView.layoutManager = LinearLayoutManager(requireContext())
            timelineRecyclerView.adapter = TimelineAdapter(filteredTimelineData.toMutableList())
        } else {
            (timelineRecyclerView.adapter as TimelineAdapter).updateData(filteredTimelineData)
        }
    }


    private fun filterInterestingEvents(userLiveDataList: List<UserLiveData>): List<UserLiveData> {
        return userLiveDataList.filter { it.event != null }.distinctBy { it }
        //return userLiveDataList.filter { it.event != null }
    }

}
