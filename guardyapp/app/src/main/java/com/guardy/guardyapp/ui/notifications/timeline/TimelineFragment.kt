package com.guardy.guardyapp.ui.notifications.timeline

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.guardy.guardyapp.R
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.model.EVENT
import com.guardy.guardyapp.model.GuardyAlertDialog
import com.guardy.guardyapp.model.UserLiveData
import com.guardy.guardyapp.ui.notifications.NotificationsViewModel


class TimelineFragment : Fragment() {
    private val navigationArgs: TimelineFragmentArgs by navArgs()
    private val viewModel: NotificationsViewModel by activityViewModels()

    private var guardyAlertDialog : GuardyAlertDialog = GuardyAlertDialog()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_timeline, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val id = navigationArgs.alertId

        // Trigger the fetchLocation method from your ViewModel
        viewModel.fetchLocation(id)

        viewModel.retrieveStatus.observe(viewLifecycleOwner) { result ->
            when (result) {
                is GuardyTransactionResult.Error -> Log.d("TimelineFragment", "Error: ${result.exception}")
                GuardyTransactionResult.Loading -> Log.d("TimelineFragment", "Loading")
                is GuardyTransactionResult.Success -> {
                    val data = result.data
                    Log.d("TimelineFragment", "Success: $data")

                    var filteredTimelineData = filterInterestingEvents(data)

                    if (data.first().eventData == null) {
                        filteredTimelineData = listOf(UserLiveData(
                            latitude = data.first().latitude,
                            longitude = data.first().longitude,
                            timestamp = data.first().timestamp,
                            alarmId = data.first().alarmId,
                            batteryPercentage = data.first().batteryPercentage,
                            eventType = EVENT.ROUTINE,
                            eventSubType = "START",
                            eventData = "Primer envio de datos disponible",
                        )) + filteredTimelineData
                    }

                    if (data.last().eventData == null){
                        filteredTimelineData = filteredTimelineData + listOf(UserLiveData(
                            latitude = data.last().latitude,
                            longitude = data.last().longitude,
                            timestamp = data.last().timestamp,
                            alarmId = data.last().alarmId,
                            batteryPercentage = data.last().batteryPercentage,
                            eventType = EVENT.ROUTINE,
                            eventSubType = "END",
                            eventData = "Ultimo envio de datos disponible",
                        ))
                    }


                    val timelineRecyclerView = view.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.timeline_recycler_view)

                    // Set up the RecyclerView
                    timelineRecyclerView.layoutManager = LinearLayoutManager(requireContext())
                    timelineRecyclerView.adapter = TimelineAdapter(filteredTimelineData)


                }
                is GuardyTransactionResult.UserError -> Log.d("TimelineFragment", "UserError: ${result.reason}")
            }
        }

        // Assume this is your data
        //val timelineData = getMockedTimelineData()
        TokenManager.isTokenValid.observe(viewLifecycleOwner) { tokenIsValid ->
            if (!tokenIsValid) {
                exitSession()
            }
        }
    }

    private fun exitSession(){
        TokenManager.saveToken("")
        //MyFirebaseMessagingService().deleteToken() // TODO: seria mejor borrarlo desde el backend
        guardyAlertDialog.showErrorMessage("Sesión expirada","Se ha vencido la sesión, por favor inicie sesión nuevamente", requireContext())
        val navController = findNavController()
        navController.popBackStack(navController.graph.startDestinationId, false)
        navController.navigate(R.id.navigation_login)
    }

    private fun getMockedTimelineData(): List<UserLiveData> {

        return listOf(
            UserLiveData(
                latitude = -34.603722,
                longitude = -58.381592,
                timestamp = System.currentTimeMillis() - 7_200_000,  // 2 hours ago
                alarmId = "alarm1",
                batteryPercentage = 80,
                eventType =EVENT.WIFI,
                eventData = "Connected to WiFi 'Cafe Buenos Aires'",

            ),
            UserLiveData(
                latitude = -34.609722,
                longitude = -58.385592,
                timestamp = System.currentTimeMillis() - 3_600_000,  // 1 hour ago
                alarmId = "alarm2",
                batteryPercentage = 75,
                eventType =EVENT.INTERNET_CONNECTION,
                eventData = "Internet connection lost",
            ),
            UserLiveData(
                latitude = -34.616722,
                longitude = -58.380592,
                timestamp = System.currentTimeMillis(),  // Now
                alarmId = "alarm3",
                batteryPercentage = 90,
                eventType =EVENT.BATTERY_CHARGING,
                eventData = "Battery charging",

            )
        )
    }


    private fun filterInterestingEvents(userLiveDataList: List<UserLiveData>): List<UserLiveData> {
        return userLiveDataList.filter { it.eventType != null}

    }

}
