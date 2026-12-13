package cl.esucar.usuarios.web

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.NoHandlerFoundException
import org.springframework.web.servlet.resource.NoResourceFoundException

/**
 * Todas las respuestas de error tienen la forma {"error": "mensaje"}:
 * la app Android lee ese campo para mostrar el mensaje al usuario.
 */
@RestControllerAdvice
class ErrorHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    private fun error(status: HttpStatus, mensaje: String) =
        ResponseEntity.status(status).body(mapOf("error" to mensaje))

    @ExceptionHandler(ApiException::class)
    fun negocio(e: ApiException) = error(e.status, e.message)

    @ExceptionHandler(HttpMessageNotReadableException::class, HttpMediaTypeNotSupportedException::class)
    fun jsonInvalido() = error(HttpStatus.BAD_REQUEST, "El cuerpo debe ser JSON válido.")

    @ExceptionHandler(
        NoResourceFoundException::class,
        NoHandlerFoundException::class,
        HttpRequestMethodNotSupportedException::class,
    )
    fun rutaNoEncontrada() = error(HttpStatus.NOT_FOUND, "Ruta no encontrada.")

    @ExceptionHandler(Exception::class)
    fun inesperado(e: Exception): ResponseEntity<Map<String, String>> {
        log.error("Error no controlado", e)
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor.")
    }
}
