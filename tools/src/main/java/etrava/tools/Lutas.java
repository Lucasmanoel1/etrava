package etrava.tools;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.api.WorldView;
import etrava.sim.content.ContentDb;
import etrava.sim.content.EncounterDef;
import etrava.sim.content.EnemyDef;
import etrava.sim.rules.Effect;
import etrava.sim.time.GameClock;
import etrava.sim.world.EnemyState;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

/**
 * Linha de base do combate (R4-01, ARQUITETURA 5.3, PLANO 2.5 A6): N lutas por configuração,
 * jogador da {@link PoliticaDeLuta} contra um bando, e a tabela de vitória, fuga, derrota e empate.
 * Uso: {@code gradlew :tools:lutas [-Pconfig=padrao] [-Plutas=200]}. Com {@code -Pconfig=briga}, mede os encontros
 * {@code brawl} do conteúdo, cada um na sua área, de punho e agarrando o que houver no chão (D-250).
 */
public final class Lutas {
    /** Área de campo aberto em que toda luta acontece. */
    static final String AREA = "estrada";
    /** Teto de uma luta: 5 min de tempo de combate (os tempos do combate são em segundos reais). */
    static final long TETO_TICKS = 5L * 60 * GameClock.TICKS_PER_SECOND;
    /** O jogador fugiu quando está a mais de leash + isto de todos os inimigos hostis. */
    static final double FOLGA_DA_FUGA = 5;

    /** D-252: fim do nome do bando nas linhas em que o robô vai direto em quem o puxa. */
    static final String MIRA = " (mira o chefe)";

    enum Desfecho { VITORIA, FUGA, DERROTA, EMPATE }

    /** Uma configuração: Luta do jogador, bando (inimigo, quantos, como aparece na tabela), se foge e arma extra. */
    record Configuracao(int luta, String inimigo, int quantos, String bando, boolean foge, String arma) {
        String encontro() { return "lutas_" + inimigo + "_" + quantos; }
    }

    /** Resultado de uma luta. */
    record Resultado(Desfecho desfecho, double vidaNoFim, long ticks) {}

    /** A companheira de teste da coluna "com aliada" (R4-04b): ficha {@code aliada_lanca}, só nesta ferramenta. */
    static final String ALIADA = "lutas_aliada";

    /** Uma luta: partida nova com a semente dada, o bando aparece a 12 m, a política luta até o fim. */
    static Resultado lutar(ContentDb db, Configuracao cfg, long semente, boolean comAliada) {
        Simulation sim = Simulation.newGame(db, semente, AREA);
        WorldView v = sim.view();
        if (!v.enemies().isEmpty()) throw new IllegalStateException("inimigos na área antes da luta (semente " + semente + ")");
        sim.stateWorld().skills.put("luta", (double) cfg.luta()); // preparação, como nos testes de combate
        if (cfg.arma() != null) {
            sim.applyNow(List.of(new Effect.Give(cfg.arma(), 1, 0)));
            sim.submit(new Command.Equip(cfg.arma()));
            sim.stepPaused();
        }
        if (comAliada) {
            sim.applyNow(List.of(new Effect.Party(ALIADA, true)));
            sim.step(); // o seguirGrupo põe a companheira ao lado do jogador
        }
        sim.applyNow(List.of(new Effect.Encounter(cfg.encontro())));
        if (v.enemies().isEmpty()) throw new IllegalStateException("o encontro " + cfg.encontro() + " não apareceu");

        PoliticaDeLuta politica = new PoliticaDeLuta(db, cfg.foge());
        politica.miraOChefe = cfg.bando().endsWith(MIRA);
        return correr(db, sim, politica, AREA);
    }

    /** Uma briga do conteúdo: o jogador começa a uns 4 m de quem a abre, na área dela, com o equipamento da origem. */
    static Resultado brigar(ContentDb db, EncounterDef enc, int luta, boolean agarra, long semente) {
        Simulation sim = Simulation.newGame(db, semente, enc.area());
        sim.combat().leaveArea(); // se a área já recebeu alguém, a medida é só desta briga
        sim.stateWorld().skills.put("luta", (double) luta);
        sim.applyNow(List.of(new Effect.Encounter(enc.id())));
        WorldView v = sim.view();
        if (v.enemies().isEmpty()) throw new IllegalStateException("a briga " + enc.id() + " não apareceu");
        EnemyState e = v.enemies().get(0);
        lugar:
        for (double dist = 4; dist >= 1; dist -= 0.5) {
            for (int i = 0; i < 16; i++) {
                double x = e.x + Math.cos(i * Math.PI / 8) * dist, y = e.y + Math.sin(i * Math.PI / 8) * dist;
                if (sim.nav().isBlockedAt(x, y) || !sim.nav().lineClear(e.x, e.y, x, y)) continue;
                sim.stateWorld().player.x = x; // preparação, como nos testes de combate
                sim.stateWorld().player.y = y;
                break lugar;
            }
        }
        return correr(db, sim, PoliticaDeLuta.deBriga(db, agarra), enc.area());
    }

