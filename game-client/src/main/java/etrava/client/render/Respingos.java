package etrava.client.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.Random;

/**
 * As gotas batendo no chão (D-220): um ponto que abre num anel de pixels de arte e some. Desenhadas logo depois do chão,
 * então casa, objeto e gente ficam por cima. Reserva fixa, sem lixo por quadro.
 */
final class Respingos {
    static final int TETO = 420;
    private static final float DURA = 0.34f;
    /** Gotas por segundo num quadro de 1920 x 1080 pixels de mundo, com chuva cheia. */
    private static final float POR_SEGUNDO = 1000;
    private static final Color COR = Color.valueOf("D3DCE4");

    /** x, y em pixels de mundo e a idade; idade negativa = livre. */
    private final float[] x = new float[TETO], y = new float[TETO], idade = new float[TETO];
    private final Random rnd = new Random(5);
    private float falta;

    Respingos() {
        java.util.Arrays.fill(idade, -1);
    }

    int vivas() {
        int n = 0;
        for (float i : idade) if (i >= 0) n++;
        return n;
    }

    /** @param chuva 0..1; {@code b}: limites visíveis em pixels de mundo (x0, y0, x1, y1) */
    void atualizar(float dt, float chuva, float[] b) {
        dt = Math.min(dt, 0.1f);
        float area = Math.max(0, (b[2] - b[0]) * (b[3] - b[1])) / (1920f * 1080f);
        falta = Math.min(falta + POR_SEGUNDO * chuva * Math.min(1.5f, area) * dt, 40);
        for (int i = 0; i < TETO; i++) {
            if (idade[i] >= 0) {
                idade[i] += dt;
                if (idade[i] > DURA) idade[i] = -1;
            }
            if (idade[i] < 0 && falta >= 1) {
                falta--;
                idade[i] = 0;
                x[i] = IsoProjection.snap(b[0] + rnd.nextFloat() * (b[2] - b[0]));
                y[i] = IsoProjection.snap(b[1] + rnd.nextFloat() * (b[3] - b[1]));
            }
        }
    }

    /** {@code dentro}: o ponto (coordenadas do mapa) tem chão. */
    void desenhar(SpriteBatch batch, Texture branco, java.util.function.BiPredicate<Double, Double> dentro) {
        int px = IsoProjection.ART_SCALE;
        for (int i = 0; i < TETO; i++) {
            if (idade[i] < 0 || !dentro.test(IsoProjection.worldX(x[i], y[i]), IsoProjection.worldY(x[i], y[i]))) continue;
            float f = idade[i] / DURA;
            batch.setColor(COR.r, COR.g, COR.b, 0.85f * (1 - f * 0.75f));
            if (f < 0.3f) {
                batch.draw(branco, x[i], y[i], px, px * 2);
            } else {
                int r = f < 0.65f ? 2 : 3;             // anel achatado, como tudo visto de cima
                batch.draw(branco, x[i] - r * px, y[i], px, px);
                batch.draw(branco, x[i] + r * px, y[i], px, px);
                batch.draw(branco, x[i] - (r - 1) * px, y[i] + px, (2 * r - 1) * px, px);
                batch.draw(branco, x[i] - (r - 1) * px, y[i] - px, (2 * r - 1) * px, px);
            }
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }
}
