package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.world.KnowledgeEntry;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * F6-06 (F7): o fim do dia 30 dá o epílogo do capítulo de quem joga (Fornal ou Pedra-Mansa, cada um o seu);
 * a agrimensora está em Fornal nos dias 1 a 6 e depois some de lá; a história de Nalia chega torta a Fornal.
 */
class IntegracaoFornalTest {
    private static ContentDb real;

    @BeforeAll
    static void carregar() {
        real = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static void ateODia(Simulation sim, int dia) {
        sim.fastForward(Math.round((dia - sim.view().clock().day()) * sim.view().clock().ticksPerDay()));
    }

    private static List<String> epilogoAoFimDoDia30(String origem) {
        Simulation sim = Simulation.newGame(real, 11, null, Simulation.PACE_NORMAL, origem);
        ateODia(sim, 31);
        sim.stepPaused();
        return List.copyOf(sim.stateWorld().epilogue);
    }

    @Test
    void cadaCapituloTemOSeuEpilogo() {
        String fornal = String.join(" ", epilogoAoFimDoDia30("fornal"));
        assertTrue(fornal.contains("Trinta dias em Fornal"), fornal);
        assertFalse(fornal.contains("Pedra-Mansa"), fornal);
        String pedra = String.join(" ", epilogoAoFimDoDia30("pedra_mansa"));
        assertTrue(pedra.contains("Trinta dias em Pedra-Mansa"), pedra);
        assertFalse(pedra.contains("Fornal"), pedra);
    }

    @Test
    void agrimensoraEstaEmFornalNosPrimeirosDiasEDepoisSai() {
        Simulation sim = Simulation.newGame(real, 11, null, Simulation.PACE_NORMAL, "fornal");
        sim.fastForward(Math.round(3.5 * sim.view().clock().ticksPerDay()));
        var sena = sim.stateWorld().npcs.get("agrimensora");
        assertTrue(sena.present(), "no dia 3 ela está em Fornal");
        assertTrue(sena.areaId != null && sena.areaId.startsWith("fornal_"), String.valueOf(sena.areaId));
        ateODia(sim, 6);
        sim.fastForward(Math.round(0.9 * sim.view().clock().ticksPerDay()));
        assertFalse(sim.stateWorld().npcs.get("agrimensora").areaId != null
                && sim.stateWorld().npcs.get("agrimensora").areaId.startsWith("fornal_")
                && sim.stateWorld().npcs.get("agrimensora").present(), "passado o dia 6 ela já deixou Fornal");
    }

    @Test
    void historiaDeNaliaChegaTortaAFornalEntreOsDias38E50() {
        Simulation sim = Simulation.newGame(real, 11, null, Simulation.PACE_NORMAL, "fornal");
        ateODia(sim, 60);
        KnowledgeEntry k = sim.stateWorld().npcKnowledge("fn_ambulante").get("f7_nalia_moinho"); // Nena é a portadora
        assertNotNull(k, "a história do moinho chegou a Fornal");
        assertEquals("fornal", k.version());
        assertTrue(k.day() >= 38 && k.day() <= 50, "chegou no dia " + k.day());
    }
}
