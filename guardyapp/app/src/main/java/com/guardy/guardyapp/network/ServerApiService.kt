package com.guardy.guardyapp.network

import com.guardy.guardyapp.model.Contact
import com.guardy.guardyapp.model.NotificationItem
import com.guardy.guardyapp.model.Routine
import com.guardy.guardyapp.network.alarms.ActiveRoutineRequest
import com.guardy.guardyapp.network.alarms.AlarmSensibleDataPost
import com.guardy.guardyapp.network.alarms.EncryptedUserLiveDataPost
import com.guardy.guardyapp.network.alarms.ViewedAlarmsResponse
import com.guardy.guardyapp.network.contacts.FriendResponse
import com.guardy.guardyapp.network.contacts.FriendshipRequestRequest
import com.guardy.guardyapp.network.contacts.FriendshipRequestResponse
import com.guardy.guardyapp.network.firebase_token.FirebaseTokenUpdateResponse
import com.guardy.guardyapp.network.firebase_token.UpdateTokenRequest
import com.guardy.guardyapp.network.forbiddenPassword.CreateResetPasswordRequest
import com.guardy.guardyapp.network.forbiddenPassword.UpdatePasswordRequest
import com.guardy.guardyapp.network.login.LoginResponse
import com.guardy.guardyapp.network.routines.CreateRoutineRequest
import com.guardy.guardyapp.network.routines.CreateRoutineResponse
import com.guardy.guardyapp.network.routines.StateRoutineResponse
import com.guardy.guardyapp.network.security.PublicKeyRequest
import com.guardy.guardyapp.network.signup.SignupRequest
import com.guardy.guardyapp.network.signup.SignupResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query


//private const val BASE_URL = "http://10.0.2.2:3000/"
private const val BASE_URL = "http://api-se-apise-v1QsMNEyzRNX-569264373.us-east-1.elb.amazonaws.com/"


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
// Create an HttpLoggingInterceptor object
val logging = HttpLoggingInterceptor().apply {
    level = HttpLoggingInterceptor.Level.BODY
}

// Create an OkHttpClient and add the logging interceptor
val client = OkHttpClient.Builder()
    .addInterceptor(logging)
    .build()

// Modify your Retrofit builder to use the custom OkHttpClient
private val retrofit = Retrofit.Builder()
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .client(client)  // Add this line
    .baseUrl(BASE_URL)
    .build()

/**
 * A public interface that exposes the [getRoutines] method
 */
interface ServerApiService {

    @GET("users/")
    suspend fun getUsers(
        @Header("Authorization") authorization: String
    ): Response<GetUserResponse>

    /**
     ** SIGNUP
     */
    @POST("users/")
    suspend fun postSignUp(@Body signupRequest: SignupRequest): Response<SignupResponse>

    /**
     ** LOGIN
     */
    @Multipart
    @POST("login/")
    suspend fun postLogin(
        @Part("username") username: RequestBody,
        @Part("password") password: RequestBody,
    ): Response<LoginResponse>

    /**
     ** OBTENER RUTINAS
     */
    @GET("routines/")
    suspend fun getRoutines(
        @Header("Authorization") authorization: String
    ): Response<List<Routine>>

