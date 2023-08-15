package com.guardy.guardyapp.network

import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.network.login.LoginResponse
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import com.guardy.guardyapp.network.routines.CreateRoutineResponse
import com.guardy.guardyapp.network.routines.ActiveRoutineRequest
import com.guardy.guardyapp.network.routines.StateRoutineResponse
import com.guardy.guardyapp.network.signup.SignupRequest
import com.guardy.guardyapp.network.signup.SignupResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path


private const val BASE_URL = "http://10.0.2.2:80/"
//private const val BASE_URL = "http://192.168.0.12:80/"

/**
 * Build the Moshi object that Retrofit will be using, making sure to add the Kotlin adapter for
 * full Kotlin compatibility.
 */
private val moshi = Moshi.Builder()
    .add(KotlinJsonAdapterFactory())
    .build()

/**
 * Use the Retrofit builder to build a retrofit object using a Moshi converter with our Moshi
 * object.
 */
private val retrofit = Retrofit.Builder()
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .baseUrl(BASE_URL)
    .build()

/**
 * A public interface that exposes the [getRoutines] method
 */
interface ServerApiService {
    /**
     ** OBTENER TODAS LAS RUTINAS
     */
    @GET("routines/")
    suspend fun getRoutines(
        @Header("Authorization") authorization: String): Response<List<Routine>>

    /**
     ** CREACION DE RUTINA
     */
    @POST("routines/")
    suspend fun postCreateRoutine(
        @Header("Authorization") authorization: String,
        @Body createRoutineRequest: CreateRoutineRequest) : Response<CreateRoutineResponse>
    /**
     ** ELIMINAR RUTINA
     */
    /*@DELETE("routines/{id}")
    suspend fun deleteRoutine(
        @Header("Authorization") authorization: String,
        @Path("id") id: String) : Response<CreateRoutineResponse>
    */

    /**
     ** SIGNUP
     */
    @POST("users/")
    suspend fun postSignUp(@Body signupRequest: SignupRequest) : Response<SignupResponse>

    /**
     ** LOGIN
     */
    @Multipart
    @POST("login/")
    suspend fun postLogin(@Part("username") username : RequestBody, @Part("password") password : RequestBody): Response<LoginResponse>

    /**
    ** AVISO PARA ACTIVACIÓN DE ALARMA
     */
    @POST("alarms/")
    suspend fun postActiveRoutine(
        @Header("Authorization") authorization: String,
        @Body activeRoutineRequest: ActiveRoutineRequest) : Response<StateRoutineResponse>

    @DELETE("alarms/{id}")
    suspend fun deleteAlarm(
        @Header("Authorization") authorization: String,
        @Path("id") id: String) : Response<StateRoutineResponse>

}

/**
 * A public Api object that exposes the lazy-initialized Retrofit service
 */
object ServerApi {
    val retrofitService: ServerApiService by lazy { retrofit.create(ServerApiService::class.java) }

}
