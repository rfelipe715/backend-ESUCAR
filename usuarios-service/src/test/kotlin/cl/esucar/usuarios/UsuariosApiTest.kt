package cl.esucar.usuarios

import cl.esucar.usuarios.usuario.UsuarioService
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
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

/** Mismas pruebas de integración que la versión Node.js (usuarios.test.js). */
@SpringBootTest
@AutoConfigureMockMvc
class UsuariosApiTest {

    @Autowired lateinit var mvc: MockMvc
    @Autowired lateinit var jdbc: JdbcClient
    @Autowired lateinit var usuarios: UsuarioService

    companion object {
        const val PASS = "Esucar2026!"

        @JvmStatic
        @DynamicPropertySource
        fun propiedades(registro: DynamicPropertyRegistry) {
            val db = Files.createTempFile("usuarios-test", ".db").toFile().apply { deleteOnExit() }
            registro.add("esucar.db-file") { db.absolutePath }
            registro.add("esucar.jwt-secret") { "test" }
            registro.add("esucar.return-reset-code") { "true" }
            registro.add("esucar.seed-demo") { "false" }
        }
    }

    /** Cada prueba parte con la base vacía y las cuatro cuentas demo, como el beforeEach de Node. */
    @BeforeEach
    fun reiniciar() {
        jdbc.sql("DELETE FROM usuarios").update()
        usuarios.sembrarDemo(PASS)
    }

    // ---------- Ayudantes ----------

    private fun enviar(peticion: MockHttpServletRequestBuilder, body: String? = null, token: String? = null): MvcResult {
        if (body != null) peticion.contentType(MediaType.APPLICATION_JSON).content(body)
        if (token != null) peticion.header("Authorization", "Bearer $token")
        return mvc.perform(peticion).andReturn()
    }
    private val MvcResult.status get() = response.status
    private val MvcResult.texto: String get() = response.getContentAsString(Charsets.UTF_8)
    private fun <T> MvcResult.json(ruta: String): T = JsonPath.read(texto, ruta)

    private fun login(email: String, password: String = PASS): String? {
        val r = enviar(post("/api/auth/login"), """{"email":"$email","password":"$password"}""")
        return if (r.status == 200) r.json("$.token") else null
    }

    // ---------- Pruebas ----------

    @Test
    fun `registro crea un ESTUDIANTE y entrega token`() {
        val r = enviar(post("/api/auth/registro"), """{"nombre":"Ana Pérez","email":"Ana@Mail.cl","password":"12345678"}""")
        assertEquals(201, r.status)
        assertEquals("ESTUDIANTE", r.json("$.usuario.rol"))
        assertEquals("ana@mail.cl", r.json("$.usuario.email"))
        assertNotNull(r.json<String>("$.token"))
    }

    @Test
    fun `registro valida campos y correo duplicado`() {
        assertEquals(400, enviar(post("/api/auth/registro"), """{"nombre":"A","email":"x@y.cl","password":"12345678"}""").status)
        assertEquals(400, enviar(post("/api/auth/registro"), """{"nombre":"Ana","email":"malo","password":"12345678"}""").status)
        assertEquals(400, enviar(post("/api/auth/registro"), """{"nombre":"Ana","email":"x@y.cl","password":"corta"}""").status)
        val dup = enviar(post("/api/auth/registro"), """{"nombre":"Ana","email":"estudiante@esucar.cl","password":"12345678"}""")
        assertEquals(409, dup.status)
        assertEquals("Ya existe una cuenta con este correo.", dup.json("$.error"))
    }

    @Test
    fun `login correcto e incorrecto`() {
        val ok = enviar(post("/api/auth/login"), """{"email":"profesor@esucar.cl","password":"$PASS"}""")
        assertEquals(200, ok.status)
        assertEquals("PROFESOR", ok.json("$.usuario.rol"))
        val mal = enviar(post("/api/auth/login"), """{"email":"profesor@esucar.cl","password":"otra-clave"}""")
        assertEquals(401, mal.status)
        assertEquals("Correo o contraseña incorrectos.", mal.json("$.error"))
    }

    @Test
    fun `recuperacion de contraseña con codigo`() {
        val r = enviar(post("/api/auth/recuperar"), """{"email":"estudiante@esucar.cl"}""")
        assertEquals(200, r.status)
        val codigo: String = r.json("$.codigo")
        assertTrue(Regex("^\\d{6}$").matches(codigo))
        val malo = enviar(post("/api/auth/restablecer"), """{"email":"estudiante@esucar.cl","codigo":"000000x","password":"NuevaClave1"}""")
        assertEquals(400, malo.status)
        val ok = enviar(post("/api/auth/restablecer"), """{"email":"estudiante@esucar.cl","codigo":"$codigo","password":"NuevaClave1"}""")
        assertEquals(200, ok.status)
        assertNotNull(login("estudiante@esucar.cl", "NuevaClave1"))
        // El código es de un solo uso.
        val repetido = enviar(post("/api/auth/restablecer"), """{"email":"estudiante@esucar.cl","codigo":"$codigo","password":"OtraClave22"}""")
        assertEquals(400, repetido.status)
    }

