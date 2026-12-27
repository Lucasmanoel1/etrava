package etrava.client.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.ui.Tooltip;
import com.badlogic.gdx.scenes.scene2d.ui.TooltipManager;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import java.util.Locale;

/**
 * Utilitários para montar telas sobre o {@link Tema} (V7, SPEC-visual §8): painel, botão, rolagem,
 * dica, divisória, ícone, moldura, larguras por proporção, cursor e navegação por teclado.
 * Uma instância por tema (o {@code GameUi} cria a sua); {@link #esconder} e {@link #mostrar} são estáticos.
 * Medidas em unidades do Stage (já na escala {@link Escala}); nenhuma largura fixa em pixels.
 */
public final class Ui {
    /** Os cursores do tema (SPEC-visual §8.3). */
    public enum Tipo {
        APONTAR, FALAR, ENTRAR, PEGAR, ATACAR, ESPERAR, CAMINHO_NE, CAMINHO_SE, CAMINHO_SO, CAMINHO_NO;

        String nome() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Molduras pequenas do tema. */
    public enum Moldura {
        RETRATO("ui.moldura_retrato"), ICONE("ui.moldura_icone"), ICONE_SEL("ui.moldura_icone_sel"), ENCAIXE("ui.encaixe");

        final String id;

        Moldura(String id) { this.id = id; }
    }

    private final Tema tema;
    private int k = 1;
    private Tipo cursorAtual;

    public Ui(Tema tema) {
        this.tema = tema;
        TooltipManager dicas = TooltipManager.getInstance();
        dicas.initialTime = 0.25f; // atraso curto
        dicas.subsequentTime = 0.05f;
        dicas.resetTime = 0.4f;
        dicas.animations = false;
        dicas.maxWidth = 22 * tema.fonte.getLineHeight();
    }

    public Tema tema() { return tema; }

    /** A escala da interface mudou ({@link Escala#k}): os cursores são refeitos nela. */
    public void escala(int k) {
        if (k == this.k && cursorAtual != null) return;
        this.k = k;
        cursor(cursorAtual == null ? Tipo.APONTAR : cursorAtual, true);
    }

    // ---------------------------------------------------------------- foco e visibilidade

    /**
     * Esconde um painel: {@code setVisible(false)} <b>e</b> tira dele o foco de teclado e de rolagem do
     * Stage (SPEC-visual §8.1). É o único jeito de esconder painel: uma lista invisível com foco engolia
     * a roda do mouse. Pode ser chamado a cada quadro.
     */
    public static void esconder(Actor ator) {
        boolean estava = ator.isVisible();
        ator.setVisible(false);
        Stage stage = ator.getStage();
        if (stage != null) stage.unfocus(ator);
        if (estava) TooltipManager.getInstance().hideAll(); // dica de um painel que sumiu não fica pendurada
    }

    /** Mostra ou esconde (com {@link #esconder}) conforme {@code visivel}. */
    public static void mostrar(Actor ator, boolean visivel) {
        if (visivel) ator.setVisible(true);
        else esconder(ator);
    }

    /** Um {@link Foco} novo, com o contorno do tema, para pôr como último filho do painel. */
    public Foco foco() {
        return new Foco(tema.peca("ui.foco"));
    }

    // ---------------------------------------------------------------- peças

    /**
     * Painel principal: moldura de metal com miolo de couro e, com título, o nome numa placa sobre a
     * borda de cima ({@link PainelTitulado}, U1b). O chamador continua acrescentando linhas à tabela.
     */
    public Table painel(String titulo) {
        Table t = titulo != null ? new PainelTitulado(tema, titulo) : new Table();
        t.setBackground(painelComTrama());
        int[] p = tema.pad("ui.painel_madeira");
        float cima = p[2];
        if (t instanceof PainelTitulado pt) cima = Math.max(cima, pt.alturaDaPlaca() + 6);
        t.pad(cima, p[0], p[3], p[1]);
        t.top().left();
        return t;
    }

    /** Divisória de metal com o losango no meio (U1b): estica as pontas e mantém o centro. */
    public Image divisoriaOrnada() {
        Image i = new Image(new DivisoriaOrnada(tema));
        return i;
    }

    /**
     * O rodapé de teclas (U1b): lê uma dica no formato de hoje ("Setas andam · Enter escolhe · I fecha") e
     * põe cada tecla conhecida numa plaquinha ({@code ui.tecla_larga}) com o texto ao lado; trecho sem tecla
     * vira texto suave. Alinhado à direita por quem o põe na tabela.
     */
    public Table teclas(String dica) {
        return teclas(dica, false);
    }

