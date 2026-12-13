package cl.esucar.usuarios.web

import com.fasterxml.jackson.annotation.JsonInclude

// Cuerpos de las peticiones. Todos los campos son opcionales para que la validación
// del servicio responda con el mismo mensaje que la versión Node.js cuando falta alguno.
data class RegistroRequest(val nombre: String? = null, val email: String? = null, val password: String? = null)
data class LoginRequest(val email: String? = null, val password: String? = null)
data class RecuperarRequest(val email: String? = null)
data class RestablecerRequest(val email: String? = null, val codigo: String? = null, val password: String? = null)
data class PerfilRequest(val nombre: String? = null, val email: String? = null)
data class PasswordRequest(val actual: String? = null, val nueva: String? = null)
data class RolRequest(val rol: String? = null)

data class Mensaje(val mensaje: String)

/** El código solo aparece en la respuesta cuando RETURN_RESET_CODE=true y el correo existe. */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class RecuperarResponse(val mensaje: String, val codigo: String?)

/** Convierte el {id} de la ruta; un valor no numérico se trata como "no encontrado", igual que en Node.js. */
fun idDeRuta(valor: String): Long? = valor.trim().toLongOrNull()
