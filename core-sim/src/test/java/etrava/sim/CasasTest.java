package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.CasaDef;
import etrava.sim.content.ContentDb;
import etrava.sim.nav.Pathfinder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** D-239: casas de gente — quem abre, quem não abre, até onde se vai e como se é posto para fora. */
class CasasTest {
    private static final String RUA = "fornal_lanternas";
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    /** Uma partida na rua, no dia 1 (segunda), à hora dada. */
    private static Simulation as(double hora) {
        Simulation sim = Simulation.newGame(content, 5, RUA);
        var c = sim.view().clock();
        long agora = c.tick() % c.ticksPerDay(), alvo = Math.round(hora * c.ticksPerHour());
        sim.fastForward(Math.floorMod(alvo - agora, c.ticksPerDay()));
        return sim;
    }

    private static List<SimEvent> passos(Simulation sim, int n) {
        List<SimEvent> ev = new ArrayList<>();
        for (int i = 0; i < n; i++) ev.addAll(sim.step());
        return ev;
    }

    /** Vai até a porta da casa e devolve o que aconteceu até entrar ou a porta responder. */
    private static List<SimEvent> bater(Simulation sim, String casa) {
        CasaDef c = content.casas().get(casa);
        var p = sim.area().spots().get(c.pontoDaPorta());
        sim.submit(new Command.Teleport(p.x(), p.y() + 2.2));
        passos(sim, 2);
        sim.submit(new Command.MoveTo(p.x(), p.y()));
        List<SimEvent> ev = new ArrayList<>();
        for (int i = 0; i < 200 && sim.view().areaId().equals(RUA); i++) {
            ev.addAll(sim.step());
            if (ev.stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu)) break;
        }
        return ev;
    }

    private static boolean dentro(Simulation sim, String casa) {
        return content.casas().get(casa).area().equals(sim.view().areaId());
    }

    private static void ir(Simulation sim, double x, double y) { sim.submit(new Command.Teleport(x, y)); }

    @Test
    void aLavadeiraAbreDeDiaENaoANoite() {
        Simulation dia = as(9);
        List<SimEvent> ev = bater(dia, "ln_varal");
        assertTrue(dentro(dia, "ln_varal"));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.AmbientLine l && "marga_wenk".equals(l.npcId())), "ela diz algo a quem entra");
        Simulation noite = as(20.5);
        ev = bater(noite, "ln_varal");
        assertFalse(entrou(noite), "à noite não recebe");
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu p && "marga_wenk".equals(p.npcId())));
        Simulation tarde = as(23);
        ev = bater(tarde, "ln_varal");
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu p && p.npcId() == null), "dormindo, ninguém fala");
    }

    private static boolean entrou(Simulation sim) { return !RUA.equals(sim.view().areaId()); }

    @Test
    void aPortaRespondeUmaVezAteOJogadorSeAfastar() {
        Simulation sim = as(10);
        bater(sim, "ln_vidraceiro");
        assertFalse(entrou(sim));
        sim.submit(new Command.MoveDir(1, 0));
        assertTrue(passos(sim, 5).stream().noneMatch(e -> e instanceof SimEvent.PortaRespondeu));
        sim.submit(new Command.MoveDir(0, 0));
        assertTrue(bater(sim, "ln_vidraceiro").stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu), "voltou e bateu de novo");
    }

    @Test
    void cumprimentarTodoDiaAbreAPortaDoVidraceiro() {
        Simulation sim = as(18);
        for (int d = 0; d < 4; d++) {
            var npc = sim.stateWorld().npcs.get("anton_grau");
            assertEquals(RUA, npc.areaId);
            ir(sim, npc.x + 0.8, npc.y);
            passos(sim, 2);
            int antes = sim.view().opinion("anton_grau");
            sim.submit(new Command.Talk("anton_grau"));
            sim.step();
            sim.submit(new Command.Talk("anton_grau")); // insistir no mesmo dia não conta
            sim.step();
            assertEquals(antes + 1, sim.view().opinion("anton_grau"));
            sim.fastForward(sim.view().clock().ticksPerDay());
        }
        sim.fastForward(16 * sim.view().clock().ticksPerHour()); // dez da manhã
        bater(sim, "ln_vidraceiro");
        assertTrue(dentro(sim, "ln_vidraceiro"));
    }

    @Test
    void passarDoLencolAvisaEDepoisExpulsa(@TempDir Path pasta) throws Exception {
        Simulation sim = as(9);
        bater(sim, "ln_varal");
        int antes = sim.view().opinion("marga_wenk");
        ir(sim, 4.0, 7.2);
        assertTrue(passos(sim, 3).stream().anyMatch(e -> e instanceof SimEvent.AmbientLine), "avisa primeiro");
        ir(sim, 5.5, 3.5);
        passos(sim, 300);
        assertTrue(dentro(sim, "ln_varal"), "quem recua a tempo fica");
        Path save = pasta.resolve("casa.save"); // a visita inteira vai no save
        sim.save(save, "2026-12-25");
        Simulation outra = Simulation.load(content, save);
        for (Simulation s : List.of(sim, outra)) {
            ir(s, 4.0, 7.2);
            assertTrue(passos(s, 3).stream().anyMatch(e -> e instanceof SimEvent.PostoParaFora p && !p.semRancor()), "a segunda vez é a última");
            assertEquals(RUA, s.view().areaId());
            assertEquals(antes - 6, s.view().opinion("marga_wenk"));
        }
        assertEquals(sim.stateHash(), outra.stateHash());
        bater(sim, "ln_varal");
        assertFalse(entrou(sim), "hoje não abre mais");
        sim.fastForward(sim.view().clock().ticksPerDay());
        bater(sim, "ln_varal");
        assertTrue(dentro(sim, "ln_varal"), "amanhã já passou");
    }

    @Test
    void ficarParadoNoReservadoTambemExpulsa() {
        Simulation sim = as(9);
        bater(sim, "ln_varal");
        ir(sim, 4.0, 7.2);
        assertTrue(passos(sim, 190).stream().anyMatch(e -> e instanceof SimEvent.PostoParaFora));
    }

    @Test
    void aVisitaAcabaSemRancor() {
        Simulation sim = as(9);
        bater(sim, "ln_varal");
        int antes = sim.view().opinion("marga_wenk");
        sim.submit(new Command.Wait(2));
        assertTrue(passos(sim, 700).stream().anyMatch(e -> e instanceof SimEvent.PostoParaFora p && p.semRancor()));
        assertEquals(antes, sim.view().opinion("marga_wenk"));
        assertFalse(sim.stateWorld().vars.keySet().stream().anyMatch(k -> k.startsWith("casa.")), "não sobra nada da visita no save");
    }

    @Test
    void quemEntraNoPoraoVazioEAchado() {
        Simulation sim = as(18.2);
        assertEquals(RUA, sim.view().npcArea("nadia_fenn"));
        bater(sim, "ln_porao");
        assertTrue(dentro(sim, "ln_porao"), "a porta não tem fechadura");
        List<SimEvent> ev = new ArrayList<>();
        int limite = (int) sim.view().clock().ticksPerHour();
        for (int i = 0; i < limite && ev.stream().noneMatch(e -> e instanceof SimEvent.PostoParaFora); i++) ev.addAll(sim.step());
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.DeedSeen d && "invasao".equals(d.deedId())));
        assertEquals(RUA, sim.view().areaId());
        assertTrue(sim.view().memories("nadia_fenn").stream().anyMatch(m -> "invasao".equals(m.type())));
        assertTrue(sim.view().opinion("nadia_fenn") <= -20);
    }

    @Test
    void levarOQueEDosOutrosNaFrenteDoDonoAcabaAVisita() {
        Simulation sim = as(15);
        bater(sim, "ln_turnos");
        assertTrue(dentro(sim, "ln_turnos"));
        var bau = sim.area().spots().get("bau");
        ir(sim, bau.x(), bau.y());
        sim.step();
        sim.submit(new Command.OpenContainer("bau_turnos"));
        passos(sim, 2);
        sim.submit(new Command.TakeItem("cerveja"));
        sim.step();
        sim.submit(new Command.CloseTrade());
        assertTrue(passos(sim, 5).stream().anyMatch(e -> e instanceof SimEvent.PostoParaFora p && "karl_moss".equals(p.npcId())));
    }

    @Test
    void aCasaSemInteriorSoResponde() {
        Simulation sim = as(10);
        assertTrue(bater(sim, "ln_andaime_largo").stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu));
        assertFalse(entrou(sim));
        assertTrue(sim.openExits().stream().anyMatch(x -> "casa_5".equals(x.spot())), "a porta aparece sob o cursor");
    }

    @Test
    void quemMoraTemOQueDizerETodoPontoDaCasaSeAlcanca() {
        for (CasaDef casa : content.casas().values()) {
            for (String id : casa.gente()) assertTrue(content.npcs().get(id).dialogue() != null || content.npcs().get(id).falaList().size() >= 6, id + " fala pouco");
            if (casa.area() == null) continue;
            var area = content.area(casa.area());
            var nav = area.buildNavGrid(content.props());
            var de = area.spawns().get("porta");
            for (var p : area.spots().entrySet()) {
                var fim = Pathfinder.findPath(nav, de.x(), de.y(), p.getValue().x(), p.getValue().y());
                assertTrue(!fim.isEmpty() && Math.hypot(fim.getLast().x() - p.getValue().x(), fim.getLast().y() - p.getValue().y()) < 0.3,
                        casa.id() + ": não se chega a " + p.getKey());
            }
        }
    }

    // ---------------------------------------------------------------- Covelas (D-243)

    private static Simulation naVila(double hora) {
        Simulation sim = Simulation.newGame(content, 5, "vila");
        var c = sim.view().clock();
        sim.fastForward(Math.floorMod(Math.round(hora * c.ticksPerHour()) - c.tick() % c.ticksPerDay(), c.ticksPerDay()));
        return sim;
    }

    private static List<SimEvent> baterNaVila(Simulation sim, String casa) {
        var p = sim.area().spots().get(content.casas().get(casa).pontoDaPorta());
        sim.submit(new Command.Teleport(p.x(), p.y() + 1.6));
        passos(sim, 2);
        sim.submit(new Command.MoveTo(p.x(), p.y()));
        List<SimEvent> ev = new ArrayList<>();
        for (int i = 0; i < 200 && "vila".equals(sim.view().areaId()); i++) {
            ev.addAll(sim.step());
            if (ev.stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu)) break;
        }
        return ev;
    }

    @Test
    void oDonoSentadoAPortaDeixaEntrar() {
        Simulation sim = naVila(9);
        assertEquals("vila", sim.view().npcArea("anselmo"));
        baterNaVila(sim, "vl_anselmo");
        assertTrue(dentro(sim, "vl_anselmo"));
        assertFalse(sim.stateWorld().flag("casa.intruso"), "quem entrou com licença não é intruso");
    }

    @Test
    void oFerreiroSoAbreAConhecidos() {
        Simulation sim = naVila(12.4);
        baterNaVila(sim, "vl_doran");
        assertTrue(dentro(sim, "vl_doran"), "o aprendiz de Avel é de casa");
        sim = naVila(12.4);
        sim.applyNow(List.of(new etrava.sim.rules.Effect.Opinion("ferreiro", -sim.view().opinion("ferreiro"))));
        assertTrue(baterNaVila(sim, "vl_doran").stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu p && "ferreiro".equals(p.npcId())));
        assertFalse(dentro(sim, "vl_doran"));
    }

    @Test
    void naCasaVaziaCeliAchaQuemEntrou() {
        Simulation sim = naVila(12.9);
        baterNaVila(sim, "vl_vazia");
        assertTrue(dentro(sim, "vl_vazia"), "não tem tranca");
        List<SimEvent> ev = passos(sim, (int) (0.7 * sim.view().clock().ticksPerHour()));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.AmbientLine l && "aldea".equals(l.npcId())), "ela pergunta o que ele viu");
    }

    @Test
    void irDiretoDeUmaCasaAOutraComecaOutraVisita() {
        Simulation sim = naVila(12.2);
        sim.applyNow(List.of(new etrava.sim.rules.Effect.Opinion("anselmo", 30)));
        sim.submit(new Command.EnterArea("vila_casa_anselmo", null));
        passos(sim, 5);
        assertTrue(dentro(sim, "vl_anselmo"));
        sim.submit(new Command.EnterArea("vila_casa_lauro", null));
        List<SimEvent> ev = passos(sim, 60);
        assertEquals("vila_casa_lauro", sim.view().npcArea("lauro"));
        assertTrue(dentro(sim, "vl_lauro"), "a estima de Anselmo não conta na casa de Lauro");
        assertTrue(ev.stream().noneMatch(e -> e instanceof SimEvent.PostoParaFora));
    }

    // ---------------------------------------------------------------- o Fundo e o Meio de Fornal (D-245)

    private static final List<String> FIM_DO_TRACADO = List.of("sem_greve", "greve_perdida", "greve_acordo", "greve_rachou");

    private static Simulation em(String area, double hora) {
        Simulation sim = Simulation.newGame(content, 5, area);
        acertar(sim, hora);
        return sim;
    }

    private static void acertar(Simulation sim, double hora) {
        var c = sim.view().clock();
        sim.fastForward(Math.floorMod(Math.round(hora * c.ticksPerHour()) - c.tick() % c.ticksPerDay(), c.ticksPerDay()));
    }

    private static List<SimEvent> baterEm(Simulation sim, String casa) {
        CasaDef c = content.casas().get(casa);
        var p = sim.area().spots().get(c.pontoDaPorta());
        sim.submit(new Command.Teleport(p.x(), p.y() + 1.6));
        passos(sim, 2);
        sim.submit(new Command.MoveTo(p.x(), p.y()));
        List<SimEvent> ev = new ArrayList<>();
        for (int i = 0; i < 200 && c.areaDaPorta().equals(sim.view().areaId()); i++) {
            ev.addAll(sim.step());
            if (ev.stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu)) break;
        }
        return ev;
    }

    @Test
    void noFundoAbremENoMeioSoAConhecidos() {
        for (String casa : List.of("fc_brill", "fc_pruss", "fc_rassen")) {
            Simulation sim = em("fornal_fundo", 14.5);
            baterEm(sim, casa);
            assertTrue(dentro(sim, casa), casa);
        }
        for (var c : java.util.Map.of("fc_hask", "meta_hask", "fc_trenk", "fn_trenk").entrySet()) {
            Simulation sim = em("fornal_meio", 19.3);
            assertTrue(baterEm(sim, c.getKey()).stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu p && c.getValue().equals(p.npcId())), c.getKey());
            sim = em("fornal_meio", 19.3);
            sim.applyNow(List.of(new etrava.sim.rules.Effect.Opinion(c.getValue(), 10)));
            baterEm(sim, c.getKey());
            assertTrue(dentro(sim, c.getKey()), c.getKey());
        }
    }

    @Test
    void osDoisCorticosRespondemPelaPorta() {
        for (String casa : List.of("fc_cortico_leste", "fc_cortico_meio")) {
            Simulation sim = em(content.casas().get(casa).areaDaPorta(), 10);
            assertTrue(baterEm(sim, casa).stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu), casa);
        }
    }

    @Test
    void aVisitaDeTrenkNaoPassaDoVaral() {
        Simulation sim = em("fornal_meio", 19.3);
        sim.applyNow(List.of(new etrava.sim.rules.Effect.Opinion("fn_trenk", 10)));
        baterEm(sim, "fc_trenk");
        ir(sim, 6.4, 4.6);
        assertTrue(passos(sim, 3).stream().anyMatch(e -> e instanceof SimEvent.AmbientLine l && "fn_trenk".equals(l.npcId())));
        assertTrue(passos(sim, 190).stream().anyMatch(e -> e instanceof SimEvent.PostoParaFora));
    }

    /** Acabe como acabar a greve, as duas casas do lado leste se esvaziam, e quem abriga Olga é quem ela xingava. */
    @Test
    void oTracadoEsvaziaAsCasasDoLeste(@TempDir Path pasta) throws Exception {
        for (String fim : FIM_DO_TRACADO) {
            Simulation sim = em("fornal_fundo", 14.5);
            assertEquals("fornal_casa_pruss", sim.view().npcArea("olga_pruss"));
            sim.applyNow(List.of(new etrava.sim.rules.Effect.Arc("c3_tracado", fim)));
            assertEquals("levadas", sim.view().propState("trouxas_olga"), fim);
            assertEquals("chegaram", sim.view().propState("trouxas_olga_sul"), fim);
            sim.fastForward(sim.view().clock().ticksPerDay());
            assertEquals("fornal_casa_rassen", sim.view().npcArea("olga_pruss"), fim);
            for (String id : List.of("elsa_brill", "henrik_brill"))
                assertEquals("fornal_fundo", sim.view().npcArea(id), fim + ": " + id + " não volta para casa");
            Path save = pasta.resolve(fim + ".save");
            sim.save(save, "2026-12-26");
            assertEquals("levadas", Simulation.load(content, save).view().propState("trouxas_olga"));
            assertTrue(baterEm(sim, "fc_brill").stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu p && p.npcId() == null), "trancada e vazia");
            sim = Simulation.load(content, save);
            baterEm(sim, "fc_pruss");
            assertTrue(dentro(sim, "fc_pruss"), "sem fechadura e sem ninguém");
            assertTrue(passos(sim, 400).stream().noneMatch(e -> e instanceof SimEvent.PostoParaFora));
        }
    }

    // ---------------------------------------------------------------- Brasa-Velha (D-246)

    @Test
    void emBrasaVelhaCadaCasaTemASuaHora() {
        for (var c : java.util.Map.of("bb_silvana", 20.0, "bb_teodoro", 18.0, "bb_quirino", 22.5, "bb_cobradores", 20.0).entrySet()) {
            Simulation sim = em("brasa_velha", c.getValue());
            baterEm(sim, c.getKey());
            assertTrue(dentro(sim, c.getKey()), c.getKey());
            assertFalse(sim.stateWorld().flag("casa.intruso"), c.getKey());
        }
        Simulation sim = em("brasa_velha", 19.5);
        assertTrue(baterEm(sim, "bb_mina").stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu p && "mina".equals(p.npcId())));
        assertFalse(dentro(sim, "bb_mina"), "Mina não abre a quem mal conhece");
        sim = em("brasa_velha", 19.5);
        sim.applyNow(List.of(new etrava.sim.rules.Effect.Opinion("mina", 10)));
        baterEm(sim, "bb_mina");
        assertTrue(dentro(sim, "bb_mina"));
    }

    @Test
    void todaPortaDeBrasaVelhaResponde() {
        var portas = content.area("brasa_velha").spots().keySet().stream().filter(p -> p.matches("casa_\\d+_porta")).toList();
        assertEquals(14, portas.size());
        for (String porta : portas) {
            CasaDef casa = content.casas().values().stream().filter(c -> ("brasa_velha/" + porta).equals(c.porta())).findFirst().orElseThrow(() -> new AssertionError(porta + " é muda"));
            for (double hora : new double[] {3, 11}) {
                if (casa.destrancada()) continue;
                Simulation sim = em("brasa_velha", hora);
                assertTrue(baterEm(sim, casa.id()).stream().anyMatch(e -> e instanceof SimEvent.PortaRespondeu), casa.id() + " às " + hora);
            }
        }
    }

    /** Ninguém tranca a casa da Rota: de dia se entra; às sete da noite Rui acha quem está lá. */
    @Test
    void ruiAchaQuemEntrouNaCasaDosCobradores() {
        Simulation sim = em("brasa_velha", 18.8);
        baterEm(sim, "bb_cobradores");
        assertTrue(dentro(sim, "bb_cobradores"));
        List<SimEvent> ev = passos(sim, (int) (0.9 * sim.view().clock().ticksPerHour()));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.DeedSeen d && "invasao".equals(d.deedId())));
    }

    @Test
    void oRiscoDeGizTemDono() {
        Simulation sim = em("brasa_velha", 20);
        baterEm(sim, "bb_cobradores");
        ir(sim, 3.9, 4.0);
        assertTrue(passos(sim, 3).stream().anyMatch(e -> e instanceof SimEvent.AmbientLine l && "rui".equals(l.npcId())));
        assertTrue(passos(sim, 190).stream().anyMatch(e -> e instanceof SimEvent.PostoParaFora));
    }
}
