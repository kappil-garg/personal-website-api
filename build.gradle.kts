plugins {
    java
    id("org.springframework.boot") version "4.2.1"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.kapil"
version = project.property("version") as String
description = "Backend code for Personal Website"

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

dependencies {

    implementation(platform("org.springframework.ai:spring-ai-bom:2.1.1"))
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai")
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai-embedding")
    // Manual PgVectorStore wiring uses a custom DataSource, not spring.datasource auto-config.
    implementation("org.springframework.ai:spring-ai-pgvector-store")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("com.zaxxer:HikariCP")
    runtimeOnly("org.postgresql:postgresql")

    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("com.github.ben-manes.caffeine:caffeine")

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-data-mongodb")

    implementation("org.springframework.boot:spring-boot-starter-mail")

    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")

    developmentOnly("org.springframework.boot:spring-boot-devtools")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        when {
            requested.group == "com.google.protobuf" ->
                useVersion("4.28.2")
        }
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    val mockitoCore = configurations.testRuntimeClasspath.get()
        .filter { it.name.startsWith("mockito-core") }
        .firstOrNull()
    if (mockitoCore != null) {
        jvmArgs = listOf("-javaagent:${mockitoCore.absolutePath}")
    }
}

springBoot {
    mainClass.set("com.kapil.personalwebsite.PersonalWebsiteApplication")
}
