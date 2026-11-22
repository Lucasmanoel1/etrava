package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Simulation;
import etrava.sim.content.ArcDef;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** R1-10: no ritmo Explorador, arco pessoal espera o jogador ouvir falar dele; arco de mundo anda. */
class RitmoExploradorTest {
    private static final String PESSOAL = "a1_nalia", MUNDO = "e2_sal";
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation novo(double ritmo) {
        return Simulation.newGame(content, 5, "vila", ritmo);
    }

    private static long dias(Simulation s, int d) {
        return (long) d * s.view().clock().ticksPerDay();
    }

    @Test
    void arcoPessoalEsperaSerOuvidoEArcoDeMundoAnda() {
        assertTrue(content.arcs().get(PESSOAL).pessoal());
        assertEquals(ArcDef.MUNDO, content.arcs().get(MUNDO).kind());
        Simulation sim = novo(Simulation.PACE_EXPLORADOR);
        sim.fastForward(dias(sim, 30));
        assertEquals("antes", sim.view().arcs().get(PESSOAL).stage(), "o arco pessoal esperou");
        assertNull(sim.arcOutcome(PESSOAL));
        assertNotNull(sim.arcOutcome(MUNDO), "o arco de mundo correu como no Normal");
    }

    @Test
    void oPrazoComecaQuandoOJogadorOuveFalar() {
        Simulation sim = novo(Simulation.PACE_EXPLORADOR);
        sim.fastForward(dias(sim, 3));
        assertEquals("antes", sim.view().arcs().get(PESSOAL).stage());
        sim.applyNow(List.of(new Effect.Learn("player", "arvore_voltou", null, "rumor")));
        sim.fastForward(dias(sim, 30));
        assertNotEquals("antes", sim.view().arcs().get(PESSOAL).stage(), "ouvido, o prazo correu");
    }

    @Test
    void oExploradorSobreviveAoSave(@TempDir Path dir) throws Exception {
        Simulation a = novo(Simulation.PACE_EXPLORADOR);
        a.fastForward(dias(a, 5));
        Path arquivo = dir.resolve("r110" + SaveGame.EXTENSION);
        a.save(arquivo, "agora");
        Simulation b = Simulation.load(content, arquivo);
        assertEquals(a.stateHash(), b.stateHash());
        a.fastForward(dias(a, 25));
        b.fastForward(dias(b, 25));
        assertEquals(a.stateHash(), b.stateHash());
        assertEquals("antes", b.view().arcs().get(PESSOAL).stage(), "carregado, continua esperando");
    }

    @Test
    void ritmoNormalNaoMudou() {
        Simulation sim = novo(Simulation.PACE_NORMAL);
        sim.fastForward(dias(sim, 30));
        assertNotNull(sim.arcOutcome(PESSOAL));
    }
}
