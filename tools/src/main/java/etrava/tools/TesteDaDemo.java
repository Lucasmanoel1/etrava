package etrava.tools;

import etrava.sim.api.Command;
import etrava.sim.api.CuriousPolicy;
import etrava.sim.api.Simulation;
import etrava.sim.api.WorkerPolicy;
import etrava.sim.api.WorldView;
import etrava.sim.content.ArcDef;
import etrava.sim.content.ContentDb;
import etrava.sim.economy.Economy;
import etrava.sim.story.Balanco;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Teste geral da demo (etapa 9): 60 dias nas duas origens, N sementes e três jeitos de jogar (parado, trabalhador,
 * curioso), sem janela. Confere o fim da demo, a fome, o dinheiro, as conversas e o save, e escreve
 * {@code build/relatorio/demo.md}. Sai com código 1 se houver falha.
 * Uso: {@code gradlew :tools:testeDaDemo [-Psementes=20] [-Pthreads=4] [-Ppolitica=curioso]}.
 */
public final class TesteDaDemo {
    private static final List<String> ORIGENS = List.of("pedra_mansa", "fornal");
    private static final List<String> POLITICAS = List.of("parado", "trabalhador", "curioso");
    private static final int DIAS = 61;

    private static final class Partida {
        String origem, politica;
        long semente;
        double segundos, maiorFome;
        int fatos, conversas, viagens, morreuNoDia = -1, despejos;
        final Map<Integer, String> dinheiro = new TreeMap<>();
        final Map<String, String> desfechos = new LinkedHashMap<>();
        final Map<String, Integer> naoAlcancou = new LinkedHashMap<>();
        final Map<String, String> exemplos = new LinkedHashMap<>();
        final Map<String, Integer> falouCom = new LinkedHashMap<>();
        final List<String> falhas = new ArrayList<>();

        String nome() { return origem + "/" + politica + "/" + semente; }
    }

    public static void main(String[] args) throws Exception {
        Path conteudo = Path.of("content"), saida = Path.of("build/relatorio/demo.md");
        int sementes = 20, threads = 4;
        String so = "";
        for (int i = 0; i + 1 < args.length; i++) {
            switch (args[i]) {
                case "--sementes" -> sementes = Integer.parseInt(args[++i]);
                case "--threads" -> threads = Integer.parseInt(args[++i]);
                case "--politica" -> so = args[++i];
                case "--conteudo" -> conteudo = Path.of(args[++i]);
                case "--saida" -> saida = Path.of(args[++i]);
                default -> { /* ignora */ }
            }
        }
        long inicio = System.nanoTime();
        ContentDb db = ContentDb.load(conteudo);
        if (!db.problems().isEmpty()) {
            System.err.println("Conteúdo com problemas; rode gradlew validateContent.");
            System.exit(1);
        }
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Partida>> futuros = new ArrayList<>();
        for (String politica : POLITICAS) {
            if (!so.isEmpty() && !so.equals(politica)) continue;
            for (String origem : ORIGENS)
                for (long s = 1; s <= sementes; s++) {
                    long semente = s;
                    futuros.add(pool.submit(() -> jogar(db, origem, politica, semente)));
                }
        }
        List<Partida> partidas = new ArrayList<>();
        for (Future<Partida> f : futuros) partidas.add(f.get());
        pool.shutdown();

        String md = relatorio(db, partidas, sementes);
        Files.createDirectories(saida.toAbsolutePath().getParent());
        Files.write(saida, md.getBytes(StandardCharsets.UTF_8));
        System.out.print(md);
        long falhas = partidas.stream().mapToLong(p -> p.falhas.size()).sum();
        System.out.printf(Locale.ROOT, "%nTESTE DA DEMO: %d partidas, %d falha(s), %.0f s%n", partidas.size(), falhas,
                (System.nanoTime() - inicio) / 1e9);
        if (falhas > 0) System.exit(1);
    }

