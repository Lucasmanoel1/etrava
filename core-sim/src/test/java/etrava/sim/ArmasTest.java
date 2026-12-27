package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** D-251: armas que se jogam diferente (faca, martelo, lança curta) e a guarda dos inimigos. */
class ArmasTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    /** Um só inimigo do encontro, a {@code dist} metros num lugar aberto, e o jogador com a arma na mão. */
    private static Simulation luta(long semente, String arma, double dist) {
        Simulation sim = Simulation.newGame(content, semente, "estrada");
        sim.applyNow(List.of(new Effect.Give(arma, 1, 0)));
        sim.submit(new Command.Equip(arma));
        sim.stepPaused();
        World w = sim.stateWorld();
        w.enemies.clear();
        sim.applyNow(List.of(new Effect.Encounter("saqueadores_estrada")));
        EnemyState e = w.enemies.get(0);
        w.enemies.removeIf(x -> x != e);
        w.skills.put("luta", 100.0); // quase não erra
        w.health = 10_000;
        e.health = 10_000;
        for (int i = 0; i < 16; i++) {
            double dx = Math.cos(i * Math.PI / 8), dy = Math.sin(i * Math.PI / 8);
            if (sim.nav().isBlockedAt(e.x + dx * dist, e.y + dy * dist)
                    || !sim.nav().lineClear(e.x + dx * dist, e.y + dy * dist, e.x - dx * 2, e.y - dy * 2)) continue;
            w.player.x = e.x + dx * dist;
            w.player.y = e.y + dy * dist;
            e.state = EnemyState.CHASE;
            e.nextAttackTick = Long.MAX_VALUE / 2; // só apanha
            return sim;
        }
        return fail("nenhum lugar aberto");
    }

    private static EnemyState alvo(Simulation sim) { return sim.stateWorld().enemies.get(0); }

    /** Um golpe comum neste tick; os eventos dele, ou null se errou. */
    private static List<SimEvent> golpe(Simulation sim) {
        World w = sim.stateWorld();
        w.attackReadyTick = 0;
        w.stamina = 100;
        sim.submit(new Command.Attack(alvo(sim).id, false));
        List<SimEvent> ev = new ArrayList<>(sim.step());
        return ev.stream().anyMatch(v -> v instanceof SimEvent.Hit h && h.damage() > 0) ? ev : null;
    }

    private static double dano(List<SimEvent> ev) {
        return ev.stream().filter(v -> v instanceof SimEvent.Hit).mapToDouble(v -> ((SimEvent.Hit) v).damage()).findFirst().orElse(0);
    }

    private static boolean houve(List<SimEvent> ev, String what) {
        return ev.stream().anyMatch(v -> v instanceof SimEvent.EnemyChanged c && c.what().equals(what));
    }

    private interface Preparo { void em(Simulation sim, EnemyState e); }

    /** O primeiro golpe que acerta, em partidas novas, com o inimigo preparado. */
    private static Object[] acerto(String arma, double dist, Preparo preparo) {
        for (long s = 1; s < 60; s++) {
            Simulation sim = luta(s, arma, dist);
            preparo.em(sim, alvo(sim));
            List<SimEvent> ev = golpe(sim);
            if (ev != null) return new Object[] {sim, ev};
        }
        return fail("nenhum golpe acertou");
    }

    @SuppressWarnings("unchecked")
    private static List<SimEvent> eventos(Object[] a) { return (List<SimEvent>) a[1]; }

    private static double media(String arma, double dist, Preparo preparo) {
        double soma = 0;
        int n = 0;
        for (long s = 1; s <= 25; s++) {
            Simulation sim = luta(s, arma, dist);
            preparo.em(sim, alvo(sim));
            List<SimEvent> ev = golpe(sim);
            if (ev == null) continue;
            soma += dano(ev);
            n++;
        }
        assertTrue(n > 10, "acertos: " + n);
        return soma / n;
    }

    private static void guarda(Simulation sim, EnemyState e) {
        e.state = EnemyState.GUARD;
        e.hitTick = sim.view().clock().tick() + 60;
    }

    @Test
    void cadaArmaTemAlcanceERitmo() {
        Combat faca = luta(1, "faca", 3).combat(), martelo = luta(1, "martelo", 3).combat(), lanca = luta(1, "lanca_curta", 3).combat();
        assertTrue(faca.playerReach() < martelo.playerReach() && martelo.playerReach() < lanca.playerReach());
        assertTrue(faca.attackInterval() * 2 <= martelo.attackInterval(), "a faca bate duas vezes no tempo de uma martelada");
        assertTrue(faca.attackCost() < martelo.attackCost());
        assertEquals(Combat.PLAYER_REACH, martelo.playerReach(), "sem o número, vale o padrão");
    }

    @Test
    void lancaAcertaDeOndeAFacaNaoChega() {
        assertNotNull(acerto("lanca_curta", 2.2, (s, e) -> {}));
        for (long s = 1; s < 10; s++) assertNull(golpe(luta(s, "faca", 2.2)));
    }

    @Test
    void lancaSeguraQuemAvanca_eDeColadoViraPau() {
        Object[] a = acerto("lanca_curta", 2.0, (s, e) -> {});
        Simulation sim = (Simulation) a[0];
        EnemyState e = alvo(sim);
        assertTrue(Math.hypot(e.x - sim.view().playerX(), e.y - sim.view().playerY()) > 2.2, "cedeu");
        assertTrue(e.staggerUntil > sim.view().clock().tick(), "parou um instante");
        double longe = media("lanca_curta", 2.0, (s, x) -> {}), colado = media("lanca_curta", 0.95, (s, x) -> {});
        assertTrue(colado < longe * 0.65, colado + " contra " + longe);
    }

    @Test
    void facaDoiMaisEmQuemArmouOGolpe() {
        double parado = media("faca", 1.2, (s, e) -> {});
        double armando = media("faca", 1.2, (s, e) -> {
            e.state = EnemyState.WINDUP;
            e.hitTick = s.view().clock().tick() + 60;
        });
        assertTrue(armando > parado * 1.6, armando + " contra " + parado);
        assertTrue(houve(eventos(acerto("faca", 1.2, (s, e) -> e.staggerUntil = s.view().clock().tick() + 60)), "brecha"));
    }

    @Test
    void marteloQuebraAGuarda_eAFacaNao() {
        Object[] a = acerto("martelo", 1.2, ArmasTest::guarda);
        Simulation sim = (Simulation) a[0];
        assertTrue(houve(eventos(a), "guarda_quebrada"));
        assertEquals(EnemyState.CHASE, alvo(sim).state);
        assertTrue(alvo(sim).staggerUntil > sim.view().clock().tick() + 30, "ficou aberto");

        Object[] f = acerto("faca", 1.2, ArmasTest::guarda);
        assertTrue(houve(eventos(f), "aparou"));
        assertEquals(EnemyState.GUARD, alvo((Simulation) f[0]).state, "a guarda continua de pé");
        assertTrue(media("faca", 1.2, ArmasTest::guarda) < media("faca", 1.2, (s, e) -> {}) * 0.6);
    }

    @Test
    void golpePesadoEEmpurraoAbremAGuarda() {
        for (String habilidade : Combat.ABILITIES) {
            boolean abriu = false;
            for (long s = 1; s < 40 && !abriu; s++) {
                Simulation sim = luta(s, "faca", 1.2);
                guarda(sim, alvo(sim));
                sim.submit(new Command.Ability(habilidade));
                abriu = houve(sim.step(), "guarda_quebrada") && !EnemyState.GUARD.equals(alvo(sim).state);
            }
            assertTrue(abriu, habilidade);
        }
    }

    @Test
    void saqueadorErgueAGuardaEDepoisBaixa() {
        for (long s = 1; s < 200; s++) {
            Simulation sim = luta(s, "machadinha", 1.2);
            List<SimEvent> ev = golpe(sim);
            if (ev == null || !houve(ev, "guardou")) continue;
            EnemyState e = alvo(sim);
            assertEquals(EnemyState.GUARD, e.state);
            assertTrue(sim.combat().inCombat());
            for (int i = 0; i < Combat.GUARD_TIME * 30 + 2; i++) sim.step();
            assertNotEquals(EnemyState.GUARD, e.state, "a guarda não dura para sempre");
            return;
        }
        fail("ninguém ergueu a guarda");
    }

    /** Bicho não se guarda, e quem briga de soco também não: a dificuldade das brigas (D-250) não muda. */
    @Test
    void quemSeGuarda() {
        assertTrue(content.enemies().get("desertor").guard() > content.enemies().get("saqueador").guard());
        for (String id : List.of("lobo", "cao_guarda", "vulto", "brigao", "bebado", "cobrador"))
            assertEquals(0, content.enemies().get(id).guard(), id);
    }
}
