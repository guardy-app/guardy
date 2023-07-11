package com.guardy.guardyapp.model.Usuario

object RepoUsuarios {
    var usuarios : MutableList<Usuario> = mutableListOf()


    fun verificarCredenciales(username: String, password: String): Boolean {
        return usuarios.any { it.username == username && it.password == password }
    }

    fun existeElUsuario(username: String) : Boolean{
        return usuarios.map { usuario: Usuario -> usuario.username }.contains(username)
    }

    fun agregarUsuario(usuario: Usuario){
        usuarios.add(usuario)
    }

    fun eliminarUsuario(usuario: Usuario){
        usuarios.remove(usuario)
    }

}