    /** Como {@link #teclas(String)}; {@code papel} usa a tinta escura (caderno, carta). */
    public Table teclas(String dica, boolean papel) {
        Table barra = new Table();
        boolean primeiro = true;
        for (String trecho : dica.split(" · ")) {
            String[] tk = Teclas.separar(trecho.trim());
            Table item = new Table();
            if (tk[0] != null) item.add(tecla(tk[0])).padRight(3);
            if (!tk[1].isEmpty()) item.add(new Label(tk[1], papel ? tema.tintaPapelSuave : tema.tintaSuave));
            barra.add(item).padLeft(primeiro ? 0 : 12);
            primeiro = false;
        }
        return barra;
    }

    /** Uma plaquinha de tecla ({@code ui.tecla_larga}) com o nome dentro, em letra menor que o texto. */
    public Table tecla(String nome) {
        Table placa = new Table();
        placa.setBackground(tema.peca("ui.tecla_larga"));
        int[] p = tema.pad("ui.tecla_larga");
        if (nome.equals("Setas") && tema.pele() != null) { // U5: as setas desenhadas, no lugar da palavra
            int[] ps = tema.pad("ui.tecla_larga");
            placa.pad(ps[2] + 1, ps[0], ps[3] + 1, ps[1]);
            placa.add(new Image(tema.peca("ui.setas")));
            return placa;
        }
        Label l = new Label(nome, tema.tintaClara);
        l.setFontScale(l.getStyle().font.getScaleX() * 0.8f); // absoluto no libGDX: a fonte já entra a 1/k
        placa.pad(p[2], p[0], p[3], p[1]);
        placa.add(l);
        return placa;
    }

    /**
     * Item de lista sem caixa (U1b): texto que acende e ganha o losango de brasa ao lado quando o mouse
     * passa ou o teclado ({@code foco}) chega nele; o {@link Foco} não desenha contorno nele.
     */
    public ItemDeLista itemDeLista(String texto, Foco foco, Runnable acao) {
        ItemDeLista item = new ItemDeLista(tema, texto, foco, acao);
        if (foco != null) foco.adicionar(item, acao);
        return item;
    }

    /** Como {@link #itemDeLista(String, Foco, Runnable)}, com os estilos apagado e aceso (U2: menu em versalete). */
    public ItemDeLista itemDeLista(String texto, Foco foco, Runnable acao, Label.LabelStyle normal, Label.LabelStyle aceso) {
        ItemDeLista item = new ItemDeLista(tema, texto, foco, acao, normal, aceso);
        if (foco != null) foco.adicionar(item, acao);
        return item;
    }

    /**
     * A folha do U2 (D-195): couro escuro com fio de brasa apagada, sem moldura de ferro. Com título, o nome
     * em versalete centrado sobre a divisória ornada; o chamador continua acrescentando linhas.
     */
    public Table folha(String titulo) {
        Table t = new Table();
        t.setBackground(tema.pele() != null ? tema.peca("ui.painel_madeira") : Folha.painel(tema)); // U5: a moldura ornada
        t.pad(10, 14, 10, 14);
        t.top().left();
        if (titulo != null) {
            t.add(new Label(titulo, tema.titulo)).center().padBottom(1).row();
            t.add(divisoriaOrnada()).growX().padBottom(6).row();
        }
        return t;
    }

    /** Um cartão clicável (U2) que entra no {@code foco}; o fio acende no mouse, no foco e quando marcado. */
    public Cartao cartao(Foco foco, Runnable acao) {
        return new Cartao(tema, foco, acao);
    }

    /** Um campo de cartão sem ação (fundo do campo de texto, por exemplo); o fio acende quando {@code aceso}. */
    public Drawable fundoDeCampo(java.util.function.BooleanSupplier aceso) {
        return Folha.cartao(tema, aceso);
    }

    private Drawable painelTrama;

