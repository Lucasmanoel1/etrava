package etrava.client.ui.telas;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import etrava.client.ui.Foco;
import etrava.client.ui.Ui;
import etrava.sim.api.DialogueView;
import etrava.sim.api.WorldView;
import etrava.sim.content.FactDef;
import etrava.sim.world.KnowledgeEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * A conversa (PRD 10.2), no tema do V7: caixa de pergaminho no pé da tela com o retrato emoldurado ao lado,
 * o nome de quem fala, as últimas falas em tinta suave, a fala atual e as opções numeradas. As teclas 1 a 9
 * seguem no {@code EtravaGame}; as setas e o Enter andam e escolhem pelo {@link Foco}. Muitas opções rolam
 * (VT-08). A caixa fica abaixo do centro: o cenário continua à vista.
 */
public final class TelaConversa {
    /** Quantos fatos marcados viram opção de "perguntar sobre" numa conversa. */
    public static final int MAX_PERGUNTAS = 3;

    private final Contexto c;
    private final Table raiz = new Table();
    private final List<String> perguntas = new ArrayList<>();
    private IntConsumer aoEscolher = i -> { };
    private Object mostrada;
    private int linhas = -1;
    /** O contador do prazo da escolha na cena de grupo (F4-08); null fora dela. */
    private Label prazo;

    public TelaConversa(Contexto c) {
        this.c = c;
        raiz.setFillParent(true);
        raiz.bottom().pad(0, 0, 8, 0);
        Ui.esconder(raiz);
    }

    public Table raiz() { return raiz; }

    public void aoEscolher(IntConsumer handler) { this.aoEscolher = handler; }

    /** Fatos oferecidos como "perguntar sobre" na conversa aberta, na ordem das opções que vêm depois das da conversa. */
    public List<String> perguntas() { return perguntas; }

    /** A tela precisa ser remontada (a janela mudou de tamanho). */
    public void invalidar() {
        mostrada = null;
        linhas = -1;
    }

    /** Monta ou esconde conforme haja conversa; só remonta quando a conversa muda. */
    public void atualizar(WorldView view, DialogueView d) {
        if (d == null) {
            Ui.esconder(raiz);
            mostrada = null;
            linhas = -1;
            prazo = null;
        } else if (d.cena()) { // F4-08: cena de grupo: o balão está no mundo; a caixa só existe com escolha
            if (d.choices().isEmpty()) {
                Ui.esconder(raiz);
                mostrada = null;
                linhas = -1;
                prazo = null;
            } else if (d != mostrada || d.history().size() != linhas) {
                montarCena(d);
                mostrada = d;
                linhas = d.history().size();
            }
            if (prazo != null) prazo.setText(c.texts.get("cena.prazo", (int) Math.ceil(d.segundosRestantes())));
        } else if (d != mostrada || d.history().size() != linhas) {
            montar(view, d);
            mostrada = d;
            linhas = d.history().size();
        }
    }

