package cl.esucar.avances

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import java.nio.file.Files

/** Mismas pruebas de integración que la versión Node.js (avances.test.js). */
@SpringBootTest
@AutoConfigureMockMvc
class AvancesApiTest {

    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var jdbc: JdbcClient

    companion object {
        private val ALGORITMO = Algorithm.HMAC256("test")

        @JvmStatic
        @DynamicPropertySource
        fun propiedades(registro: DynamicPropertyRegistry) {
            val db = Files.createTempFile("avances-test", ".db").toFile().apply { deleteOnExit() }
            registro.add("esucar.db-file") { db.absolutePath }
            registro.add("esucar.jwt-secret") { "test" }
        }

        /** Firma un token igual al que emite usuarios-service. */
        fun token(id: Long, rol: String, nombre: String = "Usuario $id") = "Bearer " + JWT.create()
            .withSubject(id.toString()).withClaim("nombre", nombre).withClaim("email", "u$id@esucar.cl").withClaim("rol", rol)
            .sign(ALGORITMO)

        val EST = token(1, "ESTUDIANTE", "Ana")
        val EST2 = token(2, "ESTUDIANTE", "Beto")
        val PROF = token(3, "PROFESOR", "Profe")
        val COORD = token(4, "COORDINADOR")
        val ADMIN = token(5, "ADMINISTRADOR")
    }

    /** Cada prueba parte con la base vacía, como el beforeEach de Node. */
    @BeforeEach
    fun reiniciar() {
        jdbc.sql("DELETE FROM avances").update()
        jdbc.sql("DELETE FROM entregas").update()
    }

    // ---------- Ayudantes ----------

    private fun enviar(peticion: MockHttpServletRequestBuilder, auth: String? = null, body: String? = null): MvcResult {
        if (body != null) peticion.contentType(MediaType.APPLICATION_JSON).content(body)
        if (auth != null) peticion.header("Authorization", auth)
        return mvc.perform(peticion).andReturn()
    }
    private val MvcResult.status get() = response.status
    private fun <T> MvcResult.json(ruta: String): T = JsonPath.read(response.getContentAsString(Charsets.UTF_8), ruta)

    private fun crear(auth: String, etapa: String = "planteamiento", texto: String = "Redacté el problema") =
        enviar(post("/api/avances"), auth, """{"etapa":"$etapa","texto":"$texto"}""")

    // ---------- Pruebas ----------

    @Test
    fun `sin token responde 401`() {
        assertEquals(401, enviar(get("/api/avances")).status)
        assertEquals(401, enviar(get("/api/avances"), "Bearer x").status)
    }

    @Test
    fun `CRUD completo del estudiante`() {
        val c = crear(EST)
        assertEquals(201, c.status)
        assertEquals("Ana", c.json("$.autorNombre"))
        val id = c.json<Int>("$.id")
        assertEquals(1, enviar(get("/api/avances?etapa=planteamiento"), EST).json<List<Any>>("$").size)
        assertEquals("Redacté el problema", enviar(get("/api/avances/$id"), EST).json("$.texto"))
        assertEquals("Texto corregido", enviar(put("/api/avances/$id"), EST, """{"texto":"Texto corregido"}""").json("$.texto"))
        assertEquals(204, enviar(delete("/api/avances/$id"), EST).status)
        assertEquals(0, enviar(get("/api/avances"), EST).json<List<Any>>("$").size)
    }

    @Test
    fun `validaciones de creacion`() {
        assertEquals(400, crear(EST, "etapa con espacios").status)
        assertEquals(400, crear(EST, "marco", "no").status)
        assertEquals(403, crear(PROF).status)
        assertEquals(400, enviar(get("/api/avances?etapa=$$"), EST).status)
    }

    @Test
    fun `cada estudiante ve solo sus avances y los docentes ven todos`() {
        val id = crear(EST).json<Int>("$.id")
        crear(EST2, "marco", "Busqué bibliografía")
        assertEquals(1, enviar(get("/api/avances"), EST).json<List<Any>>("$").size)
        assertEquals(404, enviar(get("/api/avances/$id"), EST2).status)
        assertEquals(404, enviar(put("/api/avances/$id"), EST2, """{"texto":"hackeado"}""").status)
        assertEquals(2, enviar(get("/api/avances"), PROF).json<List<Any>>("$").size)
    }

    @Test
    fun `profesor comenta y luego el estudiante no puede editar ni borrar`() {
        val id = crear(EST).json<Int>("$.id")
        assertEquals(400, enviar(put("/api/avances/$id"), PROF, """{"comentario":"x"}""").status)
        assertEquals("Profe", enviar(put("/api/avances/$id"), PROF, """{"comentario":"Bien planteado"}""").json("$.revisor"))
        assertEquals(0, enviar(get("/api/avances?pendientes=true"), PROF).json<List<Any>>("$").size)
        assertEquals(409, enviar(put("/api/avances/$id"), EST, """{"texto":"Cambio tarde"}""").status)
        assertEquals(409, enviar(delete("/api/avances/$id"), EST).status)
    }

