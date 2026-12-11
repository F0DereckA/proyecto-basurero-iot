package cl.inacap.proyectobasurero

import java.security.MessageDigest

object Seguridad {

    /**
     * Cifra una contraseña en texto plano utilizando el algoritmo criptográfico SHA-256
     * conforme a los lineamientos de seguridad de la norma ISO/IEC 27400.
     */
    fun cifrarSHA256(textoPlano: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(textoPlano.trim().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
