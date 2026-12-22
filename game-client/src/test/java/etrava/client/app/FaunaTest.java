package etrava.client.app;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.content.AssetManifest;
import etrava.sim.content.ContentDb;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Bichos (D-215): o arquivo aponta para coisas que existem, e o comportamento é o combinado. */
class FaunaTest {
    private static Path raiz(String pasta) {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent())
            if (Files.isDirectory(p.resolve(pasta)) && Files.exists(p.resolve("CLAUDE.md"))) return p.resolve(pasta);
        throw new IllegalStateException(pasta);
    }

    private static Fauna.Grupo grupo(double foge, boolean voa, boolean manso) {
        return new Fauna.Grupo("a", List.of("bicho.x"), 1, null, new double[] {10, 10}, 1, 6, 18, !voa, foge, voa, manso,
                false, List.of("parado"), 0.6, 0.5f, 0, "gato", false, null, List.of(), false);
    }

    private static Fauna rodar(Fauna f, double seg, double hora, double jx, double jy) {
        for (int i = 0; i < seg * 20; i++) f.atualizar("a", 0.05, hora, jx, jy, Map.of(), n -> null, (x, y) -> x > 0 && y > 0);
        return f;
    }

    @Test
    void arquivoApontaParaOQueExiste() {
        ContentDb db = ContentDb.load(raiz("content"));
        AssetManifest m = AssetManifest.load(raiz("assets"));
        List<Fauna.Grupo> grupos = Fauna.carregar(raiz("assets")).grupos();
        assertFalse(grupos.isEmpty());
        for (var v : Fauna.carregar(raiz("assets")).vozes.entrySet()) {
            assertTrue(m.has(v.getKey()), v.getKey());
            assertTrue(m.has(v.getValue().som()), v.getValue().som());
        }
        for (String som : List.of("sfx.bicho.asas", "sfx.bicho.ronrom", "sfx.bicho.cao")) assertTrue(m.has(som), som);
        for (Fauna.Grupo g : grupos) {
            var area = db.area(g.area());
            assertNotNull(area, g.area());
            if (g.ponto() != null) assertTrue(area.spots().containsKey(g.ponto()), g.area() + "/" + g.ponto());
            for (String e : g.especies()) assertTrue(m.has(e), e);
            if (g.carinho() != null) assertTrue(List.of("gato", "cao").contains(g.carinho()), g.carinho());
            if (g.arco() != null) for (String e : g.estagios())
                assertTrue(db.arcs().get(g.arco()).stages().containsKey(e), g.arco() + "/" + e);
            // todo mundo cabe no chão livre em volta do centro
            var nav = area.buildNavGrid(db.props());
            Fauna so = new Fauna(List.of(g));
            so.entrar(g.area(), 12, n -> new double[] {area.spots().get(n).x(), area.spots().get(n).y()}, (x, y) -> !nav.isBlockedAt(x, y));
            assertEquals(g.quantos(), so.bichos().size(), g.area() + "/" + g.ponto());
        }
    }

    @Test
    void galinhaCorreDoJogador() {
        Fauna f = rodar(new Fauna(List.of(grupo(1.5, false, false))), 0.1, 12, 50, 50);
        var b = f.bichos().get(0);
        rodar(f, 3, 12, b.x + 0.5, b.y);
        assertTrue(Math.hypot(b.x - 10, b.y - 10) > 1.2 || b.fugindo(), "ficou parada");
    }

    @Test
    void naChuvaPomboVaiEmboraEGalinhaSeEncolhe() {
        Fauna pombo = rodar(new Fauna(List.of(grupo(2, true, false))), 0.1, 12, 50, 50);
        Fauna galinha = rodar(new Fauna(List.of(grupo(1.5, false, false))), 0.1, 12, 50, 50);
        pombo.chove = galinha.chove = true;
        assertTrue(rodar(pombo, 8, 12, 50, 50).bichos().get(0).d.oculto);
        var g = rodar(galinha, 8, 12, 50, 50).bichos().get(0);
        assertEquals("deitado", g.d.animFixa);
        assertFalse(g.d.oculto);
        pombo.chove = false;
        assertFalse(rodar(pombo, 60, 12, 50, 50).bichos().get(0).d.oculto);
    }

    @Test
    void pomboVoaEVoltaQuandoSossega() {
        Fauna f = rodar(new Fauna(List.of(grupo(2, true, false))), 0.1, 12, 50, 50);
        var b = f.bichos().get(0);
        rodar(f, 0.5, 12, b.x + 0.5, b.y);
        assertTrue(b.voando());
        rodar(f, 5, 12, 10, 10);
        assertTrue(b.d.oculto);
        rodar(f, 60, 12, 50, 50);
        assertFalse(b.d.oculto);
        assertTrue(Math.hypot(b.x - 10, b.y - 10) <= 1.01);
        assertEquals(0, b.alt);
    }

    @Test
    void aNoiteAGalinhaDormeEOPomboVaiEmbora() {
        Fauna f = rodar(new Fauna(List.of(grupo(1.5, false, false), grupo(2, true, false))), 8, 22, 50, 50);
        assertEquals("deitado", f.bichos().get(0).d.animFixa);
        assertFalse(f.bichos().get(0).d.oculto);
        assertTrue(f.bichos().get(1).d.oculto);
    }

    @Test
    void mansoChegaPerto() {
        Fauna f = rodar(new Fauna(List.of(grupo(0, false, true))), 0.1, 12, 50, 50);
        var b = f.bichos().get(0);
        double perto = 99;
        for (int i = 0; i < 60; i++) {
            rodar(f, 1, 12, 12.5, 10);
            perto = Math.min(perto, Math.hypot(b.x - 12.5, b.y - 10));
        }
        assertTrue(perto < 1.2, "não chegou: " + perto);
    }

    @Test
    void mundoParadoNaoMexeNinguem() {
        Fauna f = rodar(new Fauna(List.of(grupo(1.5, false, false))), 0.1, 12, 50, 50);
        var b = f.bichos().get(0);
        double x = b.x;
        f.atualizar("a", 0, 12, b.x, b.y, Map.of(), n -> null, (p, q2) -> true);
        assertEquals(x, b.x);
    }

    @Test
    void vozSoDePertoEDeDia() {
        Fauna f = new Fauna(List.of(grupo(0, false, false)));
        f.vozes.put("bicho.x", new Fauna.Voz("sfx.x", 5, 5));
        rodar(f, 60, 12, 50, 50);
        assertTrue(f.colherSons().isEmpty(), "ouviu de longe");
        rodar(f, 60, 12, 12, 12);
        int perto = f.colherSons().size();
        assertTrue(perto >= 5 && perto <= 40, "vozes em 60 s: " + perto);
        rodar(f, 60, 23, 12, 12);
        assertTrue(f.colherSons().isEmpty(), "falou dormindo");
    }

    @Test
    void carinhoFazSentarEResponder() {
        Fauna f = rodar(new Fauna(List.of(grupo(0, false, true))), 0.1, 12, 50, 50);
        var b = f.bichos().get(0);
        assertEquals("gato", f.carinho(b.d.id));
        f.acariciar(b.d.id, b.x + 1, b.y);
        assertEquals("sfx.bicho.ronrom", f.colherSons().get(0).id());
        rodar(f, 2, 12, b.x + 1, b.y);
        assertEquals("sentado", b.d.animFixa);
        assertEquals(0, b.d.facing, 1e-6);
    }
}
