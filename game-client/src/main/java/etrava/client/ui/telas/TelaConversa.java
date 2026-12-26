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

        // texto: as duas falas anteriores apagadas, a atual, as opções (com três ou mais, as anteriores saem: a escolha tem de caber sem rolar, D-242)
        Table texto = new Table();
        texto.top().left();
        texto.defaults().left().growX();
        List<DialogueView.Line> historia = d.history();
        var jogo = d.jogo(); // D-226: a mesa de dados
        if (jogo != null && !jogo.mine().isEmpty()) texto.add(mesa(d, jogo)).padBottom(5).row();
        for (int i = jogo != null || d.choices().size() >= 3 ? historia.size() : Math.max(0, historia.size() - 3); i < historia.size() - 1; i++) {
            Label antiga = new Label(historia.get(i).speaker() + ": " + historia.get(i).text(), tema.tintaSuave);
            antiga.setWrap(true);
            texto.add(antiga).padBottom(3).row();
        }
        Label fala = new Label(d.text(), tema.tinta);
        fala.setWrap(true);
        texto.add(fala).padTop(2).padBottom(jogo != null && jogo.gesture() != null ? 2 : 8).row();
        if (jogo != null && jogo.gesture() != null) { // o que se vê na cara dele
            Label gesto = new Label(jogo.gesture(), tema.ferrugem);
            gesto.setWrap(true);
            texto.add(gesto).padBottom(6).row();
        }

        perguntas.clear();
        List<String> rotulos = new ArrayList<>();
        for (DialogueView.Choice o : d.choices()) rotulos.add((o.tag() != null ? "[" + o.tag() + "] " : "") + o.text());
        if (d.choices().isEmpty()) {
            rotulos.add(c.texts.get("dialogo.continuar"));
        } else if (jogo == null && !d.balcao() && !d.narrada()) {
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
        int apostas = 0;
        if (jogo != null) while (apostas < jogo.bids().size() && jogo.bids().get(apostas) != null) apostas++;
        if (apostas > 0) {
            Table fileira = new Table();
            fileira.left();
            for (int i = 0; i < apostas; i++) fileira.add(aposta(i, rotulos.get(i), jogo.bids().get(i), foco)).padRight(4);
            texto.add(fileira).left().padLeft(12).padBottom(3).row();
            Table resto = new Table(); // duvidar, trapacear e largar, lado a lado: a vez inteira cabe sem rolar
            resto.left();
            for (int i = apostas; i < rotulos.size(); i++) resto.add(aposta(i, rotulos.get(i), null, foco)).padRight(8);
            texto.add(resto).left().padLeft(12).row();
        }
        for (int i = apostas > 0 ? rotulos.size() : 0; i < rotulos.size(); i++) texto.add(opcao(i, rotulos.get(i), larguraNumero, foco)).padBottom(1).row();
        foco.restaurar(0); // U5: a primeira já vem escolhida, como na referência

        float altura = c.stage.getHeight();
        float maxTexto = Math.max(5 * tema.fonte.getLineHeight(), altura * (jogo != null ? 0.44f : 0.3f)); // a mesa cabe sem rolar
        ScrollPane rolagem = c.ui.rolagem(texto);

        // U1b: o painel de metal com o nome numa placa sobre a borda; o retrato sobrepõe a borda esquerda
        Table caixa = c.ui.painel(d.speakerName());
        var sinal = d.npcId() == null ? null : etrava.client.ui.Sinal.de(c.content, view, d.npcId()); // D-227: examinando, não há ninguém
        if (sinal != null) { // S3: o que se vê de quem está mal
            Table estado = new Table();
            Image icone = new Image(tema.peca(sinal.icone()));
            icone.setScaling(com.badlogic.gdx.utils.Scaling.none);
            estado.add(icone).size(16).padRight(5);
            estado.add(new Label(c.texts.get("aflicao." + sinal.tag()), tema.ferrugem));
            caixa.add(estado).left().padBottom(3).row();
        }
        caixa.add(rolagem).growX().maxHeight(maxTexto).minHeight(Math.min(maxTexto, 3 * tema.fonte.getLineHeight())).row();
        caixa.add(c.ui.teclas(c.texts.get(jogo != null ? "jogo.dica" : "dialogo.dica"))).right().padTop(4).row();

        float largura = c.ui.largura(c.stage, 0.96f, 52);
        Table corpo = new Table();
        if (d.portrait() == null) { // D-227: examinando uma coisa, não há rosto; o painel fica mais estreito e só com o texto
            largura *= 0.8f;
            corpo.add(caixa).growX();
        } else {
            Table moldura = retrato(d, altura, sinal);
            corpo.add(moldura).bottom().padRight(-SOBREPOE);
            corpo.add(caixa).growX().fillY().padTop(6); // U5: o painel tem a altura do retrato
            moldura.toFront(); // desenha por cima da borda do painel
        }
        raiz.add(corpo).width(largura);
        corpo.addActor(foco);
    }

    /** A mesa de Mentira (D-226): os seus dados, a aposta de pé no meio e os dados do outro, cobertos até alguém duvidar. */
    private Table mesa(DialogueView d, etrava.sim.api.GameView jogo) {
        Table m = new Table();
        m.setBackground(c.tema.peca("ui.mesa_jogo"));
        m.pad(4, 10, 5, 10);
        m.add(mao(c.texts.get("jogo.voce"), jogo.mine(), jogo, Align.left)).expandX().left();
        Table meio = new Table();
        if (jogo.bidCount() > 0) {
            meio.add(new Label(c.texts.get(jogo.bidMine() ? "jogo.sua_aposta" : "jogo.aposta_dele", jogo.stake()), c.tema.tintaSuave)).row();
            Table lance = new Table();
            lance.add(new Label(jogo.bidCount() + " ×", c.tema.titulo)).padRight(5);
            lance.add(dado(jogo.bidFace()));
            meio.add(lance);
        } else {
            meio.add(new Label(c.texts.get("jogo.sem_aposta", jogo.stake()), c.tema.tintaSuave));
        }
        m.add(meio).center();
        m.add(mao(d.npcId() == null ? d.speakerName() : c.content.npcs().get(d.npcId()).displayName(), jogo.theirs(), jogo, Align.right)).expandX().right();
        return m;
    }

    private Table mao(String nome, List<Integer> dados, etrava.sim.api.GameView jogo, int lado) {
        Table t = new Table();
        t.add(new Label(nome, c.tema.tintaSuave)).align(lado).padBottom(2).row();
        Table fila = new Table();
        boolean aberta = !jogo.theirs().contains(0);
        for (int f : dados) {
            Image i = dado(f);
            if (aberta && f != jogo.bidFace()) i.getColor().a = 0.45f; // copos para cima: sobra aceso o que conta
            fila.add(i).padRight(3);
        }
        t.add(fila).align(lado);
        return t;
    }

    private Image dado(int face) {
        Image i = new Image(c.tema.peca(face == 0 ? "ui.dado_coberto" : "ui.dado_" + face));
        i.setScaling(com.badlogic.gdx.utils.Scaling.none);
        return i;
    }

    /** Um botão da fileira: a tecla e, na aposta, a quantidade e a face; nas outras jogadas ({@code a} nulo), o texto. */
    private Table aposta(int indice, String rotulo, int[] a, Foco foco) {
        Label texto = new Label(a == null ? rotulo : a[0] + " ×", c.tema.tinta);
        Table barra = new Table();
        barra.pad(2, 4, 2, 5);
        Table numero = new Table();
        numero.setBackground(c.tema.peca("ui.caixa_numero"));
        Label n = new Label(String.valueOf(indice + 1), c.tema.tintaClara);
        n.setFontScale(n.getStyle().font.getScaleX() * 0.85f);
        n.setAlignment(Align.center);
        numero.add(n).center().width(n.getPrefHeight() - 5);
        barra.add(numero).padRight(4);
        barra.add(texto).padRight(3);
        if (a != null) barra.add(dado(a[1]));
        Table botao = new LinhaOpcao(c.tema, foco, foco.quantos(), texto, new Image(), barra);
        botao.add(barra);
        Runnable escolher = () -> aoEscolher.accept(indice);
        c.clicavel(botao, escolher);
        foco.adicionar(botao, escolher);
        return botao;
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
