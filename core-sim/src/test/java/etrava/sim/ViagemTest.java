package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.content.ContentDb;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.travel.Viagem;
import etrava.sim.world.Journey;
import etrava.sim.world.Lugares;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R1-05: viagem. Conteúdo: cópia do {@code content/} real mais {@code mundo_teste/} — a área
 * {@code beira_teste} (três saídas de viagem), o {@code trecho_teste} (onde o perigo põe o jogador),
 * os lugares {@code remoto} (revelado por fato) e {@code ermo} ({@code start}), as rotas
 * {@code rota_segura} (12 h, sem perigo), {@code rota_perigosa} (6 h, perigo certo salvo com
 * {@code protecao_teste}) e {@code rota_longa} (2 × 10 h), o perigo e o encontro de teste.
 */
class ViagemTest {
    private static final String REMOTO = "remoto", ERMO = "ermo", POSTO = "posto_encruzilhada";
    private static final String BEIRA = "beira_teste", TRECHO = "trecho_teste";

    @TempDir static Path temp;
    private static ContentDb real;
    private static ContentDb mundo;

    @BeforeAll
    static void montar() throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve("content");
        copiar(origem, copia);
        Path extra = Path.of(ViagemTest.class.getResource("/mundo_teste").toURI());
        for (String f : List.of("world/locations/remoto.yaml", "world/locations/ermo.yaml", "facts/remoto.yaml",
                "world/routes/teste.yaml", "world/dangers/teste.yaml", "encounters/teste.yaml")) {
            Files.createDirectories(copia.resolve(f).getParent());
            Files.copy(extra.resolve(f), copia.resolve(f));
        }
        for (String f : List.of("areas/remoto_area.yaml", "areas/viagem_areas.yaml")) {
            Files.writeString(copia.resolve("areas/areas.yaml"), Files.readString(extra.resolve(f)),
                    StandardOpenOption.APPEND);
        }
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

    /** Partida nova, já na beira da estrada de teste. */
    private static Simulation naBeira() {
        Simulation sim = Simulation.newGame(mundo, 7, null);
        sim.submit(new Command.EnterArea(BEIRA, null));
        sim.step();
        assertEquals(BEIRA, sim.view().areaId());
        return sim;
    }

    /** Põe o jogador em cima da saída {@code spot} da área carregada. */
    private static void naSaida(Simulation sim, String spot) {
        Point p = sim.area().spots().get(spot);
        sim.stateWorld().player.x = p.x();
        sim.stateWorld().player.y = p.y();
    }

    private static void saber(Simulation sim, String fato) {
        sim.applyNow(List.of(new Effect.Learn("player", fato, null, "heard")));
        sim.stepPaused();
    }

    private static <T extends SimEvent> List<T> doTipo(List<SimEvent> eventos, Class<T> tipo) {
        List<T> r = new ArrayList<>();
        for (SimEvent e : eventos) if (tipo.isInstance(e)) r.add(tipo.cast(e));
        return r;
    }

    private static List<SimEvent> viajar(Simulation sim, String destino) {
        sim.submit(new Command.Travel(destino, Viagem.A_PE));
        return sim.step();
    }

