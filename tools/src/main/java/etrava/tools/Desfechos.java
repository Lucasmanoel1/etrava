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
 * Uso: {@code gradlew :tools:desfechos [-Pdias=60] [-Psementes=20] [-Ppolitica=parado|trabalhador|viajante] [-Pritmo=normal|contemplativo|explorador]}.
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
        int dias = 60, sementes = 20;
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
        List<Map<String, Resultado>> porSemente = new ArrayList<>();
        for (Future<Map<String, Resultado>> f : futuros) {
            porSemente.add(f.get());
            for (Map.Entry<String, Resultado> e : porSemente.get(porSemente.size() - 1).entrySet()) {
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

        Map<String, String> lugarDoArco = new LinkedHashMap<>();
        for (ArcDef def : db.arcs().values()) lugarDoArco.put(def.id(), lugarDoArco(db, def));
        String lugares = porLugar(db, porSemente, lugarDoArco, sementes);
        md.append('\n').append(lugares);
        StringBuilder resumo = new StringBuilder();
        resumo.append(String.format(Locale.ROOT, "desfechos: %d dias, %d sementes, política %s%n", dias, sementes, politica));
        for (ArcDef def : db.arcs().values()) {
            StringBuilder linha = new StringBuilder();
            for (Map.Entry<String, Acumulado> e : matriz.get(def.id()).entrySet())
                linha.append(' ').append(e.getKey()).append('=').append(e.getValue().quantas);
            resumo.append(String.format(Locale.ROOT, "  %-24s [%s]%s%n", def.id(), lugarDoArco.get(def.id()), linha));
        }
        resumo.append(lugares);
        System.out.print(resumo);

        Path pai = saida.toAbsolutePath().getParent();
        if (pai != null) Files.createDirectories(pai);
        Files.write(saida, md.toString().getBytes(StandardCharsets.UTF_8));
        System.out.printf(Locale.ROOT, "Relatório: %s (%.1f s)%n", saida, (System.nanoTime() - inicio) / 1e9);
    }

    /**
     * O lugar (comarca) de um arco: o da maioria dos NPCs que ele cita nas condições e efeitos (empate: o primeiro),
     * pela área da primeira entrada da agenda do NPC. Sem NPC citado, "sem lugar".
     */
    static String lugarDoArco(ContentDb db, ArcDef def) {
        StringBuilder texto = new StringBuilder();
        for (ArcDef.Stage st : def.stages().values())
            texto.append(st.onEnter()).append(st.onExit()).append(st.transitions()).append(st.timeout()).append(st.onDay());
        String t = texto.toString();
        Map<String, Integer> votos = new LinkedHashMap<>();
        for (var npc : db.npcs().values()) {
            if (npc.blocks().isEmpty() || !java.util.regex.Pattern.compile("\\b" + java.util.regex.Pattern.quote(npc.id()) + "\\b").matcher(t).find()) continue;
            var entrada = db.areaEntry(npc.blocks().get(0).area());
            var lugar = entrada == null || entrada.location() == null ? null : db.locations().get(entrada.location());
            if (lugar != null) votos.merge(lugar.comarca() != null ? lugar.comarca() : lugar.id(), 1, Integer::sum);
        }
        String melhor = "sem lugar";
        int max = 0;
        for (Map.Entry<String, Integer> e : votos.entrySet()) if (e.getValue() > max) { max = e.getValue(); melhor = e.getKey(); }
        return melhor;
    }

    /** FT-06: por lugar, em cada semente, os arcos trágicos não passam de metade dos que terminaram. */
    private static String porLugar(ContentDb db, List<Map<String, Resultado>> porSemente,
            Map<String, String> lugarDoArco, int sementes) {
        Map<String, List<String>> arcosDoLugar = new LinkedHashMap<>();
        lugarDoArco.forEach((arco, lugar) -> arcosDoLugar.computeIfAbsent(lugar, k -> new ArrayList<>()).add(arco));
        StringBuilder md = new StringBuilder("## Trágicos por lugar (FT-06: no máximo metade dos arcos do lugar)\n\n");
        md.append("| lugar | arcos | trágicos (média por semente) | sementes com mais da metade trágica |\n|---|---:|---:|---:|\n");
        for (Map.Entry<String, List<String>> e : arcosDoLugar.entrySet()) {
            int ruins = 0;
            long tragicos = 0;
            for (Map<String, Resultado> r : porSemente) {
                int t = 0;
                for (String arco : e.getValue()) if ("tragico".equals(r.get(arco).desfecho())) t++;
                tragicos += t;
                if (t * 2 > e.getValue().size()) ruins++;
            }
            md.append(String.format(Locale.ROOT, "| %s | %d | %.2f | %d de %d |%n", e.getKey(), e.getValue().size(),
                    (double) tragicos / sementes, ruins, sementes));
        }
        return md.toString();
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
