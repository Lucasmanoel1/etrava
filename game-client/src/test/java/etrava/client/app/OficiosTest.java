package etrava.client.app;

import static org.junit.jupiter.api.Assertions.*;

import etrava.client.render.SceneRenderer.ActorDraw;
import etrava.sim.content.AssetManifest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** O trabalho que se ouve (D-218). */
class OficiosTest {
    private static final String YAML = """
            animacoes:
              trabalhar_martelo: {som: sfx.a, quadro: 6, chance: 1, volume: 0.5, alcance: 20}
              sentado: {quadro: 0, chance: 1}
            atividades:
              comer: {som: sfx.b, chance: 1}
            """;

    private static ActorDraw ator(String anim, String atividade) {
        ActorDraw a = new ActorDraw();
        a.id = "x";
        a.animAgora = anim;
        a.activity = atividade;
        return a;
    }

    private static int voltas(Oficios o, ActorDraw a, double jx, int n) {
        int sons = 0;
        for (int i = 0; i < n * 8 * 4; i++) {       // quatro quadros de tela por quadro de animação
            a.quadroAgora = i / 4 % 8;
            sons += o.passo(List.of(a), jx, 0, 1 / 30f).size();
        }
        return sons;
    }

    @Test
    void soaUmaVezPorPancada() throws Exception {
        assertEquals(5, voltas(Oficios.de(YAML), ator("trabalhar_martelo", "trabalhar"), 1, 5));
    }

    @Test
    void bateEmSeriesComPausa() throws Exception {
        String comPausa = YAML.replace("alcance: 20}", "alcance: 20, serie: 5, pausa: 5}");
        int n = voltas(Oficios.de(comPausa), ator("trabalhar_martelo", "trabalhar"), 1, 60);
        assertTrue(n > 20 && n < 40, "metade das 60 pancadas, mais ou menos: " + n);
    }

    @Test
    void deLongeNaoSeOuve() throws Exception {
        assertEquals(0, voltas(Oficios.de(YAML), ator("trabalhar_martelo", "trabalhar"), 30, 5));
    }

    @Test
    void atividadeTrocaOSomESemSomFicaQuieto() throws Exception {
        Oficios o = Oficios.de(YAML);
        assertEquals("sfx.b", o.regra("sentado", "comer").som());
        assertEquals(0, voltas(o, ator("sentado", "descansar"), 1, 5));
        assertNull(o.regra("parado", "comer"));
    }

    @Test
    void lugarSoaPeloObjetoMaisPerto() throws Exception {
        Oficios o = Oficios.de("lugares: [{props: [forja], som: amb.f, volume: 1, alcance: 10, menos: [taverna]}]");
        var props = List.of(new etrava.sim.content.PropPlacement("forja", "a", 0, 0, 0), new etrava.sim.content.PropPlacement("forja", "b", 30, 0, 0));
        assertEquals(1f, o.lugares("vila", props, 30, 0).get("amb.f"), 1e-6);
        assertTrue(o.lugares("vila", props, 5, 0).get("amb.f") < 0.5f);
        assertTrue(o.lugares("vila", props, 15, 0).isEmpty());
        assertTrue(o.lugares("taverna", props, 0, 0).isEmpty());
    }

    @Test
    void arquivoDoJogoUsaSonsQueExistem() {
        Path raiz = Path.of("").toAbsolutePath();
        while (!Files.exists(raiz.resolve("CLAUDE.md"))) raiz = raiz.getParent();
        AssetManifest m = AssetManifest.load(raiz.resolve("assets"));
        Oficios o = Oficios.carregar(raiz.resolve("assets"));
        assertTrue(o.sons().size() > 5);
        for (String s : o.sons()) assertTrue(m.has(s), s);
        var props = etrava.sim.content.ContentDb.load(raiz.resolve("content")).props();
        assertFalse(o.regrasDeLugar().isEmpty());
        for (var l : o.regrasDeLugar()) {
            assertTrue(m.has(l.som()), l.som());
            for (String p : l.props()) assertTrue(props.containsKey(p), p);
        }
    }
}
