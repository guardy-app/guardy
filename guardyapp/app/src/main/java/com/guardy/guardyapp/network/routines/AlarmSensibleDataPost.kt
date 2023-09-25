package com.guardy.guardyapp.network.routines

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AlarmSensibleDataPost(

    @Json(name = "friend_id") val friendId: String,
    @Json(name = "encrypted_data") val encryptedData: ByteArray,
    @Json(name = "encrypted_secret_key") val encryptedSecretKey: ByteArray,
    @Json(name = "encrypted_iv") val encryptedIv: ByteArray,
    ) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as AlarmSensibleDataPost

        if (friendId != other.friendId) return false
        if (!encryptedData.contentEquals(other.encryptedData)) return false
        if (!encryptedSecretKey.contentEquals(other.encryptedSecretKey)) return false
        if (!encryptedIv.contentEquals(other.encryptedIv)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = friendId.hashCode()
        result = 31 * result + encryptedData.contentHashCode()
        result = 31 * result + encryptedSecretKey.contentHashCode()
        result = 31 * result + encryptedIv.contentHashCode()
        return result
    }
}