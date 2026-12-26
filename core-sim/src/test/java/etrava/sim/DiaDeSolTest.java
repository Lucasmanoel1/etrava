package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.multidao.Multidao;
import etrava.sim.world.Clima;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** D-236: Fornal tem dias abertos, quase sempre no domingo, e a rua muda nesse dia. */
class DiaDeSolTest {
    private final ContentDb content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    @Test
    void domingoCostumaAbrirEOsOutrosDiasSoAsVezes() {
        assertEquals(List.of(), content.problems());
        var caldris = Clima.regiaoDaArea(content, "fornal_fundo");
        int solDom = 0, domingos = 0, solSemana = 0, semana = 0;
        for (long semente = 1; semente <= 100; semente++) {
            int abertos = 0;
            for (int dia = 1; dia <= 60; dia++) {
                boolean sol = "sol".equals(Clima.tempo(caldris, semente, dia));
                if (sol) abertos++;
                if (dia % 7 == 0) { domingos++; if (sol) solDom++; } else { semana++; if (sol) solSemana++; }
            }
            assertTrue(abertos >= 3, "a demo inteira quase sem sol na semente " + semente + ": " + abertos);
        }
        assertEquals(0.75, solDom / (double) domingos, 0.06);
        assertEquals(0.14, solSemana / (double) semana, 0.03);
    }

    @Test
    void aFaixaDoDomingoDeSolPassaNaFrenteSoNessesDias() {
        var caldris = Clima.regiaoDaArea(content, "fornal_fundo");
        long semente = 1;
        while (!"sol".equals(Clima.tempo(caldris, semente, 7))) semente++;
        Simulation sim = Simulation.newGame(content, semente, null, Simulation.PACE_NORMAL);
        var world = sim.stateWorld();
        Multidao m = new Multidao(content, world);
        for (String area : List.of("fornal_fundo", "fornal_meio", "fornal_lanternas")) {
            assertNotNull(m.faixa(area, 10));
            assertFalse(m.faixa(area, 10).especial(), "segunda é dia comum em " + area);
        }
        world.clock.advance(6 * world.clock.ticksPerDay());
        for (String area : List.of("fornal_fundo", "fornal_meio", "fornal_lanternas")) {
            assertTrue(m.faixa(area, 10).especial(), "domingo de sol em " + area);
            assertFalse(m.faixa(area, 22).especial(), "de noite volta a faixa comum em " + area);
        }
    }
}
