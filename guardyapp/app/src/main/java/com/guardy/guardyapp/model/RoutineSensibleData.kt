package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.guardy.guardyapp.data.converters.FileConverter
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "routine_sensible_data",
    foreignKeys = [
        ForeignKey(
            entity = Routine::class,
            parentColumns = ["routine_id"],
            childColumns = ["routine_id"],
            onDelete = ForeignKey.NO_ACTION
        )
    ])
@TypeConverters(FileConverter::class)
data class RoutineSensibleData(
    // automatic generated id
    @Json(name = "id")
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,

    @Json(name = "description")
    @ColumnInfo(name = "description")
    val description: String,

    @Json(name = "routine_id")
    @ColumnInfo(name = "routine_id")
    var routineId: String,

    @Json(name = "files")
    @ColumnInfo(name = "files")
    val files: List<FileData>? = null,

    @Json(name = "routine_safe_location")
    @Embedded(prefix = "routine_safe_location_")
    val routineSafeLocation: RoutineSafeLocation? = null
)