package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import etrava.sim.story.Story;
import etrava.sim.world.Clima;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** F6-01: dia da semana na agenda e nas condições, meses da cultura e clima por região. */
class CalendarioTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static ContentDb content;

    @BeforeAll
    static void carregar() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
        assertEquals(List.of(), content.problems());
    }

    private static Condition cond(String json) throws Exception {
        return Rules.condition(JSON.readTree(json));
    }

    @Test
    void condicaoWeekdayValeSoNosDiasDados() throws Exception {
        Simulation sim = Simulation.newGame(content, 1, null, Simulation.PACE_NORMAL);
        Story story = new Story(content, sim.stateWorld(), (t, i, e) -> {});
        Condition quarta = cond("{\"weekday\": [\"qua\"]}");
        assertEquals(new Condition.Weekday(List.of("qua")), quarta);
        assertFalse(story.test(quarta, null), "o dia 1 é segunda");
        sim.stateWorld().clock.advance(2 * sim.stateWorld().clock.ticksPerDay());
        assertTrue(story.test(quarta, null), "o dia 3 é quarta");
        sim.stateWorld().clock.advance(7 * sim.stateWorld().clock.ticksPerDay());
        assertTrue(story.test(quarta, null), "o dia 10 também");
        assertTrue(story.test(cond("{\"weekday\": \"seg\"}"), null) == false);
    }

    @Test
    void blocoDeAgendaComDaysVaiParaACondicao() throws Exception {
        var lido = JSON.readValue("{\"from\":\"06:00\",\"to\":\"18:00\",\"do\":\"x\",\"at\":\"vila/poco\",\"days\":[\"dom\"]}", NpcDef.Block.class);
        assertEquals(List.of("dom"), lido.days());
        var bloco = new NpcDef.Block("06:00", "18:00", "x", "vila/poco", false, null, List.of("dom"));
        assertTrue(bloco.conditional());
        assertEquals(new Condition.Weekday(List.of("dom")), bloco.condition());
        assertFalse(new NpcDef.Block("06:00", "18:00", "x", "vila/poco", false, null, null).conditional(),
                "sem days = todo dia, como antes");
    }

    @Test
    void mesesDaCulturaEClimaPorRegiao() {
        var ferrugem = content.calendars().get("ferrugem");
        var caldris = content.calendars().get("caldris");
        assertNotNull(ferrugem);
        assertNotNull(caldris);
        assertEquals(ferrugem.months().get(0), ferrugem.mes(1));
        assertEquals(1, ferrugem.diaDoMes(1));
        assertEquals(ferrugem.months().get(1), ferrugem.mes(31));
        assertEquals(30, ferrugem.diaDoMes(30));
        assertEquals(ferrugem.months().get(0), ferrugem.mes(1 + 30 * ferrugem.months().size()), "o ano recomeça");

        var pedra = Clima.regiaoDaArea(content, "vila");
        assertEquals("ferrugem_interior", pedra.id());
        assertEquals(ferrugem, Clima.calendario(content, pedra));
        assertEquals("caldris", Clima.regiaoDaArea(content, "fornal_oficina").id());
        for (int dia = 1; dia <= 40; dia++) {
            assertEquals(Clima.tempo(pedra, 42, dia), Clima.tempo(pedra, 42, dia), "mesmo dia, mesmo tempo");
            assertTrue(pedra.weather().containsKey(Clima.tempo(pedra, 42, dia)));
        }
        assertNull(Clima.tempo(null, 42, 1));
    }
}
