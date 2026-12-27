package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.ActorView;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.validation.ContentValidator;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** M6: combate, inimigos, fuga e rendição, derrota não letal e morte, estrutura enterrada e luz (AT-13, AT-14). */
class CombatTest {
    private static final String ROAD = "estrada", RUIN = "estrutura";
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static long hours(Simulation sim, double h) {
        return Math.round(h * sim.view().clock().ticksPerHour());
    }

    /** Leva o relógio até a próxima vez que marcar esta hora. */
    private static void at(Simulation sim, double hour) {
        double now = sim.view().clock().minuteOfDay() / 60.0;
        sim.fastForward(hours(sim, (hour - now + 24) % 24));
    }

    private static List<SimEvent> step(Simulation sim, Command... commands) {
        for (Command c : commands) sim.submit(c);
        return sim.step();
    }

    /** Roda até o evento aparecer (ou estourar o limite). Devolve todos os eventos. */
    private static List<SimEvent> runUntil(Simulation sim, int maxTicks, Class<? extends SimEvent> until) {
        List<SimEvent> all = new ArrayList<>();
        for (int i = 0; i < maxTicks; i++) {
            List<SimEvent> ev = sim.step();
            all.addAll(ev);
            if (ev.stream().anyMatch(until::isInstance)) break;
        }
        return all;
    }

    /** Força um encontro; quem tenha aparecido sozinho enquanto o relógio corria sai antes. */
    private static void encounter(Simulation sim, String id) {
        sim.stateWorld().enemies.clear();
        sim.applyNow(List.of(new Effect.Encounter(id)));
    }

    private static EnemyState first(Simulation sim) {
        assertFalse(sim.view().enemies().isEmpty(), "esperava algum inimigo na área");
        return sim.view().enemies().get(0);
    }

    /** Põe o jogador a {@code d} metros de um inimigo, num ponto livre. */
    private static void besides(Simulation sim, EnemyState e, double d) {
        for (double a = 0; a < Math.PI * 2; a += Math.PI / 8) {
            double x = e.x + Math.cos(a) * d, y = e.y + Math.sin(a) * d;
            if (!sim.nav().isBlockedAt(x, y)) {
                step(sim, new Command.Teleport(x, y));
                return;
            }
        }
        fail("nenhum ponto livre perto do inimigo");
    }

    /** D-230: segurar o portão conta; render-se a eles, não. */
    @Test
    void segurarOPortaoDeBrasaVelhaConta() {
        for (boolean rendeSe : new boolean[] {false, true}) {
            Simulation sim = Simulation.newGame(content, 4, "brasa_velha");
            encounter(sim, "desertores_portao");
            besides(sim, first(sim), 1.2);
            if (rendeSe) {
                step(sim, new Command.Surrender());
            } else {
                sim.stateWorld().skills.put("luta", 100.0);
                for (int i = 0; i < 60 * 60 && !sim.stateWorld().flag("portao_segurou"); i++) {
                    sim.stateWorld().health = 100;
                    sim.stateWorld().stamina = 100;
                    for (EnemyState e : sim.view().enemies()) if (e.hostile()) {
                        if (i % 20 == 0) step(sim, new Command.Attack(e.id, true));
                        break;
                    }
                    sim.step();
                }
            }
            assertEquals(!rendeSe, sim.stateWorld().flag("portao_segurou"));
        }
    }

    // ---------------------------------------------------------------- conteúdo

    @Test
    void conteudoDoM6CarregaEValida() {
        assertEquals(10, content.enemies().size()); // R6-06: cao_guarda; D-242: cobrador; D-250: brigao e bebado
        assertTrue(content.enemies().get("saqueador").human());
        assertTrue(content.enemies().get("vulto").fearsLight());
        assertEquals(15, content.encounters().size()); // R6: desertores e cão do entreposto; D-242: cobrador; D-250: bar e Coreto
        ContentDb.AreaEntry ruin = content.areaEntry(RUIN);
        assertTrue(ruin.dark() && ruin.lethal());
        assertEquals("estrada/beira_estrada", content.areaEntry(ROAD).wakeAt());
        assertEquals(List.of(), ContentValidator.validate(content));
    }

    @Test
    void validadorPegaCombateQuebrado_eArcoQueSoTerminaBemNaBriga() throws Exception {
        Path broken = Path.of(CombatTest.class.getResource("/quebrado_combate").toURI());
        List<String> errors = ContentValidator.validate(broken);
        String all = String.join("\n", errors);
        assertHas(errors, "enemies.yaml", "tipo inválido 'dragao'", all);
        assertHas(errors, "enemies.yaml", "precisa de health > 0", all);
        assertHas(errors, "enemies.yaml", "flee vai de 0 a 1", all);
        assertHas(errors, "enemies.yaml", "item inexistente 'ouro_de_tolo'", all);
        assertHas(errors, "encounters.yaml", "área inexistente 'lugar_nenhum'", all);
        assertHas(errors, "encounters.yaml", "ponto inexistente 'a/beco_fantasma'", all);
        assertHas(errors, "encounters.yaml", "inimigo inexistente 'fantasma'", all);
        assertHas(errors, "encounters.yaml", "chance precisa estar entre 0", all);
        assertHas(errors, "encounters.yaml", "sem 'cooldown' e sem 'once'", all);
        assertHas(errors, "deeds.yaml", "falta o ato 'execucao'", all);
        assertHas(errors, "deeds.yaml", "falta o ato 'agressao'", all);
        assertHas(errors, "areas/areas.yaml", "saída num ponto inexistente 'porta_fantasma'", all);
        assertHas(errors, "areas/areas.yaml", "saída para área inexistente 'lugar_nenhum'", all);
        assertHas(errors, "areas/areas.yaml", "ponto inexistente 'a/chegada_fantasma'", all);
        assertHas(errors, "areas/areas.yaml", "acordar numa área letal", all);
        assertHas(errors, "areas/areas.yaml", "NPC inexistente 'ninguem'", all);
        // AT-13 / RF-225: o desfecho bom não pode depender de vencer uma luta
        assertHas(errors, "arcs/briga.yaml", "'so_na_briga': o desfecho 'paz' só se alcança vencendo um combate", all);
        assertFalse(all.contains("'briga_opcional'"), "lutar pode ser um caminho, desde que não o único:\n" + all);
    }

