package com.guardy.guardyapp.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.firebase_token.UpdateTokenRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


object TokenManager {
    private const val PREF_NAME = "MyAppPrefs"
    private const val TOKEN_KEY = "token"
    private const val USER = "user"
    private const val TAG = "TokenManager"

    // Lazily initialize the shared preferences instance
    private var sharedPreferences: SharedPreferences? = null

    fun initialize(context: Context) {
        if (sharedPreferences == null) {
            try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()

                sharedPreferences = EncryptedSharedPreferences.create(
                    context,
                    PREF_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (e: Exception) {
                Log.e(
                    TAG,
                    "Exception while initializing encrypted shared preferences: ${e.message}"
                )
                sharedPreferences =
                    context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            }
        }
    }

    // Function to save the token
    fun saveToken(token: String) {
        Log.d(TAG, "saveToken: $token")
        sharedPreferences?.edit()?.putString(TOKEN_KEY, token)?.apply()
        putFirebaseTokenToServer()
    }

    // Function to retrieve the token
    fun getToken(): String? {
        Log.d(TAG, "getToken: ${sharedPreferences?.getString(TOKEN_KEY, "")}")
        return sharedPreferences?.getString(TOKEN_KEY, "")
    }

    fun saveUserId(token: String) {
        Log.d(TAG, "saveUserId: $token")
        sharedPreferences?.edit()?.putString(USER, token)?.apply()
    }

    fun getUserId(): String {
        Log.d(TAG, "getUserId: ${sharedPreferences!!.getString(USER, "")!!}")
        return sharedPreferences!!.getString(USER, "")!!
    }

    fun setDebugMode(debugMode: Boolean) {
        Log.d(TAG, "setDebugMode: $debugMode")
        sharedPreferences?.edit()?.putBoolean("debugMode", debugMode)?.apply()
    }

    fun getDebugMode(): Boolean {
        Log.d(TAG, "getDebugMode: ${sharedPreferences!!.getBoolean("debugMode", false)}")
        return sharedPreferences!!.getBoolean("debugMode", false)
    }

    fun setPin(pin: String) {
        sharedPreferences?.edit()?.putString("pin", pin)?.apply()
    }

    fun getPin(): String {
        return sharedPreferences!!.getString("pin", "")!!
    }

    fun tokenIsValid(): Boolean {
        if (getToken() == "") {
            return false
        }
        // TODO: should ping the server to check if the token is still valid
        return true
    }

    fun saveFirebaseToken(token: String) {
        Log.d(TAG, "saveFirebaseToken: $token")
        sharedPreferences?.edit()?.putString("firebaseToken", token)?.apply()
        putFirebaseTokenToServer()
    }

    private fun getFirebaseToken(): String? {
        Log.d(
            TAG,
            "getFirebaseToken: ${sharedPreferences?.getString("firebaseToken", "")}"
        )
        return sharedPreferences?.getString("firebaseToken", "")
    }

    fun putFirebaseTokenToServer() {
        val fcmToken = getFirebaseToken()
        if (tokenIsValid() && fcmToken != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val tokenRequest = UpdateTokenRequest(fcmToken)

                    val response = ServerApi.retrofitService.putFirebaseToken(
                        "Bearer ${
                            getToken().toString()
                        }", tokenRequest
                    )
                    if (response.isSuccessful) {
                        Log.d(TAG, "Successfully sent FCM token to server.")
                    } else {
                        Log.e(
                            TAG,
                            "Failed to send FCM token to server: ${response.errorBody()}"
                        )
                    }
                } catch (e: Exception) {
                    Log.e(
                        TAG,
                        "Exception while sending FCM token to server: ${e.message}"
                    )
                }
            }
        }
    }

    suspend fun checkTokenValidity() {
        try {
            val response =
                ServerApi.retrofitService.getUsers("Bearer ${TokenManager.getToken()}")

            if (response.isSuccessful) {
                Log.d(TAG, "OK: ${response.message()}")
            }
        } catch (e: Exception) {
            Log.d(TAG, "Exception validating token in backend: ${e.message}")
            e.printStackTrace()
        }
    }

    fun setSubtleNotification(title: String, message: String) {
        if (title == "") {
            sharedPreferences?.edit()?.remove("subtleNotificationTitle")?.apply()
        } else {
            sharedPreferences?.edit()?.putString("subtleNotificationTitle", title)?.apply()
        }

        if (message == "") {
            sharedPreferences?.edit()?.remove("subtleNotificationMessage")?.apply()
        } else {
            sharedPreferences?.edit()?.putString("subtleNotificationMessage", message)?.apply()
        }
    }

    fun getSubtleNotificationTitle(): String? {
        return sharedPreferences?.getString("subtleNotificationTitle", null)
    }

    fun getSubtleNotificationMessage(): String? {
        return sharedPreferences?.getString("subtleNotificationMessage", null)
    }


}