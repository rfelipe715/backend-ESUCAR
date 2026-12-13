# Backend ESUCAR · Spring Boot

Versión en **Spring Boot 4.2 + Kotlin** de los microservicios propios de ESUCAR. Reemplaza al backend Node.js con **la misma API**: mismas rutas, puertos, cuerpos JSON, mensajes de error y reglas por rol. Por eso la app Android funciona con cualquiera de los dos sin cambios.

Son dos microservicios, cada uno con su propia base de datos **SQLite**. Se autentican con **JWT**: `usuarios-service` emite el token y `avances-service` lo valida con el mismo secreto (`JWT_SECRET`).

| Servicio | Puerto | Base de datos | Responsabilidad |
|---|---|---|---|
| `usuarios-service` | 3001 | `usuarios-service/data/usuarios.db` | Registro, login, recuperación de contraseña, perfil y roles |
| `avances-service` | 3002 | `avances-service/data/avances.db` | CRUD de la bitácora, entregas de hitos y revisión docente |

La configuración del build sigue la del proyecto base **CatalogoNora**: Gradle con Kotlin DSL, JDK 17 y todas las dependencias desde el Nexus del curso (`settings.gradle.kts`, sin `settings.xml` de Maven).

## Ejecutar

Requiere **JDK 17 o superior**. Gradle no hace falta: lo descarga el wrapper.

```bash
./gradlew bootRun     # levanta 3001 y 3002 a la vez (en Windows: gradlew.bat bootRun)
./gradlew test        # 21 pruebas de integración (JUnit 5 + MockMvc)
```

Para levantar un solo servicio: `./gradlew :usuarios-service:bootRun` o `./gradlew :avances-service:bootRun`.

Para generar los ejecutables: `./gradlew bootJar`. Quedan en `*/build/libs/*.jar` y se ejecutan con `java -jar`.

Con Docker: `docker compose up --build`.

### Conectar la app Android

- **Emulador:** no hay que configurar nada; la app usa `http://10.0.2.2:3001` y `http://10.0.2.2:3002`.
- **Teléfono físico por USB:** con el teléfono conectado, ejecuta `adb reverse tcp:3001 tcp:3001` y `adb reverse tcp:3002 tcp:3002`, y compila la app con `esucar.backendHost=127.0.0.1`. Hay que repetir `adb reverse` cada vez que se reconecta el teléfono.
- **Teléfono físico por Wi‑Fi:** usa la IP del PC en la misma red (ver README de la app).

### Cuentas de demostración (una por rol)

Se crean al iniciar (desactivar con `SEED_DEMO=false`). Contraseña de todas: `Esucar2026!`

| Rol | Correo | Privilegios |
|---|---|---|
| ESTUDIANTE | estudiante@esucar.cl | Crea, edita y elimina sus avances (mientras no estén revisados) |
| PROFESOR | profesor@esucar.cl | Ve los avances de todos y escribe comentarios de revisión |
| COORDINADOR | coordinador@esucar.cl | Igual que profesor + resumen general y listado de usuarios |
| ADMINISTRADOR | admin@esucar.cl | Gestiona usuarios (cambiar rol, eliminar) y puede borrar avances |

Toda cuenta registrada desde la app parte como ESTUDIANTE; solo el administrador asigna otros roles.

## Endpoints

Los errores siempre responden `{"error": "mensaje"}`, que es lo que la app muestra al usuario.

