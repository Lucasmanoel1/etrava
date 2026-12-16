package etrava.client.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;

/**
 * A divisória ornada ({@code ui.divisoria_ornada}) em qualquer largura (U1b): o losango do meio fica no
 * tamanho natural e as duas metades do fio esticam para os lados. Lê a peça a cada desenho, então
 * acompanha a troca de pele. Sem a imagem (placeholder 9-patch), desenha a peça esticada.
 */
final class DivisoriaOrnada extends BaseDrawable {
    /** Meia largura do ornamento central, que não estica (px de arte). */
    private static final int MEIO = 10, PONTA = 6;
    private final Tema tema;

    DivisoriaOrnada(Tema tema) {
        this.tema = tema;
        TextureRegion r = tema.regiao("ui.divisoria_ornada");
        setMinHeight(r == null ? 3 : r.getRegionHeight());
        setMinWidth(r == null ? 0 : 2 * (MEIO + PONTA) + 2);
    }

    @Override
    public void draw(Batch batch, float x, float y, float w, float h) {
        TextureRegion r = tema.regiao("ui.divisoria_ornada");
        if (r == null) {
            tema.peca("ui.divisoria_ornada").draw(batch, x, y, w, h);
            return;
        }
        int rw = r.getRegionWidth(), rh = r.getRegionHeight(), c = rw / 2;
        float cx = Math.round(x + w / 2f), yy = Math.round(y + (h - rh) / 2f);
        TextureRegion t = new TextureRegion(r);
        // pontas (rebite) no tamanho natural
        t.setRegion(r.getRegionX(), r.getRegionY(), PONTA, rh);
        batch.draw(t, x, yy, PONTA, rh);
        t.setRegion(r.getRegionX() + rw - PONTA, r.getRegionY(), PONTA, rh);
        batch.draw(t, x + w - PONTA, yy, PONTA, rh);
        // fio esticado de cada lado
        float esq = cx - MEIO - (x + PONTA), dir = x + w - PONTA - (cx + MEIO);
        t.setRegion(r.getRegionX() + PONTA, r.getRegionY(), c - MEIO - PONTA, rh);
        if (esq > 0) batch.draw(t, x + PONTA, yy, esq, rh);
        t.setRegion(r.getRegionX() + c + MEIO, r.getRegionY(), c - MEIO - PONTA, rh);
        if (dir > 0) batch.draw(t, cx + MEIO, yy, dir, rh);
        // ornamento central
        t.setRegion(r.getRegionX() + c - MEIO, r.getRegionY(), 2 * MEIO, rh);
        batch.draw(t, cx - MEIO, yy, 2 * MEIO, rh);
    }
}
