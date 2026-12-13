package cl.esucar.usuarios.web

import cl.esucar.usuarios.seguridad.exigirRol
import cl.esucar.usuarios.usuario.Roles
import cl.esucar.usuarios.usuario.Sesion
import cl.esucar.usuarios.usuario.Usuario
import cl.esucar.usuarios.usuario.UsuarioPublico
import cl.esucar.usuarios.usuario.UsuarioService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** Perfil propio y gestión de cuentas. El parámetro [Usuario] exige el token (ver SesionResolver). */
@RestController
@RequestMapping("/api/usuarios")
class UsuarioController(private val usuarios: UsuarioService) {

    // ---------- Perfil propio ----------

    @GetMapping("/me")
    fun yo(usuario: Usuario): UsuarioPublico = usuario.publico()

    @PutMapping("/me")
    fun actualizarPerfil(usuario: Usuario, @RequestBody(required = false) body: PerfilRequest?): Sesion =
        usuarios.actualizarPerfil(usuario, body?.nombre, body?.email)

    @PutMapping("/me/password")
    fun cambiarPassword(usuario: Usuario, @RequestBody(required = false) body: PasswordRequest?): Mensaje {
        usuarios.cambiarPassword(usuario, body?.actual, body?.nueva)
        return Mensaje("Contraseña cambiada.")
    }

    // ---------- Gestión de usuarios ----------

    @GetMapping
    fun listar(usuario: Usuario, @RequestParam(required = false) rol: String?): List<UsuarioPublico> {
        usuario.exigirRol(Roles.ADMINISTRADOR, Roles.COORDINADOR)
        return usuarios.listar(rol)
    }

    @PutMapping("/{id}/rol")
    fun cambiarRol(usuario: Usuario, @PathVariable id: String, @RequestBody(required = false) body: RolRequest?): UsuarioPublico {
        usuario.exigirRol(Roles.ADMINISTRADOR)
        return usuarios.cambiarRol(usuario, idDeRuta(id), body?.rol)
    }

    @DeleteMapping("/{id}")
    fun eliminar(usuario: Usuario, @PathVariable id: String): ResponseEntity<Void> {
        usuario.exigirRol(Roles.ADMINISTRADOR)
        usuarios.eliminar(usuario, idDeRuta(id))
        return ResponseEntity.noContent().build()
    }
}
