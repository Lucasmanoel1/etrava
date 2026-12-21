package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Motor das práticas (S1): custo, redirecionamento, aflição na vida do NPC e vocabulário (ST-01, ST-02, ST-03, ST-06). */
class PraticasTest {
    private static final ContentDb DB = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    private static Simulation pronto(long semente) {
        Simulation sim = Simulation.newGame(DB, semente, null);
        World w = sim.stateWorld();
        w.practices.addAll(List.of("fechar_corte", "nao_queimar"));
        w.skills.put("oficio", 20.0);
        w.inventory.put("sal_medicinal", 1);
        w.health = 10;
        sim.step();
        return sim;
    }

    private static List<SimEvent> praticar(Simulation sim, String id, String alvo, boolean no) {
        sim.submit(new Command.Practice(id, alvo, no));
        return sim.step();
    }

    private static List<SimEvent.CostLanded> custos(List<SimEvent> evs) {
        return evs.stream().filter(e -> e instanceof SimEvent.CostLanded).map(e -> (SimEvent.CostLanded) e).toList();
    }

    @Test
    void st01_oCustoCaiEmQuemFaz() {
        Simulation sim = pronto(7);
        World w = sim.stateWorld();
        long antes = w.clock.tick();
        List<SimEvent> evs = praticar(sim, "fechar_corte", null, false);
        assertEquals(List.of(new SimEvent.CostLanded("player", "insonia", 3, "fechar_corte")), custos(evs));
        assertTrue(evs.contains(new SimEvent.AfflictionChanged("player", "insonia", "cansado", 3)));
        assertEquals(Map.of("player", Map.of("insonia", 3.0)), w.afflictions);
        assertTrue(w.health >= 49, "curou 40: " + w.health);
        assertEquals(0, w.inventory.getOrDefault("sal_medicinal", 0));
        assertTrue(w.clock.tick() - antes >= w.clock.ticksPerHour());
    }

    @Test
    void st02_comONoOCustoCaiNoMaisPertoQueNaoSabe() {
        Simulation sim = pronto(7);
        World w = sim.stateWorld();
        w.inventory.put("no_de_cobre", 1);
        List<SimEvent.CostLanded> c = custos(praticar(sim, "fechar_corte", null, true));
        assertEquals(2, c.size(), c.toString());
        String vitima = c.get(0).owner();
        assertTrue(w.npcs.containsKey(vitima));
        assertEquals(2.4, c.get(0).qty(), 1e-9);
        assertEquals("player", c.get(1).owner());
        assertEquals(0.6, c.get(1).qty(), 1e-9);
        assertEquals(1, w.inventory.get("no_de_cobre"), "o nó não se gasta");
        assertTrue(w.npcKnowledge(vitima).values().stream().noneMatch(k -> k.source() != null && k.source().startsWith("pratica")));

        Simulation igual = pronto(7);
        igual.stateWorld().inventory.put("no_de_cobre", 1);
        praticar(igual, "fechar_corte", null, true);
        assertEquals(sim.stateHash(), igual.stateHash());
    }

    @Test
    void st02_oNoSoDesviaQuandoSeEscolheOuQuandoAPraticaExige() {
        Simulation sim = pronto(7);
        sim.stateWorld().inventory.put("no_de_cobre", 1);
        assertEquals("player", custos(praticar(sim, "fechar_corte", null, false)).get(0).owner());
        List<SimEvent.CostLanded> c = custos(praticar(sim, "nao_queimar", null, false));
        assertEquals(1, c.size());
        assertTrue(sim.stateWorld().npcs.containsKey(c.get(0).owner()));
    }

    @Test
    void semNinguemPorPertoOCustoNaoSome() {
        Simulation sim = pronto(7);
        World w = sim.stateWorld();
        w.inventory.put("no_de_cobre", 1);
        w.npcs.values().forEach(n -> n.status = "away");
        List<SimEvent.CostLanded> c = custos(praticar(sim, "nao_queimar", null, false));
        assertEquals(List.of(new SimEvent.CostLanded("player", "febre", 3, "nao_queimar")), c);
    }

    @Test
    void recusaDizOMotivoENaoGastaNada() {
        Simulation sim = pronto(7);
        World w = sim.stateWorld();
        assertTrue(praticar(sim, "nao_queimar", null, false).contains(new SimEvent.Refused("pratica.sem_item")));
        assertTrue(praticar(sim, "fechar_corte", "ninguem", false).contains(new SimEvent.Refused("pratica.sem_alvo")));
        w.skills.put("oficio", 5.0);
        assertTrue(praticar(sim, "fechar_corte", null, false).contains(new SimEvent.Refused("pratica.sem_habilidade")));
        w.practices.clear();
        assertTrue(praticar(sim, "fechar_corte", null, false).contains(new SimEvent.Refused("pratica.desconhecida")));
        assertTrue(w.afflictions.isEmpty());
        assertEquals(1, w.inventory.get("sal_medicinal"));
    }

