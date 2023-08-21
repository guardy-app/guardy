package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.guardy.guardyapp.data.TokenManager
import com.squareup.moshi.Json

@Entity(
    tableName = "contacts",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)

data class Contact(
    @Json(name = "id")
    @ColumnInfo(name = "id")
    var id: String,
    @Json(name = "name")
    @ColumnInfo(name = "name")
    var name: String,
    @Json(name = "mail")
    @PrimaryKey
    @ColumnInfo(name = "mail")
    val mail : String,
    @Json(name = "ownerUserId")
    @ColumnInfo(name = "owner_user_id")
    val ownerUserId : String = TokenManager.getUserId(),
    @Json(name = "creationTime")
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),
    @Json(name = "updateTime")
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis()
    )