package etrava.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import etrava.client.Headless;
import etrava.client.assets.Assets;
import etrava.sim.content.AssetManifest;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * F3-01: o atlas por conjuntos. Três conjuntos sintéticos de um sprite cada (nada de arte do jogo):
 * {@code comum} fica, o da região é trocado, e as regiões dos sprites apontam para as páginas certas.
 */
class ConjuntosTest {
    @TempDir
    Path tmp;
    private Assets assets;
    private String cacheAntes;

    @BeforeEach
    void montar() throws IOException {
        Headless.start();
        cacheAntes = System.getProperty("etrava.cachedir");
        System.setProperty("etrava.cachedir", tmp.resolve("cache").toString());
        Path arte = tmp.resolve("assets/arte");
        Files.createDirectories(arte);
        Files.createDirectories(tmp.resolve("assets/manifest"));
        StringBuilder yaml = new StringBuilder();
        String[][] sprites = {{"obj.comum", "comum", "0xFF2030"}, {"deco.ferrugem", "ferrugem", "0x30FF20"},
                {"pred.caldris", "caldris", "0x2030FF"}};
        for (String[] s : sprites) {
            BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) img.setRGB(x, y, 0xFF000000 | Integer.decode(s[2]));
            ImageIO.write(img, "png", arte.resolve(s[0] + ".png").toFile());
            yaml.append("- id: \"").append(s[0]).append("\"\n  type: \"sprite\"\n  file: \"arte/").append(s[0])
                    .append(".png\"\n  anchor: [4.0, 8.0]\n  scale: 2\n  set: \"").append(s[1]).append("\"\n");
        }
        Files.writeString(tmp.resolve("assets/manifest/arte.yaml"), yaml.toString());
        assets = new Assets(tmp.resolve("assets"));
    }

    @AfterEach
    void soltar() {
        assets.dispose();
        if (cacheAntes == null) System.clearProperty("etrava.cachedir");
        else System.setProperty("etrava.cachedir", cacheAntes);
    }

    private static int pagina(TextureRegion r) {
        return (int) Math.floor(r.getU());
    }

    @Test
    void entradaSemSetEComum() {
        assertEquals("comum", new AssetManifest.Entry("x", "sprite", "x.png", null, null, null, null, null, null, null,
                null, null).conjunto());
        assertEquals("caldris", assets.manifest().get("pred.caldris").conjunto());
    }

    @Test
    void carregaComumMaisARegiaoEOutroConjuntoNaoCarrega() {
        assets.preloadSprites("ferrugem");
        assertEquals(Map.of("comum", 1, "ferrugem", 1), assets.paginasPorConjunto());
        assertEquals(2, assets.paginasIndexadas().size());
        assertEquals(0, pagina(assets.sprite("obj.comum").region()), "comum na primeira página");
        assertEquals(1, pagina(assets.sprite("deco.ferrugem").region()), "a região na página seguinte");
    }

    @Test
    void trocarSoltaAsPaginasDoAtualECarregaOOutro() {
        assets.preloadSprites("ferrugem");
        Assets.Sprite comum = assets.sprite("obj.comum");
        Assets.Sprite ferrugem = assets.sprite("deco.ferrugem");
        Texture paginaVelha = assets.paginasIndexadas().get(1);

        assets.trocarConjunto("caldris");

        assertEquals("caldris", assets.conjuntoDaRegiao());
        assertEquals(Map.of("comum", 1, "caldris", 1), assets.paginasPorConjunto());
        assertEquals(2, assets.paginasIndexadas().size(), "a página de ferrugem saiu da lista");
        assertFalse(assets.paginasIndexadas().contains(paginaVelha));
        assertFalse(assets.indexada(paginaVelha), "e não vale mais como página do atlas indexado");
        assertSame(comum, assets.sprite("obj.comum"), "o comum não é refeito");
        assertEquals(1, pagina(assets.sprite("pred.caldris").region()), "a região nova ocupa o lugar da antiga");
        assertSame(assets.paginasIndexadas().get(0), assets.sprite("pred.caldris").region().getTexture(),
                "o lote usa a textura da página 0");
        assertNotSame(ferrugem, assets.sprite("deco.ferrugem"), "o sprite do conjunto solto é refeito se alguém o pede");
    }

    @Test
    void voltarLeDoAtlasProntoEOsSpritesVoltam() throws Exception {
        assets.preloadSprites("ferrugem");
        assets.trocarConjunto("caldris");   // solta ferrugem (espera o gravador) e monta caldris
        esperarAtlas("ferrugem");
        assets.trocarConjunto("ferrugem");

        assertEquals(Map.of("comum", 1, "ferrugem", 1), assets.paginasPorConjunto());
        assertEquals(1, pagina(assets.sprite("deco.ferrugem").region()));
        assertEquals(0, pagina(assets.sprite("obj.comum").region()));
        assertEquals(2, assets.paginasIndexadas().size());
    }

    @Test
    void trocarParaOMesmoConjuntoOuParaComumNaoFazNada() {
        assets.preloadSprites("ferrugem");
        List<Texture> antes = List.copyOf(assets.paginasIndexadas());
        assets.trocarConjunto("ferrugem");
        assets.trocarConjunto("comum");
        assets.trocarConjunto(null);
        assertEquals(antes, assets.paginasIndexadas());
        assertEquals("ferrugem", assets.conjuntoDaRegiao());
    }

    @Test
    void umAtlasProntoPorConjunto() throws Exception {
        assets.preloadSprites("ferrugem");
        esperarAtlas("comum");
        esperarAtlas("ferrugem");
        try (Stream<Path> arquivos = Files.list(tmp.resolve("cache"))) {
            List<String> nomes = arquivos.map(p -> p.getFileName().toString()).sorted().toList();
            assertEquals(2, nomes.size(), nomes.toString());
            assertTrue(nomes.get(0).startsWith("atlas-comum-"), nomes.toString());
            assertTrue(nomes.get(1).startsWith("atlas-ferrugem-"), nomes.toString());
        }
    }

    private void esperarAtlas(String conjunto) throws Exception {
        Path cache = tmp.resolve("cache");
        for (int i = 0; i < 100; i++) {
            try (Stream<Path> arquivos = Files.list(cache)) {
                if (arquivos.anyMatch(p -> p.getFileName().toString().startsWith("atlas-" + conjunto + "-")
                        && p.toString().endsWith(".bin"))) return;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("o atlas pronto de " + conjunto + " não foi gravado");
    }
}
