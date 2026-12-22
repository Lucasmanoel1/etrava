package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ChapterDef;
import etrava.sim.content.ContentDb;
import etrava.sim.story.Balanco;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Etapa 7 da demo: no fim do dia 60 sai o epílogo do Ato II (em tela, onde o jogador estiver), em lugar do
 * balanço daquele dia; o mundo segue e o balanço seguinte sai no dia 90.
 */
class FimDaDemoTest {
    private static ContentDb content;

    @BeforeAll
    static void carregar() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static List<SimEvent> ateODia(Simulation sim, int dia) {
        sim.fastForward(Math.round((dia - sim.view().clock().day()) * (double) sim.view().clock().ticksPerDay()));
        return sim.stepPaused();
    }

    private static List<SimEvent.DemoEnded> fins(List<SimEvent> eventos) {
        return eventos.stream().filter(e -> e instanceof SimEvent.DemoEnded).map(e -> (SimEvent.DemoEnded) e).toList();
    }

    private static long balancos(List<SimEvent> eventos) {
        return eventos.stream().filter(e -> e instanceof SimEvent.ChapterEnded c && c.balanco()).count();
    }

    @Test
    void conteudoDeclaraOFimNoDia60() {
        assertEquals(List.of(), content.problems());
        ChapterDef cap2 = content.chapters().get(ChapterDef.CAP2);
        assertEquals(60, cap2.fimDaDemoDia());
        assertNotNull(content.fimDaDemo(ChapterDef.CAP2));
    }

    @Test
    void aprendizVeOFimNoDia61ESegueJogando() {
        Simulation sim = Simulation.newGame(content, 3, null);
        sim.stepPaused();
        World w = sim.stateWorld();
        List<SimEvent> ate60 = ateODia(sim, 60);
        assertTrue(fins(ate60).isEmpty(), "o dia 60 ainda é jogado");
        assertEquals(0, balancos(ate60), "o balanço do dia 60 fica para o fim da demo");

        List<SimEvent.DemoEnded> fim = fins(ateODia(sim, 61));
        assertEquals(1, fim.size());
        List<String> texto = fim.get(0).epilogue();
        assertTrue(texto.size() >= 8, "abertura, casa, os arcos do Ato II e o fecho: " + texto);
        assertTrue(texto.get(0).startsWith("Sessenta dias desde aquela manhã"), texto.get(0));
        assertTrue(w.flag(Balanco.DEMO_ENCERRADA));
        assertEquals(texto, w.epilogues.get(Balanco.FIM_DA_DEMO));
        assertEquals(1.0, w.var(Balanco.VAR), "conta como o balanço da estação");

        List<SimEvent> depois = ateODia(sim, 90);
        assertTrue(fins(depois).isEmpty(), "o fim da demo sai uma vez só");
        assertEquals(1, balancos(depois), "o mundo segue: o balanço seguinte sai no dia 90");
    }

    @Test
    void operarioTemAberturaPropria() {
        Simulation sim = Simulation.newGame(content, 5, null, Simulation.PACE_NORMAL, "fornal");
        sim.stepPaused();
        ateODia(sim, 60);
        List<SimEvent.DemoEnded> fim = fins(ateODia(sim, 61));
        assertEquals(1, fim.size());
        assertTrue(fim.get(0).epilogue().get(0).contains("Fornal"), fim.get(0).epilogue().get(0));
        assertFalse(fim.get(0).epilogue().stream().anyMatch(l -> l.contains("Avel")), "a casa do operário é o Fundo");
    }
}
