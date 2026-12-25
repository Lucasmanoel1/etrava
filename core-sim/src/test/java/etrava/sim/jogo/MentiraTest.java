package etrava.sim.jogo;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.GameDef;
import etrava.sim.jogo.Mentira.Aposta;
import etrava.sim.rng.SplitMix64;
import etrava.sim.save.SaveGame;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Mentira, o jogo de dados (D-226): regras, equilíbrio e a mesa dentro da conversa. */
class MentiraTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    @Test
    void apostaSobeNaQuantidadeOuNaFace() {
        Mentira m = new Mentira(new SplitMix64(1), 0, 0.5, false);
        m.apostar(new Aposta(2, 4), true);
        for (Aposta a : m.possiveis()) assertTrue(a.supera(m.aposta), a.toString());
        assertTrue(m.possiveis().contains(new Aposta(2, 5)));
        assertTrue(m.possiveis().contains(new Aposta(3, 4)));
        m.apostar(new Aposta(6, 6), true);
        assertTrue(m.possiveis().isEmpty(), "acima do que há na mesa não há aposta");
        assertNull(m.jogadaDele(), "sem como subir, resta duvidar");
    }

    @Test
    void quemErraPerdeODado() {
        Mentira m = new Mentira(new SplitMix64(1), 0, 0.5, false);
        m.meus = new int[] {4, 4, 1};
        m.dele = new int[] {4, 2, 2};
        m.apostar(new Aposta(3, 4), true);
        assertFalse(m.eraMentira());
        m.apostar(new Aposta(4, 4), true);
        assertTrue(m.eraMentira());
        m.tirarDado(true);
        assertEquals(5, m.naMesa());
    }

    /** Um jogador sensato, que não lê gestos nem trapaceia: a mesa tem de ser justa, e a de Lauro, um pouco menos. */
    @Test
    void aMesaEJustaEODadoDeLauroPesa() {
        for (GameDef g : content.games().values()) {
            double v = vitorias(g, 6000);
            System.out.printf("Mentira contra %s: %.1f %% de vitórias do jogador sensato%n", g.npc(), v * 100);
            assertTrue(v > 0.30 && v < 0.68, g.npc() + ": " + v);
        }
    }

    private static double vitorias(GameDef g, int partidas) {
        int ganhas = 0;
        SplitMix64 sorte = new SplitMix64(77);
        for (int p = 0; p < partidas; p++) {
            Mentira m = new Mentira(sorte, g.bluff(), g.doubt(), g.loaded());
            boolean minha = p % 2 == 0;
            while (m.meus.length > 0 && m.dele.length > 0) {
                Aposta a = minha ? sensato(m) : m.jogadaDele();
                if (a != null) {
                    m.apostar(a, minha);
                    minha = !minha;
                    continue;
                }
                boolean perdiEu = m.eraMentira() == m.apostaMinha;
                m.tirarDado(perdiEu);
                minha = perdiEu;
                m.rolar();
            }
            if (m.dele.length == 0) ganhas++;
        }
        return ganhas / (double) partidas;
    }

    private static Aposta sensato(Mentira m) {
        Aposta melhor = null;
        for (Aposta a : m.possiveis()) if (melhor == null || eu(m, a) > eu(m, melhor)) melhor = a;
        if (m.aposta == null) return melhor;
        if (melhor == null) return null;
        int falta = m.aposta.quantos() - Mentira.contar(m.meus, m.aposta.face());
        double crivel = (Mentira.aoMenos(m.dele.length, falta) + Mentira.aoMenos(m.dele.length - 1, falta - 1)) / 2;
        return 1 - crivel > Math.max(eu(m, melhor), 0.4) ? null : melhor;
    }

    private static double eu(Mentira m, Aposta a) { return Mentira.aoMenos(m.dele.length, a.quantos() - Mentira.contar(m.meus, a.face())); }

    /** Senta com Lauro na taverna, às 20 h. */
    private static Simulation naMesa(long semente) {
        Simulation sim = Simulation.newGame(content, semente, null);
        sim.stateWorld().somar(100);
        sim.fastForward(14 * sim.view().clock().ticksPerHour());
        passo(sim, new Command.EnterArea("taverna", null));
        var l = sim.view().npc("lauro");
        passo(sim, new Command.Teleport(l.x(), l.y()));
        convidar(sim);
        assertNotNull(sim.view().dialogue().jogo());
        return sim;
    }

    /** Puxa conversa e convida; a abertura do dia, se houver, vem antes. */
    private static void convidar(Simulation sim) {
        passo(sim, new Command.Talk("lauro"));
        for (int i = 0; i < 12; i++) {
            var d = sim.view().dialogue();
            if (d == null) { // a primeira escolha encerrou a conversa: puxa outra
                passo(sim, new Command.Talk("lauro"));
                continue;
            }
            if (d.choices().stream().anyMatch(c -> c.text().startsWith("Joga uma"))) break;
            passo(sim, d.choices().isEmpty() ? new Command.Advance() : new Command.Choose(0));
        }
        escolher(sim, "Joga uma de Mentira?");
    }

    private static void passo(Simulation sim, Command c) {
        sim.submit(c);
        sim.step();
    }

    private static void escolher(Simulation sim, String texto) {
        List<DialogueView.Choice> l = sim.view().dialogue().choices();
        for (int i = 0; i < l.size(); i++)
            if (l.get(i).text().startsWith(texto)) {
                passo(sim, new Command.Choose(i));
                return;
            }
        fail(texto + " não está em " + l);
    }

    @Test
    void partidaInteiraAcertaODinheiroUmaVez() {
        Random r = new Random(3);
        for (int s = 1; s <= 40; s++) {
            Simulation sim = naMesa(s);
            int antes = sim.view().money();
            escolher(sim, "5 ");
            for (int i = 0; i < 300 && sim.view().dialogue() != null; i++) {
                var d = sim.view().dialogue();
                assertFalse(d.text().isBlank());
                assertEquals(d.choices().size(), d.jogo().bids().size());
                int fim = -1;
                for (int k = 0; k < d.choices().size(); k++) if (d.choices().get(k).text().equals("(levantar da mesa)")) fim = k;
                passo(sim, new Command.Choose(fim >= 0 ? fim : r.nextInt(d.choices().size())));
            }
            assertNull(sim.view().dialogue(), "semente " + s);
            assertEquals(5, Math.abs(sim.view().money() - antes), "semente " + s);
        }
    }

    @Test
    void quemLargaAMesaDeixaAApostaENaoSeSalvaNoMeio(@TempDir Path dir) {
        Simulation sim = naMesa(5);
        int antes = sim.view().money();
        escolher(sim, "10 ");
        assertThrows(SaveGame.SaveException.class, () -> sim.save(dir.resolve("a.etrava"), ""));
        passo(sim, new Command.LeaveDialogue());
        assertNull(sim.view().dialogue());
        assertEquals(antes - 10, sim.view().money());
    }

    /** D-230: com o último dado do outro já perdido, fechar a conversa antes do "(seguir)" não tira o que se ganhou. */
    @Test
    void quemGanhouEViraAsCostasLevaAAposta() {
        int vistos = 0;
        for (int s = 1; s <= 200 && vistos < 3; s++) {
            Random r = new Random(s);
            Simulation sim = naMesa(s);
            int antes = sim.view().money();
            escolher(sim, "5 ");
            for (int i = 0; i < 300 && sim.view().dialogue() != null; i++) {
                var d = sim.view().dialogue();
                if (d.choices().get(0).text().equals("(seguir)") && d.jogo().theirs().size() == 1 && !d.text().contains("Você perde um dado")) {
                    passo(sim, new Command.LeaveDialogue());
                    assertEquals(antes + 5, sim.view().money(), "semente " + s);
                    vistos++;
                    break;
                }
                if (d.choices().stream().anyMatch(c -> c.text().equals("(levantar da mesa)"))) break;
                List<Integer> joga = new ArrayList<>();
                for (int k = 0; k < d.choices().size(); k++)
                    if (!d.choices().get(k).text().startsWith("(") || d.choices().get(k).text().equals("(seguir)")) joga.add(k);
                int chama = d.choices().stream().map(DialogueView.Choice::text).toList().indexOf("Mentira.");
                passo(sim, new Command.Choose(chama >= 0 && r.nextBoolean() ? chama : joga.get(r.nextInt(joga.size()))));
            }
        }
        assertEquals(3, vistos);
    }

    /** D-230: largar a mesa várias vezes não compra a amizade de ninguém. */
    @Test
    void largarAMesaNaoRendeOpiniao() {
        Simulation sim = naMesa(8);
        int antes = sim.stateWorld().opinion("lauro");
        double labia = sim.view().skills().get("labia");
        for (int i = 0; i < 4; i++) {
            escolher(sim, "2 ");
            passo(sim, new Command.LeaveDialogue());
            convidar(sim);
        }
        assertEquals(antes, sim.stateWorld().opinion("lauro"));
        assertEquals(labia, sim.view().skills().get("labia"), 1e-9);
    }

    /** A bolsa do dia acaba: quem ganha de Lauro não o esvazia toda noite. */
    @Test
    void aBolsaDoDiaTemFundo() {
        Simulation sim = naMesa(6);
        sim.stateWorld().vars.put(Mesa.DIA + "lauro", (double) sim.view().clock().day());
        sim.stateWorld().vars.put(Mesa.LEVOU + "lauro", 20.0);
        passo(sim, new Command.LeaveDialogue());
        convidar(sim);
        assertEquals(1, sim.view().dialogue().choices().size());
    }

    /** Os dados do outro ficam cobertos até alguém chamar de mentira. */
    @Test
    void osDadosDoOutroFicamCobertos() {
        Simulation sim = naMesa(7);
        escolher(sim, "2 ");
        var d = sim.view().dialogue();
        if (d.choices().size() > 1) assertTrue(d.jogo().theirs().stream().allMatch(x -> x == 0));
        for (int i = 0; i < 20 && d.choices().size() > 1; i++) {
            if (d.choices().stream().anyMatch(c -> c.text().startsWith("Mentira"))) escolher(sim, "Mentira");
            else passo(sim, new Command.Choose(0));
        }
        assertTrue(d.jogo().theirs().stream().allMatch(x -> x > 0));
    }
}
