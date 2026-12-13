package cl.esucar.usuarios.config

import org.springframework.boot.context.properties.ConfigurationProperties

/** Configuración del servicio; cada valor se puede cambiar con la variable de entorno indicada. */
@ConfigurationProperties("esucar")
data class EsucarProperties(
    /** DB_FILE: ruta del archivo SQLite. */
    val dbFile: String = "data/usuarios.db",
    /** JWT_SECRET: secreto compartido con avances-service para firmar el token. */
    val jwtSecret: String = "esucar-dev-secret",
    /** SEED_DEMO: crea una cuenta de demostración por rol al iniciar. */
    val seedDemo: Boolean = true,
    /** DEMO_PASSWORD: contraseña de las cuentas de demostración. */
    val demoPassword: String = "Esucar2026!",
    /** RETURN_RESET_CODE: devuelve el código de recuperación en la respuesta (la demo no tiene correo). */
    val returnResetCode: Boolean = true,
)
