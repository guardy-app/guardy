package com.guardy.guardyapp.data.converters

import androidx.room.TypeConverter
import com.google.android.gms.maps.model.LatLng
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

class PointsConverter {

    private val moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, LatLng::class.java)
    private val jsonAdapter: JsonAdapter<List<LatLng>> = moshi.adapter(listType)

    @TypeConverter
    fun fromString(value: String): List<LatLng>? {
        return jsonAdapter.fromJson(value)
    }

    @TypeConverter
    fun fromList(list: List<LatLng>): String {
        return jsonAdapter.toJson(list)
    }

}