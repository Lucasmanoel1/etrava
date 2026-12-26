// Cliente do jogo: libGDX (LWJGL3). Só lê o estado da simulação e envia comandos.
import org.gradle.kotlin.dsl.support.serviceOf

plugins { application }

val gdxVersion = "1.14.2"
val mainClassName = "etrava.client.Lwjgl3Launcher"

dependencies {
    implementation(project(":core-sim"))
    implementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:$gdxVersion")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
    implementation("com.badlogicgames.gdx:gdx-freetype:$gdxVersion")
    runtimeOnly("com.badlogicgames.gdx:gdx-freetype-platform:$gdxVersion:natives-desktop")
    implementation("org.slf4j:slf4j-api:2.0.20")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.23.0")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.38")
}

application { mainClass.set(mainClassName) }

// Modo desenvolvimento: gradlew run
tasks.named<JavaExec>("run") {
    workingDir = rootDir
    jvmArgs(
        "-Detrava.home=${rootDir.absolutePath}", "-Detrava.dev=true",
        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"
    )
}

// ---- o executável da área de trabalho (D-232): tools/atalho compila isto e abre o que sair daqui ----
tasks.register("prepararJogo") {
    group = "application"
    description = "Compila o jogo em build/install e anota o Java certo, para o atalho da área de trabalho."
    dependsOn("installDist")
    val java = javaToolchains.launcherFor(project.java.toolchain).map { it.metadata.installationPath.asFile.absolutePath }
    val nota = layout.buildDirectory.file("install/java.txt").get().asFile
    doLast { nota.writeText(java.get()) }
}

// ---- Distribuição Windows: pasta com DividaDeSal.exe + Java embutido (D-014) ----
val packageInput = layout.buildDirectory.dir("package/input")
val packageOut = layout.buildDirectory.dir("package/out")

// O atlas pronto que vai no pacote (V8): o jogo abre uma vez, de janela oculta, monta o atlas e o
// grava em build/atlas-pronto. A chave vem do conteúdo dos PNG, então vale na máquina de quem instala
// (se a placa aceitar textura de 8192; senão o jogo monta o seu, como antes). Se falhar, o pacote sai sem ele.
val atlasProntoDir = layout.buildDirectory.dir("atlas-pronto")
val atlasPronto = tasks.register<JavaExec>("atlasPronto") {
    group = "distribution"
    description = "Monta o atlas dos sprites e grava em build/atlas-pronto, para ir no pacote."
    val user = layout.buildDirectory.dir("atlas-pronto-user").get().asFile
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(mainClassName)
    workingDir = rootDir
    isIgnoreExitValue = true
    jvmArgs("-Detrava.home=${rootDir.absolutePath}", "-Detrava.userdir=${user.absolutePath}",
        "-Detrava.cachedir=${atlasProntoDir.get().asFile.absolutePath}",
        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    args("--hidden", "--area=vila", "--bench=1")
    doFirst {
        atlasProntoDir.get().asFile.deleteRecursively()
        user.deleteRecursively()
        File(user, "opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0}") }
    }
}

val stagePackage = tasks.register<Sync>("stagePackage") {
    dependsOn(atlasPronto)
    from(atlasProntoDir) { into("cache"); include("atlas-*.bin") }
    from(tasks.jar)
    from(configurations.runtimeClasspath)
    from(rootProject.file("content")) { into("content") }
    from(rootProject.file("assets")) { into("assets") }
    into(packageInput)
}

