package cl.esucar.avances.avance

import com.fasterxml.jackson.annotation.JsonIgnore

/** Registro de la bitácora. Las fechas son milisegundos desde 1970 (igual que Date.now()). */
data class Avance(
    val id: Long,
    val etapa: String,
    val texto: String,
    val autorId: Long,
    val autorNombre: String,
    val autorEmail: String,
    /** Vacío mientras ningún docente lo haya revisado. */
    val comentario: String,
    val revisor: String,
    val creado: Long,
    val actualizado: Long,
) {
    @get:JsonIgnore
    val revisado get() = comentario.isNotEmpty()
}

data class ConteoEtapa(val etapa: String, val total: Int)
data class ConteoEstudiante(val autorId: Long, val autorNombre: String, val total: Int, val revisados: Int, val ultimo: Long)
data class ConteoEstado(val estado: String, val total: Int)

data class Resumen(
    val total: Int,
    val sinRevisar: Int,
    val porEtapa: List<ConteoEtapa>,
    val porEstudiante: List<ConteoEstudiante>,
    val entregas: List<ConteoEstado>,
)
