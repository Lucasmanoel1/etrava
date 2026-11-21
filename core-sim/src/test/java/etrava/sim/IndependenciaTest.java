package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Simulation;
import etrava.sim.api.WorldView;
import etrava.sim.content.ArcDef;
import etrava.sim.content.ContentDb;
import etrava.sim.world.ChronicleEntry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** P2-03: um arco que sorteia muito não pode mexer no destino dos outros (fluxos separados por arco). */
class IndependenciaTest {
    private static final String RUIDO = "zz_ruido";

    @TempDir static Path temp;
    private static ContentDb limpo;
    private static ContentDb ruidoso;

    @BeforeAll
    static void montar() throws Exception {
        Path real = Path.of(System.getProperty("etrava.content", "../content"));
        Path alternativo = temp.resolve("content");
        try (Stream<Path> s = Files.walk(real)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = alternativo.resolve(real.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
        Path extra = Path.of(IndependenciaTest.class.getResource("/arco_ruidoso").toURI());
        Files.copy(extra.resolve("arcs/zz_ruido.yaml"), alternativo.resolve("arcs/zz_ruido.yaml"));
        limpo = ContentDb.load(real);
        ruidoso = ContentDb.load(alternativo);
    }

    /** Estágios com o tick de cada, mais o desfecho, por arco; nada do arco de ruído. */
    private static Map<String, String> destinos(Simulation sim, ContentDb content) {
        Map<String, String> r = new LinkedHashMap<>();
        WorldView v = sim.view();
        for (ArcDef def : content.arcs().values()) {
            if (def.id().equals(RUIDO)) continue;
            List<String> passos = new ArrayList<>();
            for (ChronicleEntry c : v.chronicle())
                if (c.type().equals("arco") && c.ref().startsWith(def.id() + ":")) passos.add(c.ref() + "@" + c.tick());
            r.put(def.id(), passos + " => " + sim.arcOutcome(def.id()));
        }
        return r;
    }

    @Test
    void arcoRuidosoNaoMudaOsOutrosArcos() {
        assertNotNull(ruidoso.arcs().get(RUIDO), "o arco de ruído não carregou");
        assertEquals(limpo.arcs().size() + 1, ruidoso.arcs().size());
        for (long semente = 1; semente <= 20; semente++) {
            Simulation a = Simulation.newGame(limpo, semente, null, Simulation.PACE_NORMAL);
            Simulation b = Simulation.newGame(ruidoso, semente, null, Simulation.PACE_NORMAL);
            long dias = 30L * a.view().clock().ticksPerDay();
            a.fastForward(dias);
            b.fastForward(dias);

            long entradas = b.view().chronicle().stream()
                    .filter(c -> c.type().equals("arco") && c.ref().equals(RUIDO + ":gira")).count();
            // cada entrada no estágio sorteia a folga do prazo e, no vencimento, o destino: >= 100 sorteios
            assertTrue(entradas >= 100, "semente " + semente + ": o ruído só entrou " + entradas + " vezes");
            System.out.println("semente " + semente + ": zz_ruido entrou " + entradas + " vezes no estágio");

            assertEquals(destinos(a, limpo), destinos(b, ruidoso), "semente " + semente);
        }
    }
}
