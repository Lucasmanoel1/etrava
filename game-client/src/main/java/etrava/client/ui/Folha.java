package etrava.client.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;

/**
 * A folha de couro escuro das telas do U2 (D-195, "menos ferro"): o couro da pele em ladrilho, escurecido e
 * quase opaco, com vinheta em degraus por dentro, contorno escuro e um fio fino de brasa apagada. Sem moldura
 * de metal nem rebite. O {@link #cartao} é a versão menor, para cartões e campos: o fio acende em brasa quando
 * o cartão está aceso ou escolhido. Tudo em pixels de arte; lê a pele a cada desenho.
 */
final class Folha extends BaseDrawable {
    private static final float[] VINHETA = {0.30f, 0.20f, 0.12f, 0.06f};
    private final Tema tema;
    private final float luz, opacidade;
    private final java.util.function.BooleanSupplier aceso;

    private Folha(Tema tema, float luz, float opacidade, java.util.function.BooleanSupplier aceso) {
        this.tema = tema;
        this.luz = luz;
        this.opacidade = opacidade;
        this.aceso = aceso;
        setMinWidth(8);
        setMinHeight(8);
        setLeftWidth(10);
        setRightWidth(10);
        setTopHeight(10);
        setBottomHeight(10);
    }

    /** A folha grande de painel (novo jogo, opções, salvar, pausa). */
    static Folha painel(Tema tema) { return new Folha(tema, 0.40f, 0.95f, null); }

    /** Cartão ou campo por dentro da folha: mais escuro; o fio acende quando {@code aceso} valer. */
    static Folha cartao(Tema tema, java.util.function.BooleanSupplier aceso) {
        Folha f = new Folha(tema, 0.26f, 0.92f, aceso);
        f.setLeftWidth(5);
        f.setRightWidth(5);
        f.setTopHeight(4);
        f.setBottomHeight(4);
        return f;
    }

    @Override
    public void draw(Batch batch, float x, float y, float w, float h) {
        Texture px = tema.pixel();
        Color antes = batch.getColor().cpy();
        float a = antes.a;
        x = Math.round(x);
        y = Math.round(y);
        w = Math.round(w);
        h = Math.round(h);
        // contorno escuro de 1 px
        batch.setColor(0.02f, 0.015f, 0.015f, 0.85f * a);
        batch.draw(px, x, y, w, h);
        // couro
        Texture couro = tema.ladrilho("couro_miolo");
        float ix = x + 1, iy = y + 1, iw = w - 2, ih = h - 2;
        if (couro != null) {
            batch.setColor(luz, luz * 0.94f, luz * 0.9f, opacidade * a);
            batch.draw(couro, ix, iy, iw, ih, 0f, ih / couro.getHeight(), iw / couro.getWidth(), 0f);
        } else {
            batch.setColor(0.12f * luz / 0.4f, 0.09f * luz / 0.4f, 0.07f * luz / 0.4f, opacidade * a);
            batch.draw(px, ix, iy, iw, ih);
        }
        batch.setColor(antes);
        tema.vinheta(batch, ix, iy, iw, ih, 2, VINHETA);
        // fio: brasa apagada; aceso, brasa viva
        boolean liga = aceso != null && aceso.getAsBoolean();
        Color b = tema.cor("brasa");
        float f = liga ? 1f : 0.42f, fa = liga ? 0.95f : 0.55f;
        batch.setColor(b.r * f, b.g * f, b.b * f, fa * a);
        batch.draw(px, ix, iy, iw, 1);
        batch.draw(px, ix, iy + ih - 1, iw, 1);
        batch.draw(px, ix, iy + 1, 1, ih - 2);
        batch.draw(px, ix + iw - 1, iy + 1, 1, ih - 2);
        // luz rasante do alto: um traço claro logo abaixo do fio de cima
        batch.setColor(0.93f, 0.90f, 0.82f, 0.07f * a);
        batch.draw(px, ix + 1, iy + ih - 2, iw - 2, 1);
        batch.setColor(antes);
    }
}
