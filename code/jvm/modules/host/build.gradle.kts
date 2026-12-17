plugins {
    kotlin("jvm")
    kotlin("plugin.spring")
    id("org.springframework.boot")
}

dependencies {
    implementation(project(":dominio"))
    implementation(project(":dados"))
    implementation(project(":api"))

    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.5.5"))
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa")
    testImplementation(kotlin("test"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(21)
}

tasks.bootJar {
    archiveFileName = "bibliogest-backend.jar"
}

tasks.bootRun {
    systemProperty("spring.profiles.active", "dev")
}

tasks.jar {
    enabled = false
}

// Base de dados dos testes de integração, num contentor que só existe durante os testes.
val ficheiroCompose = rootProject.file("docker-compose.yml").path

val dbTestsUp by tasks.registering(Exec::class) {
    commandLine("docker", "compose", "-f", ficheiroCompose, "up", "-d", "--wait", "bd-testes")
}

val dbTestsDown by tasks.registering(Exec::class) {
    commandLine("docker", "compose", "-f", ficheiroCompose, "rm", "--stop", "--force", "bd-testes")
}

tasks.test {
    dependsOn(dbTestsUp)
    finalizedBy(dbTestsDown)
}
