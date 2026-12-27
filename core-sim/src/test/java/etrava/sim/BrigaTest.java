package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.api.WorldView;
import etrava.sim.combat.Combat;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.validation.ContentValidator;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** D-250: briga não é guerra. Gente cai em vez de morrer; punho por padrão, sacar, agarrar, pedir para parar e perder. */
class BrigaTest {
    private static final String AREA = "estrada", BRIGA = "zz_briga", ROUBO = "zz_briga_roubo", GUERRA = "zz_guerra",
            LETAL = "zz_briga_letal", NO_ESCURO = "zz_briga_estrutura", GARRAFA = "zz_garrafa", ALIADA = "zz_companheira";
    @TempDir static Path pasta;
    private static ContentDb content;

    private static final String ITENS = """

            - {id: zz_garrafa, name: Garrafa, category: improviso, weight: 1, value: 0, stats: {dano: 6, golpes: 2, atordoa: 1.5}}
            """;
    private static final String INIMIGOS = """

            - {id: zz_brigao, name: Brigão, kind: humano, sprite: personagem.saqueador, health: 100, damage: 8, skill: 5,
               speed: 3, flee: 0.3, surrender: 0, loot: [{item: faca}], money: 3,
               lines: {ataque: "Vem.", cai: "Ugh.", arma: "Faca, não!", vence: "Chega."}}
            - {id: zz_ladrao, name: Ladrão, kind: humano, sprite: personagem.saqueador, health: 100, damage: 8, skill: 5, robs: true}
            - {id: zz_matador, name: Matador, kind: humano, sprite: personagem.saqueador, health: 100, damage: 8, skill: 5, lethal: true}
            """;

    private static String encontro(String id, String inimigo, int quantos, String resto) {
        return "\n- {id: " + id + ", area: " + AREA + ", at: [curva_estrada], enemies: [{enemy: " + inimigo + ", qty: " + quantos
                + "}], when: {flag: zz_nunca}, chance: 1.0, cooldown: 1" + resto + "}\n";
    }