tasks.register<Exec>("packageWin") {
    group = "distribution"
    description = "Gera build/package/out/DividaDeSal com DividaDeSal.exe e runtime embutido."
    dependsOn(stagePackage, ":tools:licensesStrict")
    val jdkHome = javaToolchains.launcherFor(java.toolchain).get().metadata.installationPath.asFile
    val outDir = packageOut.get().asFile
    val jarName = tasks.jar.get().archiveFileName.get()
    doFirst {
        // o runtime embutido tem arquivos somente leitura; sem isso o Windows não deixa apagar
        outDir.walkBottomUp().forEach { it.setWritable(true); it.delete() }
    }
    commandLine(
        File(jdkHome, "bin/jpackage").absolutePath,
        "--type", "app-image",
        "--name", "DividaDeSal",
        "--app-version", project.version.toString(),
        "--icon", file("pacote/etrava.ico").absolutePath,
        "--vendor", "Lucas",
        "--description", "Divida de Sal",
        "--input", packageInput.get().asFile.absolutePath,
        "--main-jar", jarName,
        "--main-class", mainClassName,
        "--dest", outDir.absolutePath,
        "--add-modules", "java.base,java.desktop,java.logging,java.management,java.naming,java.xml,jdk.unsupported",
        "--java-options", "-Detrava.home=\$APPDIR",
        "--java-options", "-Xmx1g"
    )
}

tasks.register<Zip>("distWin") {
    group = "distribution"
    description = "Compacta a pasta do jogo em build/package/DividaDeSal-<versão>-win.zip."
    dependsOn("packageWin")
    from(packageOut)
    // etapa 10 da demo: o que a pessoa lê antes de abrir o jogo, ao lado do DividaDeSal.exe
    from("pacote/LEIA-ME.txt") {
        into("DividaDeSal")
        filteringCharset = "UTF-8"
        val versao = project.version.toString()
        filter { it.replace("@VERSAO@", versao) }
    }
    from(rootProject.file("ASSETS_LICENSES.md")) { into("DividaDeSal"); rename { "LICENCAS.md" } }
    archiveFileName.set("DividaDeSal-${project.version}-win.zip")
    destinationDirectory.set(layout.buildDirectory.dir("package"))
}

// ---- etapa 10 da demo: o zip aberto como num PC sem Java nem o projeto ----
// gradlew :game-client:testePacote: extrai o zip numa pasta com espaço e acento, limpa JAVA_HOME e o PATH, dá um
// APPDATA vazio com acento no nome e deixa o jogador automático jogar 40 s pelo DividaDeSal.exe, com a janela oculta.
tasks.register<Exec>("testePacote") {
    group = "verification"
    description = "Extrai o zip da distribuição e joga 40 s pelo DividaDeSal.exe, sem Java no ambiente."
    dependsOn("distWin")
    val zip = layout.buildDirectory.file("package/DividaDeSal-${project.version}-win.zip").get().asFile
    val raiz = layout.buildDirectory.dir("teste-pacote").get().asFile
    val jogo = File(raiz, "Área de Trabalho")
    val perfil = File(raiz, "João da Silva")
    val windows = System.getenv("SystemRoot") ?: "C:\\Windows"
    val arquivos = project.serviceOf<ArchiveOperations>()
    val copia = project.serviceOf<FileSystemOperations>()
    doFirst {
        raiz.walkBottomUp().forEach { it.setWritable(true); it.delete() }
        copia.copy { from(arquivos.zipTree(zip)); into(jogo) }
        File(perfil, "Divida de Sal/opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0}") }
        for (f in listOf("DividaDeSal.exe", "LEIA-ME.txt", "LICENCAS.md"))
            check(File(jogo, "DividaDeSal/$f").isFile) { "falta $f no zip" }
        workingDir = perfil
    }
    environment = mapOf("SystemRoot" to windows, "PATH" to "$windows\\System32;$windows",
        "APPDATA" to perfil.absolutePath, "TEMP" to System.getenv("TEMP"), "TMP" to System.getenv("TEMP"))
    commandLine(File(jogo, "DividaDeSal/DividaDeSal.exe").absolutePath, "--hidden", "--bot=40", "--vel=3", "--seed=10")
    doLast {
        val linhas = File(perfil, "Divida de Sal/logs/etrava.log").readLines()
        val ruins = linhas.filter { it.contains("ERROR") || it.contains("placeholder") || it.contains("fonte embutida") }
        linhas.filter { it.contains("ETRAVA iniciando") || it.contains("Atlas '") || it.contains("BOT terminou") }.forEach { println(it) }
        check(ruins.isEmpty()) { "problema no pacote: " + ruins.first() }
        check(linhas.any { it.contains("BOT terminou") }) { "o jogo do pacote não chegou ao fim da sessão" }
        println("PACOTE ok: ${zip.name}, ${zip.length() / 1_048_576} MB")
    }
}

