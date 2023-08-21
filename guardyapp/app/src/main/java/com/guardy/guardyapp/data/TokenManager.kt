package com.guardy.guardyapp.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.security.crypto.MasterKeys

object TokenManager {
    private const val PREF_NAME = "MyAppPrefs"
    private const val TOKEN_KEY = "token"
    private const val USER = "user"

    // Lazily initialize the shared preferences instance
    private var sharedPreferences: SharedPreferences? = null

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
        sharedPreferences?.edit()?.putString(TOKEN_KEY, token)?.apply()
    }

    // Function to retrieve the token
    fun getToken(): String? {
        return sharedPreferences?.getString(TOKEN_KEY, "")
    }

    fun saveUserId(token: String) {
        sharedPreferences?.edit()?.putString(USER, token)?.apply()
    }

    fun getUserId(): String {
        return sharedPreferences!!.getString(USER, "")!!
    }

    fun setDebugMode(debugMode: Boolean) {
        sharedPreferences?.edit()?.putBoolean("debugMode", debugMode)?.apply()
    }

    fun getDebugMode(): Boolean {
        return sharedPreferences!!.getBoolean("debugMode", false)
    }

    fun tokenIsValid(): Boolean {
        if (getToken() == "") {
            return false
        }
        // TODO: should ping the server to check if the token is still valid
        return true
    }
}