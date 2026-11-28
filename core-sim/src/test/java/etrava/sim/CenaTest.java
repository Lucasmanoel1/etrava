package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.rules.Effect;
import etrava.sim.world.ActorState;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** F4-06 / FT-12: cena de grupo com encenação (content/dialogues/prova_assembleia.yaml, 4 falantes). */
class CenaTest {
    private static final String CENA = "prova_assembleia";
    private static final String AREA = "fornal_fundo";
    private static final String[] ELENCO = {"fn_oradora", "fn_capataz", "fn_operario", "fn_fiscal"};
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation noFundo() {
        return Simulation.newGame(content, 7, AREA, Simulation.PACE_NORMAL, "fornal");
    }

    private static void abrir(Simulation sim) {
        sim.applyNow(List.of(new Effect.Scene(CENA, AREA)));
    }

    /** Anda até a cena fechar; devolve os ticks gastos. */
    private static int ate(Simulation sim, int limite) {
        int n = 0;
        while (sim.view().dialogue() != null && n < limite) {
            sim.step();
            n++;
        }
        return n;
    }

    private static boolean cronicaDeCena(Simulation sim, String chave) {
        return sim.view().chronicle().stream()
                .anyMatch(c -> c.type().equals("cena") && c.ref().equals(CENA)
                        && c.text().equals(content.text(chave, "")));
    }

    @Test
    void temQuatroFalantes() {
        long falantes = content.dialogues().get(CENA).nodes().values().stream()
                .map(n -> n.speaker()).distinct().count();
        assertEquals(4, falantes);
    }

    @Test
    void semOJogadorNaAreaRodaInteiraSoComEfeitosECronica() {
        Simulation sim = Simulation.newGame(content, 7, "fornal_oficina", Simulation.PACE_NORMAL, "fornal");
        long tick = sim.view().clock().tick();
        abrir(sim);
        assertNull(sim.view().dialogue(), "sem o jogador na área não há tela");
        assertTrue(sim.view().flag("prova_assembleia_seguiu"), "os efeitos da cena aconteceram");
        assertFalse(sim.view().flag("prova_assembleia_interrompida"));
        assertEquals(tick, sim.view().clock().tick(), "rodou na hora, sem gastar tempo");
        assertTrue(cronicaDeCena(sim, "cena.sem_jogador"), "a crônica registra a cena sem o jogador");
    }

    @Test
    void comOJogadorQuietoRodaInteiraSozinhaComOTempoCorrendo() {
        Simulation sim = noFundo();
        long inicio = sim.view().clock().tick();
        abrir(sim);
        assertNotNull(sim.view().dialogue(), "o jogador está na área: a cena abre");
        assertTrue(sim.view().dialogue().cena());
        assertEquals("fn_oradora", sim.view().dialogue().speakerId());
        ActorState oradora = sim.stateWorld().npcs.get("fn_oradora");
        Point inicial = new Point(oradora.x, oradora.y);

        int ticks = ate(sim, 6000); // ninguém toca em nada
        assertNull(sim.view().dialogue(), "a cena acabou sozinha");
        assertTrue(ticks > 10 * 30, "a cena levou tempo de jogo: " + ticks);
        assertEquals(inicio + ticks, sim.view().clock().tick(), "o relógio correu durante a cena");
        assertTrue(sim.view().flag("prova_assembleia_seguiu"), "sem escolher, segue o ramo padrão");
        assertFalse(sim.view().flag("prova_assembleia_interrompida"));
        assertTrue(cronicaDeCena(sim, "cena.com_jogador"));

        // encenados voltam à agenda: a oradora foi à caldeiraria e agora volta ao ponto dela
        for (int i = 0; i < 6000; i++) sim.step();
        Point casa = content.area(AREA).spots().get("gente_1");
        assertEquals(0, Math.hypot(oradora.x - casa.x(), oradora.y - casa.y()), 0.6, "voltou à agenda");
        assertEquals(inicial.x(), oradora.x, 0.6);
    }

    @Test
    void aEncenacaoMoveEOlha() {
        Simulation sim = noFundo();
        abrir(sim);
        ActorState oradora = sim.stateWorld().npcs.get("fn_oradora");
        ActorState capataz = sim.stateWorld().npcs.get("fn_capataz");
        Point alvo = content.area(AREA).spots().get("caldeiraria");
        for (int i = 0; i < 60; i++) sim.step(); // o primeiro nó dura 3 s (90 ticks)
        assertTrue(oradora.moving || Math.hypot(oradora.x - alvo.x(), oradora.y - alvo.y()) < 0.6, "a oradora vai à caldeiraria");
        double esperado = Math.atan2(oradora.y - capataz.y, oradora.x - capataz.x);
        assertEquals(Math.cos(esperado), Math.cos(capataz.facing), 0.2, "o capataz olha para a oradora");
        assertEquals(Math.sin(esperado), Math.sin(capataz.facing), 0.2);
        // o balão: o falante e a posição dele chegam pela vista
        assertEquals(oradora.x, sim.view().dialogue().speakerX(), 1e-6);
    }

    @Test
    void interromperLevaAoOutroRamo() {
        Simulation sim = noFundo();
        abrir(sim);
        for (int i = 0; i < 6000 && sim.view().dialogue().choices().isEmpty(); i++) sim.step();
        assertEquals(1, sim.view().dialogue().choices().size(), "a escolha com prazo apareceu");
        assertEquals("fn_fiscal", sim.view().dialogue().speakerId());
        sim.submit(new Command.Choose(0));
        sim.step();
        assertEquals("fn_capataz", sim.view().dialogue().speakerId(), "caiu no ramo da interrupção");
        ate(sim, 6000);
        assertNull(sim.view().dialogue());
        assertTrue(sim.view().flag("prova_assembleia_interrompida"));
        assertFalse(sim.view().flag("prova_assembleia_seguiu"));
        assertTrue(cronicaDeCena(sim, "cena.com_jogador"));
    }

    @Test
    void oJogadorAndaDuranteACena() {
        Simulation sim = noFundo();
        abrir(sim);
        double x0 = sim.view().playerX();
        sim.submit(new Command.MoveDir(1, 0));
        for (int i = 0; i < 30; i++) sim.step();
        assertTrue(sim.view().playerX() > x0, "a cena não prende o jogador");
    }
}
