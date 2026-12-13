package cl.esucar.usuarios.web

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HealthController {
    @GetMapping("/health")
    fun health() = mapOf("servicio" to "usuarios", "estado" to "ok")
}