    @Test
    fun `permisos de borrado y comentario por rol`() {
        val id = crear(EST).json<Int>("$.id")
        assertEquals(403, enviar(delete("/api/avances/$id"), PROF).status)
        assertEquals(403, enviar(put("/api/avances/$id"), ADMIN, """{"comentario":"Hola mundo"}""").status)
        assertEquals(204, enviar(delete("/api/avances/$id"), ADMIN).status)
        assertEquals(404, enviar(delete("/api/avances/$id"), ADMIN).status)
    }

    @Test
    fun `resumen solo para docentes`() {
        crear(EST)
        crear(EST, "marco", "Leí tres papers")
        val b = crear(EST2).json<Int>("$.id")
        enviar(put("/api/avances/$b"), COORD, """{"comentario":"Revisado por coordinación"}""")
        assertEquals(403, enviar(get("/api/avances/resumen"), EST).status)
        val r = enviar(get("/api/avances/resumen"), COORD)
        assertEquals(3, r.json<Int>("$.total"))
        assertEquals(2, r.json<Int>("$.sinRevisar"))
        assertEquals(2, r.json<List<Any>>("$.porEstudiante").size)
        assertEquals(listOf("marco", "planteamiento"), r.json<List<String>>("$.porEtapa[*].etapa"))
    }

    @Test
    fun `entregas - el estudiante envia y el profesor aprueba o devuelve`() {
        val envio = enviar(put("/api/entregas/problema"), EST, """{"estado":"ENVIADO"}""")
        assertEquals(201, envio.status)
        assertEquals("ENVIADO", envio.json("$.estado"))
        assertEquals(400, enviar(put("/api/entregas/problema"), EST, """{"estado":"APROBADO"}""").status)
        assertEquals(403, enviar(put("/api/entregas/problema"), PROF, """{"estado":"ENVIADO"}""").status)
        val pendientes = enviar(get("/api/entregas?estado=ENVIADO"), PROF)
        assertEquals(1, pendientes.json<List<Any>>("$").size)
        val id = pendientes.json<Int>("$[0].id")
        assertEquals(403, enviar(put("/api/entregas/$id/revision"), EST, """{"estado":"APROBADO"}""").status)
        assertEquals(400, enviar(put("/api/entregas/$id/revision"), PROF, """{"estado":"EN_DESARROLLO","retroalimentacion":"corto"}""").status)
        val devuelto = enviar(put("/api/entregas/$id/revision"), PROF, """{"estado":"EN_DESARROLLO","retroalimentacion":"Delimita mejor la población"}""")
        assertEquals("EN_DESARROLLO", devuelto.json("$.estado"))
        assertEquals("Profe", devuelto.json("$.revisor"))
        assertEquals(409, enviar(put("/api/entregas/$id/revision"), PROF, """{"estado":"APROBADO"}""").status)
        // Reenvío y aprobación
        assertEquals(200, enviar(put("/api/entregas/problema"), EST, """{"estado":"ENVIADO"}""").status)
        val ok = enviar(put("/api/entregas/$id/revision"), COORD, """{"estado":"APROBADO","retroalimentacion":""}""")
        assertEquals("APROBADO", ok.json("$.estado"))
        assertEquals(409, enviar(put("/api/entregas/problema"), EST, """{"estado":"ENVIADO"}""").status)
        // Cada estudiante ve solo sus entregas
        assertEquals(0, enviar(get("/api/entregas"), EST2).json<List<Any>>("$").size)
        assertEquals(1, enviar(get("/api/entregas"), EST).json<List<Any>>("$").size)
        assertEquals(400, enviar(get("/api/entregas?estado=OTRO"), PROF).status)
        val resumen = enviar(get("/api/avances/resumen"), ADMIN)
        assertEquals(listOf(mapOf("estado" to "APROBADO", "total" to 1)), resumen.json<List<Map<String, Any>>>("$.entregas"))
    }

    // ---------- Pruebas adicionales de la versión Spring Boot ----------

    @Test
    fun `acepta tokens con el id numerico, como los que emitia la version Node`() {
        val tokenNode = "Bearer " + JWT.create().withClaim("sub", 7L).withClaim("nombre", "Carla")
            .withClaim("email", "c@esucar.cl").withClaim("rol", "ESTUDIANTE").sign(ALGORITMO)
        val c = crear(tokenNode)
        assertEquals(201, c.status)
        assertEquals(7, c.json<Int>("$.autorId"))
    }

    @Test
    fun `el JSON del avance tiene exactamente los campos de la version Node`() {
        val texto = crear(EST).response.getContentAsString(Charsets.UTF_8)
        val campos = JsonPath.read<Map<String, Any>>(texto, "$").keys
        assertEquals(
            setOf("id", "etapa", "texto", "autorId", "autorNombre", "autorEmail", "comentario", "revisor", "creado", "actualizado"),
            campos,
        )
        assertFalse(texto.contains("revisado"))
    }
}
