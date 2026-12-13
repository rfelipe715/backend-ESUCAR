package cl.esucar.usuarios.usuario

/** Reglas de validación de los formularios. Devuelven el mensaje del problema o null si el valor es válido. */
object Validaciones {
    private val EMAIL = Regex("(?U)^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val LETRA = Regex("\\p{L}")

    fun normalizarEmail(email: String?): String = email.orEmpty().trim().lowercase()

    fun nombre(nombre: String?): String? {
        val v = nombre.orEmpty().trim()
        return if (v.length < 2 || v.length > 60 || !LETRA.containsMatchIn(v)) {
            "El nombre debe tener entre 2 y 60 caracteres e incluir letras."
        } else null
    }

    fun email(email: String?): String? {
        val v = normalizarEmail(email)
        return if (v.length <= 254 && EMAIL.matches(v)) null else "Escribe un correo válido."
    }

    fun password(password: String?): String? =
        if (password != null && password.length in 8..128) null else "La contraseña debe tener entre 8 y 128 caracteres."
}
