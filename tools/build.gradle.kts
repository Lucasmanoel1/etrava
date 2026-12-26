// Ferramentas de desenvolvimento em linha de comando.
dependencies {
    implementation(project(":core-sim"))
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.23.0")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.20")
}

tasks.register<JavaExec>("validateContent") {
    group = "verification"
    description = "Valida o conteúdo em content/. Falha quebra o build."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.ValidateContent")
    args(rootProject.file("content").absolutePath, rootProject.file("assets").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("generateEstrutura") {
    group = "assets"
    description = "Gera o mapa da estrutura enterrada (content/areas/estrutura.tmj). Sobrescreve o arquivo."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateEstrutura")
    args(rootProject.file("content/areas/estrutura.tmj").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("generateRegion") {
    group = "assets"
    description = "Gera os mapas da região (vila, estrada e interiores) em content/areas. Sobrescreve os arquivos."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateRegion")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("generateAudio") {
    group = "assets"
    description = "Gera o áudio provisório (música, ambiente e efeitos) em assets/audio e o manifesto. Sobrescreve."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.audio.GenerateAudio")
    args(rootProject.file("assets").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Xmx1g")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// Converte os WAV recém-gerados em OGG Vorbis (RF-422). Pede Python com o módulo soundfile.
tasks.register<Exec>("encodeAudio") {
    group = "assets"
    description = "Converte assets/audio de WAV para OGG (python + soundfile). Roda depois de generateAudio."
    workingDir = rootDir
    commandLine(System.getenv("ETRAVA_PYTHON") ?: "python", "tools/scripts/wav2ogg.py", "assets/audio")
}
tasks.named("generateAudio") { finalizedBy("encodeAudio") }

tasks.register<JavaExec>("licenses") {
    group = "assets"
    description = "Gera ASSETS_LICENSES.md a partir dos manifestos de assets."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.GenerateLicenses")
    args(rootProject.file("assets").absolutePath, rootProject.file("ASSETS_LICENSES.md").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// Usado pelo empacotamento: não deixa sair release com asset sem origem/licença (RF-426).
tasks.register<JavaExec>("licensesStrict") {
    group = "assets"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.GenerateLicenses")
    args(rootProject.file("assets").absolutePath, rootProject.file("ASSETS_LICENSES.md").absolutePath, "--strict")
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("simulate") {
    group = "verification"
    description = "Simulação headless: gradlew simulate --args=\"--dias 30 --semente 42 --politica parado\""
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.Simulate")
    workingDir = rootDir
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("importIllustrations") {
    group = "assets"
    description = "Converte as ilustrações brutas de arte-bruta/ilustracoes (menu, mapa, epílogo) para a paleta do jogo."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.ImportIllustrations")
    args(rootProject.file("arte-bruta/ilustracoes").absolutePath, rootProject.file("assets").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("importPortraits") {
    group = "assets"
    description = "Converte os retratos brutos de arte-bruta/retratos para a paleta do jogo e atualiza o manifesto."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.ImportPortraits")
    args(rootProject.file("arte-bruta/retratos").absolutePath, rootProject.file("assets").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// ---- Fase V: pipeline de arte (SPEC-visual §2.3). O Blender fica fora do build do jogo.
fun artArgs(modo: String): List<String> {
    val a = mutableListOf(rootDir.absolutePath, modo)
    (project.findProperty("so") as String?)?.let { a.add("--so=$it") }
    if (project.hasProperty("force")) a.add("--force")
    if (project.hasProperty("rebase")) a.add("--rebase")
    (project.findProperty("processos") as String?)?.let { a.add("--processos=$it") }
    (project.findProperty("dispositivo") as String?)?.let { a.add("--dispositivo=$it") }
    return a
}

tasks.register<JavaExec>("renderArt") {
    group = "assets"
    description = "Renderiza no Blender o que mudou (cache por hash) e pixeliza. -Pso=avel,carvalho limita; -Pforce refaz; -Pprocessos=N limita os Blender simultâneos; -Pdispositivo=HIP usa a GPU (padrões em local.properties)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.pixel.RenderArt")
    args(artArgs("render"))
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true", "-Xmx8g", "-XX:+UseG1GC", "-XX:G1PeriodicGCInterval=3000", "-XX:MinHeapFreeRatio=10", "-XX:MaxHeapFreeRatio=30")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// F4-09: retrato de NPC feito no Blender (busto) + pixelizador. -Pnpc=fn_supervisor[,outro]; -PsoPixel só repixeliza.
tasks.register<JavaExec>("renderRetrato") {
    group = "assets"
    description = "Retrato 96x128 de NPC pelo Blender (tools/blender/retratos/<npc>.yaml) e pixelizador; atualiza retratos.yaml. -Pnpc=id[,id]."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.pixel.RetratoBlender")
    val npc = (project.findProperty("npc") as String?) ?: ""
    args(listOfNotNull(rootDir.absolutePath, npc, if (project.hasProperty("soPixel")) "--so-pixel" else null))
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true", "-Xmx2g")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("pixelize") {
    group = "assets"
    description = "Só o pixelizador, sobre os passes já renderizados em build/render (itera no visual sem o Blender)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.pixel.RenderArt")
    args(artArgs("pixelize"))
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true", "-Xmx8g", "-XX:+UseG1GC", "-XX:G1PeriodicGCInterval=3000", "-XX:MinHeapFreeRatio=10", "-XX:MaxHeapFreeRatio=30")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("conjuntos") {
    group = "assets"
    description = "F3-01: preenche `set` (conjunto de atlas) nas entradas de arte.yaml que ainda não o têm, sem render."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.pixel.RenderArt")
    args(rootDir.absolutePath, "conjuntos")
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("sheets") {
    group = "assets"
    description = "Folhas de contato e GIFs da arte nova em build/revisao (SPEC-visual §9.2)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.pixel.Revisao")
    args(rootDir.absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("menuGif") {
    group = "assets"
    description = "Refaz docs/capturas/v7/menu.gif da sequência da cena menu_gif (gradlew :game-client:captures -Proteiro=v7_telas -Pso=menu_gif)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.pixel.MontarGif")
    args(rootProject.file("docs/capturas/v7/telas/menu_gif_seq").absolutePath, rootProject.file("docs/capturas/v7/menu.gif").absolutePath, "15")
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<Exec>("blenderTeste") {
    group = "verification"
    description = "Teste do pipeline: o cubo de 1 m renderizado cai exatamente no losango de um tile (precisa do Blender)."
    workingDir = rootDir
    val exe = System.getenv("BLENDER") ?: "C:/Program Files/Blender Foundation/Blender 5.3/blender.exe"
    doFirst {
        file("build/render").mkdirs()
        file("build/render/_teste_cubo.json").writeText("{\"tipo\":\"cubo\",\"id\":\"cubo\",\"saida\":\"build/render/_teste_cubo\"}")
    }
    commandLine(exe, "-b", "--factory-startup", "-noaudio", "-P", "tools/blender/entrada.py", "--", "build/render/_teste_cubo.json")
}

tasks.register<JavaExec>("importTextures") {
    group = "assets"
    description = "Funil de textura: arte-bruta/texturas (Dreamina) → tools/blender/texturas (luminância repetível)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.pixel.ImportTextures")
    args(rootProject.file("arte-bruta/texturas").absolutePath, rootProject.file("tools/blender/texturas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// ---- Fase U (U1-01): kit da interface pelo Blender, duas peles. Um Blender só; ~1,5 min.
tasks.register<Exec>("uiKit") {
    group = "assets"
    description = "Renderiza o kit da interface no Blender e pixeliza: assets/ui/peles/<pele>/, assets/config/ui_peles.yaml, docs/capturas/u1/prancha_kit.png."
    workingDir = rootProject.projectDir
    commandLine(System.getenv("ETRAVA_PYTHON") ?: "python", "tools/blender/ui/gerar_kit.py")
}

// ---- V7: tema da interface (9-patches, botões, molduras, cursores) desenhado por código na paleta v3.
tasks.register<JavaExec>("generateUi") {
    group = "assets"
    description = "Gera o tema da interface em assets/ui, os manifestos e a prancha docs/capturas/v7/prancha_tema.png."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.art.ui.GenerateUi")
    args(rootProject.file("assets").absolutePath, rootProject.file("docs/capturas/v7/prancha_tema.png").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Djava.awt.headless=true")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// P3-03: desfechos
tasks.register<JavaExec>("desfechos") {
    group = "verification"
    description = "Matriz arco x desfecho x frequência: gradlew :tools:desfechos [-Pdias=60] [-Psementes=20] [-Ppolitica=parado]"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.Desfechos")
    workingDir = rootDir
    args(
        "--dias", (project.findProperty("dias") ?: "60").toString(),
        "--sementes", (project.findProperty("sementes") ?: "20").toString(),
        "--politica", (project.findProperty("politica") ?: "parado").toString(),
        "--ritmo", (project.findProperty("ritmo") ?: "normal").toString(),
        "--saida", rootProject.file("build/relatorio/desfechos.md").absolutePath
    )
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// P3-01: roteiro
tasks.register<JavaExec>("roteiro") {
    group = "verification"
    description = "Roteiro de leitura dos diálogos em build/roteiro (um .md por NPC e indice.md). -Pnpc=avel limita a um NPC."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.Roteiro")
    args(rootProject.file("content").absolutePath, rootProject.file("build/roteiro").absolutePath,
        (project.findProperty("npc") as String?) ?: "")
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// P3-02: relatorio
tasks.register<JavaExec>("relatorio") {
    group = "verification"
    description = "Relatório de conteúdo para o diretor: build/relatorio/conteudo.md."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.Relatorio")
    args(rootProject.file("content").absolutePath, rootProject.file("build/relatorio/conteudo.md").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// R4-01: lutas
tasks.register<JavaExec>("lutas") {
    group = "verification"
    description = "Linha de base do combate: N lutas por configuração em build/relatorio/lutas.md. gradlew :tools:lutas [-Pconfig=padrao] [-Plutas=200]"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.Lutas")
    workingDir = rootDir
    args(
        // gradleProperty, não findProperty: sem -Plutas, findProperty("lutas") acharia esta tarefa
        "--config", providers.gradleProperty("config").getOrElse("padrao"),
        "--lutas", providers.gradleProperty("lutas").getOrElse("200"),
        "--saida", rootProject.file("build/relatorio/lutas.md").absolutePath
    )
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// R2-06
tasks.register<JavaExec>("generateBrasaVelha") {
    group = "assets"
    description = "Gera o mapa da fatia de Brasa-Velha (content/areas/brasa_velha.tmj). Sobrescreve o arquivo."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateBrasaVelha")
    args(rootProject.file("content/areas/brasa_velha.tmj").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// R5-11
tasks.register<JavaExec>("generateBrasaVelhaInteriores") {
    group = "assets"
    description = "Gera os cinco interiores de Brasa-Velha (content/areas/bv_*.tmj). Sobrescreve os arquivos."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateBrasaVelhaInteriores")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// R5-14
tasks.register<JavaExec>("generateEstradaCobre") {
    group = "assets"
    description = "Gera os mapas da estrada do cobre (content/areas/cobre_trecho_a, cobre_vau, cobre_trecho_b). Sobrescreve os arquivos."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateEstradaCobre")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// F1-04
tasks.register<JavaExec>("generateFornal") {
    group = "assets"
    description = "Gera a oficina provisória de Fornal (content/areas/fornal_oficina.tmj). Sobrescreve o arquivo."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateFornal")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// F2-06
tasks.register<JavaExec>("generateFornalFundo") {
    group = "assets"
    description = "Gera o mapa do Fundo de Fornal (content/areas/fornal_fundo.tmj). Sobrescreve o arquivo."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateFornalFundo")
    args(rootProject.file("content/areas/fornal_fundo.tmj").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// D-234
tasks.register<JavaExec>("generateFornalLanternas") {
    group = "assets"
    description = "Gera a Rua das Lanternas e os seis interiores dela (content/areas/fornal_*.tmj). Sobrescreve os arquivos."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateFornalLanternas")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// D-239: o interior das casas de gente
tasks.register<JavaExec>("generateCasas") {
    group = "assets"
    description = "Interiores das casas de gente (content/areas/fornal_casa_*.tmj, D-239)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateCasas")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

tasks.register<JavaExec>("generateCasasCovelas") {
    group = "assets"
    description = "Interiores das nove casas de Covelas (content/areas/vila_casa_*.tmj, D-243)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateCasasCovelas")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// F5-05
tasks.register<JavaExec>("generateFornalMeio") {
    group = "assets"
    description = "Gera o mapa do Meio de Fornal (content/areas/fornal_meio.tmj). Sobrescreve o arquivo."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateFornalMeio")
    args(rootProject.file("content/areas/fornal_meio.tmj").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// F5-06
tasks.register<JavaExec>("generateFornalInteriores") {
    group = "assets"
    description = "Gera os quatro interiores de Fornal (quarto, caldeiraria, assembleia, bar). Sobrescreve os arquivos."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.maps.GenerateFornalInteriores")
    args(rootProject.file("content/areas").absolutePath)
    jvmArgs("-Dstdout.encoding=UTF-8")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}

// Etapa 9 da demo: 60 dias × duas origens × N sementes × três jeitos de jogar, sem janela
tasks.register<JavaExec>("testeDaDemo") {
    group = "verification"
    description = "Teste geral da demo, em build/relatorio/demo.md: gradlew :tools:testeDaDemo [-Psementes=20] [-Pthreads=4] [-Ppolitica=curioso]"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("etrava.tools.TesteDaDemo")
    workingDir = rootDir
    args(
        "--sementes", (project.findProperty("sementes") ?: "20").toString(),
        "--threads", (project.findProperty("threads") ?: "4").toString(),
        "--politica", (project.findProperty("politica") ?: "").toString(),
        "--saida", rootProject.file("build/relatorio/demo.md").absolutePath
    )
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-Xmx900m")
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
}