    @Test
    fun `recuperar no revela si el correo existe`() {
        val r = enviar(post("/api/auth/recuperar"), """{"email":"nadie@esucar.cl"}""")
        assertEquals(200, r.status)
        assertTrue(!r.texto.contains("codigo"))
    }

    @Test
    fun `perfil - ver, modificar y cambiar contraseña`() {
        val t = login("estudiante@esucar.cl")!!
        assertEquals(401, enviar(get("/api/usuarios/me")).status)
        assertEquals("estudiante@esucar.cl", enviar(get("/api/usuarios/me"), token = t).json("$.email"))
        val upd = enviar(put("/api/usuarios/me"), """{"nombre":"Juan Soto","email":"juan@esucar.cl"}""", t)
        assertEquals(200, upd.status)
        assertEquals("Juan Soto", upd.json("$.usuario.nombre"))
        assertEquals(409, enviar(put("/api/usuarios/me"), """{"email":"admin@esucar.cl"}""", t).status)
        assertEquals(400, enviar(put("/api/usuarios/me/password"), """{"actual":"x","nueva":"NuevaClave1"}""", t).status)
        assertEquals(200, enviar(put("/api/usuarios/me/password"), """{"actual":"$PASS","nueva":"NuevaClave1"}""", t).status)
        assertNotNull(login("juan@esucar.cl", "NuevaClave1"))
    }

    @Test
    fun `roles - solo ADMINISTRADOR gestiona, COORDINADOR solo lista`() {
        val est = login("estudiante@esucar.cl")
        val coord = login("coordinador@esucar.cl")
        val admin = login("admin@esucar.cl")
        assertEquals(403, enviar(get("/api/usuarios"), token = est).status)
        val lista = enviar(get("/api/usuarios"), token = coord)
        assertEquals(200, lista.status)
        assertEquals(4, lista.json<List<Any>>("$").size)
        val id = lista.json<List<Int>>("$[?(@.rol == 'ESTUDIANTE')].id").single()
        assertEquals(403, enviar(put("/api/usuarios/$id/rol"), """{"rol":"PROFESOR"}""", coord).status)
        assertEquals(400, enviar(put("/api/usuarios/$id/rol"), """{"rol":"JEFE"}""", admin).status)
        assertEquals("PROFESOR", enviar(put("/api/usuarios/$id/rol"), """{"rol":"PROFESOR"}""", admin).json("$.rol"))
        assertEquals(204, enviar(delete("/api/usuarios/$id"), token = admin).status)
        assertEquals(404, enviar(delete("/api/usuarios/$id"), token = admin).status)
    }

    @Test
    fun `el administrador no puede quitarse su rol ni eliminarse`() {
        val admin = login("admin@esucar.cl")
        val id = enviar(get("/api/usuarios/me"), token = admin).json<Int>("$.id")
        assertEquals(400, enviar(put("/api/usuarios/$id/rol"), """{"rol":"ESTUDIANTE"}""", admin).status)
        assertEquals(400, enviar(delete("/api/usuarios/$id"), token = admin).status)
    }

    @Test
    fun `token invalido y JSON mal formado`() {
        assertEquals(401, enviar(get("/api/usuarios/me"), token = "basura").status)
        val r = enviar(post("/api/auth/login"), "{malo")
        assertEquals(400, r.status)
        assertEquals("El cuerpo debe ser JSON válido.", r.json("$.error"))
    }

    // ---------- Pruebas adicionales de la versión Spring Boot ----------

    @Test
    fun `una cuenta eliminada ya no puede usar su token`() {
        val est = login("estudiante@esucar.cl")!!
        val admin = login("admin@esucar.cl")
        val id = enviar(get("/api/usuarios/me"), token = est).json<Int>("$.id")
        assertEquals(204, enviar(delete("/api/usuarios/$id"), token = admin).status)
        val r = enviar(get("/api/usuarios/me"), token = est)
        assertEquals(401, r.status)
        assertEquals("La cuenta ya no existe.", r.json("$.error"))
    }

    @Test
    fun `rutas desconocidas e ids no numericos responden 404`() {
        val admin = login("admin@esucar.cl")
        assertEquals("Ruta no encontrada.", enviar(get("/api/nada")).json("$.error"))
        assertEquals("Usuario no encontrado.", enviar(delete("/api/usuarios/abc"), token = admin).json("$.error"))
        assertEquals(400, enviar(get("/api/usuarios?rol=JEFE"), token = admin).status)
        assertNull(enviar(get("/health")).response.getHeader("Authorization"))
    }
}
