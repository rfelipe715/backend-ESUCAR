package cl.esucar.avances.web

// Cuerpos de las peticiones. Todos los campos son opcionales para que la validación
// del servicio responda con el mismo mensaje que la versión Node.js cuando falta alguno.
data class NuevoAvanceRequest(val etapa: String? = null, val texto: String? = null)

/** El estudiante envía "texto"; profesor o coordinador envían "comentario". */
data class ActualizarAvanceRequest(val texto: String? = null, val comentario: String? = null)

data class EstadoRequest(val estado: String? = null)
data class RevisionRequest(val estado: String? = null, val retroalimentacion: String? = null)

/** Convierte el {id} de la ruta; un valor no numérico se trata como "no encontrado", igual que en Node.js. */
fun idDeRuta(valor: String): Long? = valor.trim().toLongOrNull()