    private static Partida jogar(ContentDb db, String origem, String politica, long semente) {
        Partida p = new Partida();
        p.origem = origem;
        p.politica = politica;
        p.semente = semente;
        long inicio = System.nanoTime();
        Path save = null;
        try {
            save = Files.createTempFile("demo_", ".etrava");
            Simulation sim = Simulation.newGame(db, semente, null, Simulation.PACE_NORMAL, origem);
            sim.stepPaused();
            WorldView v = sim.view();
            String loja = origem.equals("fornal") ? "bar_ruhl" : "taverna";
            WorkerPolicy trabalhador = new WorkerPolicy(sim, loja);
            CuriousPolicy curioso = new CuriousPolicy(sim, loja, semente);
            String congelado = null;
            for (int dia = 1; dia <= DIAS; dia++) {
                pagarAluguel(sim, origem, politica);
                long fim = dia * v.clock().ticksPerDay();
                switch (politica) {
                    case "trabalhador" -> trabalhador.run(1);
                    case "curioso" -> curioso.run(1);
                    default -> sim.fastForward(fim - v.clock().tick());
                }
                if (v.dead()) {
                    p.morreuNoDia = v.clock().day();
                    break;
                }
                for (var m : v.moedas().entrySet())
                    if (m.getValue() < 0) p.falhas.add("dia " + dia + ": dinheiro negativo em " + m.getKey() + " (" + m.getValue() + ")");
                if (dia == 10 || dia == 30 || dia == 60) p.dinheiro.put(dia, v.moedas().toString());
                if (dia % 15 == 0) congelado = salvarECarregar(db, sim, save, dia, p);
                // carregar no dia 45 e seguir parado dá o mesmo mundo que não ter carregado
                if (dia == 45 && politica.equals("parado") && congelado != null) {
                    Simulation outra = Simulation.load(db, save);
                    Simulation mesma = Simulation.load(db, save);
                    outra.fastForward(10 * v.clock().ticksPerDay());
                    for (int i = 0; i < 10; i++) mesma.fastForward(v.clock().ticksPerDay());
                    if (!outra.stateHash().equals(mesma.stateHash())) p.falhas.add("o mundo muda conforme o tamanho do salto (dia 45 a 55)");
                }
            }
            p.maiorFome = politica.equals("curioso") ? curioso.maxHunger() : trabalhador.maxHunger();
            p.conversas = curioso.conversas();
            p.viagens = curioso.viagens();
            p.fatos = v.knowledge().size();
            p.falhas.addAll(new java.util.LinkedHashSet<>(curioso.problemas()));
            p.naoAlcancou.putAll(curioso.naoAlcancou());
            p.exemplos.putAll(curioso.exemplos());
            p.falouCom.putAll(curioso.falouCom());
            if (p.morreuNoDia < 0) {
                conferirFim(sim, p);
                for (ArcDef a : db.arcs().values()) {
                    String d = sim.arcOutcome(a.id());
                    p.desfechos.put(a.id(), d == null ? "em andamento (" + v.arcs().get(a.id()).stage() + ")" : d + " (" + v.arcs().get(a.id()).stage() + ")");
                }
            }
            if (politica.equals("trabalhador") && p.maiorFome >= Economy.STARVING)
                p.falhas.add(String.format(Locale.ROOT, "trabalhador passou fome (%.0f)", p.maiorFome));
        } catch (Exception | StackOverflowError e) {
            StackTraceElement[] pilha = e.getStackTrace();
            p.falhas.add("EXCEÇÃO " + e + (pilha.length > 0 ? " em " + pilha[0] : "") + (pilha.length > 1 ? " < " + pilha[1] : ""));
        } finally {
            if (save != null) try { Files.deleteIfExists(save); } catch (java.io.IOException e) { /* temporário */ }
        }
        p.segundos = (System.nanoTime() - inicio) / 1e9;
        return p;
    }

    private static void pagarAluguel(Simulation sim, String origem, String politica) {
        if (!origem.equals("fornal") || politica.equals("parado") || sim.view().dialogue() != null) return;
        if (sim.view().clock().day() % 7 != 0 || sim.view().moedas().getOrDefault("ficha", 0) < 6) return;
        sim.submit(new Command.PayRent("prova_quarto"));
        sim.stepPaused();
    }

    private static String salvarECarregar(ContentDb db, Simulation sim, Path save, int dia, Partida p) throws Exception {
        if (sim.view().trade() != null || sim.view().dialogue() != null || sim.combat().inCombat()) return null; // o jogo recusa
        sim.save(save, "teste");
        String antes = sim.stateHash();
        if (!antes.equals(Simulation.load(db, save).stateHash())) p.falhas.add("dia " + dia + ": o save carrega diferente");
        return antes;
    }

    private static void conferirFim(Simulation sim, Partida p) {
        List<String> fim = sim.stateWorld().epilogues.get(Balanco.FIM_DA_DEMO);
        if (!sim.view().flag(Balanco.DEMO_ENCERRADA) || fim == null) {
            p.falhas.add("o fim da demo não saiu até o dia " + sim.view().clock().day());
            return;
        }
        if (fim.size() < 8) p.falhas.add("fim da demo curto (" + fim.size() + " trechos)");
        if (new HashSet<>(fim).size() != fim.size()) p.falhas.add("fim da demo com trecho repetido");
        if (sim.view().epilogue().isEmpty()) p.falhas.add("o Cap. I acabou sem epílogo");
        for (String t : fim) if (t.isBlank() || t.contains("{") || t.contains("null")) p.falhas.add("trecho ruim no fim: " + t);
    }

