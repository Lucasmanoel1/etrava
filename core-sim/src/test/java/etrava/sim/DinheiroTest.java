package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.ActorView;
import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** D-229: o dinheiro que sobra tem onde ir, e onde ele vai muda alguma coisa. */
class DinheiroTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation jogo(String origem, long semente, int hora, int dinheiro) {
        Simulation sim = Simulation.newGame(content, semente, null, Simulation.PACE_NORMAL, origem);
        double agora = sim.view().clock().minuteOfDay() / 60.0;
        sim.fastForward(Math.round((hora - agora + 24) % 24 * sim.view().clock().ticksPerHour()));
        sim.applyNow(List.of(new Effect.Give(null, 1, dinheiro)));
        return sim;
    }

    private static void passo(Simulation sim, Command c) {
        sim.submit(c);
        sim.step();
    }

    private static void falar(Simulation sim, String npc) {
        if (sim.view().dialogue() != null) passo(sim, new Command.LeaveDialogue());
        String area = sim.view().npcArea(npc);
        if (!area.equals(sim.view().areaId())) passo(sim, new Command.EnterArea(area, null));
        ActorView a = sim.view().npc(npc);
        passo(sim, new Command.Teleport(a.x(), a.y()));
        passo(sim, new Command.Talk(npc));
        assertNotNull(sim.view().dialogue(), "não conversou com " + npc);
    }

    private static int indice(Simulation sim, String trecho) {
        DialogueView d = sim.view().dialogue();
        for (int i = 0; d != null && i < d.choices().size(); i++) if (d.choices().get(i).text().contains(trecho)) return i;
        return -1;
    }

    private static void escolher(Simulation sim, String trecho) {
        int i = indice(sim, trecho);
        assertTrue(i >= 0, "sem a escolha '" + trecho + "' em " + sim.view().dialogue());
        passo(sim, new Command.Choose(i));
    }

    private static String estagio(Simulation sim, String arco) {
        return sim.view().arcs().get(arco).stage();
    }

    @Test
    void rodadaCustaDozeEVoltaDepoisDeTresNoites() {
        Simulation sim = jogo("pedra_mansa", 3, 20, 100);
        int antes = sim.view().money();
        falar(sim, "taberneira");
        escolher(sim, "oze");
        assertEquals(antes - 12, sim.view().money());
        falar(sim, "taberneira");
        assertEquals(-1, indice(sim, "oze"), "a rodada não se repete na mesma noite");
        sim.fastForward(Math.round(72 * sim.view().clock().ticksPerHour()));
        falar(sim, "taberneira");
        assertTrue(indice(sim, "oze") >= 0, "três noites depois ela volta");
    }

    @Test
    void salAdiantadoChegaEmDoisDias() {
        Simulation sim = jogo("pedra_mansa", 3, 10, 100);
        sim.applyNow(List.of(new Effect.Arc("b3_sal", "pote_baixo")));
        int antes = sim.view().money();
        falar(sim, "rede");
        escolher(sim, "adiantado");
        escolher(sim, "Sessenta");
        assertEquals(antes - 60, sim.view().money());
        sim.fastForward(Math.round(50 * sim.view().clock().ticksPerHour()));
        assertEquals("caravana_chega", estagio(sim, "b3_sal"));
    }

    @Test
    void caixaDaGreveAjudaOAcordo() {
        int com = 0, sem = 0;
        for (int semente = 1; semente <= 24; semente++) {
            for (boolean caixa : new boolean[] {false, true}) {
                Simulation sim = jogo("fornal", semente, 10, 0);
                if (caixa) sim.applyNow(List.of(new Effect.SetFlag("caixa_da_greve", true)));
                sim.applyNow(List.of(new Effect.Arc("c3_tracado", "greve_de_pe")));
                sim.fastForward(Math.round(24 * 5 * sim.view().clock().ticksPerHour()));
                boolean acordo = "greve_acordo".equals(estagio(sim, "c3_tracado"));
                if (caixa && acordo) com++;
                if (!caixa && acordo) sem++;
            }
        }
        assertTrue(com > sem, "com caixa " + com + ", sem caixa " + sem);
        assertTrue(com < 24, "a caixa ajuda, não garante");
    }

    @Test
    void caixaDaGreveEColetaSaemDaConversaUmaVezSo() {
        Simulation sim = jogo("fornal", 3, 10, 100);
        sim.applyNow(List.of(new Effect.Arc("c3_tracado", "greve_em_pauta"), new Effect.Arc("c1_prensa", "peca_ruim")));
        int antes = sim.view().money();
        falar(sim, "fn_trenk");
        escolher(sim, "caixa para quem");
        escolher(sim, "Vinte e cinco");
        assertEquals(antes - 25, sim.view().money());
        falar(sim, "fn_colega");
        escolher(sim, "Ponho dez");
        assertEquals(antes - 35, sim.view().money());
        falar(sim, "fn_colega");
        assertEquals(-1, indice(sim, "Ponho dez"));
    }
}
