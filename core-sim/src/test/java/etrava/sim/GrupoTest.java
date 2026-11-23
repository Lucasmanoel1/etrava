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
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import etrava.sim.save.SaveGame;
import etrava.sim.story.Story;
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
    private static final String A = "zz_companheira", B = "zz_companheira_2";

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
        for (String f : List.of("allies.yaml", "npcs/" + A + ".yaml", "npcs/" + B + ".yaml"))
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
    void contentRealNaoTemAliadoNemCompanheira() {
        assertTrue(real.allies().isEmpty(), "allies.yaml ausente = lista vazia");
        assertTrue(real.npcs().values().stream().noneMatch(n -> n.companion() != null));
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
}
