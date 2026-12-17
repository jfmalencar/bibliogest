plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
    kotlin("jvm") version "2.2.0" apply false
    kotlin("plugin.spring") version "2.2.0" apply false
    kotlin("plugin.jpa") version "2.2.0" apply false
    id("org.springframework.boot") version "3.5.5" apply false
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0" apply false
}

rootProject.name = "bibliogest"

// Um módulo por camada da arquitetura. Os subsistemas são pacotes dentro de cada módulo.
listOf("dominio", "dados", "api", "host").forEach { modulo ->
    include(modulo)
    project(":$modulo").projectDir = file("modules/$modulo")
}