    /** Anda até a saída {@code spot} e devolve o {@code TravelOffered} que ela der (ou null). */
    private static SimEvent.TravelOffered andarAte(Simulation sim, String spot) {
        Point p = sim.area().spots().get(spot);
        // começa a poucos metros, do lado de dentro do mapa, e anda até o ponto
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
            List<SimEvent.TravelOffered> ofertas = doTipo(sim.step(), SimEvent.TravelOffered.class);
            if (!ofertas.isEmpty()) return ofertas.get(0);
        }
        return null;
    }

    @Test
    void conteudoDeTesteCarregaSemProblemasNovos() {
        assertEquals(real.problems(), mundo.problems());
        // as rotas do conteúdo real (hoje só a estrada do cobre, R5-14) vêm antes das de teste
        List<String> esperadas = new java.util.ArrayList<>(real.routes().keySet());
        esperadas.addAll(List.of("rota_segura", "rota_perigosa", "rota_longa"));
        assertEquals(esperadas, List.copyOf(mundo.routes().keySet()));
        assertNotNull(mundo.dangers().get("perigo_teste"));
        assertNotNull(mundo.area(TRECHO));
        assertTrue(real.routes().keySet().stream().allMatch(r -> r.startsWith("estrada_do_cobre")),
                "o conteúdo real só tem a rota da estrada do cobre (R5-14)");
    }

    /** M6: a saída de viagem oferece só os lugares conhecidos das rotas que saem dela, e não troca de área. */
    @Test
    void saidaDeViagemOfereceSoLugaresConhecidos() {
        Simulation sim = naBeira();
        long antes = sim.view().clock().tick();
        SimEvent.TravelOffered oferta = andarAte(sim, "estrada_norte");
        assertNotNull(oferta);
        assertEquals(new SimEvent.TravelOffered("estrada_norte", List.of()), oferta, "remoto ainda é desconhecido");
        assertEquals(BEIRA, sim.view().areaId());
        assertNull(sim.stateWorld().journey);
        assertTrue(sim.view().clock().tick() - antes < sim.view().clock().ticksPerHour(), "oferecer não gasta horas");

        saber(sim, "remoto_existe");
        assertEquals(List.of(REMOTO), andarAte(sim, "estrada_norte").destinos());
        // a rota longa passa pelo remoto e vai ao ermo (start)
        assertEquals(List.of(REMOTO, ERMO), andarAte(sim, "encruzilhada").destinos());
        assertEquals(List.of(ERMO), andarAte(sim, "estrada_sul").destinos());
        assertEquals(BEIRA, sim.view().areaId());
    }

    /** ET-02: destino desconhecido (ou inexistente) é recusado; nada anda. */
    @Test
    void destinoDesconhecidoRecusado() {
        Simulation sim = naBeira();
        naSaida(sim, "estrada_norte");
        String hash = sim.stateHash();
        long tick = sim.view().clock().tick();
        List<SimEvent> eventos = viajar(sim, REMOTO);
        assertEquals(List.of(new SimEvent.Refused("viagem.desconhecido")), doTipo(eventos, SimEvent.Refused.class));
        assertTrue(doTipo(eventos, SimEvent.TravelEnded.class).isEmpty());
        assertEquals(BEIRA, sim.view().areaId());
        assertNull(sim.stateWorld().journey);
        assertEquals(tick + 1, sim.view().clock().tick(), "só o tick do passo; nenhuma hora de estrada");
        assertEquals(List.of(new SimEvent.Refused("viagem.desconhecido")),
                doTipo(viajar(sim, "nao_existe"), SimEvent.Refused.class));
        assertFalse(hash.isEmpty());
    }

    /**
     * ET-01: 12 h de viagem = 12 h de {@code fastForward} parado. Mesma crônica (a viagem tem só uma
     * entrada a mais, a última: {@code jogador.area} da chegada) e mesmo estado, descontando
     * exatamente: {@code meta.area}; {@code player.area}, {@code player.x}, {@code player.y};
     * {@code journey}; as flags {@code visitou.remoto_casa} e {@code visitou.local.remoto} que a
     * chegada grava; e aquela entrada da crônica. Todo o resto (relógio, fluxos de sorteio, NPCs,
     * arcos, conhecimento, rumores, fome, fôlego) tem de ser igual.
     */
    @Test
    void et01ViagemIgualAAvancoParado() {
        Simulation viagem = naBeira(), parado = naBeira();
        for (Simulation s : List.of(viagem, parado)) {
            saber(s, "remoto_existe");
            naSaida(s, "estrada_norte");
        }
        assertEquals(viagem.stateHash(), parado.stateHash());
        long tph = viagem.view().clock().ticksPerHour();
        long inicio = viagem.view().clock().tick();

        long t0 = System.nanoTime();
        List<SimEvent> eventos = viajar(viagem, REMOTO);
        long parede = System.nanoTime() - t0;
        long horas = (viagem.view().clock().tick() - inicio) / tph;
        assertEquals(12 * tph, viagem.view().clock().tick() - inicio, "12 h de dia, sem carga: 12 h exatas");
        long t1 = System.nanoTime();
        parado.fastForward(12 * tph);
        long paredeParado = System.nanoTime() - t1;
        System.out.printf("ET-01: %d h simuladas; viagem %.1f ms, fastForward %.1f ms%n",
                horas, parede / 1e6, paredeParado / 1e6);

        assertEquals("remoto_casa", viagem.view().areaId());
        assertNull(viagem.stateWorld().journey);
        assertEquals(List.of(new SimEvent.TravelEnded(REMOTO, false)), doTipo(eventos, SimEvent.TravelEnded.class));
        assertEquals(1, doTipo(eventos, SimEvent.AreaChanged.class).size());
        assertEquals(12, doTipo(eventos, SimEvent.TravelProgress.class).size(), "um passo por hora");
        assertEquals(new SimEvent.TravelProgress(0, 12.0, 12.0, null),
                doTipo(eventos, SimEvent.TravelProgress.class).get(11));
        assertFalse(viagem.view().flag(Viagem.EXAUSTO), "12 h não passam do limite de 16");
        assertEquals(parado.view().clock().tick(), viagem.view().clock().tick());

        // a crônica: a da viagem é a do avanço parado mais a chegada
        List<etrava.sim.world.ChronicleEntry> cronV = viagem.stateWorld().chronicle, cronP = parado.stateWorld().chronicle;
        assertEquals(cronP.size() + 1, cronV.size());
        assertEquals(cronP, cronV.subList(0, cronP.size()));
        assertEquals("jogador.area", cronV.get(cronV.size() - 1).type());

        // R1-06: chegar fora da comarca abre o Cap. II para o jogador; é efeito da chegada
        assertEquals("cap1", parado.stateWorld().playerChapter);
        assertEquals("cap2", viagem.stateWorld().playerChapter);
        assertEquals(semChegada(parado), semChegada(viagem));
    }

    /** O estado em JSON sem o que a chegada muda (ver ET-01). */
    private static JsonNode semChegada(Simulation sim) {
        ObjectNode j = SaveGame.toJson(sim.stateWorld());
        ((ObjectNode) j.get("meta")).remove("area");
        ((ObjectNode) j.get("player")).remove(List.of("area", "x", "y"));
        j.remove("journey");
        j.remove("playerChapter");
        ((ObjectNode) j.get("flags")).remove(List.of("visitou.remoto_casa", Lugares.VISITADO + REMOTO, "esteve_fora")); // R7-01: a chegada fora da comarca põe esteve_fora
        if (j.has("vars")) ((ObjectNode) j.get("vars")).remove("saiu_da_comarca");
        ArrayNode cronica = (ArrayNode) j.get("chronicle");
        for (Iterator<JsonNode> it = cronica.iterator(); it.hasNext(); ) {
            JsonNode c = it.next();
            if ("jogador.area".equals(c.path("type").asText()) && "remoto_casa".equals(c.path("ref").asText())) it.remove();
        }
        return j;
    }

    /**
     * M8/M9: o perigo para a viagem na área {@code place}, com os inimigos; {@code journey} fica com
     * as horas andadas; salvar ali e carregar continua igual; {@code Travel} com o mesmo destino retoma.
     */
    @Test
    void encontroNaEstradaInterrompeERetoma(@TempDir Path pasta) throws Exception {
        Simulation sim = naBeira();
        naSaida(sim, "estrada_sul");
        long tph = sim.view().clock().ticksPerHour(), inicio = sim.view().clock().tick();
        List<SimEvent> eventos = viajar(sim, ERMO);
        assertEquals(TRECHO, sim.view().areaId(), "o perigo põe o jogador no trecho de estrada");
        assertEquals(inicio + tph, sim.view().clock().tick(), "parou no fim da primeira hora");
        assertEquals(new Journey("rota_perigosa", 0, 1.0, Viagem.A_PE), sim.stateWorld().journey);
        assertEquals(List.of(new SimEvent.TravelEnded(null, true)), doTipo(eventos, SimEvent.TravelEnded.class));
        assertEquals(List.of(new SimEvent.EnemiesAppeared("emboscada_teste", 1)),
                doTipo(eventos, SimEvent.EnemiesAppeared.class));
        assertTrue(sim.stateWorld().fluxos.estados().containsKey(Viagem.FLUXO), "o sorteio é do fluxo viagem");
        assertEquals(1, sim.stateWorld().enemies.size());
        // o lobo surge a uns 12 m; perto dele, é luta
        sim.stateWorld().player.x = sim.stateWorld().enemies.get(0).x;
        sim.stateWorld().player.y = sim.stateWorld().enemies.get(0).y;
        assertTrue(sim.combat().inCombat());
        assertEquals(List.of(new SimEvent.Refused("combate.agora_nao")),
                doTipo(viajar(sim, ERMO), SimEvent.Refused.class), "não se retoma no meio da luta");

        // a luta acaba; a rota passa a ser protegida (o risco cai a zero)
        sim.stateWorld().enemies.clear();
        sim.applyNow(List.of(new Effect.SetVar("protecao_teste", 1)));
        sim.stepPaused();
        // as saídas do trecho oferecem seguir (o ermo) e voltar (o Posto)
        assertEquals(List.of(ERMO, POSTO), andarAte(sim, "estrada_norte").destinos());
        assertEquals(TRECHO, sim.view().areaId());

        Path arquivo = pasta.resolve("estrada.json");
        sim.save(arquivo, "2026-11-21T00:00:00Z");
        Simulation carregada = Simulation.load(mundo, arquivo);
        assertEquals(sim.stateHash(), carregada.stateHash());
        assertEquals(sim.stateWorld().journey, carregada.stateWorld().journey);

        long retomada = sim.view().clock().tick();
        List<SimEvent> fim = viajar(sim, ERMO), fimCarregada = viajar(carregada, ERMO);
        assertEquals(fim, fimCarregada);
        assertEquals(sim.stateHash(), carregada.stateHash());
        assertEquals(List.of(new SimEvent.TravelEnded(ERMO, false)), doTipo(fim, SimEvent.TravelEnded.class));
        assertEquals("ermo_casa", sim.view().areaId());
        assertNull(sim.stateWorld().journey);
        assertEquals(retomada + 5 * tph, sim.view().clock().tick(), "faltavam 5 das 6 horas");
    }

    /** Efeito {@code travel}: força a viagem pela mesma máquina; mais de 16 h na estrada chega exausto; dormir tira. */
    @Test
    void efeitoTravelEExaustao() {
        Simulation sim = naBeira();
        double folego = sim.combat().maxStamina();
        long inicio = sim.view().clock().tick(), tph = sim.view().clock().ticksPerHour();
        sim.applyNow(List.of(new Effect.Travel("rota_longa", ERMO)));
        List<SimEvent> eventos = sim.stepPaused();
        assertEquals(List.of(new SimEvent.TravelEnded(ERMO, false)), doTipo(eventos, SimEvent.TravelEnded.class));
        assertEquals("ermo_casa", sim.view().areaId());
        long horas = (sim.view().clock().tick() - inicio) / tph;
        assertTrue(horas >= 20, "dois trechos de 10 h, a noite pesa mais: " + horas);
        assertTrue(sim.view().flag(Viagem.EXAUSTO));
        assertEquals(folego * (1 - mundo.travel().exhaustedStaminaCut()), sim.combat().maxStamina(), 1e-9);
        assertTrue(sim.view().stamina() <= sim.combat().maxStamina() + 1e-9);

        sim.submit(new Command.Sleep());
        sim.step();
        assertFalse(sim.view().flag(Viagem.EXAUSTO), "dormir tira o cansaço");
        assertEquals(folego, sim.combat().maxStamina(), 1e-9);
        assertEquals(Combat.BASE_STAMINA + Combat.PER_VIGOR * sim.economy().skill("vigor"), folego, 1e-9);
    }
}
