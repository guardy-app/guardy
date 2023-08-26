package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.guardy.guardyapp.data.TokenManager
import com.squareup.moshi.Json

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Notification (
    @PrimaryKey
    @Json(name = "id")
    var id: String,
    @ColumnInfo(name = "owner_user_id")
    val ownerUserId : String = TokenManager.getUserId(),
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis()
    )