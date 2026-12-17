package etrava.client.ui;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import etrava.client.Headless;
import etrava.client.assets.Assets;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Peles do tema (U1-02): pele ausente, troca sem recriar os Drawable e cores trocadas no lugar. */
class TemaPeleTest {
    private static BitmapFont font;

    @BeforeAll
    static void load() {
        Headless.start();
        Headless.screen(1280, 720);
        Path a = Path.of(System.getProperty("etrava.assets"));
        font = new Fonts(a, new Assets(a).manifest()).text(1f);
    }

    private static void png(Path arquivo, int lado, int rgb) throws IOException {
        Files.createDirectories(arquivo.getParent());
        BufferedImage im = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < lado; x++) for (int y = 0; y < lado; y++) im.setRGB(x, y, 0xFF000000 | rgb);
        ImageIO.write(im, "png", arquivo.toFile());
    }

    private static Path assetsComPele(Path raiz) throws IOException {
        Files.createDirectories(raiz.resolve("config"));
        Files.writeString(raiz.resolve("config/ui_peles.yaml"), """
                peles:
                  ferrugem:
                    pecas:
                      ui.botao: {split: [4, 4, 4, 4], pad: [6, 6, 3, 3]}
                      ui.medalhao: {}
                      ui.sumida: {split: [2, 2, 2, 2], pad: [1, 1, 1, 1]}
                    cores: {tinta: "E8DCC4", tinta_papel: "241C18", desativado: "807462"}
                """);
        png(raiz.resolve("ui/peles/ferrugem/botao.png"), 16, 0x303030);
        png(raiz.resolve("ui/peles/ferrugem/medalhao.png"), 12, 0x505050);
        return raiz;
    }

    @Test
    void peleAusenteNaoLancaEFicaNoTemaDeHoje(@TempDir Path raiz) {
        Tema tema = new Tema(raiz, null, font);
        Color antes = tema.tinta.fontColor.cpy();
        assertDoesNotThrow(() -> tema.pele("inexistente"));
        assertNull(tema.pele());
        assertEquals(antes, tema.tinta.fontColor);
        assertDoesNotThrow(() -> tema.pele(null));
        tema.dispose();
    }

    @Test
    void trocaMantemOMesmoDrawableECoresMudamNoLugar(@TempDir Path raiz) throws IOException {
        Tema tema = new Tema(assetsComPele(raiz), null, font);
        Drawable botao = tema.peca("ui.botao");
        Drawable sumida = tema.peca("ui.sumida"); // declarada, sem PNG: cai na de hoje
        Color tinta = tema.tinta.fontColor;
        Color papel = tema.tintaPapel.fontColor;
        float larguraAntes = botao.getMinWidth();

        tema.pele("ferrugem");

        assertEquals("ferrugem", tema.pele());
        assertSame(botao, tema.peca("ui.botao"));
        assertSame(botao, tema.botao.up);
        assertSame(tinta, tema.tinta.fontColor, "o Color do estilo é o mesmo objeto");
        assertEquals(Color.valueOf("E8DCC4"), tema.tinta.fontColor);
        assertEquals(Color.valueOf("241C18"), tema.tintaPapel.fontColor);
        assertSame(papel, tema.tintaPapel.fontColor);
        assertEquals(Color.valueOf("807462"), tema.botao.disabledFontColor);
        assertNotEquals(larguraAntes, botao.getMinWidth(), "o desenho de dentro trocou (9-patch de 4+4 em vez do placeholder)");
        assertEquals(8f, botao.getLeftWidth(), "U4 (D-196): numa pele, o botão é a folha de couro, com o recuo dela");
        assertNotNull(tema.peca("ui.medalhao"), "peça nova da pele");
        assertSame(sumida, tema.peca("ui.sumida"));

        tema.pele(null); // de volta ao tema de hoje
        assertSame(botao, tema.peca("ui.botao"));
        assertEquals(Color.valueOf("241C18"), tema.tinta.fontColor);
        tema.dispose();
    }

    @Test
    void estilosDePapelTemPadraoIgualAoDeHoje(@TempDir Path vazio) {
        Tema tema = new Tema(vazio, null, font);
        assertEquals(tema.tinta.fontColor, tema.tintaPapel.fontColor);
        assertEquals(tema.tintaSuave.fontColor, tema.tintaPapelSuave.fontColor);
        assertEquals(tema.titulo.fontColor, tema.tituloPapel.fontColor);
        tema.dispose();
    }
}
