package cl.esucar.avances.entrega

/** Estado de un hito (etapa) para un estudiante. */
data class Entrega(
    val id: Long,
    val etapa: String,
    val autorId: Long,
    val autorNombre: String,
    /** EN_DESARROLLO, ENVIADO o APROBADO. */
    val estado: String,
    val retroalimentacion: String,
    val revisor: String,
    val actualizado: Long,
)

object Estados {
    const val EN_DESARROLLO = "EN_DESARROLLO"
    const val ENVIADO = "ENVIADO"
    const val APROBADO = "APROBADO"
    val TODOS = listOf(EN_DESARROLLO, ENVIADO, APROBADO)
}
