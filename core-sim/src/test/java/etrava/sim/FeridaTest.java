package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** D-253: a ferida que fica: quem apanha feio trabalha pior por uns dias, e quem dá o serviço repara. */
class FeridaTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    /** Um lobo colado no jogador, com {@code vida} de sobra, até o primeiro golpe que entrar. */
    private static Simulation mordida(double vida) {
        Simulation sim = Simulation.newGame(content, 3, "estrada");
        sim.stateWorld().enemies.clear();
        sim.applyNow(List.of(new Effect.Encounter("lobos_estrada")));
        World w = sim.stateWorld();
        EnemyState lobo = w.enemies.get(0);
        w.enemies.removeIf(e -> e != lobo);
        w.health = vida;
        for (int i = 0; i < 3000 && w.health >= vida; i++) {
            w.player.x = lobo.x + 0.8;
            w.player.y = lobo.y;
            sim.step();
        }
        assertTrue(w.health < vida, "o lobo não mordeu");
        return sim;
    }

    private static double mao(Simulation sim) {
        return sim.stateWorld().afflictions.getOrDefault("player", java.util.Map.of()).getOrDefault(Combat.WOUND, 0.0);
    }

    @Test
    void apanharFeioMachucaAMao() {
        assertEquals(Combat.WOUND_DAYS, mao(mordida(20)));
    }

    @Test
    void arranhaoNaoMachuca() {
        assertEquals(0, mao(mordida(90)));
    }

    @Test
    void todaFalaDeQuemDaServicoExiste() {
        content.jobs().values().stream().map(j -> j.giver()).distinct().forEach(quem ->
                assertTrue(content.openings().get(quem).any().stream().anyMatch(l -> l.now() && l.text() != null
                        && l.when().toString().contains(Combat.WOUND)), "sem reação à mão: " + quem));
    }
}
