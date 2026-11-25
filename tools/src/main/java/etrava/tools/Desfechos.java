package etrava.tools;

import etrava.sim.api.Simulation;
import etrava.sim.api.TravelerPolicy;
import etrava.sim.api.WorkerPolicy;
import etrava.sim.api.WorldView;
import etrava.sim.content.ArcDef;
import etrava.sim.content.ContentDb;
import etrava.sim.time.GameClock;
import etrava.sim.world.ChronicleEntry;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Matriz arco x desfecho x frequência (ARQUITETURA 1.7, teste ET-11): roda N sementes por D dias,
 * uma {@code Simulation} por linha de execução, e escreve {@code build/relatorio/desfechos.md}.
 * Uso: {@code gradlew :tools:desfechos [-Pdias=30] [-Psementes=50] [-Ppolitica=parado|trabalhador|viajante] [-Pritmo=normal|contemplativo|explorador]}.
 * Argumentos: {@code --dias N --sementes N --politica P --ritmo R --conteudo DIR --saida ARQUIVO}.
 */
public final class Desfechos {
    private static final String EM_ANDAMENTO = "em andamento";

    /** Resultado de um arco numa semente: desfecho (ou em andamento) e o dia do estágio terminal (-1 se nenhum). */
    private record Resultado(String desfecho, long dia, String estagio) {}

    private static final class Acumulado {
        int quantas;
        long somaDias;
        long minimo = Long.MAX_VALUE, maximo = Long.MIN_VALUE;
        int comDia;
    }

    public static void main(String[] args) throws Exception {
        Path conteudo = Path.of("content");
        Path saida = Path.of("build/relatorio/desfechos.md");
        int dias = 30, sementes = 50;
        String politica = "parado";
        double ritmo = Simulation.PACE_NORMAL;
        for (int i = 0; i + 1 < args.length; i++) {
            switch (args[i]) {
                case "--dias" -> dias = Integer.parseInt(args[++i]);
                case "--sementes" -> sementes = Integer.parseInt(args[++i]);
                case "--politica" -> politica = args[++i];
                case "--ritmo" -> ritmo = ritmoDe(args[++i]);
                case "--conteudo" -> conteudo = Path.of(args[++i]);
                case "--saida" -> saida = Path.of(args[++i]);
                default -> { /* ignora */ }
            }
        }
        if (!politica.equals("parado") && !politica.equals("trabalhador") && !politica.equals("viajante")) {
            System.err.println("Política desconhecida: " + politica + " (disponíveis: parado, trabalhador, viajante)");
            System.exit(2);
        }
        long inicio = System.nanoTime();
        ContentDb db = ContentDb.load(conteudo);
        if (!db.problems().isEmpty()) {
            System.err.println("Conteúdo com problemas; rode gradlew validateContent.");
            System.exit(1);
        }

        int nucleos = Math.max(1, Runtime.getRuntime().availableProcessors());
        ExecutorService pool = Executors.newFixedThreadPool(nucleos);
        List<Future<Map<String, Resultado>>> futuros = new ArrayList<>();
        for (int s = 1; s <= sementes; s++) {
            long semente = s;
            int d = dias;
            String p = politica;
            double r = ritmo;
            futuros.add(pool.submit(() -> rodar(db, semente, d, p, r)));
        }
        // Agrega na ordem das sementes (não na ordem de término das linhas de execução).
        Map<String, Map<String, Acumulado>> matriz = new LinkedHashMap<>();
        for (ArcDef def : db.arcs().values()) matriz.put(def.id(), new LinkedHashMap<>());
        Map<String, Map<String, Integer>> porEstagio = new LinkedHashMap<>();
        for (ArcDef def : db.arcs().values()) porEstagio.put(def.id(), new LinkedHashMap<>());
        for (Future<Map<String, Resultado>> f : futuros) {
            for (Map.Entry<String, Resultado> e : f.get().entrySet()) {
                porEstagio.get(e.getKey()).merge(e.getValue().estagio(), 1, Integer::sum);
                Acumulado a = matriz.get(e.getKey()).computeIfAbsent(e.getValue().desfecho(), k -> new Acumulado());
                a.quantas++;
                long dia = e.getValue().dia();
                if (dia >= 0) {
                    a.comDia++;
                    a.somaDias += dia;
                    a.minimo = Math.min(a.minimo, dia);
                    a.maximo = Math.max(a.maximo, dia);
                }
            }
        }
        pool.shutdown();

        StringBuilder md = new StringBuilder();
        md.append(String.format(Locale.ROOT, "# Desfechos dos arcos — %d dias, %d sementes (1..%d), política %s, ritmo %s%n%n",
                dias, sementes, sementes, politica, ritmo == Simulation.PACE_EXPLORADOR ? "explorador"
                        : ritmo > Simulation.PACE_NORMAL ? "contemplativo" : "normal"));
        List<String> tragicos = new ArrayList<>();
        for (ArcDef def : db.arcs().values()) {
            md.append("## ").append(def.id()).append("\n\n");
            md.append("| desfecho | sementes | % | dia médio | dia mínimo | dia máximo |\n");
            md.append("|---|---:|---:|---:|---:|---:|\n");
            Map<String, Acumulado> linhas = matriz.get(def.id());
            List<String> ordem = new ArrayList<>(ArcDef.OUTCOMES);
            ordem.add(EM_ANDAMENTO);
            for (String desfecho : ordem) {
                Acumulado a = linhas.get(desfecho);
                if (a == null) continue;
                md.append(String.format(Locale.ROOT, "| %s | %d | %.1f%% | %s | %s | %s |%n", desfecho, a.quantas,
                        100.0 * a.quantas / sementes,
                        a.comDia > 0 ? String.format(Locale.ROOT, "%.1f", (double) a.somaDias / a.comDia) : "—",
                        a.comDia > 0 ? Long.toString(a.minimo) : "—",
                        a.comDia > 0 ? Long.toString(a.maximo) : "—"));
            }
            md.append('\n');
            Acumulado t = linhas.get("tragico");
            if (t != null && t.quantas * 2 > sementes) tragicos.add(def.id());
        }
        md.append("## Desfecho por estágio\n\n");
        md.append("Estágio terminal alcançado em cada arco, por semente (\"" + EM_ANDAMENTO + "\": nenhum terminal até o fim).\n\n");
        md.append("| arco | estágio terminal | sementes | % |\n");
        md.append("|---|---|---:|---:|\n");
        for (ArcDef def : db.arcs().values()) {
            Map<String, Integer> linhas = porEstagio.get(def.id());
            List<String> ordem = new ArrayList<>();
            for (Map.Entry<String, ArcDef.Stage> st : def.stages().entrySet()) if (st.getValue().terminal()) ordem.add(st.getKey());
            ordem.add(EM_ANDAMENTO);
            for (String estagio : ordem) {
                Integer n = linhas.get(estagio);
                if (n == null) continue;
                md.append(String.format(Locale.ROOT, "| %s | %s | %d | %.1f%% |%n", def.id(), estagio, n, 100.0 * n / sementes));
            }
        }
        md.append('\n');
        md.append("## Tom\n\n");
        md.append(String.format(Locale.ROOT, "Arcos com desfecho trágico em mais da metade das sementes: %d de %d%s%n",
                tragicos.size(), db.arcs().size(), tragicos.isEmpty() ? "." : " (" + String.join(", ", tragicos) + ")."));

        Path pai = saida.toAbsolutePath().getParent();
        if (pai != null) Files.createDirectories(pai);
        Files.write(saida, md.toString().getBytes(StandardCharsets.UTF_8));
        System.out.printf(Locale.ROOT, "Relatório: %s (%.1f s)%n", saida, (System.nanoTime() - inicio) / 1e9);
    }

