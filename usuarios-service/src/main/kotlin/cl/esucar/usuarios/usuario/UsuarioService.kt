package cl.esucar.usuarios.usuario

import cl.esucar.usuarios.config.EsucarProperties
import cl.esucar.usuarios.seguridad.TokenService
import cl.esucar.usuarios.web.ApiException
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service
import java.security.SecureRandom

/** Sesión que se entrega al registrarse, iniciar sesión o modificar el perfil. */
data class Sesion(val token: String, val usuario: UsuarioPublico)

@Service
class UsuarioService(
    private val repo: UsuarioRepository,
    private val tokens: TokenService,
    private val props: EsucarProperties,
) {
    private val bcrypt = BCryptPasswordEncoder(10)
    private val bcryptCodigo = BCryptPasswordEncoder(8)
    private val azar = SecureRandom()
    private val seisDigitos = Regex("^\\d{6}$")

    private fun ahora() = System.currentTimeMillis()
    private fun problema(mensaje: String?) {
        if (mensaje != null) throw ApiException(HttpStatus.BAD_REQUEST, mensaje)
    }
    private fun sesion(u: Usuario) = Sesion(tokens.emitir(u), u.publico())
    private fun buscar(id: Long) = repo.porId(id) ?: throw ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado.")

    // ---------- Autenticación ----------

    fun registrar(nombre: String?, email: String?, password: String?): Sesion {
        problema(Validaciones.nombre(nombre) ?: Validaciones.email(email) ?: Validaciones.password(password))
        val correo = Validaciones.normalizarEmail(email)
        if (repo.existeEmail(correo)) throw ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con este correo.")
        // Toda cuenta nueva parte como ESTUDIANTE; solo un administrador puede asignar otro rol.
        val id = repo.insertar(nombre!!.trim(), correo, bcrypt.encode(password)!!, Roles.ESTUDIANTE, ahora())
        return sesion(buscar(id))
    }

    fun login(email: String?, password: String?): Sesion {
        val usuario = repo.porEmail(Validaciones.normalizarEmail(email))
        if (usuario == null || password == null || !bcrypt.matches(password, usuario.passwordHash)) {
            throw ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.")
        }
        return sesion(usuario)
    }

    /**
     * Genera un código de 6 dígitos válido por 15 minutos. Responde lo mismo exista o no el correo,
     * para no revelar qué cuentas están registradas. Devuelve el código solo si RETURN_RESET_CODE=true.
     */
    fun recuperar(email: String?): String? {
        problema(Validaciones.email(email))
        val usuario = repo.porEmail(Validaciones.normalizarEmail(email)) ?: return null
        val codigo = azar.nextInt(1_000_000).toString().padStart(6, '0')
        repo.guardarCodigoRecuperacion(usuario.id, bcryptCodigo.encode(codigo)!!, ahora() + QUINCE_MINUTOS)
        return codigo.takeIf { props.returnResetCode }
    }

    fun restablecer(email: String?, codigo: String?, password: String?) {
        problema(Validaciones.email(email) ?: Validaciones.password(password))
        val usuario = repo.porEmail(Validaciones.normalizarEmail(email))
        val valido = usuario != null && usuario.resetHash != null &&
            (usuario.resetExpira ?: 0) > ahora() &&
            codigo != null && seisDigitos.matches(codigo) &&
            bcryptCodigo.matches(codigo, usuario.resetHash)
        if (!valido) throw ApiException(HttpStatus.BAD_REQUEST, "El código no es válido o ya venció.")
        repo.restablecerPassword(usuario!!.id, bcrypt.encode(password)!!, ahora())
    }

    // ---------- Perfil propio ----------

    /** Los campos que no vienen se mantienen. Entrega un token nuevo porque nombre y correo viajan en él. */
    fun actualizarPerfil(actual: Usuario, nombre: String?, email: String?): Sesion {
        val nuevoNombre = nombre ?: actual.nombre
        val nuevoEmail = email ?: actual.email
        problema(Validaciones.nombre(nuevoNombre) ?: Validaciones.email(nuevoEmail))
        val correo = Validaciones.normalizarEmail(nuevoEmail)
        val otro = repo.porEmail(correo)
        if (otro != null && otro.id != actual.id) throw ApiException(HttpStatus.CONFLICT, "Ese correo ya pertenece a otra cuenta.")
        repo.actualizarPerfil(actual.id, nuevoNombre.trim(), correo, ahora())
        return sesion(buscar(actual.id))
    }

    fun cambiarPassword(actual: Usuario, passwordActual: String?, nueva: String?) {
        if (passwordActual == null || !bcrypt.matches(passwordActual, actual.passwordHash)) {
            throw ApiException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta.")
        }
        problema(Validaciones.password(nueva))
        repo.cambiarPassword(actual.id, bcrypt.encode(nueva)!!, ahora())
    }

    // ---------- Gestión de usuarios ----------

    fun listar(rol: String?): List<UsuarioPublico> {
        val filtro = rol?.takeIf { it.isNotEmpty() }
        if (filtro != null && filtro !in Roles.TODOS) throw ApiException(HttpStatus.BAD_REQUEST, "Rol desconocido.")
        return repo.listar(filtro).map { it.publico() }
    }

    fun cambiarRol(admin: Usuario, id: Long?, rol: String?): UsuarioPublico {
        if (rol !in Roles.TODOS) {
            throw ApiException(HttpStatus.BAD_REQUEST, "El rol debe ser uno de: ${Roles.TODOS.joinToString(", ")}.")
        }
        val usuario = id?.let { repo.porId(it) } ?: throw ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado.")
        if (usuario.id == admin.id && rol != Roles.ADMINISTRADOR) {
            throw ApiException(HttpStatus.BAD_REQUEST, "No puedes quitarte tu propio rol de administrador.")
        }
        repo.cambiarRol(usuario.id, rol!!, ahora())
        return buscar(usuario.id).publico()
    }

    fun eliminar(admin: Usuario, id: Long?) {
        if (id == admin.id) throw ApiException(HttpStatus.BAD_REQUEST, "No puedes eliminar tu propia cuenta.")
        if (id == null || !repo.eliminar(id)) throw ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado.")
    }

    /** Crea una cuenta por rol (si no existe) para poder demostrar los privilegios en la defensa. */
    fun sembrarDemo(password: String) {
        val demo = listOf(
            Triple("Administrador ESUCAR", "admin@esucar.cl", Roles.ADMINISTRADOR),
            Triple("Coordinación Académica", "coordinador@esucar.cl", Roles.COORDINADOR),
            Triple("Profesor Guía Demo", "profesor@esucar.cl", Roles.PROFESOR),
            Triple("Estudiante Demo", "estudiante@esucar.cl", Roles.ESTUDIANTE),
        )
        for ((nombre, email, rol) in demo) {
            if (!repo.existeEmail(email)) repo.insertar(nombre, email, bcrypt.encode(password)!!, rol, ahora())
        }
    }

    private companion object {
        const val QUINCE_MINUTOS = 15 * 60 * 1000L
    }
}