    private static void assertHas(List<String> errors, String file, String text, String all) {
        assertTrue(errors.stream().anyMatch(e -> e.startsWith(file) && e.contains(text)),
                "esperava erro em " + file + " contendo \"" + text + "\"; vieram:\n" + all);
    }

    // ---------------------------------------------------------------- AT-13

    @Test
    void at13_nenhumArcoExigeVencerCombate() {
        // o validador já confere caminho pacífico até cada desfecho (conteudoDoM6CarregaEValida);
        // aqui, a prova em jogo: 30 dias sem lutar e todo arco chega a um desfecho
        Simulation sim = Simulation.newGame(content, 11, "vila");
        sim.fastForward(hours(sim, 24 * 30));
        // arcos do Cap. II (B, J, F, p1, v1, v0) começam tarde ou esperam o jogador; o ET-03 os confere em 60 dias.
        // Os da demo (D1, o andarilho, o gancho 29) passam do dia 30; `achados` espera a prática do jogador.
        java.util.regex.Pattern capitulo2 = java.util.regex.Pattern.compile("^(b\\d|j\\d|f\\d|p1_|v1_|v0_|d1_|m29_|andarilho_|achados).*");
        for (var e : sim.view().arcs().entrySet()) {
            if (capitulo2.matcher(e.getKey()).matches()) continue;
            assertNotNull(sim.arcOutcome(e.getKey()), "arco sem desfecho sem combate: " + e.getKey());
        }
        assertTrue(sim.view().chronicle().stream().noneMatch(c -> c.type().startsWith("combate")));
        assertTrue(sim.stateWorld().vars.keySet().stream().noneMatch(k -> k.startsWith(Combat.KILLS_VAR)));
    }

    // ---------------------------------------------------------------- AT-14

    @Test
    void at14_perderParaSaqueadores_acordaHorasDepoisRoubadoEOMundoAndou() {
        Simulation sim = Simulation.newGame(content, 7, ROAD);
        at(sim, 18);
        sim.applyNow(List.of(new Effect.Give("sal_medicinal", 1, 30)));
        int money = sim.view().money();
        encounter(sim, "saqueadores_estrada");
        assertEquals(2, sim.view().enemies().size());
        besides(sim, first(sim), 1.0);
        sim.stateWorld().health = 6; // já chegou machucado
        long before = sim.view().clock().tick();

        List<SimEvent> events = runUntil(sim, 3000, SimEvent.PlayerDefeated.class);
        SimEvent.PlayerDefeated d = events.stream().filter(e -> e instanceof SimEvent.PlayerDefeated)
                .map(e -> (SimEvent.PlayerDefeated) e).findFirst().orElseThrow(() -> new AssertionError("não perdeu"));
        assertEquals("saqueador", d.by());
        double slept = (d.toTick() - d.fromTick()) / (double) sim.view().clock().ticksPerHour();
        assertTrue(slept >= Simulation.DEFEAT_MIN_HOURS && slept <= Simulation.DEFEAT_MAX_HOURS + 0.01, "dormiu " + slept);
        assertTrue(sim.view().clock().tick() - before >= hours(sim, Simulation.DEFEAT_MIN_HOURS), "o mundo andou");
        assertTrue(d.moneyLost() > 0 && sim.view().money() == money - d.moneyLost(), "roubado");
        assertTrue(d.itemsLost().contains("sal_medicinal"), "levaram o que valia mais: " + d.itemsLost());
        assertFalse(sim.view().dead());
        assertTrue(sim.view().enemies().isEmpty(), "ninguém ataca quem acabou de acordar");
        var spot = content.area(ROAD).spots().get("beira_estrada");
        assertEquals(spot.x(), sim.view().playerX(), 1e-6);
        assertEquals(spot.y(), sim.view().playerY(), 1e-6);
        assertEquals(Math.round(sim.combat().maxHealth() * Simulation.DEFEAT_HEALTH), sim.view().health(), 1e-6);
        // quem achou o jogador sabe, lembra, e comenta
        assertEquals("comerciante_posto", d.finder());
        assertTrue(sim.view().npcKnowledge("comerciante_posto").containsKey(Simulation.FOUND_FACT));
        assertTrue(sim.view().memories("comerciante_posto").stream().anyMatch(m -> m.type().equals("socorreu")));
        assertTrue(sim.view().chronicle().stream().anyMatch(c -> c.type().equals("jogador.derrotado")));
    }

