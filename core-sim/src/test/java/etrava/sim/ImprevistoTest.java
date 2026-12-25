package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.IncidentDef;
import etrava.sim.content.JobDef;
import etrava.sim.economy.Economy;
import etrava.sim.save.SaveGame;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Imprevistos no meio do trabalho (D-226). */
class ImprevistoTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static List<SimEvent> passo(Simulation sim, Command c) {
        sim.submit(c);
        return sim.step();
    }

    @Test
    void oPrimeiroServicoParaNoMeioEDepoisSegue(@TempDir Path dir) {
        Simulation sim = Simulation.newGame(content, 6, null);
        List<SimEvent> e = passo(sim, new Command.Work("oficina"));
        assertTrue(e.stream().noneMatch(x -> x instanceof SimEvent.JobFinished));
        assertTrue(sim.view().dialogue().narrada());
        assertEquals(8, sim.view().clock().hour(), "metade das quatro horas");
        assertThrows(SaveGame.SaveException.class, () -> sim.save(dir.resolve("a.etrava"), ""));
        e = new ArrayList<>();
        for (int i = 0; i < 20 && sim.view().dialogue() != null; i++) {
            int n = sim.view().dialogue().choices().size();
            e.addAll(passo(sim, n == 0 ? new Command.Advance() : new Command.Choose(n - 1)));
        }
        SimEvent.JobFinished fim = (SimEvent.JobFinished) e.stream().filter(x -> x instanceof SimEvent.JobFinished).findFirst().orElseThrow();
        assertEquals(4.0, fim.hours(), 1e-9);
        assertEquals(10, sim.view().clock().hour());
        assertEquals(1, sim.view().chronicle().stream().filter(c -> c.type().equals("trabalho")).count());
    }

    /** Todo imprevisto abre, tem saída por qualquer caminho e deixa o serviço terminar, sem sobra para o próximo. */
    @Test
    void todosTerminamPorQualquerCaminho() {
        for (IncidentDef inc : content.incidents().values()) {
            for (int s = 0; s < 25; s++) {
                Random r = new Random(s);
                Simulation sim = Simulation.newGame(content, s, null);
                sim.stateWorld().somar(20);
                sim.applyNow(List.of(new etrava.sim.rules.Effect.Give("maca", 1, 0)));
                JobDef job = content.jobs().get(inc.jobList().get(0));
                sim.stateWorld().dialogue = null;
                List<SimEvent> e = new ArrayList<>();
                assertTrue(abrir(sim, inc.id(), job, e), inc.id());
                for (int i = 0; i < 20 && sim.view().dialogue() != null; i++) {
                    var d = sim.view().dialogue();
                    assertFalse(d.text().isBlank(), inc.id());
                    e.addAll(passo(sim, d.choices().isEmpty() ? new Command.Advance() : new Command.Choose(r.nextInt(d.choices().size()))));
                }
                assertNull(sim.view().dialogue(), inc.id());
                assertEquals(1, e.stream().filter(x -> x instanceof SimEvent.JobFinished).count(), inc.id());
                assertFalse(sim.stateWorld().vars.containsKey(Economy.PAGA_DO_IMPREVISTO), inc.id());
                assertFalse(sim.stateWorld().flag(Economy.LARGOU), inc.id());
                assertTrue(sim.view().money() >= 0);
            }
        }
    }

    private static boolean abrir(Simulation sim, String id, JobDef job, List<SimEvent> e) {
        var w = sim.stateWorld();
        w.trabalhoParado = new etrava.sim.world.World.TrabalhoParado(job.id(), w.clock.tick(), 100, false);
        return sim.abrirImprevisto(id, job.id(), e);
    }

    @Test
    void cadaUmAconteceUmaVezEODiaSemImprevistoCorreInteiro() {
        Simulation sim = Simulation.newGame(content, 9, null);
        JobDef oficina = content.jobs().get("oficina");
        List<String> vistos = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            String id = sim.economy().imprevisto(oficina);
            if (id == null) continue;
            vistos.add(id);
            sim.economy().viveuImprevisto(id);
        }
        assertEquals(vistos.size(), vistos.stream().distinct().count());
        assertEquals(content.incidents().values().stream().filter(x -> x.jobList().contains("oficina")).count(), vistos.size());
    }

    /** D-230: Esc na primeira tela vale a última escolha, com o preço dela. */
    @Test
    void escValeAEscolhaSemRisco() {
        for (IncidentDef inc : content.incidents().values()) {
            int[] paga = new int[2];
            for (int jeito = 0; jeito < 2; jeito++) {
                Simulation sim = Simulation.newGame(content, 5, null);
                sim.stateWorld().somar(20);
                sim.applyNow(List.of(new etrava.sim.rules.Effect.Give("maca", 1, 0)));
                assertTrue(abrir(sim, inc.id(), content.jobs().get(inc.jobList().get(0)), new ArrayList<>()), inc.id());
                for (int i = 0; i < 20 && sim.view().dialogue() != null; i++) {
                    int n = sim.view().dialogue().choices().size();
                    passo(sim, n == 0 ? new Command.Advance() : jeito == 0 ? new Command.Choose(n - 1) : new Command.LeaveDialogue());
                }
                assertNull(sim.view().dialogue(), inc.id());
                paga[jeito] = sim.view().money();
            }
            assertEquals(paga[0], paga[1], inc.id());
        }
    }

    /** Pegar as moedas do tropeiro e virar as costas não sai de graça. */
    @Test
    void escNaoLivraDoTropeiro() {
        Simulation sim = Simulation.newGame(content, 3, null);
        int antes = sim.view().money();
        assertTrue(abrir(sim, "inc_caixa", content.jobs().get("oficina"), new ArrayList<>()));
        passo(sim, new Command.Choose(0));
        assertEquals(antes + 4, sim.view().money());
        List<SimEvent> e = passo(sim, new Command.LeaveDialogue());
        SimEvent.JobFinished fim = (SimEvent.JobFinished) e.stream().filter(x -> x instanceof SimEvent.JobFinished).findFirst().orElseGet(
                () -> sim.step().stream().filter(x -> x instanceof SimEvent.JobFinished).findFirst().orElseThrow());
        assertEquals(antes + fim.pay(), sim.view().money());
    }
}
