package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.save.SaveGame;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** F4-03: aluguel vence a cada período; atraso avisa; no dia da tolerância o quarto é despejado, sem o jogador lá (FT-07). */
class AluguelTest {
    private static ContentDb db;
    private static final String ID = "prova_quarto";

    @BeforeAll
    static void carregar() {
        db = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    /** Operário de Fornal, com fichas para pagar, na rua (fora do quarto). */
    private static Simulation novo() {
        Simulation sim = Simulation.newGame(db, 7, null, Simulation.PACE_NORMAL, "fornal");
        sim.stateWorld().moedas.put("ficha", 20);
        sim.submit(new Command.EnterArea("fornal_fundo", "oficina_porta"));
        sim.step();
        return sim;
    }

    /** Passa horas até o começo do dia {@code dia}; devolve os eventos. */
    private static List<SimEvent> ate(Simulation sim, int dia) {
        List<SimEvent> eventos = new ArrayList<>();
        while (sim.stateWorld().clock.day() < dia) {
            sim.submit(new Command.Wait(1));
            eventos.addAll(sim.step());
        }
        return eventos;
    }

    /** O operário também falta ao turno nestes dias (F4-02): −3 na companhia por falta. */
    private static int companhiaDoTurno(World w) { return -3 * w.turno.values().stream().mapToInt(Integer::intValue).sum(); }

    private static long quantos(List<SimEvent> eventos, Class<?> tipo) { return eventos.stream().filter(tipo::isInstance).count(); }

    @Test
    void semPagarDespejaNoDiaSeteMaisTresSemOJogadorNoQuarto() {
        Simulation sim = novo();
        World w = sim.stateWorld();
        List<SimEvent> eventos = ate(sim, 7);
        assertEquals(1, quantos(eventos, SimEvent.RentDue.class), "vence no dia 7");
        assertFalse(w.flag("despejado." + ID));
        eventos.addAll(ate(sim, 8));
        assertEquals(1, quantos(eventos, SimEvent.RentWarning.class), "aviso no atraso 1");
        assertTrue(w.chronicle.stream().anyMatch(c -> c.type().equals("aluguel")));
        eventos.addAll(ate(sim, 9));
        assertFalse(w.flag("despejado." + ID), "ainda não");
        eventos.addAll(ate(sim, 10));
        assertTrue(w.flag("despejado." + ID), "despejado no dia 7 + 3");
        assertEquals(1, quantos(eventos, SimEvent.Evicted.class));
        assertTrue(w.containers.get("bau_quarto").isEmpty(), "o baú esvaziou");
        assertEquals(2, w.containers.get("rua_quarto").get("pregos"));
        assertEquals(1, w.containers.get("rua_quarto").get("pao"));
        assertEquals(-5 + companhiaDoTurno(w), w.grupos.get("companhia"), "só o despejo, fora as faltas ao turno (F4-02)");
        assertTrue(w.chronicle.stream().anyMatch(c -> c.type().equals("despejo")));
        assertEquals(20, w.dinheiro("ficha"), "nenhum pagamento");
    }

    @Test
    void pagarNoDiaOitoEvitaODespejo() {
        Simulation sim = novo();
        World w = sim.stateWorld();
        ate(sim, 8);
        sim.submit(new Command.PayRent(ID));
        sim.step();
        assertEquals(14, w.dinheiro("ficha"));
        List<SimEvent> eventos = ate(sim, 16);
        assertFalse(w.flag("despejado." + ID));
        assertEquals(0, quantos(eventos, SimEvent.Evicted.class));
        assertEquals(2, w.containers.get("bau_quarto").get("pregos"), "o baú ficou onde estava");
        assertEquals(companhiaDoTurno(w), w.grupos.get("companhia"), "sem despejo; só as faltas ao turno (F4-02)");
    }

    @Test
    void pagarDepoisDoDespejoReabreOQuartoMasOBauNaoVolta() {
        Simulation sim = novo();
        World w = sim.stateWorld();
        ate(sim, 11);
        assertTrue(w.flag("despejado." + ID));
        // dormir na cama do quarto despejado é recusado com motivo
        var cama = db.area("fornal_oficina").spots().get("cama");
        sim.submit(new Command.EnterArea("fornal_oficina", "porta"));
        sim.step();
        w.player.x = cama.x();
        w.player.y = cama.y();
        sim.submit(new Command.Sleep());
        List<SimEvent> recusa = sim.step();
        assertTrue(recusa.contains(new SimEvent.Refused("aluguel.despejado")));
        // pagar reabre
        sim.submit(new Command.PayRent(ID));
        sim.step();
        assertFalse(w.flag("despejado." + ID));
        sim.submit(new Command.Sleep());
        List<SimEvent> dormiu = sim.step();
        assertFalse(dormiu.contains(new SimEvent.Refused("aluguel.despejado")));
        assertTrue(w.containers.get("bau_quarto").isEmpty(), "o que está na rua fica na rua");
        assertEquals(2, w.containers.get("rua_quarto").get("pregos"));
    }

    @Test
    void semDinheiroRecusaESaveSoGravaOQueSaiuDoPadrao() {
        Simulation sim = novo();
        World w = sim.stateWorld();
        String padrao = SaveGame.hash(w);
        w.moedas.put("ficha", 0);
        sim.submit(new Command.PayRent(ID));
        assertTrue(sim.step().contains(new SimEvent.Refused("aluguel.sem_dinheiro")));
        w.moedas.put("ficha", 20);
        ate(sim, 8);
        String atrasado = SaveGame.hash(w);
        assertNotEquals(padrao, atrasado);
        assertTrue(SaveGame.toJson(w).has("aluguel"), "atrasado sai do padrão e é gravado");
        assertFalse(padrao.isEmpty());
    }

    @Test
    void outraOrigemNaoTemAluguelNemContainerNoSave() {
        Simulation sim = Simulation.newGame(db, 7, null, Simulation.PACE_NORMAL);
        World w = sim.stateWorld();
        assertTrue(w.aluguel.isEmpty());
        assertFalse(w.containers.containsKey("bau_quarto"));
        assertFalse(w.containers.containsKey("rua_quarto"));
    }
}
