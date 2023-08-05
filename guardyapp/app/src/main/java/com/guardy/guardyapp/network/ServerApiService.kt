package com.guardy.guardyapp.network

import com.guardy.guardyapp.model.routine.Routine
import com.guardy.guardyapp.network.login.LoginResponse
import com.guardy.guardyapp.network.routines.NotifyAlarmRequest
import com.guardy.guardyapp.network.routines.NotifyAlarmResponse
import com.guardy.guardyapp.network.signup.SignupRequest
import com.guardy.guardyapp.network.signup.SignupResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part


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
     * Returns a [List] of [Routine] and this method can be called from a Coroutine.
     * The @GET annotation indicates that the "Routine" endpoint will be requested with the GET
     * HTTP method
     */
    //@GET("routines")
    @GET("")
    suspend fun getRoutines(): List<Routine>

    @POST("users/")
    suspend fun postSignUp(@Body signupRequest: SignupRequest) : Response<SignupResponse>

    @Multipart
    @POST("login/")
    suspend fun postLogin(@Part("username") username : RequestBody, @Part("password") password : RequestBody): Response<LoginResponse>

    @POST("alarms/")
    suspend fun postAlarms(@Body notifyAlarmRequest: NotifyAlarmRequest) : Response<NotifyAlarmResponse>
}

/**
 * A public Api object that exposes the lazy-initialized Retrofit service
 */
object ServerApi {
    val retrofitService: ServerApiService by lazy { retrofit.create(ServerApiService::class.java) }

}
