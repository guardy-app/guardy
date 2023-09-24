package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.guardy.guardyapp.data.TokenManager
import com.squareup.moshi.Json


@Entity(
    tableName = "routines",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_user_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RoutineSensibleData::class,
            parentColumns = ["id"],
            childColumns = ["routine_sensible_data_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)data class Routine(

    @Json(name = "routine_id")
    @PrimaryKey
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

    @Json(name = "is_ubication_based")
    @ColumnInfo(name = "is_ubication_based")
    var isUbicationBased: Boolean,

    @Json(name = "isFavourite")
    @ColumnInfo(name = "isFavourite")
    var isFavourite: Boolean = false,

    @Json(name = "ownerUserId")
    @ColumnInfo(name = "owner_user_id")
    val ownerUserId: String = TokenManager.getUserId(),

    @ColumnInfo(name = "routine_sensible_data_id")
    val routineSensibleDataId: String = routineId,

    @Json(name = "creationTime")
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),

    @Json(name = "updateTime")
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis()

    )