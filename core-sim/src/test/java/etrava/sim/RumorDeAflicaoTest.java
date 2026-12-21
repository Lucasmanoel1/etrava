package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import etrava.sim.api.Command;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import etrava.sim.world.ActorState;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Rumor e consequência (S2): gente adoecendo junto, prática vista e o A1 sobre aflições (ST-04, ST-05). */
class RumorDeAflicaoTest {
    private static final ContentDb DB = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    private static final String VILA = "gente_adoecendo_em_pedra_mansa", BRASA = "gente_adoecendo_em_brasa_velha";

    private static List<String> quemSabe(Simulation sim, String fato) {
        World w = sim.stateWorld();
        return w.npcs.keySet().stream().filter(n -> w.npcKnowledge(n).containsKey(fato)).toList();
    }

    private static void adoecer(Simulation sim, String... npcs) {
        List<Effect> l = new ArrayList<>();
        for (String n : npcs) l.add(new Effect.Afflict(n, "insonia", 8));
        sim.applyNow(l);
    }

    @Test
    void st04_doisDoentesNoLugarViramAssuntoNaVersaoDaFaccao() {
        Simulation sim = Simulation.newGame(DB, 3, null);
        adoecer(sim, "aldea", "taberneira");
        sim.fastForward(2 * sim.view().clock().ticksPerDay());
        List<String> sabem = quemSabe(sim, VILA);
        assertFalse(sabem.isEmpty());
        assertTrue(quemSabe(sim, BRASA).isEmpty(), "só no lugar em que aconteceu");
        World w = sim.stateWorld();
        List<String> viramDaVila = sabem.stream().filter(n -> "pedra_mansa".equals(DB.npcs().get(n).faction()))
                .filter(n -> w.npcKnowledge(n).get(VILA).source().equals("viu")).toList();
        assertFalse(viramDaVila.isEmpty());
        for (String n : viramDaVila) assertEquals("castigo", w.npcKnowledge(n).get(VILA).version(), n);
        assertEquals(1, w.chronicle.stream().filter(c -> c.type().equals("aflicao")).count(), "uma vez só");

        Simulation bv = Simulation.newGame(DB, 3, null);
        adoecer(bv, "mina", "nono");
        bv.fastForward(2 * bv.view().clock().ticksPerDay());
        World b = bv.stateWorld();
        List<String> la = quemSabe(bv, BRASA);
        assertFalse(la.isEmpty());
        assertTrue(la.stream().map(n -> b.npcKnowledge(n).get(BRASA)).filter(k -> k.source().equals("viu"))
                .anyMatch(k -> k.version().equals("doenca")), "Brasa-Velha vê doença");
    }

    @Test
    void st04_umDoenteSoNaoViraAssunto() {
        Simulation sim = Simulation.newGame(DB, 3, null);
        adoecer(sim, "aldea", "mina"); // um em cada lugar
        sim.fastForward(2 * sim.view().clock().ticksPerDay());
        assertTrue(quemSabe(sim, VILA).isEmpty());
        assertTrue(quemSabe(sim, BRASA).isEmpty());
    }

    /** O caminho do jogador: adoecem Celi e Doran, e no dia seguinte Marta conta na taverna. */
    @Test
    void st04_oJogadorOuveNaTaverna() {
        Simulation sim = Simulation.newGame(DB, 3, null);
        adoecer(sim, "aldea", "ferreiro");
        sim.fastForward(sim.view().clock().ticksPerDay() + 6 * sim.view().clock().ticksPerHour()); // dia 2, 12:00: Marta no balcão
        assertTrue(quemSabe(sim, VILA).contains("taberneira"), quemSabe(sim, VILA).toString());
        sim.submit(new Command.EnterArea("taverna", null));
        sim.step();
        sim.submit(new Command.Talk("taberneira"));
        for (int i = 0; i < 1800 && sim.view().dialogue() == null; i++) sim.step();
        for (int vez = 0; vez < 1 && !sim.view().knows(VILA); vez++) {
            var opcoes = sim.view().dialogue().choices();
            for (int i = 0; i < opcoes.size(); i++)
                if (List.of("O que andam dizendo?", "E o que mais?").contains(opcoes.get(i).text())) sim.submit(new Command.Choose(i));
            sim.step();
        }
        assertTrue(sim.view().knows(VILA), "o jogador deveria ouvir de Marta");
    }

