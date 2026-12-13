package cl.esucar.avances.seguridad

import cl.esucar.avances.web.ApiException
import org.springframework.context.annotation.Configuration
import org.springframework.core.MethodParameter
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

/**
 * Autenticación: todo endpoint que recibe un parámetro de tipo [UsuarioSesion] exige
 * el encabezado "Authorization: Bearer <token>". Este servicio no consulta la base de
 * usuarios: confía en los datos firmados dentro del token.
 */
@Configuration
class SesionResolver(private val tokens: TokenService) : HandlerMethodArgumentResolver, WebMvcConfigurer {

    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(this)
    }

    override fun supportsParameter(parameter: MethodParameter) = parameter.parameterType == UsuarioSesion::class.java

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?,
    ): UsuarioSesion {
        val partes = webRequest.getHeader(HttpHeaders.AUTHORIZATION).orEmpty().split(" ")
        val token = partes.getOrNull(1)
        if (partes[0] != "Bearer" || token.isNullOrEmpty()) {
            throw ApiException(HttpStatus.UNAUTHORIZED, "Falta el token de sesión.")
        }
        return tokens.usuarioDelToken(token)
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "Sesión inválida o vencida. Inicia sesión nuevamente.")
    }
}

/** Autorización por rol: responde 403 si el usuario no tiene uno de los roles indicados. */
fun UsuarioSesion.exigirRol(vararg roles: String) {
    if (rol !in roles) throw ApiException(HttpStatus.FORBIDDEN, "Tu rol no tiene permiso para esta acción.")
}
