package com.guardy.guardyapp.model

import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.guardy.guardyapp.ui.routines.ZoneMarkupMode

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
        return when(zoneMarkupMode){
            ZoneMarkupMode.ZONE -> true
            ZoneMarkupMode.ROUTE -> isPointInRoute(point)
        }
    }

    private fun isPointInRoute(point: LatLng): Boolean {
        return findClosestDistance(points, point) < radius
    }

    private fun findClosestDistance(polylinePoints: List<LatLng>, point: LatLng): Double {
        var minDistance = Double.MAX_VALUE

        for (i in 0 until polylinePoints.size - 1) {
            val segmentStart = polylinePoints[i]
            val segmentEnd = polylinePoints[i + 1]
            val distance = PolyUtil.distanceToLine(point, segmentStart, segmentEnd)
            if (distance < minDistance) {
                minDistance = distance
            }
            Log.d("GeoMath", "Segment $i to ${i + 1} ($segmentStart -> $segmentEnd), distance: $distance, minDistance: $minDistance")
        }

        Log.d("GeoMath", "Final minDistance: $minDistance")
        return minDistance
    }
}
