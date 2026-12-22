package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import etrava.sim.api.Command;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.MerchantDef;
import etrava.sim.content.RegionDef;
import etrava.sim.validation.ContentValidator;
import etrava.sim.world.MerchantState;
import etrava.sim.world.TradeSession;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** F1-03: duas moedas (cobre e ficha), preço na moeda do lugar, migração do int do save e câmbio. */
class MoedaTest {
    private ContentDb content;

    @BeforeEach
    void carregar() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static void passo(Simulation sim, Command c) {
        sim.submit(c);
        sim.step();
    }

    /** O lugar do jogador passa a ficar numa região de fichas (o conteúdo desta cópia, só neste teste). */
    private void regiaoDeFichas() {
        RegionDef r = content.regions().get("ferrugem_interior");
        content.regions().put(r.id(), new RegionDef(r.id(), r.name(), r.civilization(), r.art(), r.map(), "ficha"));
    }

    private MerchantDef cambista(Simulation sim, int taxa) {
        MerchantDef base = content.merchants().get("taverna");
        MerchantDef m = new MerchantDef("cambista_teste", base.npc(), 0, List.of(), List.of(), 3, null, null,
                new MerchantDef.Exchange("cobre", "ficha", taxa), null);
        content.merchants().put(m.id(), m);
        sim.stateWorld().merchants.put(m.id(), new MerchantState());
        sim.stateWorld().trade = new TradeSession(m.id(), false);
        return m;
    }

    @Test
    void conteudoTemAsDuasMoedasEAsRegioesValidas() {
        assertEquals("moeda", content.currencies().get("cobre").displayName());
        assertEquals("fichas", content.currencies().get("ficha").displayPlural());
        assertEquals("cobre", content.regions().get("ferrugem_interior").moedaOuPadrao());
        assertTrue(ContentValidator.validate(content).isEmpty(), ContentValidator.validate(content).toString());
    }

    @Test
    void precoSaiNaMoedaDoLugar() {
        Simulation sim = Simulation.newGame(content, 1, null);
        assertEquals("cobre", sim.view().moedaLocal());
        assertEquals(Map.of("cobre", 8), sim.view().moedas());
        sim.stateWorld().trade = new TradeSession("taverna", false);
        int preco = sim.economy().buyPrice(content.merchants().get("taverna"), content.items().get("pao"));
        passo(sim, new Command.Buy("pao"));
        assertEquals(8 - preco, sim.view().money(), "em Pedra-Mansa o pão sai do cobre, como sempre");

        regiaoDeFichas();
        assertEquals("ficha", sim.view().moedaLocal());
        assertEquals(0, sim.view().money(), "o cobre não vale na região de fichas");
        int antes = sim.stateWorld().dinheiro("cobre");
        passo(sim, new Command.Buy("pao"));
        assertEquals(antes, sim.stateWorld().dinheiro("cobre"), "sem ficha e sem cambista, o cobre não compra nada");
        sim.stateWorld().moedas.put("ficha", 20);
        passo(sim, new Command.Buy("pao"));
        assertEquals(20 - preco, sim.view().money());
        assertEquals(antes, sim.stateWorld().dinheiro("cobre"), "o cobre fica intacto");
    }

    @Test
    void saveAntigoComIntMigraParaCobre() throws Exception {
        Path antigo = Path.of("src/test/resources/saves/esquema8_dia15.json");
        int dinheiro;
        try (ZipFile z = new ZipFile(antigo.toFile()); InputStream in = z.getInputStream(z.getEntry("state.json"))) {
            JsonNode life = new ObjectMapper().readTree(in).path("life");
            assertTrue(life.has("money") && !life.has("moedas"));
            dinheiro = life.path("money").asInt();
        }
        Simulation sim = Simulation.load(content, antigo);
        assertEquals(Map.of("cobre", dinheiro), sim.view().moedas());
    }

    @Test
    void saveNovoGuardaAsDuasMoedas(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(content, 2, null);
        sim.stateWorld().moedas.put("ficha", 7);
        Path f = dir.resolve("m.etrava");
        sim.save(f, "agora");
        Simulation volta = Simulation.load(content, f);
        assertEquals(Map.of("cobre", 8, "ficha", 7), volta.view().moedas());
        assertEquals(sim.stateHash(), volta.stateHash());
    }

    @Test
    void cambioSemComercioEComComercio() {
        Simulation sim = Simulation.newGame(content, 3, null);
        MerchantDef m = cambista(sim, 3);
        sim.stateWorld().moedas.put("cobre", 30);
        sim.stateWorld().skills.put("comercio", 0.0);
        assertEquals(10, sim.economy().cambio(m, "cobre", 30), "30 cobre / taxa 3 = 10 fichas");
        passo(sim, new Command.Cambiar("cobre", 30));
        assertEquals(0, sim.stateWorld().dinheiro("cobre"));
        assertEquals(10, sim.stateWorld().dinheiro("ficha"));

        sim.stateWorld().skills.put("comercio", 100.0);
        assertEquals(11, sim.economy().cambio(m, "cobre", 30), "Comércio no máximo: 10 % melhor");
        sim.stateWorld().moedas.put("cobre", 30);
        sim.stateWorld().moedas.put("ficha", 0);
        passo(sim, new Command.Cambiar("cobre", 30));
        assertEquals(11, sim.stateWorld().dinheiro("ficha"));
        assertTrue(sim.economy().cambio(m, "ficha", 1) < 3, "a volta não dá lucro");
    }

    @Test
    void semCambistaOuSemSaldoNaoTrocaNada() {
        Simulation sim = Simulation.newGame(content, 4, null);
        sim.stateWorld().trade = new TradeSession("taverna", false);
        passo(sim, new Command.Cambiar("cobre", 6));
        assertEquals(Map.of("cobre", 8), sim.view().moedas(), "a taverna não troca moeda");
        cambista(sim, 3);
        passo(sim, new Command.Cambiar("cobre", 99));
        assertFalse(sim.view().moedas().containsKey("ficha"));
        assertEquals(8, sim.view().money());
    }
}
