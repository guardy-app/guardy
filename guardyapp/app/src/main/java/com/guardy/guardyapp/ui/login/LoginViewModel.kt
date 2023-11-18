package com.guardy.guardyapp.ui.login

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.data.GuardyTransactionResult
import com.guardy.guardyapp.data.TokenManager
import com.guardy.guardyapp.data.daos.UserDao
import com.guardy.guardyapp.model.User
import com.guardy.guardyapp.network.ServerApi
import com.guardy.guardyapp.network.login.LoginResponse
import com.guardy.guardyapp.network.security.PublicKeyRequest
import com.guardy.guardyapp.utils.CryptoUtils
import com.guardy.guardyapp.utils.KeystoreUtils
import kotlinx.coroutines.launch
import okhttp3.RequestBody
import retrofit2.Response
import java.security.KeyPair

class LoginViewModel(private val userDao: UserDao) : ViewModel() {

    private val _loginResult = MutableLiveData<GuardyTransactionResult<User>>()
    val loginResult: LiveData<GuardyTransactionResult<User>> = _loginResult

    private suspend fun upsertUser(user: User) {
        userDao.upsert(user)
    }

    private suspend fun validateLoginWithBackend(
        mail: String, password: String
    ): Response<LoginResponse> {
        return ServerApi.retrofitService.postLogin(
            RequestBody.create(null, mail),
            RequestBody.create(null, password)
        )
    }

    fun login(mail: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica

        // TODO: esto es solo temporario
        if (mail.startsWith("admin")) {
            viewModelScope.launch {
                val dummyId = mail
                val user = User(dummyId, "", "", "", "")
                upsertUser(user)
                TokenManager.saveToken(dummyId)
                TokenManager.saveUserId(dummyId)
                TokenManager.setDebugMode(true)

                _loginResult.value = GuardyTransactionResult.Success(user)
            }
            return
        }

        _loginResult.value = GuardyTransactionResult.Loading("")
        viewModelScope.launch {
            try {
                val loginResponse = validateLoginWithBackend(mail, password)
                if (loginResponse.isSuccessful) {
                    val body = loginResponse.body()!!
                    val user =
                        User(body.id, body.firstName, body.lastName, body.bornDate, body.email)
                    upsertUser(user)
                    TokenManager.saveToken(body.accessToken)
                    TokenManager.saveUserId(body.id)
                    TokenManager.setDebugMode(false)
                    generatePublicKey(body.id)
                    TokenManager.putFirebaseTokenToServer() // maybe not needed here?
                    _loginResult.value = GuardyTransactionResult.Success(user)


                } else {
                    if (loginResponse.code() == 401) {
                        _loginResult.value =
                            GuardyTransactionResult.UserError("Email o contarseña incorrectos")
                    } else {
                        _loginResult.value =
                            GuardyTransactionResult.Error(Exception("Ocurrió un error y no se pudo iniciar sesión, intentá de nuevo"))

                    }

                }
            } catch (e: Exception) {
                _loginResult.value = GuardyTransactionResult.Error(e)
                e.printStackTrace()
            }
        }

    }

    private suspend fun generatePublicKey(userId: String) {

        val keyStoreUtils = KeystoreUtils()

        Log.d("LoginViewModel", "Checking if key pair exists for user $userId")

        val keyPair: KeyPair? = try {
            if (!keyStoreUtils.keyPairExists(userId)) {
                Log.d("LoginViewModel", "Generating key pair for user $userId")
                keyStoreUtils.generateKeyPair(userId)
            }
            keyStoreUtils.loadKeyPair(userId)
        } catch (e: Exception) {
            Log.d("LoginViewModel", "Failed to load key pair: $e")
            keyStoreUtils.generateKeyPair(userId)
            keyStoreUtils.loadKeyPair(userId)
        }

        val publicKey = keyPair?.public ?: throw Exception("Failed to load public key")
        Log.d("LoginViewModel", "Public key: $publicKey") // TODO: remove this, only for debugging

        val s = CryptoUtils.publicKeyToBase64(publicKey)
        val request = PublicKeyRequest(s)
        val response = ServerApi.retrofitService.putPublicKey(
            "Bearer ${TokenManager.getToken().toString()}",
            request
        )

        Log.d("LoginViewModel", "Response: $response")

    }

}

class LoginViewModelFactory(private val userDao: UserDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST") return LoginViewModel(userDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}