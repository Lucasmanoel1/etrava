package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.story.Story;
import etrava.sim.world.Lugares;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R1-03 (ET-02): lugar conhecido. Um lugar é conhecido se é {@code start}, se o jogador sabe um
 * fato de {@code known} ou se já entrou numa área dele. {@code PlaceKnown} e {@code PlaceDiscovered}
 * saem uma vez por lugar. Conteúdo: cópia do {@code content/} real mais {@code mundo_teste/}
 * (lugar {@code remoto}, revelado por {@code remoto_existe}, com a área {@code remoto_casa}).
 */
class LugarConhecidoTest {
    private static final String REMOTO = "remoto", FATO = "remoto_existe", AREA_REMOTA = "remoto_casa";

    @TempDir static Path temp;
    private static ContentDb real;
    private static ContentDb mundo;

    @BeforeAll
    static void montar() throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve("content");
        copiar(origem, copia);
        Path extra = Path.of(LugarConhecidoTest.class.getResource("/mundo_teste").toURI());
        Files.createDirectories(copia.resolve("world/locations"));
        Files.createDirectories(copia.resolve("facts"));
        Files.copy(extra.resolve("world/locations/remoto.yaml"), copia.resolve("world/locations/remoto.yaml"));
        Files.copy(extra.resolve("facts/remoto.yaml"), copia.resolve("facts/remoto.yaml"));
        Files.writeString(copia.resolve("areas/areas.yaml"), Files.readString(extra.resolve("areas/remoto_area.yaml")),
                StandardOpenOption.APPEND);
        real = ContentDb.load(origem);
        mundo = ContentDb.load(copia);
    }

    private static void copiar(Path de, Path para) throws Exception {
        try (Stream<Path> s = Files.walk(de)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = para.resolve(de.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
    }

    private static Simulation novo() { return Simulation.newGame(mundo, 7, null); }

    private static <T extends SimEvent> List<T> doTipo(List<SimEvent> eventos, Class<T> tipo) {
        List<T> r = new ArrayList<>();
        for (SimEvent e : eventos) if (tipo.isInstance(e)) r.add(tipo.cast(e));
        return r;
    }

    /** A condição como o conteúdo a veria, sobre o estado da simulação. */
    private static boolean vale(Simulation sim, Condition c) {
        return new Story(sim.content(), sim.stateWorld(), (tick, interrompe, efeitos) -> {}).test(c, null);
    }

    @Test
    void conteudoDeTesteCarregaSemProblemasNovos() {
        assertEquals(real.problems(), mundo.problems());
        assertNotNull(mundo.locations().get(REMOTO));
        assertNotNull(mundo.area(AREA_REMOTA));
        assertEquals(REMOTO, mundo.areaEntry(AREA_REMOTA).location());
    }

    @Test
    void desconhecidoNoComecoConhecidoDepoisDeSaberOFato() {
        Simulation sim = novo();
        sim.stepPaused();
        assertEquals(Set.of("pedra_mansa", "posto_encruzilhada"), sim.view().knownLocations());
        assertFalse(sim.view().knownLocations().contains(REMOTO));
        assertFalse(vale(sim, new Condition.KnowsPlace(REMOTO)));
        assertTrue(vale(sim, new Condition.KnowsPlace("posto_encruzilhada")), "start é conhecido");
        assertFalse(vale(sim, new Condition.KnowsPlace("nao_existe")));

        sim.applyNow(List.of(new Effect.Learn("player", FATO, null, "heard")));
        List<SimEvent> eventos = sim.stepPaused();
        assertEquals(List.of(new SimEvent.PlaceKnown(REMOTO, FATO)), doTipo(eventos, SimEvent.PlaceKnown.class));
        assertEquals(1, doTipo(eventos, SimEvent.FactLearned.class).size());
        assertTrue(sim.view().knownLocations().contains(REMOTO));
        assertTrue(vale(sim, new Condition.KnowsPlace(REMOTO)));
        assertFalse(sim.view().flag(Lugares.VISITADO + REMOTO), "saber não é ter ido");
    }

    @Test
    void placeKnownSaiUmaVezSo() {
        Simulation sim = novo();
        sim.stepPaused();
        sim.applyNow(List.of(new Effect.Learn("player", FATO, null, "heard")));
        assertEquals(1, doTipo(sim.stepPaused(), SimEvent.PlaceKnown.class).size());
        // outra versão do mesmo fato é novidade no caderno, mas o lugar já estava no mapa
        sim.applyNow(List.of(new Effect.Learn("player", FATO, "outra", "heard")));
        List<SimEvent> eventos = sim.stepPaused();
        assertEquals(1, doTipo(eventos, SimEvent.FactLearned.class).size());
        assertTrue(doTipo(eventos, SimEvent.PlaceKnown.class).isEmpty());
        // um NPC saber não revela nada ao jogador
        Simulation outra = novo();
        outra.stepPaused();
        String npc = mundo.npcs().keySet().iterator().next();
        outra.applyNow(List.of(new Effect.Learn(npc, FATO, null, "heard")));
        assertTrue(doTipo(outra.stepPaused(), SimEvent.PlaceKnown.class).isEmpty());
        assertFalse(outra.view().knownLocations().contains(REMOTO));
    }

    @Test
    void placeDiscoveredUmaVezPorLugarEVisitarRevela() {
        Simulation sim = novo();
        List<SimEvent> inicio = sim.stepPaused();
        String areaInicial = sim.view().areaId();
        String lugarInicial = mundo.areaEntry(areaInicial).location();
        assertEquals(List.of(new SimEvent.PlaceDiscovered(lugarInicial, areaInicial)),
                doTipo(inicio, SimEvent.PlaceDiscovered.class));
        assertTrue(sim.view().flag(Lugares.VISITADO + lugarInicial));

        // outra área do mesmo lugar: nada de novo
        String vizinha = null;
        for (ContentDb.AreaEntry e : mundo.areaEntries().values()) {
            if (!e.id().equals(areaInicial) && lugarInicial.equals(e.location())) { vizinha = e.id(); break; }
        }
        assertNotNull(vizinha);
        sim.submit(new Command.EnterArea(vizinha, null));
        assertTrue(doTipo(sim.step(), SimEvent.PlaceDiscovered.class).isEmpty());

        // um lugar desconhecido: entrar o revela (sem PlaceKnown, que é de fato)
        assertFalse(sim.view().knownLocations().contains(REMOTO));
        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        List<SimEvent> chegada = sim.step();
        assertEquals(List.of(new SimEvent.PlaceDiscovered(REMOTO, AREA_REMOTA)),
                doTipo(chegada, SimEvent.PlaceDiscovered.class));
        assertTrue(doTipo(chegada, SimEvent.PlaceKnown.class).isEmpty());
        assertTrue(sim.view().knownLocations().contains(REMOTO));
        assertTrue(vale(sim, new Condition.KnowsPlace(REMOTO)));

        // sair e voltar: uma vez só
        sim.submit(new Command.EnterArea(areaInicial, null));
        assertTrue(doTipo(sim.step(), SimEvent.PlaceDiscovered.class).isEmpty());
        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        assertTrue(doTipo(sim.step(), SimEvent.PlaceDiscovered.class).isEmpty());

        // e saber o fato depois de ter ido não anuncia o lugar de novo
        sim.applyNow(List.of(new Effect.Learn("player", FATO, null, "heard")));
        assertTrue(doTipo(sim.stepPaused(), SimEvent.PlaceKnown.class).isEmpty());
    }

    @Test
    void condicaoLocationPorIdEPorComarca() {
        Simulation sim = novo();
        sim.stepPaused();
        String lugar = mundo.areaEntry(sim.view().areaId()).location();
        String comarca = mundo.locations().get(lugar).comarca();
        assertTrue(vale(sim, new Condition.Location(lugar, null)));
        assertTrue(vale(sim, new Condition.Location(null, comarca)));
        assertFalse(vale(sim, new Condition.Location(REMOTO, null)));
        assertFalse(vale(sim, new Condition.Location(null, "remota")));

        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        sim.step();
        assertTrue(vale(sim, new Condition.Location(REMOTO, null)));
        assertTrue(vale(sim, new Condition.Location(null, "remota")));
        assertFalse(vale(sim, new Condition.Location(lugar, null)));
        assertFalse(vale(sim, new Condition.Location(null, comarca)));

        // a estrada é do Posto, na mesma comarca de Pedra-Mansa
        sim.submit(new Command.EnterArea("estrada", null));
        sim.step();
        assertTrue(vale(sim, new Condition.Location("posto_encruzilhada", null)));
        assertTrue(vale(sim, new Condition.Location(null, "pedra_mansa")));
        assertFalse(vale(sim, new Condition.Location("pedra_mansa", null)));
    }

    /**
     * Save antigo já migrado: as flags {@code visitou.local.*} entram pela migração 7→8 (trecho em
     * content/_entrada/R1-03_migracao.txt, ligado aqui à mão). Carregar e andar pelos lugares já
     * visitados não pode anunciar nenhum deles de novo.
     */
    @Test
    void saveAntigoComAFlagNovaNaoRedescobre() throws Exception {
        World w = SaveGame.read(Path.of("src/test/resources/saves/esquema7_dia15.json")).world();
        assertTrue(w.flag("visitou.lugar.Pedra-Mansa"));
        assertTrue(w.flag("visitou.lugar.Posto da Encruzilhada"));
        w.flags.put(Lugares.VISITADO + "pedra_mansa", true);
        w.flags.put(Lugares.VISITADO + "posto_encruzilhada", true);

        Simulation sim = Simulation.fromWorld(mundo, w);
        assertTrue(doTipo(sim.stepPaused(), SimEvent.PlaceDiscovered.class).isEmpty());
        for (String area : List.of("estrada", "vila", "oficina", "estrada")) {
            if (area.equals(sim.view().areaId())) continue;
            sim.submit(new Command.EnterArea(area, null));
            assertTrue(doTipo(sim.step(), SimEvent.PlaceDiscovered.class).isEmpty(), area);
        }
        // um lugar que o save nunca viu continua sendo descoberto
        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        assertEquals(1, doTipo(sim.step(), SimEvent.PlaceDiscovered.class).size());
    }
}