### usuarios-service (`:3001`)

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/health` | público | Estado del servicio |
| POST | `/api/auth/registro` | público | `{nombre,email,password}` → `{token,usuario}` |
| POST | `/api/auth/login` | público | `{email,password}` → `{token,usuario}` |
| POST | `/api/auth/recuperar` | público | `{email}` → genera código de 6 dígitos (15 min) |
| POST | `/api/auth/restablecer` | público | `{email,codigo,password}` |
| GET | `/api/usuarios/me` | autenticado | Perfil propio |
| PUT | `/api/usuarios/me` | autenticado | `{nombre,email}` → `{token,usuario}` |
| PUT | `/api/usuarios/me/password` | autenticado | `{actual,nueva}` |
| GET | `/api/usuarios?rol=` | ADMINISTRADOR, COORDINADOR | Lista de usuarios |
| PUT | `/api/usuarios/{id}/rol` | ADMINISTRADOR | `{rol}` |
| DELETE | `/api/usuarios/{id}` | ADMINISTRADOR | Elimina una cuenta |

> Recuperación de contraseña: como la demo no tiene servidor de correo, el código se devuelve en la respuesta y la app lo muestra. En producción se enviaría por correo y se configuraría `RETURN_RESET_CODE=false`.

### avances-service (`:3002`) — todas requieren `Authorization: Bearer <token>`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/health` | público | Estado del servicio |
| GET | `/api/avances?etapa=&pendientes=` | todos | Estudiante: los suyos · Docentes: todos |
| GET | `/api/avances/{id}` | todos | Detalle |
| POST | `/api/avances` | ESTUDIANTE | `{etapa,texto}` |
| PUT | `/api/avances/{id}` | ESTUDIANTE (texto) · PROFESOR/COORDINADOR (comentario) | Actualiza |
| DELETE | `/api/avances/{id}` | autor o ADMINISTRADOR | Elimina |
| GET | `/api/avances/resumen` | PROFESOR, COORDINADOR, ADMINISTRADOR | Totales por etapa y por estudiante |
| GET | `/api/entregas?estado=` | todos | Estado de los hitos. Estudiante: los suyos · Docentes: todos |
| PUT | `/api/entregas/{etapa}` | ESTUDIANTE | `{estado:"ENVIADO"}` registra el envío de un hito |
| PUT | `/api/entregas/{id}/revision` | PROFESOR, COORDINADOR | `{estado:"APROBADO"\|"EN_DESARROLLO", retroalimentacion}` |

## Variables de entorno

| Variable | Por defecto | Uso |
|---|---|---|
| `PORT` | 3001 / 3002 | Puerto del servicio |
| `DB_FILE` | `data/*.db` | Ruta del archivo SQLite |
| `JWT_SECRET` | `esucar-dev-secret` | Secreto compartido del token (cámbialo fuera de la demo) |
| `SEED_DEMO` | `true` | Crea las cuentas de demostración |
| `DEMO_PASSWORD` | `Esucar2026!` | Contraseña de las cuentas demo |
| `RETURN_RESET_CODE` | `true` | Devuelve el código de recuperación en la respuesta |

## Estructura

```
esucar-backend-spring/
├── settings.gradle.kts         # Repositorio Nexus y módulos (como CatalogoNora)
├── docker-compose.yml
├── usuarios-service/
│   └── src/main/kotlin/cl/esucar/usuarios/
│       ├── config/             # Propiedades, base SQLite y cuentas demo
│       ├── seguridad/          # Token JWT y autenticación por encabezado
│       ├── usuario/            # Modelo, repositorio, validaciones y lógica
│       └── web/                # Controladores REST y manejo de errores
└── avances-service/
    └── src/main/kotlin/cl/esucar/avances/
        ├── config/
        ├── seguridad/          # Valida el token de usuarios-service
        ├── avance/             # Bitácora y resumen
        ├── entrega/            # Entregas de hitos
        └── web/
```

Cada capa tiene una responsabilidad: el **controlador** recibe la petición y comprueba el rol, el **servicio** aplica las reglas de negocio y el **repositorio** ejecuta el SQL con `JdbcClient`.

## Equivalencias con la versión Node.js

| Node.js | Spring Boot |
|---|---|
| Express | Spring Web MVC |
| `node:sqlite` | `sqlite-jdbc` + `JdbcClient` |
| `bcryptjs` | `spring-security-crypto` (BCrypt) |
| `jsonwebtoken` | `com.auth0:java-jwt` (HS256) |
| Middleware `autenticar` | `SesionResolver`: todo endpoint con un parámetro de sesión exige el token |
| `node:test` + `supertest` | JUnit 5 + MockMvc (las mismas pruebas, portadas) |
| `npm start` | `./gradlew bootRun` |

Ambas versiones se compararon enviando la misma secuencia de 119 peticiones a cada una: coinciden los códigos HTTP, los campos JSON y los mensajes de error.
