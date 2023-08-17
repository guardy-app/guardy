package com.guardy.guardyapp.data

import android.content.Context
import android.content.SharedPreferences

object TokenManager {
    private const val PREF_NAME = "MyAppPrefs"
    private const val TOKEN_KEY = "token"
    private const val USER = "user"

    // Lazily initialize the shared preferences instance
    private var sharedPreferences: SharedPreferences? = null

    // Initialize the shared preferences instance (should be called in Application class or MainActivity)
    fun initialize(context: Context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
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

    fun saveUserMail(token: String) {
        sharedPreferences?.edit()?.putString(TOKEN_KEY, token)?.apply()
    }

    fun getUserMail(): String {
        return sharedPreferences!!.getString(USER, "")!!
    }

    fun tokenIsValid(): Boolean {
        if (getToken() == "") {
            return false
        }
        // TODO: should ping the server to check if the token is still valid
        return true
    }
}