    /** Joga a política até um desfecho. Pedir para parar conta como derrota. */
    private static Resultado correr(ContentDb db, Simulation sim, PoliticaDeLuta politica, String area) {
        WorldView v = sim.view();
        long inicio = v.clock().tick();
        for (long t = 0; t < TETO_TICKS; t++) {
            for (Command c : politica.decidir(v, sim.combat().maxHealth(), sim.combat().naMao())) sim.submit(c);
            List<SimEvent> eventos = sim.step();
            long agora = v.clock().tick() - inicio;
            for (SimEvent e : eventos) {
                if (e instanceof SimEvent.PlayerDefeated || e instanceof SimEvent.PlayerDied)
                    return new Resultado(Desfecho.DERROTA, 0, agora);
                if (e instanceof SimEvent.PlayerSurrendered) return new Resultado(Desfecho.DERROTA, v.health(), agora);
            }
            if (!area.equals(v.areaId())) return new Resultado(Desfecho.FUGA, v.health(), agora);
            boolean algumHostil = false, algumPerto = false;
            for (EnemyState e : v.enemies()) {
                if (!e.hostile()) continue;
                algumHostil = true;
                EnemyDef d = db.enemies().get(e.type);
                double limite = (d == null ? 0 : d.leashOr()) + FOLGA_DA_FUGA;
                if (Math.hypot(e.x - v.playerX(), e.y - v.playerY()) <= limite) algumPerto = true;
            }
            if (!algumHostil) return new Resultado(Desfecho.VITORIA, v.health(), agora);
            if (!algumPerto) return new Resultado(Desfecho.FUGA, v.health(), agora);
        }
        return new Resultado(Desfecho.EMPATE, v.health(), TETO_TICKS);
    }

