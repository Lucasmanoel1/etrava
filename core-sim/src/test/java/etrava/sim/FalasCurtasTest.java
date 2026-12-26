package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.FiguraDef;
import etrava.sim.content.PassanteDef;
import etrava.sim.multidao.FalasDeRua;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** D-240: a conversa curta sai em cima da cabeça; quem diz o quê, e quem não pode dizer. */
class FalasCurtasTest {
    private static ContentDb content;

    @BeforeAll
    static void load() { content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content"))); }

    private static Set<String> baralho(boolean jovem) {
        Set<String> s = new HashSet<>();
        for (PassanteDef p : content.passantes().values())
            if (p.quemList().contains(FiguraDef.JOVEM) == jovem) s.addAll(p.falaList());
        return s;
    }

    @Test
    void menorDeIdadeSoDizFalaDeJovem() {
        Set<String> deJovem = baralho(true);
        for (FiguraDef f : content.figuras().values()) {
            if (!f.tipoList().contains(FiguraDef.JOVEM)) continue;
            FalasDeRua ruas = new FalasDeRua(content, new Random(1));
            for (String area : content.areas().keySet()) for (int hora = 0; hora < 24; hora += 3) for (int vez = 1; vez <= 4; vez++) {
                String fala = ruas.responde(f.id(), area, hora, vez, c -> true);
                assertTrue(fala == null || deJovem.contains(fala), f.id() + " em " + area + ": " + fala);
                assertNull(ruas.plateia(f.id(), area, hora, c -> true));
            }
        }
    }

    @Test
    void nenhumMenorNaCasaDeDonaCeleste() {
        for (var c : content.crowds().values()) {
            if (!c.area().equals("fornal_celeste")) continue;
            List<String> todas = new java.util.ArrayList<>(c.aparenciaList());
            for (var p : c.paradaList()) if (p.aparencias() != null) todas.addAll(p.aparencias());
            for (String a : todas) assertFalse(content.figuras().get(a).tipoList().contains(FiguraDef.JOVEM), a);
        }
    }

    @Test
    void naoRepeteEIrritaQuemEIncomodado() {
        FalasDeRua ruas = new FalasDeRua(content, new Random(3));
        Set<String> ditas = new HashSet<>();
        for (int i = 0; i < 40; i++)
            assertTrue(ditas.add(ruas.responde("personagem.fig_fornal_1", "fornal_fundo", 10, 1, c -> false)), "repetiu na " + i + "ª");
        Set<String> estouro = new HashSet<>();
        for (PassanteDef p : content.passantes().values()) if (p.daVez() == 3) estouro.addAll(p.falaList());
        assertTrue(estouro.contains(ruas.responde("personagem.fig_fornal_1", "fornal_fundo", 10, 7, c -> false)));
        assertNotNull(ruas.plateia("personagem.fig_fornal_4", "fornal_fundo", 10, c -> false));
    }

    @Test
    void aOrigemDoJogadorMudaOQueSeOuve() {
        Simulation vila = Simulation.newGame(content, 5, "fornal_fundo", Simulation.PACE_NORMAL, "pedra_mansa");
        Simulation operario = Simulation.newGame(content, 5, "fornal_fundo", Simulation.PACE_NORMAL, "fornal");
        PassanteDef contra = content.passantes().get("odio_ao_ferrugem");
        assertTrue(vila.vale(contra.condition()));
        assertFalse(operario.vale(contra.condition()));
    }

    /** O balão que saiu ao falar com a pessoa; null = abriu a tela. */
    private static String falar(Simulation sim, String id) {
        var npc = sim.stateWorld().npcs.get(id);
        sim.submit(new Command.Teleport(npc.x + 0.8, npc.y));
        sim.step();
        sim.submit(new Command.Talk(id));
        for (int i = 0; i < 60; i++) {
            List<SimEvent> ev = sim.step();
            for (SimEvent e : ev) if (e instanceof SimEvent.AmbientLine l && id.equals(l.npcId())) return l.text();
            if (sim.stateWorld().dialogue != null) return null;
        }
        throw new AssertionError(id + " não respondeu");
    }

    @Test
    void quemEstaDeMalRespondeTortoEDepoisConversa() {
        Simulation sim = Simulation.newGame(content, 5, "vila");
        sim.fastForward(3 * sim.view().clock().ticksPerHour());
        String id = "bento";
        assertEquals("vila", sim.view().npcArea(id));
        sim.stateWorld().opinions.put(id, -20);
        assertTrue(content.npcs().get(id).recusaList().contains(falar(sim, id)));
        assertNull(sim.stateWorld().dialogue);
        assertNull(falar(sim, id), "insistiu: a conversa abre");
    }

    @Test
    void odiadoSoOuveARecusaDaquelaPessoa() {
        Simulation sim = Simulation.newGame(content, 5, "vila");
        sim.fastForward(3 * sim.view().clock().ticksPerHour());
        sim.stateWorld().opinions.put("bento", -60);
        String a = falar(sim, "bento"), b = falar(sim, "bento");
        assertNotEquals(a, b);
        assertTrue(content.npcs().get("bento").recusaList().containsAll(List.of(a, b)));
    }

    @Test
    void todaGenteComNomeTemRecusaPropria() {
        Set<String> todas = new HashSet<>();
        for (var npc : content.npcs().values()) {
            if (npc.id().equals("caolho")) continue; // é um cão
            assertTrue(npc.recusaList().size() >= 2, npc.id());
            for (String f : npc.recusaList()) assertTrue(todas.add(f), "repetida: " + f);
        }
    }
}
