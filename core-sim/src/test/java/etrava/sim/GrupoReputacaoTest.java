package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import etrava.sim.save.SaveGame;
import etrava.sim.story.Story;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** F4-01: reputação por grupo (groups.yaml, efeito e condição {@code group}, evento, save, crônica nos limiares). */
class GrupoReputacaoTest {
    private static ContentDb db;

    @BeforeAll
    static void carregar() throws Exception {
        db = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    private static Simulation novo() { return Simulation.newGame(db, 7, null, Simulation.PACE_NORMAL); }

    private static Effect efeito(String yaml) throws Exception { return Rules.effect(new YAMLMapper().readTree(yaml)); }

    private static Story story(Simulation sim) {
        return new Story(sim.content(), sim.stateWorld(), (tick, interrompe, efeitos) -> {});
    }

    private static long cronicas(World w) { return w.chronicle.stream().filter(c -> c.type().equals("grupo")).count(); }

    @Test
    void osQuatroGruposDeCaldrisComecamNoStart() {
        assertEquals(List.of("turno", "sindicato", "companhia", "guarda"), List.copyOf(db.groups().keySet()));
        assertTrue(db.groups().values().stream().allMatch(g -> g.region().equals("caldris")));
        Simulation sim = novo();
        for (var g : db.groups().values()) assertEquals(g.start(), sim.stateWorld().grupos().get(g.id()));
    }

    @Test
    void efeitoSomaLimitaEEmiteEventoECondicaoLe() throws Exception {
        Simulation sim = novo();
        Story story = story(sim);
        List<SimEvent> eventos = new ArrayList<>();
        story.apply(efeito("{group: {id: turno, add: 30}}"), null, "teste", eventos);
        assertEquals(40, sim.stateWorld().grupos.get("turno")); // começa em 10 (F4-09)
        assertTrue(eventos.contains(new SimEvent.GroupChanged("turno", 10, 40)));
        story.apply(efeito("{group: {id: turno, add: 500}}"), null, "teste", eventos);
        assertEquals(100, sim.stateWorld().grupos.get("turno"));
        story.apply(efeito("{group: {id: guarda, add: -500}}"), null, "teste", eventos);
        assertEquals(-100, sim.stateWorld().grupos.get("guarda"));

        Condition alto = Rules.condition(new YAMLMapper().readTree("{group: {id: turno, min: 50}}"));
        Condition baixo = Rules.condition(new YAMLMapper().readTree("{group: {id: guarda, max: -50}}"));
        Condition neutro = Rules.condition(new YAMLMapper().readTree("{group: {id: sindicato, min: 1}}"));
        assertTrue(story.test(alto, null));
        assertTrue(story.test(baixo, null));
        assertFalse(story.test(neutro, null));
        assertEquals(efeito("{group: {id: turno, add: 5}}"), Rules.effect(Rules.toJson(efeito("{group: {id: turno, add: 5}}"))));
    }

    @Test
    void cronicaSoQuandoCruzaOsLimiares() throws Exception {
        Simulation sim = novo();
        Story story = story(sim);
        World w = sim.stateWorld();
        story.apply(efeito("{group: {id: turno, add: 10}}"), null, "t", null);
        assertEquals(0, cronicas(w));
        story.apply(efeito("{group: {id: turno, add: 20}}"), null, "t", null); // 10 + 10 + 20 = 40: cruzou +25
        assertEquals(1, cronicas(w));
        assertTrue(w.chronicle.stream().anyMatch(c -> c.text().equals("O turno passou a confiar em você.")));
        story.apply(efeito("{group: {id: turno, add: 5}}"), null, "t", null); // 45: nada
        assertEquals(1, cronicas(w));
        story.apply(efeito("{group: {id: turno, add: 70}}"), null, "t", null); // 100: cruzou +50
        assertEquals(2, cronicas(w));
        story.apply(efeito("{group: {id: turno, add: -140}}"), null, "t", null); // -40: desceu por 50 e 25... cruza -25
        assertEquals(3, cronicas(w));
    }

    @Test
    void saveGuardaSoOQueMudouESaveAntigoCarregaComOStart() throws Exception {
        Simulation sim = novo();
        // sem mexer: o save fica como era (nenhum campo novo)
        assertFalse(SaveGame.toJson(sim.stateWorld()).has("grupos"));
        story(sim).apply(efeito("{group: {id: sindicato, add: -12}}"), null, "t", null);
        ObjectNode estado = SaveGame.toJson(sim.stateWorld());
        assertEquals(-12, estado.path("grupos").path("sindicato").asInt());
        assertFalse(estado.path("grupos").has("turno"));
        World lido = SaveGame.fromJson(estado);
        assertEquals(-12, lido.grupos.get("sindicato"));
        // save sem o campo (esquema 8 ou 9 antigo): a simulação preenche com o start
        estado.remove("grupos");
        World antigo = SaveGame.fromJson(estado);
        assertTrue(antigo.grupos.isEmpty());
        Simulation de = Simulation.fromWorld(db, antigo);
        assertEquals(0, de.stateWorld().grupos().get("sindicato"));
    }

    @Test
    void grupoInexistenteEIgnorado() throws Exception {
        Simulation sim = novo();
        story(sim).apply(efeito("{group: {id: zz, add: 5}}"), null, "t", null);
        assertFalse(sim.stateWorld().grupos.containsKey("zz"));
    }
}
