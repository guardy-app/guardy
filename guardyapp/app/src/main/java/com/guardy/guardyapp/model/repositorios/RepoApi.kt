package com.guardy.guardyapp.model.repositorios

import com.guardy.guardyapp.model.login.LoginRequest
import com.guardy.guardyapp.model.signUp.SignupRequest
import com.guardy.guardyapp.network.ApiService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RepoApi {
    // Crear una instancia de Retrofit
    val retrofit = Retrofit.Builder()
        .baseUrl("http://tu-servidor-backend.com/api/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    // Crear una instancia de ApiService
    val apiService = retrofit.create(ApiService::class.java)

    // Función para realizar el login
    suspend fun login(username: String, password: String) {
        val loginRequest = LoginRequest(username, password)
        val response = apiService.login(loginRequest)
        if (response.isSuccessful) {
            val loginResponse = response.body()
            // Realizar acciones con la respuesta del servidor
        } else {
            // Manejar el caso de error
        }
    }

    // Función para realizar el sign up
    suspend fun signup(name : String, lastName : String, mail: String, password: String) {
        val signupRequest = SignupRequest(name, lastName, mail, password)
        val response = apiService.signup(signupRequest)
        if (response.isSuccessful) {
            val signupResponse = response.body()
            // Realizar acciones con la respuesta del servidor
        } else {
            // Manejar el caso de error
        }
    }
}