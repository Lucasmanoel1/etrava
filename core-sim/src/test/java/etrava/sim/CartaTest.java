package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.time.Avanco;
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
 * R3-06: a carta de Pedra-Mansa chega com a caravana ao lugar onde o jogador está, ou por um
 * viajante depois de 10 dias. Conteúdo: {@code content/} real, {@code mundo_teste/} (lugar
 * {@code remoto}), {@code caravana/} (rota) e {@code carta/} (caravana, membros e o item da carta).
 */
class CartaTest {
    private static final String AREA_REMOTA = "remoto_casa";
    private static final String ABERTURA = "Escrevo de Pedra-Mansa: trinta dias, e quase tudo aconteceu lá fora.";

    @TempDir static Path temp;
    private static ContentDb comCaravanaNoRemoto;
    private static ContentDb comCaravanaLonge;

    @BeforeAll
    static void montar() throws Exception {
        comCaravanaNoRemoto = conteudo("no_remoto", "caravana_no_remoto.yaml");
        comCaravanaLonge = conteudo("longe", "caravana_longe.yaml");
    }

    private static ContentDb conteudo(String nome, String caravana) throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve(nome).resolve("content");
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
        Path mundo = Path.of(CartaTest.class.getResource("/mundo_teste").toURI());
        Path rota = Path.of(CartaTest.class.getResource("/caravana").toURI());
        Path carta = Path.of(CartaTest.class.getResource("/carta").toURI());
        Files.createDirectories(copia.resolve("world/locations"));
        Files.createDirectories(copia.resolve("world/routes"));
        Files.createDirectories(copia.resolve("world/caravans"));
        Files.createDirectories(copia.resolve("facts"));
        Files.copy(mundo.resolve("world/locations/remoto.yaml"), copia.resolve("world/locations/remoto.yaml"));
        Files.copy(mundo.resolve("facts/remoto.yaml"), copia.resolve("facts/remoto.yaml"));
        Files.writeString(copia.resolve("areas/areas.yaml"), Files.readString(mundo.resolve("areas/remoto_area.yaml")),
                StandardOpenOption.APPEND);
        Files.copy(rota.resolve("world/routes/caravana.yaml"), copia.resolve("world/routes/caravana.yaml"));
        Files.copy(carta.resolve(caravana), copia.resolve("world/caravans/carta.yaml"));
        Files.writeString(copia.resolve("items.yaml"), Files.readString(carta.resolve("item.yaml")), StandardOpenOption.APPEND);
        for (String m : List.of("zz_carta_1", "zz_carta_2")) {
            Files.writeString(copia.resolve("npcs/" + m + ".yaml"), """
                    id: %s
                    name: Caravaneiro de teste
                    layer: C
                    sprite: personagem.viajante
                    status: away
                    schedule:
                      - {from: "00:00", to: "23:59", do: esperar, at: vila/praca}
                    schedules:
                      lugar_a:
                        - {from: "00:00", to: "23:59", do: descansar, at: vila/praca}
                      lugar_b:
                        - {from: "00:00", to: "23:59", do: descansar, at: vila/praca}
                      remoto:
                        - {from: "00:00", to: "23:59", do: descansar, at: vila/praca}
                    """.formatted(m));
        }
        // a carta do dia 30 usa o letter: do fragmento de abertura
        Path epilogo = copia.resolve("epilogues/cap1.yaml");
        String texto = Files.readString(epilogo);
        String marca = "  - slot: abertura\n", crlf = "  - slot: abertura\r\n";
        String linha = "    letter: \"" + ABERTURA + "\"\n";
        texto = texto.contains(crlf) ? texto.replace(crlf, crlf + linha.replace("\n", "\r\n")) : texto.replace(marca, marca + linha);
        Files.writeString(epilogo, texto);
        ContentDb db = ContentDb.load(copia);
        assertEquals(List.of(), db.problems());
        return db;
    }

    private static long dia(Simulation sim, int d) { return (long) d * sim.stateWorld().clock.ticksPerDay(); }

    /** Avança até o tick, juntando os eventos. */
    private static void ate(Simulation sim, long tick, List<SimEvent> eventos) {
        sim.fastForward(tick - sim.stateWorld().clock.tick());
        eventos.addAll(sim.stepPaused());
    }

    /** Dia {@code d}, 12:00: a caravana de teste (parte às 06:00, viaja 5 h) já chegou. */
    private static long depoisDaChegada(Simulation sim, int d) {
        return dia(sim, d) + 12 * sim.stateWorld().clock.ticksPerHour();
    }

    private static Simulation fora(ContentDb db) {
        Simulation sim = Simulation.newGame(db, 3, null);
        sim.stepPaused();
        sim.submit(new Command.EnterArea(AREA_REMOTA, null));
        sim.step();
        return sim;
    }

    private static List<SimEvent.LetterArrived> cartas(List<SimEvent> eventos) {
        List<SimEvent.LetterArrived> r = new ArrayList<>();
        for (SimEvent e : eventos) if (e instanceof SimEvent.LetterArrived l) r.add(l);
        return r;
    }

    private static long cronicasDeCarta(Simulation sim) {
        return sim.view().chronicle().stream().filter(c -> c.type().equals("carta")).count();
    }

    @Test
    void chegaComACaravanaNoLugarDoJogador() {
        Simulation sim = fora(comCaravanaNoRemoto);
        World w = sim.stateWorld();
        List<SimEvent> eventos = new ArrayList<>();
        ate(sim, dia(sim, 32), eventos);
        assertEquals(1, w.pendingLetters.size(), "a carta saiu no dia 31 e espera");
        assertTrue(cartas(eventos).isEmpty());
        assertEquals(0, w.inventory.getOrDefault(Avanco.CARTA_CAP1, 0));

        ate(sim, depoisDaChegada(sim, 33), eventos);
        List<SimEvent.LetterArrived> chegadas = cartas(eventos);
        assertEquals(1, chegadas.size());
        assertEquals("cap1", chegadas.get(0).capId());
        assertEquals("zz_carta_1", chegadas.get(0).porQuem(), "o primeiro membro da caravana");
        assertTrue(w.pendingLetters.isEmpty());
        assertEquals(1, w.inventory.get(Avanco.CARTA_CAP1));
        assertEquals(1, cronicasDeCarta(sim));
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.type().equals("carta") && c.ref().equals("cap1")));
        // o texto que o jogador lê é o congelado no dia 30, com o letter: do fragmento
        assertEquals(ABERTURA, w.epilogues.get(Avanco.CARTA_CAP1).get(0));
        System.out.println("TEXTO DA CARTA DE TESTE:\n" + String.join("\n", w.epilogues.get(Avanco.CARTA_CAP1)));
    }

    @Test
    void caravanaEmOutroLugarNaoEntrega() {
        Simulation sim = fora(comCaravanaLonge);
        World w = sim.stateWorld();
        List<SimEvent> eventos = new ArrayList<>();
        ate(sim, depoisDaChegada(sim, 33), eventos);
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.CaravanArrived), "a caravana chegou");
        assertTrue(cartas(eventos).isEmpty());
        assertEquals(1, w.pendingLetters.size());
        assertEquals(0, w.inventory.getOrDefault(Avanco.CARTA_CAP1, 0));
    }

    @Test
    void semCaravanaChegaPorViajanteNoDia10() {
        Simulation sim = fora(comCaravanaLonge);
        World w = sim.stateWorld();
        List<SimEvent> eventos = new ArrayList<>();
        ate(sim, dia(sim, 39), eventos); // emitida no dia 31 (tick 30 dias): aos 9 dias ainda não
        assertTrue(cartas(eventos).isEmpty());
        ate(sim, dia(sim, 40), eventos); // dez dias depois da emissão
        List<SimEvent.LetterArrived> chegadas = cartas(eventos);
        assertEquals(1, chegadas.size());
        assertNull(chegadas.get(0).porQuem(), "viajante de passagem, sem membro");
        assertTrue(w.pendingLetters.isEmpty());
        assertEquals(1, w.inventory.get(Avanco.CARTA_CAP1));
        assertEquals(1, cronicasDeCarta(sim));
    }

    @Test
    void salvarComCartaPendenteDaOMesmoHash() throws Exception {
        Simulation a = fora(comCaravanaNoRemoto);
        ate(a, dia(a, 32), new ArrayList<>());
        assertEquals(1, a.stateWorld().pendingLetters.size());
        Path arquivo = temp.resolve("carta.json");
        a.save(arquivo, "t");
        Simulation b = Simulation.load(comCaravanaNoRemoto, arquivo);
        assertEquals(a.stateHash(), b.stateHash());
        assertEquals(1, b.stateWorld().pendingLetters.size());
        long alvo = depoisDaChegada(a, 33);
        ate(a, alvo, new ArrayList<>());
        ate(b, alvo, new ArrayList<>());
        assertEquals(1, b.stateWorld().inventory.get(Avanco.CARTA_CAP1), "a carta carregada também chega");
        assertEquals(a.stateHash(), b.stateHash());
        Path depois = temp.resolve("depois.json");
        b.save(depois, "t");
        assertEquals(b.stateHash(), Simulation.load(comCaravanaNoRemoto, depois).stateHash());
    }

    @Test
    void nuncaDuasVezes() {
        Simulation sim = fora(comCaravanaNoRemoto);
        List<SimEvent> eventos = new ArrayList<>();
        ate(sim, dia(sim, 48), eventos); // passa a chegada, a volta, outra chegada e o prazo do viajante
        assertEquals(1, cartas(eventos).size());
        assertEquals(1, sim.stateWorld().inventory.get(Avanco.CARTA_CAP1));
        assertEquals(1, cronicasDeCarta(sim));
        assertTrue(sim.stateWorld().pendingLetters.isEmpty());
    }
}
