package etrava.client.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

/**
 * Painel com o título numa placa de metal sobre a borda de cima (U1b, D-193), como nas maquetes do U0:
 * a placa fica à esquerda, metade sobre a moldura, e o conteúdo começa abaixo dela. A placa não é uma
 * célula da tabela: quem refaz o painel com {@code clearChildren} a perde junto (e cria outro painel).
 */
public final class PainelTitulado extends Table {
    /** Quanto a placa sobe acima da borda de cima do painel e quanto ela entra da esquerda (px de arte). */
    static final int SOBE = 4, ENTRA = 24;

    private final Table placa;

    PainelTitulado(Tema tema, String titulo) {
        placa = new Table();
        // U4 (D-196): numa pele, a placa é uma etiqueta de couro com fio de brasa, não metal
        boolean couro = tema.pele() != null;
        placa.setBackground(couro ? Folha.botao(tema, 0, 6, 6, 3, 3) : tema.peca("ui.placa"));
        int[] p = couro ? new int[] {6, 6, 3, 3} : tema.pad("ui.placa");
        placa.pad(p[2], p[0] + 4, p[3], p[1] + 4);
        Label rotulo = new Label(titulo, tema.titulo);
        placa.add(rotulo);
        placa.pack();
        addActor(placa);
    }

    /** Altura que o conteúdo precisa deixar livre no alto do painel para não ficar sob a placa. */
    float alturaDaPlaca() {
        return placa.getPrefHeight() - SOBE;
    }

    public Label rotulo() {
        return (Label) placa.getChildren().first();
    }

    @Override
    public void layout() {
        super.layout();
        placa.pack();
        placa.setPosition(ENTRA, getHeight() - placa.getHeight() + SOBE);
    }
}
