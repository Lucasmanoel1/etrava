package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.ContentDb;
import etrava.sim.content.LocationDef;
import etrava.sim.content.TravelDef;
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
        assertEquals(List.of("ferrugem_interior"), List.copyOf(content.regions().keySet()));
        assertEquals(List.of("pedra_mansa", "posto_encruzilhada"), List.copyOf(content.locations().keySet()));
        for (LocationDef l : content.locations().values()) {
            assertTrue(l.start(), l.id());
            assertEquals("pedra_mansa", l.comarca(), l.id());
            assertEquals("ferrugem_interior", l.region(), l.id());
        }
        assertTrue(content.routes().isEmpty());
        assertTrue(content.dangers().isEmpty());
        assertEquals(TravelDef.PADRAO, content.travel());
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
