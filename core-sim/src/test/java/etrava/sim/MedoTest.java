package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** D-252: gente com medo: a queda de um companheiro abala, e a de quem puxa o bando espanta. */
class MedoTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation bando(String encontro) {
        Simulation sim = Simulation.newGame(content, 3, "estrada");
        sim.stateWorld().enemies.clear();
        sim.applyNow(List.of(new Effect.Encounter(encontro)));
        World w = sim.stateWorld();
        w.skills.put("luta", 100.0);
        w.health = 10_000;
        for (EnemyState e : w.enemies) e.nextAttackTick = Long.MAX_VALUE / 2;
        return sim;
    }

    private static List<EnemyState> de(Simulation sim, String tipo) {
        return sim.stateWorld().enemies.stream().filter(e -> e.type.equals(tipo)).toList();
    }

    /** Põe o jogador colado no alvo, deixa-o com 1 de vida e bate até ele cair; os eventos do golpe que derrubou. */
    private static List<SimEvent> derrubar(Simulation sim, EnemyState alvo) {
        World w = sim.stateWorld();
        alvo.health = 1;
        for (int i = 0; i < 400; i++) {
            w.player.x = alvo.x + 0.8;
            w.player.y = alvo.y;
            w.attackReadyTick = 0;
            w.stamina = 100;
            sim.submit(new Command.Attack(alvo.id, false));
            List<SimEvent> ev = new ArrayList<>(sim.step());
            if (EnemyState.DOWN.equals(alvo.state) || !w.enemies.contains(alvo)) return ev;
        }
        return fail("não caiu: " + alvo.type);
    }

    private static boolean houve(List<SimEvent> ev, String id, String what) {
        return ev.stream().anyMatch(v -> v instanceof SimEvent.EnemyChanged c && c.enemyId().equals(id) && c.what().equals(what));
    }

    @Test
    void derrubarQuemPuxaEspantaOBando() {
        Simulation sim = bando("saqueadores_posto");
        derrubar(sim, de(sim, "cabeca_bando").get(0));
        assertTrue(sim.stateWorld().enemies.stream().noneMatch(EnemyState::hostile), "os dois largaram a luta");
    }

    @Test
    void umCaidoQualquerSoFazVacilar() {
        Simulation sim = bando("saqueadores_posto");
        EnemyState primeiro = de(sim, "saqueador").get(0), outro = de(sim, "saqueador").get(1);
        EnemyState cabeca = de(sim, "cabeca_bando").get(0);
        List<SimEvent> ev = derrubar(sim, primeiro);
        assertTrue(outro.hostile());
        assertEquals(1, outro.abalo);
        assertTrue(houve(ev, outro.id, "hesitou"));
        derrubar(sim, outro);
        assertEquals(2, cabeca.abalo);
        assertTrue(cabeca.hostile(), "coragem 4: duas quedas não bastam");
    }

    @Test
    void bichoNaoSeAbala() {
        Simulation sim = bando("lobos_estrada");
        EnemyState outro = sim.stateWorld().enemies.get(1);
        derrubar(sim, sim.stateWorld().enemies.get(0));
        assertTrue(outro.hostile());
        assertEquals(0, outro.abalo);
    }

    @Test
    void oSustoVaiNoSave() {
        Simulation sim = bando("saqueadores_posto");
        derrubar(sim, de(sim, "saqueador").get(0));
        World lido = SaveGame.fromJson(SaveGame.toJson(sim.stateWorld()));
        assertEquals(2, lido.enemies.stream().mapToInt(e -> e.abalo).sum());
    }
}
