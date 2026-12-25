package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.ActorView;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** D-231: o que dois estreantes não conseguiram fazer nos primeiros dias. */
class PrimeirosDiasTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation jogo(String origem) {
        return Simulation.newGame(content, 3, null, Simulation.PACE_NORMAL, origem);
    }

    private static void ate(Simulation sim, int dia, double hora) {
        var r = sim.view().clock();
        sim.fastForward(Math.round(((dia - r.day()) * 24 + hora - r.minuteOfDay() / 60.0) * r.ticksPerHour()));
    }

    private static List<SimEvent> passo(Simulation sim, Command c) {
        sim.submit(c);
        return sim.step();
    }

    private static void falar(Simulation sim, String npc) {
        String area = sim.view().npcArea(npc);
        if (!area.equals(sim.view().areaId())) passo(sim, new Command.EnterArea(area, null));
        ActorView a = sim.view().npc(npc);
        passo(sim, new Command.Teleport(a.x(), a.y()));
        passo(sim, new Command.Talk(npc));
        assertNotNull(sim.view().dialogue(), npc);
    }

    private static List<SimEvent> escolher(Simulation sim, String trecho) {
        var l = sim.view().dialogue().choices();
        for (int i = 0; i < l.size(); i++) if (l.get(i).text().contains(trecho)) return passo(sim, new Command.Choose(i));
        return fail(trecho + " não está em " + l);
    }

    private static String prensa(Simulation sim) { return sim.view().arcs().get("c1_prensa").stage(); }

    @Test
    void aCamaDasDuasOrigensPassaANoite() {
        for (String[] o : new String[][] {{"pedra_mansa", "cama_aprendiz", "oficina"}, {"fornal", "cama_quarto", "fornal_quarto"}}) {
            Simulation sim = jogo(o[0]);
            ate(sim, 1, 22);
            var d = content.details(o[2]).stream().filter(x -> x.id().equals(o[1])).findFirst().orElseThrow();
            double[] p = d.ponto(sim.area());
            List<SimEvent> e = new ArrayList<>(passo(sim, new Command.Examine(o[1])));
            for (int i = 0; i < 600 && sim.view().dialogue() == null; i++) e.addAll(sim.step());
            assertNotNull(sim.view().dialogue(), o[1] + " em " + p[0] + "," + p[1] + ": não chegou à cama");
            e.addAll(escolher(sim, "dormir"));
            for (int i = 0; i < 3; i++) e.addAll(sim.step());
            assertEquals(2, sim.view().clock().day(), o[0]);
            assertTrue(e.stream().anyMatch(x -> x instanceof SimEvent.TimeSkipped t && t.slept()), "o salvamento depende disto");
        }
    }

    @Test
    void quemPedeParaVerAAssembleiaVe() {
        Simulation sim = jogo("fornal");
        ate(sim, 3, 18.5); // o dia 1 é segunda
        sim.applyNow(List.of(new Effect.Arc("c3_tracado", "edital")));
        falar(sim, "fn_trenk");
        escolher(sim, "assembleia");
        for (int i = 0; i < 10 && sim.view().dialogue() != null && !sim.view().dialogue().cena(); i++) passo(sim, new Command.Advance());
        for (int i = 0; i < 3 && sim.view().dialogue() == null; i++) sim.step();
        assertNotNull(sim.view().dialogue(), "a cena abre quando a conversa fecha");
        assertTrue(sim.view().dialogue().cena());
        assertFalse(sim.stateWorld().flag("assembleia_voto_ouvida"));
    }

    @Test
    void aPrensaEsperaODiaCerto() {
        Simulation sim = jogo("fornal");
        ate(sim, 1, 12);
        sim.applyNow(List.of(new Effect.SetFlag("denunciou_peca", true)));
        assertEquals("denuncia_marcada", prensa(sim));
        ate(sim, 3, 20);
        assertEquals("denuncia_marcada", prensa(sim));
        ate(sim, 3, 22);
        assertEquals("denunciada", prensa(sim));

        sim = jogo("fornal");
        ate(sim, 1, 12);
        sim.applyNow(List.of(new Effect.SetFlag("consertou_prensa", true)));
        assertEquals("conserto_marcado", prensa(sim));
        ate(sim, 2, 6);
        assertEquals("conserto_direito", prensa(sim));

        sim = jogo("fornal");
        ate(sim, 1, 12);
        sim.applyNow(List.of(new Effect.SetFlag("calou_peca", true)));
        ate(sim, 2, 6);
        assertEquals("calada", prensa(sim), "ainda dá para voltar atrás");
        ate(sim, 5, 12);
        assertEquals("peca_ruim", prensa(sim));
    }

    @Test
    void aFaltaTemVozEMultaEDepoisAcaba() {
        Simulation sim = jogo("fornal");
        ate(sim, 1, 7.5);
        falar(sim, "fn_supervisor");
        assertTrue(sim.view().dialogue().text().contains("lousa"), sim.view().dialogue().text());
        passo(sim, new Command.LeaveDialogue());
        ate(sim, 2, 6);
        assertTrue(sim.stateWorld().flag("faltou_ao_turno"));
        assertEquals(2, sim.stateWorld().dividas.get("companhia"));
        for (String id : content.incidents().keySet()) sim.stateWorld().flags.put("imprevisto." + id, true);
        falar(sim, "fn_supervisor");
        passo(sim, new Command.LeaveDialogue());
        List<SimEvent> e = passo(sim, new Command.Work("turno_caldeiraria"));
        assertTrue(e.stream().anyMatch(x -> x instanceof SimEvent.DebtPaid), e.toString());
        assertFalse(sim.stateWorld().flag("faltou_ao_turno"));
    }

    @Test
    void perguntaRespondidaNaoVoltaNoDiaSeguinte() {
        Simulation sim = jogo("pedra_mansa");
        ate(sim, 1, 15);
        falar(sim, "lina");
        escolher(sim, "Cansada?");
        passo(sim, new Command.LeaveDialogue());
        for (int dia = 2; dia <= 6; dia++) {
            ate(sim, dia, 15);
            falar(sim, "lina");
            for (var c : sim.view().dialogue().choices()) assertFalse(c.text().toLowerCase().contains("cans"), c.text());
            passo(sim, new Command.LeaveDialogue());
        }
        ate(sim, 14, 15);
        falar(sim, "lina");
        assertTrue(sim.view().dialogue().choices().stream().anyMatch(c -> c.text().toLowerCase().contains("cans")));
    }

    @Test
    void avelNaoContaOQueNega() {
        Simulation sim = jogo("pedra_mansa");
        sim.applyNow(List.of(new Effect.Arc("a2_avel", "estranho_chega")));
        var n = sim.stateWorld().npcKnowledge("avel");
        assertTrue(n.containsKey("forasteiro_pergunta"));
        assertTrue(content.npcs().get("avel").cala("forasteiro_pergunta"));
    }

    @Test
    void celiContinuaDandoServicoDepoisDoCachorro() {
        Simulation sim = jogo("pedra_mansa");
        sim.applyNow(List.of(new Effect.Arc("h1_frutas", "celi_descobre")));
        ate(sim, 2, 9);
        falar(sim, "aldea");
        assertTrue(sim.view().dialogue().choices().stream().anyMatch(c -> c.text().contains("pomar")
                || c.text().contains("braços") || c.text().contains("colher")), sim.view().dialogue().choices().toString());
    }
}
