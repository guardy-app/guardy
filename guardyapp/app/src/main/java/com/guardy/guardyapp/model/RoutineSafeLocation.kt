package com.guardy.guardyapp.model

import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.guardy.guardyapp.ui.routines.ZoneMarkupMode
import com.guardy.guardyapp.utils.GeometryUtils

/**
 * Data class representing a safe location for a routine,
 * which could be either a zone or a route.
 */
data class RoutineSafeLocation(
    val zoneMarkupMode: ZoneMarkupMode,
    val radius: Double,
    val points: List<LatLng>
) {

    /**
     * Checks whether a given point is within the defined safe location.
     */
    fun isPointWithinRange(point: LatLng): Boolean {
        Log.d("LocationViewModelToBackend", "isPointWithinRange: $point")
        return when(zoneMarkupMode){
            ZoneMarkupMode.ZONE -> isPointInZone(point)
            ZoneMarkupMode.ROUTE -> isPointInRoute(point)
        }
    }

    private fun isPointInRoute(point: LatLng): Boolean {
        return GeometryUtils.findDistanceToPolyline(points, point) < radius
    }

    private fun isPointInZone(point: LatLng): Boolean {
        return PolyUtil.containsLocation(point, points, true)
    }

}
