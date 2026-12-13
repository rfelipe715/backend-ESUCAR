package cl.esucar.avances.entrega

import cl.esucar.avances.avance.ConteoEstado
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class EntregaRepository(private val jdbc: JdbcClient) {

    private val mapper = RowMapper { rs, _ ->
        Entrega(
            id = rs.getLong("id"),
            etapa = rs.getString("etapa"),
            autorId = rs.getLong("autor_id"),
            autorNombre = rs.getString("autor_nombre"),
            estado = rs.getString("estado"),
            retroalimentacion = rs.getString("retroalimentacion"),
            revisor = rs.getString("revisor"),
            actualizado = rs.getLong("actualizado"),
        )
    }

    fun porId(id: Long): Entrega? =
        jdbc.sql("SELECT * FROM entregas WHERE id = ?").param(id).query(mapper).optional().orElse(null)

    fun porAutorYEtapa(autorId: Long, etapa: String): Entrega? =
        jdbc.sql("SELECT * FROM entregas WHERE autor_id = ? AND etapa = ?").params(autorId, etapa).query(mapper).optional().orElse(null)

    fun listar(autorId: Long?, estado: String?): List<Entrega> {
        val condiciones = mutableListOf<String>()
        val valores = mutableListOf<Any>()
        if (autorId != null) { condiciones += "autor_id = ?"; valores += autorId }
        if (estado != null) { condiciones += "estado = ?"; valores += estado }
        val where = if (condiciones.isEmpty()) "" else "WHERE " + condiciones.joinToString(" AND ")
        return jdbc.sql("SELECT * FROM entregas $where ORDER BY actualizado DESC").params(valores).query(mapper).list()
    }

    fun insertarEnviada(etapa: String, autorId: Long, autorNombre: String, ahora: Long): Long =
        jdbc.sql("INSERT INTO entregas (etapa, autor_id, autor_nombre, estado, actualizado) VALUES (?, ?, ?, 'ENVIADO', ?) RETURNING id")
            .params(etapa, autorId, autorNombre, ahora).query(Long::class.java).single()

    fun reenviar(id: Long, autorNombre: String, ahora: Long) {
        jdbc.sql("UPDATE entregas SET estado = 'ENVIADO', autor_nombre = ?, actualizado = ? WHERE id = ?")
            .params(autorNombre, ahora, id).update()
    }

    fun revisar(id: Long, estado: String, retroalimentacion: String, revisor: String, ahora: Long) {
        jdbc.sql("UPDATE entregas SET estado = ?, retroalimentacion = ?, revisor = ?, actualizado = ? WHERE id = ?")
            .params(estado, retroalimentacion, revisor, ahora, id).update()
    }

    fun conteoPorEstado(): List<ConteoEstado> =
        jdbc.sql("SELECT estado, COUNT(*) AS total FROM entregas GROUP BY estado")
            .query { rs, _ -> ConteoEstado(rs.getString("estado"), rs.getInt("total")) }.list()
}
