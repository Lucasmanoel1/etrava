package etrava.client.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;

/**
 * O nome forjado do menu ({@code ui.logo}, U2): a peça recortada pelo alfa, com um halo de brasa por trás
 * que respira devagar, como na maquete do U0. O halo são cópias tingidas e deslocadas de 1 a 3 px de arte
 * (nada de borrão de vetor). Sem a peça, não desenha nada e tem tamanho zero.
 */
final class Logotipo extends Actor {
    private static final int RAIO = 3, PASSOS = 16;
    private final Tema tema;
    private final TextureRegion regiao;
    private float tempo;

    Logotipo(Tema tema) {
        this.tema = tema;
        this.regiao = recortar(tema.regiao("ui.logo"));
        setTouchable(Touchable.disabled);
        if (regiao != null) setSize(regiao.getRegionWidth(), regiao.getRegionHeight());
    }

    boolean temArte() { return regiao != null; }

    @Override
    public void act(float delta) {
        super.act(delta);
        tempo += delta;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (regiao == null) return;
        Color antes = batch.getColor().cpy();
        Color b = tema.cor("brasa");
        float x = Math.round(getX()), y = Math.round(getY()), w = regiao.getRegionWidth(), h = regiao.getRegionHeight();
        float pulso = 0.85f + 0.15f * (float) Math.sin(tempo * 1.2f);
        for (int r = RAIO; r >= 1; r--) {
            float alfa = (0.045f / r) * pulso * parentAlpha;
            batch.setColor(b.r, b.g * 0.85f, b.b * 0.6f, alfa);
            for (int i = 0; i < PASSOS; i++) {
                double ang = Math.PI * 2 * i / PASSOS;
                batch.draw(regiao, x + Math.round(Math.cos(ang) * r), y - 2 + Math.round(Math.sin(ang) * r), w, h);
            }
        }
        batch.setColor(1f, 1f, 1f, parentAlpha); // a cor do batch na entrada é a do último ator: não herdar
        batch.draw(regiao, x, y, w, h);
        batch.setColor(antes);
    }

    /** A região reduzida ao retângulo dos pixels não transparentes (a peça vem com margem do render). */
    static TextureRegion recortar(TextureRegion r) {
        if (r == null) return null;
        TextureData td = r.getTexture().getTextureData();
        try {
            if (!td.isPrepared()) td.prepare();
            Pixmap p = td.consumePixmap();
            int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = -1, y1 = -1;
            for (int y = 0; y < r.getRegionHeight(); y++)
                for (int x = 0; x < r.getRegionWidth(); x++) {
                    if ((p.getPixel(r.getRegionX() + x, r.getRegionY() + y) & 0xFF) == 0) continue;
                    x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
                }
            if (td.disposePixmap()) p.dispose();
            if (x1 < 0) return r;
            return new TextureRegion(r, x0, y0, x1 - x0 + 1, y1 - y0 + 1);
        } catch (RuntimeException e) {
            return r; // sem acesso aos pixels: a peça inteira, com a margem
        }
    }
}
