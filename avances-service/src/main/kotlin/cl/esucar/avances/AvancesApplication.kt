package cl.esucar.avances

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/** Microservicio de avances: bitácora del Trabajo de Título, comentarios docentes y entregas de hitos. */
@SpringBootApplication
@ConfigurationPropertiesScan
class AvancesApplication

fun main(args: Array<String>) {
    runApplication<AvancesApplication>(*args)
}
