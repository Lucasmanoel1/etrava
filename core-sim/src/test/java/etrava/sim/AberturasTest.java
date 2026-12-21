package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import etrava.sim.content.OpeningsDef;
import etrava.sim.save.SaveGame;
import etrava.sim.world.ActorState;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Aberturas de conversa (demo, etapa 2): a primeira fala de cada contato não se repete. */
class AberturasTest {
    private static final ContentDb DB = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    /** Quem ainda espera as falas das etapas 3 a 6 do plano da demo; a lista só encolhe. */
    private static final Set<String> PENDENTES = Set.of(
            "abdon", "agrimensora", "aldea", "anselmo", "avel", "belmiro", "bento",
            "caravaneira", "carroceiro", "ciro", "comerciante_posto", "curandeira", "dalva", "estranho",
            "estudioso", "ferreiro", "firmino", "fn_adal", "fn_ambulante", "fn_colega", "fn_emil",
            "fn_gerst", "fn_jonas", "fn_ruhl", "fn_supervisor", "fn_trenk", "fn_varn", "garran",
            "gil", "guarda_caravana_a", "guarda_caravana_b", "ilda", "juna", "lauro", "lina",
            "mina", "moleiro", "nono", "pipo", "quirino", "rede", "registrador",
            "rui", "silvana", "teodoro", "tisa", "tobias", "vessa", "viajante",
            "vicente");

    /** Põe o NPC ao lado do jogador, conversa e vai embora; devolve a primeira fala. */
    private static String conversar(Simulation sim, String npc) {
        abrir(sim, npc);
        String fala = sim.view().dialogue().text();
        sim.submit(new Command.LeaveDialogue());
        sim.step();
        return fala;
    }

    private static void abrir(Simulation sim, String npc) {
        World w = sim.stateWorld();
        ActorState a = w.npcs.get(npc);
        a.status = "present";
        a.hidden = false;
        a.areaId = w.areaId;
        a.x = w.player.x;
        a.y = w.player.y;
        sim.submit(new Command.Talk(npc));
        for (int i = 0; i < 5 && sim.view().dialogue() == null; i++) sim.step();
        assertNotNull(sim.view().dialogue(), npc);
    }

    @Test
    void vinteConversasSemRepetirAPrimeiraFala() {
        assertFalse(DB.openings().isEmpty());
        for (OpeningsDef o : DB.openings().values()) {
            for (String capitulo : List.of("cap1", "cap2")) {
                Simulation sim = Simulation.newGame(DB, 5, null);
                sim.stateWorld().chapter = capitulo;
                List<String> falas = new ArrayList<>();
                for (int i = 0; i <= o.minimo(); i++) falas.add(conversar(sim, o.npc()));
                assertEquals(falas.size(), new HashSet<>(falas).size(), o.npc() + " em " + capitulo + ": " + falas);
            }
        }
    }

    @Test
    void aFalaDeHistoriaSaiInteiraNaPrimeiraVezEAsEscolhasContinuam() {
        Simulation sim = Simulation.newGame(DB, 5, null);
        abrir(sim, "taberneira");
        String historia = sim.view().dialogue().text();
        List<DialogueView.Choice> escolhas = List.copyOf(sim.view().dialogue().choices());
        assertEquals(DB.dialogues().get("taberneira").nodes().get("balcao").text(), historia);
        sim.submit(new Command.LeaveDialogue());
        sim.step();
        abrir(sim, "taberneira");
        assertNotEquals(historia, sim.view().dialogue().text());
        assertEquals(escolhas, sim.view().dialogue().choices());
    }

    @Test
    void depoisDeAcabarOBaralhoNaoRepeteAUltima() {
        Simulation sim = Simulation.newGame(DB, 5, null);
        String antes = conversar(sim, "nalia");
        for (int i = 0; i < 80; i++) {
            String agora = conversar(sim, "nalia");
            assertNotEquals(antes, agora, "conversa " + i);
            antes = agora;
        }
    }

    @Test
    void deCamaSoDizFalaDeCama() {
        Simulation sim = Simulation.newGame(DB, 5, null);
        World w = sim.stateWorld();
        w.arcs.put("a1_nalia", new etrava.sim.world.ArcState("nalia_piora", 0, -1));
        conversar(sim, "nalia");
        Set<String> deCama = new HashSet<>();
        for (OpeningsDef.Line l : DB.openings().get("nalia").any()) if (l.only()) deCama.add(l.text());
        for (int i = 0; i < 12; i++) assertTrue(deCama.contains(conversar(sim, "nalia")));
    }

    @Test
    void oSaveLembraDoQueJaFoiDito(@TempDir Path pasta) throws Exception {
        Simulation sim = Simulation.newGame(DB, 5, null);
        Set<String> falas = new HashSet<>();
        for (int i = 0; i < 10; i++) falas.add(conversar(sim, "fn_lom"));
        Path arquivo = pasta.resolve("aberturas" + SaveGame.EXTENSION);
        SaveGame.write(arquivo, sim.stateWorld(), "agora");
        Simulation volta = Simulation.load(DB, arquivo);
        assertEquals(sim.stateWorld().falasDitas, volta.stateWorld().falasDitas);
        for (int i = 0; i < 11; i++) assertTrue(falas.add(conversar(volta, "fn_lom")), "repetiu depois de carregar");
    }

    @Test
    void todoMundoQueConversaTemAberturasOuEstaPendente() {
        Set<String> faltam = new java.util.TreeSet<>();
        for (NpcDef n : DB.npcs().values())
            if (n.dialogue() != null && !DB.openings().containsKey(n.id())) faltam.add(n.id());
        assertEquals(new java.util.TreeSet<>(PENDENTES), faltam);
    }
}
