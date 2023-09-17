package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.guardy.guardyapp.data.TokenManager
import com.squareup.moshi.Json

enum class TriggerType {
    MANUAL, SCHEDULED
}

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

    @Json(name = "trigger_type")
    @ColumnInfo(name = "trigger_type")
    var triggerType: TriggerType,

    @Json(name = "text_information")
    @ColumnInfo(name = "text_information")
    var textInformation:String,

    @Json(name = "minutes")
    @ColumnInfo(name = "minutes")
    var minutes: Int,

    @Json(name = "isFavourite")
    @ColumnInfo(name = "isFavourite")
    var isFavourite: Boolean,

    @Json(name = "ownerUserId")
    @ColumnInfo(name = "owner_user_id")
    val ownerUserId: String = TokenManager.getUserId(),

    @Json(name = "creationTime")
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),

    @Json(name = "updateTime")
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis()

    )