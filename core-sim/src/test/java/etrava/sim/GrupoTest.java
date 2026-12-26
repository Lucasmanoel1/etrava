package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.node.ObjectNode;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.party.Grupo;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import etrava.sim.save.SaveGame;
import etrava.sim.story.Story;
import etrava.sim.travel.Viagem;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R4-02: o vocabulário do grupo (efeitos {@code party}, condição {@code companion}, comando
 * {@code DismissCompanion}, predicado {@code noGrupo}) e o estado salvo. Conteúdo: cópia do {@code content/} real
 * mais {@code grupo/} (duas companheiras de teste e a ficha de aliada). Nada disso mora no {@code content/} real.
 */
class GrupoTest {
    private static final String A = "zz_companheira", B = "zz_companheira_2", C = "zz_companheira_3";

    @TempDir static Path temp;
    private static ContentDb real;
    private static ContentDb mundo;

    @BeforeAll
    static void montar() throws Exception {
        Path origem = Path.of(System.getProperty("etrava.content", "../content"));
        Path copia = temp.resolve("content");
        try (Stream<Path> s = Files.walk(origem)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path destino = copia.resolve(origem.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(destino);
                else {
                    Files.createDirectories(destino.getParent());
                    Files.copy(p, destino);
                }
            }
        }
        Path extra = Path.of(GrupoTest.class.getResource("/grupo").toURI());
        // allies.yaml: acrescentada à do conteúdo (que já tem a aliada_lanca do R4-08)
        Files.writeString(copia.resolve("allies.yaml"), "\n" + Files.readString(extra.resolve("allies.yaml")),
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        for (String f : List.of("npcs/" + A + ".yaml", "npcs/" + B + ".yaml", "npcs/" + C + ".yaml",
                "dialogues/" + C + ".yaml", "ambient/zz_comentarios.yaml"))
            Files.copy(extra.resolve(f), copia.resolve(f));
        real = ContentDb.load(origem);
        mundo = ContentDb.load(copia);
    }

    private static Simulation novo() {
        return Simulation.newGame(mundo, 7, null, Simulation.PACE_NORMAL);
    }

    private static boolean vale(Simulation sim, String json) throws Exception {
        Condition c = Rules.condition(new com.fasterxml.jackson.dataformat.yaml.YAMLMapper().readTree(json));
        return new Story(sim.content(), sim.stateWorld(), (tick, interrompe, efeitos) -> {}).test(c, null);
    }

    private static Effect efeito(String json) throws Exception {
        return Rules.effect(new com.fasterxml.jackson.dataformat.yaml.YAMLMapper().readTree(json));
    }

    // ---------------------------------------------------------------- vocabulário

    @Test
    void contentRealTemSoAFichaDaAliadaEAVessaDeCompanheira() {
        assertEquals(java.util.Set.of("aliada_lanca"), real.allies().keySet(), "só a ficha calibrada no R4-08");
        assertEquals(java.util.List.of("vessa"), real.npcs().values().stream().filter(n -> n.companion() != null).map(n -> n.id()).sorted().toList(), "R6-08: a Vessa é a companheira da 0.2");
        assertEquals("aliada_lanca", real.npcs().get("vessa").companion().combat());
    }

    @Test
    void fichaECompanheiraDeTesteCarregam() {
        var ficha = mundo.allies().get("zz_aliada_lanca");
        assertNotNull(ficha);
        assertEquals(60, ficha.health());
        assertTrue(ficha.downs());
        var c = mundo.npcs().get(A).companion();
        assertNotNull(c);
        assertEquals(2, c.wage().perDay());
        assertEquals(3, c.wage().maxUnpaidDays());
        assertEquals("zz_aliada_lanca", c.combat());
        assertEquals(1.6, c.follows().distance());
        assertEquals(1, c.leaves().size());
        assertEquals("vai_embora_zangada", c.leaves().get(0).node());
        assertEquals("ambient/zz_estrada.yaml", c.remarks());
        assertTrue(c.witnesses());
        assertTrue(mundo.problems().isEmpty() || mundo.problems().stream().noneMatch(p -> p.contains("allies")),
                String.valueOf(mundo.problems()));
    }

    @Test
    void partyAddRemoveECondicao() throws Exception {
        Simulation sim = novo();
        World w = sim.stateWorld();
        assertFalse(w.noGrupo(A));
        assertFalse(vale(sim, "{companion: " + A + "}"));

        sim.applyNow(List.of(efeito("{party: {add: " + A + "}}")));
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.contains(new SimEvent.PartyChanged(A, true)), eventos.toString());
        assertTrue(w.noGrupo(A));
        assertTrue(vale(sim, "{companion: " + A + "}"));
        assertEquals(List.of(A), sim.view().party());
        assertEquals(60, sim.view().allyHealth(A));
        assertEquals(World.DE_PE, sim.view().allyState(A));
        assertNull(sim.view().allyState(B));

        sim.applyNow(List.of(efeito("{party: {remove: " + A + "}}")));
        eventos = sim.step();
        assertTrue(eventos.contains(new SimEvent.PartyChanged(A, false)), eventos.toString());
        assertFalse(w.noGrupo(A));
        assertFalse(vale(sim, "{companion: " + A + "}"));
        assertTrue(w.allies.isEmpty());
        assertEquals(0, sim.view().allyHealth(A));
    }