    @Test
    void at14_morrerNaEstruturaMostraOMundoEPermiteCarregar(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(content, 3, RUIN);
        Path save = dir.resolve("antes.etrava");
        sim.save(save, "teste");
        String hashBefore = sim.stateHash();
        encounter(sim, "vulto_camara");
        besides(sim, first(sim), 1.0);
        sim.stateWorld().health = 5;
        List<SimEvent> events = runUntil(sim, 3000, SimEvent.PlayerDied.class);
        SimEvent.PlayerDied died = events.stream().filter(e -> e instanceof SimEvent.PlayerDied)
                .map(e -> (SimEvent.PlayerDied) e).findFirst().orElseThrow(() -> new AssertionError("não morreu"));
        assertEquals("vulto", died.by());
        assertFalse(died.summary().isEmpty(), "a tela de morte mostra o que aconteceu com o mundo");
        assertTrue(sim.view().dead());
        long tick = sim.view().clock().tick();
        step(sim, new Command.MoveTo(5, 5));
        assertEquals(tick, sim.view().clock().tick(), "morto, o mundo não anda");
        assertThrows(SaveGame.SaveException.class, () -> sim.save(dir.resolve("morto.etrava"), "x"));
        Simulation loaded = Simulation.load(content, save);
        assertFalse(loaded.view().dead());
        assertEquals(hashBefore, loaded.stateHash());
    }

    // ---------------------------------------------------------------- golpes, fuga e rendição

    /** D-249: o golpe comum não tira o inimigo do lugar; o pesado joga longe e corta o golpe anunciado; o vulto quase não cede. */
    @Test
    void golpeTemPeso_recuaECortaOGolpeAnunciado() {
        double leve = recuo("saqueadores_estrada", ROAD, false), pesado = recuo("saqueadores_estrada", ROAD, true);
        assertEquals(0, leve, 1e-6);
        assertEquals(Combat.HEAVY_RECOIL, pesado, 1e-6);
        assertTrue(recuo("lobos_estrada", ROAD, true) > pesado, "o lobo é leve");
        assertTrue(content.enemies().get("vulto").recoilOr() < 0.5, "o vulto é pesado");
        assertEquals(1, content.enemies().get("saqueador").recoilOr(), "sem o campo, vale 1");
    }

    /** Quanto o primeiro inimigo do encontro andou com um golpe que acertou, num lugar aberto. */
    private static double recuo(String encontro, String area, boolean pesado) {
        for (long semente = 1; semente < 60; semente++) {
            Simulation sim = Simulation.newGame(content, semente, area);
            at(sim, 21);
            encounter(sim, encontro);
            EnemyState e = first(sim);
            sim.view().enemies().removeIf(x -> x != e);
            besides(sim, e, 1.2);
            e.state = EnemyState.WINDUP;
            e.health = 10_000;
            e.hitTick = sim.view().clock().tick() + 60;
            double x = e.x, y = e.y, px = sim.view().player().x(), py = sim.view().player().y();
            double dx = (x - px) / 1.2, dy = (y - py) / 1.2;
            boolean livre = sim.nav().lineClear(x, y, x + dx * 1.5, y + dy * 1.5) && !sim.nav().isBlockedAt(x + dx * 0.9, y + dy * 0.9)
                    && !sim.nav().isBlockedAt(x + dx * 1.17, y + dy * 1.17);
            List<SimEvent> ev = step(sim, pesado ? new Command.Ability(Combat.HEAVY) : new Command.Attack(e.id, false));
            if (!livre || ev.stream().noneMatch(v -> v instanceof SimEvent.Hit h && h.damage() > 0)) continue;
            assertEquals(pesado ? EnemyState.CHASE : EnemyState.WINDUP, e.state, "só o pesado corta o golpe anunciado");
            assertEquals(pesado, e.staggerUntil > sim.view().clock().tick(), "o pesado deixa um instante sem reagir");
            return Math.hypot(e.x - x, e.y - y);
        }
        return fail("nenhum golpe acertou em lugar aberto");
    }

    /** D-249: encostado numa parede, o golpe não atravessa o corpo para o outro lado. */
    @Test
    void recuoNaoAtravessaParede() {
        Simulation sim = Simulation.newGame(content, 3, ROAD);
        at(sim, 21);
        encounter(sim, "saqueadores_estrada");
        EnemyState e = first(sim);
        sim.view().enemies().removeIf(x -> x != e);
        World w = sim.stateWorld();
        int golpes = 0;
        for (int i = 0; i < 4000 && golpes < 60; i++) {
            e.health = 10_000;
            w.health = 10_000;
            w.stamina = 100;
            double x = e.x, y = e.y;
            if (!e.id.equals(sim.view().attackTarget())) sim.submit(new Command.Attack(e.id, true));
            sim.submit(new Command.Ability(Combat.HEAVY));
            for (SimEvent v : sim.step()) if (v instanceof SimEvent.Hit h && h.damage() > 0) golpes++;
            assertFalse(sim.nav().isBlockedAt(e.x, e.y), "o inimigo parou dentro de um obstáculo");
            assertFalse(sim.nav().isBlockedAt(w.player.x, w.player.y), "o jogador parou dentro de um obstáculo");
            assertTrue(Math.hypot(e.x - x, e.y - y) < 1.5, "salto grande demais");
        }
        assertTrue(golpes >= 20, "houve luta: " + golpes);
    }

