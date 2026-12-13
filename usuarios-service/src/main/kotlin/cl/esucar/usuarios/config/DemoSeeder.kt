package cl.esucar.usuarios.config

import cl.esucar.usuarios.usuario.UsuarioService
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component

/** Al iniciar crea las cuentas de demostración (desactivar con SEED_DEMO=false). */
@Component
class DemoSeeder(private val props: EsucarProperties, private val usuarios: UsuarioService) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        if (props.seedDemo) usuarios.sembrarDemo(props.demoPassword)
    }
}