    private static String relatorio(ContentDb db, List<Partida> partidas, int sementes) {
        StringBuilder md = new StringBuilder(String.format(Locale.ROOT, "# Teste geral da demo — 60 dias, %d sementes%n%n", sementes));
        md.append("| origem | jeito | partidas | falhas | mortes | fome máx. | fatos | conversas | viagens | s/partida |\n|---|---|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        Map<String, List<Partida>> grupos = new LinkedHashMap<>();
        for (Partida p : partidas) grupos.computeIfAbsent(p.origem + " | " + p.politica, k -> new ArrayList<>()).add(p);
        grupos.forEach((k, g) -> md.append(String.format(Locale.ROOT, "| %s | %d | %d | %d | %.0f | %.0f | %.0f | %.1f | %.1f |%n", k, g.size(),
                g.stream().mapToInt(p -> p.falhas.size()).sum(), g.stream().filter(p -> p.morreuNoDia >= 0).count(),
                g.stream().mapToDouble(p -> p.maiorFome).max().orElse(0), g.stream().mapToInt(p -> p.fatos).average().orElse(0),
                g.stream().mapToInt(p -> p.conversas).average().orElse(0), g.stream().mapToInt(p -> p.viagens).average().orElse(0),
                g.stream().mapToDouble(p -> p.segundos).average().orElse(0))));
        md.append("\n## Dinheiro (três primeiras sementes)\n\n");
        for (Partida p : partidas) if (p.semente <= 3 && !p.politica.equals("parado")) md.append("- ").append(p.nome()).append(": ").append(p.dinheiro).append('\n');
        md.append("\n## Arcos que não terminam até o dia 61\n\n");
        for (ArcDef a : db.arcs().values()) {
            Map<String, Integer> presos = new TreeMap<>();
            for (Partida p : partidas) {
                String d = p.desfechos.get(a.id());
                if (d != null && d.startsWith("em andamento")) presos.merge(p.origem + "/" + p.politica + " " + d, 1, Integer::sum);
            }
            if (!presos.isEmpty()) md.append("- ").append(a.id()).append(": ").append(presos).append('\n');
        }
        md.append("\n## Desfechos (todas as partidas)\n\n");
        for (ArcDef a : db.arcs().values()) {
            Map<String, Integer> fins = new TreeMap<>(), tragicos = new TreeMap<>();
            for (Partida p : partidas) {
                String d = p.desfechos.get(a.id());
                if (d == null) continue;
                fins.merge(d, 1, Integer::sum);
                if (d.startsWith("tragico")) tragicos.merge(p.origem + "/" + p.politica, 1, Integer::sum);
            }
            md.append("- ").append(a.id()).append(": ").append(fins);
            if (!tragicos.isEmpty()) md.append(" — trágicos: ").append(tragicos);
            md.append('\n');
        }
        Map<String, Integer> longe = new TreeMap<>(), falou = new TreeMap<>();
        Map<String, String> exemplo = new TreeMap<>();
        for (Partida p : partidas) {
            p.exemplos.forEach((k, t) -> exemplo.putIfAbsent(k, p.nome() + ", " + t));
            p.naoAlcancou.forEach((k, n) -> longe.merge(k, n, Integer::sum));
            p.falouCom.forEach((k, n) -> falou.merge(k, n, Integer::sum));
        }
        md.append("\n## Conversas que não abriram (pessoa na mesma área, 90 s tentando; inclui quem recusa por opinião baixa)\n\n");
        longe.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(30)
                .forEach(e -> md.append("- ").append(e.getKey()).append(": ").append(e.getValue()).append(" (").append(exemplo.get(e.getKey())).append(")\n"));
        List<String> mudos = new ArrayList<>(db.npcs().keySet());
        mudos.removeAll(falou.keySet());
        md.append("\n## Pessoas com quem o curioso nunca falou\n\n").append(mudos).append("\n\n## Falhas\n\n");
        Map<String, List<String>> porTexto = new LinkedHashMap<>();
        for (Partida p : partidas) for (String f : p.falhas) porTexto.computeIfAbsent(f, k -> new ArrayList<>()).add(p.nome());
        if (porTexto.isEmpty()) md.append("Nenhuma.\n");
        porTexto.forEach((f, q) -> md.append("- ").append(f).append(" — ").append(q.size()).append("× (").append(q.get(0)).append(")\n"));
        return md.toString();
    }
}