// ---- AT-16: o jogo roda sem 10 assets, com placeholders e avisos no log ----
// gradlew at16 [-Psemente=N]: copia content/ e assets/, apaga 10 arquivos de asset ao acaso,
// deixa o jogador automático jogar 60 s com a janela oculta e confere a saída e o log.
tasks.register<JavaExec>("at16") {
    group = "verification"
    description = "AT-16: roda o jogo sem 10 assets sorteados; falha se cair ou se o log não avisar."
    val home = layout.buildDirectory.dir("at16/home").get().asFile
    val user = layout.buildDirectory.dir("at16/user").get().asFile
    val seed = (findProperty("semente") as String?)?.toLong() ?: 16L
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(mainClassName)
    workingDir = rootDir
    jvmArgs("-Detrava.home=${home.absolutePath}", "-Detrava.userdir=${user.absolutePath}",
        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    args("--hidden", "--bot=60", "--vel=3", "--seed=$seed")
    doFirst {
        home.deleteRecursively()
        user.deleteRecursively()
        rootProject.file("content").copyRecursively(File(home, "content"))
        rootProject.file("assets").copyRecursively(File(home, "assets"))
        File(user, "opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0}") }
        val assetFiles: List<File> = File(home, "assets").walkTopDown()
            .filter { it.isFile && !it.path.contains("manifest") && it.extension != "txt" && it.extension != "yaml" }
            .sortedBy { it.path }.toList()
        val removed: List<File> = assetFiles.shuffled(kotlin.random.Random(seed)).take(10)
        for (f in removed) {
            println("AT-16: removido " + f.relativeTo(home))
            f.delete()
        }
    }
    doLast {
        val log = File(user, "logs/etrava.log").readText()
        val warnings = log.lines().count { it.contains("WARN") && (it.contains("placeholder") || it.contains("silêncio") || it.contains("fonte embutida")) }
        println("AT-16: jogo rodou e saiu normalmente; $warnings aviso(s) de asset ausente no log")
        check(log.contains("BOT terminou")) { "o jogo não chegou ao fim da sessão automática" }
        check(warnings > 0) { "nenhum aviso de asset ausente no log" }
    }
}

