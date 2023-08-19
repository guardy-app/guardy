package com.guardy.guardyapp.model.contact

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json

@Entity(tableName = "contacts")
data class Contact(
    @Json(name = "id")
    var id: String,
    @Json(name = "name")
    var name: String,
    @Json(name = "lastName")
    var lastName: String,
    @PrimaryKey
    @ColumnInfo(name = "mail")
    val mail : String)