    private void montar(WorldView view, DialogueView d) {
        raiz.clearChildren();
        raiz.setVisible(true);
        var tema = c.tema;
        Foco foco = c.ui.foco();

        // texto: as duas falas anteriores apagadas, a atual, as opções
        Table texto = new Table();
        texto.top().left();
        texto.defaults().left().growX();
        List<DialogueView.Line> historia = d.history();
        for (int i = Math.max(0, historia.size() - 3); i < historia.size() - 1; i++) {
            Label antiga = new Label(historia.get(i).speaker() + ": " + historia.get(i).text(), tema.tintaSuave);
            antiga.setWrap(true);
            texto.add(antiga).padBottom(3).row();
        }
        Label fala = new Label(d.text(), tema.tinta);
        fala.setWrap(true);
        texto.add(fala).padTop(2).padBottom(8).row();

        perguntas.clear();
        List<String> rotulos = new ArrayList<>();
        for (DialogueView.Choice o : d.choices()) rotulos.add((o.tag() != null ? "[" + o.tag() + "] " : "") + o.text());
        if (d.choices().isEmpty()) {
            rotulos.add(c.texts.get("dialogo.continuar"));
        } else {
            for (String factId : view.markedFacts()) {
                FactDef fato = c.content.facts().get(factId);
                if (fato == null || perguntas.size() >= MAX_PERGUNTAS) continue;
                String versao = view.knowledge().stream().filter(k -> k.fact().equals(factId)).findFirst()
                        .map(KnowledgeEntry::version).orElse(fato.defaultVersion());
                perguntas.add(factId);
                rotulos.add(c.texts.get("dialogo.perguntar", fato.text(versao)));
            }
        }
        float larguraNumero = new GlyphLayout(tema.fonte, rotulos.size() >= 10 ? "00" : "0").width;
        for (int i = 0; i < rotulos.size(); i++) texto.add(opcao(i, rotulos.get(i), larguraNumero, foco)).padBottom(1).row();
        foco.restaurar(0); // U5: a primeira já vem escolhida, como na referência

        float altura = c.stage.getHeight();
        float maxTexto = Math.max(5 * tema.fonte.getLineHeight(), altura * 0.3f);
        ScrollPane rolagem = c.ui.rolagem(texto);

        // U1b: o painel de metal com o nome numa placa sobre a borda; o retrato sobrepõe a borda esquerda
        Table caixa = c.ui.painel(d.speakerName());
        var sinal = etrava.client.ui.Sinal.de(c.content, view, d.npcId());
        if (sinal != null) { // S3: o que se vê de quem está mal
            Table estado = new Table();
            Image icone = new Image(tema.peca(sinal.icone()));
            icone.setScaling(com.badlogic.gdx.utils.Scaling.none);
            estado.add(icone).size(16).padRight(5);
            estado.add(new Label(c.texts.get("aflicao." + sinal.tag()), tema.ferrugem));
            caixa.add(estado).left().padBottom(3).row();
        }
        caixa.add(rolagem).growX().maxHeight(maxTexto).minHeight(Math.min(maxTexto, 3 * tema.fonte.getLineHeight())).row();
        caixa.add(c.ui.teclas(c.texts.get("dialogo.dica"))).right().padTop(4).row();

        float largura = c.ui.largura(c.stage, 0.96f, 52);
        Table corpo = new Table();
        Table moldura = retrato(d, altura, sinal);
        corpo.add(moldura).bottom().padRight(-SOBREPOE);
        corpo.add(caixa).growX().fillY().padTop(6); // U5: o painel tem a altura do retrato
        moldura.toFront(); // desenha por cima da borda do painel
        raiz.add(corpo).width(largura);
        corpo.addActor(foco);
    }

    /** A escolha numa cena de grupo: caixa estreita no pé da tela, sem retrato, com o prazo correndo. */
    private void montarCena(DialogueView d) {
        raiz.clearChildren();
        raiz.setVisible(true);
        var tema = c.tema;
        Foco foco = c.ui.foco();
        Table texto = new Table();
        texto.top().left();
        texto.defaults().left().growX();
        Label fala = new Label(d.text() == null ? "" : d.text(), tema.tintaSuave);
        fala.setWrap(true);
        texto.add(fala).padBottom(6).row();
        List<String> rotulos = new ArrayList<>();
        for (DialogueView.Choice o : d.choices()) rotulos.add((o.tag() != null ? "[" + o.tag() + "] " : "") + o.text());
        float larguraNumero = new GlyphLayout(tema.fonte, rotulos.size() >= 10 ? "00" : "0").width;
        for (int i = 0; i < rotulos.size(); i++) texto.add(opcao(i, rotulos.get(i), larguraNumero, foco)).padBottom(1).row();

        Table caixa = c.ui.painel(d.speakerName());
        prazo = new Label(c.texts.get("cena.prazo", (int) Math.ceil(d.segundosRestantes())), tema.ferrugem);
        if (d.segundosRestantes() > 0) caixa.add(prazo).right().row();
        else prazo = null;
        caixa.add(c.ui.rolagem(texto)).growX().maxHeight(Math.max(4 * tema.fonte.getLineHeight(), c.stage.getHeight() * 0.22f)).row();
        raiz.add(caixa).width(c.ui.largura(c.stage, 0.6f, 40));
        caixa.addActor(foco);
    }

