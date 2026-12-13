package cl.esucar.avances.seguridad

/** Usuario autenticado, tomado del token que emitió usuarios-service. */
data class UsuarioSesion(val id: Long, val nombre: String, val email: String, val rol: String) {
    val esDocente get() = rol in Roles.DOCENTES
}

object Roles {
    const val ESTUDIANTE = "ESTUDIANTE"
    const val PROFESOR = "PROFESOR"
    const val COORDINADOR = "COORDINADOR"
    const val ADMINISTRADOR = "ADMINISTRADOR"

    /** Roles que ven los avances y entregas de todos los estudiantes. */
    val DOCENTES = listOf(PROFESOR, COORDINADOR, ADMINISTRADOR)
}
