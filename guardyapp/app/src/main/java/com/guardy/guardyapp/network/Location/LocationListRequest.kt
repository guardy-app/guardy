package com.guardy.guardyapp.network.Location

import com.guardy.guardyapp.model.Ubicacion
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LocationListRequest (@Json(name = "location_list") var allLocations: List<Ubicacion>)