package cl.inacap.proyectobasurero

import java.io.Serializable

data class Usuario(
    val nombre: String = "",
    val email: String = "",
    val tipo: String = "",
    val contraseña: String = "",
    val rut: String = "",
    val apellido: String = ""
) : Serializable