    @Test
    void efeitoPartyLeESerializaNoMesmoFormato() throws Exception {
        Effect.Party add = (Effect.Party) efeito("{party: {add: " + A + "}}");
        assertEquals(new Effect.Party(A, true), add);
        assertEquals(add, Rules.effect(Rules.toJson(add)));
        Effect.Party remove = (Effect.Party) efeito("{party: {remove: " + A + "}}");
        assertEquals(new Effect.Party(A, false), remove);
        assertEquals(remove, Rules.effect(Rules.toJson(remove)));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> efeito("{party: {add: a, remove: b}}"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> efeito("{party: {}}"));
    }

    @Test
    void grupoCheioRecusa() throws Exception {
        Simulation sim = novo();
        sim.applyNow(List.of(efeito("{party: {add: " + A + "}}")));
        sim.step();
        sim.applyNow(List.of(efeito("{party: {add: " + B + "}}")));
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.contains(new SimEvent.Refused("grupo.cheio")), eventos.toString());
        assertEquals(List.of(A), sim.stateWorld().party);
        assertFalse(sim.stateWorld().noGrupo(B));
        assertEquals(1, World.MAX_GRUPO);
    }

    @Test
    void entrarDeNovoNaoDuplicaENpcSemCompanionEhIgnorado() throws Exception {
        Simulation sim = novo();
        sim.applyNow(List.of(efeito("{party: {add: " + A + "}}"), efeito("{party: {add: " + A + "}}")));
        sim.applyNow(List.of(efeito("{party: {add: aldea}}")));
        sim.step();
        assertEquals(List.of(A), sim.stateWorld().party);
    }

    @Test
    void dispensarSaiDoGrupo() throws Exception {
        Simulation sim = novo();
        sim.applyNow(List.of(efeito("{party: {add: " + A + "}}")));
        sim.step();
        sim.stateWorld().diasSemPagar.put(A, 2);
        sim.submit(new Command.DismissCompanion(A));
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.contains(new SimEvent.PartyChanged(A, false)), eventos.toString());
        assertTrue(sim.stateWorld().party.isEmpty());
        assertTrue(sim.stateWorld().allies.isEmpty());
        assertTrue(sim.stateWorld().diasSemPagar.isEmpty());
    }

    // ---------------------------------------------------------------- save

    @Test
    void saveComGrupoVoltaComOMesmoHash() throws Exception {
        Simulation sim = novo();
        sim.applyNow(List.of(efeito("{party: {add: " + A + "}}")));
        sim.step();
        World w = sim.stateWorld();
        w.allies.get(A).vida = 23.5;
        w.allies.get(A).estado = World.CAIDO;
        w.diasSemPagar.put(A, 2);
        EnemyState lobo = new EnemyState("lobo#1", "lobo", "personagem.lobo");
        lobo.alvo = A;
        w.enemies.add(lobo);
        EnemyState outro = new EnemyState("lobo#2", "lobo", "personagem.lobo");
        w.enemies.add(outro);

        String antes = SaveGame.hash(w);
        Path arquivo = temp.resolve("grupo" + SaveGame.EXTENSION);
        SaveGame.write(arquivo, w, "teste");
        World lido = SaveGame.read(arquivo).world();

        assertEquals(antes, SaveGame.hash(lido));
        assertEquals(List.of(A), lido.party);
        assertEquals(23.5, lido.allies.get(A).vida);
        assertEquals(World.CAIDO, lido.allies.get(A).estado);
        assertEquals(2, lido.diasSemPagar.get(A));
        assertEquals(A, lido.enemies.get(0).alvo);
        assertNull(lido.enemies.get(1).alvo);
    }

    @Test
    void saveSemOsCamposNovosLeComPadraoEOEstadoVazioNaoOsGrava() throws Exception {
        Simulation sim = novo();
        ObjectNode estado = SaveGame.toJson(sim.stateWorld());
        // sem grupo, o JSON fica como era: nenhum campo novo (o hash dos saves antigos não muda)
        assertFalse(estado.has("party"));
        assertFalse(estado.has("allies"));
        assertFalse(estado.toString().contains("diasSemPagar"));
        assertFalse(estado.toString().contains("\"alvo\""));

        World w = SaveGame.fromJson(estado);
        assertTrue(w.party.isEmpty());
        assertTrue(w.allies.isEmpty());
        assertTrue(w.diasSemPagar.isEmpty());
        assertFalse(w.noGrupo(A));
        assertEquals(SaveGame.hash(sim.stateWorld()), SaveGame.hash(w));
    }

    // ---------------------------------------------------------------- R4-03: seguir o jogador

    private static void passos(Simulation sim, int n) {
        for (int i = 0; i < n; i++) sim.step();
    }

    private static double distancia(Simulation sim, String npc) {
        var n = sim.stateWorld().npcs.get(npc);
        return Math.hypot(n.x - sim.view().playerX(), n.y - sim.view().playerY());
    }

    private static void mesmoHashNoSave(Simulation sim, String nome) throws Exception {
        World w = sim.stateWorld();
        String antes = SaveGame.hash(w);
        Path arquivo = temp.resolve(nome + SaveGame.EXTENSION);
        SaveGame.write(arquivo, w, "teste");
        assertEquals(antes, SaveGame.hash(SaveGame.read(arquivo).world()), nome);
    }

    private static Simulation comGrupo() throws Exception {
        Simulation sim = novo();
        sim.applyNow(List.of(efeito("{party: {add: " + A + "}}")));
        sim.step();
        passos(sim, 5);
        return sim;
    }

    @Test
    void segueNaAreaNaVelocidadeDoJogadorEFicaParadaPerto() throws Exception {
        Simulation sim = comGrupo();
        mesmoHashNoSave(sim, "seg0");
        assertEquals(sim.view().areaId(), sim.stateWorld().npcs.get(A).areaId);
        assertTrue(distancia(sim, A) < 2.5, "reaparece junto ao entrar: " + distancia(sim, A));
        // o jogador anda de ponto a ponto, a menos de 12 m: ela anda atrás, sem sumir e reaparecer
        double x0 = sim.view().playerX(), y0 = sim.view().playerY();
        sim.submit(new Command.Teleport(x0 + 6, y0));
        sim.step();
        assertEquals(x0 + 6, sim.view().playerX(), 1e-6, "o teleporte vale: a área tem espaço");
        var npc = sim.stateWorld().npcs.get(A);
        double antesX = npc.x;
        passos(sim, 3);
        assertTrue(Math.abs(npc.x - antesX) <= Simulation.WALK_SPEED * Simulation.DT * 3 + 1e-6, "anda, não salta");
        passos(sim, 600);
        assertTrue(distancia(sim, A) <= 1.6 + 0.5 + 0.2, "alcança e para: " + distancia(sim, A));
        assertFalse(npc.moving);
        assertEquals("seguindo", npc.activity);
        mesmoHashNoSave(sim, "seg1");
    }

    @Test
    void atravessaTresAreasEReapareceJunto() throws Exception {
        Simulation sim = comGrupo();
        for (String area : List.of("taverna", "vila", "oficina")) {
            sim.submit(new Command.EnterArea(area, null));
            sim.step();
            passos(sim, 3);
            var npc = sim.stateWorld().npcs.get(A);
            assertEquals(area, sim.view().areaId());
            assertEquals(area, npc.areaId);
            assertTrue(distancia(sim, A) < 3, area + ": " + distancia(sim, A));
            mesmoHashNoSave(sim, "area_" + area);
        }
        // a mais de 12 m: reaparece, não atravessa o mapa andando
        sim.submit(new Command.EnterArea("vila", null));
        passos(sim, 3);
        var npc = sim.stateWorld().npcs.get(A);
        npc.x += 20;
        passos(sim, 2);
        assertTrue(distancia(sim, A) < 3, "reapareceu: " + distancia(sim, A));
    }

    @Test
    void dormeEEsperaJunto() throws Exception {
        Simulation sim = comGrupo();
        sim.submit(new Command.Wait(3));
        passos(sim, 3);
        assertEquals(sim.view().areaId(), sim.stateWorld().npcs.get(A).areaId);
        assertTrue(distancia(sim, A) < 3, "esperou junto: " + distancia(sim, A));
        assertEquals("seguindo", sim.stateWorld().npcs.get(A).activity);
        // fora do grupo a agenda mandaria ela à praça; no grupo ela fica com o jogador mesmo depois de horas
        sim.submit(new Command.Wait(12));
        passos(sim, 3);
        assertTrue(distancia(sim, A) < 3, "continua junto: " + distancia(sim, A));
        mesmoHashNoSave(sim, "espera");
    }

    @Test
    void derrotaDoJogadorELaContinuaJunto() throws Exception {
        Simulation sim = comGrupo();
        sim.stateWorld().health = 0;
        passos(sim, 3);
        assertFalse(sim.view().dead());
        assertEquals(sim.view().areaId(), sim.stateWorld().npcs.get(A).areaId);
        assertTrue(distancia(sim, A) < 3, "acordou junto: " + distancia(sim, A));
        assertTrue(sim.stateWorld().noGrupo(A));
        mesmoHashNoSave(sim, "derrota");
    }

    @Test
    void saiDoGrupoEVaiParaAAgenda() throws Exception {
        Simulation sim = comGrupo();
        sim.submit(new Command.EnterArea("taverna", null));
        passos(sim, 3);
        assertEquals("taverna", sim.stateWorld().npcs.get(A).areaId);
        sim.applyNow(List.of(efeito("{party: {remove: " + A + "}}")));
        passos(sim, 3);
        var npc = sim.stateWorld().npcs.get(A);
        var praca = mundo.area("vila").spots().get("praca");
        assertEquals("vila", npc.areaId);
        assertEquals(praca.x(), npc.x, 1e-6);
        assertEquals(praca.y(), npc.y, 1e-6);
        assertEquals("esperar", npc.activity);
        assertEquals("vila/praca", npc.target);
        mesmoHashNoSave(sim, "saiu");
    }

    @Test
    void semGrupoNadaMudaNoMundo() throws Exception {
        Simulation a = novo(), b = novo();
        passos(a, 400);
        passos(b, 400);
        assertEquals(SaveGame.hash(a.stateWorld()), SaveGame.hash(b.stateWorld()));
    }

    // ---------------------------------------------------------------- R4-06: salário, saídas, testemunha, comentários

    private static Simulation comC() throws Exception {
        Simulation sim = novo();
        sim.applyNow(List.of(efeito("{party: {add: " + C + "}}")));
        sim.step();
        passos(sim, 5);
        return sim;
    }

    /** Espera de hora em hora até começar o dia {@code dia}; para se um diálogo abrir. */
    private static void ateODia(Simulation sim, int dia) {
        while (sim.stateWorld().clock.day() < dia && sim.stateWorld().dialogue == null) {
            sim.submit(new Command.Wait(1));
            passos(sim, 2);
        }
    }

    private static List<SimEvent> coletar(Simulation sim, int n) {
        List<SimEvent> todos = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) todos.addAll(sim.step());
        return todos;
    }

    private static long linhasDeComentario(List<SimEvent> eventos) {
        return eventos.stream().filter(e -> e instanceof SimEvent.AmbientLine l && l.ambientId() != null
                && l.ambientId().startsWith("zz_comentario")).count();
    }

    @Test
    void et05aSegueTresAreasEPagaDoisDiasEVaiEmboraNoTerceiroSemPagar() throws Exception {
        Simulation sim = comC();
        World w = sim.stateWorld();
        w.moedas.put("cobre", 4); // paga 2 dias de 2 moedas
        // 1. segue por três áreas
        for (String area : List.of("taverna", "vila", "oficina")) {
            sim.submit(new Command.EnterArea(area, null));
            passos(sim, 4);
            assertEquals(area, w.npcs.get(C).areaId);
            mesmoHashNoSave(sim, "et05a_" + area);
        }
        // 2. é paga 2 dias
        int dia0 = w.clock.day();
        ateODia(sim, dia0 + 1);
        assertEquals(2, w.dinheiro());
        assertEquals(0, w.diasSemPagar.getOrDefault(C, 0));
        mesmoHashNoSave(sim, "et05a_dia1");
        ateODia(sim, dia0 + 2);
        assertEquals(0, w.dinheiro());
        assertEquals(0.0, w.var(C + "_dias_sem_pagar"));
        mesmoHashNoSave(sim, "et05a_dia2");
        // 3. fica sem pagar: com 1 e 2 dias ela segue (maxUnpaidDays = 2)
        ateODia(sim, dia0 + 3);
        assertEquals(1, w.diasSemPagar.get(C));
        ateODia(sim, dia0 + 4);
        assertEquals(2, w.diasSemPagar.get(C));
        assertEquals(2.0, w.var(C + "_dias_sem_pagar"));
        sim.submit(new Command.Wait(2));
        passos(sim, 400);
        assertTrue(w.noGrupo(C), "no 2º dia sem pagar ainda fica");
        assertNull(w.dialogue);
        mesmoHashNoSave(sim, "et05a_dia4");
        // 4. passa de maxUnpaidDays: a conversa certa abre e, ao fim dela, sai do grupo
        ateODia(sim, dia0 + 5);
        assertEquals(3, w.diasSemPagar.get(C));
        sim.submit(new Command.Wait(1));
        passos(sim, 2);
        passos(sim, 600); // o próximo momento livre (a cada 10 minutos de jogo)
        assertNotNull(w.dialogue, "abriu a conversa de saída");
        assertEquals("vai_embora_sem_paga", w.dialogue.nodeId);
        assertTrue(w.noGrupo(C), "ainda no grupo durante a conversa");
        mesmoHashNoSave(sim, "et05a_conversa");
        sim.submit(new Command.Advance());
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.contains(new SimEvent.PartyChanged(C, false)), eventos.toString());
        assertFalse(w.noGrupo(C));
        assertNull(w.dialogue);
        assertEquals(0.0, w.var(C + "_dias_sem_pagar"));
        mesmoHashNoSave(sim, "et05a_saiu");
    }

    @Test
    void atoFeitoLongeDelaMudaAOpiniaoEAOpiniaoBaixaLevaAConversaDeSaida() throws Exception {
        Simulation sim = comC();
        World w = sim.stateWorld();
        w.npcs.get(C).x += 50; // longe: fora do alcance de qualquer testemunha comum
        int antes = w.opinion(C);
        sim.applyNow(List.of(efeito("{deed: roubo}")));
        sim.step();
        assertEquals(antes - 30, w.opinion(C), "ela vê o ato de qualquer distância");
        // a hora vira, a saída por opinião fica pendente e abre quando o jogador está livre
        sim.submit(new Command.Wait(1));
        passos(sim, 2);
        passos(sim, 600);
        assertNotNull(w.dialogue);
        assertEquals("vai_embora_zangada", w.dialogue.nodeId);
        mesmoHashNoSave(sim, "zangada");
        sim.submit(new Command.Advance());
        sim.step();
        assertFalse(w.noGrupo(C));
    }

    @Test
    void foraDoGrupoNaoViuOAto() throws Exception {
        Simulation sim = novo();
        World w = sim.stateWorld();
        int antes = w.opinion(C);
        w.npcs.get(C).x += 50;
        sim.applyNow(List.of(efeito("{deed: roubo}")));
        sim.step();
        assertEquals(antes, w.opinion(C));
    }

    @Test
    void dormindoNaoViuOAto() throws Exception {
        Simulation sim = comC();
        World w = sim.stateWorld();
        int antes = w.opinion(C);
        w.npcs.get(C).activity = "dormir";
        sim.applyNow(List.of(efeito("{deed: roubo}")));
        sim.step();
        assertEquals(antes, w.opinion(C));
    }

    @Test
    void conversaDeAteQuatroMetrosNoGrupo() throws Exception {
        Simulation sim = comC();
        World w = sim.stateWorld();
        w.npcs.get(C).x = sim.view().playerX() + 3.5;
        w.npcs.get(C).y = sim.view().playerY();
        sim.submit(new Command.Talk(C));
        assertTrue(sim.step().contains(new SimEvent.AmbientLine(null, C, "Estou com você.")), "a 3,5 m ela responde sem o jogador andar");
        assertNull(w.dialogue, "só uma frase: sem tela (D-240)");
    }

    @Test
    void comentarioNaoRepeteAntesDe90Segundos() throws Exception {
        Simulation sim = comC();
        World w = sim.stateWorld();
        long inicio = w.clock.tick();
        assertEquals(2, linhasDeComentario(coletar(sim, 2600)), "um comentário (2 falas) nos primeiros 2600 ticks");
        long ultimo = (long) w.var(C + "_ultimo_comentario");
        assertTrue(ultimo > inicio && ultimo <= inicio + 300, "guardado numa var de mundo: " + (ultimo - inicio));
        mesmoHashNoSave(sim, "comentario1");
        assertEquals(2, linhasDeComentario(coletar(sim, 1500)), "o segundo só depois dos 90 s");
        assertTrue((long) w.var(C + "_ultimo_comentario") - ultimo >= Grupo.INTERVALO_COMENTARIO);
        mesmoHashNoSave(sim, "comentario2");
    }

    @Test
    void comentarioNaoSaiSemGrupo() throws Exception {
        assertEquals(0, linhasDeComentario(coletar(novo(), 3000)));
    }

    // ---------------------------------------------------------------- R7-03: ET-05b, a companheira na viagem

    private static final String VESSA = "vessa";

    /** A Vessa de verdade (content/ real, sem a cópia de teste), no grupo, com o jogador na estrada e dinheiro. */
    private static Simulation vessaNaEstrada(long semente, int moedas) throws Exception {
        Simulation sim = Simulation.newGame(real, semente, "estrada", Simulation.PACE_NORMAL);
        sim.stateWorld().moedas.put("cobre", moedas);
        sim.applyNow(List.of(new Effect.Learn("player", "brasa_velha_funde_cobre", null, "heard"),
                efeito("{party: {add: " + VESSA + "}}")));
        sim.step();
        passos(sim, 5);
        assertTrue(sim.stateWorld().noGrupo(VESSA));
        assertEquals("estrada", sim.view().areaId());
        return sim;
    }

    private static void ateOTick(Simulation sim, long tick) {
        sim.fastForward(tick - sim.stateWorld().clock.tick());
    }

    private static void juntoNaChegada(Simulation sim, String area) {
        var vessa = sim.stateWorld().npcs.get(VESSA);
        assertEquals(area, sim.view().areaId());
        assertEquals(area, vessa.areaId, "a companheira chega na área do jogador");
        passos(sim, 3);
        assertTrue(sim.stateWorld().noGrupo(VESSA));
        assertTrue(distancia(sim, VESSA) < 3, "perto do jogador: " + distancia(sim, VESSA));
    }

    @Test
    void et05bViagemAPeComAVessaPagaChegaJuntoECobraOsDiasDeEstrada() throws Exception {
        Simulation sim = vessaNaEstrada(31, 40);
        World w = sim.stateWorld();
        mesmoHashNoSave(sim, "et05b_pe_antes");
        int dia0 = w.clock.day();
        sim.submit(new Command.Travel("brasa_velha", null));
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.stream().noneMatch(e -> e instanceof SimEvent.Refused), eventos.toString());
        assertEquals(null, w.journey, "a viagem terminou");
        juntoNaChegada(sim, "brasa_velha");
        int dias = w.clock.day() - dia0;
        assertTrue(dias >= 0);
        assertEquals(40 - 2 * dias, w.dinheiro(), "salário cobrado pelos dias de estrada (" + dias + ")");
        assertEquals(0, w.diasSemPagar.getOrDefault(VESSA, 0));
        mesmoHashNoSave(sim, "et05b_pe_depois");
    }

    @Test
    void et05bViagemACaravanaPagandoPassagemEChegaJunto() throws Exception {
        Simulation sim = vessaNaEstrada(32, 40);
        World w = sim.stateWorld();
        long tph = w.clock.ticksPerHour(), tpd = w.clock.ticksPerDay();
        ateOTick(sim, 2 * tpd + 5 * tph); // dia 3, 05:00: a caravana sai às 06:00
        assertEquals("estrada", sim.view().areaId());
        int dia0 = w.clock.day(), moedas0 = w.dinheiro();
        mesmoHashNoSave(sim, "et05b_car_antes");
        sim.submit(new Command.Travel("brasa_velha", Viagem.CARAVANA + "caravana_sal"));
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.stream().noneMatch(e -> e instanceof SimEvent.Refused), eventos.toString());
        juntoNaChegada(sim, "brasa_velha");
        int dias = w.clock.day() - dia0;
        assertEquals(moedas0 - 6 - 2 * dias, w.dinheiro(), "passagem (6) e salário de " + dias + " dia(s)");
        mesmoHashNoSave(sim, "et05b_car_depois");
    }

    @Test
    void et05bViagemACaravanaTrabalhandoEChegaJunto() throws Exception {
        Simulation sim = vessaNaEstrada(33, 40);
        World w = sim.stateWorld();
        long tph = w.clock.ticksPerHour(), tpd = w.clock.ticksPerDay();
        ateOTick(sim, 2 * tpd + 5 * tph);
        w.hunger = 0;
        int dia0 = w.clock.day(), moedas0 = w.dinheiro();
        sim.submit(new Command.Travel("brasa_velha", Viagem.CARAVANA + "caravana_sal:trabalho"));
        List<SimEvent> eventos = sim.step();
        assertTrue(eventos.stream().noneMatch(e -> e instanceof SimEvent.Refused), eventos.toString());
        assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.JobFinished), "recebeu o pagamento do trabalho");
        juntoNaChegada(sim, "brasa_velha");
        int dias = w.clock.day() - dia0;
        var pago = eventos.stream().filter(e -> e instanceof SimEvent.JobFinished).map(e -> (SimEvent.JobFinished) e).findFirst().get();
        assertEquals(moedas0 + pago.pay() - 2 * dias, w.dinheiro(), "sem passagem; pagamento do trabalho menos o salário");
        mesmoHashNoSave(sim, "et05b_trab_depois");
    }

    @Test
    void et05bSemPagamentoNaEstradaElaSaiPelaRegraDeSalario() throws Exception {
        // sem dinheiro: a pé (de graça), ela fica sem pagamento; com maxUnpaidDays = 2 sai ao passar de 2 dias.
        // A estrada tem emboscada sorteada: usa a primeira semente em que a caminhada chega inteira.
        Simulation sim = null;
        for (long semente = 40; sim == null && semente < 80; semente++) {
            Simulation t = vessaNaEstrada(semente, 0);
            t.submit(new Command.Travel("brasa_velha", null));
            t.step();
            if ("brasa_velha".equals(t.view().areaId())) sim = t;
        }
        assertNotNull(sim, "alguma semente chega sem emboscada");
        World w = sim.stateWorld();
        mesmoHashNoSave(sim, "et05b_sempaga_chegou");
        int dia = w.clock.day();
        ateODia(sim, dia + 4);
        assertTrue(w.diasSemPagar.getOrDefault(VESSA, 0) >= 3, String.valueOf(w.diasSemPagar));
        passos(sim, 2);
        passos(sim, 600);
        if (w.dialogue != null) {
            mesmoHashNoSave(sim, "et05b_sempaga_conversa");
            sim.submit(new Command.Advance());
            for (int i = 0; i < 6 && w.dialogue != null; i++) {
                sim.step();
                if (w.dialogue != null) sim.submit(new Command.Advance());
            }
        }
        assertFalse(w.noGrupo(VESSA), "saiu do grupo pela regra de salário");
        mesmoHashNoSave(sim, "et05b_sempaga_saiu");
    }

    @Test
    void et05bNoMeioDaJornadaInterrompidaElaEstaJuntoESalvaComOMesmoHash() throws Exception {
        // a estrada sorteia emboscada: a primeira semente que interrompe a caminhada deixa o jogador "no meio"
        for (long semente = 30; semente < 80; semente++) {
            Simulation sim = vessaNaEstrada(semente, 40);
            World w = sim.stateWorld();
            sim.submit(new Command.Travel("brasa_velha", null));
            List<SimEvent> eventos = sim.step();
            if (w.journey == null) continue;
            assertTrue(eventos.stream().anyMatch(e -> e instanceof SimEvent.TravelEnded t && t.interrupted()), eventos.toString());
            assertTrue(w.noGrupo(VESSA), "segue no grupo no meio da jornada");
            assertEquals(sim.view().areaId(), w.npcs.get(VESSA).areaId, "na mesma área do jogador");
            passos(sim, 3);
            assertTrue(distancia(sim, VESSA) < 3, "perto do jogador: " + distancia(sim, VESSA));
            mesmoHashNoSave(sim, "et05b_meio");
            // salvar e carregar no meio devolve o mesmo grupo e a mesma jornada
            Path arquivo = temp.resolve("et05b_meio_estado" + SaveGame.EXTENSION);
            SaveGame.write(arquivo, w, "teste");
            World lido = SaveGame.read(arquivo).world();
            assertEquals(w.journey, lido.journey);
            assertEquals(List.of(VESSA), lido.party);
            return;
        }
        org.junit.jupiter.api.Assertions.fail("nenhuma semente interrompeu a caminhada na estrada");
    }
}
