package etrava.client.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * O véu atrás de painel aberto (U1b): escurece o mundo e fecha as bordas numa vinheta em degraus, para o
 * painel se destacar como nas maquetes do U0. Fica no fundo do Stage e só aparece quando algum dos painéis
 * vigiados está visível. Não recebe clique.
 */
public final class Veu extends Actor {
    private static final float FUNDO = 0.45f;
    private static final float[] BORDA = {0.30f, 0.22f, 0.15f, 0.09f, 0.04f};
    private final List<Actor> vigiados = new ArrayList<>();
    private final List<BooleanSupplier> condicoes = new ArrayList<>();
    private Texture pixel;

    public Veu() {
        setTouchable(Touchable.disabled);
    }

    /** Escurece quando {@code painel} (e todos os pais dele) estiver visível. */
    public Veu vigiar(Actor painel) {
        vigiados.add(painel);
        return this;
    }

    /** Escurece quando a condição valer (painéis que ficam visíveis o tempo todo e mudam por dentro). */
    public Veu vigiar(BooleanSupplier condicao) {
        condicoes.add(condicao);
        return this;
    }

    public boolean ativo() {
        for (Actor a : vigiados) if (visivel(a)) return true;
        for (BooleanSupplier c : condicoes) if (c.getAsBoolean()) return true;
        return false;
    }

    private static boolean visivel(Actor a) {
        for (Actor x = a; x != null; x = x.getParent()) if (!x.isVisible()) return false;
        return a.getStage() != null;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (getStage() == null || !ativo()) return;
        if (pixel == null) {
            Pixmap px = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            px.setColor(Color.WHITE);
            px.fill();
            pixel = new Texture(px);
            px.dispose();
        }
        float w = getStage().getWidth(), h = getStage().getHeight();
        Color antes = batch.getColor().cpy();
        batch.setColor(0.02f, 0.015f, 0.02f, FUNDO * parentAlpha);
        batch.draw(pixel, 0, 0, w, h);
        int d = Math.max(4, Math.round(Math.min(w, h) / 40f));
        for (int i = 0; i < BORDA.length; i++) {
            float in = i * d, rw = w - 2 * in, rh = h - 2 * in;
            batch.setColor(0.02f, 0.015f, 0.02f, BORDA[i] * parentAlpha);
            batch.draw(pixel, in, in, rw, d);
            batch.draw(pixel, in, h - in - d, rw, d);
            batch.draw(pixel, in, in + d, d, rh - 2 * d);
            batch.draw(pixel, w - in - d, in + d, d, rh - 2 * d);
        }
        batch.setColor(antes);
    }

    public void dispose() {
        if (pixel != null) pixel.dispose();
        pixel = null;
    }
}
