package etrava.tools;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.api.WorldView;
import etrava.sim.content.ContentDb;
import etrava.sim.content.EnemyDef;
import etrava.sim.rules.Effect;
import etrava.sim.time.GameClock;
import etrava.sim.world.EnemyState;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Linha de base do combate (R4-01, ARQUITETURA 5.3, PLANO 2.5 A6): N lutas por configuração,
 * jogador da {@link PoliticaDeLuta} contra um bando, e a tabela de vitória, fuga, derrota e empate.
 * Uso: {@code gradlew :tools:lutas [-Pconfig=padrao] [-Plutas=200]}.
 */
public final class Lutas {
    /** Área de campo aberto em que toda luta acontece. */
    static final String AREA = "estrada";
    /** Teto de uma luta: 5 min de tempo de combate (os tempos do combate são em segundos reais). */
    static final long TETO_TICKS = 5L * 60 * GameClock.TICKS_PER_SECOND;
    /** O jogador fugiu quando está a mais de leash + isto de todos os inimigos hostis. */
    static final double FOLGA_DA_FUGA = 5;

    enum Desfecho { VITORIA, FUGA, DERROTA, EMPATE }

    /** Uma configuração: Luta do jogador, bando (inimigo, quantos, como aparece na tabela), se foge e arma extra. */
    record Configuracao(int luta, String inimigo, int quantos, String bando, boolean foge, String arma) {
        String encontro() { return "lutas_" + inimigo + "_" + quantos; }
    }

    /** Resultado de uma luta. */
    record Resultado(Desfecho desfecho, double vidaNoFim, long ticks) {}

    /** Uma luta: partida nova com a semente dada, o bando aparece a 12 m, a política luta até o fim. */
    static Resultado lutar(ContentDb db, Configuracao cfg, long semente) {
        Simulation sim = Simulation.newGame(db, semente, AREA);
        WorldView v = sim.view();
        if (!v.enemies().isEmpty()) throw new IllegalStateException("inimigos na área antes da luta (semente " + semente + ")");
        sim.stateWorld().skills.put("luta", (double) cfg.luta()); // preparação, como nos testes de combate
        if (cfg.arma() != null) {
            sim.applyNow(List.of(new Effect.Give(cfg.arma(), 1, 0)));
            sim.submit(new Command.Equip(cfg.arma()));
            sim.stepPaused();
        }
        sim.applyNow(List.of(new Effect.Encounter(cfg.encontro())));
        if (v.enemies().isEmpty()) throw new IllegalStateException("o encontro " + cfg.encontro() + " não apareceu");

        PoliticaDeLuta politica = new PoliticaDeLuta(db, cfg.foge());
        long inicio = v.clock().tick();
        for (long t = 0; t < TETO_TICKS; t++) {
            for (Command c : politica.decidir(v, sim.combat().maxHealth())) sim.submit(c);
            List<SimEvent> eventos = sim.step();
            long agora = v.clock().tick() - inicio;
            for (SimEvent e : eventos) {
                if (e instanceof SimEvent.PlayerDefeated || e instanceof SimEvent.PlayerDied)
                    return new Resultado(Desfecho.DERROTA, 0, agora);
            }
            if (!AREA.equals(v.areaId())) return new Resultado(Desfecho.FUGA, v.health(), agora);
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
        List<String> feitos = new java.util.ArrayList<>();
        for (Configuracao c : configs) {
            if (feitos.contains(c.encontro())) continue;
            feitos.add(c.encontro());
            yaml.append("- id: ").append(c.encontro()).append('\n')
                    .append("  area: ").append(AREA).append('\n')
                    .append("  enemies:\n")
                    .append("    - {enemy: ").append(c.inimigo()).append(", qty: ").append(c.quantos()).append("}\n")
                    .append("  chance: 0\n")
                    .append("  cooldown: 0\n");
        }
        Files.writeString(tmp.resolve("encounters.yaml"), yaml, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        return tmp;
    }

    static void apagar(Path pasta) {
        try (Stream<Path> todos = Files.walk(pasta)) {
            for (Path p : todos.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        } catch (IOException e) {
            System.err.println("Não apagou " + pasta + ": " + e.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        Configuracao cfg = new Configuracao(30, "lobo", 2, "2 lobos", true, null);
        Path tmp = conteudoComEncontros(Path.of("content"), List.of(cfg));
        try {
            ContentDb db = ContentDb.load(tmp);
            if (!db.problems().isEmpty()) {
                System.err.println("Conteúdo com problemas: " + db.problems());
                System.exit(1);
            }
            for (long s = 1; s <= 5; s++) {
                Resultado r = lutar(db, cfg, s);
                System.out.printf(Locale.ROOT, "semente %d: %s, vida %.1f, %.1f s%n", s, r.desfecho(), r.vidaNoFim(),
                        r.ticks() / (double) GameClock.TICKS_PER_SECOND);
            }
        } finally {
            apagar(tmp);
        }
    }
}
