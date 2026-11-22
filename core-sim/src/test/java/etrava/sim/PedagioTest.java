package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.RouteDef;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.world.ActorState;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R3-04: pedágio e furar o pedágio, só com dado. Conteúdo: cópia do {@code content/} real mais
 * {@code pedagio/} (a cancela com duas saídas de viagem, dois cobradores, um viajante, a conversa, o ato
 * {@code furou_pedagio} e as duas rotas, uma sem perigo e uma com). Nada de pedágio mora no {@code content/} real.
 * Pagar no dia N, com D = 3: passa nos dias N a N+3; no N+4 a saída recusa.
 */
class PedagioTest {
    private static final String CANCELA = "pedagio_teste", COBRADOR = "zz_cobrador_1", VIAJANTE = "zz_viajante_pedagio";
    private static final String FATO = "jogador_furou_pedagio", PAGO_ATE = "pedagio_pago_ate_dia";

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
        Path extra = Path.of(PedagioTest.class.getResource("/pedagio").toURI());
        for (String f : List.of("world/locations/alem.yaml", "world/routes/pedagio.yaml", "world/dangers/pedagio.yaml",
                "encounters/pedagio.yaml", "facts/pedagio.yaml", "deeds/pedagio.yaml", "dialogues/zz_cobrador.yaml",
                "npcs/zz_cobrador_1.yaml", "npcs/zz_cobrador_2.yaml", "npcs/zz_viajante_pedagio.yaml")) {
            Files.createDirectories(copia.resolve(f).getParent());
            Files.copy(extra.resolve(f), copia.resolve(f));
        }
        Files.writeString(copia.resolve("areas/areas.yaml"), Files.readString(extra.resolve("areas/pedagio_areas.yaml")),
                StandardOpenOption.APPEND);
        real = ContentDb.load(origem);
        mundo = ContentDb.load(copia);
    }

    /** Partida nova, na cancela, de dia (dia 1, de manhã). */
    private static Simulation naCancela() {
        Simulation sim = Simulation.newGame(mundo, 11, null);
        sim.submit(new Command.EnterArea(CANCELA, null));
        sim.step();
        assertEquals(CANCELA, sim.view().areaId());
        return sim;
    }

    private static long horas(Simulation sim, double h) {
        return Math.round(h * sim.view().clock().ticksPerHour());
    }

    /** Leva o relógio até a próxima vez que marcar esta hora. */
    private static void as(Simulation sim, double hora) {
        double agora = sim.view().clock().minuteOfDay() / 60.0;
        sim.fastForward(horas(sim, (hora - agora + 24) % 24));
    }

    /** Avança dias inteiros, mantendo a mesma hora do dia. */
    private static void dias(Simulation sim, int n) {
        sim.fastForward(n * sim.view().clock().ticksPerDay());
    }

    /** Põe o jogador em cima do NPC (o cobrador fica no ponto da agenda), para a conversa não depender do caminho. */
    private static DialogueView conversar(Simulation sim, String npc) {
        ActorState alvo = sim.stateWorld().npcs.get(npc);
        sim.submit(new Command.Teleport(alvo.x, alvo.y));
        sim.step();
        sim.submit(new Command.Talk(npc));
        for (int i = 0; i < 30 * 60 && sim.view().dialogue() == null; i++) sim.step();
        assertNotNull(sim.view().dialogue(), "a conversa com " + npc + " deveria ter começado");
        return sim.view().dialogue();
    }

    private static void escolher(Simulation sim, String texto) {
        List<DialogueView.Choice> escolhas = sim.view().dialogue().choices();
        for (int i = 0; i < escolhas.size(); i++) {
            if (escolhas.get(i).text().equals(texto)) {
                sim.submit(new Command.Choose(i));
                sim.step();
                return;
            }
        }
        fail("escolha não disponível: \"" + texto + "\" em " + escolhas);
    }

    private static void encerrar(Simulation sim) {
        sim.submit(new Command.LeaveDialogue());
        sim.step();
        assertNull(sim.view().dialogue());
    }

    /** Anda até a saída {@code spot} e devolve o {@code TravelOffered} que ela der (ou null, se estiver fechada). */
    private static SimEvent.TravelOffered andarAte(Simulation sim, String spot) {
        Point p = sim.area().spots().get(spot);
        double[][] lados = {{0, 2}, {2, 0}, {0, -2}, {-2, 0}};
        for (double[] d : lados) {
            if (!sim.nav().isBlockedAt(p.x() + d[0], p.y() + d[1])) {
                sim.stateWorld().player.x = p.x() + d[0];
                sim.stateWorld().player.y = p.y() + d[1];
                break;
            }
        }
        sim.submit(new Command.MoveTo(p.x(), p.y()));
        for (int i = 0; i < 400; i++) {
            for (SimEvent e : sim.step()) if (e instanceof SimEvent.TravelOffered o) return o;
        }
        return null;
    }

    private static void pagar(Simulation sim) {
        conversar(sim, COBRADOR);
        escolher(sim, "Pago.");
        encerrar(sim);
    }

    @Test
    void conteudoDeTesteCarregaSemProblemasNovos() {
        assertEquals(real.problems(), mundo.problems());
        assertNotNull(mundo.deeds().get("furou_pedagio"));
        // mesmo destino, dois caminhos: a estrada normal sem perigo, o mato com
        RouteDef estrada = mundo.routes().get("rota_pedagio"), mato = mundo.routes().get("rota_mato");
        assertNull(estrada.legList().get(0).danger());
        assertEquals("perigo_mato", mato.legList().get(0).danger());
        assertTrue(mundo.dangers().get("perigo_mato").perHour() > 0);
        assertEquals(estrada.legList().get(0).to(), mato.legList().get(0).to());
    }

    /** Sem pagar e sem furar, a saída normal recusa; a do mato também (é de noite e de quem avisou). */
    @Test
    void semPagarENemFurarNaoPassa() {
        Simulation sim = naCancela();
        assertNull(andarAte(sim, "estrada_norte"), "sem pagar a passagem fica fechada");
        assertEquals(CANCELA, sim.view().areaId());
        assertNull(andarAte(sim, "estrada_sul"), "o mato só abre de noite e para quem avisou");
        as(sim, 22);
        assertNull(andarAte(sim, "estrada_norte"), "de noite também não");
        assertNull(andarAte(sim, "estrada_sul"), "sem avisar, nem o mato abre");
        assertEquals(0, sim.view().var(PAGO_ATE), 1e-9);
    }

    /** Pagar no dia N com D = 3: passa nos dias N..N+3 e não passa no N+4. */
    @Test
    void pagarLiberaASaidaAteODiaD() {
        Simulation sim = naCancela();
        int dinheiro = sim.view().money();
        assertTrue(dinheiro >= 5, "o jogador começa com o pedágio no bolso");
        int n = sim.view().clock().day();

        conversar(sim, COBRADOR);
        assertTrue(sim.view().dialogue().choices().stream().anyMatch(c -> c.text().equals("Pago.")));
        assertFalse(sim.view().dialogue().choices().stream().anyMatch(c -> c.text().equals("Eu dou a volta pelo mato.")),
                "de dia, a volta pelo mato não é opção");
        escolher(sim, "Pago.");
        encerrar(sim);
        assertEquals(dinheiro - 5, sim.view().money());
        assertEquals(n + 3, sim.view().var(PAGO_ATE), 1e-9);

        for (int d = 0; d <= 3; d++) {
            assertEquals(n + d, sim.view().clock().day());
            SimEvent.TravelOffered oferta = andarAte(sim, "estrada_norte");
            assertNotNull(oferta, "dia " + (n + d) + ": pago até o dia " + (n + 3));
            assertEquals(List.of("alem_teste"), oferta.destinos());
            dias(sim, 1);
        }
        assertEquals(n + 4, sim.view().clock().day());
        assertNull(andarAte(sim, "estrada_norte"), "no dia " + (n + 4) + " o pedágio venceu");

        // vencido, o cobrador cobra de novo
        conversar(sim, COBRADOR);
        assertEquals("Cinco moedas. Três dias de estrada livre; o que acontece nela depois não é conta minha.",
                sim.view().dialogue().text());
        encerrar(sim);
    }

    /** Já pago, o cobrador não cobra de novo; sem dinheiro, não há como pagar. */
    @Test
    void jaPagoNaoCobraEQuebradoNaoPaga() {
        Simulation sim = naCancela();
        pagar(sim);
        conversar(sim, COBRADOR);
        assertEquals("Já está pago. Passe antes que eu mude de ideia.", sim.view().dialogue().text());
        encerrar(sim);

        Simulation pobre = naCancela();
        pobre.stateWorld().money = 4;
        conversar(pobre, COBRADOR);
        assertFalse(pobre.view().dialogue().choices().stream().anyMatch(c -> c.text().equals("Pago.")));
        escolher(pobre, "Hoje não tenho isso.");
        encerrar(pobre);
        assertEquals(4, pobre.view().money());
        assertNull(andarAte(pobre, "estrada_norte"));
    }

    /** Furar: de noite, pelo mato; o ato é testemunhado pelos cobradores perto e o rumor chega a quem não viu. */
    @Test
    void furarDaOAtoETemRumorEmUmDia() {
        Simulation sim = naCancela();
        as(sim, 22);
        int opiniaoCobrador = sim.view().opinion(COBRADOR);
        double dist = distancia(sim, COBRADOR, "zz_cobrador_2");
        assertTrue(dist <= 10, "o segundo cobrador está perto (" + dist + ")");

        conversar(sim, COBRADOR);
        escolher(sim, "Eu dou a volta pelo mato.");
        encerrar(sim);
        assertTrue(sim.view().flag("pedagio_furando"));
        assertEquals(opiniaoCobrador - 20, sim.view().opinion(COBRADOR));
        assertTrue(sim.view().npcKnowledge(COBRADOR).containsKey(FATO));
        assertTrue(sim.view().npcKnowledge("zz_cobrador_2").containsKey(FATO), "os dois cobradores viram");
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.type().equals("ato") && c.ref().equals("furou_pedagio")
                && c.text().contains(COBRADOR) && c.text().contains("zz_cobrador_2")));
        assertEquals(0, sim.view().var(PAGO_ATE), 1e-9, "furar não é pagar");

        // o mato abre (de noite, para quem avisou); a estrada normal continua fechada
        assertNull(andarAte(sim, "estrada_norte"));
        SimEvent.TravelOffered oferta = andarAte(sim, "estrada_sul");
        assertNotNull(oferta, "o mato abre de noite");
        assertEquals(List.of("alem_teste"), oferta.destinos());

        // quem não viu não sabe agora, mas sabe em até um dia: o cobrador conta
        ActorState viajante = sim.stateWorld().npcs.get(VIAJANTE);
        assertTrue(viajante.present());
        assertFalse(sim.view().npcKnowledge(VIAJANTE).containsKey(FATO), "o viajante não viu");
        sim.fastForward(horas(sim, 24));
        assertTrue(sim.view().npcKnowledge(VIAJANTE).containsKey(FATO), "o cobrador contou ao viajante em até 1 dia");
        assertEquals("rumor", sim.view().npcKnowledge(VIAJANTE).get(FATO).certainty());

        // de dia, o mato fecha de novo
        as(sim, 10);
        assertNull(andarAte(sim, "estrada_sul"));
    }

    /** O mato é a mesma viagem com perigo: a estrada paga chega inteira; o mato põe o jogador no trecho com inimigo. */
    @Test
    void oMatoTemPerigoEAEstradaPagaNao() {
        Simulation paga = naCancela();
        pagar(paga);
        assertNotNull(andarAte(paga, "estrada_norte"));
        paga.submit(new Command.Travel("alem_teste", etrava.sim.travel.Viagem.A_PE));
        List<SimEvent> fim = paga.step();
        assertTrue(fim.contains(new SimEvent.TravelEnded("alem_teste", false)));
        assertEquals("alem_casa", paga.view().areaId());

        Simulation furada = naCancela();
        as(furada, 22);
        conversar(furada, COBRADOR);
        escolher(furada, "Eu dou a volta pelo mato.");
        encerrar(furada);
        assertNotNull(andarAte(furada, "estrada_sul"));
        furada.submit(new Command.Travel("alem_teste", etrava.sim.travel.Viagem.A_PE));
        List<SimEvent> eventos = furada.step();
        assertEquals("trecho_mato_teste", furada.view().areaId(), "o perigo do mato interrompe a viagem");
        assertTrue(eventos.contains(new SimEvent.TravelEnded(null, true)));
        assertEquals(1, furada.stateWorld().enemies.size());
    }

    private static double distancia(Simulation sim, String a, String b) {
        ActorState x = sim.stateWorld().npcs.get(a), y = sim.stateWorld().npcs.get(b);
        return Math.hypot(x.x - y.x, x.y - y.y);
    }
}