    /**
     * Copia o conteúdo para uma pasta temporária e acrescenta os encontros das configurações:
     * sem pontos ({@code at}), o bando aparece a 12 m do jogador; com chance 0, só quando forçado.
     */
    static Path conteudoComEncontros(Path conteudo, List<Configuracao> configs) throws IOException {
        Path tmp = Files.createTempDirectory("etrava-lutas");
        try (Stream<Path> todos = Files.walk(conteudo)) {
            for (Path p : todos.sorted().toList()) {
                Path destino = tmp.resolve(conteudo.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else Files.copy(p, destino);
            }
        }
        StringBuilder yaml = new StringBuilder("\n# acrescentado pelo gradlew lutas (R4-01)\n");
        List<String> feitos = new ArrayList<>();
        for (Configuracao c : configs) {
            if (feitos.contains(c.encontro())) continue;
            feitos.add(c.encontro());
            yaml.append("- id: ").append(c.encontro()).append('\n')
                    .append("  area: ").append(AREA).append('\n')
                    .append("  enemies:\n");
            String[] tipos = c.inimigo().split("\\+"); // "a+b": quantos de a, e um de b (D-252)
            for (int i = 0; i < tipos.length; i++)
                yaml.append("    - {enemy: ").append(tipos[i]).append(", qty: ").append(i == 0 ? c.quantos() : 1).append("}\n");
            yaml.append("  chance: 0\n")
                    .append("  cooldown: 0\n");
        }
        Files.writeString(tmp.resolve("encounters.yaml"), yaml, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        // R4-08: a ficha de verdade (content/allies.yaml) vale quando existe; a embutida é só reserva
        Path aliados = tmp.resolve("allies.yaml");
        boolean temFicha = Files.exists(aliados)
                && Files.readString(aliados, StandardCharsets.UTF_8).contains("id: aliada_lanca");
        if (!temFicha) Files.writeString(aliados, "\n# acrescentado pelo gradlew lutas (R4-04b)\n"
                + "- {id: aliada_lanca, health: 90, damage: 8.5, protection: 0, skill: 30, speed: 3.2, reach: 2.2,"
                + " attackTime: 1.3, windup: 0.55, flee: 0.25, downs: true}\n", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        Files.createDirectories(tmp.resolve("npcs"));
        Files.writeString(tmp.resolve("npcs/" + ALIADA + ".yaml"), "id: " + ALIADA + "\nname: Aliada de teste\nlayer: B\n"
                + "sprite: personagem.viajante\nstatus: away\nschedule:\n"
                + "  - {from: \"00:00\", to: \"23:59\", do: esperar, at: vila/praca}\n"
                + "companion:\n  wage: {perDay: 2, maxUnpaidDays: 3}\n  combat: aliada_lanca\n  follows: {distance: 1.6}\n",
                StandardCharsets.UTF_8);
        return tmp;
    }

    static void apagar(Path pasta) {
        try (Stream<Path> todos = Files.walk(pasta)) {
            for (Path p : todos.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        } catch (IOException e) {
            System.err.println("Não apagou " + pasta + ": " + e.getMessage());
        }
    }

    /**
     * Os conjuntos de configurações, fixos no código nesta versão. "4 desertores" usa o
     * {@code saqueador} até o R6 criar o inimigo desertor.
     */
    static List<Configuracao> configuracoes(String nome) {
        if ("armas".equals(nome)) { // D-251: cada arma contra um, dois e quem se guarda
            List<Configuracao> armas = new ArrayList<>();
            for (int luta : new int[] {5, 30})
                for (String arma : new String[] {"martelo", "faca", "machadinha", "cajado", "lanca_curta"})
                    for (Object[] b : new Object[][] {{"lobo", 2}, {"saqueador", 1}, {"saqueador", 2}, {"desertor", 1}})
                        armas.add(new Configuracao(luta, (String) b[0], (int) b[1], arma + " × " + b[1] + " " + b[0], false, arma));
            return armas;
        }
        if ("medo".equals(nome)) { // D-252: o bando de antes contra o bando com quem o puxa
            List<Configuracao> medo = new ArrayList<>();
            for (int luta : new int[] {5, 30, 60})
                for (Object[] b : new Object[][] {{"saqueador", 2, "2 saqueadores"}, {"saqueador+cabeca_bando", 1, "saqueador e cabeça"},
                        {"saqueador", 3, "3 saqueadores"}, {"saqueador+cabeca_bando", 2, "2 saqueadores e cabeça"},
                        {"desertor", 3, "3 desertores"}, {"desertor+cabo_desertor", 2, "2 desertores e cabo"}})
                {
                    medo.add(new Configuracao(luta, (String) b[0], (int) b[1], (String) b[2], true, null));
                    if (((String) b[0]).contains("+"))
                        medo.add(new Configuracao(luta, (String) b[0], (int) b[1], b[2] + MIRA, true, null));
                }
            return medo;
        }
        boolean foge = switch (nome) {
            case "padrao" -> true;
            case "ate_o_fim" -> false;
            default -> throw new IllegalArgumentException(
                    "Configuração desconhecida: " + nome + " (disponíveis: padrao, ate_o_fim, armas, medo, briga)");
        };
        List<Configuracao> out = new ArrayList<>();
        for (int luta : new int[] {5, 30, 60}) {
            out.add(new Configuracao(luta, "lobo", 2, "2 lobos", foge, null));
            out.add(new Configuracao(luta, "saqueador", 3, "3 saqueadores", foge, null));
            out.add(new Configuracao(luta, "saqueador", 4, "4 desertores (saqueador)", foge, null));
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        Path conteudo = Path.of("content");
        Path saida = Path.of("build/relatorio/lutas.md");
        String config = "padrao";
        int lutas = 200;
        for (int i = 0; i + 1 < args.length; i++) {
            switch (args[i]) {
                case "--config" -> config = args[++i];
                case "--lutas" -> lutas = Integer.parseInt(args[++i]);
                case "--conteudo" -> conteudo = Path.of(args[++i]);
                case "--saida" -> saida = Path.of(args[++i]);
                default -> { /* ignora */ }
            }
        }
        if ("briga".equals(config)) {
            medirBrigas(conteudo, saida, lutas);
            return;
        }
        List<Configuracao> configs;
        try {
            configs = configuracoes(config);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
            return;
        }
        long inicio = System.nanoTime();
        Path tmp = conteudoComEncontros(conteudo, configs);
        String md;
        try {
            ContentDb db = ContentDb.load(tmp);
            if (!db.problems().isEmpty()) {
                System.err.println("Conteúdo com problemas; rode gradlew validateContent. " + db.problems());
                System.exit(1);
            }
            int nucleos = Math.max(1, Runtime.getRuntime().availableProcessors());
            ExecutorService pool = Executors.newFixedThreadPool(nucleos);
            List<List<Future<Resultado>>> futuros = new ArrayList<>();
            for (boolean comAliada : new boolean[] {false, true}) { // primeiro todas sozinho, depois todas com aliada
                for (Configuracao cfg : configs) {
                    List<Future<Resultado>> daConfig = new ArrayList<>();
                    for (int s = 1; s <= lutas; s++) {
                        long semente = s;
                        daConfig.add(pool.submit(() -> lutar(db, cfg, semente, comAliada)));
                    }
                    futuros.add(daConfig);
                }
            }
            // Agrega na ordem das configurações e das sementes, não na ordem de término.
            List<int[]> contagens = new ArrayList<>();
            List<double[]> medias = new ArrayList<>();
            for (List<Future<Resultado>> daConfig : futuros) {
                int[] n = new int[Desfecho.values().length];
                double somaVida = 0, somaTicks = 0;
                for (Future<Resultado> f : daConfig) {
                    Resultado r = f.get();
                    n[r.desfecho().ordinal()]++;
                    somaVida += r.vidaNoFim();
                    somaTicks += r.ticks();
                }
                contagens.add(n);
                medias.add(new double[] {somaVida / lutas, somaTicks / lutas / GameClock.TICKS_PER_SECOND});
            }
            pool.shutdown();
            md = relatorio(config, lutas, configs, contagens, medias, Simulation.newGame(db, 1, AREA).combat().maxHealth());
        } finally {
            apagar(tmp);
        }
        Path pai = saida.toAbsolutePath().getParent();
        if (pai != null) Files.createDirectories(pai);
        Files.write(saida, md.getBytes(StandardCharsets.UTF_8));
        System.out.print(md);
        System.out.printf(Locale.ROOT, "%nRelatório: %s (%.1f s)%n", saida, (System.nanoTime() - inicio) / 1e9);
    }

    /** {@code -Pconfig=briga}: cada encontro {@code brawl}, com Luta 5, 30 e 60, de punho e agarrando (D-250). */
    private static void medirBrigas(Path conteudo, Path saida, int lutas) throws Exception {
        ContentDb db = ContentDb.load(conteudo);
        if (!db.problems().isEmpty()) {
            System.err.println("Conteúdo com problemas; rode gradlew validateContent. " + db.problems());
            System.exit(1);
        }
        StringBuilder md = new StringBuilder(String.format(Locale.ROOT,
                "# Lutas — configuração briga, %d lutas por linha (sementes 1..%d)%n%n", lutas, lutas));
        List<EncounterDef> brigas = db.encounters().values().stream().filter(EncounterDef::brawl).toList();
        if (brigas.isEmpty()) {
            md.append("nenhum encontro de briga\n");
        } else {
            md.append(String.format(Locale.ROOT, "Cada briga na sua área, jogador a uns 4 m, sem sacar arma. Política: esquiva, "
                    + "pede para parar abaixo de %.0f %% da vida (conta como derrota), senão bate no mais perto. "
                    + "\"agarrando\": de mão vazia, vai ao improviso mais perto.%n%n", PoliticaDeLuta.FUGA_ABAIXO * 100));
            md.append("| Luta | encontro | mão | vitória | fuga | derrota | empate | vida média no fim | duração média |\n");
            md.append("|---:|---|---|---:|---:|---:|---:|---:|---:|\n");
            ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors()));
            try {
                for (EncounterDef enc : brigas) {
                    for (int luta : new int[] {5, 30, 60}) {
                        for (boolean agarra : new boolean[] {false, true}) {
                            List<Future<Resultado>> futuros = new ArrayList<>();
                            for (int s = 1; s <= lutas; s++) {
                                long semente = s;
                                futuros.add(pool.submit(() -> brigar(db, enc, luta, agarra, semente)));
                            }
                            int[] n = new int[Desfecho.values().length];
                            double vida = 0, ticks = 0;
                            for (Future<Resultado> f : futuros) {
                                Resultado r = f.get();
                                n[r.desfecho().ordinal()]++;
                                vida += r.vidaNoFim();
                                ticks += r.ticks();
                            }
                            md.append(String.format(Locale.ROOT,
                                    "| %d | %s | %s | %.1f %% | %.1f %% | %.1f %% | %.1f %% | %.1f | %.1f s |%n",
                                    luta, enc.id(), agarra ? "agarrando" : "punho",
                                    100.0 * n[Desfecho.VITORIA.ordinal()] / lutas, 100.0 * n[Desfecho.FUGA.ordinal()] / lutas,
                                    100.0 * n[Desfecho.DERROTA.ordinal()] / lutas, 100.0 * n[Desfecho.EMPATE.ordinal()] / lutas,
                                    vida / lutas, ticks / lutas / GameClock.TICKS_PER_SECOND));
                        }
                    }
                }
            } finally {
                pool.shutdown();
            }
        }
        Path pai = saida.toAbsolutePath().getParent();
        if (pai != null) Files.createDirectories(pai);
        Files.writeString(saida, md.toString(), StandardCharsets.UTF_8);
        System.out.print(md);
        System.out.println("\nRelatório: " + saida);
    }

    static String relatorio(String config, int lutas, List<Configuracao> configs, List<int[]> contagens,
                            List<double[]> medias, double vidaMaxima) {
        StringBuilder md = new StringBuilder();
        md.append(String.format(Locale.ROOT, "# Lutas — configuração %s, %d lutas por linha (sementes 1..%d)%n%n",
                config, lutas, lutas));
        md.append(String.format(Locale.ROOT,
                "Área `%s`, bando a 12 m, teto de %d s de combate (empate). Política: esquiva o golpe anunciado ao alcance, "
                        + "cura abaixo de %.0f %% da vida (se tiver item), %s, senão ataca o hostil mais perto. "
                        + "Equipamento inicial da origem; vida máxima inicial %.1f.%n%n",
                AREA, TETO_TICKS / GameClock.TICKS_PER_SECOND, PoliticaDeLuta.CURA_ABAIXO * 100,
                configs.get(0).foge() ? String.format(Locale.ROOT, "foge abaixo de %.0f %%", PoliticaDeLuta.FUGA_ABAIXO * 100)
                        : "não foge", vidaMaxima));
        md.append("| Luta | inimigos | vitória | fuga | derrota | empate | vida média no fim | duração média | com aliada |\n");
        md.append("|---:|---|---:|---:|---:|---:|---:|---:|---|\n");
        int k = configs.size(); // as linhas com aliada vêm depois das sozinho, na mesma ordem
        for (int i = 0; i < k; i++) {
            Configuracao c = configs.get(i);
            int[] n = contagens.get(i);
            double[] m = medias.get(i);
            int[] na = contagens.get(k + i);
            double[] ma = medias.get(k + i);
            md.append(String.format(Locale.ROOT, "| %d | %s | %.1f %% | %.1f %% | %.1f %% | %.1f %% | %.1f | %.1f s | "
                            + "vit. %.1f %% · fuga %.1f %% · der. %.1f %% · emp. %.1f %% · vida %.1f · %.1f s |%n",
                    c.luta(), c.bando(),
                    100.0 * n[Desfecho.VITORIA.ordinal()] / lutas, 100.0 * n[Desfecho.FUGA.ordinal()] / lutas,
                    100.0 * n[Desfecho.DERROTA.ordinal()] / lutas, 100.0 * n[Desfecho.EMPATE.ordinal()] / lutas,
                    m[0], m[1],
                    100.0 * na[Desfecho.VITORIA.ordinal()] / lutas, 100.0 * na[Desfecho.FUGA.ordinal()] / lutas,
                    100.0 * na[Desfecho.DERROTA.ordinal()] / lutas, 100.0 * na[Desfecho.EMPATE.ordinal()] / lutas,
                    ma[0], ma[1]));
        }
        md.append("\n\"4 desertores\" usa o inimigo `saqueador` até o R6 criar o desertor. "
                + "A coluna \"com aliada\" repete a luta com a aliada `aliada_lanca` (de `content/allies.yaml`; sem ela, uma ficha de teste embutida) no grupo. Vida no fim: 0 na derrota.\n");
        return md.toString();
    }
}
