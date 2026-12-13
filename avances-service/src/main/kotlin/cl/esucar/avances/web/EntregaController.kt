package cl.esucar.avances.web

import cl.esucar.avances.entrega.Entrega
import cl.esucar.avances.entrega.EntregaService
import cl.esucar.avances.seguridad.Roles
import cl.esucar.avances.seguridad.UsuarioSesion
import cl.esucar.avances.seguridad.exigirRol
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** Entregas de hitos: el estudiante envía y el profesor o coordinador aprueba o devuelve. */
@RestController
@RequestMapping("/api/entregas")
class EntregaController(private val entregas: EntregaService) {

    @GetMapping
    fun listar(usuario: UsuarioSesion, @RequestParam(required = false) estado: String?): List<Entrega> =
        entregas.listar(usuario, estado)

    /** 201 si es el primer envío de la etapa; 200 si se reenvía tras una devolución. */
    @PutMapping("/{etapa}")
    fun enviar(
        usuario: UsuarioSesion,
        @PathVariable etapa: String,
        @RequestBody(required = false) body: EstadoRequest?,
    ): ResponseEntity<Entrega> {
        usuario.exigirRol(Roles.ESTUDIANTE)
        val envio = entregas.enviar(usuario, etapa, body?.estado)
        return ResponseEntity.status(if (envio.creada) HttpStatus.CREATED else HttpStatus.OK).body(envio.entrega)
    }

    @PutMapping("/{id}/revision")
    fun revisar(
        usuario: UsuarioSesion,
        @PathVariable id: String,
        @RequestBody(required = false) body: RevisionRequest?,
    ): Entrega {
        usuario.exigirRol(Roles.PROFESOR, Roles.COORDINADOR)
        return entregas.revisar(usuario, idDeRuta(id), body?.estado, body?.retroalimentacion)
    }
}
