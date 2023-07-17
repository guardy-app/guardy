package com.guardy.guardyapp.model.usuario

import com.squareup.moshi.Json

data class Usuario(
                                val name: String,
                                var lastName: String,
    @Json(name = "email")       var mail: String,
    @Json(name = "password")    var password: String
) {
    private val id: Int? = null

}