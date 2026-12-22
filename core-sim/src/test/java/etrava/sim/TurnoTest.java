package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.ShiftDef;
import etrava.sim.save.SaveGame;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** F4-02: turno com cota e multa (cumpre, fica abaixo, falta sem o jogador) e o save só do que mudou. */
class TurnoTest {
    private static ContentDb db;

    @BeforeAll
    static void carregar() throws Exception {
        db = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation fornal() { return Simulation.newGame(db, 7, null, Simulation.PACE_NORMAL, "fornal"); }

    @Test
    void cumpreACotaESobeOGrupo() {
        Simulation sim = fornal();
        World w = sim.stateWorld();
        int antes = w.grupos.get("turno");
        int dinheiro = w.dinheiro();
        List<SimEvent> eventos = new ArrayList<>();
        sim.economy().finishJob(db.jobs().get("turno_caldeiraria"), 6, false, false, eventos);
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.ShiftDone), eventos.toString());
        assertEquals(antes + 1, w.grupos.get("turno"));
        assertEquals(dinheiro + 6, w.dinheiro());
    }

    @Test
    void ficaAbaixoDaCotaEPagaMulta() {
        Simulation sim = fornal();
        World w = sim.stateWorld();
        int antes = w.grupos.get("turno");
        int dinheiro = w.dinheiro();
        List<SimEvent> eventos = new ArrayList<>();
        sim.economy().finishJob(db.jobs().get("turno_caldeiraria"), 3, false, false, eventos);
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.QuotaMissed), eventos.toString());
        assertEquals(antes - 2, w.grupos.get("turno"));
        assertEquals(dinheiro + 3 - 2, w.dinheiro()); // meia paga (3) menos a multa (2)
    }

    @Test
    void faltaTresDiasSemOJogadorESomaTresMultas() {
        Simulation sim = fornal();
        World w = sim.stateWorld();
        ShiftDef turno = db.shifts().get("turno_caldeiraria");
        int companhia = w.grupos.get("companhia");
        long dia = w.clock.ticksPerDay();
        sim.fastForward(dia * 3 - w.clock.tick() % dia + 1); // até logo depois da meia-noite do dia 4 (dias 1, 2 e 3 sem turno)
        assertEquals(4, w.clock.day());
        assertEquals(3 * turno.fine(), w.dividas.get("companhia"));
        assertEquals(3, w.turno.get("turno_caldeiraria"));
        assertEquals(companhia - 9, w.grupos.get("companhia"));
        assertEquals(3, w.chronicle.stream().filter(c -> c.type().equals("turno")).count());
        // o save guarda o que saiu do padrão e volta igual
        World lido = SaveGame.fromJson(SaveGame.toJson(w));
        assertEquals(w.dividas, lido.dividas);
        assertEquals(w.turno, lido.turno);
        assertEquals(w.turnoConferido, lido.turnoConferido);
    }

    @Test
    void foraDaOrigemDoTurnoNadaAcontece() {
        Simulation sim = Simulation.newGame(db, 7, null, Simulation.PACE_NORMAL);
        long dia = sim.stateWorld().clock.ticksPerDay();
        sim.fastForward(dia * 3);
        assertTrue(sim.stateWorld().dividas.isEmpty());
        assertEquals(0, sim.stateWorld().turnoConferido);
    }

    /** D-211: depois do turno (que acaba ao meio-dia) ainda dá para pegar cada serviço de meio dia, pela conversa. */
    @Test
    void haServicoDepoisDoTurno() {
        String[][] servicos = {{"fn_emil", "carga_mercado"}, {"fn_trenk", "torno_trenk"}, {"fn_lom", "roupa_cortico"}};
        for (String[] s : servicos) {
            var job = db.jobs().get(s[1]);
            Simulation sim = fornal();
            World w = sim.stateWorld();
            for (String i : db.incidents().keySet()) w.flags.put(etrava.sim.economy.Economy.IMPREVISTO + i, true); // D-226
            sim.fastForward(w.clock.ticksPerDay() * 13 / 24 - w.clock.tick()); // 13 h do primeiro dia
            String[] onde = job.at().split("/");
            sim.submit(new etrava.sim.api.Command.EnterArea(onde[0], null));
            sim.step();
            var ponto = db.area(onde[0]).spots().get(onde[1]);
            w.player.x = ponto.x();
            w.player.y = ponto.y();
            assertTrue(sim.economy().canWork(job), s[1] + " às 13 h, perto de " + s[0]);
            int dinheiro = w.dinheiro();
            sim.submit(new etrava.sim.api.Command.Work(s[1]));
            for (int i = 0; i < 5; i++) sim.step();
            assertEquals(dinheiro + job.pay(), w.dinheiro(), s[1]);
            boolean oferece = db.dialogues().get(s[0]).nodes().values().stream().flatMap(n -> n.choices().stream())
                    .flatMap(c -> c.effects().stream())
                    .anyMatch(e -> e instanceof etrava.sim.rules.Effect.StartJob j && j.id().equals(s[1]));
            assertTrue(oferece, s[0] + " oferece " + s[1]);
        }
    }
}
