package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** R7 (D-168): no dia 31 o acampamento do vau tem Sena; com A2 em `averiguacao`, também Aurel e Avel. */
class AcampamentoTest {
    private static final ContentDb CONTENT = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    private static Simulation ateODia32(boolean averiguacao) {
        Simulation sim = Simulation.newGame(CONTENT, 3, "vila");
        long tpd = sim.stateWorld().clock.ticksPerDay();
        sim.fastForward(25 * tpd); // o A2 já terminou
        // sem o jogador o A2 não termina em averiguacao: o teste põe o desfecho direto no mundo
        if (averiguacao) sim.stateWorld().arcs.put("a2_avel",
                new etrava.sim.world.ArcState("averiguacao", sim.stateWorld().clock.tick(), -1));
        sim.fastForward(31 * tpd + tpd / 2 - sim.stateWorld().clock.tick()); // dia 32, meio-dia
        return sim;
    }

    @Test
    void senaNoVauSempre() {
        Simulation sim = ateODia32(false);
        assertEquals("so_sena", sim.view().arcs().get("v0_acampamento").stage());
        assertEquals("present", sim.view().npcStatus("agrimensora"));
        assertEquals("cobre_vau", sim.view().npcArea("agrimensora"));
    }

    @Test
    void comAveriguacaoAurelEAvelTambem() {
        Simulation sim = ateODia32(true);
        assertEquals("averiguacao", sim.view().arcs().get("a2_avel").stage(), "a2 " + sim.view().clock().format());
        assertEquals("com_avel", sim.view().arcs().get("v0_acampamento").stage());
        for (String id : List.of("agrimensora", "registrador", "avel")) {
            assertEquals("present", sim.view().npcStatus(id), id);
            assertEquals("cobre_vau", sim.view().npcArea(id), id);
        }
    }
}
