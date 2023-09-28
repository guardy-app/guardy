package com.guardy.guardyapp.ui.routines


import android.graphics.Color
import android.location.Location
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Polygon
import com.google.android.gms.maps.model.PolygonOptions
import java.util.Collections

class MapHandler(private val googleMap: GoogleMap) {

    private val latLngArrayListPolygon = ArrayList<LatLng>()
    private val distancesFromMidPointsOfPolygonEdges = ArrayList<Double>()
    private var polygon: Polygon? = null
    private var markerClicked: Boolean = false

    init {
        setupMapClickListener()
    }

    private fun setupMapClickListener() {
        googleMap.setOnMapClickListener { latLng ->
            googleMap.addMarker(
                MarkerOptions().anchor(0.5f, 0.5f).position(latLng)
            )
            if (markerClicked) {
                polygon?.remove()
                adjustPolygonWithRespectTo(latLng)
                val polygonOptions = latLngArrayListPolygon.fold(PolygonOptions()) { acc, latLng ->
                    acc.add(latLng)
                }.apply {
                    strokeColor(Color.BLACK)
                    strokeWidth(5f)
                }
                polygon = googleMap.addPolygon(polygonOptions)
            } else {
                polygon?.remove()
                latLngArrayListPolygon.add(latLng)
                markerClicked = true
            }
        }
    }

    private fun adjustPolygonWithRespectTo(point: LatLng) {
        if (latLngArrayListPolygon.size > 2) {
            distancesFromMidPointsOfPolygonEdges.clear()

            for (i in latLngArrayListPolygon.indices) {
                val list = if (i == (latLngArrayListPolygon.size - 1)) {
                    arrayListOf(latLngArrayListPolygon.last(), latLngArrayListPolygon.first())
                } else {
                    arrayListOf(latLngArrayListPolygon[i], latLngArrayListPolygon[i + 1])
                }

                val midPoint = computeCentroid(list)

                val startPoint = Location("").apply {
                    latitude = point.latitude
                    longitude = point.longitude
                }
                val endPoint = Location("").apply {
                    latitude = midPoint.latitude
                    longitude = midPoint.longitude
                }
                val distance = startPoint.distanceTo(endPoint).toDouble()

                distancesFromMidPointsOfPolygonEdges.add(distance)
            }

            val position = minIndex(distancesFromMidPointsOfPolygonEdges)
            val shiftByNumber = (latLngArrayListPolygon.size - position - 1)

            if (shiftByNumber != latLngArrayListPolygon.size) {
                latLngArrayListPolygon.rotate(shiftByNumber)
            }
        }

        latLngArrayListPolygon.add(point)
    }

    private fun minIndex(list: ArrayList<Double>): Int {
        return list.indexOf(Collections.min(list))
    }

    private fun <T> ArrayList<T>.rotate(shift: Int) {
        if (this.isEmpty()) return

        var element: T
        for (i in 0 until shift) {
            element = this.removeAt(this.size - 1)
            this.add(0, element)
        }
    }

    private fun computeCentroid(points: List<LatLng>): LatLng {
        val latitude = points.sumByDouble { it.latitude } / points.size
        val longitude = points.sumByDouble { it.longitude } / points.size
        return LatLng(latitude, longitude)
    }
}
