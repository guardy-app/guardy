package com.guardy.guardyapp.model.repositorios

import androidx.lifecycle.viewModelScope
import com.guardy.guardyapp.model.usuario.Usuario
import kotlinx.coroutines.launch

object RepoUsuarios {
    var usuarios : MutableList<Usuario> = mutableListOf()

    init {
        agregarUsuario(usuario = Usuario("a","a","a","a"))
    }

    fun verificarCredenciales(mail: String, password: String): Boolean {
        return usuarios.any { it.mail == mail && it.password == password }
    }

    fun existeElUsuario(mail: String) : Boolean{
        return usuarios.map { usuario: Usuario -> usuario.mail }.contains(mail)
    }

    fun existeElUsuarioEnElServer(mail: String) : Boolean{
        return usuarios.map { usuario: Usuario -> usuario.mail }.contains(mail)
    }


    fun agregarUsuario(usuario: Usuario){
        usuarios.add(usuario)
    }

}