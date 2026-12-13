package cl.esucar.usuarios.seguridad

import cl.esucar.usuarios.config.EsucarProperties
import cl.esucar.usuarios.usuario.Usuario
import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant

/**
 * Emite y valida el token JWT (HS256, 8 horas). avances-service lo valida con el mismo secreto,
 * por eso el token lleva nombre, email y rol además del id (sub).
 */
@Service
class TokenService(props: EsucarProperties) {
    private val algoritmo = Algorithm.HMAC256(props.jwtSecret)
    private val verificador = JWT.require(algoritmo).build()

    fun emitir(usuario: Usuario): String {
        val ahora = Instant.now()
        return JWT.create()
            .withSubject(usuario.id.toString())
            .withClaim("nombre", usuario.nombre)
            .withClaim("email", usuario.email)
            .withClaim("rol", usuario.rol)
            .withIssuedAt(ahora)
            .withExpiresAt(ahora.plus(Duration.ofHours(8)))
            .sign(algoritmo)
    }

    /** Devuelve el id del usuario del token, o null si el token es inválido o venció. */
    fun idDelToken(token: String): Long? = try {
        val sub = verificador.verify(token).getClaim("sub")
        // Acepta el id como número (tokens de la versión Node.js) o como texto.
        sub.asLong() ?: sub.asString()?.toLongOrNull()
    } catch (_: JWTVerificationException) {
        null
    }
}
