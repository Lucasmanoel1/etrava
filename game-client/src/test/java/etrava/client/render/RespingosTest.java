package etrava.client.render;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Gotas no chão (D-220). */
class RespingosTest {
    private static final float[] TELA = {0, 0, 1920, 1080};

    private static int apos(Respingos r, float chuva, double s) {
        for (int i = 0; i < s * 60; i++) r.atualizar(1 / 60f, chuva, TELA);
        return r.vivas();
    }

    @Test
    void soComChuvaEDentroDoTeto() {
        Respingos r = new Respingos();
        assertEquals(0, apos(r, 0, 2));
        int fina = apos(new Respingos(), 0.35f, 2), cheia = apos(r, 1, 2);
        assertTrue(fina > 20 && cheia > fina && cheia <= Respingos.TETO, fina + " " + cheia);
        assertEquals(0, apos(r, 0, 2));       // parou de chover
    }
}
