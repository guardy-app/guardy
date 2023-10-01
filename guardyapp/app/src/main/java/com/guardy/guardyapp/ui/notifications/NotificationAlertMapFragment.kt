package com.guardy.guardyapp.ui.notifications

import androidx.lifecycle.ViewModelProvider
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.guardy.guardyapp.R

class NotificationAlertMapFragment : Fragment(), OnMapReadyCallback {

    val TAG = "NotificationAlertMapFragment"
    var googleMap: GoogleMap? = null


    private lateinit var viewModel: NotificationAlertMapViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_notification_alert_map, container, false)
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        viewModel = ViewModelProvider(this).get(NotificationAlertMapViewModel::class.java)
        // TODO: Use the ViewModel
    }

    override fun onMapReady(p0: GoogleMap) {
        googleMap = p0
    }

}