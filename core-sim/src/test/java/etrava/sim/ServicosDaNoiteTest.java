package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.economy.Penhor;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** D-242: o que se faz nos seis lugares da Rua das Lanternas. */
class ServicosDaNoiteTest {
    private static ContentDb content;

    @BeforeAll
    static void load() { content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content"))); }

    /** O operário na área, na hora pedida, com {@code fichas} no bolso. */
    private static Simulation em(String area, int hora, int fichas, long semente) {
        Simulation sim = Simulation.newGame(content, semente, "fornal_lanternas", Simulation.PACE_NORMAL, "fornal");
        ate(sim, hora);
        World w = sim.stateWorld();
        w.encounterLast.put("briga_coreto", Long.MAX_VALUE / 2); // D-250: aqui se mede o serviço, sem briga na plateia
        passo(sim, new Command.EnterArea(area, null));
        w.somar(fichas - w.dinheiro());
        return sim;
    }

    private static void ate(Simulation sim, int hora) {
        double agora = sim.view().clock().minuteOfDay() / 60.0;
        sim.fastForward(Math.round((hora + 0.1 - agora + 24) % 24 * sim.view().clock().ticksPerHour()));
    }

    private static void passo(Simulation sim, Command c) {
        sim.submit(c);
        sim.step();
    }

    /** Abre a conversa e passa da abertura do dia até o nó com escolhas. */
    private static void falar(Simulation sim, String id) {
        if (sim.view().dialogue() != null) passo(sim, new Command.LeaveDialogue());
        var npc = sim.stateWorld().npcs.get(id);
        sim.stateWorld().player.x = npc.x;
        sim.stateWorld().player.y = npc.y;
        passo(sim, new Command.Talk(id));
        assertNotNull(sim.view().dialogue(), id + " não conversa");
    }

    private static boolean tem(Simulation sim, String texto) {
        return sim.view().dialogue().choices().stream().anyMatch(c -> c.text().contains(texto));
    }

    private static void escolher(Simulation sim, String texto) {
        List<DialogueView.Choice> l = sim.view().dialogue().choices();
        for (int i = 0; i < l.size(); i++)
            if (l.get(i).text().contains(texto)) {
                passo(sim, new Command.Choose(i));
                return;
            }
        fail(texto + " não está em " + l);
    }

    /** Fecha a conversa até o fim e deixa o tempo pedido passar. */
    private static void fechar(Simulation sim) {
        for (int i = 0; i < 10 && sim.view().dialogue() != null; i++)
            passo(sim, sim.view().dialogue().choices().isEmpty() ? new Command.Advance() : new Command.LeaveDialogue());
        assertNull(sim.view().dialogue());
        sim.step();
    }

    private static void balcao(Simulation sim) {
        falar(sim, "baltasar_azambuja");
        passo(sim, new Command.Choose(0));
        assertTrue(sim.view().dialogue().balcao());
    }

    @Test
    void penhorEmprestaDevolveECobraOJuro() {
        Simulation sim = em("fornal_penhores", 10, 5, 3);
        World w = sim.stateWorld();
        w.desgaste.put("martelo", 30.0);
        balcao(sim);
        escolher(sim, "deixar uma coisa");
        escolher(sim, "Martelo");
        int emprestou = w.dinheiro() - 5, deve = (int) w.var(Penhor.DEVE + "martelo");
        assertTrue(emprestou > 0 && deve > emprestou, emprestou + " / " + deve);
        assertFalse(w.equipment.containsValue("martelo"), "a peça que estava na mão fica lá");
        escolher(sim, "Vim buscar");
        assertEquals(5 - (deve - emprestou), w.dinheiro());
        assertEquals(1, w.inventory.get("martelo"));
        assertEquals(30.0, w.desgaste.get("martelo"), "penhor não é conserto");
        assertFalse(tem(sim, "Vim buscar"));
        escolher(sim, "Por hoje");
        assertNull(sim.view().dialogue());
    }

    @Test
    void passadoOPrazoVaiParaAVitrineEDepoisSome(@TempDir Path dir) throws Exception {
        Simulation sim = em("fornal_penhores", 10, 0, 3);
        World w = sim.stateWorld();
        balcao(sim);
        escolher(sim, "deixar uma coisa");
        escolher(sim, "Martelo");
        int deve = (int) w.var(Penhor.DEVE + "martelo");
        passo(sim, new Command.LeaveDialogue());
        Path arquivo = dir.resolve("penhor" + SaveGame.EXTENSION);
        sim.save(arquivo, "");
        assertEquals(deve, (int) Simulation.load(content, arquivo).stateWorld().var(Penhor.DEVE + "martelo"), "vai no save");
        long dia = sim.view().clock().ticksPerDay();
        sim.fastForward((Penhor.PRAZO + 1) * dia);
        w.somar(100 - w.dinheiro());
        balcao(sim);
        assertTrue(tem(sim, "na vitrine") && tem(sim, " " + 2 * deve + " "), sim.view().dialogue().choices().toString());
        passo(sim, new Command.LeaveDialogue());
        sim.fastForward(Penhor.VITRINE * dia);
        balcao(sim);
        assertFalse(tem(sim, "na vitrine"));
        assertFalse(w.vars.containsKey(Penhor.DEVE + "martelo"));
    }

    @Test
    void aPensaoFazDormirEOsBilhetesChegamUmPorNoite() {
        Simulation sim = em("fornal_pensao", 21, 40, 4);
        for (int noite = 1; noite <= 5; noite++) {
            if (noite > 1) ate(sim, 21);
            falar(sim, "dita_holm");
            escolher(sim, sim.view().dialogue().choices().stream().map(DialogueView.Choice::text).filter(t -> t.toLowerCase().contains("cama") || t.contains("canto") || t.contains("A de sempre")).findFirst().orElseThrow());
            escolher(sim, "Guarda para mim");
            fechar(sim);
            assertEquals(6, sim.view().clock().hour(), "acorda às seis");
            passo(sim, new Command.EnterArea("fornal_pensao", null));
            var p = sim.area().spots().get("bilhetes");
            sim.stateWorld().player.x = p.x();
            sim.stateWorld().player.y = p.y();
            passo(sim, new Command.Examine("pensao_bilhetes"));
            escolher(sim, "(");
            fechar(sim);
            assertTrue(sim.stateWorld().flag("bilhete_" + noite), "noite " + noite);
        }
    }

    @Test
    void bolsaPenduradaUmaHoraSomeEADonaAvisa() {
        boolean furtou = false, escapou = false;
        for (long s = 1; s <= 40 && !(furtou && escapou); s++) {
            Simulation sim = em("fornal_pensao", 21, 10, s);
            falar(sim, "dita_holm");
            escolher(sim, "Quero a cama");
            escolher(sim, "Pendurada");
            fechar(sim);
            boolean sabe = sim.stateWorld().knows("pensao_furto_noite");
            assertEquals(sabe ? 5 : 9, sim.view().money(), "semente " + s);
            if (sabe) {
                furtou = true;
                falar(sim, "dita_holm");
                assertTrue(sim.view().dialogue().text().startsWith("Mexeram"));
            } else escapou = true;
        }
        assertTrue(furtou && escapou);
    }

    @Test
    void oBanhoCuraPassaUmaHoraEEUmPorDia() {
        Simulation sim = em("fornal_banhos", 18, 6, 5);
        sim.stateWorld().health = 50;
        long antes = sim.view().clock().tick();
        falar(sim, "gerda_stamm");
        escolher(sim, "Água limpa");
        fechar(sim);
        assertEquals(4, sim.view().money());
        assertTrue(sim.stateWorld().health >= 70, "" + sim.stateWorld().health);
        assertTrue(sim.view().clock().tick() - antes >= sim.view().clock().ticksPerHour());
        falar(sim, "gerda_stamm");
        assertFalse(tem(sim, "Água limpa"));
    }

    @Test
    void aDividaDeCosmeVenceEOCobradorSoAndaDepois() {
        Simulation sim = em("fornal_barbeiro", 20, 0, 6);
        World w = sim.stateWorld();
        falar(sim, "cosme_rapp");
        assertTrue(tem(sim, "Joga uma"), "a mesa abre às sete");
        escolher(sim, "Dez fichas");
        escolher(sim, "Feito");
        fechar(sim);
        assertEquals(10, sim.view().money());
        var cobra = content.encounters().get("cobrador_lanternas").condition();
        assertFalse(sim.vale(cobra), "no prazo ninguém cobra");
        sim.fastForward(6 * sim.view().clock().ticksPerDay());
        w.somar(20 - w.dinheiro());
        assertTrue(sim.vale(cobra));
        falar(sim, "cosme_rapp");
        assertFalse(tem(sim, "Joga uma"));
        escolher(sim, "Catorze. Conta.");
        assertEquals(6, sim.view().money());
        assertFalse(sim.vale(cobra));
    }

    /** O ringue nunca mata, paga doze a quem ganha e se perde e se ganha com frequência razoável. */
    @Test
    void oRingueMachucaMasNaoMata() {
        int ganhas = 0;
        final int lutas = 60;
        for (int s = 1; s <= lutas; s++) {
            Simulation sim = em("fornal_coreto", 20, 5, s);
            sim.stateWorld().health = 10;
            falar(sim, "davi_roth");
            escolher(sim, "Quero subir");
            escolher(sim, "Toca o sino");
            for (int i = 0; i < 20 && sim.view().dialogue() != null; i++)
                passo(sim, sim.view().dialogue().choices().isEmpty() ? new Command.Advance() : new Command.Choose(s % 3));
            assertNull(sim.view().dialogue());
            assertTrue(sim.stateWorld().health >= 1 && !sim.view().dead());
            int m = sim.view().money();
            assertTrue(m == 0 || m == 12, "" + m);
            if (m == 12) ganhas++;
        }
        System.out.println("Ringue, operário novato: " + ganhas + " de " + lutas);
        assertTrue(ganhas > lutas * 0.15 && ganhas < lutas * 0.6, "" + ganhas);
    }

    @Test
    void naQuintaALutaECombinadaENaTerceiraVezNinguemAceita() {
        Simulation sim = em("fornal_coreto", 20, 5, 7);
        sim.fastForward(3 * sim.view().clock().ticksPerDay()); // o dia 1 é segunda
        for (int vez = 1; vez <= 3; vez++) {
            falar(sim, "davi_roth");
            escolher(sim, "Quem ganha hoje");
            assertTrue(sim.view().dialogue().text().contains("terceiro"));
            World w = sim.stateWorld();
            w.somar(5 - w.dinheiro());
            falar(sim, "aurelio_fink");
            escolher(sim, "apostar");
            escolher(sim, "No outro");
            assertEquals(vez < 3 ? 11 : 5, sim.view().money(), "quinta " + vez);
            passo(sim, new Command.LeaveDialogue());
            sim.fastForward(7 * sim.view().clock().ticksPerDay() - sim.view().clock().ticksPerHour());
            ate(sim, 20);
            passo(sim, new Command.EnterArea("fornal_coreto", null));
        }
    }

    @Test
    void efeitosNovosVaoEVoltamDoArquivo() {
        for (Effect e : List.of(new Effect.Pass(1.5), new Effect.Pawn()))
            assertEquals(e, etrava.sim.rules.Rules.effect(etrava.sim.rules.Rules.toJson(e)));
    }
}
