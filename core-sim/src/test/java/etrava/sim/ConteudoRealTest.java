package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.ContentDb;
import etrava.sim.content.LocationDef;
import etrava.sim.content.TravelDef;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Fumaça do conteúdo real (PLANO v0.2, G2): o Jackson recusa campo desconhecido, e um campo no YAML
 * sem o campo no record apaga o arquivo inteiro, que só vira "problema". Aqui problema nenhum passa.
 */
class ConteudoRealTest {
    static ContentDb content;

    @BeforeAll
    static void carrega() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    @Test
    void conteudoRealCarregaSemProblemas() {
        assertEquals(List.of(), content.problems());
    }

    @Test
    void mundoDeHoje() {
        assertEquals(List.of("ferrugem_interior", "caldris"), List.copyOf(content.regions().keySet()));
        // R5-14: a estrada do cobre (dois trechos e o vau) e Brasa-Velha; R6-06: cada um com dois fatos que o revelam
        assertEquals(java.util.Set.of("pedra_mansa", "posto_encruzilhada", "estrada_do_cobre", "vau_do_cobre", "brasa_velha", "fornal"),
                java.util.Set.copyOf(content.locations().keySet()));
        for (LocationDef l : content.locations().values()) {
            if (l.id().equals("fornal")) { // F1-04: só quem começa lá a conhece (origem marca a visita)
                assertTrue(l.debug());
                assertEquals("caldris", l.region());
                continue;
            }
            if (java.util.Set.of("estrada_do_cobre", "vau_do_cobre", "brasa_velha").contains(l.id())) { // desconhecido até o jogador ouvir falar
                assertFalse(l.start(), l.id());
                assertEquals(2, l.knownFacts().size(), l.id());
                assertFalse(l.debug(), l.id());
                continue;
            }
            assertTrue(l.start(), l.id());
            assertEquals("pedra_mansa", l.comarca(), l.id());
            assertEquals("ferrugem_interior", l.region(), l.id());
        }
        assertEquals(List.of("estrada_do_cobre"), List.copyOf(content.routes().keySet()));
        assertEquals(java.util.Set.of("cobre_trecho_a", "cobre_trecho_b"), content.dangers().keySet());
        assertEquals(TravelDef.PADRAO, content.travel());
    }

    @Test
    void vocabularioDoMundoLe() throws Exception {
        var yaml = new com.fasterxml.jackson.databind.ObjectMapper(
                new com.fasterxml.jackson.dataformat.yaml.YAMLFactory());
        assertEquals(new Condition.Location("pedra_mansa", null),
                Rules.condition(yaml.readTree("{location: {id: pedra_mansa}}")));
        assertEquals(new Condition.Location(null, "pedra_mansa"),
                Rules.condition(yaml.readTree("{location: {comarca: pedra_mansa}}")));
        assertEquals(new Condition.KnowsPlace("posto_encruzilhada"),
                Rules.condition(yaml.readTree("{knowsPlace: {id: posto_encruzilhada}}")));
        for (Effect e : List.of(new Effect.NpcSchedule("avel", "estrada"), new Effect.Travel("r", "pedra_mansa"),
                new Effect.Travel("r", null))) {
            assertEquals(e, Rules.effect(Rules.toJson(e)));
        }
    }

    @Test
    void todaAreaTemLugar() {
        for (ContentDb.AreaEntry e : content.areaEntries().values()) {
            assertNotNull(content.locations().get(e.location()), "área sem lugar: " + e.id());
        }
        assertEquals("pedra_mansa", content.areaEntry("estrutura").location());
        assertEquals("posto_encruzilhada", content.areaEntry("estrada").location());
    }
}
