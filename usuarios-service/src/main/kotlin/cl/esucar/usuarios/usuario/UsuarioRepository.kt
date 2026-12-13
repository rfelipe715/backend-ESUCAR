package cl.esucar.usuarios.usuario

import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class UsuarioRepository(private val jdbc: JdbcClient) {

    private val mapper = RowMapper { rs, _ ->
        Usuario(
            id = rs.getLong("id"),
            nombre = rs.getString("nombre"),
            email = rs.getString("email"),
            passwordHash = rs.getString("password_hash"),
            rol = rs.getString("rol"),
            resetHash = rs.getString("reset_hash"),
            resetExpira = rs.getLong("reset_expira").takeUnless { rs.wasNull() },
            creado = rs.getLong("creado"),
            actualizado = rs.getLong("actualizado"),
        )
    }

    fun porEmail(email: String): Usuario? =
        jdbc.sql("SELECT * FROM usuarios WHERE email = ?").param(email).query(mapper).optional().orElse(null)

    fun porId(id: Long): Usuario? =
        jdbc.sql("SELECT * FROM usuarios WHERE id = ?").param(id).query(mapper).optional().orElse(null)

    fun existeEmail(email: String): Boolean = porEmail(email) != null

    fun insertar(nombre: String, email: String, passwordHash: String, rol: String, ahora: Long): Long =
        jdbc.sql(
            """INSERT INTO usuarios (nombre, email, password_hash, rol, creado, actualizado)
               VALUES (?, ?, ?, ?, ?, ?) RETURNING id""",
        ).params(nombre, email, passwordHash, rol, ahora, ahora).query(Long::class.java).single()

    fun listar(rol: String?): List<Usuario> =
        if (rol != null) {
            jdbc.sql("SELECT * FROM usuarios WHERE rol = ? ORDER BY nombre").param(rol).query(mapper).list()
        } else {
            jdbc.sql("SELECT * FROM usuarios ORDER BY rol, nombre").query(mapper).list()
        }

    fun guardarCodigoRecuperacion(id: Long, codigoHash: String, expira: Long) {
        jdbc.sql("UPDATE usuarios SET reset_hash = ?, reset_expira = ? WHERE id = ?").params(codigoHash, expira, id).update()
    }

    /** Cambia la contraseña y anula cualquier código de recuperación pendiente (es de un solo uso). */
    fun restablecerPassword(id: Long, passwordHash: String, ahora: Long) {
        jdbc.sql("UPDATE usuarios SET password_hash = ?, reset_hash = NULL, reset_expira = NULL, actualizado = ? WHERE id = ?")
            .params(passwordHash, ahora, id).update()
    }

    fun cambiarPassword(id: Long, passwordHash: String, ahora: Long) {
        jdbc.sql("UPDATE usuarios SET password_hash = ?, actualizado = ? WHERE id = ?").params(passwordHash, ahora, id).update()
    }

    fun actualizarPerfil(id: Long, nombre: String, email: String, ahora: Long) {
        jdbc.sql("UPDATE usuarios SET nombre = ?, email = ?, actualizado = ? WHERE id = ?").params(nombre, email, ahora, id).update()
    }

    fun cambiarRol(id: Long, rol: String, ahora: Long) {
        jdbc.sql("UPDATE usuarios SET rol = ?, actualizado = ? WHERE id = ?").params(rol, ahora, id).update()
    }

    /** Devuelve true si existía y se eliminó. */
    fun eliminar(id: Long): Boolean = jdbc.sql("DELETE FROM usuarios WHERE id = ?").param(id).update() > 0
}
