package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.Simulation;
import etrava.sim.api.TravelerPolicy;
import etrava.sim.content.ContentDb;
import etrava.sim.time.Avanco;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * ET-10 (R7): o jogador automático {@code viajante} sai no dia ~12, vive em Brasa-Velha, volta no dia ~33.
 * A carta do Cap. I o alcançou fora; na volta, quem o conhece comenta a ausência antes de qualquer outro assunto.
 */
class AusenciaTest {
    private static final ContentDb CONTENT = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    @Test
    void volteiEAVilaComenta() {
        Simulation sim = Simulation.newGame(CONTENT, 1, null, Simulation.PACE_NORMAL);
        TravelerPolicy p = new TravelerPolicy(sim, "taverna");
        p.run(35);
        assertTrue(p.diaDaSaida() >= 12 && p.diaDaSaida() <= 16, "saiu no dia " + p.diaDaSaida());
        assertTrue(sim.stateWorld().flag("esteve_fora"), "esteve fora");
        assertEquals("cap2", sim.stateWorld().playerChapter);
        assertEquals(1, sim.stateWorld().inventory.getOrDefault(Avanco.CARTA_CAP1, 0), "a carta do Cap. I chegou fora");
        // de volta à comarca: vai à taverna e fala com a Marta
        sim.submit(new Command.EnterArea("taverna", null));
        sim.step();
        sim.fastForward(sim.stateWorld().clock.ticksPerHour() * ((24 + 19 - sim.stateWorld().clock.hour()) % 24)); // 19 h: ela no balcão
        sim.submit(new Command.Talk("taberneira"));
        for (int i = 0; i < 600 && sim.view().dialogue() == null; i++) sim.step();
        assertNotNull(sim.view().dialogue(), "a conversa abriu");
        assertEquals("ausencia", sim.stateWorld().dialogue.nodeId, "a Marta comenta a ausência primeiro");
    }

    /** Para a leitura do ET-10 pelo orquestrador: a crônica do viajante em 5 sementes, 45 dias, em build/et10. */
    @Test
    void cronicasParaLeitura() throws Exception {
        Path saida = Path.of("build/et10");
        java.nio.file.Files.createDirectories(saida);
        for (long s = 1; s <= 5; s++)
            java.nio.file.Files.writeString(saida.resolve("viajante_" + s + ".txt"), Cronica.gerar(CONTENT, s, "viajante", 45));
    }
}
