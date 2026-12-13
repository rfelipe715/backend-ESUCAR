package cl.esucar.usuarios.seguridad

import cl.esucar.usuarios.usuario.Usuario
import cl.esucar.usuarios.usuario.UsuarioRepository
import cl.esucar.usuarios.web.ApiException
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
 * Autenticación: todo endpoint que recibe un parámetro de tipo [Usuario] exige
 * el encabezado "Authorization: Bearer <token>" y recibe la cuenta dueña del token.
 */
@Configuration
class SesionResolver(
    private val tokens: TokenService,
    private val usuarios: UsuarioRepository,
) : HandlerMethodArgumentResolver, WebMvcConfigurer {

    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(this)
    }

    override fun supportsParameter(parameter: MethodParameter) = parameter.parameterType == Usuario::class.java

    override fun resolveArgument(
        parameter: MethodParameter,
        mavContainer: ModelAndViewContainer?,
        webRequest: NativeWebRequest,
        binderFactory: WebDataBinderFactory?,
    ): Usuario {
        val partes = webRequest.getHeader(HttpHeaders.AUTHORIZATION).orEmpty().split(" ")
        val token = partes.getOrNull(1)
        if (partes[0] != "Bearer" || token.isNullOrEmpty()) {
            throw ApiException(HttpStatus.UNAUTHORIZED, "Falta el token de sesión.")
        }
        val id = tokens.idDelToken(token)
            ?: throw ApiException(HttpStatus.UNAUTHORIZED, "Sesión inválida o vencida. Inicia sesión nuevamente.")
        return usuarios.porId(id) ?: throw ApiException(HttpStatus.UNAUTHORIZED, "La cuenta ya no existe.")
    }
}

/** Autorización por rol: responde 403 si el usuario no tiene uno de los roles indicados. */
fun Usuario.exigirRol(vararg roles: String) {
    if (rol !in roles) throw ApiException(HttpStatus.FORBIDDEN, "Tu rol no tiene permiso para esta acción.")
}