// ---- fumaça (P2-04): o jogo inteiro em três sementes, visitando todas as áreas ----
// gradlew :game-client:fumaca: janela oculta, jogador automático (--bot=90 --vel=6) e o comando de console
// `fumaca` no quadro 60 (visitar tudo e, depois, a viagem de ida e volta da R1-09); falha com qualquer ERROR no log,
// qualquer "VISITAR ... FALHOU", qualquer "VIAGEM ... FALHOU", viagem sem as duas pernas ok ou sem "BOT terminou".
val temposFumaca = LongArray(4)
for (semente in 1..3) {
    tasks.register<JavaExec>("fumacaSemente$semente") {
        run {
            val user = layout.buildDirectory.dir("fumaca/user$semente").get().asFile
            classpath = sourceSets["main"].runtimeClasspath
            mainClass.set(mainClassName)
            workingDir = rootDir
            jvmArgs("-Detrava.home=${rootDir.absolutePath}", "-Detrava.userdir=${user.absolutePath}",
                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
            args("--hidden", "--debug", "--bot=90", "--vel=6", "--seed=$semente", "--cmdat=60:fumaca")
            if (semente > 1) mustRunAfter("fumacaSemente${semente - 1}")
            doFirst {
                temposFumaca[semente] = System.nanoTime()
                user.deleteRecursively()
                File(user, "opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0}") }
            }
            doLast {
                temposFumaca[semente] = System.nanoTime() - temposFumaca[semente]
                val linhas = File(user, "logs/etrava.log").readLines()
                val erros = linhas.filter { it.contains("ERROR") }
                val falhas = linhas.filter { it.contains("VISITAR") && it.contains("FALHOU") }
                val ok = linhas.count { it.contains("VISITAR") && it.trim().endsWith(" ok") }
                val viagemFalhas = linhas.filter { it.contains("VIAGEM") && it.contains("FALHOU") }
                val viagemOk = linhas.filter { it.contains("VIAGEM") && it.trim().endsWith(" ok") }
                println("FUMACA semente $semente: $ok área(s) visitada(s) ok, ${falhas.size} falha(s), ${erros.size} ERROR")
                linhas.filter { it.contains("VISITAR fim") }.forEach { println(it) }
                linhas.filter { it.contains("VIAGEM ") }.forEach { println(it) }
                check(erros.isEmpty()) { "ERROR no log (semente $semente): " + erros.first() }
                check(falhas.isEmpty()) { "visita falhou (semente $semente): " + falhas.first() }
                check(viagemFalhas.isEmpty()) { "viagem falhou (semente $semente): " + viagemFalhas.first() }
                check(viagemOk.size == 2) { "a viagem de ida e volta não terminou ok (semente $semente): ${viagemOk.size} de 2 pernas" }
                check(linhas.any { it.contains("BOT terminou") }) { "sem 'BOT terminou' (semente $semente)" }
                check(linhas.any { it.contains("VISITAR fim") }) { "a visita não terminou (semente $semente)" }
            }
        }
    }
}
tasks.register("fumaca") {
    group = "verification"
    description = "Fumaça: sementes 1, 2 e 3 com janela oculta, bot e visitar tudo; falha com ERROR, VISITAR FALHOU ou sem BOT terminou."
    dependsOn("fumacaSemente1", "fumacaSemente2", "fumacaSemente3")
    doLast { println("FUMACA: tempo total das três execuções ${(temposFumaca[1] + temposFumaca[2] + temposFumaca[3]) / 1_000_000_000} s") }
}

// ---- VT-01 (Fase V): o zoom nunca trava depois de abrir e fechar painéis ----
// gradlew vt01 [-Psemente=N] [-Psegundos=S]: o jogador automático abre, rola e fecha painéis
// (caderno, mochila, ficha, mapa, conversa, comércio/contêiner, pausa, console) e, a cada
// fechamento, gira a roda pelo processador de entrada real e confere que a escala mudou.
tasks.register<JavaExec>("vt01") {
    group = "verification"
    description = "VT-01: zoom responde depois de cada painel fechado (jogador automático, janela oculta)."
    val user = layout.buildDirectory.dir("vt01/user").get().asFile
    val seed = (findProperty("semente") as String?)?.toLong() ?: 1L
    val seconds = (findProperty("segundos") as String?)?.toInt() ?: 150
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(mainClassName)
    workingDir = rootDir
    jvmArgs("-Detrava.home=${rootDir.absolutePath}", "-Detrava.userdir=${user.absolutePath}",
        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    args("--hidden", "--debug", "--paineis", "--bot=$seconds", "--seed=$seed")
    doFirst {
        user.deleteRecursively()
        File(user, "opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0}") }
    }
    doLast {
        val log = File(user, "logs/etrava.log").readText()
        val m = Regex("""VT-01 zoom: (\d+) verificações, (\d+) falhas""").find(log)
            ?: throw GradleException("o jogo não chegou ao fim da sessão automática")
        val (checks, fails) = m.destructured
        println("VT-01: $checks verificações de zoom depois de fechar um painel, $fails falha(s)")
        check(checks.toInt() >= 200) { "poucas verificações ($checks); a sessão foi curta demais" }
        check(fails.toInt() == 0) { "o zoom não respondeu $fails vez(es) — ver WARN VT-01 no log" }
    }
}

