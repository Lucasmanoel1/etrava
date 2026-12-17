package etrava.client.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

/**
 * A linguagem ornada do U5 (D-197), tirada da imagem de referência do diretor: bronze envelhecido em linha dupla,
 * cantos com losango, losangos no meio das bordas e nas pontas das placas. As peças são PNG gerados por
 * {@code tools/art/ui_ornado.py} em {@code assets/ui/ornado/}; o couro por baixo continua a {@link Folha}.
 * Sem as peças, cada fábrica devolve null e o tema segue com a folha do U4.
 */
final class Ornado extends BaseDrawable {
    private final Drawable fundo;
    private final NinePatch borda;
    private final Texture losangoBorda, losangoPonta;

    private Ornado(Tema tema, Drawable fundo, NinePatch borda, Texture losangoBorda, Texture losangoPonta,
            int esq, int dir, int cima, int baixo, float minL, float minA) {
        this.fundo = fundo;
        this.borda = borda;
        this.losangoBorda = losangoBorda;
        this.losangoPonta = losangoPonta;
        setLeftWidth(esq);
        setRightWidth(dir);
        setTopHeight(cima);
        setBottomHeight(baixo);
        setMinWidth(minL);
        setMinHeight(minA);
    }

    private static NinePatch nove(Tema tema, String nome, int corte) {
        Texture t = tema.ornado(nome);
        return t == null ? null : new NinePatch(t, corte, corte, corte, corte);
    }

    /** O painel grande: couro da folha, moldura de bronze com cantos e um losango no meio da borda de cima e de baixo. */
    static Drawable painel(Tema tema) {
        NinePatch b = nove(tema, "moldura", 16);
        if (b == null) return null;
        return new Ornado(tema, Folha.painel(tema), b, tema.ornado("losango_borda"), null, 14, 14, 11, 11, 40, 40);
    }

    /** A placa (nome de quem fala, título de painel, placas do HUD e dos avisos): fundo escuro, aro duplo, pontas de losango. */
    static Drawable placa(Tema tema, int esq, int dir, int cima, int baixo) {
        NinePatch b = nove(tema, "placa", 5);
        if (b == null) return null;
        return new Ornado(tema, null, b, null, tema.ornado("losango_ponta"), esq, dir, cima, baixo, 16, 14);
    }

    /** A moldura do retrato: aro grosso de bronze com quadrados de canto; o retrato cobre o miolo. */
    static Drawable retrato(Tema tema) {
        NinePatch b = nove(tema, "moldura_retrato", 12);
        if (b == null) return null;
        return new Ornado(tema, null, b, null, null, 5, 5, 5, 5, 26, 26);
    }

    /** Uma peça 9-patch simples da pasta ornada (tecla, caixinha de número, barra de opção). */
    static Drawable simples(Tema tema, String nome, int corte, int esq, int dir, int cima, int baixo) {
        NinePatch b = nove(tema, nome, corte);
        if (b == null) return null;
        return new Ornado(tema, null, b, null, null, esq, dir, cima, baixo, 2 * corte + 2, 2 * corte + 2);
    }

    @Override
    public void draw(Batch batch, float x, float y, float w, float h) {
        x = Math.round(x);
        y = Math.round(y);
        w = Math.round(w);
        h = Math.round(h);
        if (fundo != null) fundo.draw(batch, x + 2, y + 2, w - 4, h - 4);
        borda.setColor(batch.getColor());
        borda.draw(batch, x, y, w, h);
        if (losangoBorda != null && w > 80) {
            int lw = losangoBorda.getWidth(), lh = losangoBorda.getHeight();
            float lx = Math.round(x + (w - lw) / 2f);
            batch.draw(losangoBorda, lx, y + h - 2 - Math.round(lh / 2f), lw, lh);
            batch.draw(losangoBorda, lx, y + 2 - Math.round(lh / 2f) + 1, lw, lh);
        }
        if (losangoPonta != null) { // metade para fora, no meio da altura
            int lw = losangoPonta.getWidth(), lh = losangoPonta.getHeight();
            float ly = Math.round(y + (h - lh) / 2f);
            batch.draw(losangoPonta, x - lw / 2f - 1, ly, lw, lh);
            batch.draw(losangoPonta, x + w - lw / 2f + 1, ly, lw, lh);
        }
    }
}
