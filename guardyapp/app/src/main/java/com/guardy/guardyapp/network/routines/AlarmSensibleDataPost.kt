package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AlarmSensibleDataPost(

    @Json(name = "alarm_id") val alarmId: String,
    @Json(name = "friend_id") val friendId: String,
    @Json(name = "encrypted_data") val encryptedData: String,
    @Json(name = "encrypted_secret_key") val encryptedSecretKey: String,
    @Json(name = "encrypted_iv") val encryptedIv: String,
    )