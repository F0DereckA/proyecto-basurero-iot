package cl.inacap.proyectobasurero

data class Datos(
    val descripcion: String = "",
    val distancia: String = "",
    val fecha: String = "",
    val hora: String = ""
) {
    override fun toString(): String {
        return "Descripcion: $descripcion\nDistancia: $distancia cm\nFecha: $fecha\nHora: $hora"
    }
}
