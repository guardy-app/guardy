package com.guardy.guardyapp.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.user.TokenManager
import com.guardy.guardyapp.model.user.User
import com.guardy.guardyapp.model.user.UserDao
import com.guardy.guardyapp.network.ServerApi
import kotlinx.coroutines.launch
import okhttp3.RequestBody

class LoginViewModel(private val userDao: UserDao) : ViewModel() {

    private val user: LiveData<User> = userDao.getUser().asLiveData()

    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult


    /*
        fun login(mail: String, password: String) {
            // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
            // Verifica las credenciales con una base de datos o una API
            // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

            // Supongamos una lógica de autenticación básica
            if (RepoUsuarios.verificarCredenciales(mail,password)) {
                _loginResult.value = LoginResult.Success
            } else {
                _loginResult.value = LoginResult.Error("Credenciales inválidas")
            }
        }
    */

    /**
     * Inserts the new User into database.
     */
    fun addUser(name : String, lastName : String, mail : String, token : String) {
        val user = User(1,name,lastName,mail,token)
        insertUser(user)
    }

    /**
     * Launching a new coroutine to insert an user in a non-blocking way
     */
    private fun insertUser(user: User) {
        viewModelScope.launch {
            userDao.insert(user)
        }
    }

    /**
     * Retrieves the user
     */
    fun retrieveUser(): LiveData<User> {
        return userDao.getUser().asLiveData()
    }

    /**
     * Updates an existing Item in the database.
     */
    fun updateUser(
        id: Int,
        name: String,
        lastName: String,
        mail: String,
        token: String
    ) {
        val updatedUser =  User(1,name,lastName,mail,token)
        updateUser(updatedUser)
    }


    /**
     * Launching a new coroutine to update an item in a non-blocking way
     */
    private fun updateUser(user: User) {
        viewModelScope.launch {
            userDao.update(user)
        }
    }


    fun login(mail: String, password: String) {
        // Aquí puedes implementar la lógica de inicio de sesión y manejar el resultado
        // Verifica las credenciales con una base de datos o una API
        // Puedes utilizar corutinas, LiveData o cualquier otra técnica de manejo de asincronía

        // Supongamos una lógica de autenticación básica

        // TODO: esto es solo temporario
        if (mail == "admin"){
            if(!userExistsInDB()){
                addUser("sad","sadsa",mail,"sadasd")
            }else{
                val dummyToken = "adssdas"
                updateUser(1,"asdsa","asdsa",mail, dummyToken)
                TokenManager.saveToken(dummyToken)
            }
            _loginResult.value = LoginResult.Success
            return
        }

        if (mail.isNotEmpty() && password.isNotEmpty()) {
            viewModelScope.launch {
                try {
                    val response =
                        ServerApi.retrofitService.postLogin(RequestBody.create(null, mail),RequestBody.create(null, password))
                    _loginResult.value =
                        LoginResult.Error("Que codigo tira: ${response.code()}")
                    if (response.isSuccessful) {
                        if(!userExistsInDB()){
                            addUser("sad","sadsa",mail,response.body()!!.access_token)
                        }else{
                            updateUser(1,"asdsa","asdsa",mail, response.body()!!.access_token)
                        }
                        TokenManager.saveToken(response.body()!!.access_token)
                        _loginResult.value = LoginResult.Success
                    } else {
                        _loginResult.value =
                            LoginResult.Error("Credenciales inválidas")
                    }
                } catch (e: Exception) {
                    _loginResult.value = LoginResult.Error("Ha ocurrido un error con el servidor")
                }
            }
        } else {
            _loginResult.value = LoginResult.Error("Credenciales vacías")
        }


    }

    private fun userExistsInDB() : Boolean{
        return retrieveUser().value != null
    }


}

class LoginViewModelFactory(private val userDao: UserDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LoginViewModel(userDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

sealed class LoginResult {
    object Success : LoginResult()
    data class Error(val message: String) : LoginResult()
}