// ---- Capturas (Fase V, SPEC-visual §9.1) ----
// gradlew captures -Proteiro=v0 [-Psaida=docs/capturas/v0]: roda tools/capturas/<roteiro>.yaml com a
// janela oculta e grava as PNGs, relatorio.csv e contato.png (padrão: build/capturas/<roteiro>).
fun captureTask(name: String, script: String, outDir: File, check: Boolean) = tasks.register<JavaExec>(name) {
    group = "verification"
    val user = layout.buildDirectory.dir("capturas-user/$name").get().asFile
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(mainClassName)
    workingDir = rootDir
    jvmArgs("-Detrava.home=${rootDir.absolutePath}", "-Detrava.userdir=${user.absolutePath}",
        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    // o atlas pronto (V8) fica fora da pasta de usuário, que é apagada a cada rodada
    jvmArgs("-Detrava.cachedir=" + layout.buildDirectory.dir("atlas-cache").get().asFile.absolutePath)
    // -Pso=tela1,tela2: só essas telas do roteiro (campo "tela" da cena)
    (findProperty("so") as String?)?.let { jvmArgs("-Detrava.capturas.so=$it") }
    args("--hidden", "--roteiro=" + rootProject.file("tools/capturas/$script.yaml").absolutePath,
        "--saida=" + outDir.absolutePath)
    doFirst {
        user.deleteRecursively()
        File(user, "opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0}") }
    }
    doLast {
        val log = File(user, "logs/etrava.log").readText()
        val m = Regex("""CAPTURAS terminou: (\d+) cenas, (\d+) salvas, visibilidade: (\d+) medidas, (\d+) falhas""").find(log)
            ?: throw GradleException("o roteiro não chegou ao fim — ver $user/logs/etrava.log")
        val (scenes, saved, measured, fails) = m.destructured
        println("Capturas: $scenes cenas, $saved salvas em $outDir; visibilidade: $measured medidas, $fails falha(s)")
        // VT-09: checagem de limites da interface; -Pestrito faz a tarefa falhar se houver problema
        val lim = Regex("""LIMITES terminou: (\d+) cenas, (\d+) problemas""").find(log)
        if (lim != null) {
            val (limScenes, limProblems) = lim.destructured
            println("Limites: $limScenes cenas, $limProblems problemas (ver $outDir/relatorio_limites.csv)")
            if (findProperty("estrito") != null) check(limProblems.toInt() == 0) { "VT-09: $limProblems problema(s) de limites" }
        }
        if (check) {
            check(measured.toInt() > 0) { "nenhuma medida de visibilidade" }
            check(fails.toInt() == 0) { "VT-03: $fails medida(s) abaixo do mínimo — ver $outDir/relatorio.csv" }
        }
    }
}

val roteiro = (findProperty("roteiro") as String?) ?: "v0"
captureTask("captures", roteiro,
    (findProperty("saida") as String?)?.let { rootProject.file(it) } ?: layout.buildDirectory.dir("capturas/$roteiro").get().asFile,
    false).configure { description = "Roda um roteiro de capturas (tools/capturas/<roteiro>.yaml)." }
captureTask("vt03", "visibilidade", layout.buildDirectory.dir("capturas/visibilidade").get().asFile, true)
    .configure { description = "VT-03: o jogador se destaca do chão em todas as horas, zooms e áreas abertas." }

// Testes do cliente sem janela: backend headless do libGDX (V0).
dependencies {
    testImplementation("com.badlogicgames.gdx:gdx-backend-headless:$gdxVersion")
    testRuntimeOnly("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-desktop")
}

// R5-17: medição de desempenho numa área e lugar escolhidos, em 1920 × 1080, com a janela oculta (D-248);
// -Ptela mede em tela cheia, no monitor principal. gradlew :game-client:bench -Parea=brasa_velha -Pcmds="tp 60 17;hora 21;zoom 1" [-Psegundos=10]
// O resultado (média, 1 % pior, chamadas por quadro) vai para o log, numa linha "BENCH".
tasks.register<JavaExec>("bench") {
    group = "verification"
    description = "Mede o desempenho (--bench) numa área, com a janela oculta (-Ptela: em tela cheia); -Parea, -Pcmds (separados por ;), -Psegundos."
    val user = layout.buildDirectory.dir("bench/user").get().asFile
    val area = (findProperty("area") as String?) ?: "vila"
    val cmds = ((findProperty("cmds") as String?) ?: "").split(";").map { it.trim() }.filter { it.isNotEmpty() }
    val segundos = (findProperty("segundos") as String?) ?: "10"
    val tela = hasProperty("tela")
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(mainClassName)
    workingDir = rootDir
    jvmArgs("-Detrava.home=${rootDir.absolutePath}", "-Detrava.userdir=${user.absolutePath}",
        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    args(listOf("--debug", "--area=$area", "--bench=$segundos") + (if (tela) emptyList() else listOf("--hidden")) + cmds.map { "--cmd=$it" })
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    doFirst {
        user.deleteRecursively()
        File(user, "opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0,\"telaCheia\":$tela}") }
    }
}

