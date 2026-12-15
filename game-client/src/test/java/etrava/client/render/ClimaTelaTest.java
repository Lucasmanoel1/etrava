package etrava.client.render;

import static org.junit.jupiter.api.Assertions.*;

import etrava.client.ui.Texts;
import etrava.sim.content.ContentDb;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** F8-02: a linha da data no HUD com o tempo do dia, e a virada do dia sem estalo. */
class ClimaTelaTest {
    private static final Path CONTENT = Path.of(System.getProperty("etrava.content"));

    @Test
    void linhaDoHudTrazOTempoDoDia() {
        ContentDb c = ContentDb.load(CONTENT);
        Texts t = new Texts(CONTENT);
        String linha = ClimaTela.linhaDoHud(c, t, "fornal_fundo", 5L, 12, 14, 30, "chuva_fina", "14:30");
        assertTrue(linha.contains("chuva fina"), linha);
        assertTrue(linha.endsWith("14:30"), linha);
        assertTrue(linha.startsWith("dia "), linha);
    }

    @Test
    void semCalendarioFicaOPadrao() {
        ContentDb c = ContentDb.load(CONTENT);
        assertEquals("14:30", ClimaTela.linhaDoHud(c, new Texts(CONTENT), "area_que_nao_existe", 5L, 3, 14, 30, null, "14:30"));
    }

    @Test
    void viradaDoDiaTemMeiaHoraDeTransicao() {
        ClimaTela x = new ClimaTela();
        x.definir("chuva", "sol", 0);
        assertEquals(0f, x.chuva, 1e-4);
        x.definir("chuva", "sol", 15);
        assertTrue(x.chuva > 0.4f && x.chuva < 0.6f, "meio da virada: " + x.chuva);
        x.definir("chuva", "nublado", 30);
        assertEquals(1f, x.chuva, 1e-4);
        assertEquals(0f, x.nublado, 1e-4);
    }
}