    @Test
    void efeitoDeConversaPraticaDepois() {
        Simulation sim = pronto(7);
        sim.applyNow(List.of(new Effect.Practice("fechar_corte", "player")));
        assertEquals(3.0, sim.stateWorld().afflictions.get("player").get("insonia"));
        assertNull(sim.stateWorld().pendingPractice);
    }

    @Test
    void st03_belmiroAdoeceVaiParaACamaESara(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(DB, 7, null);
        World w = sim.stateWorld();
        long dia = w.clock.ticksPerDay();
        sim.applyNow(List.of(new Effect.Afflict("belmiro", "insonia", 5)));
        assertEquals(0.5, new etrava.sim.story.Afflictions(DB, w, null).workFactor("belmiro"));
        assertEquals(-10, new etrava.sim.story.Afflictions(DB, w, null).mood("belmiro"));
        assertNull(w.npcScheduleSet.get("belmiro"));
        sim.applyNow(List.of(new Effect.Afflict("belmiro", "insonia", 4.5)));
        assertEquals("acamado", w.npcScheduleSet.get("belmiro"));

        Path arq = dir.resolve("s.etrava");
        sim.save(arq, "2026-01-01");
        Simulation volta = Simulation.load(DB, arq);
        assertEquals(sim.stateHash(), volta.stateHash());

        sim.fastForward(dia);
        volta.fastForward(dia);
        assertEquals(sim.stateHash(), volta.stateHash());
        assertEquals(8.5, w.afflictions.get("belmiro").get("insonia"), 1e-9);
        assertEquals("padrao", w.npcScheduleSet.get("belmiro"));
        assertTrue(w.afflictionPrevSet.isEmpty());
        sim.fastForward(9 * dia);
        assertFalse(w.afflictions.containsKey("belmiro"));
    }

    /** Se a história troca a agenda de quem está de cama, a troca vale quando ele sarar. */
    @Test
    void agendaTrocadaDuranteADoencaNaoSePerde() {
        ContentDb db = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
        var b = db.npcs().get("belmiro");
        b.schedules().put("viagem", b.schedule());
        Simulation sim = Simulation.newGame(db, 7, null);
        sim.applyNow(List.of(new Effect.Afflict("belmiro", "febre", 5), new Effect.NpcSchedule("belmiro", "viagem")));
        assertEquals("acamado", sim.stateWorld().npcScheduleSet.get("belmiro"));
        sim.applyNow(List.of(new Effect.Afflict("belmiro", "febre", -5)));
        assertEquals("viagem", sim.stateWorld().npcScheduleSet.get("belmiro"));
    }

    @Test
    void donoInexistenteEIgnorado() {
        Simulation sim = Simulation.newGame(DB, 7, null);
        sim.applyNow(List.of(new Effect.Afflict("npc", "insonia", 3)));
        assertTrue(sim.stateWorld().afflictions.isEmpty());
    }

    @Test
    void vocabularioLeDoYaml() throws Exception {
        ObjectMapper m = new ObjectMapper();
        assertEquals(new Condition.Afflicted("belmiro", "exausto", null, null),
                Rules.condition(m.readTree("{\"afflicted\":{\"npc\":\"belmiro\",\"tag\":\"exausto\"}}")));
        assertEquals(new Condition.Afflicted("player", null, "insonia", 2.0),
                Rules.condition(m.readTree("{\"afflicted\":{\"who\":\"player\",\"id\":\"insonia\",\"min\":2}}")));
        assertEquals(new Condition.KnowsPractice("fechar_corte"), Rules.condition(m.readTree("{\"knowsPractice\":\"fechar_corte\"}")));
        List<Effect> esperados = new ArrayList<>(List.of(new Effect.Afflict("npc", "insonia", 2), new Effect.Heal("chosen", 40),
                new Effect.Practice("fechar_corte", "npc"), new Effect.LearnPractice("fechar_corte")));
        assertEquals(esperados, Rules.effects(m.readTree("[{\"afflict\":{\"id\":\"insonia\",\"qty\":2}},{\"heal\":{\"amount\":40}},"
                + "{\"practice\":{\"id\":\"fechar_corte\"}},{\"learnPractice\":\"fechar_corte\"}]")));
    }
}
