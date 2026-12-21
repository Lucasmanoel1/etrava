package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.world.ActorState;
import etrava.sim.world.KnowledgeEntry;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Demo, etapa 3: as práticas do conteúdo, o nó de cobre (D1) e o que se perde ao achar. */
class NoDeCobreTest {
    private static final ContentDb DB = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    private static String estagio(Simulation sim, String arco) {
        var s = sim.view().arcs().get(arco);
        return s == null ? null : s.stage();
    }

    private static List<SimEvent> praticar(Simulation sim, String id) {
        sim.submit(new Command.Practice(id, null, false));
        return sim.step();
    }

    @Test
    void semOJogadorD1TerminaAteODia45() {
        for (long semente : new long[] {1, 2, 3}) {
            Simulation sim = Simulation.newGame(DB, semente, null);
            sim.fastForward(45 * sim.view().clock().ticksPerDay());
            String fim = estagio(sim, "d1_no");
            assertTrue(List.of("devolvido", "expulsa", "celi_carrega").contains(fim), semente + ": " + fim);
        }
    }

    @Test
    void aGaitaDeDamiaoFazCeliDevolverONo() {
        Simulation sim = Simulation.newGame(DB, 4, null);
        sim.applyNow(List.of(new Effect.Arc("d1_no", "sintomas")));
        assertEquals(3.0, sim.stateWorld().afflictions.get("lina").get("insonia"));
        sim.applyNow(List.of(new Effect.SetFlag("celi_tem_gaita", true)));
        sim.step();
        assertEquals("devolvido", estagio(sim, "d1_no"));
    }

    @Test
    void comONoNaForjaQuemSuaEODoran() {
        Simulation sim = Simulation.newGame(DB, 7, "vila");
        World w = sim.stateWorld();
        w.practices.add("nao_queimar");
        w.inventory.put("no_de_cobre", 1);
        for (ActorState a : w.npcs.values()) if (!a.id.equals("ferreiro")) a.status = "away";
        ActorState doran = w.npcs.get("ferreiro");
        doran.status = "present";
        doran.areaId = w.areaId;
        doran.x = w.player.x + 1;
        doran.y = w.player.y;
        List<SimEvent> evs = praticar(sim, "nao_queimar");
        assertTrue(evs.contains(new SimEvent.CostLanded("ferreiro", "febre", 3, "nao_queimar")), evs.toString());
        assertTrue(w.knows("no_passa_adiante"), "a mão saiu sem marca: o jogador viu");
    }

    @Test
    void acharCustaUmaLembrancaEAcabaNaSegundaVez() {
        Simulation sim = Simulation.newGame(DB, 7, "vila");
        World w = sim.stateWorld();
        w.practices.add("achar_perdido");
        w.opinions.put("taberneira", 30);
        w.playerKnowledge.add(new KnowledgeEntry("sal_subiu", "base", "claim", "npc:taberneira", 1, "taverna"));
        w.playerKnowledge.add(new KnowledgeEntry("arvore_voltou", "base", "claim", "npc:aldea", 1, "vila"));

        praticar(sim, "achar_perdido");
        sim.step();
        assertEquals(1, w.inventory.getOrDefault("gaita_damiao", 0));
        assertFalse(w.knows("sal_subiu"), "esquece o que ouviu de quem mais quer bem");
        assertTrue(w.knows("arvore_voltou"));
        assertEquals(1.0, w.afflictions.get("player").get("esquecimento"));

        praticar(sim, "achar_perdido");
        sim.step();
        assertEquals(1, w.inventory.getOrDefault("chave_sem_porta", 0));
        assertFalse(w.knows("arvore_voltou"));
        assertNotNull(w.afflictions.get("player").get("esquecimento"));

        assertTrue(praticar(sim, "achar_perdido").contains(new SimEvent.Refused("pratica.nao_aqui")));
    }
}
