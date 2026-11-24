package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ChapterDef;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.story.Story;
import etrava.sim.time.Avanco;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R1-06 (PLANO v0.2 §2.3, C1–C5): capítulos. O fim do Cap. I vem de {@code chapters.yaml}
 * ({@code endsAfterDay} × ritmo); o mundo grava o epílogo e vira a página ({@code chapter = cap2});
 * o jogador na comarca vê a tela, fora dela fica uma carta pendente. Conteúdo: cópia do
 * {@code content/} real mais {@code mundo_teste/} (lugar {@code remoto}, da comarca {@code remota},
 * com a área {@code remoto_casa}) e um {@code letter:} no fragmento de abertura do epílogo.
 */
class CapituloTest {
    private static final String AREA_REMOTA = "remoto_casa";
    private static final String CARTA_ABERTURA = "Escrevo de Pedra-Mansa: trinta dias, e quase tudo aconteceu lá fora.";

    @TempDir static Path temp;
    private static ContentDb real;
    private static ContentDb mundo;

    @BeforeAll
    static void montar() throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve("content");
        copiar(origem, copia);
        Path extra = Path.of(CapituloTest.class.getResource("/mundo_teste").toURI());
        Files.createDirectories(copia.resolve("world/locations"));
        Files.createDirectories(copia.resolve("facts"));
        Files.copy(extra.resolve("world/locations/remoto.yaml"), copia.resolve("world/locations/remoto.yaml"));
        Files.copy(extra.resolve("facts/remoto.yaml"), copia.resolve("facts/remoto.yaml"));
        Files.writeString(copia.resolve("areas/areas.yaml"), Files.readString(extra.resolve("areas/remoto_area.yaml")),
                StandardOpenOption.APPEND);
        // a versão por carta do fragmento de abertura (o conteúdo de verdade vem no R6)
        Path epilogo = copia.resolve("epilogues/cap1.yaml");
        String texto = Files.readString(epilogo);
        String marca = "  - slot: abertura\n";
        String marcaCrlf = "  - slot: abertura\r\n";
        String linha = "    letter: \"" + CARTA_ABERTURA + "\"\n";
        if (texto.contains(marcaCrlf)) texto = texto.replace(marcaCrlf, marcaCrlf + linha.replace("\n", "\r\n"));
        else texto = texto.replace(marca, marca + linha);
        Files.writeString(epilogo, texto);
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

    private static long dias(Simulation sim, double d) {
        return Math.round(d * sim.view().clock().ticksPerDay());
    }

    /** Avança até o começo do dia dado (mesma hora do começo do jogo) e devolve os eventos. */
    private static List<SimEvent> ateODia(Simulation sim, int dia) {
        sim.fastForward(dias(sim, dia - sim.view().clock().day()));
        return sim.stepPaused();
    }

    private static <T extends SimEvent> List<T> doTipo(List<SimEvent> eventos, Class<T> tipo) {
        List<T> r = new ArrayList<>();
        for (SimEvent e : eventos) if (tipo.isInstance(e)) r.add(tipo.cast(e));
        return r;
    }

    @Test
    void conteudoTemOsDoisCapitulosEOEpilogoSemEndDay() {
        assertEquals(List.of(), real.problems());
        assertEquals(real.problems(), mundo.problems());
        assertEquals(List.of(ChapterDef.CAP1, ChapterDef.CAP2), List.copyOf(real.chapters().keySet()));
        ChapterDef cap1 = real.chapters().get(ChapterDef.CAP1);
        assertEquals(30, cap1.endsAfterDay());
        assertEquals("epilogues/cap1.yaml", cap1.epilogue());
        assertEquals("notVerified", cap1.layers().path("v1").asText());
        ChapterDef cap2 = real.chapters().get(ChapterDef.CAP2);
        assertNull(cap2.endsAfterDay());
        assertNull(cap2.epilogue());
        assertEquals("hint", cap2.layers().path("v2").asText());
        assertEquals(30, cap2.season().path("everyDays").asInt());
        assertNotNull(real.epilogue(ChapterDef.CAP1));
        assertNull(real.epilogue(ChapterDef.CAP2));
        var fragmentos = real.epilogue(ChapterDef.CAP1).fragments();
        assertTrue(fragmentos.stream().noneMatch(f -> f.letter() != null)
                        || fragmentos.stream().allMatch(f -> f.letter() != null),
                "se algum fragmento tem letter:, todos têm (R6-14 enche)");
    }