    @Test
    void jogadorAbateLobo_treinaLuta_eLevaAPele() {
        Simulation sim = Simulation.newGame(content, 5, ROAD);
        at(sim, 21);
        World w = sim.stateWorld();
        w.inventory.put("machadinha", 1);
        step(sim, new Command.Equip("machadinha"));
        w.skills.put("luta", 70.0);
        encounter(sim, "lobos_estrada");
        EnemyState wolf = first(sim);
        String id = wolf.id;
        besides(sim, wolf, 1.2);
        w.health = 10_000; // o teste é sobre o golpe do jogador
        List<SimEvent> events = new ArrayList<>();
        for (int i = 0; i < 2000 && sim.combat().enemy(id) != null; i++) {
            EnemyState e = sim.combat().enemy(id);
            if (!e.hostile()) break;
            if (!id.equals(sim.view().attackTarget())) sim.submit(new Command.Attack(id, true));
            events.addAll(sim.step());
        }
        assertTrue(events.stream().anyMatch(e -> e instanceof SimEvent.Hit h && h.attacker().equals(Combat.PLAYER)
                && h.damage() > 0));
        assertTrue(sim.view().skills().get("luta") > 70, "Luta sobe lutando");
        boolean killed = sim.view().var(Combat.KILLS_VAR + "lobo") >= 1;
        boolean fled = events.stream().anyMatch(e -> e instanceof SimEvent.EnemyChanged c && c.what().equals("fugiu"));
        assertTrue(killed || fled, "o lobo cai ou foge");
        if (killed) assertTrue(sim.view().inventory().getOrDefault("pele_lobo", 0) >= 1);
    }

