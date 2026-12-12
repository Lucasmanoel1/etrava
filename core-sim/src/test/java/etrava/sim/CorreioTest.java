package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.story.Story;
import etrava.sim.world.KnowledgeEntry;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * F1-06: o correio entre regiões. Um fato {@code spread: wide} aprendido na região de origem chega ao portador
 * do destino dentro do atraso {@code [3, 6]} dias, nunca antes; sem portador presente, espera; e salvar no meio
 * do trânsito não muda nada.
 */
class CorreioTest {
    private static final String FATO = "zz_noticia_larga", LOCAL = "zz_noticia_local";
    private static final String FONTE = "zz_fonte_c", PORTADOR = "zz_portador_c";
    private static final int MIN = 3, MAX = 6;

    @TempDir static Path temp;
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
        // F6-06: o conteúdo real já tem correio (interior <-> Caldris); o teste isola as regiões de teste
        Files.delete(copia.resolve("world/news.yaml"));
        Path extra = Path.of(CorreioTest.class.getResource("/correio").toURI());
        for (String f : List.of("world/regions/correio.yaml", "world/locations/correio.yaml", "world/news/correio.yaml",
                "facts/correio.yaml")) {
            Files.createDirectories(copia.resolve(f).getParent());
            Files.copy(extra.resolve(f), copia.resolve(f));
        }
        escreverNpc(copia, FONTE, "lugar_origem_c");
        escreverNpc(copia, PORTADOR, "lugar_destino_c");
        mundo = ContentDb.load(copia);
    }

    private static void escreverNpc(Path copia, String id, String lugar) throws Exception {
        Files.writeString(copia.resolve("npcs/" + id + ".yaml"), """
                id: %s
                name: Gente de teste
                layer: C
                sprite: personagem.viajante
                faction: zz_faccao_c
                scheduleStart: %s
                schedule:
                  - {from: "00:00", to: "23:59", do: dormir, at: vila/praca}
                schedules:
                  %s:
                    - {from: "00:00", to: "23:59", do: dormir, at: vila/praca}
                """.formatted(id, lugar, lugar));
    }

    private static Simulation novo(long semente) {
        Simulation sim = Simulation.newGame(mundo, semente, null, Simulation.PACE_NORMAL);
        Story story = new Story(sim.content(), sim.stateWorld(), (tick, interrompe, efeitos) -> {});
        assertTrue(story.learn(FONTE, FATO, "base", "witnessed", "viu", null));
        return sim;
    }

    private static void umDia(Simulation sim) {
        sim.fastForward(sim.stateWorld().clock.ticksPerDay());
    }

    private static boolean sabe(World w, String fato) {
        return w.npcKnowledge(PORTADOR).containsKey(fato);
    }

    @Test
    void conteudoDeTesteSemProblemas() {
        assertTrue(mundo.problems().isEmpty(), mundo.problems().toString());
        assertEquals(1, mundo.news().size());
    }

    @Test
    void chegaDentroDoAtrasoENuncaAntes() {
        for (long semente = 1; semente <= 8; semente++) {
            Simulation sim = novo(semente);
            World w = sim.stateWorld();
            int aprendeu = w.clock.day();
            int chegou = -1;
            for (int i = 0; i < 12; i++) {
                umDia(sim);
                int atraso = w.clock.day() - aprendeu;
                if (atraso < MIN) assertFalse(sabe(w, FATO), "semente " + semente + ": antes do prazo, atraso " + atraso);
                if (chegou < 0 && sabe(w, FATO)) chegou = atraso;
            }
            assertTrue(chegou >= MIN && chegou <= MAX, "semente " + semente + ": chegou com atraso " + chegou);
            KnowledgeEntry k = w.npcKnowledge(PORTADOR).get(FATO);
            assertEquals("torta", k.version(), "o portador recebe a versão da facção dele");
            assertTrue(k.source().startsWith("correio:"), k.source());
            assertFalse(sabe(w, LOCAL), "fato local não viaja");
            assertEquals(1, w.correio.size(), "uma carta por par de regiões");
        }
    }

    @Test
    void esperaSemPortadorPresente() {
        Simulation sim = novo(3);
        World w = sim.stateWorld();
        Story story = new Story(sim.content(), w, (tick, interrompe, efeitos) -> {});
        story.apply(new Effect.NpcStatus(PORTADOR, "away"), null, "teste", new ArrayList<>());
        for (int i = 0; i < MAX + 4; i++) umDia(sim);
        assertFalse(sabe(w, FATO), "sem portador presente a notícia espera");
        assertEquals("transito", w.correio.get(0).get("estado"));
        story.apply(new Effect.NpcStatus(PORTADOR, "present"), null, "teste", new ArrayList<>());
        umDia(sim);
        assertTrue(sabe(w, FATO), "o portador voltou: a notícia chega no dia seguinte");
        assertEquals("entregue", w.correio.get(0).get("estado"));
    }

    @Test
    void salvarNoMeioDoTransitoDaMesmoHashEMesmaChegada() throws Exception {
        Simulation a = novo(5);
        World wa = a.stateWorld();
        umDia(a);
        umDia(a); // despachada e ainda em trânsito (prazo mínimo de 3 dias)
        assertEquals(1, wa.correio.size());
        assertEquals("transito", wa.correio.get(0).get("estado"));
        Path arq = temp.resolve("meio.etrava");
        a.save(arq, "2026-11-26T00:00:00Z");
        Simulation b = Simulation.load(mundo, arq);
        assertEquals(a.stateHash(), b.stateHash(), "o save no meio do trânsito volta igual");
        int diaA = -1, diaB = -1;
        for (int i = 0; i < 10; i++) {
            umDia(a);
            umDia(b);
            if (diaA < 0 && sabe(wa, FATO)) diaA = wa.clock.day();
            if (diaB < 0 && sabe(b.stateWorld(), FATO)) diaB = b.stateWorld().clock.day();
        }
        assertNotNull(wa.correio.get(0));
        assertTrue(diaA > 0, "chegou");
        assertEquals(diaA, diaB, "a mesma chegada depois de carregar");
        assertEquals(a.stateHash(), b.stateHash());
    }
}
