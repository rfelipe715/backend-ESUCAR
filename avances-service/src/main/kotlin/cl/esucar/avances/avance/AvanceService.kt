package cl.esucar.avances.avance

import cl.esucar.avances.entrega.EntregaRepository
import cl.esucar.avances.seguridad.Roles
import cl.esucar.avances.seguridad.UsuarioSesion
import cl.esucar.avances.web.ApiException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service

/** Etapa del Trabajo de Título: letras, números, guion y guion bajo (máximo 40). */
val ETAPA = Regex("^[a-z0-9_-]{1,40}$", RegexOption.IGNORE_CASE)

@Service
class AvanceService(private val avances: AvanceRepository, private val entregas: EntregaRepository) {

    private fun ahora() = System.currentTimeMillis()

    private fun validarTexto(texto: String?): String {
        val v = texto.orEmpty().trim()
        if (v.length !in 3..500) throw ApiException(HttpStatus.BAD_REQUEST, "El avance debe tener entre 3 y 500 caracteres.")
        return v
    }

    /** El estudiante solo puede ver sus propios avances; para él, los ajenos "no existen". */
    private fun visible(u: UsuarioSesion, id: Long?): Avance {
        val a = id?.let { avances.porId(it) }
        if (a == null || (!u.esDocente && a.autorId != u.id)) throw ApiException(HttpStatus.NOT_FOUND, "Avance no encontrado.")
        return a
    }

    /** READ: el estudiante ve solo los suyos; los docentes ven todos. */
    fun listar(u: UsuarioSesion, etapa: String?, pendientes: String?): List<Avance> {
        val filtro = etapa?.takeIf { it.isNotEmpty() }
        if (filtro != null && !ETAPA.matches(filtro)) throw ApiException(HttpStatus.BAD_REQUEST, "Etapa inválida.")
        return avances.listar(autorId = if (u.esDocente) null else u.id, etapa = filtro, soloPendientes = pendientes == "true")
    }

    fun detalle(u: UsuarioSesion, id: Long?): Avance = visible(u, id)

    /** CREATE: solo estudiantes registran avances. */
    fun crear(u: UsuarioSesion, etapa: String?, texto: String?): Avance {
        if (etapa == null || !ETAPA.matches(etapa)) throw ApiException(HttpStatus.BAD_REQUEST, "Etapa inválida.")
        val id = avances.insertar(etapa, validarTexto(texto), u.id, u.nombre, u.email, ahora())
        return avances.porId(id)!!
    }

    /** UPDATE: el autor edita el texto; profesor o coordinador escriben el comentario de revisión. */
    fun actualizar(u: UsuarioSesion, id: Long?, texto: String?, comentario: String?): Avance {
        val a = visible(u, id)
        when (u.rol) {
            Roles.ESTUDIANTE -> {
                if (a.revisado) throw ApiException(HttpStatus.CONFLICT, "El avance ya fue revisado y no se puede editar.")
                avances.actualizarTexto(a.id, validarTexto(texto), ahora())
            }
            Roles.PROFESOR, Roles.COORDINADOR -> {
                val c = comentario.orEmpty().trim()
                if (c.length !in 3..1000) throw ApiException(HttpStatus.BAD_REQUEST, "El comentario debe tener entre 3 y 1000 caracteres.")
                avances.comentar(a.id, c, u.nombre, ahora())
            }
            else -> throw ApiException(HttpStatus.FORBIDDEN, "El administrador gestiona cuentas, no revisa avances.")
        }
        return avances.porId(a.id)!!
    }

    /** DELETE: el autor (si aún no fue revisado) o un administrador. */
    fun eliminar(u: UsuarioSesion, id: Long?) {
        val a = id?.let { avances.porId(it) }
        val esAutor = a != null && a.autorId == u.id
        if (a == null || (!esAutor && !u.esDocente)) throw ApiException(HttpStatus.NOT_FOUND, "Avance no encontrado.")
        if (u.rol != Roles.ADMINISTRADOR && !esAutor) {
            throw ApiException(HttpStatus.FORBIDDEN, "Solo el autor o un administrador pueden eliminar avances.")
        }
        if (u.rol == Roles.ESTUDIANTE && a.revisado) {
            throw ApiException(HttpStatus.CONFLICT, "El avance ya fue revisado y no se puede eliminar.")
        }
        avances.eliminar(a.id)
    }

    /** Resumen general para coordinación y docentes. */
    fun resumen() = Resumen(
        total = avances.total(),
        sinRevisar = avances.sinRevisar(),
        porEtapa = avances.conteoPorEtapa(),
        porEstudiante = avances.conteoPorEstudiante(),
        entregas = entregas.conteoPorEstado(),
    )
}
