package cl.esucar.avances.seguridad

import cl.esucar.avances.config.EsucarProperties
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import org.springframework.stereotype.Service

/** Valida el token JWT emitido por usuarios-service (mismo secreto compartido, HS256). */
@Service
class TokenService(props: EsucarProperties) {
    private val verificador = JWT.require(Algorithm.HMAC256(props.jwtSecret)).build()

    /** Devuelve el usuario del token, o null si el token es inválido o venció. */
    fun usuarioDelToken(token: String): UsuarioSesion? = try {
        val datos = verificador.verify(token)
        val sub = datos.getClaim("sub")
        // Acepta el id como número (tokens de la versión Node.js) o como texto.
        val id = sub.asLong() ?: sub.asString()?.toLongOrNull()
        id?.let {
            UsuarioSesion(
                id = it,
                nombre = datos.getClaim("nombre").asString().orEmpty(),
                email = datos.getClaim("email").asString().orEmpty(),
                rol = datos.getClaim("rol").asString().orEmpty(),
            )
        }
    } catch (_: JWTVerificationException) {
        null
    }
}
