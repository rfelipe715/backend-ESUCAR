package cl.esucar.avances.web

import org.springframework.http.HttpStatus

/** Error de negocio que se responde como {"error": mensaje} con el código HTTP indicado. */
class ApiException(val status: HttpStatus, override val message: String) : RuntimeException(message)
