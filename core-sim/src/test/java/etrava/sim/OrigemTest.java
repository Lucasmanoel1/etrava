package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.OriginDef;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** F1-01: várias origens; a partida guarda a sua e o save 9 a leva. */
class OrigemTest {
    @TempDir static Path temp;
    private static ContentDb real;
    private static ContentDb mundo;

    @BeforeAll
    static void montar() throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve("content");
        try (Stream<Path> s = Files.walk(origem)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = copia.resolve(origem.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
        Path extra = Path.of(OrigemTest.class.getResource("/origens_teste").toURI());
        Files.copy(extra.resolve("origem_teste.yaml"), copia.resolve("origins/origem_teste.yaml"));
        real = ContentDb.load(origem);
        mundo = ContentDb.load(copia);
    }

    @Test
    void conteudoLeTodasAsOrigensEOPadraoContinuaPedraMansa() {
        assertEquals(java.util.List.of("pedra_mansa"), java.util.List.copyOf(real.origins().keySet()));
        assertEquals("pedra_mansa", mundo.origin().id());
        assertTrue(mundo.origins().containsKey("origem_teste"));
        assertTrue(mundo.problems().isEmpty(), mundo.problems().toString());
        OriginDef p = real.origin();
        assertEquals("cap1", p.chapter());
        assertEquals("pedra_mansa", p.comarca());
        assertEquals("personagem.aprendiz", p.sprite());
        assertTrue(p.disponivel());
        assertFalse(mundo.origins().get("origem_teste").disponivel());
    }

    @Test
    void partidaPadraoEhPedraMansa() {
        Simulation sim = Simulation.newGame(mundo, 4, null);
        World w = sim.stateWorld();
        assertEquals("pedra_mansa", w.origin);
        assertEquals("cap1", w.playerChapter);
        assertEquals("personagem.aprendiz", w.player.sprite);
        assertEquals("oficina", w.areaId);
    }

    @Test
    void aprendizNaoExisteNaPedraMansaEApareceNaOficinaNasOutras() {
        assertEquals("pedra_mansa", real.npcs().get("aprendiz").standInFor());
        Simulation padrao = Simulation.newGame(mundo, 4, null);
        assertFalse(padrao.stateWorld().npcs.containsKey("aprendiz"));
        padrao.fastForward(Math.round(4 * padrao.view().clock().ticksPerHour()));
        assertFalse(padrao.stateWorld().npcs.containsKey("aprendiz"));

        Simulation outra = Simulation.newGame(mundo, 4, null, Simulation.PACE_NORMAL, "origem_teste");
        assertTrue(outra.stateWorld().npcs.containsKey("aprendiz"));
        outra.fastForward(Math.round((10 - outra.stateWorld().clock.hour()) * outra.view().clock().ticksPerHour()));
        assertEquals(10, outra.stateWorld().clock.hour());
        var aprendiz = outra.stateWorld().npcs.get("aprendiz");
        assertEquals("oficina", aprendiz.areaId);
        assertTrue(aprendiz.present());
    }

    @Test
    void origemDeTesteComecaNoutraAreaENoutroCapitulo(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(mundo, 4, null, Simulation.PACE_NORMAL, "origem_teste");
        World w = sim.stateWorld();
        assertEquals("origem_teste", w.origin);
        assertEquals("estrada", w.areaId);
        assertEquals("cap2", w.playerChapter);
        assertEquals("personagem.teste", w.player.sprite);
        assertTrue(w.flag("origem_de_teste"));
        assertFalse(w.flag("aprendiz_de_avel"));

        sim.fastForward(2 * Math.round(sim.view().clock().ticksPerDay()));
        Path f = dir.resolve("origem.etrava");
        sim.save(f, "2026-01-01");
        Simulation volta = Simulation.load(mundo, f);
        assertEquals("origem_teste", volta.stateWorld().origin);
        assertEquals("personagem.teste", volta.stateWorld().player.sprite);
        assertEquals(sim.stateHash(), volta.stateHash());
    }
}
