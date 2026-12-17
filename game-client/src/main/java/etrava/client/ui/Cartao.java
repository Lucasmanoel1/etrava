package etrava.client.ui;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import java.util.function.BooleanSupplier;

/**
 * Um cartão clicável sobre a {@link Folha#cartao} (U2): origem no novo jogo, save na lista. O fio acende em
 * brasa com o mouse em cima, com o foco de teclado ou quando {@code marcado} vale (a origem escolhida). Mostra
 * o próprio foco ({@link Foco.Proprio}).
 */
public final class Cartao extends Table implements Foco.Proprio {
    private final Foco foco;
    private final ClickListener clique;
    private BooleanSupplier marcado = () -> false;

    Cartao(Tema tema, Foco foco, Runnable acao) {
        this.foco = foco;
        Folha fundo = Folha.cartao(tema, this::aceso);
        setBackground(fundo);
        setTouchable(Touchable.enabled);
        clique = new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (acao != null) acao.run();
            }
        };
        addListener(clique);
        if (foco != null) foco.adicionar(this, acao);
    }

    public Cartao marcado(BooleanSupplier s) {
        marcado = s;
        return this;
    }

    /** Mouse em cima, foco de teclado ou marcado. */
    public boolean aceso() {
        return clique.isOver() || (foco != null && foco.focado() == this) || marcado.getAsBoolean();
    }

    /** Só o mouse ou o teclado (sem o marcado). */
    public boolean sobre() {
        return clique.isOver() || (foco != null && foco.focado() == this);
    }
}
