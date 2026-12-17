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
    private static final Color BRONZE = new Color(0.70f, 0.52f, 0.28f, 1f), OURO = new Color(0.91f, 0.77f, 0.48f, 1f);
    private static final float[] VINHETA = {0.30f, 0.20f, 0.12f, 0.06f};
    private static final float[] VINHETA_PEQ = {0.22f, 0.10f};
    private final Tema tema;
    private final float luz, opacidade, fio;
    private final java.util.function.BooleanSupplier aceso;
    private final boolean preencher;

    private Folha(Tema tema, float luz, float opacidade, float fio, java.util.function.BooleanSupplier aceso, boolean preencher,
            int esq, int dir, int cima, int baixo) {
        this.tema = tema;
        this.luz = luz;
        this.opacidade = opacidade;
        this.fio = fio;
        this.aceso = aceso;
        this.preencher = preencher;
        setMinWidth(esq + dir + 2);
        setMinHeight(cima + baixo + 2);
        setLeftWidth(esq);
        setRightWidth(dir);
        setTopHeight(cima);
        setBottomHeight(baixo);
    }

    /** A folha grande de painel (novo jogo, opções, salvar, pausa; U4: mochila, comércio, conversa…). */
    static Folha painel(Tema tema) { return new Folha(tema, 0.40f, 0.95f, 0.42f, null, true, 14, 14, 10, 10); }

    /** Cartão ou campo por dentro da folha: mais escuro; o fio acende quando {@code aceso} valer. */
    static Folha cartao(Tema tema, java.util.function.BooleanSupplier aceso) {
        return new Folha(tema, 0.26f, 0.92f, 0.42f, aceso, true, 5, 5, 4, 4);
    }

    /** O poço por dentro de um painel (U4, no lugar de {@code ui.pergaminho_escuro}): fundo escuro, fio quase apagado. */
    static Folha poco(Tema tema) { return new Folha(tema, 0.20f, 0.90f, 0.22f, null, true, 5, 5, 5, 5); }

    /** Botão e aba (U4): {@code estado} 0 normal, 1 sobre ou marcada (fio aceso), 2 pressionado, 3 desativado. */
    static Folha botao(Tema tema, int estado, int esq, int dir, int cima, int baixo) {
        float luz = switch (estado) { case 1 -> 0.34f; case 2 -> 0.20f; case 3 -> 0.18f; default -> 0.28f; };
        float fio = estado == 3 ? 0.18f : 0.5f;
        return new Folha(tema, luz, 0.95f, fio, estado == 1 ? () -> true : null, true, esq, dir, cima, baixo);
    }

    /** Uma folha qualquer, com tamanho mínimo próprio (tecla, rolagem, barra). */
    static Folha de(Tema tema, float luz, float fio, boolean aceso, int esq, int dir, int cima, int baixo, int minL, int minA) {
        Folha f = new Folha(tema, luz, 0.95f, fio, aceso ? () -> true : null, true, esq, dir, cima, baixo);
        f.setMinWidth(Math.max(f.getMinWidth(), minL));
        f.setMinHeight(Math.max(f.getMinHeight(), minA));
        return f;
    }

    /** Encaixe de item (U4, no lugar de {@code ui.encaixe}): poço pequeno e escuro. */
    static Folha encaixe(Tema tema) { return new Folha(tema, 0.17f, 0.95f, 0.28f, null, true, 4, 4, 4, 4); }

    /** Moldura de ícone (U4): só o contorno; a escolhida com o fio aceso. */
    static Folha molduraIcone(Tema tema, boolean escolhida) {
        return new Folha(tema, 0.2f, 1f, 0.4f, escolhida ? () -> true : null, false, 4, 4, 4, 4);
    }

    /** Só o contorno (U4, no lugar de {@code ui.moldura_retrato}): o conteúdo, um retrato, cobre o miolo. */
    static Folha quadro(Tema tema) { return new Folha(tema, 0.2f, 1f, 0.5f, null, false, 3, 3, 3, 3); }

    @Override
    public void draw(Batch batch, float x, float y, float w, float h) {
        Texture px = tema.pixel();
        Color antes = batch.getColor().cpy();
        float a = antes.a;
        x = Math.round(x);
        y = Math.round(y);
        w = Math.round(w);
        h = Math.round(h);
        float ix = x + 1, iy = y + 1, iw = w - 2, ih = h - 2;
        if (preencher) {
            // contorno escuro de 1 px
            batch.setColor(0.02f, 0.015f, 0.015f, 0.85f * a);
            batch.draw(px, x, y, w, h);
            // couro (o miolo do painel da pele; ferrugem é couro, caldris é feltro)
            Texture couro = tema.ladrilho("painel_madeira_miolo");
            if (couro == null) couro = tema.ladrilho("couro_miolo");
            if (couro != null) {
                batch.setColor(luz, luz * 0.94f, luz * 0.9f, opacidade * a);
                batch.draw(couro, ix, iy, iw, ih, 0f, ih / couro.getHeight(), iw / couro.getWidth(), 0f);
            } else {
                batch.setColor(0.3f * luz, 0.22f * luz, 0.18f * luz, opacidade * a);
                batch.draw(px, ix, iy, iw, ih);
            }
            batch.setColor(antes);
            boolean grande = getLeftWidth() >= 10;
            tema.vinheta(batch, ix, iy, iw, ih, 2, grande ? VINHETA : VINHETA_PEQ);
        } else {
            batch.setColor(0.02f, 0.015f, 0.015f, 0.9f * a); // contorno escuro de fora e de dentro
            batch.draw(px, x, y, w, 1);
            batch.draw(px, x, y + h - 1, w, 1);
            batch.draw(px, x, y + 1, 1, h - 2);
            batch.draw(px, x + w - 1, y + 1, 1, h - 2);
            batch.draw(px, x + 2, y + 2, w - 4, 1);
            batch.draw(px, x + 2, y + h - 3, w - 4, 1);
            batch.draw(px, x + 2, y + 3, 1, h - 6);
            batch.draw(px, x + w - 3, y + 3, 1, h - 6);
        }
        // fio: brasa apagada; aceso, brasa viva
        boolean liga = aceso != null && aceso.getAsBoolean();
        // U5 (D-197): o fio é bronze, como na referência do diretor; aceso, ouro velho
        Color b = liga ? OURO : BRONZE;
        float f = liga ? 1f : 0.55f + fio, fa = liga ? 0.95f : 0.5f + fio * 0.4f;
        batch.setColor(Math.min(1f, b.r * f), Math.min(1f, b.g * f), Math.min(1f, b.b * f), fa * a);
        batch.draw(px, ix, iy, iw, 1);
        batch.draw(px, ix, iy + ih - 1, iw, 1);
        batch.draw(px, ix, iy + 1, 1, ih - 2);
        batch.draw(px, ix + iw - 1, iy + 1, 1, ih - 2);
        if (preencher) { // luz rasante do alto: um traço claro logo abaixo do fio de cima
            batch.setColor(0.93f, 0.90f, 0.82f, 0.07f * a);
            batch.draw(px, ix + 1, iy + ih - 2, iw - 2, 1);
        }
        batch.setColor(antes);
    }
}
