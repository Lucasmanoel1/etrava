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
    private static final Set<String> PENDENTES = Set.of();

    /** Põe o NPC ao lado do jogador, conversa e vai embora; devolve a primeira fala. */
    private static String conversar(Simulation sim, String npc) {
        String balao = chamar(sim, npc);
        if (balao != null) return balao; // D-240: sem nada a perguntar, a fala sai em cima da cabeça
        String fala = sim.view().dialogue().text();
        sim.submit(new Command.LeaveDialogue());
        sim.step();
        return fala;
    }

    private static void abrir(Simulation sim, String npc) {
        chamar(sim, npc);
        assertNotNull(sim.view().dialogue(), npc);
    }

    /** Chama o NPC: devolve a frase do balão, ou null se a conversa abriu. */
    private static String chamar(Simulation sim, String npc) {
        World w = sim.stateWorld();
        ActorState a = w.npcs.get(npc);
        a.status = "present";
        a.hidden = false;
        a.areaId = w.areaId;
        a.x = w.player.x;
        a.y = w.player.y;
        sim.submit(new Command.Talk(npc));
        for (int i = 0; i < 5 && sim.view().dialogue() == null; i++)
            for (var e : sim.step())
                if (e instanceof etrava.sim.api.SimEvent.AmbientLine l && l.ambientId() == null && npc.equals(l.npcId())) return l.text();
        assertNotNull(sim.view().dialogue(), npc);
        return null;
    }

    /** D-228: a reação ao que o jogador fez sai na conversa seguinte, uma vez só, e não na primeira de todas. */
    @Test
    void aReacaoPassaNaFrenteUmaVezSo() {
        Simulation sim = Simulation.newGame(DB, 5, null);
        sim.stateWorld().dialogue = null;
        sim.stateWorld().flags.put("devolveu_o_cavalo", true);
        String reacao = DB.openings().get("firmino").any().stream().filter(OpeningsDef.Line::now).findFirst().orElseThrow().text();
        assertNotEquals(reacao, conversar(sim, "firmino"), "a primeira conversa é a de se apresentar");
        assertEquals(reacao, conversar(sim, "firmino"));
        for (int i = 0; i < 70; i++) assertNotEquals(reacao, conversar(sim, "firmino")); // dá a volta no baralho
    }

    /** Toda reação espera uma marca que existe: se alguém renomear o detalhe, a fala não morre calada. */
    @Test
    void asReacoesEsperamMarcasQueExistem() throws Exception {
        Path raiz = Path.of(System.getProperty("etrava.content", "../content"));
        String postas = "";
        try (var arquivos = java.nio.file.Files.walk(raiz.resolve("details"))) {
            for (Path p : arquivos.filter(java.nio.file.Files::isRegularFile).toList()) postas += java.nio.file.Files.readString(p);
        }
        Set<String> marcas = new HashSet<>();
        var posta = java.util.regex.Pattern.compile("setFlag: ([\\w.]+)").matcher(postas);
        while (posta.find()) marcas.add(posta.group(1));
        for (var d : DB.details().values()) {
            marcas.add(d.marca());
            for (int i = 0; i < d.see().size(); i++) marcas.add(d.marca() + "." + i);
            if (d.deep() != null) marcas.add(d.marca() + ".fundo");
        }
        int n = 0;
        try (var arquivos = java.nio.file.Files.list(raiz.resolve("openings"))) {
            for (Path p : arquivos.toList()) for (String linha : java.nio.file.Files.readAllLines(p)) {
                if (!linha.contains("now: true")) continue;
                n++;
                if (linha.contains("arc: {id:") || linha.contains("afflicted:")) continue; // estágio de arco ou aflição: o validador confere
                var usa = java.util.regex.Pattern.compile("flag: ([\\w.]+)").matcher(linha);
                assertTrue(usa.find(), linha);
                do assertTrue(marcas.contains(usa.group(1)), p.getFileName() + ": marca sem dono " + usa.group(1)); while (usa.find());
            }
        }
        assertTrue(n >= 40, "reações: " + n);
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

    /** Entra na taverna à tarde, com a Marta servindo. */
    private static Simulation naTaverna() {
        Simulation sim = Simulation.newGame(DB, 5, null);
        double agora = sim.view().clock().minuteOfDay() / 60.0;
        sim.fastForward(Math.round((16 - agora + 24) % 24 * sim.view().clock().ticksPerHour()));
        sim.submit(new Command.EnterArea("taverna", null));
        sim.step();
        return sim;
    }

    /** Conversa com a Marta onde ela estiver, sem tirá-la do lugar. */
    private static void falarNoBalcao(Simulation sim) {
        World w = sim.stateWorld();
        w.player.x = w.npcs.get("taberneira").x;
        w.player.y = w.npcs.get("taberneira").y;
        abrir(sim, "taberneira");
    }

    private static List<String> textos(Simulation sim) {
        return sim.view().dialogue().choices().stream().map(DialogueView.Choice::text).toList();
    }

    @Test
    void aFalaDeHistoriaSaiInteiraNaPrimeiraVezEAsPerguntasContinuam() {
        Simulation sim = naTaverna();
        falarNoBalcao(sim);
        var balcao = DB.dialogues().get("taberneira").nodes().get("balcao");
        assertEquals(balcao.text(), sim.view().dialogue().text());
        int escolhas = sim.view().dialogue().choices().size();
        sim.submit(new Command.LeaveDialogue());
        sim.step();
        falarNoBalcao(sim);
        assertNotEquals(balcao.text(), sim.view().dialogue().text());
        assertEquals(escolhas, sim.view().dialogue().choices().size()); // as mesmas perguntas, com a resposta da vez
    }

    @Test
    void asRespostasDoJogadorNaoSeRepetem() {
        for (OpeningsDef o : DB.openings().values()) {
            Simulation sim = Simulation.newGame(DB, 5, null);
            conversar(sim, o.npc());
            Set<String> ditas = new HashSet<>();
            int abertas = 0;
            List<String> antes = List.of();
            for (int i = 0; i < 10; i++) {
                if (chamar(sim, o.npc()) != null) continue; // só uma frase: não há resposta a dar
                abertas++;
                List<String> agora = textos(sim);
                assertNotEquals(antes, agora, o.npc() + " conversa " + i);
                if (!agora.isEmpty()) ditas.add(agora.get(agora.size() - 1));
                antes = agora;
                sim.submit(new Command.LeaveDialogue());
                sim.step();
            }
            assertTrue(ditas.size() >= abertas - 1, o.npc() + ": " + ditas);
        }
    }

    @Test
    void aReplicaVemDepoisDaRespostaESemReplicaAConversaAcaba() {
        Simulation sim = Simulation.newGame(DB, 5, null);
        conversar(sim, "nalia");
        boolean comReplica = false, semReplica = false;
        for (int i = 0; i < 40 && !(comReplica && semReplica); i++) {
            abrir(sim, "nalia");
            String fala = sim.view().dialogue().text();
            OpeningsDef o = DB.openings().get("nalia");
            OpeningsDef.Line l = java.util.stream.Stream.of(o.act1(), o.act2(), o.any()).flatMap(List::stream)
                    .filter(x -> x.text().equals(fala)).findFirst().orElseThrow();
            int resposta = textos(sim).indexOf(l.reply());
            assertTrue(resposta >= 0, fala);
            sim.submit(new Command.Choose(resposta));
            sim.step();
            if (l.back() == null) {
                semReplica = true;
                assertEquals(null, sim.view().dialogue());
            } else {
                comReplica = true;
                assertEquals(l.back(), sim.view().dialogue().text());
                sim.submit(new Command.LeaveDialogue());
                sim.step();
            }
        }
        assertTrue(comReplica && semReplica);
    }

    @Test
    void martaSoVendeNaTaverna() {
        Set<String> vende = new HashSet<>();
        for (var c : DB.dialogues().get("taberneira").nodes().get("balcao").choices())
            if (c.effects().stream().anyMatch(e -> e instanceof etrava.sim.rules.Effect.StartTrade)) {
                vende.add(c.text());
                vende.addAll(c.alts());
            }
        Simulation rua = Simulation.newGame(DB, 5, null);
        abrir(rua, "taberneira");
        assertTrue(java.util.Collections.disjoint(textos(rua), vende));
        assertFalse(rua.stateWorld().dialogue.choiceIndex.isEmpty());
        Simulation dentro = naTaverna();
        falarNoBalcao(dentro);
        assertFalse(java.util.Collections.disjoint(textos(dentro), vende));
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
