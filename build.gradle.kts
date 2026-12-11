plugins {
    java
    checkstyle
    jacoco
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.example"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

val springdocVersion = "3.2.1"
val archunitVersion = "1.5.1"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-kafka")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.flywaydb:flyway-database-postgresql")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:$springdocVersion")
    runtimeOnly("com.h2database:h2")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation("org.springframework.boot:spring-boot-starter-kafka-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-kafka")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("com.tngtech.archunit:archunit-junit5:$archunitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Testes unitários: tudo que não tem a tag "integration". Rodam no build.
tasks.test {
    useJUnitPlatform {
        excludeTags("integration")
    }
    // Arquivos lidos pelos testes de convenção (skills, ADRs, rollbacks,
    // collection do Postman). Sem isso, mudar só um deles deixa a tarefa
    // "em dia" e o teste não roda.
    inputs.dir(".claude/skills").withPropertyName("skills")
    inputs.dir("docs/adr").withPropertyName("adrs")
    inputs.dir("db/rollback").withPropertyName("rollbacks")
    inputs.dir("postman").withPropertyName("postman")
}

// Testes de integração: só a tag "integration". Precisam de Docker.
val integrationTest = tasks.register<Test>("integrationTest") {
    description = "Roda os testes com a tag integration (Testcontainers)."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform {
        includeTags("integration")
    }
    shouldRunAfter(tasks.test)
}

checkstyle {
    toolVersion = "14.5.0"
    configFile = file("config/checkstyle/checkstyle.xml")
    maxWarnings = 0
}

jacoco {
    toolVersion = "0.8.16"
}

// Cobertura em dois níveis (decisions.md):
// - build local: 80% de linhas em domain e application, só com testes unitários
//   (não precisa de Docker; é a ênfase do enunciado);
// - CI: 80% de linhas no total, somando unitários e integração.
// Fora da cobertura: classe main e configuração do Spring.
val coverageExclusions = listOf(
    "**/PeopleServiceApplication*",
    "**/infrastructure/config/**",
)

val coverageData = fileTree(layout.buildDirectory.dir("jacoco")) { include("*.exec") }
val coverageClasses = sourceSets.main.get().output.asFileTree.matching { exclude(coverageExclusions) }

val unitCoverageVerification = tasks.register<JacocoCoverageVerification>("unitCoverageVerification") {
    description = "Exige 80% de linhas em domain e application, só com os testes unitários."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    dependsOn(tasks.test)
    executionData(tasks.test.get())
    sourceDirectories.setFrom(sourceSets.main.get().allJava.srcDirs)
    classDirectories.setFrom(sourceSets.main.get().output.asFileTree.matching {
        include("**/domain/**", "**/application/**")
    })
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.jacocoTestReport {
    mustRunAfter(tasks.test, integrationTest)
    executionData.setFrom(coverageData)
    classDirectories.setFrom(coverageClasses)
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.jacocoTestCoverageVerification {
    mustRunAfter(tasks.test, integrationTest)
    executionData.setFrom(coverageData)
    classDirectories.setFrom(coverageClasses)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

// O total (jacocoTestCoverageVerification) roda no CI, depois do integrationTest.
tasks.check {
    dependsOn(unitCoverageVerification, tasks.jacocoTestReport)
}
