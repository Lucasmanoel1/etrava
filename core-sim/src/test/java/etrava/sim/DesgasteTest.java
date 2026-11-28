package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.PropPlacement;
import etrava.sim.economy.Desgaste;
import etrava.sim.rules.Effect;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** F4-04: desgaste por tipo de item, efeito no dano e no preço, conserto na bancada, save. */
class DesgasteTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation sim() {
        return Simulation.newGame(content, 7, null);
    }

    private static List<SimEvent> step(Simulation sim, Command... commands) {
        for (Command c : commands) sim.submit(c);
        return sim.step();
    }

    @Test
    void facaPerdeOCorteEm40Golpes() {
        Simulation sim = sim();
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Give("faca", 1, 0)));
        step(sim, new Command.Equip("faca"));
        Desgaste d = new Desgaste(content, w);
        List<SimEvent> eventos = new ArrayList<>();
        for (int i = 0; i < 20; i++) d.golpe(eventos);
        assertEquals(50.0, d.de("faca"), 1e-9);
        assertEquals(List.of(new SimEvent.ItemWorn("faca", 50)), eventos);
        assertEquals(1.0, d.fator("faca"), 1e-9, "a 50 % ainda corta inteiro");
        for (int i = 0; i < 19; i++) d.golpe(eventos);
        assertEquals(1, eventos.size(), "39 golpes: só a marca de 50 %");
        d.golpe(eventos);
        assertEquals(100.0, d.de("faca"), 1e-9);
        assertEquals(new SimEvent.ItemWorn("faca", 100), eventos.get(1));
        assertEquals(0.5, d.fator("faca"), 1e-9, "a 100 % o dano cai à metade");
        assertEquals(1.5, 3.0 * d.fator("faca"), 1e-9);
        d.golpe(eventos); // não quebra, não passa de 100 e não repete o evento
        assertEquals(100.0, d.de("faca"), 1e-9);
        assertEquals(2, eventos.size());
        assertEquals("faca", w.equipment.get("mainHand"), "não some");
    }

    @Test
    void golpeRealNoCombateGastaAFaca() {
        Simulation sim = sim();
        step(sim, new Command.EnterArea("estrada", null));
        sim.stateWorld().enemies.clear();
        sim.applyNow(List.of(new Effect.Give("faca", 1, 0), new Effect.Encounter("lobos_estrada")));
        step(sim, new Command.Equip("faca"));
        for (int i = 0; i < 1500 && sim.stateWorld().desgaste.getOrDefault("faca", 0.0) <= 0; i++) {
            if (!sim.view().enemies().isEmpty() && sim.view().attackTarget() == null)
                sim.submit(new Command.Attack(sim.view().enemies().get(0).id, true));
            sim.step();
        }
        assertTrue(sim.stateWorld().desgaste.getOrDefault("faca", 0.0) > 0, "o golpe dado gasta a faca");
    }

    @Test
    void semDurabilidadeNaoGasta_eVendaCaiComODesgaste() {
        World w = sim().stateWorld();
        Desgaste d = new Desgaste(content, w);
        List<SimEvent> eventos = new ArrayList<>();
        d.gastar("pao", 100, eventos); // sem durability
        d.gastar("martelo", 100, eventos);
        assertEquals(0, d.de("martelo"));
        assertTrue(eventos.isEmpty());
        w.desgaste.put("faca", 100.0);
        assertEquals(0.5, d.fatorVenda("faca"), 1e-9);
        w.desgaste.put("faca", 40.0);
        assertEquals(0.8, d.fatorVenda("faca"), 1e-9);
    }

    @Test
    void desgasteEPorTipo_eSomeQuandoAQuantidadeChegaAZero() {
        Simulation sim = sim();
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Give("faca", 2, 0)));
        w.desgaste.put("faca", 30.0);
        sim.economy().take("faca", 1);
        assertEquals(30.0, w.desgaste.get("faca"), "ainda resta uma: o número é do tipo");
        sim.economy().take("faca", 1);
        assertFalse(w.desgaste.containsKey("faca"), "acabaram as facas: o desgaste some");
    }

    @Test
    void roupaDoCorpoGastaPorDia() {
        Simulation sim = sim();
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Give("gibao_couro", 1, 0)));
        step(sim, new Command.Equip("gibao_couro"));
        sim.fastForward(3L * sim.view().clock().ticksPerDay());
        assertEquals(3 * 100.0 / 90, w.desgaste.get("gibao_couro"), 1e-6);
    }

    @Test
    void consertarNaBancadaVolta_eExigeBancadaEMaterial() {
        Simulation sim = sim();
        World w = sim.stateWorld();
        String area = sim.view().areaId();
        PropPlacement bancada = content.area(area).props().stream()
                .filter(p -> p.propId().contains("bancada")).findFirst().orElseThrow();
        sim.applyNow(List.of(new Effect.Give("faca", 1, 0), new Effect.Give("sucata", 2, 0)));
        w.desgaste.put("faca", 100.0);

        step(sim, new Command.Teleport(bancada.x() + 30, bancada.y() + 30));
        List<SimEvent> longe = step(sim, new Command.Repair("faca"));
        assertTrue(longe.contains(new SimEvent.Refused("conserto.sem_bancada")));
        assertEquals(100.0, w.desgaste.get("faca"));

        step(sim, new Command.Teleport(bancada.x(), bancada.y() + 1));
        long antes = w.clock.tick();
        step(sim, new Command.Repair("faca"));
        assertFalse(w.desgaste.containsKey("faca"), "Ofício 20 ≥ 10: zera");
        assertEquals(1, w.inventory.get("sucata"), "gasta 1 material");
        assertTrue(w.clock.tick() - antes >= w.clock.ticksPerHour(), "leva 1 h");

        // Ofício abaixo do mínimo: só metade
        w.desgaste.put("faca", 80.0);
        w.skills.put("oficio", 5.0);
        step(sim, new Command.Repair("faca"));
        assertEquals(40.0, w.desgaste.get("faca"), 1e-9);
        assertEquals(0, w.inventory.getOrDefault("sucata", 0));

        w.desgaste.put("faca", 40.0);
        assertTrue(step(sim, new Command.Repair("faca")).contains(new SimEvent.Refused("conserto.sem_material")));
    }

    @Test
    void desgasteVaiParaOSaveEVolta(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        Simulation sim = sim();
        sim.stateWorld().desgaste.put("faca", 62.5);
        Path arq = dir.resolve("s.json");
        etrava.sim.save.SaveGame.write(arq, sim.stateWorld(), "teste");
        World lido = etrava.sim.save.SaveGame.read(arq).world();
        assertEquals(62.5, lido.desgaste.get("faca"));
    }
}
