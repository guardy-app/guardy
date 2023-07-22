package com.guardy.guardyapp.model.usuario

data class Usuario(
    val id : String,
    val name: String,
    val lastName: String,
    val mail: String,
    var password: String
) {
    private var token : String? = null
    private var isLogged : Boolean? = null



    fun asignarToken(token : String){
        this.token = token
    }

    fun logear(){
        this.isLogged = true
    }

    fun deslogear(){
        this.isLogged = false
        this.token = null
    }


}