package cl.esucar.avances.config

import org.springframework.boot.context.properties.ConfigurationProperties

/** Configuración del servicio; cada valor se puede cambiar con la variable de entorno indicada. */
@ConfigurationProperties("esucar")
data class EsucarProperties(
    /** DB_FILE: ruta del archivo SQLite. */
    val dbFile: String = "data/avances.db",
    /** JWT_SECRET: mismo secreto con el que usuarios-service firma el token. */
    val jwtSecret: String = "esucar-dev-secret",
)
