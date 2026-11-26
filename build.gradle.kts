// ETRAVA — build raiz. Java 21 fixado por toolchain (D-001).
plugins { base }

allprojects {
    group = "etrava"
    version = "0.2.0"
}

subprojects {
    apply(plugin = "java")

    repositories { mavenCentral() }

    extensions.configure<JavaPluginExtension> {
        toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
    }

    tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }

    dependencies {
        "testImplementation"(platform("org.junit:junit-bom:5.14.4"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        systemProperty("etrava.content", rootProject.file("content").absolutePath)
        systemProperty("etrava.assets", rootProject.file("assets").absolutePath)
        // os testes leem os dados: mudou o conteúdo, o manifesto ou a configuração, rodam de novo
        inputs.dir(rootProject.file("content")).withPropertyName("conteudo")
        inputs.dir(rootProject.file("assets/manifest")).withPropertyName("manifestos")
        inputs.dir(rootProject.file("assets/config")).withPropertyName("configuracao")
    }
}

// O validador de conteúdo faz parte do build (RF-442).
tasks.named("check") { dependsOn(":tools:validateContent") }

// ---- verificar (P2-05): a verificação completa, em ordem, parando na primeira etapa que falhar ----
// build (testes, cobertura, validador) -> fumaça -> VT-01 -> VT-03 -> AT-16; no fim, tabela de tempos.
val etapasVerificar = listOf(
    "build" to ":verificarBuild",
    "fumaça" to ":game-client:fumaca",
    "vt01" to ":game-client:vt01",
    "vt03" to ":game-client:vt03",
    "at16" to ":game-client:at16"
)
val fimDasEtapas = java.util.concurrent.ConcurrentHashMap<String, Long>()
val relogioVerificar = LongArray(1)

tasks.register("verificarBuild") {
    group = "verification"
    description = "Etapa 1 de verificar: build de todos os subprojetos e o validador de conteúdo."
    dependsOn(subprojects.map { "${it.path}:build" })
    dependsOn(":tools:validateContent")
}

tasks.register("verificar") {
    group = "verification"
    description = "build, fumaça, VT-01, VT-03 e AT-16, nessa ordem; para na primeira falha e imprime os tempos."
    dependsOn(etapasVerificar.map { it.second })
    doLast {
        val fim = System.nanoTime()
        var anterior = relogioVerificar[0]
        val linhas = StringBuilder()
        linhas.append("\n=== verificar: tempo por etapa ===\n")
        linhas.append(String.format("%-10s %s%n", "etapa", "tempo"))
        for ((nome, caminho) in etapasVerificar) {
            val t = fimDasEtapas[caminho] ?: anterior
            val s = (t - anterior) / 1_000_000_000
            linhas.append(String.format("%-10s %3d min %02d s%n", nome, s / 60, s % 60))
            anterior = t
        }
        val total = (fim - relogioVerificar[0]) / 1_000_000_000
        linhas.append(String.format("%-10s %3d min %02d s%n", "TOTAL", total / 60, total % 60))
        println(linhas)
    }
}

gradle.taskGraph.whenReady { relogioVerificar[0] = System.nanoTime() }

gradle.projectsEvaluated {
    var anterior: String? = null
    for ((_, caminho) in etapasVerificar) {
        val tarefa = rootProject.tasks.findByPath(caminho) ?: error("tarefa $caminho não existe")
        tarefa.doLast { fimDasEtapas[caminho] = System.nanoTime() }
        val ant = anterior
        if (ant != null) {
            val tarefaAnterior = rootProject.tasks.getByPath(ant)
            tarefa.mustRunAfter(tarefaAnterior)
        }
        anterior = caminho
    }
    // a fumaça é um agregador: as três sementes também esperam o build terminar
    for (semente in 1..3) {
        rootProject.tasks.getByPath(":game-client:fumacaSemente$semente")
            .mustRunAfter(rootProject.tasks.getByPath(":verificarBuild"))
    }
}