// ---- R8-04 (ET-13): a sessão de resistência, com viagem entre as regiões ----
// gradlew :game-client:resistencia [-Psegundos=10800] [-Psemente=101]: o jogador automático joga sem --debug, janela
// oculta, --vel=6, e viaja de vez em quando. Falha com ERROR no log, sem "BOT terminou", com 0 viagens terminadas ou
// com a memória subindo sem parar (heap da última amostra acima de 2 × a mediana das amostras entre 10 e 20 min).
tasks.register<JavaExec>("resistencia") {
    group = "verification"
    description = "ET-13: sessão longa do jogador automático com viagem; -Psegundos (padrão 10800), -Psemente (padrão 101)."
    val user = layout.buildDirectory.dir("resistencia/user").get().asFile
    val seconds = (findProperty("segundos") as String?)?.toInt() ?: 10800
    val seed = (findProperty("semente") as String?)?.toLong() ?: 101L
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(mainClassName)
    workingDir = rootDir
    jvmArgs("-Detrava.home=${rootDir.absolutePath}", "-Detrava.userdir=${user.absolutePath}",
        "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    args("--hidden", "--bot=$seconds", "--vel=6", "--seed=$seed")
    doFirst {
        user.deleteRecursively()
        File(user, "opcoes.json").apply { parentFile.mkdirs(); writeText("{\"volumeGeral\":0.0}") }
    }
    doLast {
        val linhas = File(user, "logs/etrava.log").readLines()
        val erros = linhas.filter { it.contains("ERROR") }
        val fim = linhas.lastOrNull { it.contains("BOT terminou") }
        val amostras = linhas.mapNotNull { Regex("""Bot: (\d+) ações, (\d+) s, .*heap (\d+) MB""").find(it) }
            .map { Triple(it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt()) }
        println("RESISTENCIA: heap depois do GC (s:MB) " + amostras.joinToString(" ") { "${it.second}:${it.third}" })
        linhas.filter { it.contains("Bot: ") }.forEach { println(it) }
        fim?.let { println(it) }
        check(erros.isEmpty()) { "ERROR no log: " + erros.first() }
        check(fim != null) { "sem 'BOT terminou': o jogo não chegou ao fim da sessão" }
        val viagens = Regex("""(\d+) viagens terminadas""").find(fim)?.groupValues?.get(1)?.toInt() ?: 0
        check(viagens > 0) { "o robô não terminou nenhuma viagem" }
        val janela = amostras.filter { it.second in 600..1200 }.map { it.third }.sorted()
        if (janela.isEmpty()) println("RESISTENCIA: sessão curta, sem amostras entre 10 e 20 min; a memória não foi conferida")
        else {
            val mediana = janela[janela.size / 2]
            val ultima = amostras.last().third
            check(ultima <= 2 * mediana) { "a memória sobe sem parar: última amostra $ultima MB, mediana de 10 a 20 min $mediana MB" }
            println("RESISTENCIA: memória estável (última $ultima MB, mediana de 10 a 20 min $mediana MB)")
        }
    }
}

// U4: o número da versão vai para dentro do jogo (canto do menu), num recurso gerado do version do Gradle
val versaoDoJogo = project.version.toString()
val gerarVersao by tasks.registering {
    val saida = layout.buildDirectory.dir("gerado/versao")
    inputs.property("versao", versaoDoJogo)
    outputs.dir(saida)
    doLast { saida.get().file("etrava/versao.txt").asFile.apply { parentFile.mkdirs(); writeText(versaoDoJogo) } }
}
sourceSets["main"].resources.srcDir(gerarVersao)
