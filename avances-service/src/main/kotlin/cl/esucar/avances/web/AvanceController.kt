package cl.esucar.avances.web

import cl.esucar.avances.avance.Avance
import cl.esucar.avances.avance.AvanceService
import cl.esucar.avances.avance.Resumen
import cl.esucar.avances.seguridad.Roles
import cl.esucar.avances.seguridad.UsuarioSesion
import cl.esucar.avances.seguridad.exigirRol
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/** CRUD de la bitácora. Todos los endpoints exigen el token (parámetro [UsuarioSesion]). */
@RestController
@RequestMapping("/api/avances")
class AvanceController(private val avances: AvanceService) {

    @GetMapping("/resumen")
    fun resumen(usuario: UsuarioSesion): Resumen {
        usuario.exigirRol(*Roles.DOCENTES.toTypedArray())
        return avances.resumen()
    }

    @GetMapping
    fun listar(
        usuario: UsuarioSesion,
        @RequestParam(required = false) etapa: String?,
        @RequestParam(required = false) pendientes: String?,
    ): List<Avance> = avances.listar(usuario, etapa, pendientes)

    @GetMapping("/{id}")
    fun detalle(usuario: UsuarioSesion, @PathVariable id: String): Avance = avances.detalle(usuario, idDeRuta(id))

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(usuario: UsuarioSesion, @RequestBody(required = false) body: NuevoAvanceRequest?): Avance {
        usuario.exigirRol(Roles.ESTUDIANTE)
        return avances.crear(usuario, body?.etapa, body?.texto)
    }

    @PutMapping("/{id}")
    fun actualizar(
        usuario: UsuarioSesion,
        @PathVariable id: String,
        @RequestBody(required = false) body: ActualizarAvanceRequest?,
    ): Avance = avances.actualizar(usuario, idDeRuta(id), body?.texto, body?.comentario)

    @DeleteMapping("/{id}")
    fun eliminar(usuario: UsuarioSesion, @PathVariable id: String): ResponseEntity<Void> {
        avances.eliminar(usuario, idDeRuta(id))
        return ResponseEntity.noContent().build()
    }
}