    private static Path copiar(String nome) throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content")), copia = pasta.resolve(nome);
        try (var s = Files.walk(origem)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = copia.resolve(origem.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else Files.copy(p, destino);
            }
        }
        return copia;
    }

    private static void somar(Path copia, String arquivo, String texto) throws Exception {
        Files.writeString(copia.resolve(arquivo), texto, StandardOpenOption.APPEND);
    }

    @BeforeAll
    static void load() throws Exception {
        Path copia = copiar("content");
        somar(copia, "items.yaml", ITENS);
        somar(copia, "enemies.yaml", INIMIGOS);
        String perdeu = ", onWin: [{setFlag: zz_venceu}], onLose: [{setFlag: zz_perdeu}]";
        String chao = ", brawl: true, onFlee: [{setFlag: zz_fugiu}], grab: [{item: zz_garrafa, at: curva_estrada}, {item: zz_garrafa, at: bosque_sul}]";
        somar(copia, "encounters.yaml", encontro(BRIGA, "zz_brigao", 2, chao + perdeu)
                + encontro(ROUBO, "zz_ladrao", 1, chao + perdeu) + encontro(LETAL, "zz_matador", 1, chao + perdeu)
                + encontro(GUERRA, "zz_brigao", 1, perdeu)
                + encontro(NO_ESCURO, "zz_brigao", 1, ", brawl: true" + perdeu).replace("area: " + AREA, "area: estrutura")
                        .replace("curva_estrada", "camara_fundo"));
        if (!Files.readString(copia.resolve("deeds.yaml")).contains("id: " + Combat.BLADE_DEED))
            somar(copia, "deeds.yaml", "\n- {id: puxou_arma, name: Puxou arma, witness: -20, hearsay: -5}\n");
        Path extra = Path.of(BrigaTest.class.getResource("/grupo").toURI());
        for (String f : List.of("npcs/" + ALIADA + ".yaml", "npcs/zz_conhecida.yaml")) Files.copy(extra.resolve(f), copia.resolve(f));
        somar(copia, "allies.yaml", "\n" + Files.readString(extra.resolve("allies.yaml")));
        content = ContentDb.load(copia);
        assertEquals(List.of(), content.problems());
    }

    // ---------------------------------------------------------------- apoio

    private static List<SimEvent> passo(Simulation sim, Command... comandos) {
        for (Command c : comandos) sim.submit(c);
        return sim.step();
    }

    /** A luta começa com o jogador forte, a faca equipada, ao lado do primeiro; ninguém reage sozinho. */
    private static Simulation luta(String encontro) {
        Simulation sim = Simulation.newGame(content, 5, content.encounters().get(encontro).area());
        World w = sim.stateWorld();
        w.skills.put("luta", 80.0);
        w.inventory.put("faca", 1);
        passo(sim, new Command.Equip("faca"));
        w.enemies.clear();
        sim.applyNow(List.of(new Effect.Encounter(encontro)));
        EnemyState e = w.enemies.get(0);
        for (EnemyState o : w.enemies) o.staggerUntil = Long.MAX_VALUE / 2;
        for (double a = 0; a < Math.PI * 2; a += Math.PI / 8) {
            double x = e.x + Math.cos(a) * 1.1, y = e.y + Math.sin(a) * 1.1;
            if (sim.nav().isBlockedAt(x, y)) continue;
            w.player.x = x;
            w.player.y = y;
            return sim;
        }
        return fail("nenhum ponto livre perto do inimigo");
    }

    /** Golpeia até acertar uma vez; devolve os eventos do passo do acerto. */
    private static List<SimEvent> acertar(Simulation sim, EnemyState e) {
        for (int i = 0; i < 900; i++) {
            sim.stateWorld().stamina = 100;
            List<SimEvent> ev = passo(sim, new Command.Attack(e.id, false));
            if (ev.stream().anyMatch(v -> v instanceof SimEvent.Hit h && Combat.PLAYER.equals(h.attacker()) && h.damage() > 0)) return ev;
        }
        return fail("nenhum golpe acertou");
    }

    private static void derrubar(Simulation sim, EnemyState e) {
        e.health = 0.5;
        List<SimEvent> ev = acertar(sim, e);
        assertTrue(mudou(ev, e, "caiu"), "caiu: " + ev);
    }

    private static boolean mudou(List<SimEvent> ev, EnemyState e, String o) {
        return ev.stream().anyMatch(v -> v instanceof SimEvent.EnemyChanged c && c.enemyId().equals(e.id) && c.what().equals(o));
    }

    private static boolean recusou(List<SimEvent> ev, String motivo) {
        return ev.stream().anyMatch(v -> v instanceof SimEvent.Refused r && r.reason().equals(motivo));
    }

    private static boolean mao(List<SimEvent> ev, String o, String item) {
        return ev.contains(new SimEvent.HandChanged(o, item));
    }

    private static long atos(Simulation sim) {
        return sim.view().chronicle().stream().filter(c -> c.type().equals("ato") && c.ref().equals(Combat.BLADE_DEED)).count();
    }

    private static List<SimEvent> cairLutando(Simulation sim) {
        World w = sim.stateWorld();
        for (EnemyState e : w.enemies) e.staggerUntil = 0;
        List<SimEvent> todos = new ArrayList<>();
        for (int i = 0; i < 3000; i++) {
            w.health = Math.min(w.health, 1);
            todos.addAll(sim.step());
            if (w.dead || todos.stream().anyMatch(SimEvent.PlayerDefeated.class::isInstance)) return todos;
        }
        return fail("não perdeu");
    }

    private static SimEvent.PlayerDefeated derrota(List<SimEvent> ev) {
        return (SimEvent.PlayerDefeated) ev.stream().filter(SimEvent.PlayerDefeated.class::isInstance).findFirst().orElseThrow();
    }

    // ---------------------------------------------------------------- gente cai, não morre

    @Test
    void genteCaiELevantaEm45Segundos() {
        Simulation sim = luta(GUERRA);
        World w = sim.stateWorld();
        EnemyState e = w.enemies.get(0);
        int dinheiro = w.dinheiro();
        derrubar(sim, e);
        assertEquals(EnemyState.DOWN, e.state);
        assertEquals(1, e.health);
        assertEquals(0, w.vars.getOrDefault(Combat.KILLS_VAR + "zz_brigao", 0.0), "cair não é morrer");
        assertEquals(dinheiro, w.dinheiro(), "o saque não é automático");
        assertTrue(w.flag("zz_venceu"), "cair conta como parar de lutar");
        assertFalse(sim.combat().inCombat());
        assertNull(w.attackTarget);
        assertTrue(recusou(passo(sim, new Command.Attack(e.id, true)), "combate.caido"));
        assertTrue(recusou(passo(sim, new Command.Ability(Combat.HEAVY)), "combate.ninguem_ao_alcance"));
        passo(sim, new Command.Resolve(e.id, Combat.SPARE));
        assertEquals(EnemyState.DOWN, e.state, "poupar um caído não faz nada");
        double x = e.x, y = e.y;
        while (w.clock.tick() < e.fleeSince + Math.round(Combat.DOWN_TIME * 30) - 1) {
            sim.step();
            assertEquals(EnemyState.DOWN, e.state);
        }
        assertEquals(x, e.x);
        assertEquals(y, e.y);
        List<SimEvent> ev = new ArrayList<>(sim.step());
        ev.addAll(sim.step());
        assertTrue(mudou(ev, e, "levantou"));
        assertEquals(EnemyState.LEAVING, e.state);
    }

    @Test
    void caidoSeRevistaUmaVezEExecutarMata() {
        Simulation sim = luta(GUERRA);
        World w = sim.stateWorld();
        EnemyState e = w.enemies.get(0);
        derrubar(sim, e);
        int dinheiro = w.dinheiro(), facas = w.inventory.getOrDefault("faca", 0);
        assertTrue(passo(sim, new Command.Resolve(e.id, Combat.ROB)).stream().anyMatch(SimEvent.Looted.class::isInstance));
        assertTrue(e.revistado);
        assertEquals(EnemyState.DOWN, e.state, "continua no chão");
        assertEquals(dinheiro + 3, w.dinheiro());
        assertTrue(passo(sim, new Command.Resolve(e.id, Combat.ROB)).stream().noneMatch(SimEvent.Looted.class::isInstance));
        assertTrue(mudou(passo(sim, new Command.Resolve(e.id, Combat.EXECUTE)), e, "executado"));
        assertNull(sim.combat().enemy(e.id));
        assertEquals(1.0, w.vars.get(Combat.KILLS_VAR + "zz_brigao"));
        assertEquals(dinheiro + 3, w.dinheiro(), "já tinha sido revistado");
        assertEquals(facas + 1, w.inventory.getOrDefault("faca", 0));
        assertTrue(w.chronicle.stream().anyMatch(c -> c.type().equals("ato") && c.ref().equals(Combat.EXECUTION_DEED)));
    }

    @Test
    void aliadoDerrubaENaoMata() {
        Simulation sim = Simulation.newGame(content, 5, AREA);
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Party(ALIADA, true)));
        for (int i = 0; i < 5; i++) sim.step();
        w.enemies.clear();
        sim.applyNow(List.of(new Effect.Encounter(GUERRA)));
        EnemyState e = w.enemies.get(0);
        e.staggerUntil = Long.MAX_VALUE / 2;
        e.health = 0.5;
        w.player.x = e.x;
        w.player.y = e.y;
        w.npcs.get(ALIADA).x = e.x;
        w.npcs.get(ALIADA).y = e.y;
        List<SimEvent> ev = new ArrayList<>();
        for (int i = 0; i < 900 && !EnemyState.DOWN.equals(e.state); i++) ev.addAll(sim.step());
        assertTrue(mudou(ev, e, "caiu"));
        for (int i = 0; i < 300; i++) ev.addAll(sim.step());
        assertSame(e, sim.combat().enemy(e.id), "a aliada para de bater em quem caiu");
        assertEquals(1, e.health);
        assertTrue(w.vars.keySet().stream().noneMatch(k -> k.startsWith(Combat.KILLS_VAR)));
    }

    // ---------------------------------------------------------------- mão, arma e improviso

    @Test
    void punhoPorPadraoESacarGuarda() {
        Simulation sim = Simulation.newGame(content, 5, AREA);
        World w = sim.stateWorld();
        w.inventory.put("faca", 1);
        passo(sim, new Command.Equip("faca"));
        assertEquals("faca", sim.combat().naMao(), "fora de briga, a arma está na mão");
        passo(sim, new Command.DrawWeapon());
        assertFalse(w.armaSacada, "fora de briga, sacar não faz nada");
        w.enemies.clear();
        List<SimEvent> ev = new ArrayList<>();
        sim.combat().forceEncounter(BRIGA, ev);
        assertTrue(ev.contains(new SimEvent.BrawlStarted(BRIGA)));
        assertTrue(sim.combat().emBriga());
        assertNull(sim.combat().naMao());
        assertEquals(Combat.FIST_DAMAGE, sim.combat().weaponDamage());
        assertEquals(0.5, sim.combat().attackInterval());
        assertTrue(mao(passo(sim, new Command.DrawWeapon()), "arma", "faca"));
        assertEquals("faca", sim.combat().naMao());
        assertTrue(sim.combat().weaponDamage() > Combat.FIST_DAMAGE);
        assertTrue(mao(passo(sim, new Command.DrawWeapon()), "punho", null));
        assertNull(sim.combat().naMao());
        passo(sim, new Command.Unequip("mainHand"));
        assertTrue(recusou(passo(sim, new Command.DrawWeapon()), "combate.sem_arma"));
        // com outro tipo de inimigo na luta, já não é briga
        sim.combat().forceEncounter(GUERRA, ev);
        assertFalse(sim.combat().emBriga());
    }

    @Test
    void puxarArmaEUmAtoSoEDobraAFuga() {
        Simulation sim = luta(BRIGA);
        World w = sim.stateWorld();
        EnemyState a = w.enemies.get(0), b = w.enemies.get(1);
        a.health = 60; // 30 é o ponto de fuga; com arma, 60
        acertar(sim, a);
        assertTrue(a.hostile(), "de punho, ainda não é hora de fugir");
        assertEquals(0, w.desgaste.getOrDefault("faca", 0.0), "o punho não gasta a faca");
        assertEquals(0, atos(sim));
        passo(sim, new Command.DrawWeapon());
        a.health = 100;
        List<SimEvent> ev = acertar(sim, a);
        assertEquals(1, atos(sim));
        assertTrue(ev.stream().anyMatch(v -> v instanceof SimEvent.EnemyChanged c && "Faca, não!".equals(c.line())));
        assertTrue(w.desgaste.getOrDefault("faca", 0.0) > 0);
        acertar(sim, a);
        assertEquals(1, atos(sim), "uma vez por briga");
        a.health = 60;
        acertar(sim, a);
        assertEquals(EnemyState.FLEE, a.state, "com a arma na roda, foge com o dobro de flee");
        assertTrue(b.hostile());
        assertTrue(w.puxouArma);
        b.x = a.x;
        b.y = a.y;
        derrubar(sim, b);
        assertFalse(w.armaSacada || w.puxouArma, "acabou a briga: arma guardada");
    }

    @Test
    void garrafaAtordoaQuebraESomeNoFim() {
        Simulation sim = luta(BRIGA);
        World w = sim.stateWorld();
        assertEquals(List.of(BRIGA + ":0", BRIGA + ":1"), sim.view().improvisos().stream().map(WorldView.Improviso::id).toList());
        double x = w.player.x, y = w.player.y;
        var perto = w.improvisos.get(0);
        w.player.x = perto.x() + Combat.GRAB_RANGE + 0.3;
        w.player.y = perto.y();
        assertTrue(recusou(passo(sim, new Command.Grab(perto.id())), "combate.longe"));
        w.player.x = x;
        w.player.y = y;
        EnemyState e = w.enemies.get(0);
        assertTrue(mao(passo(sim, new Command.Grab(perto.id())), "agarrou", GARRAFA));
        assertEquals(GARRAFA, sim.combat().naMao());
        assertEquals(6, sim.combat().weaponDamage());
        assertEquals(1, w.improvisos.size());
        assertFalse(w.inventory.containsKey(GARRAFA), "não vai para a mochila");
        e.staggerUntil = 0;
        for (int i = 0; i < 900 && w.improvisoGolpes == 2; i++) { // erro não gasta: só o acerto baixa a conta
            w.health = w.stamina = 100;
            e.state = EnemyState.WINDUP;
            e.hitTick = w.clock.tick() + 60;
            boolean acertou = passo(sim, new Command.Attack(e.id, false)).stream()
                    .anyMatch(v -> v instanceof SimEvent.Hit h && Combat.PLAYER.equals(h.attacker()) && h.damage() > 0);
            assertEquals(acertou ? 1 : 2, w.improvisoGolpes);
        }
        assertEquals(1, w.improvisoGolpes);
        assertEquals(EnemyState.CHASE, e.state, "o golpe anunciado se perde");
        assertTrue(e.staggerUntil >= w.clock.tick() + 40, "atordoado");
        assertTrue(mao(acertar(sim, e), "quebrou", GARRAFA));
        assertNull(sim.combat().naMao());
        assertEquals(0, w.desgaste.getOrDefault("faca", 0.0));
        assertEquals(0, atos(sim), "garrafa não é arma");
        for (EnemyState o : w.enemies) o.state = EnemyState.FLEE;
        sim.step();
        assertTrue(w.improvisos.isEmpty(), "some no fim da briga");
    }

    @Test
    void sairDaAreaAcabaComABriga() {
        Simulation sim = luta(BRIGA);
        World w = sim.stateWorld();
        passo(sim, new Command.Grab(BRIGA + ":0"));
        assertNotNull(w.improvisoNaMao);
        sim.combat().leaveArea();
        assertTrue(w.improvisos.isEmpty());
        assertNull(w.improvisoNaMao);
        assertEquals("faca", sim.combat().naMao());
    }

    // ---------------------------------------------------------------- largar no meio (D-259)

    private static long fugas(List<SimEvent> ev) {
        return ev.stream().filter(SimEvent.BrawlFled.class::isInstance).count();
    }

    @Test
    void sairPelaPortaNoMeioDaBrigaEFuga() {
        Simulation sim = luta(BRIGA);
        for (EnemyState e : sim.stateWorld().enemies) e.state = EnemyState.CHASE;
        List<SimEvent> ev = passo(sim, new Command.EnterArea("vila", null));
        assertEquals(1, fugas(ev), "fuga: " + ev);
        assertTrue(sim.stateWorld().flag("zz_fugiu"));
        assertFalse(sim.stateWorld().flag("zz_venceu"));
        assertFalse(sim.stateWorld().flag("zz_perdeu"));
    }

    @Test
    void sairSemNinguemTerVindoNaoEFuga() {
        Simulation sim = luta(BRIGA);
        for (EnemyState e : sim.stateWorld().enemies) e.state = EnemyState.IDLE;
        assertEquals(0, fugas(passo(sim, new Command.EnterArea("vila", null))));
        assertFalse(sim.stateWorld().flag("zz_fugiu"));
    }

    @Test
    void correrAteTodosDesistiremEFugaUmaVezSo() {
        Simulation sim = luta(BRIGA);
        World w = sim.stateWorld();
        for (EnemyState e : w.enemies) {
            e.state = EnemyState.CHASE;
            e.staggerUntil = 0;
            e.homeX = e.x + 500; // muito além da coleira: desiste no primeiro passo
        }
        List<SimEvent> ev = new ArrayList<>(sim.step());
        for (int i = 0; i < 20; i++) ev.addAll(sim.step());
        assertEquals(1, fugas(ev), "fuga: " + ev);
        assertTrue(w.flag("zz_fugiu"));
        assertTrue(w.enemies.stream().noneMatch(EnemyState::hostile), "vão embora");
    }

    @Test
    void fugirDaBrigaDeFornalCustaNome() {
        Simulation sim = Simulation.newGame(content, 5, "fornal_bar");
        sim.applyNow(List.of(new Effect.Encounter("briga_bar")));
        for (EnemyState e : sim.stateWorld().enemies) e.state = EnemyState.CHASE;
        passo(sim, new Command.EnterArea("fornal_fundo", null));
        for (String quem : List.of("player", "fn_ruhl"))
            assertTrue(sim.vale(new etrava.sim.rules.Condition.Knows(quem, "briga_bar_fugiu")), quem);
        assertTrue(sim.vale(new etrava.sim.rules.Condition.VarDay("briga_fugiu_dia", 0)), "a rua comenta por uns dias");
        var rua = new etrava.sim.multidao.FalasDeRua(content, new java.util.Random(1));
        assertNotNull(rua.solta("personagem.operario", "fornal_fundo", 10, sim::vale), "alguém fala sem ser clicado");
        Simulation limpo = Simulation.newGame(content, 5, "fornal_fundo");
        assertNull(rua.solta("personagem.operario", "fornal_fundo", 10, limpo::vale));
    }

    // ---------------------------------------------------------------- render-se e perder

    @Test
    void pedirParaPararSoCustaDinheiroSeHouverLadrao() {
        for (String encontro : List.of(BRIGA, ROUBO)) {
            Simulation sim = luta(encontro);
            World w = sim.stateWorld();
            w.somar(20);
            int dinheiro = w.dinheiro();
            List<SimEvent> ev = passo(sim, new Command.Surrender());
            int perdeu = ev.stream().filter(SimEvent.PlayerSurrendered.class::isInstance)
                    .mapToInt(v -> ((SimEvent.PlayerSurrendered) v).moneyLost()).findFirst().orElseThrow();
            assertEquals(encontro.equals(ROUBO), perdeu > 0);
            assertEquals(dinheiro - perdeu, w.dinheiro());
            assertTrue(w.enemies.stream().noneMatch(EnemyState::hostile));
            assertTrue(w.flag("zz_perdeu"));
            assertFalse(w.flag("zz_venceu"));
            assertTrue(w.improvisos.isEmpty());
        }
        assertTrue(recusou(passo(luta(GUERRA), new Command.Surrender()), "combate.rendicao_ninguem"), "fora de briga, nada mudou");
    }

    @Test
    void perderABrigaAcordaNaMesmaAreaUmaHoraDepois() {
        for (String encontro : List.of(BRIGA, ROUBO)) {
            Simulation sim = luta(encontro);
            World w = sim.stateWorld();
            w.somar(20);
            w.inventory.put("sal_medicinal", 1);
            int dinheiro = w.dinheiro();
            double x = w.player.x, y = w.player.y;
            SimEvent.PlayerDefeated d = derrota(cairLutando(sim));
            assertEquals(Math.round(w.clock.ticksPerHour()), d.toTick() - d.fromTick(), 1);
            assertEquals(AREA, w.areaId);
            assertEquals(0, Math.hypot(w.player.x - x, w.player.y - y), 1e-6);
            assertEquals(List.of(), d.itemsLost());
            assertEquals(1, w.inventory.get("sal_medicinal"));
            assertEquals(encontro.equals(ROUBO), d.moneyLost() > 0);
            assertEquals(dinheiro - d.moneyLost(), w.dinheiro());
            assertTrue(w.flag("zz_perdeu"));
            assertTrue(w.enemies.isEmpty() && w.improvisos.isEmpty());
        }
    }

    @Test
    void arrastadoPeloGrupoTambemPerde() {
        Simulation sim = luta(BRIGA);
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Party(ALIADA, true)));
        SimEvent.PlayerDefeated d = derrota(cairLutando(sim));
        assertEquals(Math.round(w.clock.ticksPerHour()), d.toTick() - d.fromTick(), 1);
        assertTrue(w.flag("zz_perdeu"));
    }

    @Test
    void inimigoOuAreaLetalContinuaLetal() {
        for (String encontro : List.of(LETAL, NO_ESCURO)) {
            Simulation sim = luta(encontro);
            assertTrue(sim.combat().emBriga());
            cairLutando(sim);
            assertTrue(sim.view().dead(), encontro);
            assertFalse(sim.stateWorld().flag("zz_perdeu"));
        }
    }

    // ---------------------------------------------------------------- save e validador

    @Test
    void saveNoMeioDaBrigaIdaEVolta() throws Exception {
        Simulation sim = luta(BRIGA);
        World w = sim.stateWorld();
        passo(sim, new Command.DrawWeapon());
        acertar(sim, w.enemies.get(0));
        passo(sim, new Command.DrawWeapon());
        passo(sim, new Command.Grab(BRIGA + ":0"));
        w.enemies.get(1).revistado = true;
        Path arquivo = pasta.resolve("briga.etrava");
        SaveGame.write(arquivo, w, "teste", 0);
        World lido = SaveGame.read(arquivo).world();
        assertEquals(SaveGame.hash(w), SaveGame.hash(lido));
        assertTrue(lido.puxouArma);
        assertEquals(GARRAFA, lido.improvisoNaMao);
        assertEquals(2, lido.improvisoGolpes);
        assertEquals(w.improvisos, lido.improvisos);
        assertTrue(lido.enemies.get(1).revistado);
        Simulation volta = Simulation.fromWorld(content, lido);
        assertEquals(GARRAFA, volta.combat().naMao());
        // sem os campos novos no estado, um save fora de briga é igual ao de antes
        Simulation calma = Simulation.newGame(content, 5, AREA);
        SaveGame.write(arquivo, calma.stateWorld(), "teste", 0);
        assertFalse(SaveGame.read(arquivo).world().armaSacada);
    }

    @Test
    void validadorCobraABriga() throws Exception {
        Path copia = copiar("quebrada");
        String atos = Files.readString(copia.resolve("deeds.yaml")).replace("id: " + Combat.BLADE_DEED, "id: zz_outro_ato");
        Files.writeString(copia.resolve("deeds.yaml"), atos);
        somar(copia, "items.yaml", ITENS);
        somar(copia, "encounters.yaml", encontro("zz_ruim", "lobo", 1, ", brawl: true, onLose: [{encounter: zz_fantasma}], grab: ["
                + "{item: zz_nada, at: curva_estrada}, {item: faca, at: curva_estrada}, {item: zz_garrafa, at: zz_canto}]"));
        List<String> erros = ContentValidator.validate(copia);
        String todos = String.join("\n", erros);
        for (String trecho : List.of("item inexistente 'zz_nada'", "'grab' com 'faca', que não é da categoria 'improviso'",
                "'grab' num ponto inexistente 'estrada/zz_canto'", "briga só com gente", "zz_fantasma", "falta o ato 'puxou_arma'"))
            assertTrue(todos.contains(trecho), "esperava \"" + trecho + "\" em:\n" + todos);
        assertFalse(todos.contains("categoria inválida 'improviso'"), todos);
    }
}
