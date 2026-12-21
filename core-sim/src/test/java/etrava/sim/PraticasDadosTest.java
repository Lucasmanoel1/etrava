package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.AfflictionDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.PracticeDef;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** S1-01: práticas e aflições carregam do YAML. */
class PraticasDadosTest {
    private static final ContentDb DB = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));

    @Test
    void duasPraticasEDuasAflicoesCarregam() {
        assertTrue(DB.problems().stream().noneMatch(p -> p.contains("practices") || p.contains("afflictions")),
                DB.problems().toString());
        assertTrue(DB.practices().keySet().containsAll(java.util.List.of("fechar_corte", "nao_queimar")));
        assertTrue(DB.afflictions().keySet().containsAll(java.util.List.of("insonia", "febre")));
        PracticeDef p = DB.practices().get("fechar_corte");
        assertEquals("sono", p.cost().kind());
        assertEquals("caster", p.cost().bearer());
        assertEquals("sal_medicinal", p.needs().item());
        assertEquals("no_de_cobre", p.redirect().with().item());
        assertEquals("redirected", DB.practices().get("nao_queimar").cost().bearer());
    }

    @Test
    void estagioEOMaiorMinQueCabe() {
        AfflictionDef i = DB.afflictions().get("insonia");
        assertNull(i.stageFor(1));
        assertEquals("cansado", i.stageFor(2).tag());
        assertEquals("exausto", i.stageFor(5).tag());
        assertEquals(0.5, i.stageFor(7).workFactor());
        assertEquals("acamado", i.stageFor(9).schedule());
        assertNotNull(i.stageFor(20));
    }
}
