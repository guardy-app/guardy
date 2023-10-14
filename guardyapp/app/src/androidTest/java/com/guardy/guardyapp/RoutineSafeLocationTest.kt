package com.guardy.guardyapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.maps.model.LatLng
import com.guardy.guardyapp.model.RoutineSafeLocation
import com.guardy.guardyapp.ui.routines.ZoneMarkupMode
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutineSafeLocationTest {

    fun dummyLine(): List<LatLng> {
        return listOf(
            LatLng(-34.617700651669445, -58.38092392235519), // Independencia y 9 de Julio
            LatLng(-34.603679991869974, -58.38155194445865), // Avenida corrientes y 9 de Julio
            LatLng(-34.56576068913993, -58.39795513407253),   // Mandarine Park
        )
    }

    @Test
    fun isPointWithinRange_routeMode_returnsTrueWhenPointIsCloseToRoute() {
        val routineSafeLocation = RoutineSafeLocation(
            zoneMarkupMode = ZoneMarkupMode.ROUTE,
            radius = 500.0,
            points = dummyLine()
        )

        Assert.assertTrue(routineSafeLocation.isPointWithinRange(LatLng(-34.62058269570043, -58.384664616816956))) // Facultad de Ciencias Sociales
        Assert.assertTrue(routineSafeLocation.isPointWithinRange(LatLng(-34.58758822920453, -58.393429362648426))) // Cementerio de Recoleta

    }


    @Test
    fun isPointNotWithinRange_routeMode_returnsTrueWhenPointIsCloseToRoute() {
        val routineSafeLocation = RoutineSafeLocation(
            zoneMarkupMode = ZoneMarkupMode.ROUTE,
            radius = 400.0,
            points = dummyLine()
        )

        Assert.assertFalse(routineSafeLocation.isPointWithinRange(LatLng(-34.62058269570043, -58.384664616816956))) // Facultad de Ciencias Sociales
        Assert.assertFalse(routineSafeLocation.isPointWithinRange(LatLng(-34.60265274905387, -58.368675129546254))) // Estadio Luna Park
    }


}
