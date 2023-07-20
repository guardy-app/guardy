package com.guardy.guardyapp.model.repositorios

import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.usuario.Usuario
import kotlinx.coroutines.launch
import java.util.UUID

object RepoUsuarios {
    var usuarios : MutableList<Usuario> = mutableListOf()

    init {
        agregarUsuario(usuario = Usuario("1000","a","a","a","a"))
    }

    fun verificarCredenciales(mail: String, password: String): Boolean {
        return usuarios.any { it.mail == mail && it.password == password }
    }

    fun existeElUsuario(mail: String) : Boolean{
        return usuarios.map { usuario: Usuario -> usuario.mail }.contains(mail)
    }

    fun agregarUsuario(usuario: Usuario){
        usuarios.add(usuario)
    }

    fun getUsuario(id : Int) : Usuario{
        return usuarios.filter { id -> id.equals(id) }.get(0)
    }

}