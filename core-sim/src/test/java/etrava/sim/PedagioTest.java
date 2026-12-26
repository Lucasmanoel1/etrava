package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import java.util.Optional;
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
    private static final String FATO = "jogador_furou_pedagio", MATO = "posto_carga", PAGO_ATE = "pedagio_pago_ate_dia";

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

    /** Sem pagar, a saída normal recusa, de dia e de noite; o mato só abre de noite. */
    @Test
    void semPagarNaoPassaPelaEstrada() {
        Simulation sim = naCancela();
        assertNull(andarAte(sim, "estrada_norte"), "sem pagar a passagem fica fechada");
        assertNull(andarAte(sim, MATO), "de dia o mato fecha");
        assertEquals(CANCELA, sim.view().areaId());
        as(sim, 22);
        assertNull(andarAte(sim, "estrada_norte"), "de noite também não");
        assertNotNull(andarAte(sim, MATO), "de noite o mato abre");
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
        sim.submit(new Command.Talk(COBRADOR));
        List<SimEvent> ev = new java.util.ArrayList<>();
        for (int i = 0; i < 60; i++) ev.addAll(sim.step());
        assertTrue(ev.contains(new SimEvent.AmbientLine(null, COBRADOR, "Já está pago. Passe antes que eu mude de ideia.")));
        assertNull(sim.view().dialogue(), "uma frase em cima da cabeça, sem tela (D-240)");

        Simulation pobre = naCancela();
        pobre.stateWorld().moedas.put("cobre", 4);
        conversar(pobre, COBRADOR);
        assertFalse(pobre.view().dialogue().choices().stream().anyMatch(c -> c.text().equals("Pago.")));
        escolher(pobre, "Hoje não tenho isso.");
        encerrar(pobre);
        assertEquals(4, pobre.view().money());
        assertNull(andarAte(pobre, "estrada_norte"));
    }

    /** Anda de verdade, a partir de onde o jogador está, até a saída; devolve a oferta de viagem (ou null). */
    private static SimEvent.TravelOffered caminharAte(Simulation sim, String spot) {
        Point p = sim.area().spots().get(spot);
        sim.submit(new Command.MoveTo(p.x(), p.y()));
        for (int i = 0; i < 20000; i++) {
            for (SimEvent e : sim.step()) if (e instanceof SimEvent.TravelOffered o) return o;
        }
        return null;
    }

    /** Furar: de noite, partir pelo mato com cobradores acordados perto. Quem viu muda de opinião e conta; quem não viu ouve. */
    @Test
    void furarDaOAtoTestemunhadoETemRumorEmUmDia() {
        Simulation sim = naCancela();
        as(sim, 22);
        int opiniao1 = sim.view().opinion(COBRADOR), opiniao2 = sim.view().opinion("zz_cobrador_2");
        int viajanteAntes = sim.view().opinion(VIAJANTE);

        // o jogador anda do começo do mapa até o mato, ao lado da carga; nada de ato só por chegar
        SimEvent.TravelOffered oferta = caminharAte(sim, MATO);
        assertNotNull(oferta, "o mato abre de noite");
        assertEquals(List.of("alem_teste"), oferta.destinos());
        assertFalse(sim.view().npcKnowledge(COBRADOR).containsKey(FATO), "oferecer a viagem ainda não é furar");
        assertEquals(0, sim.view().var(PAGO_ATE), 1e-9, "furar não é pagar");
        assertTrue(distancia(sim, "zz_cobrador_2") <= 10, "o cobrador está ao alcance da vista");
        assertTrue(distancia(sim, VIAJANTE) > 10, "o viajante está longe demais para ver");

        // partir pelo mato é o ato
        sim.submit(new Command.Travel("alem_teste", etrava.sim.travel.Viagem.A_PE));
        List<SimEvent> eventos = sim.step();
        assertEquals(opiniao1 - 20, sim.view().opinion(COBRADOR));
        assertEquals(opiniao2 - 20, sim.view().opinion("zz_cobrador_2"));
        assertEquals("witnessed", sim.view().npcKnowledge(COBRADOR).get(FATO).certainty());
        assertEquals("witnessed", sim.view().npcKnowledge("zz_cobrador_2").get(FATO).certainty());
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.type().equals("ato") && c.ref().equals("furou_pedagio")
                && c.text().contains(COBRADOR) && c.text().contains("zz_cobrador_2")));

        // quem não viu não tem o fato de testemunha nem muda de opinião; sabe em até um dia, por rumor: o cobrador conta
        // (a viagem já gastou uma hora, e ela pode ter bastado para o cobrador contar)
        assertNotEquals("witnessed", Optional.ofNullable(sim.view().npcKnowledge(VIAJANTE).get(FATO))
                .map(k -> k.certainty()).orElse(null), "o viajante não viu");
        assertTrue(sim.view().opinion(VIAJANTE) >= viajanteAntes - 8, "no máximo o peso de ouvir dizer, nunca o de ver");
        sim.fastForward(horas(sim, 24));
        assertTrue(sim.view().npcKnowledge(VIAJANTE).containsKey(FATO), "o cobrador contou ao viajante em até 1 dia");
        assertEquals("rumor", sim.view().npcKnowledge(VIAJANTE).get(FATO).certainty());
    }

    /** Sem cobrador perto (fora da cancela), furar não deixa opinião nem fato. */
    @Test
    void furarSemTestemunhaNaoDeixaRastro() {
        Simulation sim = naCancela();
        as(sim, 22);
        sim.applyNow(List.of(new etrava.sim.rules.Effect.NpcStatus("zz_cobrador_1", "away"),
                new etrava.sim.rules.Effect.NpcStatus("zz_cobrador_2", "away"),
                new etrava.sim.rules.Effect.NpcStatus(VIAJANTE, "away")));
        sim.stepPaused();
        int opiniao = sim.view().opinion(COBRADOR);

        assertNotNull(caminharAte(sim, MATO));
        sim.submit(new Command.Travel("alem_teste", etrava.sim.travel.Viagem.A_PE));
        List<SimEvent> eventos = sim.step();
        assertEquals(opiniao, sim.view().opinion(COBRADOR));
        assertFalse(sim.view().npcKnowledge(COBRADOR).containsKey(FATO));
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.type().equals("ato") && c.ref().equals("furou_pedagio")
                && c.text().contains("ninguém viu")));
        sim.fastForward(horas(sim, 24));
        assertFalse(sim.view().npcKnowledge(COBRADOR).containsKey(FATO), "sem testemunha, nada vira rumor");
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
        assertTrue(paga.view().npcKnowledge(COBRADOR).get(FATO) == null, "quem pagou não furou nada");

        Simulation furada = naCancela();
        as(furada, 22);
        assertNotNull(andarAte(furada, MATO));
        furada.submit(new Command.Travel("alem_teste", etrava.sim.travel.Viagem.A_PE));
        List<SimEvent> eventos = furada.step();
        assertEquals("trecho_mato_teste", furada.view().areaId(), "o perigo do mato interrompe a viagem");
        assertTrue(eventos.contains(new SimEvent.TravelEnded(null, true)));
        assertEquals(1, furada.stateWorld().enemies.size());
    }

    private static double distancia(Simulation sim, String npc) {
        ActorState x = sim.stateWorld().npcs.get(npc), p = sim.stateWorld().player;
        return Math.hypot(x.x - p.x, x.y - p.y);
    }
}
