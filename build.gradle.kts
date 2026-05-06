plugins {
    java
    id("org.springframework.boot") version "3.4.5"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.salonsaas"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

configurations {
    compileOnly {
        extendsFrom(configurations.annotationProcessor.get())
    }
}

repositories {
    mavenCentral()
}

val jjwtVersion = "0.12.6"
val mapstructVersion = "1.6.3"
val lombokVersion = "1.18.36"
val lombokMapstructBindingVersion = "0.2.0"
val bucket4jVersion = "8.10.1"
val archunitVersion = "1.3.0"
val testcontainersVersion = "1.20.4"
val springdocVersion = "2.7.0"
val springModulithVersion = "1.3.5"

dependencies {
    // Spring Boot starters
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-aop")

    // Spring Modulith — core only; we use our own transactional outbox
    implementation("org.springframework.modulith:spring-modulith-starter-core:${springModulithVersion}")

    // Database
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    // JWT — JJWT with RS256
    implementation("io.jsonwebtoken:jjwt-api:${jjwtVersion}")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:${jjwtVersion}")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:${jjwtVersion}")

    // MapStruct
    implementation("org.mapstruct:mapstruct:${mapstructVersion}")
    annotationProcessor("org.mapstruct:mapstruct-processor:${mapstructVersion}")

    // Lombok (binding must be declared after both lombok and mapstruct processors)
    compileOnly("org.projectlombok:lombok:${lombokVersion}")
    annotationProcessor("org.projectlombok:lombok:${lombokVersion}")
    annotationProcessor("org.projectlombok:lombok-mapstruct-binding:${lombokMapstructBindingVersion}")

    // Bucket4j in-memory rate limiting
    implementation("com.bucket4j:bucket4j-core:${bucket4jVersion}")

    // OpenAPI / Swagger UI
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:${springdocVersion}")

    // Jackson JSR-310 (Java time types)
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")

    // ---- Test dependencies ----
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
    testImplementation("org.springframework.modulith:spring-modulith-starter-test:${springModulithVersion}") {
        exclude(group = "org.springframework.modulith", module = "spring-modulith-starter-jpa")
    }

    // ArchUnit
    testImplementation("com.tngtech.archunit:archunit-junit5:${archunitVersion}")

    // Testcontainers
    testImplementation("org.testcontainers:junit-jupiter:${testcontainersVersion}")
    testImplementation("org.testcontainers:postgresql:${testcontainersVersion}")

    testCompileOnly("org.projectlombok:lombok:${lombokVersion}")
    testAnnotationProcessor("org.projectlombok:lombok:${lombokVersion}")
}

tasks.withType<Test> {
    useJUnitPlatform()
    // Suppress JVM dynamic agent loading warning on Java 21
    jvmArgs("-XX:+EnableDynamicAgentLoading")

    // Pass Docker socket to Testcontainers — needed on macOS Docker Desktop
    val dockerHost = System.getenv("DOCKER_HOST")
        ?: "unix:///Users/${System.getProperty("user.name")}/.docker/run/docker.sock"
    systemProperty("DOCKER_HOST", dockerHost)

    // Allow external DB override: ./gradlew test -Ptest.db.url=jdbc:postgresql://...
    if (project.hasProperty("test.db.url")) {
        systemProperty("test.db.url", project.property("test.db.url")!!)
        systemProperty("test.db.username", project.findProperty("test.db.username") ?: "salon_app")
        systemProperty("test.db.password", project.findProperty("test.db.password") ?: "changeme")
    }
}

tasks.withType<JavaCompile> {
    options.compilerArgs.addAll(
        listOf(
            "-Amapstruct.defaultComponentModel=spring",
            "-Amapstruct.unmappedTargetPolicy=ERROR",
        )
    )
}
