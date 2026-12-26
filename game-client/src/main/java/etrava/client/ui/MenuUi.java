package etrava.client.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import etrava.client.Settings;
import etrava.client.assets.Assets;
import etrava.client.ui.telas.TelaCreditos;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * Menus do jogo (PRD 10.2; U2): principal, novo jogo, carregar, salvar, opções e pausa. O menu principal
 * segue a maquete do U0 (logotipo forjado com brasa, lista em versalete sem caixas, faixa escura à esquerda);
 * as outras telas são {@link Ui#folha folhas} de couro escuro sem moldura de ferro (D-195). A origem se
 * escolhe em cartões com ilustração ({@code ilustracao.origem_<id>}). Tudo navega por teclado (setas, Tab,
 * Enter; Esc volta pelo jogo); deslizantes e escolhas mudam com esquerda e direita. Medidas em pixels de arte
 * da tela virtual ({@link Escala}); o que não cabe rola. Quem usa diz o que fazer em cada botão por
 * {@link Actions}.
 */
public final class MenuUi implements Disposable {
    /** Um save para listar: nome do arquivo, como aparece e a miniatura (pode faltar). */
    public record Slot(String name, String title, String detail, Texture thumb) {}

    /** Um cartão da escolha de origem (F1-05): o que mostrar e se dá para escolher. */
    public record Origem(String id, String nome, String descricao, String regiao, boolean disponivel) {}

    /** O que o jogo faz quando o jogador escolhe algo. */
    public interface Actions {
        void newGame(String name, double pace, String originId);

        /** Começa na origem padrão. */
        default void newGame(String name, double pace) { newGame(name, pace, null); }

        /** Atalho de quem só conhece Normal e Contemplativo (o piloto automático). */
        default void newGame(String name, boolean contemplative) {
            newGame(name, contemplative ? etrava.sim.api.Simulation.PACE_CONTEMPLATIVE : etrava.sim.api.Simulation.PACE_NORMAL);
        }
        void load(String slot);
        void save(String slot);
        void resume();
        void toMainMenu();
        void quit();
        void settingsChanged();
        List<Slot> slots(boolean forSaving);
        /** As origens para a tela de novo jogo, na ordem do conteúdo. */
        List<Origem> origens();
        /** Modo de depuração: origem indisponível pode ser escolhida. */
        boolean depuracao();
        boolean canSave();
    }

    /** Largura da ilustração de origem, em pixels de arte (a imagem é desenhada 1:1). */
    private static final int ILU_W = 256, ILU_H = 80;
    private static final Locale PT = Locale.forLanguageTag("pt-BR");

    private final Stage stage = new UiStage(new ScreenViewport());
    private final Texture white;
    private final BitmapFont font;
    private final Texts texts;
    private final Assets assets;
    /** A pasta de assets; os créditos ficam na pasta {@code content/} vizinha. */
    private final java.nio.file.Path creditsAssets;
    private final Settings settings;
    private final Actions actions;
    private final Tema tema;
    private final boolean donoDoTema;
    private final Ui ui;
    private final MenuFx fx = new MenuFx(7);
    private final Label.LabelStyle title, subtitulo, itemNormal, itemAceso, itemSuave;
    /** Versalete em branco, para pintar pela cor do ator (a cor do estilo multiplica a do ator). */
    private final Label.LabelStyle versalete;
    private final Table root = new Table();
    private boolean open, inGame, principal;
    private final Veu veu = new Veu();
    private Runnable back = () -> { };
    /** Refaz a tela aberta (a janela mudou de tamanho). */
    private Runnable rebuild;
    private float fixedStep;
    // o que o jogador já digitou no novo jogo, para sobreviver a um resize
    private String newName = "";
    /** Ritmo escolhido no novo jogo: 0 Normal, 1 Contemplativo, 2 Explorador (R1-10). */
    private int newRitmo;
    private String newOrigem;

    /**
     * @param overlayFont  texto claro sobre a ilustração do menu (com sombra)
     * @param titleFont    o nome do jogo, se faltar o logotipo
     * @param menuItemFont os itens do menu e da pausa ({@link Fonts#menuItem}); null usa {@code overlayFont}
     */
    public MenuUi(BitmapFont font, BitmapFont overlayFont, BitmapFont titleFont, BitmapFont menuItemFont, Assets assets,
            Texts texts, Settings settings, Actions actions) {
        this(null, font, overlayFont, titleFont, menuItemFont, assets, texts, settings, actions);
    }

    /** Sobre um tema compartilhado (quem o criou o descarta). */
    public MenuUi(Tema compartilhado, BitmapFont font, BitmapFont overlayFont, BitmapFont titleFont, BitmapFont menuItemFont,
            Assets assets, Texts texts, Settings settings, Actions actions) {
        this.font = font;
        this.assets = assets;
        this.creditsAssets = assets.root();
        this.texts = texts;
        this.settings = settings;
        this.actions = actions;
        Pixmap px = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        px.setColor(Color.WHITE);
        px.fill();
        white = new Texture(px);
        px.dispose();
        donoDoTema = compartilhado == null;
        tema = compartilhado != null ? compartilhado : new Tema(assets.root(), assets.manifest(), font);
        ui = new Ui(tema);
        title = new Label.LabelStyle(titleFont, tema.cor("tinta_clara"));
        subtitulo = new Label.LabelStyle(tema.titulo.font, tema.cor("tinta_suave"));
        versalete = new Label.LabelStyle(tema.titulo.font, Color.WHITE);
        BitmapFont mf = menuItemFont != null ? menuItemFont : overlayFont;
        itemNormal = new Label.LabelStyle(mf, tema.cor("tinta_suave"));
        itemAceso = new Label.LabelStyle(mf, new Color(1f, 0.894f, 0.745f, 1f)); // brasa clara da maquete (255, 228, 190)
        itemSuave = new Label.LabelStyle(mf, tema.cor("desativado")); // 968A78 na pele: 5,1:1 sobre o couro (UT-02)
        root.setFillParent(true);
        stage.addActor(new FaixaDoMenu());
        // pausa, opções e salvar no jogo, e as telas do menu sobre a ilustração: o fundo escurece atrás (U1b, U2)
        stage.addActor(veu.vigiar(() -> open && (inGame || !principal)));
        stage.addActor(root);
    }

    public Stage stage() { return stage; }
    public boolean isOpen() { return open; }
    public boolean inGame() { return inGame; }

    /** Só para capturas: o tempo das camadas do menu passa em passos fixos, não pelo relógio. */
    public void fixedStep(float seconds) { fixedStep = seconds; }

    public void resize(int w, int h) {
        ui.escala(Escala.aplicar(stage.getViewport(), w, h));
        if (open && rebuild != null) rebuild.run();
    }

    public void render(float dt) {
        if (!open) return;
        if (!inGame) {
            fx.render(fixedStep > 0 ? fixedStep : Math.min(dt, 0.1f),
                    com.badlogic.gdx.Gdx.graphics.getWidth(), com.badlogic.gdx.Gdx.graphics.getHeight());
        }
        stage.act(fixedStep > 0 ? fixedStep : dt);
        stage.draw();
    }

    public void close() {
        open = false;
        principal = false;
        rebuild = null;
        root.clearChildren();
        stage.setKeyboardFocus(null);
    }

    /** Esc dentro de um menu: volta um nível (ou fecha a pausa). */
    public void escape() {
        back.run();
    }

    private void open(Runnable builder) {
        rebuild = builder;
        stage.setKeyboardFocus(null);
        principal = false;
        builder.run();
        open = true;
    }

    // ---------------------------------------------------------------- menu principal

    public void showMain(boolean canContinue) {
        inGame = false;
        tema.pele("ferrugem");   // U1: o menu principal tem a pele própria
        open(() -> buildMain(canContinue));
    }

    /** A maquete do U0 (640×360): logotipo a 35 px da esquerda e 20 % do alto, lista centrada embaixo dele. */
    private void buildMain(boolean canContinue) {
        root.clearChildren();
        principal = true;
        float w = stage.getWidth(), h = stage.getHeight();
        float lado = Math.max(w * 0.055f, (w - h * 16f / 9f) / 2 + 35);
        root.top().left().pad(Math.round(h * 0.2f), Math.round(lado), 0, 0);
        Table col = new Table();
        Foco foco = ui.foco();
        Logotipo logo = new Logotipo(tema);
        float largura;
        if (logo.temArte()) {
            col.add(logo).size(logo.getWidth(), logo.getHeight()).row();
            largura = logo.getWidth();
        } else {
            Label nome = new Label("DÍVIDA DE SAL", title);
            col.add(nome).row();
            largura = nome.getPrefWidth();
        }
        col.add(new Label(texts.get("menu.subtitulo").toUpperCase(PT), subtitulo)).padTop(9).row();
        col.add(ui.divisoriaOrnada()).width(Math.round(Math.min(150, largura * 0.62f))).padTop(2).padBottom(14).row();
        List<String[]> itens = new ArrayList<>();
        List<Runnable> acoes = new ArrayList<>();
        if (canContinue) { itens.add(new String[] {"menu.continuar"}); acoes.add(() -> actions.load(null)); }
        itens.add(new String[] {"menu.novo"}); acoes.add(this::showNewGame);
        itens.add(new String[] {"menu.carregar"}); acoes.add(() -> showSlots(false, () -> showMain(canContinue)));
        itens.add(new String[] {"menu.opcoes"}); acoes.add(() -> showOptions(() -> showMain(canContinue)));
        itens.add(new String[] {"menu.creditos"}); acoes.add(() -> showCredits(() -> showMain(canContinue)));
        itens.add(new String[] {"menu.sair"}); acoes.add(actions::quit);
        for (int i = 0; i < itens.size(); i++) {
            boolean ultimo = i == itens.size() - 1;
            ItemDeLista item = ui.itemDeLista(texts.get(itens.get(i)[0]), foco, acoes.get(i), ultimo ? itemSuave : itemNormal, itemAceso);
            col.add(item).padBottom(5).row();
        }
        col.addActor(foco);
        foco.restaurar(0);
        String versao = versao();
        if (versao != null) { // a versão no canto de baixo, como na maquete
            Label v = new Label(versao, itemSuave);
            v.setStyle(new Label.LabelStyle(font, tema.cor("desativado")));
            v.pack();
            v.setPosition(Math.round(w - v.getWidth() - 8), 5);
            root.addActor(v);
        } // o primeiro item já aceso, como na maquete: Enter continua ou começa
        root.add(col);
        back = () -> { };
    }

    /** O número da versão, do recurso que o Gradle gera ({@code etrava/versao.txt}); null fora de um build. */
    private static String versao() {
        try (var in = MenuUi.class.getResourceAsStream("/etrava/versao.txt")) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).trim();
        } catch (java.io.IOException e) {
            return null;
        }
    }

    /** A faixa escura em degradê à esquerda e a vinheta, por cima da ilustração, só no menu principal (maquete do U0). */
    private final class FaixaDoMenu extends Actor {
        FaixaDoMenu() { setTouchable(Touchable.disabled); }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            if (!open || inGame || !principal) return;
            Color antes = batch.getColor().cpy();
            float w = getStage().getWidth(), h = getStage().getHeight();
            float x0 = Math.max(0, (w - h * 16f / 9f) / 2); // em tela larga, a faixa começa onde a ilustração de 16:9 começa
            if (x0 > 0) {
                batch.setColor(0.03f, 0.02f, 0.016f, 0.84f * parentAlpha);
                batch.draw(white, 0, 0, x0, h);
            }
            for (int x = 0; x < 260; x += 2) { // alfa 215/255 na borda, some aos 256 px de arte
                float a = Math.max(0, 215 - x * 0.84f) / 255f;
                if (a <= 0) break;
                batch.setColor(0.03f, 0.02f, 0.016f, a * parentAlpha);
                batch.draw(white, x0 + x, 0, 2, h);
            }
            float[] anel = {0.34f, 0.24f, 0.15f, 0.08f, 0.035f};
            int d = Math.max(4, Math.round(Math.min(w, h) / 40f));
            for (int i = 0; i < anel.length; i++) {
                float in = i * d, rw = w - 2 * in, rh = h - 2 * in;
                batch.setColor(0.02f, 0.015f, 0.02f, anel[i] * parentAlpha);
                batch.draw(white, in, in, rw, d);
                batch.draw(white, in, h - in - d, rw, d);
                batch.draw(white, in, in + d, d, rh - 2 * d);
                batch.draw(white, w - in - d, in + d, d, rh - 2 * d);
            }
            batch.setColor(antes);
        }
    }

    // ---------------------------------------------------------------- novo jogo

    public void showNewGame() {
        inGame = false;
        newName = settings.nome == null ? "" : settings.nome;
        newRitmo = settings.contemplativo ? 1 : 0;
        newOrigem = null;
        open(this::buildNewGame);
    }

    private void buildNewGame() {
        Runnable voltar = () -> showMain(!actions.slots(false).isEmpty());
        root.clearChildren();
        root.center().pad(0);
        Table painel = ui.folha(texts.get("novo.titulo"));
        Foco foco = ui.foco();
        Table list = new Table();
        list.top().left();
        list.defaults().left();

        // cartões de origem: lado a lado se couberem, um embaixo do outro se não
        List<Origem> origens = actions.origens();
        boolean depuracao = actions.depuracao();
        if (newOrigem == null || origens.stream().noneMatch(o -> o.id().equals(newOrigem)))
            newOrigem = origens.stream().filter(Origem::disponivel).map(Origem::id).findFirst()
                    .orElse(origens.isEmpty() ? null : origens.get(0).id());
        float larguraFolha = Math.min(stage.getWidth() - 16, 600);
        float interna = larguraFolha - 28 - 6 - 12; // menos a barra de rolagem, que pode aparecer
        float cartaoW = ILU_W + 10, vao = 10;
        int porLinha = Math.max(1, Math.min(origens.size(), (int) ((interna + vao) / (cartaoW + vao))));
        Table cartoes = new Table();
        cartoes.top().left();
        int n = 0;
        for (Origem o : origens) {
            boolean escolhivel = o.disponivel() || depuracao;
            Runnable escolher = escolhivel ? () -> newOrigem = o.id() : null;
            Cartao card = ui.cartao(escolhivel ? foco : null, escolher);
            card.marcado(() -> o.id().equals(newOrigem));
            card.top().left();
            card.defaults().left();
            Texture ilu = assets.temEntrada("ilustracao.origem_" + o.id()) ? assets.texture("ilustracao.origem_" + o.id()) : null;
            if (ilu != null) {
                Image img = new Image(ilu);
                img.setScaling(Scaling.none);
                Table quadro = new Table();
                quadro.setBackground(new TextureRegionDrawable(white).tint(new Color(0.02f, 0.015f, 0.015f, 1f)));
                quadro.pad(1);
                quadro.add(img).size(Math.min(ILU_W, ilu.getWidth()), Math.min(ILU_H, ilu.getHeight()));
                card.add(quadro).padBottom(4).row();
            }
            Label nome = new Label(o.nome(), versalete) {
                @Override public void act(float d) {
                    super.act(d);
                    getColor().set(card.aceso() ? tema.corViva("brasa") : tema.cor("tinta_clara"));
                }
            };
            nome.setWrap(true);
            card.add(nome).width(ILU_W).row();
            if (o.regiao() != null && !o.regiao().isBlank())
                card.add(new Label(texts.get("novo.regiao", o.regiao()), tema.tintaSuave)).padBottom(2).row();
            if (o.descricao() != null && !o.descricao().isBlank()) {
                Label d = new Label(o.descricao(), escolhivel ? tema.tinta : tema.tintaSuave);
                d.setWrap(true);
                card.add(d).width(ILU_W).row();
            }
            if (!o.disponivel())
                card.add(new Label(texts.get(depuracao ? "novo.ainda_nao_debug" : "novo.ainda_nao"), tema.tintaSuave)).padTop(2).row();
            if (!o.disponivel() && !depuracao) card.setColor(1f, 1f, 1f, 0.55f);
            boolean fimDaLinha = ++n % porLinha == 0;
            cartoes.add(card).width(cartaoW).top().fillY().padRight(fimDaLinha ? 0 : vao).padBottom(6);
            if (fimDaLinha) cartoes.row();
        }
        int nCartoes = foco.quantos();
        list.add(cartoes).center().row();
        list.add(ui.divisoria()).growX().padBottom(6).row();

        // nome e ritmo na mesma linha
        Table campos = new Table();
        campos.top().left();
        campos.defaults().left();
        TextField[] campo = new TextField[1];
        TextField.TextFieldStyle tfs = new TextField.TextFieldStyle(font, tema.cor("tinta_clara"),
                new TextureRegionDrawable(white).tint(tema.corViva("brasa")),
                new TextureRegionDrawable(white).tint(new Color(0xFF782866)),
                ui.fundoDeCampo(() -> campo[0] != null && stage.getKeyboardFocus() == campo[0]));
        tfs.messageFont = font;
        tfs.messageFontColor = tema.cor("desativado");
        TextField nameField = new TextField(newName, tfs);
        campo[0] = nameField;
        nameField.setMessageText(texts.get("novo.nome_padrao"));
        nameField.setMaxLength(24);
        nameField.setFocusTraversal(false);
        nameField.setTextFieldListener((tf, c) -> {
            newName = tf.getText();
            if (c == '\n' || c == '\r') { // Enter: sai do campo e volta a navegar pelas setas
                stage.setKeyboardFocus(null);
                foco.focar(nCartoes + 1);
            }
        });
        Table colNome = new Table();
        colNome.defaults().left();
        colNome.add(new Label(texts.get("novo.nome"), tema.tintaSuave)).padBottom(2).row();
        colNome.add(nameField).width(150).height(font.getLineHeight() + 8);
        foco.adicionar(nameField, () -> stage.setKeyboardFocus(nameField));
        campos.add(colNome).top().padRight(24);

        Table colRitmo = new Table();
        colRitmo.defaults().left();
        colRitmo.add(new Label(texts.get("novo.ritmo"), tema.tintaSuave)).padBottom(2).row();
        String[] pace = {texts.get("novo.ritmo.normal"), texts.get("novo.ritmo.contemplativo"),
                texts.get("novo.ritmo.explorador")};
        String[] dicas = {texts.get("novo.ritmo.dica.normal"), texts.get("novo.ritmo.dica.contemplativo"),
                texts.get("novo.ritmo.dica.explorador")};
        Label hint = new Label(dicas[newRitmo], tema.tintaSuave);
        hint.setWrap(true);
        Table choice = choice(pace, () -> newRitmo, i -> { newRitmo = i; hint.setText(dicas[i]); }, false);
        foco.adicionar(choice, () -> step(choice).accept(1), step(choice));
        Table linhaRitmo = new Table(); // a escolha e, ao lado, o que ela quer dizer
        linhaRitmo.add(choice).height(font.getLineHeight() + 8).top().padRight(10);
        linhaRitmo.add(hint).width(Math.max(120, interna - 150 - 24 - choice.getPrefWidth() - 10)).top().padTop(2);
        colRitmo.add(linhaRitmo).left();
        campos.add(colRitmo).top().left().expandX();
        if (campos.getPrefWidth() > interna) { // texto grande: o ritmo desce para baixo do nome
            campos.clearChildren();
            campos.add(colNome).top().left().row();
            campos.add(colRitmo).top().left().padTop(6);
            linhaRitmo.getCell(hint).width(Math.max(120, interna - choice.getPrefWidth() - 10));
            linhaRitmo.invalidateHierarchy();
        }
        list.add(campos).growX().row();

        painel.add(ui.rolagem(list)).grow().row();
        Table pe = new Table();
        pe.add(ui.teclas(texts.get("novo.teclas"))).left().expandX();
        pe.add(ui.itemDeLista(texts.get("menu.voltar"), foco, voltar, itemNormal, itemAceso)).padRight(10);
        pe.add(ui.itemDeLista(texts.get("novo.comecar"), foco, () -> {
            settings.nome = newName.trim();
            settings.contemplativo = newRitmo == 1;
            settings.save();
            actions.newGame(settings.nome, newRitmo == 1 ? etrava.sim.api.Simulation.PACE_CONTEMPLATIVE
                    : newRitmo == 2 ? etrava.sim.api.Simulation.PACE_EXPLORADOR : etrava.sim.api.Simulation.PACE_NORMAL, newOrigem);
        }, itemNormal, itemAceso));
        painel.add(ui.divisoria()).growX().padTop(4).row();
        painel.add(pe).growX().padTop(3);
        painel.addActor(foco);
        root.add(painel).width(larguraFolha).maxHeight(stage.getHeight() - 12);
        // abre com o cursor no nome: quem começa digita (Enter sai do campo)
        if (nameField.getText().isEmpty()) stage.setKeyboardFocus(nameField);
        back = voltar;
    }

    // ---------------------------------------------------------------- carregar e salvar

    /** Lista de saves para carregar ou para gravar (RF-360). */
    public void showSlots(boolean saving, Runnable onBack) {
        open(() -> buildSlots(saving, onBack));
    }

    private void buildSlots(boolean saving, Runnable onBack) {
        root.clearChildren();
        root.center().pad(0);
        Table painel = ui.folha(texts.get(saving ? "slots.salvar" : "slots.carregar"));
        Foco foco = ui.foco();
        Table list = new Table();
        list.top().left();
        list.defaults().left().growX();
        List<Slot> slots = actions.slots(saving);
        if (slots.isEmpty()) list.add(new Label(texts.get("slots.vazio"), tema.tintaSuave)).center().pad(12).row();
        float thumbW = 96, thumbH = 54;
        for (Slot s : slots) {
            Runnable pick = () -> {
                if (saving) actions.save(s.name());
                else actions.load(s.name());
            };
            Cartao card = ui.cartao(foco, pick);
            card.left();
            Table quadro = new Table();
            quadro.setBackground(new TextureRegionDrawable(white).tint(new Color(0.02f, 0.015f, 0.015f, 1f)));
            quadro.pad(1);
            if (s.thumb() != null) quadro.add(new Image(s.thumb())).size(thumbW, thumbH);
            else quadro.add(new Image(new TextureRegionDrawable(white).tint(new Color(0.07f, 0.05f, 0.045f, 1f)))).size(thumbW, thumbH);
            card.add(quadro).padRight(8);
            Table text = new Table();
            text.left().top();
            Label titulo = new Label(s.title(), versalete) {
                @Override public void act(float d) {
                    super.act(d);
                    getColor().set(card.aceso() ? tema.corViva("brasa") : tema.cor("tinta_clara"));
                }
            };
            text.add(titulo).left().padBottom(1).row();
            String[] parts = s.detail().split(" · ");
            for (int i = 0; i < parts.length; i++) {
                Label l = new Label(parts[i], i == 0 ? tema.tinta : tema.tintaSuave);
                l.setWrap(true);
                text.add(l).left().growX().row();
            }
            card.add(text).growX().top();
            list.add(card).padBottom(5).row();
        }
        painel.add(ui.rolagem(list)).grow().row();
        Table pe = new Table();
        pe.add(ui.teclas(texts.get("slots.teclas"))).left().expandX();
        pe.add(ui.itemDeLista(texts.get("menu.voltar"), foco, onBack, itemNormal, itemAceso));
        painel.add(ui.divisoria()).growX().padTop(4).row();
        painel.add(pe).growX().padTop(3);
        painel.addActor(foco);
        root.add(painel).width(Math.min(stage.getWidth() - 16, 460)).height(stage.getHeight() - 16);
        back = onBack;
    }

    // ---------------------------------------------------------------- opções

    /** Opções (RF-383): volume por canal, vídeo e texto. Vale na hora e fica gravado. */
    public void showOptions(Runnable onBack) {
        open(() -> buildOptions(onBack));
    }

    private void buildOptions(Runnable onBack) {
        Runnable voltar = () -> {
            settings.save();
            onBack.run();
        };
        root.clearChildren();
        root.center().pad(0);
        Table painel = ui.folha(texts.get("opcoes.titulo"));
        Foco foco = ui.foco();
        float larguraFolha = Math.min(stage.getWidth() - 16, 600);
        boolean duas = larguraFolha >= 520; // duas colunas (som | vídeo) em 16:9; uma só em tela estreita

        Table som = secao("opcoes.secao.som");
        volume(som, foco, "opcoes.geral", () -> settings.volumeGeral, v -> settings.volumeGeral = v);
        volume(som, foco, "opcoes.musica", () -> settings.volumeMusica, v -> settings.volumeMusica = v);
        volume(som, foco, "opcoes.ambiente", () -> settings.volumeAmbiente, v -> settings.volumeAmbiente = v);
        volume(som, foco, "opcoes.efeitos", () -> settings.volumeEfeitos, v -> settings.volumeEfeitos = v);
        volume(som, foco, "opcoes.interface", () -> settings.volumeInterface, v -> settings.volumeInterface = v);

        Table video = secao("opcoes.secao.video");
        toggle(video, foco, "opcoes.tela_cheia", () -> settings.telaCheia, v -> settings.telaCheia = v);
        toggle(video, foco, "opcoes.vsync", () -> settings.vsync, v -> settings.vsync = v);
        cycle(video, foco, "opcoes.fps", new String[] {"30", "60", "120", texts.get("opcoes.sem_limite")},
                () -> switch (settings.limiteFps) { case 30 -> 0; case 120 -> 2; case 0 -> 3; default -> 1; },
                i -> settings.limiteFps = new int[] {30, 60, 120, 0}[i]);
        toggle(video, foco, "opcoes.pos", () -> settings.posProcessamento, v -> settings.posProcessamento = v);
        toggle(video, foco, "opcoes.luz", () -> settings.luzDinamica, v -> settings.luzDinamica = v);
        cycle(video, foco, "opcoes.detalhes", new String[] {texts.get("opcoes.detalhes.alto"), texts.get("opcoes.detalhes.baixo")},
                () -> settings.detalhesAmbiente ? 0 : 1, i -> settings.detalhesAmbiente = i == 0);

        Table leitura = secao("opcoes.secao.leitura");
        cycle(leitura, foco, "opcoes.texto", new String[] {texts.get("opcoes.texto.normal"), texts.get("opcoes.texto.grande"),
                texts.get("opcoes.texto.maior")},
                () -> settings.tamanhoTexto >= 1.5f ? 2 : settings.tamanhoTexto >= 1.25f ? 1 : 0,
                i -> settings.tamanhoTexto = new float[] {1f, 1.25f, 1.5f}[i]);
        cycle(leitura, foco, "opcoes.velocidade", new String[] {texts.get("opcoes.vel.lenta"), texts.get("opcoes.vel.normal"),
                texts.get("opcoes.vel.rapida")},
                () -> settings.velocidadeTexto >= 1.5f ? 0 : settings.velocidadeTexto <= 0.75f ? 2 : 1,
                i -> settings.velocidadeTexto = new float[] {1.6f, 1f, 0.7f}[i]);

        Table list = new Table();
        list.top().left();
        Label note = new Label(texts.get("opcoes.ritmo"), tema.tintaSuave);
        note.setWrap(true);
        if (duas) { // som e leitura à esquerda, vídeo à direita; a nota embaixo, de ponta a ponta
            Table esquerda = new Table();
            esquerda.top().left();
            esquerda.defaults().growX().left();
            esquerda.add(som).row();
            esquerda.add(leitura).padTop(8).row();
            list.add(esquerda).top().growX().uniformX().padRight(18);
            list.add(video).top().growX().uniformX().row();
            list.add(note).colspan(2).left().growX().padTop(8).row();
            if (list.getPrefWidth() > larguraFolha - 36) { // texto grande: não cabe lado a lado
                list.clearChildren();
                duas = false;
            }
        }
        if (!duas) {
            list.defaults().growX().left();
            list.add(som).row();
            list.add(video).padTop(6).row();
            list.add(leitura).padTop(6).row();
            list.add(note).padTop(6).row();
        }

        painel.add(ui.rolagem(list)).grow().row();
        Table pe = new Table();
        pe.add(ui.teclas(texts.get("opcoes.teclas"))).left().expandX();
        pe.add(ui.itemDeLista(texts.get("menu.voltar"), foco, voltar, itemNormal, itemAceso));
        painel.add(ui.divisoria()).growX().padTop(4).row();
        painel.add(pe).growX().padTop(3);
        painel.addActor(foco);
        root.add(painel).width(larguraFolha).maxHeight(stage.getHeight() - 12);
        back = voltar;
    }

    /** Uma seção das opções: o nome em versalete pequeno sobre um fio; as linhas vêm depois. */
    private Table secao(String chave) {
        Table t = new Table();
        t.top().left();
        t.defaults().left().growX();
        Label nome = new Label(texts.get(chave), versalete);
        nome.setColor(tema.cor("tinta_suave"));
        t.add(nome).padBottom(1).row();
        t.add(ui.divisoria()).padBottom(3).row();
        return t;
    }

    // ---------------------------------------------------------------- créditos e pausa

    /** Créditos (P0-03), lidos de {@code content/creditos.yaml}; "Voltar" e Esc chamam {@code onBack}. */
    public void showCredits(Runnable onBack) {
        open(() -> buildCredits(onBack));
    }

    private void buildCredits(Runnable onBack) {
        root.clearChildren();
        root.center().pad(0);
        Table painel = new TelaCreditos(ui, texts, TelaCreditos.arquivoDe(creditsAssets)).montar(onBack);
        root.add(painel).width(ui.largura(stage, 0.92f, 30)).height(ui.altura(stage, 0.92f, 34));
        back = onBack;
    }

    /** Esc no meio do jogo (o mundo para enquanto o menu está aberto, RF-324). */
    public void showPause() {
        inGame = true;
        open(this::buildPause);
    }

    /** U2: a pausa é uma folha estreita com a lista em versalete do menu principal, sem moldura de ferro. */
    private void buildPause() {
        root.clearChildren();
        root.center().pad(0);
        Table painel = ui.folha(texts.get("pausa.titulo"));
        painel.pad(10, 22, 10, 22);
        Foco foco = ui.foco();
        pauseItem(painel, foco, texts.get("pausa.continuar"), actions::resume, false);
        if (actions.canSave()) pauseItem(painel, foco, texts.get("pausa.salvar"), () -> showSlots(true, this::showPause), false);
        else painel.add(new Label(texts.get("pausa.nao_salva"), tema.desativado)).center().padBottom(5).padTop(1).row();
        pauseItem(painel, foco, texts.get("menu.carregar"), () -> showSlots(false, this::showPause), false);
        pauseItem(painel, foco, texts.get("menu.opcoes"), () -> showOptions(this::showPause), false);
        pauseItem(painel, foco, texts.get("pausa.menu"), actions::toMainMenu, false);
        pauseItem(painel, foco, texts.get("menu.sair"), actions::quit, true);
        painel.add(ui.teclas(texts.get("pausa.teclas"))).center().padTop(6);
        painel.addActor(foco);
        foco.restaurar(0);
        root.add(painel).width(Math.min(stage.getWidth() - 16, 200));
        back = actions::resume;
    }

    private void pauseItem(Table col, Foco foco, String text, Runnable action, boolean suave) {
        col.add(ui.itemDeLista(text, foco, action, suave ? itemSuave : itemNormal, itemAceso)).center().padBottom(4).row();
    }

    // ---------------------------------------------------------------- peças

    /** Uma linha de opção: o nome à esquerda, o controle à direita; o conjunto todo é um item do foco. */
    private Table row(String key, Actor control) {
        Table r = new Table();
        r.pad(1, 2, 1, 2);
        Label name = new Label(texts.get(key), tema.tinta);
        name.setEllipsis(true);
        r.add(name).left().growX().minWidth(0).padRight(8);
        r.add(control).right();
        return r;
    }

    private void volume(Table list, Foco foco, String key, FloatGet get, FloatSet set) {
        Slider slider = new Slider(0, 1, 0.1f, false, tema.deslizante);
        slider.setValue(get.get());
        Label value = new Label("", tema.tintaSuave);
        value.setAlignment(Align.right);
        Runnable refresh = () -> value.setText(Math.round(get.get() * 100) + "%");
        refresh.run();
        slider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                float v = Math.max(0, Math.min(1, Math.round(slider.getValue() * 10) / 10f));
                if (v == get.get()) return;
                set.set(v);
                refresh.run();
                actions.settingsChanged();
            }
        });
        Table control = new Table();
        control.add(slider).width(84).padRight(6);
        control.add(value).width(new GlyphLayout(font, "100%").width + 2).right();
        Table r = row(key, control);
        IntConsumer side = d -> slider.setValue(Math.max(0, Math.min(1, slider.getValue() + d * 0.1f)));
        foco.adicionar(r, null, side);
        list.add(r).row();
    }

    /** Liga e desliga como uma escolha de dois valores ("não" e "sim"), alinhada às outras escolhas. */
    private void toggle(Table list, Foco foco, String key, BoolGet get, BoolSet set) {
        cycle(list, foco, key, new String[] {texts.get("opcoes.nao"), texts.get("opcoes.sim")},
                () -> get.get() ? 1 : 0, i -> set.set(i == 1));
    }

    private void cycle(Table list, Foco foco, String key, String[] options, IntGet get, IntConsumer set) {
        Table control = choice(options, get, set, true);
        Table r = row(key, control);
        foco.adicionar(r, () -> step(control).accept(1), step(control));
        list.add(r).row();
    }

    private static IntConsumer step(Table choice) { return (IntConsumer) choice.getUserObject(); }

    /**
     * Escolha (U2): {@code <  valor  >} com as setas em brasa, sem caixas; o passo (-1/+1) fica no userObject
     * para o foco usar com as setas do teclado. {@code avisar} chama {@link Actions#settingsChanged} a cada passo.
     */
    private Table choice(String[] options, IntGet get, IntConsumer set, boolean avisar) {
        Label value = new Label(options[get.get()], tema.tinta);
        value.setAlignment(Align.center);
        float widest = 0;
        for (String o : options) widest = Math.max(widest, new GlyphLayout(font, o).width);
        IntConsumer step = d -> {
            set.accept(Math.floorMod(get.get() + d, options.length));
            value.setText(options[get.get()]);
            if (avisar) actions.settingsChanged();
        };
        Table control = new Table();
        control.add(seta("<", () -> step.accept(-1))).padRight(2);
        control.add(value).width(Math.max(widest + 8, 60)); // largura comum: as setas ficam alinhadas entre as linhas
        control.add(seta(">", () -> step.accept(1))).padLeft(2);
        control.setUserObject(step);
        return control;
    }

    /** Uma seta clicável em brasa apagada, que acende sob o mouse. */
    private Label seta(String s, Runnable acao) {
        Label l = new Label(s, versalete);
        Color apagada = tema.cor("brasa").cpy().mul(0.75f, 0.75f, 0.75f, 1f);
        l.setColor(apagada);
        l.setTouchable(Touchable.enabled);
        l.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) { acao.run(); }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor from) { l.setColor(tema.corViva("brasa")); }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor to) { l.setColor(apagada); }
        });
        return l;
    }

    private interface FloatGet { float get(); }
    private interface FloatSet { void set(float v); }
    private interface BoolGet { boolean get(); }
    private interface BoolSet { void set(boolean v); }
    private interface IntGet { int get(); }

    /** Monta a lista de slots a partir de nomes (útil para quem chama). */
    public static List<String> slotNames(boolean saving) {
        List<String> names = new ArrayList<>(List.of("jogo_1", "jogo_2", "jogo_3"));
        if (!saving) names.addAll(List.of("rapido", "auto_1", "auto_2", "auto_3"));
        return names;
    }

    @Override
    public void dispose() {
        stage.dispose();
        veu.dispose();
        fx.dispose();
        if (donoDoTema) tema.dispose();
        white.dispose();
    }
}