    private static Simulation praticando(boolean comGente) {
        Simulation sim = Simulation.newGame(DB, 7, null);
        World w = sim.stateWorld();
        w.practices.add("fechar_corte");
        w.skills.put("oficio", 20.0);
        w.inventory.put("sal_medicinal", 1);
        sim.step();
        if (!comGente) w.npcs.values().forEach(n -> n.status = "away");
        sim.submit(new Command.Practice("fechar_corte", null, false));
        sim.step();
        return sim;
    }

    @Test
    void st04_quemVePraticarGuardaEContaMasSoQuemViu() {
        Simulation so = praticando(false);
        assertTrue(quemSabe(so, "jogador_praticou").isEmpty());

        Simulation sim = praticando(true);
        World w = sim.stateWorld();
        List<String> viram = quemSabe(sim, "jogador_praticou");
        assertFalse(viram.isEmpty());
        for (String n : viram) {
            ActorState a = w.npcs.get(n);
            assertEquals(w.areaId, a.areaId);
            assertTrue(w.memories(n).stream().anyMatch(m -> m.type().equals("pratica_vista")));
        }
    }

    private static final String A1 = "a1_nalia";

    private static Simulation emImpasse(Effect... mais) {
        Simulation sim = Simulation.newGame(DB, 1, null);
        for (String s : List.of("restauracao", "insonia", "vozes", "impasse")) sim.applyNow(List.of(new Effect.Arc(A1, s)));
        sim.applyNow(List.of(mais));
        return sim;
    }

    private static double insonia(Simulation sim, String quem) { return sim.stateWorld().afflictions.getOrDefault(quem, java.util.Map.of()).getOrDefault("insonia", 0.0); }

    @Test
    void st05_naliaCarregaEnquantoAArvoreCobraESaraDepois() {
        Simulation sim = emImpasse();
        long dia = sim.view().clock().ticksPerDay();
        assertEquals(6, insonia(sim, "nalia"));
        sim.fastForward(3 * dia);
        assertEquals(6, insonia(sim, "nalia"), "o descanso não basta");
        sim.applyNow(List.of(new Effect.Arc(A1, "pai_corta_arvore")));
        sim.fastForward(dia);
        assertEquals(5, insonia(sim, "nalia"), "melhora aos poucos");
        sim.fastForward(6 * dia);
        assertEquals(0, insonia(sim, "nalia"));
    }

    @Test
    void st05_osVoluntariosDividemEAVilaRepara() {
        Simulation sim = emImpasse(new Effect.SetFlag("vol_moleiro", true), new Effect.SetFlag("vol_taberneira", true),
                new Effect.SetFlag("vol_jogador", true), new Effect.SetVar("voluntarios", 3));
        assertEquals("leve", sim.arcOutcome(A1));
        assertEquals(0, insonia(sim, "nalia"));
        assertEquals(0, insonia(sim, "moleiro"), "só a partir da primeira noite");
        sim.fastForward(4 * sim.view().clock().ticksPerDay());
        for (String q : List.of("moleiro", "taberneira", "player")) assertEquals(3, insonia(sim, q), q);
        assertEquals(0, insonia(sim, "ferreiro"), "quem não entrou não paga");
        assertFalse(quemSabe(sim, VILA).isEmpty());
    }

    @Test
    void st05_semNinguemNaliaFicaDeCamaPorAflicao() {
        Simulation sim = emImpasse(new Effect.Arc(A1, "nalia_piora"));
        assertEquals("acamado", sim.stateWorld().npcScheduleSet.get("nalia"));
        sim.fastForward(5 * sim.view().clock().ticksPerDay());
        assertEquals("acamado", sim.stateWorld().npcScheduleSet.get("nalia"));
        assertEquals("de_cama", sim.view().npc("nalia").activity());
    }

    @Test
    void sustainNaoBaixaNemAcumulaEVaiEVolta() throws Exception {
        Simulation sim = Simulation.newGame(DB, 7, null);
        Effect s = new Effect.Sustain("belmiro", "insonia", 3);
        sim.applyNow(List.of(s, s));
        assertEquals(3, insonia(sim, "belmiro"));
        sim.applyNow(List.of(new Effect.Afflict("belmiro", "insonia", 2), s));
        assertEquals(5, insonia(sim, "belmiro"));
        assertEquals(List.of(s), Rules.effects(new ObjectMapper().valueToTree(List.of(Rules.toJson(s)))));
    }
}