    /**
     ** OBTENER RUTINA
     */
    @GET("routines/{id}")
    suspend fun getRoutine(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<Routine>

    /**
     ** CREAR RUTINA
     */
    @POST("routines/")
    suspend fun postCreateRoutine(
        @Header("Authorization") authorization: String,
        @Body createRoutineRequest: CreateRoutineRequest
    ): Response<CreateRoutineResponse>

    /**
     ** MODIFICAR RUTINA
     */
    @PUT("routines/{id}")
    suspend fun putRoutine(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<String>


    /**
     ** ELIMINAR RUTINA
     */
    @DELETE("routines/{id}")
    suspend fun deleteRoutine(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<Boolean>

    /**
     ** ACTIVACIÓN DE RUTINA
     */
    @POST("alarms/")
    suspend fun postActiveRoutine(
        @Header("Authorization") authorization: String,
        @Body activeRoutineRequest: ActiveRoutineRequest
    ): Response<StateRoutineResponse>

    /**
     * DESACTIVACION DE RUTINA
     */
    @DELETE("alarms/{id}")
    suspend fun deleteAlarm(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<StateRoutineResponse>


    /*
    * OBTENER ALARMA DE AMIGO
     */
    @GET("alarms/incoming/")
    suspend fun getIncomingAlarms(
        @Header("Authorization") authorization: String
    ): Response<List<NotificationItem.IncomingAlarm>>


    /**
     * DISPARO DE ALARMA
     */
    @PUT("alarms/{id}")
    suspend fun postTriggerAlarm(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<StateRoutineResponse>

    /**
     * AVISO DE FALSA ALARMA --> TODO
     */


    /**
     * OBTENER CONTACTOS
     */
    @GET("friends/")
    suspend fun getContacts(
        @Header("Authorization") authorization: String
    ): List<Contact> // TODO: wrap in response

    /**
     * OBTENER CONTACTO
     */
    @GET("friends/{id}")
    suspend fun getContact(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Contact

    /**
     * OBTENER SOLICITUDES DE AMISTAD
     */
    @GET("friendship-requests/to-accept/")
    suspend fun getFriendshipRequests(
        @Header("Authorization") authorization: String
    ): Response<List<NotificationItem.FriendRequest>>


    /**
     * ENVIAR SOLICITUD DE AMISTAD
     */
    @POST("friendship-requests/")
    suspend fun sendFriendRequest(
        @Header("Authorization") authorization: String,
        @Body friendshipRequestRequest: FriendshipRequestRequest
    ): Response<FriendshipRequestResponse>

    /**
     * ACEPTAR SOLICITUD DE AMISTAD
     */
    @PUT("friendship-requests/{id}")
    suspend fun acceptContact(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<FriendshipRequestResponse>

    /**
     * RECHAZAR SOLICITUD DE AMISTAD
     */
    @DELETE("friendship-requests/{id}")
    suspend fun declineContact(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<List<FriendshipRequestResponse>>

    /**
     * BORRAR CONTACTO
     */
    @DELETE("friends/{id}")
    suspend fun deleteContact(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<List<FriendResponse>>


    /**
     * CREATE RESET PASSWORD
     */
    @POST("users/password-reset")
    suspend fun postCreateResetPassword(
        @Body createResetPasswordRequest: CreateResetPasswordRequest
    ): Response<Int>

    /**
     * UPDATE RESET PASSWORD CONTACTOS
     */
    @PUT("users/password-reset")
    suspend fun putUpdateResetPassword(
        @Body updatePasswordRequest: UpdatePasswordRequest
    ): Response<String>


    @PUT("firebase_token/")
    suspend fun putFirebaseToken(
        @Header("Authorization") authorization: String,
        @Body updateTokenRequest: UpdateTokenRequest
    ): Response<FirebaseTokenUpdateResponse>


    @PUT("users/pin/{newPin}")
    fun updatePIN(s: String, newPin: String): Response<String>

    @PUT("users/public-key/")
    suspend fun putPublicKey(
        @Header("Authorization") authorization: String,
        @Body publicKey: PublicKeyRequest
    ): Response<PublicKeyRequest>

    @GET("users/public-key/{user_id}")
    suspend fun getPublicKey(
        @Header("Authorization") authorization: String,
        @Path("user_id") userId: String
    ): Response<PublicKeyRequest>

    @POST("alarms/sensible-data/")
    suspend fun postAlarmSensibleData(
        @Header("Authorization") authorization: String,
        @Body alarmSensibleDataPost: AlarmSensibleDataPost
    ): Response<StateRoutineResponse>

    @GET("alarms/{alarm_id}/user-live-data")
    suspend fun getAlarmUserLiveData(
        @Header("Authorization") authorization: String,
        @Path("alarm_id") alarmId: String,
        @Query("last_received") lastReceived: String?
    ): Response<List<EncryptedUserLiveDataPost>>


    @POST("alarms/user-live-data/")
    suspend fun postAlarmUserLiveData(
        @Header("Authorization") authorization: String,
        @Body encryptedUserLiveDataPost: EncryptedUserLiveDataPost
    ): Response<StateRoutineResponse>

    @PUT("alarms/{alarm_id}/seen")
    suspend fun putSeenAlarm(
        @Header("Authorization") authorization: String,
        @Path("alarm_id") alarmId: String
    )


    @GET("alarms/{alarm_id}/seen")
    suspend fun getSeenAlarms(
        @Header("Authorization") authorization: String,
        @Path("alarm_id") alarmId: String
    ): Response<ViewedAlarmsResponse>

}

/**
 * A public Api object that exposes the lazy-initialized Retrofit service
 */
object ServerApi {
    val retrofitService: ServerApiService by lazy { retrofit.create(ServerApiService::class.java) }
}
