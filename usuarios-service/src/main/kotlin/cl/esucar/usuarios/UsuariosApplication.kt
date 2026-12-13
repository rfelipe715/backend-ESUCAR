package cl.esucar.usuarios

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/** Microservicio de usuarios: registro, inicio de sesión, recuperación de contraseña, perfil y roles. */
@SpringBootApplication
@ConfigurationPropertiesScan
class UsuariosApplication

fun main(args: Array<String>) {
    runApplication<UsuariosApplication>(*args)
}
