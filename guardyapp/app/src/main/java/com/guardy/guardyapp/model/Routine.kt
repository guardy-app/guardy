package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.converters.PointsConverter
import com.squareup.moshi.Json


@Entity(
    tableName = "routines",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Routine(

    @Json(name = "routine_id")
    @PrimaryKey
    @ColumnInfo(name = "routine_id")
    var routineId: String,

    @Json(name = "name")
    @ColumnInfo(name = "name")
    val name:String,

    @Json(name = "designated_contacts")
    @ColumnInfo(name = "designated_contacts")
    var designatedContacts: List<String>,

    @Json(name = "is_time_based")
    @ColumnInfo(name = "is_time_based")
    var isTimeBased: Boolean,

    @Json(name = "is_location_based")
    @ColumnInfo(name = "is_location_based")
    var isLocationBased: Boolean,

    @Json(name = "isFavourite")
    @ColumnInfo(name = "isFavourite")
    var isFavourite: Boolean = false,

    @Json(name = "ownerUserId")
    @ColumnInfo(name = "owner_user_id")
    val ownerUserId: String = TokenManager.getUserId(),

    @Json(name = "creationTime")
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),

    @Json(name = "updateTime")
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis(),

    @Json(name = "shareLocationHistory")
    @ColumnInfo(name = "save_location_history")
    var shareLocationHistory: Boolean = false,

    @Json(name = "share_events")
    @ColumnInfo(name = "share_events")
    var shareEvents: Boolean = false,

    @ColumnInfo(name = "share_live_pictures")
    var sharesLivePictures: Boolean = false,

    )