    @Test
    void ritmoNormalFechaNoDia30() {
        Simulation sim = Simulation.newGame(mundo, 3, null);
        sim.stepPaused();
        World w = sim.stateWorld();
        assertTrue(doTipo(ateODia(sim, 30), SimEvent.ChapterEnded.class).isEmpty());
        assertTrue(sim.view().epilogue().isEmpty(), "no dia 30 o capítulo ainda corre");
        assertEquals(ChapterDef.CAP1, w.chapter);

        List<SimEvent> eventos = ateODia(sim, 31);
        List<SimEvent.ChapterEnded> fim = doTipo(eventos, SimEvent.ChapterEnded.class);
        assertEquals(1, fim.size());
        assertFalse(sim.view().epilogue().isEmpty());
        assertEquals(sim.view().epilogue(), fim.get(0).epilogue());
        assertEquals(sim.view().epilogue(), w.epilogues.get(ChapterDef.CAP1));
        assertEquals(ChapterDef.CAP2, w.chapter, "o mundo vira a página");
        assertTrue(w.pendingLetters.isEmpty(), "na comarca, nada de carta");
        assertFalse(sim.view().epilogue().contains(CARTA_ABERTURA), "a tela usa text:, não letter:");

        assertTrue(doTipo(ateODia(sim, 33), SimEvent.ChapterEnded.class).isEmpty(), "fecha uma vez só");
    }

    @Test
    void ritmoContemplativoFechaNoDia60() {
        Simulation sim = Simulation.newGame(mundo, 3, null, Simulation.PACE_CONTEMPLATIVE);
        sim.stepPaused();
        assertTrue(doTipo(ateODia(sim, 31), SimEvent.ChapterEnded.class).isEmpty());
        assertTrue(doTipo(ateODia(sim, 60), SimEvent.ChapterEnded.class).isEmpty());
        assertTrue(sim.view().epilogue().isEmpty(), "no dia 60 o capítulo contemplativo ainda corre");
        assertEquals(ChapterDef.CAP1, sim.stateWorld().chapter);
        assertEquals(1, doTipo(ateODia(sim, 61), SimEvent.ChapterEnded.class).size());
        assertEquals(ChapterDef.CAP2, sim.stateWorld().chapter);
    }

    @Test
    void playerChapterViraCap2AoSairDaComarca() {
        Simulation sim = Simulation.newGame(mundo, 3, null);
        sim.stepPaused();
        World w = sim.stateWorld();
        String areaInicial = sim.view().areaId();
        assertEquals(ChapterDef.CAP1, w.playerChapter);

        // outra área da mesma comarca (o Posto): nada muda
        String posto = null;
        for (ContentDb.AreaEntry e : mundo.areaEntries().values())
            if ("posto_encruzilhada".equals(e.location())) { posto = e.id(); break; }
        assertNotNull(posto);
        sim.submit(new Command.EnterArea(posto, null));
        sim.step();
        assertEquals(posto, sim.view().areaId());
        assertEquals(ChapterDef.CAP1, w.playerChapter);

        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        sim.step();
        assertEquals(AREA_REMOTA, sim.view().areaId());
        assertEquals(ChapterDef.CAP2, w.playerChapter, "fora da comarca, antes do dia 30");
        assertEquals(ChapterDef.CAP1, w.chapter, "sair não encerra o capítulo do mundo");
        assertTrue(sim.view().epilogue().isEmpty());

        sim.submit(new Command.EnterArea(areaInicial, null));
        sim.step();
        assertEquals(ChapterDef.CAP2, w.playerChapter, "voltar não desfaz");
    }

