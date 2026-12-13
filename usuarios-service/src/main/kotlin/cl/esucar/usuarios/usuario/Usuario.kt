package cl.esucar.usuarios.usuario

/** Roles del sistema. Toda cuenta registrada desde la app parte como ESTUDIANTE. */
object Roles {
    const val ESTUDIANTE = "ESTUDIANTE"
    const val PROFESOR = "PROFESOR"
    const val COORDINADOR = "COORDINADOR"
    const val ADMINISTRADOR = "ADMINISTRADOR"
    val TODOS = listOf(ESTUDIANTE, PROFESOR, COORDINADOR, ADMINISTRADOR)
}

/** Fila de la tabla usuarios. Las fechas son milisegundos desde 1970 (igual que Date.now()). */
data class Usuario(
    val id: Long,
    val nombre: String,
    val email: String,
    val passwordHash: String,
    val rol: String,
    val resetHash: String?,
    val resetExpira: Long?,
    val creado: Long,
    val actualizado: Long,
) {
    /** Datos que se pueden mostrar: nunca incluye el hash de la contraseña. */
    fun publico() = UsuarioPublico(id, nombre, email, rol, creado)
}

data class UsuarioPublico(val id: Long, val nombre: String, val email: String, val rol: String, val creado: Long)
