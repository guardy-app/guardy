package com.guardy.guardyapp.model.user

import androidx.annotation.Nullable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "users")
data class User(

    @PrimaryKey
    @ColumnInfo(name = "id")
    val id : Int = 1,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "lastName")
    val lastName: String,
    @ColumnInfo(name = "mail")
    val mail: String,
    @ColumnInfo(name = "token")
    @Nullable
    var token : String?
) {

    fun asignarToken(token : String){
        this.token = token
    }

    fun isLogged() : Boolean{
        return this.token!=null
    }

    fun deslogear(){
        this.token = null
    }


}
