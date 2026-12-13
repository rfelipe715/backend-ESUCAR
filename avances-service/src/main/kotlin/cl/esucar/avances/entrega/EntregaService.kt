package cl.esucar.avances.entrega

import cl.esucar.avances.avance.ETAPA
import cl.esucar.avances.seguridad.UsuarioSesion
import cl.esucar.avances.web.ApiException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service

/** Resultado del envío: indica si la entrega se creó (201) o ya existía y se reenvió (200). */
data class Envio(val entrega: Entrega, val creada: Boolean)

@Service
class EntregaService(private val entregas: EntregaRepository) {

    private fun ahora() = System.currentTimeMillis()

    /** Estudiante: solo sus entregas. Docentes: todas. */
    fun listar(u: UsuarioSesion, estado: String?): List<Entrega> {
        val filtro = estado?.takeIf { it.isNotEmpty() }
        if (filtro != null && filtro !in Estados.TODOS) throw ApiException(HttpStatus.BAD_REQUEST, "Estado inválido.")
        return entregas.listar(autorId = if (u.esDocente) null else u.id, estado = filtro)
    }

    /** El estudiante registra el envío de un hito (crea o actualiza su entrega de esa etapa). */
    fun enviar(u: UsuarioSesion, etapa: String, estado: String?): Envio {
        if (!ETAPA.matches(etapa)) throw ApiException(HttpStatus.BAD_REQUEST, "Etapa inválida.")
        if (estado != Estados.ENVIADO) throw ApiException(HttpStatus.BAD_REQUEST, "El estudiante solo puede registrar el estado ENVIADO.")
        val actual = entregas.porAutorYEtapa(u.id, etapa)
        if (actual?.estado == Estados.APROBADO) throw ApiException(HttpStatus.CONFLICT, "Este hito ya fue aprobado.")
        if (actual != null) {
            entregas.reenviar(actual.id, u.nombre, ahora())
            return Envio(entregas.porId(actual.id)!!, creada = false)
        }
        val id = entregas.insertarEnviada(etapa, u.id, u.nombre, ahora())
        return Envio(entregas.porId(id)!!, creada = true)
    }

    /** Profesor o coordinador aprueban o devuelven un hito enviado. */
    fun revisar(u: UsuarioSesion, id: Long?, estado: String?, retroalimentacion: String?): Entrega {
        val e = id?.let { entregas.porId(it) } ?: throw ApiException(HttpStatus.NOT_FOUND, "Entrega no encontrada.")
        if (e.estado != Estados.ENVIADO) throw ApiException(HttpStatus.CONFLICT, "Solo se pueden revisar hitos en estado ENVIADO.")
        val retro = retroalimentacion.orEmpty().trim()
        if (estado != Estados.APROBADO && estado != Estados.EN_DESARROLLO) {
            throw ApiException(HttpStatus.BAD_REQUEST, "El estado debe ser APROBADO o EN_DESARROLLO.")
        }
        if (retro.length > 2000) throw ApiException(HttpStatus.BAD_REQUEST, "La retroalimentación admite hasta 2000 caracteres.")
        if (estado == Estados.EN_DESARROLLO && retro.length < 10) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Para devolver el hito describe las correcciones (mínimo 10 caracteres).")
        }
        entregas.revisar(e.id, estado, retro, u.nombre, ahora())
        return entregas.porId(e.id)!!
    }
}
