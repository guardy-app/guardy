package com.guardy.guardyapp.data


import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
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

    private val _tokenExpiredStatus = MutableLiveData<Boolean>()
    val tokenExpiredStatus: LiveData<Boolean> get() = _tokenExpiredStatus


    // Lazily initialize the shared preferences instance
    private var sharedPreferences: SharedPreferences? = null

    private val _isTokenValid = MutableLiveData<Boolean>()
    val isTokenValid: LiveData<Boolean> get() = _isTokenValid

    // Initialize the shared preferences instance (should be called in Application class or MainActivity)
    fun initializeOld(context: Context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }
    }

    fun initialize(context: Context) {
        if (sharedPreferences == null) {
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
        }
    }

    // Function to save the token
    fun saveToken(token: String) {
        Log.d("TokenManager", "saveToken: $token")
        sharedPreferences?.edit()?.putString(TOKEN_KEY, token)?.apply()
        putFirebaseTokenToServer()

        _isTokenValid.value = true
    }

    // Function to retrieve the token
    fun getToken(): String? {
        Log.d("TokenManager", "getToken: ${sharedPreferences?.getString(TOKEN_KEY, "")}")
        return sharedPreferences?.getString(TOKEN_KEY, "")
    }

    fun saveUserId(token: String) {
        Log.d("TokenManager", "saveUserId: $token")
        sharedPreferences?.edit()?.putString(USER, token)?.apply()
    }

    fun getUserId(): String {
        Log.d("TokenManager", "getUserId: ${sharedPreferences!!.getString(USER, "")!!}")
        return sharedPreferences!!.getString(USER, "")!!
    }

    fun setDebugMode(debugMode: Boolean) {
        Log.d("TokenManager", "setDebugMode: $debugMode")
        sharedPreferences?.edit()?.putBoolean("debugMode", debugMode)?.apply()
    }

    fun getDebugMode(): Boolean {
        Log.d("TokenManager", "getDebugMode: ${sharedPreferences!!.getBoolean("debugMode", false)}")
        return sharedPreferences!!.getBoolean("debugMode", false)
    }

    fun tokenIsValid(): Boolean {
        if (getToken() == "") {
            return false
        }
        // TODO: should ping the server to check if the token is still valid
        return true
    }

    suspend fun tokenIsValid2() : Boolean{
        return try {
            val response =
                ServerApi.retrofitService.getUsers("Bearer ${getToken().toString()}")
            if (response.isSuccessful) {
                _isTokenValid.value = true
                true
            } else {
                _isTokenValid.value = false
                false
            }
        } catch (e: Exception) {
            _isTokenValid.value = false
            e.printStackTrace()
            false
        }
    }

    fun saveFirebaseToken(token: String) {
        Log.d("TokenManager", "saveFirebaseToken: $token")
        sharedPreferences?.edit()?.putString("firebaseToken", token)?.apply()
        putFirebaseTokenToServer()
    }

    fun getFirebaseToken(): String? {
        Log.d("TokenManager", "getFirebaseToken: ${sharedPreferences?.getString("firebaseToken", "")}")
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
                        }", tokenRequest)
                    if (response.isSuccessful) {
                        Log.d("TokenManager", "Successfully sent FCM token to server.")
                    } else {
                        Log.e("TokenManager", "Failed to send FCM token to server: ${response.errorBody()}")
                    }
                } catch (e: Exception) {
                    Log.e("TokenManager", "Exception while sending FCM token to server: ${e.message}")
                }
            }
        }
    }

    suspend fun checkTokenValidity() {
        try {
            val response =
                ServerApi.retrofitService.getUsers("Bearer ${getToken()}")

            if (response.isSuccessful) {
                Log.d("TokenManager", "OK: ${response.message()}")
                _tokenExpiredStatus.value = true
            }
        } catch (e: Exception) {
            Log.d("TokenManager", "Exception validating token in backend: ${e.message}")
            e.printStackTrace()
            _tokenExpiredStatus.value = false
        }
    }


}