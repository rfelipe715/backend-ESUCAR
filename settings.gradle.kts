// Mismo esquema que el proyecto base CatalogoNora: todas las dependencias y plugins
// se descargan desde el Nexus del curso (proxy de Maven Central). No se usa settings.xml.
pluginManagement {
    repositories {
        maven { url = uri("https://nexus.tech-solutions.cl/repository/maven-public/") }
    }
    resolutionStrategy {
        eachPlugin {
            when (requested.id.id) {
                "org.springframework.boot" -> useModule("org.springframework.boot:spring-boot-gradle-plugin:${requested.version}")
                "org.jetbrains.kotlin.jvm" -> useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:${requested.version}")
                "org.jetbrains.kotlin.plugin.spring" -> useModule("org.jetbrains.kotlin:kotlin-allopen:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("https://nexus.tech-solutions.cl/repository/maven-public/") }
    }
}

rootProject.name = "esucar-backend-spring"
include(":usuarios-service", ":avances-service")