    /** Quanto o retrato entra por cima da borda esquerda do painel (px de arte). */
    private static final int SOBREPOE = 4;

    /**
     * Uma opção (U5, D-197, pela referência do diretor): o número numa caixinha de bronze e o texto; a escolhida
     * (pelo teclado ou pelo mouse, que leva o foco junto) fica numa barra de contorno dourado com a seta ao lado.
     */
    private static final class LinhaOpcao extends Table implements Foco.Proprio {
        private final etrava.client.ui.Tema tema;
        private final Foco foco;
        private final Label texto;
        private final Image seta;
        private final Table barra;

        LinhaOpcao(etrava.client.ui.Tema tema, Foco foco, int indice, Label texto, Image seta, Table barra) {
            this.tema = tema;
            this.foco = foco;
            this.texto = texto;
            this.seta = seta;
            this.barra = barra;
            addListener(new com.badlogic.gdx.scenes.scene2d.InputListener() {
                @Override
                public void enter(com.badlogic.gdx.scenes.scene2d.InputEvent e, float x, float y, int p, com.badlogic.gdx.scenes.scene2d.Actor de) {
                    if (p == -1) foco.restaurar(indice);
                }
            });
        }

        @Override
        public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float parentAlpha) {
            boolean aceso = foco.focado() == this;
            texto.setStyle(aceso ? tema.tintaClara : tema.tinta);
            seta.getColor().a = aceso ? 1f : 0f;
            if (aceso) {
                validate();
                batch.setColor(1f, 1f, 1f, parentAlpha * getColor().a);
                tema.peca("ui.opcao_sel").draw(batch, getX() + barra.getX(), getY() + barra.getY(), barra.getWidth(), barra.getHeight());
            }
            super.draw(batch, parentAlpha);
        }
    }

    private Table opcao(int indice, String rotulo, float larguraNumero, Foco foco) {
        var tema = c.tema;
        Label texto = new Label(rotulo, tema.tinta);
        texto.setWrap(true);
        Image seta = new Image(tema.peca("ui.seta"));
        seta.setScaling(com.badlogic.gdx.utils.Scaling.none);
        Table numero = new Table();
        numero.setBackground(tema.peca("ui.caixa_numero"));
        Label n = new Label(String.valueOf(indice + 1), tema.tintaClara);
        n.setFontScale(n.getStyle().font.getScaleX() * 0.85f);
        n.setAlignment(Align.center);
        numero.add(n).center().width(Math.max(larguraNumero, n.getPrefHeight() - 3)); // caixinha quase quadrada
        Table barra = new Table();
        barra.left();
        barra.pad(2, 4, 2, 6);
        barra.add(numero).top().padRight(7);
        barra.add(texto).growX().top().padTop(1);
        int qual = foco.quantos();
        Table linha = new LinhaOpcao(tema, foco, qual, texto, seta, barra);
        linha.left();
        linha.add(seta).width(14).top().padTop(4).padRight(2);
        linha.add(barra).growX();
        Runnable escolher = () -> aoEscolher.accept(indice);
        c.clicavel(linha, escolher);
        foco.adicionar(linha, escolher);
        return linha;
    }

    /** O retrato na moldura do tema, ampliado por inteiro (a arte é pixel art) enquanto couber no pé da tela. */
    private Table retrato(DialogueView d, float alturaTela, etrava.client.ui.Sinal sinal) {
        Texture tex = c.assets.portrait(d.portrait());
        float maxAltura = alturaTela * 0.36f;
        int escala = Math.max(1, (int) Math.floor(maxAltura / tex.getHeight()));
        Image imagem = new Image(new TextureRegionDrawable(new TextureRegion(tex)));
        if (sinal != null) imagem.setColor(sinal.tom()[0], sinal.tom()[1], sinal.tom()[2], 1f);
        float w = tex.getWidth() * escala, h = tex.getHeight() * escala;
        if (h > maxAltura && escala == 1) { // retrato maior que o espaço: encolhe sem deformar
            w *= maxAltura / h;
            h = maxAltura;
        }
        Table moldura = c.ui.moldura(imagem, Ui.Moldura.RETRATO);
        moldura.getCells().first().size(w, h);
        return moldura;
    }
}