    @Test
    void foraDaComarcaNoFimFicaCartaPendenteENaoChapterEnded() {
        Simulation sim = Simulation.newGame(mundo, 3, null);
        sim.stepPaused();
        World w = sim.stateWorld();
        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        sim.step();
        // o jogador nunca falou com ninguém: Avel não chega a 20 sem ele
        sim.applyNow(List.of(new Effect.Opinion("avel", -100)));

        List<SimEvent> eventos = new ArrayList<>();
        eventos.addAll(ateODia(sim, 30));
        eventos.addAll(ateODia(sim, 32));
        assertTrue(doTipo(eventos, SimEvent.ChapterEnded.class).isEmpty(), "fora da comarca não há tela de fim");
        assertEquals(ChapterDef.CAP2, w.chapter, "o mundo vira a página mesmo assim");
        assertFalse(w.epilogues.getOrDefault(ChapterDef.CAP1, List.of()).isEmpty(), "o epílogo do mundo fica gravado");
        assertEquals(1, w.pendingLetters.size());
        Map<String, String> carta = w.pendingLetters.get(0);
        assertEquals(Avanco.CARTA_CAP1, carta.get("letterId"));
        assertEquals(ChapterDef.CAP1, carta.get("capId"));
        assertEquals("taberneira", carta.get("fromNpc"));
        assertEquals(List.of("letterId", "capId", "fromNpc", "dia"), List.copyOf(carta.keySet()));
        // D-152: o texto da carta fica congelado no dia 30, com os letter: da cópia
        assertFalse(w.epilogues.getOrDefault(Avanco.CARTA_CAP1, List.of()).isEmpty(), "o texto da carta fica gravado");
    }

    @Test
    void remetenteDaCartaAvelTaberneiraOuNinguem() {
        // Avel, se gosta do jogador e o arco A2 não terminou com ele indo embora
        Simulation avel = foraNoFim("encontrado", List.of(new Effect.Opinion("avel", 100)));
        assertEquals("avel", avel.stateWorld().pendingLetters.get(0).get("fromNpc"),
                () -> "opinião " + avel.stateWorld().opinion("avel") + ", A2 " + avel.stateWorld().arcs.get("a2_avel"));
        // Avel partiu (ou foi levado): a taberneira escreve
        for (String fim : List.of("partiu", "averiguacao")) {
            Simulation foi = foraNoFim(fim, List.of(new Effect.Opinion("avel", 100)));
            assertEquals(fim, foi.stateWorld().arcs.get("a2_avel").stage());
            assertEquals("taberneira", foi.stateWorld().pendingLetters.get(0).get("fromNpc"), fim);
        }
        // brigado com os dois: ninguém escreve, só rumor
        Simulation ninguem = foraNoFim("encontrado",
                List.of(new Effect.Opinion("avel", -100), new Effect.Opinion("taberneira", -100)));
        Map<String, String> carta = ninguem.stateWorld().pendingLetters.get(0);
        assertTrue(carta.containsKey("fromNpc"));
        assertNull(carta.get("fromNpc"));
    }

    /** Jogador na área remota; o arco A2 forçado no começo, as opiniões no dia 30; até o dia 31. */
    private static Simulation foraNoFim(String fimDoA2, List<Effect> opinioes) {
        Simulation sim = Simulation.newGame(mundo, 3, null);
        sim.stepPaused();
        sim.applyNow(List.of(new Effect.Arc("a2_avel", fimDoA2)));
        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        sim.step();
        ateODia(sim, 30);
        sim.applyNow(opinioes); // perto do fim, para nada mexer nelas depois
        sim.stepPaused();
        ateODia(sim, 31);
        assertEquals(fimDoA2, sim.stateWorld().arcs.get("a2_avel").stage());
        assertEquals(1, sim.stateWorld().pendingLetters.size());
        return sim;
    }

    @Test
    void composeEpilogueComCartaUsaLetterOuText() {
        Simulation sim = Simulation.newGame(mundo, 3, null);
        sim.stepPaused();
        Story story = new Story(sim.content(), sim.stateWorld(), (tick, interrompe, efeitos) -> {});
        List<String> tela = story.composeEpilogue(false);
        List<String> carta = story.composeEpilogue(true);
        assertEquals(tela, story.composeEpilogue());
        assertEquals(tela.size(), carta.size());
        assertEquals(CARTA_ABERTURA, carta.get(0), "o fragmento com letter: usa a carta");
        assertNotEquals(CARTA_ABERTURA, tela.get(0));
        assertEquals(tela.subList(1, tela.size()), carta.subList(1, carta.size()), "sem letter:, usa text:");
    }
}
