package cl.esucar.avances.avance

import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class AvanceRepository(private val jdbc: JdbcClient) {

    private val mapper = RowMapper { rs, _ ->
        Avance(
            id = rs.getLong("id"),
            etapa = rs.getString("etapa"),
            texto = rs.getString("texto"),
            autorId = rs.getLong("autor_id"),
            autorNombre = rs.getString("autor_nombre"),
            autorEmail = rs.getString("autor_email"),
            comentario = rs.getString("comentario"),
            revisor = rs.getString("revisor"),
            creado = rs.getLong("creado"),
            actualizado = rs.getLong("actualizado"),
        )
    }

    fun porId(id: Long): Avance? =
        jdbc.sql("SELECT * FROM avances WHERE id = ?").param(id).query(mapper).optional().orElse(null)

    /** Filtros opcionales: autor (para estudiantes), etapa y solo los que no tienen comentario. */
    fun listar(autorId: Long?, etapa: String?, soloPendientes: Boolean): List<Avance> {
        val condiciones = mutableListOf<String>()
        val valores = mutableListOf<Any>()
        if (autorId != null) { condiciones += "autor_id = ?"; valores += autorId }
        if (etapa != null) { condiciones += "etapa = ?"; valores += etapa }
        if (soloPendientes) condiciones += "comentario = ''"
        val where = if (condiciones.isEmpty()) "" else "WHERE " + condiciones.joinToString(" AND ")
        return jdbc.sql("SELECT * FROM avances $where ORDER BY creado DESC, id DESC").params(valores).query(mapper).list()
    }

    fun insertar(etapa: String, texto: String, autorId: Long, autorNombre: String, autorEmail: String, ahora: Long): Long =
        jdbc.sql(
            """INSERT INTO avances (etapa, texto, autor_id, autor_nombre, autor_email, creado, actualizado)
               VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id""",
        ).params(etapa, texto, autorId, autorNombre, autorEmail, ahora, ahora).query(Long::class.java).single()

    fun actualizarTexto(id: Long, texto: String, ahora: Long) {
        jdbc.sql("UPDATE avances SET texto = ?, actualizado = ? WHERE id = ?").params(texto, ahora, id).update()
    }

    fun comentar(id: Long, comentario: String, revisor: String, ahora: Long) {
        jdbc.sql("UPDATE avances SET comentario = ?, revisor = ?, actualizado = ? WHERE id = ?")
            .params(comentario, revisor, ahora, id).update()
    }

    fun eliminar(id: Long) {
        jdbc.sql("DELETE FROM avances WHERE id = ?").param(id).update()
    }

    // ---------- Resumen ----------

    fun total(): Int = jdbc.sql("SELECT COUNT(*) FROM avances").query(Int::class.java).single()

    fun sinRevisar(): Int = jdbc.sql("SELECT COUNT(*) FROM avances WHERE comentario = ''").query(Int::class.java).single()

    fun conteoPorEtapa(): List<ConteoEtapa> =
        jdbc.sql("SELECT etapa, COUNT(*) AS total FROM avances GROUP BY etapa ORDER BY etapa")
            .query { rs, _ -> ConteoEtapa(rs.getString("etapa"), rs.getInt("total")) }.list()

    fun conteoPorEstudiante(): List<ConteoEstudiante> =
        jdbc.sql(
            """SELECT autor_id, autor_nombre, COUNT(*) AS total,
                      SUM(CASE WHEN comentario <> '' THEN 1 ELSE 0 END) AS revisados, MAX(creado) AS ultimo
               FROM avances GROUP BY autor_id, autor_nombre ORDER BY autor_nombre""",
        ).query { rs, _ ->
            ConteoEstudiante(rs.getLong("autor_id"), rs.getString("autor_nombre"), rs.getInt("total"), rs.getInt("revisados"), rs.getLong("ultimo"))
        }.list()
}