    @Test
    void rendido_poupar_saquear_ouExecutarDianteDeTestemunha() {
        Simulation sim = Simulation.newGame(content, 9, ROAD);
        at(sim, 17);
        encounter(sim, "saqueadores_estrada");
        List<EnemyState> two = List.copyOf(sim.view().enemies());
        two.forEach(e -> e.state = EnemyState.SURRENDERED);
        // saquear: leva o que ele tinha, e ele vai embora
        int money = sim.view().money();
        besides(sim, two.get(0), 1.5);
        List<SimEvent> ev = step(sim, new Command.Resolve(two.get(0).id, Combat.ROB));
        assertEquals(money + 5, sim.view().money());
        assertTrue(sim.view().inventory().containsKey("faca"));
        assertEquals(EnemyState.LEAVING, two.get(0).state);
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.EnemyChanged c && c.line() != null));
        // longe demais não dá
        ev = step(sim, new Command.Teleport(two.get(1).x + 6, two.get(1).y));
        if (Math.hypot(sim.view().playerX() - two.get(1).x, sim.view().playerY() - two.get(1).y) > Combat.RESOLVE_RANGE) {
            ev = step(sim, new Command.Resolve(two.get(1).id, Combat.EXECUTE));
            assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.Refused r && r.reason().equals("combate.longe")));
        }
        // executar à vista do comerciante do Posto: ele viu, e muda de ideia
        ActorView merchant = sim.view().npc("comerciante_posto");
        EnemyState other = two.get(1);
        other.x = merchant.x() + 2;
        other.y = merchant.y();
        besides(sim, other, 1.2);
        int opinion = sim.view().opinion("comerciante_posto");
        ev = step(sim, new Command.Resolve(other.id, Combat.EXECUTE));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.DeedSeen d && d.deedId().equals("execucao")));
        assertEquals(opinion - 50, sim.view().opinion("comerciante_posto"));
        assertNull(sim.combat().enemy(other.id));
    }

    @Test
    void jogadorSeRende_levamODinheiroEVaoEmbora() {
        Simulation sim = Simulation.newGame(content, 4, ROAD);
        at(sim, 18);
        sim.applyNow(List.of(new Effect.Give(null, 0, 12)));
        int money = sim.view().money();
        encounter(sim, "saqueadores_estrada");
        besides(sim, first(sim), 2.0);
        List<SimEvent> ev = step(sim, new Command.Surrender());
        SimEvent.PlayerSurrendered s = ev.stream().filter(e -> e instanceof SimEvent.PlayerSurrendered)
                .map(e -> (SimEvent.PlayerSurrendered) e).findFirst().orElseThrow();
        assertEquals(Math.round(money * Combat.ROB_FRACTION), s.moneyLost());
        assertEquals(money - s.moneyLost(), sim.view().money());
        assertTrue(sim.view().enemies().stream().noneMatch(EnemyState::hostile));
        // lobo não aceita rendição
        Simulation night = Simulation.newGame(content, 4, ROAD);
        at(night, 22);
        encounter(night, "lobos_estrada");
        besides(night, first(night), 2.0);
        ev = step(night, new Command.Surrender());
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.Refused r && r.reason().equals("combate.rendicao_ninguem")));
    }

    @Test
    void esquivaEvitaOGolpeAnunciado_eHabilidadesTemRecarga() {
        Simulation sim = Simulation.newGame(content, 2, ROAD);
        at(sim, 18);
        encounter(sim, "saqueadores_estrada");
        EnemyState e = first(sim);
        sim.view().enemies().removeIf(x -> x != e);
        besides(sim, e, 1.0);
        double health = sim.view().health();
        long now = sim.view().clock().tick();
        e.state = EnemyState.WINDUP;
        e.hitTick = now + 3;
        e.nextAttackTick = now + 10_000;
        List<SimEvent> ev = new ArrayList<>(step(sim, new Command.Dodge(0, 0)));
        for (int i = 0; i < 4; i++) ev.addAll(sim.step());
        assertTrue(ev.stream().anyMatch(x -> x instanceof SimEvent.Hit h && h.attacker().equals(e.id) && h.damage() == 0));
        assertEquals(health, sim.view().health(), 1e-9, "esquivando, nada acerta");
        assertTrue(sim.view().stamina() < sim.combat().maxStamina(), "esquivar cansa");

        sim.stateWorld().stamina = sim.combat().maxStamina();
        besides(sim, e, 1.0);
        ev = step(sim, new Command.Ability(Combat.PUSH));
        assertTrue(sim.combat().cooldownLeft(Combat.PUSH) > 0);
        assertTrue(ev.stream().anyMatch(x -> x instanceof SimEvent.EnemyChanged c && c.what().equals("empurrado")));
        ev = step(sim, new Command.Ability(Combat.PUSH));
        assertTrue(ev.stream().anyMatch(x -> x instanceof SimEvent.Refused r && r.reason().equals("combate.recarga")));
        sim.stateWorld().stamina = 3;
        ev = step(sim, new Command.Ability(Combat.HEAVY));
        assertTrue(ev.stream().anyMatch(x -> x instanceof SimEvent.Refused r && r.reason().equals("combate.sem_folego")));
    }

    @Test
    void emCombateNaoSeEsperaNemSalva_eFugirParaLongeFazODesistir(@TempDir Path dir) {
        Simulation sim = Simulation.newGame(content, 6, ROAD);
        at(sim, 18);
        encounter(sim, "saqueadores_estrada");
        besides(sim, first(sim), 3.0);
        sim.step();
        assertTrue(sim.combat().inCombat());
        long tick = sim.view().clock().tick();
        List<SimEvent> ev = step(sim, new Command.Wait(2));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.Refused r && r.reason().equals("combate.agora_nao")));
        assertTrue(sim.view().clock().tick() - tick < 5, "não esperou");
        assertThrows(SaveGame.SaveException.class, () -> sim.save(dir.resolve("x.etrava"), "x"));
        // corre para longe: eles desistem e voltam para onde estavam
        sim.stateWorld().health = 10_000;
        EnemyState e = first(sim);
        double far = 0;
        List<SimEvent> all = new ArrayList<>();
        for (var p : new double[][] {{33, 5}, {5, 5}, {35, 12}}) {
            double d = Math.hypot(p[0] - e.homeX, p[1] - e.homeY);
            if (d > far && !sim.nav().isBlockedAt(p[0], p[1])) {
                far = d;
                all.addAll(step(sim, new Command.Teleport(p[0], p[1])));
            }
        }
        for (int i = 0; i < 600; i++) all.addAll(sim.step());
        assertTrue(all.stream().anyMatch(x -> x instanceof SimEvent.EnemyChanged c && c.what().equals("desistiu")));
        assertFalse(sim.combat().inCombat());
    }

    @Test
    void ataqueNoMeioDoSonoInterrompe_eSaveGuardaOsInimigos(@TempDir Path dir) throws Exception {
        Simulation interrupted = null;
        for (long seed = 1; seed <= 40 && interrupted == null; seed++) {
            Simulation sim = Simulation.newGame(content, seed, ROAD);
            at(sim, 20.5);
            List<SimEvent> ev = step(sim, new Command.Sleep());
            if (ev.stream().anyMatch(e -> e instanceof SimEvent.TimeSkipped t && t.interrupted())
                    && !sim.view().enemies().isEmpty()) interrupted = sim;
        }
        assertNotNull(interrupted, "em 40 noites na estrada, ao menos uma deveria ter visita (RF-323)");
        Simulation sim = interrupted;
        int hour = sim.view().clock().hour();
        assertTrue(hour >= 20 || hour < 6, "acordou de noite: " + hour);
        // inimigos parados longe: dá para salvar, e o save os traz de volta
        step(sim, new Command.Teleport(5, 5));
        sim.view().enemies().forEach(e -> {
            e.state = EnemyState.IDLE;
            e.x = e.homeX = 33;
            e.y = e.homeY = 5;
        });
        assertFalse(sim.combat().inCombat());
        Path file = dir.resolve("noite.etrava");
        sim.save(file, "x");
        Simulation loaded = Simulation.load(content, file);
        assertEquals(sim.stateHash(), loaded.stateHash());
        assertEquals(sim.view().enemies().size(), loaded.view().enemies().size());
    }

    @Test
    void inimigosNaoFicamUmDentroDoOutro() {
        Simulation sim = Simulation.newGame(content, 21, ROAD);
        encounter(sim, "saqueadores_posto");
        assertTrue(sim.view().enemies().size() >= 3);
        besides(sim, first(sim), 6);
        for (int i = 0; i < 30 * 12; i++) {
            sim.stateWorld().health = sim.combat().maxHealth(); // só interessa onde eles param
            sim.step();
        }
        List<EnemyState> es = sim.view().enemies();
        for (int i = 0; i < es.size(); i++)
            for (int j = i + 1; j < es.size(); j++) {
                double d = Math.hypot(es.get(i).x - es.get(j).x, es.get(i).y - es.get(j).y);
                assertTrue(d > Combat.ENEMY_SPACING * 0.6, "inimigos sobrepostos: " + d + " m");
            }
    }

    @Test
    void tempoJogadoFicaNoCabecalhoDoSave_eNaoMudaOEstado(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(content, 8, "vila");
        Path a = dir.resolve("a.etrava"), b = dir.resolve("b.etrava");
        sim.save(a, "x", 3725);
        sim.save(b, "x");
        assertEquals(3725, SaveGame.readMeta(a).playedSeconds());
        assertEquals(0, SaveGame.readMeta(b).playedSeconds());
        assertEquals(Simulation.load(content, a).stateHash(), Simulation.load(content, b).stateHash());
    }

    @Test
    void saveDaVersao4CarregaComVidaCheia(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(content, 8, "vila");
        Path file = dir.resolve("v5.etrava");
        sim.save(file, "x");
        // reescreve o state.json como a versão 4 gravava: sem o bloco de combate
        Path old = dir.resolve("v4.etrava");
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(file));
                ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(old))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                in.transferTo(buf);
                String text = buf.toString(StandardCharsets.UTF_8);
                if (e.getName().equals("state.json")) {
                    var json = new com.fasterxml.jackson.databind.ObjectMapper().readTree(text);
                    ((com.fasterxml.jackson.databind.node.ObjectNode) json).remove("combat");
                    ((com.fasterxml.jackson.databind.node.ObjectNode) json).put("schemaVersion", 4);
                    text = json.toString();
                }
                out.putNextEntry(new ZipEntry(e.getName()));
                out.write(text.getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        Simulation loaded = Simulation.load(content, old);
        assertEquals(loaded.combat().maxHealth(), loaded.view().health(), 1e-9);
        assertEquals(loaded.combat().maxStamina(), loaded.view().stamina(), 1e-9);
        assertTrue(loaded.view().enemies().isEmpty());
    }

    // ---------------------------------------------------------------- estrutura, luz e agressão

    @Test
    void descerPeloBuraco_aEstruturaEEscura_eALamparinaAumentaOQueSeVe() {
        Simulation sim = Simulation.newGame(content, 12, "vila");
        at(sim, 12);
        assertEquals(Double.POSITIVE_INFINITY, sim.combat().lightRadius(), "de dia, no vilarejo, vê-se tudo");
        // o buraco só leva para baixo depois que a terra cede no campo de Bento (A3)
        var hole = content.area("vila").spots().get("buraco");
        step(sim, new Command.Teleport(hole.x() - 2, hole.y()));
        for (int i = 0; i < 45; i++) step(sim, new Command.MoveDir(1, 0));
        assertEquals("vila", sim.view().areaId(), "com a terra fechada, não há por onde descer");
        sim.applyNow(List.of(new Effect.SetProp("buraco_campo", "aberto")));
        step(sim, new Command.Teleport(hole.x() - 2, hole.y()));
        List<SimEvent> ev = new ArrayList<>();
        for (int i = 0; i < 90 && RUIN.equals(sim.view().areaId()) == false; i++)
            ev.addAll(step(sim, new Command.MoveDir(1, 0)));
        assertEquals(RUIN, sim.view().areaId(), "andar até o buraco é descer");
        step(sim, new Command.MoveDir(0, 0));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.AreaChanged a && a.toArea().equals(RUIN)));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.EnemiesAppeared a && a.encounterId().equals("vulto_camara")),
                "o que mora lá embaixo está no fundo da câmara");
        assertFalse(sim.combat().inCombat(), "longe, ainda não percebeu ninguém");
        assertEquals(Combat.DARK_LIGHT, sim.combat().lightRadius(), 1e-9);
        sim.stateWorld().inventory.put("lamparina", 1);
        step(sim, new Command.Equip("lamparina"));
        assertEquals(Combat.DARK_LIGHT + 6 * Combat.LIGHT_PER_POINT, sim.combat().lightRadius(), 1e-9);
        // o nicho tem o que não se explica
        sim.submit(new Command.OpenContainer("nicho_estrutura"));
        for (int i = 0; i < 600 && sim.view().trade() == null; i++) sim.step();
        assertNotNull(sim.view().trade(), "chegou ao nicho");
        assertTrue(sim.tradeView().offers().stream().anyMatch(o -> o.item().equals("placa_simbolos")));
        step(sim, new Command.CloseTrade());
    }

    @Test
    void empurrarUmMoradorEAgressao() {
        Simulation sim = Simulation.newGame(content, 13, ROAD);
        at(sim, 12);
        ActorView merchant = sim.view().npc("comerciante_posto");
        step(sim, new Command.Teleport(merchant.x() + 1, merchant.y()));
        int opinion = sim.view().opinion("comerciante_posto");
        List<SimEvent> ev = step(sim, new Command.Strike("comerciante_posto"));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.DeedSeen d && d.deedId().equals("agressao")));
        assertEquals(opinion - 45, sim.view().opinion("comerciante_posto"));
        assertTrue(ev.stream().anyMatch(e -> e instanceof SimEvent.AmbientLine l && "comerciante_posto".equals(l.npcId())));
    }

    @Test
    void vidaVoltaComOTempo_eUnguentoCura() {
        Simulation sim = Simulation.newGame(content, 14, "vila");
        sim.stateWorld().health = 20;
        sim.fastForward(hours(sim, 1));
        assertEquals(20 + 6 * Combat.HEAL_PER_10_MIN, sim.view().health(), 1e-9);
        sim.stateWorld().inventory.put("unguento_sal", 1);
        step(sim, new Command.UseItem("unguento_sal"));
        assertEquals(20 + 6 * Combat.HEAL_PER_10_MIN + 20, sim.view().health(), 1e-9);
    }

    // ---------------------------------------------------------------- combate com lados (R4-04b)

    private static final String ALIADA = "zz_companheira";
    private static ContentDb mundoComAliada;

    /** Cópia do content/ com a companheira de teste e a ficha dela (src/test/resources/grupo). */
    private static synchronized ContentDb mundoComAliada() throws Exception {
        if (mundoComAliada != null) return mundoComAliada;
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = Files.createTempDirectory("etrava-combate-aliada").resolve("content");
        try (var s = Files.walk(origem)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = copia.resolve(origem.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
        Path extra = Path.of(CombatTest.class.getResource("/grupo").toURI());
        for (String f : List.of("npcs/" + ALIADA + ".yaml", "npcs/zz_conhecida.yaml"))
            Files.copy(extra.resolve(f), copia.resolve(f));
        // allies.yaml: acrescentada à do conteúdo (que já tem a aliada_lanca do R4-08)
        for (String[] par : new String[][] {{"allies.yaml", "allies.yaml"}, {"deeds_extra.yaml", "deeds.yaml"}, {"textos_extra.yaml", "textos.yaml"}})
            Files.writeString(copia.resolve(par[1]), "\n" + Files.readString(extra.resolve(par[0])),
                    java.nio.file.StandardOpenOption.APPEND);
        return mundoComAliada = ContentDb.load(copia);
    }

    /** Estrada, a companheira no grupo ao lado do jogador, dois lobos aparecem. */
    private static Simulation lutaComAliada() throws Exception {
        Simulation sim = Simulation.newGame(mundoComAliada(), 5, ROAD);
        sim.applyNow(List.of(new Effect.Party(ALIADA, true)));
        for (int i = 0; i < 5; i++) sim.step();
        encounter(sim, "lobos_estrada");
        return sim;
    }

    private static void poe(Simulation sim, double x, double y, String quem) {
        if (quem == null) {
            sim.stateWorld().player.x = x;
            sim.stateWorld().player.y = y;
        } else {
            var a = sim.stateWorld().npcs.get(quem);
            a.x = x;
            a.y = y;
            a.path.clear();
        }
    }

    @Test
    void inimigoEscolheOAlvoMaisPerto_eNaoAlternaMaisQueACadaDoisSegundos() throws Exception {
        Simulation sim = lutaComAliada();
        EnemyState lobo = first(sim);
        double ex = lobo.x, ey = lobo.y;
        for (EnemyState o : sim.stateWorld().enemies) if (o != lobo) o.state = EnemyState.RETURN;
        lobo.homeX = ex;
        lobo.homeY = ey;
        // a aliada colada no lobo, o jogador longe: o alvo vira a aliada
        poe(sim, ex + 12, ey, null);
        poe(sim, ex + 1.5, ey, ALIADA);
        lobo.nextAttackTick = Long.MAX_VALUE; // só observa a escolha
        for (int i = 0; i < 70 && !ALIADA.equals(lobo.alvo); i++) sim.step();
        assertEquals(ALIADA, lobo.alvo, "o aliado mais perto vira o alvo");
        // histerese: trocando de lugar a cada 0,25 s, o alvo muda no máximo uma vez a cada 2 s
        int trocas = 0;
        String anterior = lobo.alvo;
        int ticks = 10 * etrava.sim.time.GameClock.TICKS_PER_SECOND;
        for (int i = 0; i < ticks; i++) {
            if (i % 8 == 0) {
                boolean aliadaPerto = (i / 8) % 2 == 1;
                poe(sim, ex + (aliadaPerto ? 12 : 1.5), ey, aliadaPerto ? ALIADA : null);
                poe(sim, ex + (aliadaPerto ? 1.5 : 12), ey, aliadaPerto ? null : ALIADA);
                lobo.x = ex;
                lobo.y = ey;
                lobo.path.clear();
            }
            sim.step();
            if (!java.util.Objects.equals(anterior, lobo.alvo)) trocas++;
            anterior = lobo.alvo;
        }
        assertTrue(trocas >= 1, "troca quando o outro fica mais perto");
        assertTrue(trocas <= 10 / 2 + 1, "trocou " + trocas + " vezes em 10 s");
    }

    @Test
    void aliadoAtacaOAlvoDoJogador_eCaiAZero() throws Exception {
        Simulation sim = lutaComAliada();
        EnemyState lobo = first(sim);
        sim.stateWorld().attackTarget = lobo.id;
        double vida = lobo.health;
        List<SimEvent> eventos = new ArrayList<>();
        for (int i = 0; i < 20 * etrava.sim.time.GameClock.TICKS_PER_SECOND && eventos.stream().noneMatch(
                e -> e instanceof SimEvent.Hit h && ALIADA.equals(h.attacker()) && h.damage() > 0); i++)
            eventos.addAll(sim.step());
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.Hit h && ALIADA.equals(h.attacker())
                && lobo.id.equals(h.target()) && h.damage() > 0), "a aliada feriu o alvo do jogador");
        assertTrue(lobo.health < vida || !sim.stateWorld().enemies.contains(lobo));

        // a aliada a zero: caída, evento, e os inimigos passam a ignorá-la
        var estado = sim.stateWorld().allies.get(ALIADA);
        estado.vida = 0.5;
        poe(sim, sim.view().playerX() + 14, sim.view().playerY(), null);
        List<SimEvent> depois = runUntil(sim, 20 * etrava.sim.time.GameClock.TICKS_PER_SECOND, SimEvent.AllyDown.class);
        if (depois.stream().noneMatch(e -> e instanceof SimEvent.AllyDown)) { // nada a feriu ainda: um lobo a alcança
            EnemyState outro = sim.stateWorld().enemies.stream().filter(EnemyState::hostile).findFirst().orElse(null);
            if (outro != null) {
                var a = sim.stateWorld().npcs.get(ALIADA);
                outro.x = a.x + 0.5;
                outro.y = a.y;
                outro.alvo = ALIADA;
                depois = runUntil(sim, 20 * etrava.sim.time.GameClock.TICKS_PER_SECOND, SimEvent.AllyDown.class);
            }
        }
        if (depois.stream().anyMatch(e -> e instanceof SimEvent.AllyDown)) {
            assertEquals(World.CAIDO, estado.estado);
            assertEquals(0, estado.vida, 1e-9);
            for (int i = 0; i < 3; i++) sim.step();
            for (EnemyState e : sim.stateWorld().enemies) assertFalse(ALIADA.equals(e.alvo), "ninguém mira quem caiu");
        } else {
            fail("a aliada não caiu");
        }
    }

    @Test
    void saveNoMeioDaLutaComAliada_mantemOMesmoHash(@TempDir Path dir) throws Exception {
        Simulation sim = lutaComAliada();
        EnemyState lobo = first(sim);
        var a = sim.stateWorld().npcs.get(ALIADA);
        lobo.alvo = ALIADA;
        for (int i = 0; i < 60; i++) sim.step();
        assertFalse(sim.stateWorld().enemies.isEmpty());
        World w = sim.stateWorld();
        String antes = SaveGame.hash(w);
        Path arquivo = dir.resolve("luta" + SaveGame.EXTENSION);
        SaveGame.write(arquivo, w, "teste");
        World lido = SaveGame.read(arquivo).world();
        assertEquals(antes, SaveGame.hash(lido));
        assertEquals(w.enemies.get(0).alvo, lido.enemies.get(0).alvo);
        assertEquals(w.allies.get(ALIADA).vida, lido.allies.get(ALIADA).vida, 1e-12);
        assertNotNull(a);
    }

    // ---------------------------------------------------------------- cair, morrer, arrastar (R4-05)

    @Test
    void aliadoCaidoLevantaNoFimDaLuta_comTrintaPorCentoDaVida() throws Exception {
        Simulation sim = lutaComAliada();
        var estado = sim.stateWorld().allies.get(ALIADA);
        estado.estado = World.CAIDO;
        besides(sim, first(sim), 5);
        estado.vida = 0;
        List<SimEvent> eventos = new ArrayList<>(sim.step());
        assertEquals(World.CAIDO, estado.estado, "a luta segue: continua caído");
        sim.stateWorld().enemies.clear();
        eventos.addAll(sim.step());
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.AllyUp u && ALIADA.equals(u.npc())));
        assertEquals(World.DE_PE, estado.estado);
        assertEquals(60 * Combat_VIDA, estado.vida, 1e-9);
    }

    private static final double Combat_VIDA = etrava.sim.combat.Aliados.VIDA_AO_LEVANTAR;

    @Test
    void zeroEmAreaLetal_matoOAliado_saiDoGrupo_comAtoMemoriaECronica() throws Exception {
        Simulation sim = Simulation.newGame(mundoComAliada(), 5, RUIN);
        sim.applyNow(List.of(new Effect.Party(ALIADA, true)));
        for (int i = 0; i < 5; i++) sim.step();
        encounter(sim, "vulto_camara");
        var a = sim.stateWorld().npcs.get(ALIADA);
        EnemyState vulto = first(sim);
        vulto.x = a.x + 0.5;
        vulto.y = a.y;
        vulto.alvo = ALIADA;
        vulto.state = EnemyState.CHASE;
        sim.stateWorld().allies.get(ALIADA).vida = 0.5;
        List<SimEvent> eventos = runUntil(sim, 20 * etrava.sim.time.GameClock.TICKS_PER_SECOND, SimEvent.AllyDied.class);
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.AllyDied d && ALIADA.equals(d.npc())), "morreu");
        World w = sim.stateWorld();
        assertFalse(w.noGrupo(ALIADA));
        assertFalse(w.allies.containsKey(ALIADA));
        assertEquals("dead", w.npcs.get(ALIADA).status);
        assertTrue(w.chronicle.stream().anyMatch(c -> c.type().equals("morte") && c.ref().equals(ALIADA)));
        assertTrue(w.chronicle.stream().anyMatch(c -> c.type().equals("ato") && c.ref().equals("companheira_morreu")));
        assertTrue(w.memories.getOrDefault("zz_conhecida", List.of()).stream()
                .anyMatch(m -> m.type().equals("companheira_morreu") && m.subject().equals(ALIADA)), "quem a conhecia lembra");
    }

    @Test
    void jogadorDerrotadoComAliadoDePe_eArrastado_semRoubo_noMesmoLugar_eSaveBate(@TempDir Path dir) throws Exception {
        Simulation sim = Simulation.newGame(mundoComAliada(), 5, ROAD);
        sim.applyNow(List.of(new Effect.Party(ALIADA, true)));
        for (int i = 0; i < 5; i++) sim.step();
        sim.stateWorld().moedas.put("cobre", 50);
        encounter(sim, "saqueadores_estrada");
        EnemyState inimigo = first(sim);
        besides(sim, inimigo, 0.8);
        sim.stateWorld().health = 1;
        double x = sim.view().playerX(), y = sim.view().playerY();
        long antes = sim.view().clock().tick();
        List<SimEvent> eventos = runUntil(sim, 3000, SimEvent.PlayerDefeated.class);
        SimEvent.PlayerDefeated d = eventos.stream().filter(e -> e instanceof SimEvent.PlayerDefeated)
                .map(e -> (SimEvent.PlayerDefeated) e).findFirst().orElseThrow(() -> new AssertionError("não perdeu"));
        assertEquals(0, d.moneyLost());
        assertTrue(d.itemsLost().isEmpty());
        assertEquals(50, sim.view().money(), "sem roubo");
        assertEquals(ROAD, sim.view().areaId());
        assertEquals(x, sim.view().playerX(), 1.5, "no mesmo lugar");
        assertEquals(y, sim.view().playerY(), 1.5, "no mesmo lugar");
        double horas = (d.toTick() - d.fromTick()) / (double) sim.view().clock().ticksPerHour();
        assertTrue(horas >= 1 && horas <= 2.01, "dormiu " + horas);
        assertTrue(sim.view().clock().tick() - antes >= hours(sim, 1));
        assertTrue(sim.stateWorld().chronicle.stream().anyMatch(c -> c.type().equals("jogador.derrotado")
                && c.text().contains("Arrastado pelo grupo")), "o texto vem de textos.yaml");
        World w = sim.stateWorld();
        String hash = SaveGame.hash(w);
        Path arq = dir.resolve("arrasto" + SaveGame.EXTENSION);
        SaveGame.write(arq, w, "teste");
        assertEquals(hash, SaveGame.hash(SaveGame.read(arq).world()));
    }
}
