package etrava.sim;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.MerchantDef;
import etrava.sim.content.PropPlacement;
import etrava.sim.rules.Effect;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** F4-05: receitas de oficina: faz, recusa sem material, sem Ofício, sem bancada; preço do lugar. */
class ReceitaTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static List<SimEvent> step(Simulation sim, Command... commands) {
        for (Command c : commands) sim.submit(c);
        return sim.step();
    }

    /** Jogo novo com o jogador ao lado da bancada da área inicial. */
    private static Simulation naBancada() {
        Simulation sim = Simulation.newGame(content, 7, null);
        PropPlacement bancada = content.area(sim.view().areaId()).props().stream()
                .filter(p -> p.propId().contains("bancada")).findFirst().orElseThrow();
        step(sim, new Command.Teleport(bancada.x(), bancada.y() + 1));
        sim.stateWorld().skills.put("oficio", 20.0);
        return sim;
    }

    @Test
    void sao12ReceitasValidas() {
        assertEquals(12, content.recipes().size());
        content.recipes().values().forEach(r -> {
            assertTrue(content.items().containsKey(r.out().item()), r.id());
            r.inList().forEach(s -> assertTrue(content.items().containsKey(s.item()), r.id()));
            assertTrue(r.minSkill() >= 0 && r.minSkill() <= 100, r.id());
        });
    }

    @Test
    void fazAPeca_gastaMaterial_levaHoras_treinaOficio() {
        Simulation sim = naBancada();
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Give("ferro", 1, 0)));
        int pregos = w.inventory.getOrDefault("pregos", 0);
        double oficio = w.skills.get("oficio");
        long antes = w.clock.tick();
        List<SimEvent> ev = step(sim, new Command.Craft("fazer_pregos"));
        assertTrue(ev.contains(new SimEvent.Crafted("fazer_pregos", "pregos", 4)), "" + ev);
        assertEquals(pregos + 4, w.inventory.get("pregos"));
        assertEquals(0, w.inventory.getOrDefault("ferro", 0));
        assertTrue(w.clock.tick() - antes >= w.clock.ticksPerHour(), "leva 1 h");
        assertTrue(w.skills.get("oficio") > oficio, "treina Ofício");
    }

    @Test
    void recusaSemMaterial() {
        Simulation sim = naBancada();
        World w = sim.stateWorld();
        w.inventory.remove("ferro");
        long antes = w.clock.tick();
        List<SimEvent> ev = step(sim, new Command.Craft("fazer_dobradica"));
        assertTrue(ev.contains(new SimEvent.Refused("receita.sem_material")), "" + ev);
        assertEquals(0, w.inventory.getOrDefault("dobradica", 0));
        assertEquals(antes + 1, w.clock.tick(), "recusar não gasta tempo");
    }

    @Test
    void recusaSemOficio_eSemBancada() {
        Simulation sim = naBancada();
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Give("ferro", 2, 0)));
        w.skills.put("oficio", 5.0);
        assertTrue(step(sim, new Command.Craft("fazer_gancho")).contains(new SimEvent.Refused("receita.sem_oficio")));
        assertEquals(2, w.inventory.get("ferro"), "nada se gasta");
        w.skills.put("oficio", 20.0);
        PropPlacement longe = content.area(sim.view().areaId()).props().stream()
                .filter(p -> p.propId().contains("bancada")).findFirst().orElseThrow();
        w.player.x = longe.x() + 30;
        w.player.y = longe.y() + 30;
        List<SimEvent> evl = step(sim, new Command.Craft("fazer_gancho"));
        assertTrue(evl.contains(new SimEvent.Refused("receita.sem_bancada")), "" + evl);
        assertEquals(2, w.inventory.get("ferro"));
    }

    @Test
    void pecaFeitaVendePeloPrecoDoLugar() {
        Simulation sim = naBancada();
        World w = sim.stateWorld();
        sim.applyNow(List.of(new Effect.Give("ferro", 1, 0), new Effect.Give("lenha", 1, 0)));
        w.skills.put("oficio", 30.0);
        step(sim, new Command.Craft("fazer_faca"));
        assertEquals(1, w.inventory.get("faca_simples"));

        MerchantDef posto = content.merchants().get("posto");
        var item = content.items().get("faca_simples");
        assertTrue(posto.buys(item), "o comerciante compra a peça");
        var peca = content.items().get("dobradica");
        assertTrue(posto.buys(peca));

        // o mesmo comerciante, atendendo em Fornal ou na vila: o lugar muda o preço
        w.priceModsLugar.put("fornal", new TreeMap<>(java.util.Map.of("material", 2.0, "arma", 2.0)));
        w.priceModsLugar.put("pedra_mansa", new TreeMap<>(java.util.Map.of("material", 0.5, "arma", 0.5)));
        w.npcs.get(posto.npc()).areaId = "fornal_oficina";
        int emFornal = sim.economy().sellPrice(posto, peca);
        int emFornalFaca = sim.economy().sellPrice(posto, item);
        w.npcs.get(posto.npc()).areaId = "vila";
        int naVila = sim.economy().sellPrice(posto, peca);
        int naVilaFaca = sim.economy().sellPrice(posto, item);
        assertTrue(emFornal > naVila, emFornal + " > " + naVila);
        assertTrue(emFornalFaca > naVilaFaca, emFornalFaca + " > " + naVilaFaca);
        assertTrue(naVila > 0 || naVilaFaca > 0);
    }
}
