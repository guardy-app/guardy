package com.guardy.guardyapp.utils

import android.util.Log
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import java.util.Collections
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min


object GeometryUtils {

    private fun orientation(p: LatLng, q: LatLng, r: LatLng): Int {
        val value = (q.latitude - p.latitude) * (r.longitude - q.longitude) -
                (q.longitude - p.longitude) * (r.latitude - q.latitude)
        return when {
            value == 0.0 -> 0  // collinear
            value > 0 -> 1  // clockwise
            else -> 2  // counterclockwise
        }
    }

    private fun isIntersecting(p1: LatLng, q1: LatLng, p2: LatLng, q2: LatLng): Boolean {
        val o1 = orientation(p1, q1, p2)
        val o2 = orientation(p1, q1, q2)
        val o3 = orientation(p2, q2, p1)
        val o4 = orientation(p2, q2, q1)

        return (o1 != o2 && o3 != o4) ||
                (o1 == 0 && onSegment(p1, p2, q1)) ||
                (o2 == 0 && onSegment(p1, q2, q1)) ||
                (o3 == 0 && onSegment(p2, p1, q2)) ||
                (o4 == 0 && onSegment(p2, q1, q2))
    }

    private fun onSegment(p: LatLng, q: LatLng, r: LatLng): Boolean {
        return q.latitude <= max(p.latitude, r.latitude) &&
                q.latitude >= min(p.latitude, r.latitude) &&
                q.longitude <= max(p.longitude, r.longitude) &&
                q.longitude >= min(p.longitude, r.longitude)
    }

    private fun isValidPermutationOld(points: List<LatLng>): Boolean {
        return !isIntersecting(points[0], points[1], points[2], points[3]) &&
                !isIntersecting(points[1], points[2], points[3], points[0])
    }

    private fun isValidPermutation(points: List<LatLng>): Boolean {
        val n = points.size
        if (n < 4) return true  // If there are less than 4 points, no intersection can occur

        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val segment1Start = points[i]
                val segment1End = points[(i + 1) % n]
                val segment2Start = points[j]
                val segment2End = points[(j + 1) % n]

                // Skip adjacent segments as they share a vertex and are allowed to "intersect" at that vertex
                if (abs(i - j) == 1 || abs(i - j) == n - 1) continue

                if (isIntersecting(segment1Start, segment1End, segment2Start, segment2End)) {
                    return false
                }
            }
        }
        return true
    }

    fun findValidPermutation(points: MutableList<LatLng>): List<LatLng>? {
        val permutations = ArrayList<List<LatLng>>()
        generatePermutations(points, 0, permutations)
        return permutations.find { isValidPermutation(it) }
    }

    private fun generatePermutations(array: MutableList<LatLng>, index: Int, result: ArrayList<List<LatLng>>) {
        if (index >= array.size - 1) {
            result.add(array.toList())
        } else {
            for (i in index until array.size) {
                Collections.swap(array, i, index)
                generatePermutations(array, index + 1, result)
                Collections.swap(array, i, index)
            }
        }
    }

    fun findDistanceToPolyline(polylinePoints: List<LatLng>, point: LatLng): Double {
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