    /**
     * O fundo do painel: a moldura de madeira e, por baixo do conteúdo e dentro dela, a trama do pergaminho
     * ({@code ui.papel_trama}) ladrilhada sem esticar, para o miolo não ser uma cor chapada.
     */
    private Drawable painelComTrama() {
        if (painelTrama != null) return painelTrama;
        Drawable moldura = tema.peca("ui.painel_madeira");
        Drawable trama = tema.peca("ui.papel_trama");
        if (!(trama instanceof TextureRegionDrawable regiao) || regiao.getRegion().getTexture() == null) return painelTrama = moldura;
        Texture textura = regiao.getRegion().getTexture();
        textura.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        float larg = regiao.getRegion().getRegionWidth(), alt = regiao.getRegion().getRegionHeight();
        BaseDrawable d = new BaseDrawable() {
            @Override
            public void draw(Batch batch, float x, float y, float w, float h) {
                moldura.draw(batch, x, y, w, h);
                if (tema.pele() != null) return; // pele escura: o miolo é o fundo da própria moldura, sem trama de papel
                // por dentro da madeira e da sombra que ela joga no papel (13 px em cima e à esquerda, 12 embaixo e à direita)
                float ix = x + 13, iy = y + 12, iw = w - 25, ih = h - 25;
                if (iw > 0 && ih > 0) batch.draw(textura, ix, iy, iw, ih, 0f, ih / alt, iw / larg, 0f);
            }
        };
        d.setMinWidth(moldura.getMinWidth());
        d.setMinHeight(moldura.getMinHeight());
        return painelTrama = d;
    }

    /** Tabela com o fundo e o recuo de uma peça do tema (pergaminho, couro, bilhete, balão…). */
    public Table fundo(String idPeca) {
        Table t = new Table();
        t.setBackground(tema.peca(idPeca));
        int[] p = tema.pad(idPeca);
        t.pad(p[2], p[0], p[3], p[1]);
        return t;
    }

    public TextButton botao(String texto, Runnable acao) {
        TextButton b = new TextButton(texto, tema.botao);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (acao != null) acao.run();
            }
        });
        return b;
    }

    public Label texto(String texto) { return new Label(texto, tema.tinta); }

    /** Texto de quebra automática; a largura vem da célula da tabela. */
    public Label paragrafo(String texto) {
        Label l = new Label(texto, tema.tinta);
        l.setWrap(true);
        return l;
    }

    /** Lista rolável padrão (SPEC-visual §8.1): barra visível quando não cabe, roda sob o cursor, sem foco grudado. */
    public ScrollPane rolagem(Actor conteudo) {
        return Scrolls.of(conteudo, tema.rolagem);
    }

    /** Dica flutuante (tooltip) do tema sobre o ator, com atraso curto; o libGDX a mantém dentro da tela. */
    public Tooltip<Label> dica(Actor ator, String texto) {
        TextTooltip dica = new TextTooltip(texto, TooltipManager.getInstance(), tema.dica);
        dica.setInstant(false);
        ator.addListener(dica);
        return dica;
    }

    public Image divisoria() {
        return new Image(tema.peca("ui.divisoria"));
    }

    public Image divisoriaVertical() {
        return new Image(tema.peca("ui.divisoria_v"));
    }

    /** Imagem de uma peça simples do tema ({@code ui.sol}, {@code ui.lua}, {@code ui.bolsa}…), no tamanho natural. */
    public Image icone(String id) {
        return new Image(tema.peca(id));
    }

    /** O conteúdo (retrato, ícone…) dentro de uma moldura do tema. */
    public Table moldura(Actor conteudo, Moldura tipo) {
        Table t = fundo(tipo.id);
        t.add(conteudo);
        return t;
    }

    // ---------------------------------------------------------------- medidas

    /**
     * Largura de um painel: a {@code fracao} da largura virtual do Stage, no máximo {@code maxLinhas}
     * alturas de linha da fonte (nada de pixels fixos: acompanha o tamanho do texto).
     */
    public float largura(Stage stage, float fracao, float maxLinhas) {
        return Math.min(stage.getWidth() * fracao, maxLinhas * tema.fonte.getLineHeight());
    }

    /** Altura de um painel: a {@code fracao} da altura virtual, no máximo {@code maxLinhas} alturas de linha. */
    public float altura(Stage stage, float fracao, float maxLinhas) {
        return Math.min(stage.getHeight() * fracao, maxLinhas * tema.fonte.getLineHeight());
    }

    // ---------------------------------------------------------------- cursor

    /** Troca o cursor do sistema pelo do tema (ampliado por k); sem a imagem, volta ao cursor padrão do sistema. */
    public void cursor(Tipo tipo) {
        cursor(tipo, false);
    }

    private void cursor(Tipo tipo, boolean refazer) {
        if (tipo == cursorAtual && !refazer) return;
        cursorAtual = tipo;
        if (Gdx.graphics == null) return;
        Cursor c = tema.cursor(tipo.nome(), k);
        if (c != null) Gdx.graphics.setCursor(c);
        else Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
    }

    public Tipo cursorAtual() { return cursorAtual; }
}
