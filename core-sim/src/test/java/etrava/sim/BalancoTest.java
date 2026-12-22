package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ChapterDef;
import etrava.sim.content.ContentDb;
import etrava.sim.story.Balanco;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R6-02: o balanço da estação. O conteúdo é uma cópia do {@code content/} real mais um
 * {@code epilogues/balanco_cap2.yaml} de teste, com 3 fragmentos (um deles perde por prioridade);
 * o arquivo de verdade é de outro cartão. O primeiro balanço sai no dia 60, o segundo no 90.
 */
class BalancoTest {
    private static final String AREA_REMOTA = "remoto_casa";
    private static final String ABERTURA = "BALANCO abertura";
    private static final String MEIO = "BALANCO meio";
    private static final String FIM = "BALANCO fim";
    private static final String CARTA_ABERTURA = "BALANCO carta abertura";

    @TempDir static Path temp;
    private static ContentDb real;
    private static ContentDb comBalanco;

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
        // o fim da demo (etapa 7) toma o lugar do balanço do dia 60; aqui o assunto é só o balanço (FimDaDemoTest)
        Path caps = copia.resolve("chapters.yaml");
        Files.writeString(caps, Files.readString(caps).replaceAll("(?m)^\\s*demoEnd:.*$", ""));
        // sem o arquivo de verdade (que existe desde a junção do R6): `real` é o mundo "sem balanço"
        Files.deleteIfExists(copia.resolve("epilogues/balanco_cap2.yaml"));
        real = ContentDb.load(copia);
        Path extra = Path.of(BalancoTest.class.getResource("/mundo_teste").toURI());
        Files.createDirectories(copia.resolve("world/locations"));
        Files.createDirectories(copia.resolve("facts"));
        Files.copy(extra.resolve("world/locations/remoto.yaml"), copia.resolve("world/locations/remoto.yaml"));
        Files.copy(extra.resolve("facts/remoto.yaml"), copia.resolve("facts/remoto.yaml"));
        Files.writeString(copia.resolve("areas/areas.yaml"), Files.readString(extra.resolve("areas/remoto_area.yaml")),
                StandardOpenOption.APPEND);
        Files.writeString(copia.resolve("epilogues/balanco_cap2.yaml"), """
                slots: [abertura, meio, fim]
                fragments:
                  - {slot: abertura, priority: 1, text: "%s", letter: "%s"}
                  - {slot: abertura, priority: 9, when: {flag: nunca_acende}, text: "BALANCO que perde"}
                  - {slot: meio, text: "%s"}
                  - {slot: fim, text: "%s"}
                """.formatted(ABERTURA, CARTA_ABERTURA, MEIO, FIM));
        comBalanco = ContentDb.load(copia);
    }

    private static long dias(Simulation sim, double d) {
        return Math.round(d * sim.view().clock().ticksPerDay());
    }

    private static List<SimEvent> ateODia(Simulation sim, int dia) {
        sim.fastForward(dias(sim, dia - sim.view().clock().day()));
        return sim.stepPaused();
    }

    /** Os balanços entre os eventos: os ChapterEnded cujo texto começa por BALANCO. */
    private static List<List<String>> balancos(List<SimEvent> eventos) {
        List<List<String>> r = new ArrayList<>();
        for (SimEvent e : eventos)
            if (e instanceof SimEvent.ChapterEnded c && !c.epilogue().isEmpty() && c.epilogue().get(0).startsWith("BALANCO") && c.balanco())
                r.add(c.epilogue());
        return r;
    }

    @Test
    void conteudoLeSeasonEOArquivoDeBalanco() {
        assertEquals(List.of(), comBalanco.problems());
        ChapterDef cap2 = comBalanco.chapters().get(ChapterDef.CAP2);
        assertEquals(30, cap2.balancoACadaDias());
        assertEquals("epilogues/balanco_cap2.yaml", cap2.arquivoDoBalanco());
        assertEquals(0, comBalanco.chapters().get(ChapterDef.CAP1).balancoACadaDias());
        assertNotNull(comBalanco.balanco(ChapterDef.CAP2));
        assertNull(real.balanco(ChapterDef.CAP2), "o arquivo de verdade ainda não existe: nada acontece");
    }

    @Test
    void naComarcaSaiNoDia60eNoDia90ComATela() {
        Simulation sim = Simulation.newGame(comBalanco, 3, null);
        sim.stepPaused();
        World w = sim.stateWorld();
        assertTrue(balancos(ateODia(sim, 31)).isEmpty(), "o fim do Cap. I não é balanço");
        assertTrue(balancos(ateODia(sim, 59)).isEmpty());
        assertEquals(0.0, w.var(Balanco.VAR));

        List<List<String>> primeiro = balancos(ateODia(sim, 60));
        assertEquals(List.of(List.of(ABERTURA, MEIO, FIM)), primeiro, "a regra de slots do epílogo; a tela usa text:");
        assertEquals(1.0, w.var(Balanco.VAR));
        assertTrue(w.pendingLetters.isEmpty(), "na comarca, nada de carta");

        assertTrue(balancos(ateODia(sim, 89)).isEmpty());
        assertEquals(1, balancos(ateODia(sim, 90)).size());
        assertEquals(2.0, w.var(Balanco.VAR));
        assertTrue(balancos(ateODia(sim, 119)).isEmpty());
    }

    @Test
    void foraDaComarcaFicaCartaComOTextoDeCarta() {
        Simulation sim = Simulation.newGame(comBalanco, 3, null);
        sim.stepPaused();
        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        sim.step();
        World w = sim.stateWorld();
        ateODia(sim, 31);
        w.pendingLetters.clear(); // a carta do fim do Cap. I não é o assunto aqui
        List<SimEvent> eventos = ateODia(sim, 60);
        assertTrue(balancos(eventos).isEmpty(), "fora da comarca não há tela");
        assertEquals(1, w.pendingLetters.size());
        assertEquals(Balanco.CARTA, w.pendingLetters.get(0).get("letterId"));
        assertEquals(ChapterDef.CAP2, w.pendingLetters.get(0).get("capId"));
        assertEquals(List.of(CARTA_ABERTURA, MEIO, FIM), w.epilogues.get(Balanco.CARTA), "letter: onde há, text: onde não");
        assertEquals(1.0, w.var(Balanco.VAR));
    }

    @Test
    void semArquivoNaoAcontecaNada() {
        Simulation sim = Simulation.newGame(real, 3, null);
        sim.stepPaused();
        World w = sim.stateWorld();
        ateODia(sim, 31);
        int cartas = w.pendingLetters.size();
        assertTrue(ateODia(sim, 61).stream().noneMatch(e -> e instanceof SimEvent.ChapterEnded));
        assertEquals(0.0, w.var(Balanco.VAR));
        assertEquals(cartas, w.pendingLetters.size());
    }
}
