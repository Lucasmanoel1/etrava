// Núcleo de simulação: Java puro, sem libGDX (RNF-010).
plugins {
    `java-library`
    jacoco
}

dependencies {
    api("com.fasterxml.jackson.core:jackson-databind:2.23.0")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.23.0")
    implementation("org.slf4j:slf4j-api:2.0.20")
    testRuntimeOnly("org.slf4j:slf4j-simple:2.0.20")
}

tasks.test {
    finalizedBy(tasks.jacocoTestReport)
    maxParallelForks = 6 // as classes de teste não dividem estado
    // crônicas de referência (P1-00): mudou uma, os testes rodam de novo
    inputs.dir("src/test/resources/referencia").withPropertyName("referencia").optional()
}

// Regrava as 10 crônicas de referência depois de uma mudança proposital no mundo.
tasks.register<Test>("atualizarReferencia") {
    description = "Regrava src/test/resources/referencia/*.txt"
    group = "verification"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter { includeTestsMatching("*ReferenciaTest*") }
    systemProperty("etrava.referencia.gravar", "true")
    systemProperty("etrava.referencia", file("src/test/resources/referencia").absolutePath)
    outputs.upToDateWhen { false }
}

// Cobertura mínima de 70% no core-sim (RNF-030).
tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    violationRules { rule { limit { minimum = "0.70".toBigDecimal() } } }
}
tasks.check { dependsOn(tasks.jacocoTestCoverageVerification) }
