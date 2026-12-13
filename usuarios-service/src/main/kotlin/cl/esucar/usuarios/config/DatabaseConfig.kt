package cl.esucar.usuarios.config

import com.zaxxer.hikari.HikariDataSource
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.io.File
import javax.sql.DataSource

/** Base SQLite embebida: un solo archivo por microservicio, igual que la versión Node.js. */
@Configuration
class DatabaseConfig {
    @Bean
    fun dataSource(props: EsucarProperties): DataSource {
        val archivo = props.dbFile
        // sqlite-jdbc no crea la carpeta del archivo, así que se crea aquí (por ejemplo data/).
        if (archivo != ":memory:") File(archivo).absoluteFile.parentFile?.mkdirs()
        return HikariDataSource().apply {
            jdbcUrl = "jdbc:sqlite:$archivo"
            // SQLite admite un solo escritor: una conexión evita errores SQLITE_BUSY.
            maximumPoolSize = 1
            poolName = "sqlite"
        }
    }
}
