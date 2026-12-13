package cl.esucar.usuarios.web

import cl.esucar.usuarios.usuario.Sesion
import cl.esucar.usuarios.usuario.UsuarioService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class AuthController(private val usuarios: UsuarioService) {

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    fun registro(@RequestBody(required = false) body: RegistroRequest?): Sesion {
        val b = body ?: RegistroRequest()
        return usuarios.registrar(b.nombre, b.email, b.password)
    }

    @PostMapping("/login")
    fun login(@RequestBody(required = false) body: LoginRequest?): Sesion =
        usuarios.login(body?.email, body?.password)

    @PostMapping("/recuperar")
    fun recuperar(@RequestBody(required = false) body: RecuperarRequest?): RecuperarResponse {
        val codigo = usuarios.recuperar(body?.email)
        return RecuperarResponse("Si el correo está registrado, se generó un código de recuperación válido por 15 minutos.", codigo)
    }

    @PostMapping("/restablecer")
    fun restablecer(@RequestBody(required = false) body: RestablecerRequest?): Mensaje {
        usuarios.restablecer(body?.email, body?.codigo, body?.password)
        return Mensaje("Contraseña actualizada. Ya puedes iniciar sesión.")
    }
}
