package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "routine_sensible_data")
data class RoutineSensibleData(
    // automatic generated id
    @Json(name = "id")
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @Json(name = "description")
    @ColumnInfo(name = "description")
    val description: String,
)