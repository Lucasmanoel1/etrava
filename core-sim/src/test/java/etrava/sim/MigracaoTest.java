package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rng.Fluxos;
import etrava.sim.save.SaveGame;
import etrava.sim.world.Lugares;
import etrava.sim.world.World;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** P2-02: o save do esquema 6 migra para o 7 e segue determinístico. R1-01: 6 e 7 migram para o 8. */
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
        assertEquals(SaveGame.SCHEMA_VERSION, entrada(novo, "meta.json").path("schemaVersion").asInt());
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

    /** R1-01 (ET-06): os saves de exemplo dos esquemas 6 e 7 carregam no 8, avançam, salvam e voltam iguais. */
    @ParameterizedTest
    @ValueSource(strings = {"esquema6_dia12", "esquema6_dia31_epilogo", "esquema7_dia3", "esquema7_dia15",
            "esquema7_dia31_epilogo"})
    void savesAntigosCarregamNoEsquema8(String nome, @TempDir Path dir) throws Exception {
        Path antigo = Path.of("src/test/resources/saves/" + nome + ".json");
        int versao = entrada(antigo, "meta.json").path("schemaVersion").asInt();
        assertTrue(versao < SaveGame.SCHEMA_VERSION);
        JsonNode estadoAntigo = entrada(antigo, "state.json");
        List<String> epilogoAntigo = new ArrayList<>();
        estadoAntigo.path("epilogue").forEach(n -> epilogoAntigo.add(n.asText()));
        boolean encerrado = estadoAntigo.path("flags").path(Simulation.CHAPTER_ENDED).asBoolean();

        Simulation sim = Simulation.load(content, antigo);
        World w = sim.stateWorld();
        if (nome.endsWith("_epilogo")) {
            assertFalse(epilogoAntigo.isEmpty(), "o save de exemplo do dia 31 traz o epílogo");
            assertTrue(encerrado);
            assertEquals(epilogoAntigo, w.epilogues.get(World.CAPITULO_INICIAL));
            assertEquals(epilogoAntigo, sim.view().epilogue(), "o epílogo antigo continua visível");
            assertEquals("cap2", w.chapter);
            assertTrue(sim.view().flag(Simulation.CHAPTER_ENDED), "a flag continua existindo");
        } else {
            assertTrue(w.epilogues.isEmpty());
            assertEquals(World.CAPITULO_INICIAL, w.chapter);
        }
        assertEquals(World.CAPITULO_INICIAL, w.playerChapter);
        assertNull(w.journey);
        assertTrue(w.npcScheduleSet.isEmpty());
        assertTrue(w.pendingLetters.isEmpty());

        long dia = Math.round(sim.view().clock().ticksPerDay());
        sim.fastForward(3 * dia);
        Path novo = dir.resolve(nome + ".etrava");
        sim.save(novo, "2026-01-01");
        assertEquals(SaveGame.SCHEMA_VERSION, entrada(novo, "meta.json").path("schemaVersion").asInt());
        JsonNode estado = entrada(novo, "state.json");
        assertFalse(estado.has("epilogue"), "o 8 não grava mais o epílogo único");

        Simulation volta = Simulation.load(content, novo);
        assertEquals(sim.stateHash(), volta.stateHash());
        assertEquals(sim.view().epilogue(), volta.view().epilogue());
        assertEquals(w.chapter, volta.stateWorld().chapter);
    }

    /** F1-01: os saves de exemplo do esquema 8 migram para o 9 (origem = pedra_mansa), avançam 2 dias, salvam e voltam iguais. */
    @ParameterizedTest
    @ValueSource(strings = {"esquema8_dia3", "esquema8_dia15", "esquema8_dia25_fora"})
    void savesDoEsquema8CarregamNoEsquema9(String nome, @TempDir Path dir) throws Exception {
        Path antigo = Path.of("src/test/resources/saves/" + nome + ".json");
        assertEquals(8, entrada(antigo, "meta.json").path("schemaVersion").asInt());
        Simulation sim = Simulation.load(content, antigo);
        assertEquals("pedra_mansa", sim.stateWorld().origin);
        sim.fastForward(2 * Math.round(sim.view().clock().ticksPerDay()));
        Path novo = dir.resolve(nome + ".etrava");
        sim.save(novo, "2026-01-01");
        assertEquals(SaveGame.SCHEMA_VERSION, entrada(novo, "meta.json").path("schemaVersion").asInt());
        assertEquals("pedra_mansa", entrada(novo, "state.json").path("origin").asText());
        Simulation volta = Simulation.load(content, novo);
        assertEquals(sim.stateHash(), volta.stateHash());
        assertEquals("pedra_mansa", volta.stateWorld().origin);
    }

    @Test
    void camposNovosDoEsquema8IdaEVolta(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(content, 4, null);
        sim.fastForward(Math.round(sim.view().clock().ticksPerDay()));
        World w = sim.stateWorld();
        w.chapter = "cap2";
        w.playerChapter = "cap2";
        w.epilogues.put("cap1", new ArrayList<>(List.of("linha um", "linha dois")));
        java.util.Map<String, String> carta = new java.util.LinkedHashMap<>();
        carta.put("letterId", "carta_cap1");
        carta.put("capId", "cap1");
        carta.put("fromNpc", null);
        w.pendingLetters.add(carta);
        w.journey = new etrava.sim.world.Journey("rota_teste", 1, 2.5, "a_pe");
        w.npcScheduleSet.put("taberneira", "inverno");
        assertEquals(List.of("linha um", "linha dois"), sim.view().epilogue(), "epilogue é vista de epilogues.cap1");

        Path f = dir.resolve("oito.etrava");
        sim.save(f, "2026-01-01");
        Simulation volta = Simulation.load(content, f);
        World v = volta.stateWorld();
        assertEquals(sim.stateHash(), volta.stateHash());
        assertEquals("cap2", v.chapter);
        assertEquals("cap2", v.playerChapter);
        assertEquals(w.epilogues, v.epilogues);
        assertEquals(w.pendingLetters, v.pendingLetters);
        assertEquals(w.journey, v.journey);
        assertEquals(w.npcScheduleSet, v.npcScheduleSet);
    }

    @Test
    void esquema8SemOsCamposNovosLeComPadrao() throws Exception {
        Simulation sim = Simulation.newGame(content, 4, null);
        com.fasterxml.jackson.databind.node.ObjectNode estado = SaveGame.toJson(sim.stateWorld());
        for (String campo : List.of("journey", "npcScheduleSet", "chapter", "playerChapter", "epilogues",
                "pendingLetters")) {
            assertTrue(estado.has(campo), campo);
            estado.remove(campo);
        }
        World w = SaveGame.fromJson(estado);
        assertNull(w.journey);
        assertTrue(w.npcScheduleSet.isEmpty());
        assertEquals(World.CAPITULO_INICIAL, w.chapter);
        assertEquals(World.CAPITULO_INICIAL, w.playerChapter);
        assertTrue(w.epilogues.isEmpty());
        assertTrue(w.epilogue.isEmpty());
        assertTrue(w.pendingLetters.isEmpty());
    }

    /** R1-03: as flags visitou.lugar.<NomeTexto> do 7 viram visitou.local.<locId>; nada é redescoberto. */
    @ParameterizedTest
    @ValueSource(strings = {"esquema6_dia12", "esquema7_dia3", "esquema7_dia15", "esquema7_dia31_epilogo"})
    void flagsDeLugarVisitadoViramIdDoLugar(String nome) throws Exception {
        Path antigo = Path.of("src/test/resources/saves/" + nome + ".json");
        JsonNode flagsAntigas = entrada(antigo, "state.json").path("flags");
        assertTrue(flagsAntigas.path("visitou.lugar.Pedra-Mansa").asBoolean(), "o save de exemplo visitou Pedra-Mansa");
        assertTrue(flagsAntigas.path("visitou.lugar.Posto da Encruzilhada").asBoolean());

        World w = SaveGame.read(antigo).world();
        assertTrue(w.flag(Lugares.VISITADO + "pedra_mansa"));
        assertTrue(w.flag(Lugares.VISITADO + "posto_encruzilhada"));
        assertFalse(w.flags.keySet().stream().anyMatch(f -> f.startsWith("visitou.lugar.")),
                "nenhuma flag de lugar por texto sobra: " + w.flags.keySet());
        assertTrue(w.flag("visitou.vila"), "as flags por área ficam como estão");

        // carregar e andar pelos lugares já visitados não anuncia nenhum deles de novo
        Simulation sim = Simulation.fromWorld(content, w);
        assertTrue(sim.stepPaused().stream().noneMatch(e -> e instanceof SimEvent.PlaceDiscovered));
        for (String area : List.of("estrada", "vila", "estrada")) {
            if (area.equals(sim.view().areaId())) continue;
            sim.submit(new Command.EnterArea(area, null));
            assertTrue(sim.step().stream().noneMatch(e -> e instanceof SimEvent.PlaceDiscovered), area);
        }
        assertTrue(sim.view().knownLocations().containsAll(List.of("pedra_mansa", "posto_encruzilhada")));
    }

    /** S1-02: os saves de exemplo do esquema 9 migram para o 10, avançam 2 dias, salvam e voltam iguais; aflição entra no hash. */
    @ParameterizedTest
    @ValueSource(strings = {"esquema9_dia3", "esquema9_dia15", "esquema9_fornal_dia15"})
    void savesDoEsquema9CarregamNoEsquema10(String nome, @TempDir Path dir) throws Exception {
        Path antigo = Path.of("src/test/resources/saves/" + nome + ".json");
        assertEquals(9, entrada(antigo, "meta.json").path("schemaVersion").asInt());
        Simulation sim = Simulation.load(content, antigo);
        assertTrue(sim.stateWorld().afflictions.isEmpty());
        assertTrue(sim.stateWorld().practices.isEmpty());
        // D-258: quem estava na Fornal antiga foi reposto num ponto do mapa novo, não dentro de um prédio
        for (var npc : sim.stateWorld().npcs.values()) {
            if (!npc.present() || npc.areaId == null || !npc.areaId.matches("fornal_(fundo|meio)")) continue;
            assertTrue(content.area(npc.areaId).spots().values().stream()
                    .anyMatch(p -> Math.hypot(p.x() - npc.x, p.y() - npc.y) < 3), npc.id + " fora dos pontos");
        }
        sim.fastForward(2 * Math.round(sim.view().clock().ticksPerDay()));
        Path novo = dir.resolve(nome + ".etrava");
        sim.save(novo, "2026-01-01");
        assertEquals(SaveGame.SCHEMA_VERSION, entrada(novo, "meta.json").path("schemaVersion").asInt());
        Simulation volta = Simulation.load(content, novo);
        assertEquals(sim.stateHash(), volta.stateHash());

        String antes = sim.stateHash();
        sim.stateWorld().afflictions.computeIfAbsent("belmiro", k -> new java.util.TreeMap<>()).put("insonia", 4.0);
        sim.stateWorld().practices.add("fechar_corte");
        assertNotEquals(antes, sim.stateHash());
        Path com = dir.resolve(nome + "_com.etrava");
        sim.save(com, "2026-01-01");
        Simulation volta2 = Simulation.load(content, com);
        assertEquals(sim.stateHash(), volta2.stateHash());
        assertEquals(4.0, volta2.stateWorld().afflictions.get("belmiro").get("insonia"));
        assertTrue(volta2.stateWorld().practices.contains("fechar_corte"));
    }
}
