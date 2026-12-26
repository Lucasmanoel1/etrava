package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** D-234: a Rua das Lanternas se percorre a pé, do Fundo ao Fundo, e toda porta leva para dentro e de volta. */
class LanternasTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    /** Anda até o ponto da área atual e espera a troca; devolve quantos ticks levou. */
    private static int ir(Simulation sim, String ponto, String destino) {
        var p = sim.area().spots().get(ponto);
        sim.submit(new Command.MoveTo(p.x(), p.y()));
        int t = 0;
        while (!destino.equals(sim.view().areaId()) && t < 6000) {
            sim.step();
            t++;
        }
        assertEquals(destino, sim.view().areaId(), "andando até " + ponto);
        return t;
    }

    @Test
    void atravessaARuaEEntraEmTodaPorta() {
        Simulation sim = Simulation.newGame(content, 5, "fornal_fundo");
        ir(sim, "beco_lanternas", "fornal_lanternas");
        for (String casa : new String[] {"pensao", "barbeiro", "penhores", "celeste", "banhos", "coreto"}) {
            ir(sim, casa + "_porta", "fornal_" + casa);
            ir(sim, "porta", "fornal_lanternas");
        }
        ir(sim, "ladeira", "fornal_fundo");
        assertTrue(sim.view().playerX() > 85, "sai na ponta leste do Fundo");
        ir(sim, "rua_leste", "fornal_lanternas");
        int ticks = ir(sim, "beco", "fornal_fundo");
        assertTrue(ticks > 100, "a rua tem comprimento");
        System.out.println("Rua das Lanternas de ponta a ponta: " + ticks + " ticks");
    }
}
