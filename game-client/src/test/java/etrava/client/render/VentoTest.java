package etrava.client.render;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.content.AssetManifest;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Copas e mato ao vento (D-217). */
class VentoTest {
    private static Path assets() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent())
            if (Files.exists(p.resolve("CLAUDE.md"))) return p.resolve("assets");
        throw new IllegalStateException();
    }

    @Test
    void arquivoApontaParaSpritesQueExistem() {
        Vento v = Vento.carregar(assets());
        AssetManifest m = AssetManifest.load(assets());
        assertFalse(v.plantas().isEmpty());
        for (String id : v.plantas().keySet()) assertTrue(m.has(id), id);
    }

    @Test
    void semVentoFicaParadoEComVentoNaoPassaDaForca() {
        Vento v = new Vento();
        var p = new Vento.Planta(2.6f, 0.35f);
        assertEquals(0, v.topo(p, 3, 4, 0.5f));
        v.agora = 1;
        float min = 0, max = 0;
        for (int i = 0; i < 400; i++) {
            v.tempo = i * 0.05f;
            float t = v.topo(p, 3, 4, 0.5f);
            min = Math.min(min, t);
            max = Math.max(max, t);
        }
        assertTrue(max > 1.5f && max <= 2.6f * 1.16f, "máximo " + max);
        assertTrue(min < 0 && -min < max, "volta menos do que vai: " + min);
    }

    @Test
    void oPeFicaFirmeEAsFaixasSobemEmOrdem() {
        var p = new Vento.Planta(2.6f, 0.35f);
        float um = Vento.inicioDaFaixa(p, 2.4f, 1), dois = Vento.inicioDaFaixa(p, 2.4f, 2);
        assertTrue(um >= 0.35f && dois > um && dois < 1, um + " " + dois);
        assertTrue(Vento.inicioDaFaixa(p, 2.4f, 3) > 1);
    }
}
