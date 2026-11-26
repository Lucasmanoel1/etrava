package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.caravan.Caravanas;
import etrava.sim.content.CaravanDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.JobDef;
import etrava.sim.content.MerchantDef;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import etrava.sim.story.Story;
import etrava.sim.travel.Viagem;
import etrava.sim.world.CaravanState;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R3-01: o vocabulário e a máquina das caravanas. Conteúdo: cópia do {@code content/} real mais
 * {@code caravana/} (uma rota de dois trechos, quatro membros, dois extremos; e uma caravana de 50 % de
 * assalto para medir a proteção da rota). Nenhum dado de caravana mora no {@code content/} real.
 */
class CaravanaTest {
    private static final String C = "caravana_teste", ASSALTO = "caravana_assalto";
    private static final List<String> MEMBROS = List.of("zz_caravana_1", "zz_caravana_2", "zz_caravana_3", "zz_caravana_4");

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
        Path extra = Path.of(CaravanaTest.class.getResource("/caravana").toURI());
        for (String f : List.of("world/routes/caravana.yaml", "world/caravans/teste.yaml")) {
            Files.createDirectories(copia.resolve(f).getParent());
            Files.copy(extra.resolve(f), copia.resolve(f));
        }
        for (String f : List.of("world/locations/jogador.yaml", "world/routes/jogador.yaml", "world/dangers/jogador.yaml",
                "world/caravans/jogador.yaml", "encounters/jogador.yaml")) { // R3-05: com o jogador junto
            Files.createDirectories(copia.resolve(f).getParent());
            Files.copy(extra.resolve(f), copia.resolve(f));
        }
        Files.writeString(copia.resolve("areas/areas.yaml"), Files.readString(extra.resolve("areas/jogador_areas.yaml")),
                java.nio.file.StandardOpenOption.APPEND);
        for (String m : MEMBROS) {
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
                    """.formatted(m));
        }
        Files.createDirectories(copia.resolve("jobs"));
        Files.createDirectories(copia.resolve("merchants"));
        Files.writeString(copia.resolve("jobs/zz_guarda.yaml"), """
                - {id: zz_guarda, name: Guarda de teste, giver: zz_caravana_1, at: vila/praca, from: "06:00", to: "18:00", hours: trecho, pay: 4}
                """);
        Files.writeString(copia.resolve("merchants/zz_abastecido.yaml"), """
                - id: zz_abastecido
                  npc: zz_caravana_2
                  cash: 50
                  stock: [{item: pao, min: 1, max: 5}]
                  supply: {caravan: caravana_teste}
                """);
        Files.writeString(copia.resolve("economy.yaml"), "scarcity: {sal: 1.2}\n");
        real = ContentDb.load(origem);
        mundo = ContentDb.load(copia);
    }

    private static Simulation novo(long semente) {
        return Simulation.newGame(mundo, semente, null, Simulation.PACE_NORMAL);
    }

    private static boolean vale(Simulation sim, String yamlJson) throws Exception {
        Condition c = Rules.condition(new ObjectMapper().readTree(yamlJson));
        return new Story(sim.content(), sim.stateWorld(), (tick, interrompe, efeitos) -> {}).test(c, null);
    }

    private static long ate(Simulation sim, long tick) {
        sim.fastForward(tick - sim.stateWorld().clock.tick());
        return tick;
    }

    private static void membros(Simulation sim, String status, String conjunto) {
        World w = sim.stateWorld();
        for (String m : MEMBROS) {
            assertEquals(status, w.npcs.get(m).status, m);
            if (conjunto != null) assertEquals(conjunto, w.npcScheduleSet.get(m), m);
        }
    }

    @Test
    void vocabularioCarregaSemProblemasNovos() {
        assertEquals(real.problems(), mundo.problems());
        assertEquals(java.util.Set.of("caravana_sal"), real.caravans().keySet(), "R6-06: o content/ real tem só a caravana do sal");
        assertEquals(0.0, real.economy().k("sal"), "sem economy.yaml, k = 0");
        CaravanDef c = mundo.caravans().get(C);
        assertNotNull(c);
        assertEquals(List.of("lugar_a", "lugar_b"), c.endList());
        assertEquals(2, c.cycle().firstDay());
        assertEquals(4, c.cycle().stayHours());
        assertEquals(List.of("sal", "remedio"), c.cargoFor("lugar_b").tags());
        assertEquals(4, c.join().fare());
        assertEquals(1.2, mundo.economy().k("sal"));
        MerchantDef m = mundo.merchants().get("zz_abastecido");
        assertFalse(m.local());
        assertEquals(C, m.caravan());
        assertTrue(real.merchants().values().stream().filter(x -> !x.id().equals("entreposto")).allMatch(MerchantDef::local), "supply ausente = local");
        assertEquals("caravana_sal", real.merchants().get("entreposto").caravan(), "R6-17: o entreposto é abastecido pela caravana do sal");
        JobDef j = mundo.jobs().get("zz_guarda");
        assertTrue(j.porTrecho());
        assertTrue(j.wellFormed());
        assertEquals(java.util.Set.of("guarda_caravana"), real.jobs().values().stream().filter(JobDef::porTrecho).map(JobDef::id).collect(java.util.stream.Collectors.toSet()), "R6-17: o único trabalho por trecho");
    }

    @Test
    void caravanaDoSalNaoMexeNaComarca() {
        // R6-06: a caravana do sal anda desde o dia 3 (Cap. II em paralelo, D-165); Pedra-Mansa não sente preço por lugar
        Simulation sim = Simulation.newGame(real, 3, null, Simulation.PACE_NORMAL);
        sim.fastForward(3 * sim.stateWorld().clock.ticksPerDay());
        assertEquals(java.util.Set.of("caravana_sal"), sim.stateWorld().caravans.keySet());
        assertFalse(sim.stateWorld().priceModsLugar.containsKey("pedra_mansa"), "" + sim.stateWorld().priceModsLugar);
    }

    @Test
    void salQueChegaInteiroSobeAVariavel() {
        // D-166: o gancho `intact` da carga; só a chegada a Brasa-Velha (a volta ao Posto não tem carga para lá)
        Simulation sim = Simulation.newGame(real, 5, null, Simulation.PACE_NORMAL);
        sim.fastForward(20 * sim.stateWorld().clock.ticksPerDay());
        double inteiro = sim.stateWorld().vars.getOrDefault("sal_chegou_inteiro", 0.0);
        long intactas = sim.view().chronicle().stream().filter(c -> c.ref().equals("caravana_sal:intacta")).count();
        assertTrue(inteiro >= 1, "em 20 dias o sal chega inteiro ao menos uma vez");
        assertTrue(inteiro <= intactas && inteiro >= intactas / 2.0 - 1, inteiro + " de " + intactas + " chegadas intactas");
    }

    @Test
    void cicloCompletoEmTresDias() throws Exception {
        Simulation sim = novo(11);
        long tpd = sim.stateWorld().clock.ticksPerDay(), tph = sim.stateWorld().clock.ticksPerHour();
        long partida = tpd + 6 * tph; // dia 2, 06:00
        ate(sim, partida - tph);
        assertTrue(vale(sim, "{\"caravan\": {\"id\": \"" + C + "\", \"phase\": \"esperando\", \"at\": \"lugar_a\"}}"));
        assertFalse(vale(sim, "{\"caravan\": {\"id\": \"" + C + "\", \"phase\": \"viajando\"}}"));
        assertFalse(vale(sim, "{\"caravan\": {\"id\": \"nao_existe\"}}"));

        ate(sim, partida); // sai
        assertTrue(vale(sim, "{\"caravan\": {\"id\": \"" + C + "\", \"phase\": \"viajando\"}}"));
        membros(sim, "away", null);
        assertEquals(1.0, sim.stateWorld().caravans.get(C).carga.get("sal"));

        ate(sim, partida + 4 * tph); // ainda no estrada: 5 h de viagem
        assertEquals(CaravanState.VIAJANDO, sim.stateWorld().caravans.get(C).fase);
        assertEquals(1, sim.stateWorld().caravans.get(C).trecho, "no segundo trecho");
        membros(sim, "away", null);

        ate(sim, partida + 5 * tph); // chega a lugar_b
        assertTrue(vale(sim, "{\"caravan\": {\"id\": \"" + C + "\", \"phase\": \"parada\", \"at\": \"lugar_b\"}}"));
        membros(sim, "present", "lugar_b");
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.type().equals("caravana") && c.ref().equals(C + ":intacta")));

        ate(sim, partida + 9 * tph); // parada de 4 h e volta
        assertEquals(CaravanState.VIAJANDO, sim.stateWorld().caravans.get(C).fase);
        assertEquals("lugar_b", sim.stateWorld().caravans.get(C).lugar, "viajando: o lugar é de onde saiu");
        membros(sim, "away", null);

        ate(sim, partida + 14 * tph); // de volta a lugar_a, dentro dos 3 dias
        assertTrue(partida + 14 * tph < 3 * tpd + tpd);
        assertTrue(vale(sim, "{\"caravan\": {\"id\": \"" + C + "\", \"phase\": \"parada\", \"at\": \"lugar_a\"}}"));
        membros(sim, "present", "lugar_a");
        assertEquals(2, sim.stateWorld().caravans.get(C).viagens);
        assertEquals(0, sim.stateWorld().caravans.get(C).roubadas);
    }

    @Test
    void saveNoMeioDaViagemDaOMesmoHash() throws Exception {
        Simulation a = novo(5);
        long tpd = a.stateWorld().clock.ticksPerDay(), tph = a.stateWorld().clock.ticksPerHour();
        ate(a, tpd + 8 * tph); // 2 h depois de partir
        assertEquals(CaravanState.VIAJANDO, a.stateWorld().caravans.get(C).fase);
        Path arquivo = temp.resolve("meio.json");
        a.save(arquivo, "t");
        Simulation b = Simulation.load(mundo, arquivo);
        assertEquals(a.stateHash(), b.stateHash());
        CaravanState sb = b.stateWorld().caravans.get(C);
        assertEquals(CaravanState.VIAJANDO, sb.fase);
        assertEquals(a.stateWorld().caravans.get(C).horasRestantes, sb.horasRestantes);
        assertEquals(a.stateWorld().caravans.get(C).carga, sb.carga);
        a.fastForward(2 * tpd);
        b.fastForward(2 * tpd);
        assertEquals(a.stateHash(), b.stateHash());
    }

    @Test
    void saveSemCaravanaCarregaComPadrao() throws Exception {
        Simulation sim = Simulation.newGame(real, 9, null, Simulation.PACE_NORMAL);
        Path arquivo = temp.resolve("sem.json");
        sim.save(arquivo, "t");
        Simulation volta = Simulation.load(real, arquivo);
        assertTrue(volta.stateWorld().caravans.isEmpty());
        assertTrue(volta.stateWorld().priceModsLugar.isEmpty());
        assertEquals(sim.stateHash(), volta.stateHash());
    }

    @Test
    void priceModsLugarEPerdidaVoltamDoSave() throws Exception {
        Simulation sim = novo(2);
        World w = sim.stateWorld();
        w.priceModsLugar.computeIfAbsent("lugar_b", k -> new java.util.TreeMap<>()).put("sal", 1.5);
        CaravanState c = new CaravanState();
        c.fase = CaravanState.PERDIDA;
        c.lugar = "lugar_a";
        c.saiNoTick = 12345;
        c.viagens = 3;
        c.roubadas = 1;
        w.caravans.put(C, c);
        Path arquivo = temp.resolve("campos.json");
        sim.save(arquivo, "t");
        Simulation volta = Simulation.load(mundo, arquivo);
        assertEquals(1.5, volta.stateWorld().priceModsLugar.get("lugar_b").get("sal"));
        CaravanState lido = volta.stateWorld().caravans.get(C);
        assertEquals(CaravanState.PERDIDA, lido.fase);
        assertEquals(12345, lido.saiNoTick);
        assertEquals(3, lido.viagens);
        assertEquals(1, lido.roubadas);
        assertEquals(sim.stateHash(), volta.stateHash());
    }

    /** Roda a caravana de 50 % até 200 viagens e devolve a fração de viagens com assalto. */
    private double taxaDeAssalto(double protecao, long semente) {
        Simulation sim = novo(semente);
        sim.stateWorld().vars.put(Caravanas.PROTECAO, protecao);
        long dia = sim.stateWorld().clock.ticksPerDay();
        for (int d = 0; d < 120; d++) {
            CaravanState s = sim.stateWorld().caravans.get(ASSALTO);
            if (s != null && s.viagens >= 200) break;
            sim.fastForward(dia);
        }
        CaravanState s = sim.stateWorld().caravans.get(ASSALTO);
        assertTrue(s.viagens >= 200, "só fez " + s.viagens + " viagens");
        return (double) s.roubadas / s.viagens;
    }

    @Test
    void protecaoDaRotaReduzOAssaltoPertoDeUmQuarto() {
        double sem = taxaDeAssalto(0, 1), com = taxaDeAssalto(1, 1);
        System.out.printf("taxa de assalto: protecao 0 = %.4f, protecao 1 = %.4f, razao = %.4f%n", sem, com, com / sem);
        // p = 0,5 × (1 − 0,75 × proteção): 0,50 contra 0,125 → razão esperada 0,25
        assertTrue(sem > 0.4 && sem < 0.6, "sem proteção: " + sem);
        assertTrue(com / sem >= 0.18 && com / sem <= 0.34, "razão fora da faixa: " + com / sem);
    }

    // ---------------------------------------------------------------- R3-05: com o jogador junto

    private static final String CJ = "caravana_cj", CJ_ASSALTO = "caravana_cj_assalto";

    /** Partida nova no cais de origem, com dinheiro, às 05:00 do dia 2 (a caravana sai às 06:00). */
    private static Simulation noCais(long semente) {
        Simulation sim = Simulation.newGame(mundo, semente, "cj_a_area", Simulation.PACE_NORMAL);
        sim.stateWorld().moedas.put("cobre", 20);
        long tpd = sim.stateWorld().clock.ticksPerDay(), tph = sim.stateWorld().clock.ticksPerHour();
        ate(sim, tpd + 5 * tph);
        sim.stateWorld().hunger = 0; // com fome o trabalho rende metade
        assertEquals("cj_a_area", sim.view().areaId());
        return sim;
    }

    private static List<SimEvent> ir(Simulation sim, String destino, String modo) {
        sim.submit(new Command.Travel(destino, modo));
        return sim.step();
    }

    private static <T extends SimEvent> List<T> doTipo(List<SimEvent> eventos, Class<T> tipo) {
        return eventos.stream().filter(tipo::isInstance).map(tipo::cast).toList();
    }

    @Test
    void idaEVoltaPagandoALevaComACaravana() {
        Simulation sim = noCais(21);
        long tph = sim.stateWorld().clock.ticksPerHour();
        long antes = sim.stateWorld().clock.tick();
        List<SimEvent> ida = ir(sim, "cj_b", Viagem.CARAVANA + CJ);
        assertEquals(16, sim.stateWorld().dinheiro(), "a passagem (4) é cobrada na partida");
        assertEquals("cj_b_area", sim.view().areaId());
        assertNull(sim.stateWorld().journey);
        assertEquals(antes + 5 * tph, sim.stateWorld().clock.tick(), "1 h de espera + 4 h de rota, a hora de chegada da caravana");
        assertEquals(CaravanState.PARADA, sim.stateWorld().caravans.get(CJ).fase);
        assertEquals("cj_b", sim.stateWorld().caravans.get(CJ).lugar);
        assertEquals(List.of(new SimEvent.TravelEnded("cj_b", false)), doTipo(ida, SimEvent.TravelEnded.class));
        assertTrue(doTipo(ida, SimEvent.TravelProgress.class).size() >= 4, "o progresso segue as horas da caravana");
        assertTrue(doTipo(ida, SimEvent.Refused.class).isEmpty());

        // volta: a caravana fica 4 h parada e depois espera no extremo; o jogador vai quando ela está para sair
        ate(sim, sim.stateWorld().caravans.get(CJ).saiNoTick - tph); // 1 h antes de sair (ainda parada)
        assertEquals(CaravanState.PARADA, sim.stateWorld().caravans.get(CJ).fase);
        List<SimEvent> volta = ir(sim, "cj_a", Viagem.CARAVANA + CJ);
        assertEquals(12, sim.stateWorld().dinheiro());
        assertEquals("cj_a_area", sim.view().areaId());
        assertEquals(List.of(new SimEvent.TravelEnded("cj_a", false)), doTipo(volta, SimEvent.TravelEnded.class));
        assertEquals("cj_a", sim.stateWorld().caravans.get(CJ).lugar);
        assertEquals(2, sim.stateWorld().caravans.get(CJ).viagens);
    }

    @Test
    void idaTrabalhandoPagaNaChegada() {
        Simulation sim = noCais(22);
        long tph = sim.stateWorld().clock.ticksPerHour();
        long antes = sim.stateWorld().clock.tick();
        List<SimEvent> ida = ir(sim, "cj_b", Viagem.CARAVANA + CJ + ":trabalho");
        assertEquals(24, sim.stateWorld().dinheiro(), "não paga a passagem e recebe o pagamento (4) do trabalho");
        assertEquals("cj_b_area", sim.view().areaId());
        List<SimEvent.JobFinished> pagos = doTipo(ida, SimEvent.JobFinished.class);
        assertEquals(1, pagos.size());
        assertEquals("zz_guarda", pagos.get(0).jobId());
        assertEquals(4, pagos.get(0).hours(), 1e-9, "as horas do trabalho são as da viagem");
        assertEquals(4, pagos.get(0).pay());
        assertFalse(pagos.get(0).interrupted());
        assertEquals(antes + 5 * tph, sim.stateWorld().clock.tick());
    }

    @Test
    void semDinheiroTrabalhaAPassagemEPagandoSemDinheiroERecusado() {
        Simulation sim = noCais(23);
        sim.stateWorld().moedas.put("cobre", 1);
        ir(sim, "cj_b", Viagem.CARAVANA + CJ); // sem dinheiro, com trabalho: vai trabalhando
        assertEquals(5, sim.stateWorld().dinheiro());
        assertEquals("cj_b_area", sim.view().areaId());
    }

    @Test
    void recusaQuandoACaravanaNaoEstaOuSaiEmMaisDeUmaHora() {
        Simulation sim = Simulation.newGame(mundo, 24, "cj_a_area", Simulation.PACE_NORMAL);
        sim.stateWorld().moedas.put("cobre", 20);
        long tpd = sim.stateWorld().clock.ticksPerDay(), tph = sim.stateWorld().clock.ticksPerHour();
        List<SimEvent> cedo = ir(sim, "cj_b", Viagem.CARAVANA + CJ); // dia 1: nem existe ainda
        assertEquals(List.of(new SimEvent.Refused("viagem.caravana_nao_esta")), doTipo(cedo, SimEvent.Refused.class));
        ate(sim, tpd + 3 * tph); // 3 h antes de sair
        List<SimEvent> longe = ir(sim, "cj_b", Viagem.CARAVANA + CJ);
        assertEquals(List.of(new SimEvent.Refused("viagem.caravana_nao_esta")), doTipo(longe, SimEvent.Refused.class));
        assertEquals(20, sim.stateWorld().dinheiro());
        assertEquals("cj_a_area", sim.view().areaId());
        assertEquals(tpd + 3 * tph, sim.stateWorld().clock.tick(), 1, "recusar não gasta tempo (só o tique do passo)");
        List<SimEvent> desconhecida = ir(sim, "cj_b", Viagem.CARAVANA + "nao_existe");
        assertEquals(List.of(new SimEvent.Refused("viagem.caravana_nao_esta")), doTipo(desconhecida, SimEvent.Refused.class));
        ate(sim, tpd + 5 * tph); // 1 h antes: aceita
        assertTrue(doTipo(ir(sim, "cj_b", Viagem.CARAVANA + CJ), SimEvent.Refused.class).isEmpty());
        assertEquals("cj_b_area", sim.view().areaId());
    }

    @Test
    void assaltoComOJogadorJuntoViraEncontroNoTrecho() {
        Simulation sim = noCais(25);
        List<SimEvent> ida = ir(sim, "cj_b", Viagem.CARAVANA + CJ_ASSALTO);
        assertEquals("cj_trecho", sim.view().areaId(), "o jogador cai na área do perigo");
        assertFalse(sim.view().enemies().isEmpty(), "com os inimigos do encontro");
        assertEquals(2, sim.view().enemies().size());
        assertNotNull(sim.stateWorld().journey, "a viagem fica guardada para seguir ou voltar");
        assertEquals("rota_cj", sim.stateWorld().journey.route());
        assertEquals(1, sim.stateWorld().journey.leg());
        assertEquals(1, doTipo(ida, SimEvent.TravelEnded.class).size());
        assertTrue(doTipo(ida, SimEvent.TravelEnded.class).get(0).interrupted());
        assertEquals(1, sim.stateWorld().caravans.get(CJ_ASSALTO).roubadas);
        assertEquals(List.of(), doTipo(ida, SimEvent.Refused.class));
    }

    @Test
    void jornadaSegueOEstadoDaCaravana() {
        Simulation sim = noCais(26);
        List<SimEvent.TravelProgress> passos = doTipo(ir(sim, "cj_b", Viagem.CARAVANA + CJ), SimEvent.TravelProgress.class);
        // dois trechos de 2 h, uma hora por passo: os mesmos trechos e horas da caravana
        assertEquals(List.of(0, 0, 1, 1), passos.stream().map(SimEvent.TravelProgress::leg).toList());
        assertEquals(List.of(0.0, 1.0, 2.0, 3.0), passos.stream().map(SimEvent.TravelProgress::hoursDone).toList());
        assertTrue(passos.stream().allMatch(p -> p.hoursTotal() == 4.0));
    }

    @Test
    void saveNoMeioDaViagemComCaravanaDaOMesmoHash() throws Exception {
        Simulation a = noCais(27);
        ir(a, "cj_b", Viagem.CARAVANA + CJ_ASSALTO); // para na emboscada, com journey e inimigos
        Path arquivo = temp.resolve("com_jogador.json");
        a.save(arquivo, "t");
        Simulation b = Simulation.load(mundo, arquivo);
        assertEquals(a.stateHash(), b.stateHash());
        assertEquals(a.stateWorld().journey, b.stateWorld().journey);
        a.fastForward(2 * a.stateWorld().clock.ticksPerDay());
        b.fastForward(2 * b.stateWorld().clock.ticksPerDay());
        assertEquals(a.stateHash(), b.stateHash());
    }

    @Test
    void guardasEProtecaoNaFormula() {
        Simulation sim = novo(1);
        Caravanas maquina = new Caravanas(mundo, sim.stateWorld(), new Story(mundo, sim.stateWorld(), (t, i, e) -> {}),
                (tipo, ref, texto) -> {});
        CaravanDef def = mundo.caravans().get(ASSALTO);
        assertEquals(0.5, maquina.chanceDeAssalto(def), 1e-9);
        sim.stateWorld().vars.put(Caravanas.PROTECAO, 1.0);
        assertEquals(0.125, maquina.chanceDeAssalto(def), 1e-9);
        sim.stateWorld().vars.put(Caravanas.PROTECAO, 7.0); // fora da faixa: limitada a 1
        assertEquals(0.125, maquina.chanceDeAssalto(def), 1e-9);
        CaravanDef guardada = new CaravanDef(def.id(), def.name(), def.owner(), def.route(), def.ends(), def.cycle(),
                def.members(), 4, def.cargo(), def.risk(), def.join());
        sim.stateWorld().vars.put(Caravanas.PROTECAO, 0.0);
        assertEquals(0.25, maquina.chanceDeAssalto(guardada), 1e-9); // 1 / (1 + 0,25 × 4) = 0,5
        assertNull(sim.stateWorld().caravans.get("nao_existe"));
    }
}
