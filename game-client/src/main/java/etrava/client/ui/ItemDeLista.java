package etrava.client.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Scaling;

/**
 * Um item de lista sem caixa (U1b, como o menu das maquetes do U0): texto claro; no hover ou no foco de
 * teclado, o texto vira brasa e um losango de brasa aparece de cada lado. O {@link Foco} não desenha o
 * contorno nele ({@link Foco.Proprio}).
 */
public final class ItemDeLista extends Table implements Foco.Proprio {
    private final Tema tema;
    private final Foco foco;
    private final Label rotulo;
    private final Image esq, dir;
    private final ClickListener clique;
    private final Label.LabelStyle normal, acesa;

    ItemDeLista(Tema tema, String texto, Foco foco, Runnable acao) {
        this(tema, texto, foco, acao, tema.tinta, tema.brasa);
    }

    /** Com estilos próprios (U2: o menu em versalete maior). */
    ItemDeLista(Tema tema, String texto, Foco foco, Runnable acao, Label.LabelStyle normal, Label.LabelStyle acesa) {
        this.tema = tema;
        this.foco = foco;
        this.normal = normal;
        this.acesa = acesa;
        rotulo = new Label(texto, normal);
        esq = new Image(tema.peca("ui.losango"));
        dir = new Image(tema.peca("ui.losango"));
        esq.setScaling(Scaling.none);
        dir.setScaling(Scaling.none);
        add(esq).padRight(6);
        add(rotulo);
        add(dir).padLeft(6);
        setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        clique = new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (acao != null) acao.run();
            }
        };
        addListener(clique);
    }

    public Label rotulo() { return rotulo; }

    public boolean aceso() {
        return clique.isOver() || (foco != null && foco.focado() == this);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        boolean a = aceso();
        rotulo.setStyle(a ? acesa : normal);
        esq.getColor().a = a ? 1f : 0f;
        dir.getColor().a = a ? 1f : 0f;
        super.draw(batch, parentAlpha);
    }
}
