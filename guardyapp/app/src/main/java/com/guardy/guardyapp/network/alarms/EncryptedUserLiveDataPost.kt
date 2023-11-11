package com.guardy.guardyapp.network.alarms

import com.guardy.guardyapp.model.active_routine.UserLiveData
import com.guardy.guardyapp.model.active_routine.UserLiveDataPublication
import com.guardy.guardyapp.utils.CryptoUtils
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.security.PrivateKey
import java.util.UUID

@JsonClass(generateAdapter = true)
data class EncryptedUserLiveDataPost(
    @Json(name = "id") val id: String,
    @Json(name = "alarm_id") val alarmId: String,
    @Json(name = "friend_id") val friendId: String,
    @Json(name = "encrypted_data") val encryptedData: String,
    @Json(name = "encrypted_secret_key") val encryptedSecretKey: String,
    @Json(name = "encrypted_iv") val encryptedIv: String,
    @Json(name = "is_in_zone") val isInZone: Boolean,
) {

    override fun toString(): String {
        return "EncryptedUserLiveDataPost(id='$id', alarmId='$alarmId', friendId='$friendId', " +
                "encryptedDataLen=${encryptedData.length}, encryptedSecretKeyLen='${encryptedSecretKey.length}', " +
                "encryptedIvLen='${encryptedIv.length}', isInZone=$isInZone)"
    }

    companion object {
        fun create(
            alarmId: String,
            friendId: String,
            userLiveDataPublication: UserLiveDataPublication,
            base64PublicKey: String,
            isInZone: Boolean
        ): EncryptedUserLiveDataPost {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            val jsonAdapter = moshi.adapter(UserLiveDataPublication::class.java)

            // convert to json
            val jsonData = jsonAdapter.toJson(userLiveDataPublication)

            val encryptedDataWithIv =
                CryptoUtils.hybridEncrypt(CryptoUtils.base64ToPublicKey(base64PublicKey), jsonData)

            return EncryptedUserLiveDataPost(
                UUID.randomUUID().toString(),
                alarmId,
                friendId,
                encryptedDataWithIv.first,
                encryptedDataWithIv.second,
                encryptedDataWithIv.third,
                isInZone
            )
        }

        fun decryptToUserLiveData(
            encryptedUserLiveDataPost: EncryptedUserLiveDataPost,
            privateKey: PrivateKey
        ): UserLiveDataPublication {
            // Step 1: Decrypt the encrypted data using CryptoUtils.hybridDecrypt
            val decryptedJsonData = CryptoUtils.hybridDecrypt(
                privateKey,
                encryptedUserLiveDataPost.encryptedData,
                encryptedUserLiveDataPost.encryptedSecretKey,
                encryptedUserLiveDataPost.encryptedIv
            )

            // Step 2: Setup Moshi and the JsonAdapter
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            val jsonAdapter = moshi.adapter(UserLiveDataPublication::class.java)

            // Step 3: Parse the decrypted JSON data back into a UserLiveDataPublication
            return jsonAdapter.fromJson(decryptedJsonData)!!
        }
    }


}