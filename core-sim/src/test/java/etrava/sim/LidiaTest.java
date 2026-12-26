package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** D-244: a conta de Lídia (arco l1_lidia) e o que Azambuja compra por baixo do balcão. */
class LidiaTest {
    private static ContentDb content;

    @BeforeAll
    static void load() { content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content"))); }

    private static Simulation em(String area, int hora, int fichas) {
        Simulation sim = Simulation.newGame(content, 3, "fornal_lanternas", Simulation.PACE_NORMAL, "fornal");
        ate(sim, hora);
        passo(sim, new Command.EnterArea(area, null));
        World w = sim.stateWorld();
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

    private static void estagio(Simulation sim, String s) { sim.applyNow(List.of(new Effect.Arc("l1_lidia", s))); }

    private static String estagio(Simulation sim) { return sim.stateWorld().arcs.get("l1_lidia").stage(); }

    private static void saber(Simulation sim, String... fatos) {
        for (String f : fatos) sim.applyNow(List.of(new Effect.Learn("player", f, null, "claim")));
    }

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

    private static void roubar(Simulation sim, String container, String item) {
        var c = content.containers().get(container);
        passo(sim, new Command.EnterArea(c.area(), null));
        var p = content.area(c.area()).spots().get(c.spot());
        passo(sim, new Command.Teleport(p.x(), p.y()));
        passo(sim, new Command.OpenContainer(container));
        passo(sim, new Command.TakeItem(item));
        passo(sim, new Command.CloseTrade());
        assertEquals(1, sim.stateWorld().inventory.getOrDefault(item, 0));
    }

    private static void balcao(Simulation sim) {
        passo(sim, new Command.EnterArea("fornal_penhores", null));
        ate(sim, 10);
        falar(sim, "baltasar_azambuja");
        passo(sim, new Command.Choose(0));
        assertTrue(sim.view().dialogue().balcao());
    }

    @Test
    void emprestarVinteTiraLidiaDaCasaEElaPaga() {
        Simulation sim = em("fornal_celeste", 20, 25);
        estagio(sim, "conta");
        falar(sim, "lidia_reck");
        assertFalse(tem(sim, "Tenho vinte"), "sem saber da conta, ninguém oferece dinheiro");
        escolher(sim, "Quanto falta?");
        falar(sim, "lidia_reck");
        escolher(sim, "Tenho vinte");
        escolher(sim, "me pague depois");
        passo(sim, new Command.LeaveDialogue());
        assertEquals(5, sim.stateWorld().dinheiro());
        estagio(sim, "homem");
        sim.fastForward(11L * sim.view().clock().ticksPerDay());
        assertEquals("sai_de_noite", estagio(sim));
        ate(sim, 15);
        assertEquals("fornal_casa_varal", sim.view().npcArea("lidia_reck"));
        passo(sim, new Command.EnterArea("fornal_casa_varal", null));
        int antes = sim.stateWorld().dinheiro();
        falar(sim, "lidia_reck");
        assertEquals(antes + 20, sim.stateWorld().dinheiro());
        falar(sim, "lidia_reck");
        assertEquals(antes + 20, sim.stateWorld().dinheiro(), "paga uma vez só");
    }

    @Test
    void aAliancaFazCelesteRiscarAConta() {
        Simulation sim = em("fornal_celeste", 20, 0);
        estagio(sim, "conta");
        falar(sim, "celeste_moura");
        assertFalse(tem(sim, "aliança"));
        saber(sim, "l1_conta", "l1_alianca");
        for (int dia = 0; dia < 12 && !sim.stateWorld().flag("l1_acertou"); dia++) {
            falar(sim, "celeste_moura");
            escolher(sim, "aliança da Lídia");
            escolher(sim, "Quarenta fichas");
            if (sim.stateWorld().flag("l1_acertou")) break;
            falar(sim, "celeste_moura");
            assertFalse(tem(sim, "aliança da Lídia"), "uma tentativa por dia");
            passo(sim, new Command.LeaveDialogue());
            sim.fastForward(sim.view().clock().ticksPerDay());
            if (!List.of("conta", "homem").contains(estagio(sim))) estagio(sim, "homem");
        }
        assertTrue(sim.stateWorld().flag("l1_acertou"));
        passo(sim, new Command.LeaveDialogue());
        sim.fastForward(3 * sim.view().clock().ticksPerHour());
        assertEquals("acerto", estagio(sim));
    }

    @Test
    void entregarLidiaRendeOitoFichasEFechaAPorta() {
        Simulation sim = em("fornal_celeste", 20, 0);
        estagio(sim, "homem");
        saber(sim, "l1_conta");
        falar(sim, "celeste_moura");
        escolher(sim, "sola do sapato");
        escolher(sim, "Oito fichas");
        assertEquals(8, sim.stateWorld().dinheiro());
        passo(sim, new Command.LeaveDialogue());
        sim.fastForward(2 * sim.view().clock().ticksPerHour());
        assertEquals("trancada", estagio(sim));
        falar(sim, "lidia_reck");
        assertTrue(tem(sim, "Fui eu."));
    }

    @Test
    void oPenhorReconheceOQueTemDonoESoCompraDeQuemConfia() {
        Simulation sim = em("fornal_celeste", 7, 0);
        roubar(sim, "gaveta_da_casa", "broche");
        balcao(sim);
        assertFalse(tem(sim, "sem história"), "ainda não confia");
        escolher(sim, "deixar uma coisa");
        escolher(sim, "Broche");
        assertEquals(1, sim.stateWorld().inventory.get("broche"), "peça com dono não ganha etiqueta");
        sim.stateWorld().opinions.put("baltasar_azambuja", 6);
        balcao(sim);
        escolher(sim, "sem história");
        escolher(sim, "Broche");
        assertFalse(sim.stateWorld().inventory.containsKey("broche"));
        assertTrue(sim.stateWorld().dinheiro() > 0);
        assertTrue(sim.stateWorld().vars.keySet().stream().noneMatch(v -> v.startsWith("roubado.")));
    }

    @Test
    void oQueVemDeLongeValeODobro(@TempDir Path dir) throws Exception {
        int[] pago = new int[2];
        for (int i = 0; i < 2; i++) {
            Simulation sim = em("fornal_celeste", 7, 0);
            roubar(sim, i == 0 ? "bau_dos_turnos" : "bau_lauro", "relogio_bolso");
            Path f = dir.resolve("s" + i + SaveGame.EXTENSION);
            sim.save(f, "");
            sim = Simulation.load(content, f);
            sim.stateWorld().opinions.put("baltasar_azambuja", 6);
            int antes = sim.stateWorld().dinheiro("ficha");
            balcao(sim);
            escolher(sim, "sem história");
            escolher(sim, "Relógio");
            pago[i] = sim.stateWorld().dinheiro("ficha") - antes;
        }
        assertTrue(pago[0] > 0);
        assertTrue(pago[1] >= 2 * pago[0], pago[1] + " de longe, " + pago[0] + " daqui");
    }

    @Test
    void resgatarEmDiaFazAzambujaConfiar() {
        Simulation sim = em("fornal_penhores", 10, 30);
        for (int i = 0; i < 2; i++) {
            balcao(sim);
            escolher(sim, "deixar uma coisa");
            passo(sim, new Command.Choose(0));
            escolher(sim, "Vim buscar");
        }
        assertEquals(6, sim.view().opinion("baltasar_azambuja"));
    }
}