    private static double ritmoDe(String nome) {
        if (nome.startsWith("contempl")) return Simulation.PACE_CONTEMPLATIVE;
        if (nome.startsWith("explor")) return Simulation.PACE_EXPLORADOR;
        return Simulation.PACE_NORMAL;
    }

    private static Map<String, Resultado> rodar(ContentDb db, long semente, int dias, String politica,
            double ritmo) {
        Simulation sim = Simulation.newGame(db, semente, null, ritmo);
        WorldView v = sim.view();
        if (politica.equals("trabalhador")) new WorkerPolicy(sim, "taverna").run(dias);
        else if (politica.equals("viajante")) new TravelerPolicy(sim, "taverna").run(dias);
        else sim.fastForward((long) dias * v.clock().ticksPerDay());

        GameClock relogio = new GameClock(v.clock().ticksPerDay());
        Map<String, Resultado> out = new LinkedHashMap<>();
        for (ArcDef def : db.arcs().values()) {
            long dia = -1;
            String estagioTerminal = EM_ANDAMENTO;
            for (ChronicleEntry c : v.chronicle()) {
                if (!c.type().equals("arco") || !c.ref().startsWith(def.id() + ":")) continue;
                ArcDef.Stage est = def.stages().get(c.ref().substring(def.id().length() + 1));
                if (est != null && est.terminal()) {
                    relogio.setTick(c.tick());
                    dia = relogio.day();
                    estagioTerminal = c.ref().substring(def.id().length() + 1);
                    break;
                }
            }
            String desfecho = sim.arcOutcome(def.id());
            out.put(def.id(), new Resultado(desfecho != null ? desfecho : EM_ANDAMENTO, dia, estagioTerminal));
        }
        return out;
    }
}
