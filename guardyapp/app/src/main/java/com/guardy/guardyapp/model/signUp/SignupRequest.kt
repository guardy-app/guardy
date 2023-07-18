package com.guardy.guardyapp.model.signUp

import com.squareup.moshi.Json

data class SignupRequest(@Json(name = "email")  var mail: String,
                    @Json(name = "password")    var password: String) {
}