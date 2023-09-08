package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json


@Entity(tableName = "users")
data class User(

    @Json(name = "id")
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id : String,

    @Json(name = "name")
    @ColumnInfo(name = "name")
    val name: String,

    @Json(name = "lastName")
    @ColumnInfo(name = "lastName")
    val lastName: String,

    @Json(name = "age")
    @ColumnInfo(name = "age")
    val age: Int,

    @Json(name = "image")
    @ColumnInfo(name = "image")
    val image: String,

    @Json(name = "mail")
    @ColumnInfo(name = "mail")
    val mail: String,

    @Json(name = "creation_time")
    @ColumnInfo(name = "creation_time")
    var creationTime: Long = System.currentTimeMillis(),

    @Json(name = "update_time")
    @ColumnInfo(name = "update_time")
    var updateTime: Long = System.currentTimeMillis()
)
