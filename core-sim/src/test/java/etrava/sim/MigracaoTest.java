package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rng.Fluxos;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** P2-02: o save do esquema 6 migra para o 7 e segue determinístico. */
class MigracaoTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static JsonNode entrada(Path save, String nome) throws Exception {
        try (ZipFile z = new ZipFile(save.toFile()); InputStream in = z.getInputStream(z.getEntry(nome))) {
            return new ObjectMapper().readTree(in);
        }
    }

    @Test
    void esquema6MigraAvancaSalvaECarregaComOMesmoHash(@TempDir Path dir) throws Exception {
        Path antigo = Path.of("src/test/resources/saves/esquema6_dia12.json");
        assertEquals(6, entrada(antigo, "meta.json").path("schemaVersion").asInt());
        assertTrue(entrada(antigo, "state.json").path("meta").has("rngState"));

        Simulation sim = Simulation.load(content, antigo);
        long dia = Math.round(sim.view().clock().ticksPerDay());
        sim.fastForward(3 * dia);

        Path novo = dir.resolve("migrado.etrava");
        sim.save(novo, "2026-01-01");
        assertEquals(7, entrada(novo, "meta.json").path("schemaVersion").asInt());
        JsonNode meta = entrada(novo, "state.json").path("meta");
        assertTrue(meta.path("rngStreams").has(Fluxos.LEGADO), "save migrado leva o fluxo legado");
        assertFalse(meta.has("rngState"));

        Simulation volta = Simulation.load(content, novo);
        assertEquals(sim.stateHash(), volta.stateHash());

        // o modo legado continua ligado: os dois seguem iguais depois de mais dias
        sim.fastForward(2 * dia);
        volta.fastForward(2 * dia);
        assertEquals(sim.stateHash(), volta.stateHash());
    }

    @Test
    void partidaNovaNaoTemFluxoLegado(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(content, 4, null);
        sim.fastForward(2 * Math.round(sim.view().clock().ticksPerDay()));
        Path f = dir.resolve("novo.etrava");
        sim.save(f, "2026-01-01");
        JsonNode streams = entrada(f, "state.json").path("meta").path("rngStreams");
        assertTrue(streams.size() > 0);
        assertFalse(streams.has(Fluxos.LEGADO));
    }
}
