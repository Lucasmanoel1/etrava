package etrava.client;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import etrava.client.assets.Assets;
import etrava.client.camera.CameraRig;
import etrava.client.camera.IsoCameraRig;
import etrava.client.debug.DebugConsole;
import etrava.client.render.DayNight;
import etrava.client.render.IsoProjection;
import etrava.client.render.SceneRenderer;
import etrava.client.render.SceneRenderer.ActorDraw;
import etrava.client.ui.GameUi;
import etrava.client.ui.MenuUi;
import etrava.client.ui.Texts;
import etrava.sim.api.ActorView;
import etrava.sim.api.DialogueView;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.api.WorldView;
import etrava.sim.combat.Combat;
import etrava.sim.world.EnemyState;
import etrava.sim.content.ContentDb;
import etrava.sim.nav.NavGrid;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.validation.ContentValidator;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.Deflater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Laço principal do cliente. Roda a simulação em passo fixo, envia a entrada do
 * jogador como comandos e desenha o estado. Nunca altera o estado diretamente.
 */
public final class EtravaGame extends ApplicationAdapter {
    private static final Logger LOG = LoggerFactory.getLogger(EtravaGame.class);
    private static final String DEFAULT_AREA = null; // null = onde a origem começa (a oficina de Avel)
    private static final float MAX_FRAME_TIME = 0.25f;

    private static volatile String crashContext = "jogo ainda não iniciado";

    private final LaunchOptions options;
    private final etrava.client.app.Contexto ctx = new etrava.client.app.Contexto();
    /** O que as classes extraídas pedem ao jogo (abrir tela, salvar, tratar eventos). */
    private final etrava.client.app.AcoesDoJogo acoes = new etrava.client.app.AcoesDoJogo() {
        @Override public void chooseDialogue(int index) { EtravaGame.this.chooseDialogue(index); }
        @Override public void openPause() { EtravaGame.this.openPause(); }
        @Override public List<MenuUi.Slot> saveSlots(boolean saving) { return sessao.saveSlots(saving); }
        @Override public String saveGame(String name) { return sessao.saveGame(name); }
        @Override public String loadGame(String name) { return sessao.loadGame(name); }
        @Override public String itemNames(List<String> ids) { return EtravaGame.this.itemNames(ids); }
        @Override public void handleEvents(List<SimEvent> events) { EtravaGame.this.handleEvents(events); }
        @Override public void capturePrevious(WorldView v) { atores.capturePrevious(v); }
        @Override public boolean overInterface() { return entrada.overInterface(); }
        @Override public MenuUi.Actions menuActions() { return new MenuActions(); }
        @Override public Path savePath(String name) { return sessao.savePath(name); }
        @Override public void captureThumb() { sessao.captureThumb(); }
        @Override public void writeThumb(String name) { sessao.writeThumb(name); }
        @Override public void despausar() { ctx.paused = false; }
        @Override public void rebuildScene() { EtravaGame.this.rebuildScene(); }
        @Override public void autosave() { sessao.autosave(); }
        @Override public void comecarEspera() { entrada.esperaT = 0.6f; }
        @Override public void pararAtaque() { entrada.attacking = false; }
        @Override public double[] posicao(String id) { return atores.posicao(id); }
    };
    private final etrava.client.app.Apresentador apres = new etrava.client.app.Apresentador(ctx, acoes);
    private final etrava.client.app.Atores atores = new etrava.client.app.Atores(ctx, apres);
    /** D-218: o som do trabalho de quem está na tela. */
    private etrava.client.app.Oficios oficios;
    private final etrava.client.app.Entrada entrada = new etrava.client.app.Entrada(ctx, acoes, atores);
    private final etrava.client.app.Som som = new etrava.client.app.Som(ctx);
    private final etrava.client.app.ComandosDeConsole comandos = new etrava.client.app.ComandosDeConsole(ctx, acoes);
    private Assets assets;
    private DayNight dayNight;
    private etrava.client.debug.DebugMode debug;
    /** Roteiro de capturas em andamento ({@code --roteiro}), ou null. */
    private etrava.client.debug.CaptureScript capture;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private etrava.client.ui.Fonts fonts;
    /** Texto das telas de papel. */
    private BitmapFont font, titleFont, consoleFont, panelTitleFont, panelTitleShadowFont;
    /** O tema da interface, um só para as telas, o menu e o HUD (uma cópia das texturas). */
    private etrava.client.ui.Tema tema;
    private float fontScale;
    private int alturaFonte;
    /** Escala inteira da interface ({@link etrava.client.ui.Escala}); muda quando a janela cruza um múltiplo de 540 de altura. */
    private int escalaK = 1;
    /** Texto claro sobre a ilustração do menu (Stage, na escala da interface). */
    private BitmapFont menuOverlayFont, menuItemFont;
    /** As opções pediram outro tamanho de texto: as telas são refeitas no começo do próximo quadro. */
    private boolean uiDirty;
    private etrava.client.app.Automatico automatico;

    private int frame;
    private final InputMultiplexer gameInput = new InputMultiplexer();
    /** A partida: a simulação atual (em {@code ctx.sim}), salvar, carregar, tempo jogado e acumulador de ticks. */
    private final etrava.client.app.Sessao sessao = new etrava.client.app.Sessao(ctx, apres, entrada, this::rebuildScene, gameInput);
    private Settings settings;
    private etrava.client.audio.AudioPlayer audio;
    private Texture whitePx;
    private final float[] px = new float[2];

    public EtravaGame(LaunchOptions options) {
        this.options = options;
        ctx.options = options;
    }

    /** Semente e dia de jogo, para o relatório de crash (RNF-032). */
    public static String crashContext() {
        return crashContext;
    }

    @Override
    public void create() {
        ctx.content = ContentDb.load(options.contentDir());
        if (options.dev()) {
            ContentValidator.Report report = ContentValidator.validate(options.contentDir(), options.assetsDir());
            for (String p : report.errors()) LOG.warn("Validador: {}", p);
        }
        assets = new Assets(options.assetsDir());
        ctx.assets = assets;
        atores.vestimenta = etrava.client.render.Vestimenta.carregar(options.assetsDir());
        atores.animacoesCfg = etrava.client.render.Animacoes.carregar(options.assetsDir());
        apres.animacoesCfg = atores.animacoesCfg;
        atores.fauna = etrava.client.app.Fauna.carregar(options.assetsDir());
        oficios = etrava.client.app.Oficios.carregar(options.assetsDir());
        String conjuntoInicial = conjuntoDaArea(options.area());   // F3-01: comum + a arte da região de onde se começa
        assets.preloadSprites(conjuntoInicial != null ? conjuntoInicial : "ferrugem");
        settings = Settings.load();
        ctx.settings = settings;
        audio = new etrava.client.audio.AudioPlayer(options.assetsDir(), assets.manifest(), settings);
        ctx.audio = audio;
        dayNight = DayNight.load(options.assetsDir());
        ctx.camera = new IsoCameraRig();
        ctx.camera.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        fonts = new etrava.client.ui.Fonts(options.assetsDir(), assets.manifest());
        Pixmap white = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        white.setColor(1, 1, 1, 1);
        white.fill();
        whitePx = new Texture(white);
        white.dispose();
        ctx.texts = new Texts(options.contentDir());
        ctx.massa = new etrava.client.debug.MassaVt08(ctx.content);
        debug = new etrava.client.debug.DebugMode(options.dev());
        buildUi();
        automatico = new etrava.client.app.Automatico(ctx, acoes);
        applySettings();
        ctx.timeScale = options.speed();
        automatico.iniciarBot();
        if (options.script() != null) {
            capture = etrava.client.debug.CaptureScript.load(options.script(), options.scriptOut(), new CaptureHost());
        }

        // linha de comando de desenvolvimento (área, semente, comandos, captura): direto ao jogo
        boolean direct = !options.menu() && (options.area() != null || options.seed() != null || !options.commands().isEmpty()
                || !options.timedCommands().isEmpty() || options.screenshot() != null);
        if (direct) {
            long seed = options.seed() != null ? options.seed() : System.nanoTime();
            String areaId = options.area() != null ? options.area() : DEFAULT_AREA;
            if (areaId != null && ctx.content.area(areaId) == null && !ctx.content.areas().isEmpty()) {
                String fallback = ctx.content.areas().keySet().iterator().next();
                LOG.warn("Área '{}' não existe; abrindo '{}'", areaId, fallback);
                areaId = fallback;
            }
            sessao.startGame(Simulation.newGame(ctx.content, seed, areaId));
            LOG.info("Novo jogo: semente={}, área={}", seed, areaId);
            if (ctx.console != null) for (String cmd : options.commands()) ctx.console.run(cmd);
        } else {
            ctx.menu.showMain(!sessao.saveSlots(false).isEmpty());
            Gdx.input.setInputProcessor(ctx.menuInput);
        }
    }

    /**
     * Cria (ou recria) as fontes e as telas no tamanho de texto das opções (RNF-040). A fonte é
     * gerada no tamanho exato, e as telas guardam a fonte com que nasceram: por isso tudo é refeito.
     * Se um menu estava aberto (é de lá que o tamanho muda), ele volta aberto nas opções.
     */
    private void buildUi() {
        boolean reopen = ctx.menu != null && ctx.menu.isOpen(), inGame = ctx.menu != null && ctx.menu.inGame();
        if (ctx.ui != null) ctx.ui.dispose();
        if (ctx.menu != null) ctx.menu.dispose();
        if (font != null) font.dispose();
        if (menuOverlayFont != null) menuOverlayFont.dispose();
        if (menuItemFont != null) menuItemFont.dispose();
        if (titleFont != null) titleFont.dispose();
        if (consoleFont != null) consoleFont.dispose();
        if (ctx.hud != null) ctx.hud.dispose();
        if (tema != null) tema.dispose();
        if (panelTitleFont != null) panelTitleFont.dispose();
        if (panelTitleShadowFont != null) panelTitleShadowFont.dispose();
        fontScale = settings.tamanhoTexto;
        escalaK = etrava.client.ui.Escala.k(Gdx.graphics.getHeight());
        // as telas (Stage) usam fontes geradas em k vezes e reduzidas a 1/k; o HUD no Batch, em pixels, fica no tamanho físico
        // tamanho físico = 19 × altura/720 × tamanho de texto (SPEC-visual §8.2): a letra ocupa a mesma fração da tela em toda resolução
        alturaFonte = Gdx.graphics.getHeight();
        float porAltura = fontScale * Math.max(1f, alturaFonte / 720f);
        font = fonts.text(porAltura / escalaK, escalaK);
        menuOverlayFont = fonts.overlay(porAltura / escalaK, escalaK);
        menuItemFont = fonts.menuItem(porAltura / escalaK, escalaK);
        titleFont = fonts.title(Math.max(1f, alturaFonte / 720f), escalaK);
        panelTitleFont = fonts.panelTitle(porAltura / escalaK, escalaK);
        panelTitleShadowFont = fonts.panelTitleShadow(porAltura / escalaK, escalaK);
        // texto claro sobre metal e couro com sombra de 1 px de arte; papel sem sombra (D-193)
        tema = new etrava.client.ui.Tema(assets.root(), assets.manifest(), font, panelTitleFont, menuOverlayFont, panelTitleShadowFont);
        tema.pele("ferrugem");
        peleAplicada = null;   // tema novo: a próxima área reaplica a pele da região
        ctx.hud = new etrava.client.ui.Hud(tema, font, menuOverlayFont);
        ctx.hud.ui().escala(escalaK);
        if (debug.enabled()) {
            consoleFont = fonts.text(0.75f, escalaK);
            DebugConsole old = ctx.console;
            ctx.console = new DebugConsole(consoleFont, ctx.hud.tema(), comandos::executar);
            if (old != null) old.dispose();
        }

        ctx.ui = new GameUi(tema, font, assets, ctx.content, ctx.texts);
        ctx.ui.onChoice(this::chooseDialogue);
        ctx.ui.onToggleMark(f -> ctx.sim.submit(new Command.MarkFact(f, !ctx.sim.view().markedFacts().contains(f))));
        ctx.ui.onCommand(c -> ctx.sim.submit(c));
        ctx.ui.onMenuPrincipal(() -> { // etapa 8 da demo: do fim da demo ao menu principal
            ctx.menu.showMain(!sessao.saveSlots(false).isEmpty());
            Gdx.input.setInputProcessor(ctx.menuInput);
        });
        ctx.ui.onLoad(name -> {
            String result = sessao.loadGame(name);
            showNotice(result);
            if (!ctx.sim.view().dead()) ctx.ui.closeDeath();
        });
        ctx.menu = new MenuUi(tema, font, menuOverlayFont, titleFont, menuItemFont, assets, ctx.texts, settings, new MenuActions());
        if (capture != null) ctx.menu.fixedStep(1f / 30f); // camadas do menu em passo fixo nas capturas

        ctx.menuInput.clear();
        ctx.menuInput.addProcessor(new MenuKeys());
        ctx.menuInput.addProcessor(ctx.menu.stage());
        gameInput.clear();
        gameInput.addProcessor(new GlobalKeys());
        gameInput.addProcessor(ctx.menu.stage());
        if (ctx.console != null) gameInput.addProcessor(ctx.console.stage());
        gameInput.addProcessor(ctx.ui.stage());
        gameInput.addProcessor(entrada);
        ctx.ui.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        ctx.menu.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        if (ctx.console != null) ctx.console.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        uiDirty = false;

        if (reopen && inGame) {
            ctx.menu.showPause();
            ctx.menu.showOptions(ctx.menu::showPause);
        } else if (reopen) {
            boolean canContinue = !sessao.saveSlots(false).isEmpty();
            ctx.menu.showMain(canContinue);
            ctx.menu.showOptions(() -> ctx.menu.showMain(canContinue));
        }
    }


    /** Vale as opções na hora (RF-383). */
    private void applySettings() {
        Gdx.graphics.setVSync(settings.vsync);
        Gdx.graphics.setForegroundFPS(settings.limiteFps);
        if (settings.telaCheia && !Gdx.graphics.isFullscreen()) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        else if (!settings.telaCheia && Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1280, 720);
        if (settings.tamanhoTexto != fontScale) uiDirty = true; // refeito fora do clique que pediu a mudança
        if (automatico.medindo()) { // medindo: sem nada que segure os quadros
            Gdx.graphics.setVSync(false);
            Gdx.graphics.setForegroundFPS(0);
        }
        if (ctx.scene != null) {
            ctx.scene.postEnabled = settings.posProcessamento;
            ctx.scene.lightingEnabled = settings.luzDinamica;
            ctx.scene.ambienteLigado = settings.detalhesAmbiente;
        }
    }

    // ---------------------------------------------------------------- menus


    /** Etapa 8 da demo: a página de abertura da origem de quem joga (content/origins/*.yaml, {@code opening}). */
    void mostrarAbertura() {
        if (ctx.sim == null) return;
        var origem = ctx.content.origin(ctx.sim.stateWorld().origin);
        ctx.ui.showAbertura(origem.name() != null ? origem.name() : "", origem.aberturaOuVazia());
    }

    private void openPause() {
        sessao.captureThumb();
        ctx.menu.showPause();
    }

    private final class MenuActions implements MenuUi.Actions {
        @Override public void newGame(String name, double pace, String originId) {
            Simulation s = Simulation.newGame(ctx.content, System.nanoTime(), null, pace,
                    originId != null ? originId : etrava.sim.world.World.ORIGEM_PADRAO);
            s.stateWorld().playerName = name == null ? "" : name;
            sessao.startGame(s);
            mostrarAbertura(); // etapa 8 da demo
            LOG.info("Novo jogo: semente={}, nome='{}', ritmo={}", s.view().seed(), name,
                    pace == Simulation.PACE_EXPLORADOR ? "explorador" : pace > Simulation.PACE_NORMAL ? "contemplativo" : "normal");
        }

        @Override public void load(String slot) {
            String name = slot;
            if (name == null) { // "continuar": o save mais recente
                long best = -1;
                for (String n : MenuUi.slotNames(false)) {
                    java.io.File f = sessao.savePath(n).toFile();
                    if (f.exists() && f.lastModified() > best) {
                        best = f.lastModified();
                        name = n;
                    }
                }
                if (name == null) return;
            }
            String result = sessao.loadGame(name);
            showNotice(result);
        }

        @Override public void save(String slot) {
            String result = sessao.saveGame(slot);
            sessao.writeThumb(slot);
            showNotice(result);
            ctx.menu.close();
        }

        @Override public void resume() { ctx.menu.close(); }

        @Override public void toMainMenu() {
            ctx.menu.showMain(!sessao.saveSlots(false).isEmpty());
            Gdx.input.setInputProcessor(ctx.menuInput);
        }

        @Override public void quit() { Gdx.app.exit(); }
        @Override public void settingsChanged() { applySettings(); }
        @Override public List<MenuUi.Slot> slots(boolean forSaving) { return sessao.saveSlots(forSaving); }
        @Override public List<MenuUi.Origem> origens() {
            List<MenuUi.Origem> out = new java.util.ArrayList<>();
            for (var o : ctx.content.origins().values()) {
                String regiao = null;
                for (var l : ctx.content.locations().values()) {
                    if (o.comarcaOuPadrao().equals(l.comarca()) && l.region() != null && ctx.content.regions().containsKey(l.region())) {
                        regiao = ctx.content.regions().get(l.region()).name();
                        break;
                    }
                }
                out.add(new MenuUi.Origem(o.id(), o.name() != null ? o.name() : o.id(),
                        o.description() != null ? o.description() : "", regiao, o.disponivel()));
            }
            // as abertas primeiro, e entre elas a origem padrão (o aprendiz); no mais, a ordem do conteúdo se mantém
            out.sort(java.util.Comparator.<MenuUi.Origem, Boolean>comparing(o -> !o.disponivel())
                    .thenComparing(o -> !etrava.sim.content.OriginDef.PADRAO.equals(o.id())));
            return out;
        }
        @Override public boolean depuracao() { return debug.enabled(); }
        @Override public boolean canSave() {
            return ctx.sim != null && ctx.sim.view().dialogue() == null && ctx.sim.view().trade() == null && !ctx.sim.view().dead()
                    && !ctx.sim.combat().inCombat();
        }
    }

    /** Teclas na tela do menu principal: Esc volta um nível. */
    private final class MenuKeys extends InputAdapter {
        @Override
        public boolean keyDown(int keycode) {
            if (keycode == Input.Keys.ESCAPE) {
                ctx.menu.escape();
                return true;
            }
            return false;
        }
    }

    /** Fundo do menu principal: a ilustração da vila ao entardecer, cobrindo a tela. */
    private void renderMenuScreen(float dt) {
        ScreenUtils.clear(0.05f, 0.04f, 0.04f, 1f);
        Texture bg = assets.texture("ilustracao.menu");
        int sw = Gdx.graphics.getWidth(), sh = Gdx.graphics.getHeight();
        batch.getProjectionMatrix().setToOrtho2D(0, 0, sw, sh);
        batch.begin();
        if (bg != null) {
            float scale = Math.max(sw / (float) bg.getWidth(), sh / (float) bg.getHeight());
            float w = bg.getWidth() * scale, h = bg.getHeight() * scale;
            batch.draw(bg, (sw - w) / 2, (sh - h) / 2, w, h);
        }
        batch.end();
        ctx.hud.ui().cursor(etrava.client.ui.Ui.Tipo.APONTAR);
        audio.music("musica.menu");
        audio.ambience(null, false);
        audio.rain(0, true);                 // D-225: quem saiu na chuva ou perto da forja não leva o som para o menu
        audio.places(java.util.Map.of());
        audio.update(dt);
        ctx.menu.render(dt);
        frame++;
        if (options.screenshot() != null && frame == options.screenshotFrames()) {
            saveScreenshot(options.screenshot());
            Gdx.app.exit();
        }
        if (capture != null) capture.afterFrame();
    }

    @Override
    public void resize(int width, int height) {
        if (width == 0 || height == 0) return;
        ctx.camera.resize(width, height);
        if (ctx.scene != null) ctx.scene.resize(Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        ctx.menu.resize(width, height);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        if (ctx.console != null) ctx.console.resize(width, height);
        ctx.ui.resize(width, height);
        if (height != alturaFonte && height > 0) uiDirty = true; // a fonte é gerada para cada altura de tela
    }

    /** R8-05: a área desenhada no quadro anterior. */
    private String areaDoQuadro;
    /** A pele da região já aplicada ao tema (null = ainda não / voltou ao menu). */
    private String peleAplicada;

    @Override
    public void render() {
        long inicioQuadro = System.nanoTime(); // R8-05 (ET-12): duração do quadro em que a área muda
        float dt = Math.min(Gdx.graphics.getDeltaTime(), MAX_FRAME_TIME);
        if (uiDirty) buildUi();
        automatico.update(dt);
        if (ctx.sim == null || (ctx.menu.isOpen() && !ctx.menu.inGame())) {
            peleAplicada = null;   // saiu do jogo: o menu principal usa a pele própria (MenuUi) e a área reaplica a dela
            renderMenuScreen(dt);
            return;
        }
        WorldView v = ctx.sim.view();
        aplicarPeleDaArea(v.areaId());
        if (!ctx.menu.isOpen()) sessao.playedSeconds += dt;

        if (ctx.paused || ctx.menu.isOpen() || ctx.ui.epilogueOpen() || ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen() || ctx.ui.bancadaOpen()) {
            // mundo parado (pausa, epílogo, caderno, mochila, ficha): só os comandos de mochila valem, sem gastar tempo
            List<SimEvent> events = ctx.sim.stepPaused();
            if (!events.isEmpty()) handleEvents(events);
        } else {
            entrada.pollMovementKeys();
            apres.respiroImpacto -= dt;
            if (apres.pausaImpacto > 0) apres.pausaImpacto -= dt; // D-249: o instante do impacto
            else sessao.accumulator += dt * ctx.timeScale;
            while (sessao.accumulator >= Simulation.DT && apres.pausaImpacto <= 0) {
                atores.capturePrevious(v);
                List<SimEvent> events = ctx.sim.step();
                sessao.accumulator -= (float) Simulation.DT;
                if (!events.isEmpty()) handleEvents(events);
                v = ctx.sim.view();
            }
        }
        apres.conferirBriga();
        v = ctx.sim.view();
        float alpha = ctx.paused ? 1f : Math.min(1f, (float) (sessao.accumulator / Simulation.DT));
        ctx.scene.particulas.limparAmeacas();
        atores.buildDraws(v, alpha);
        ActorDraw player = atores.draws.get(0);
        crashContext = "semente=" + v.seed() + ", " + v.clock().format() + ", área=" + v.areaId();

        ctx.camera.update(dt, player.x, player.y);

        ScreenUtils.clear(0.05f, 0.05f, 0.06f, 1f);
        double hour = v.clock().minuteOfDay() / 60.0
                + (v.clock().tick() % 25) / 25.0 / 60.0; // fração do minuto, para a luz mudar sem degraus
        float animTime = (v.clock().tick() + alpha) / 30f;
        ctx.scene.darkArea = ctx.sim.combat().darkArea();
        var areaEntry = ctx.content.areaEntry(v.areaId());
        ctx.scene.interior = areaEntry != null && areaEntry.interior();
        ctx.scene.playerLight = ctx.sim.combat().lightRadius();
        ctx.scene.playerLamp = ctx.sim.combat().equipped("luz") > 0;
        atualizarClima(v);
        ctx.scene.render(ctx.camera, atores.draws, hour, animTime, v.hasDestination(), v.destinationX(), v.destinationY());
        desenharClima(dt);
        if (!v.areaId().equals(areaDoQuadro)) {
            if (areaDoQuadro != null) LOG.info("ÁREA {} -> {}: quadro da troca {} ms (simulação, carga e primeiro desenho)",
                    areaDoQuadro, v.areaId(), (System.nanoTime() - inicioQuadro) / 1_000_000);
            areaDoQuadro = v.areaId();
        }

        if (ctx.showCollision) drawCollisionOverlay();
        som.updateAudio(v, hour, dt);
        ctx.audio.places(oficios.lugares(v.areaId(), ctx.sim.area().props(), v.playerX(), v.playerY()));   // D-223
        for (var t : oficios.passo(atores.draws, v.playerX(), v.playerY(), dt)) ctx.audio.sfx(t.som(), t.volume(), t.tom());   // D-218
        entrada.updateHover(v);
        entrada.updateCursor(dt);
        drawBalloons(v, dt);
        if (ctx.showHud) drawHud(v);
        if (ctx.massa.ligada()) ctx.ui.render(ctx.massa.sobre(v), ctx.massa.comercio() != null ? ctx.massa.comercio() : ctx.sim.tradeView(), ctx.sim.economy(), dt);
        else ctx.ui.render(v, ctx.sim.tradeView(), ctx.sim.economy(), dt);
        if (ctx.showHud) drawAvisos();
        ctx.menu.render(dt);
        if (ctx.console != null) ctx.console.render(dt);
        automatico.frame();

        frame++;
        if (ctx.console != null) {
            for (String timed : options.timedCommands()) {
                int colon = timed.indexOf(':');
                if (colon > 0 && Integer.parseInt(timed.substring(0, colon)) == frame) ctx.console.run(timed.substring(colon + 1));
            }
        }
        if (options.screenshot() != null && frame == options.screenshotFrames()) {
            saveScreenshot(options.screenshot());
            Gdx.app.exit();
        }
        if (capture != null) capture.afterFrame();
    }

    /** O que o roteiro de capturas pode fazer no jogo (V0). */
    private final class CaptureHost implements etrava.client.debug.CaptureScript.Host {
        @Override public void newGame(long seed, String area) {
            ctx.hud.limparAvisos();   // cada cena do roteiro começa limpa: os avisos da cena anterior não ficam
            sessao.startGame(Simulation.newGame(ctx.content, seed, area));
        }

        @Override public String console(String command) {
            String out = comandos.executar(command);
            if (ctx.console != null && ctx.console.isOpen() && out != null) { // capturas: o que se "digitou" aparece no console aberto
                ctx.console.print("> " + command);
                if (!out.isBlank()) ctx.console.print(out);
            }
            if (out != null && !out.isBlank()) LOG.info("roteiro> {} → {}", command, out.replace('\n', ' '));
            return out;
        }

        @Override public void windowSize(int w, int h) {
            if (Gdx.graphics instanceof com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics g) { // sem moldura nem borda de redimensionar o
                g.setUndecorated(true);                                                       // sistema não encolhe a janela ao monitor
                g.setResizable(false);
            }
            if (Gdx.graphics.getWidth() != w || Gdx.graphics.getHeight() != h) Gdx.graphics.setWindowedMode(w, h);
        }

        @Override public void textScale(float scale) {
            if (settings.tamanhoTexto != scale) {
                settings.tamanhoTexto = scale;
                uiDirty = true;
            }
        }

        @Override public void requestPlayerMask() {
            if (ctx.scene != null) ctx.scene.capturePlayerMask = true;
        }

        @Override public Pixmap playerMask() {
            if (ctx.scene == null) return null;
            Pixmap m = ctx.scene.playerMask;
            ctx.scene.playerMask = null;
            return m;
        }

        @Override public int playerSoloPixels() {
            return ctx.scene == null ? -1 : ctx.scene.playerSoloPixels;
        }

        @Override public Pixmap grabScreen() {
            return Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        }

        @Override public java.util.Map<String, com.badlogic.gdx.scenes.scene2d.Stage> stages() {
            java.util.Map<String, com.badlogic.gdx.scenes.scene2d.Stage> m = new java.util.LinkedHashMap<>();
            m.put("jogo", ctx.ui.stage());
            if (ctx.menu.isOpen()) m.put("menu", ctx.menu.stage());
            return m;
        }

        @Override public int pixelScale() { return ctx.camera.pixelScale(); }
        @Override public String clock() { return ctx.sim == null ? "menu" : ctx.sim.view().clock().format(); }
        @Override public void exit() { Gdx.app.exit(); }
    }

    /** Monta o cenário da área atual (novo jogo, troca de área, jogo carregado). */
    private void handleEvents(List<SimEvent> events) {
        apres.aplicar(events);
    }

    /**
     * F8-02: o tempo do dia na área de fora; interior não tem nada. Antes da cena: o tom vai na luz ambiente
     * ({@code SceneRenderer.climaLuz}). Depois da cena ({@link #desenharClima}): só os traços de chuva.
     */
    private void atualizarClima(WorldView v) {
        ctx.scene.climaLuz = null;
        ctx.scene.chuva = 0;
        ctx.scene.sol = 0;
        var entrada = ctx.content.areaEntry(v.areaId());
        if (entrada != null && entrada.dark()) {   // embaixo da terra não se ouve chuva
            ctx.audio.rain(0, true);
            return;
        }
        int dia = v.clock().day();
        String hoje = etrava.client.render.ClimaTela.tempoDe(ctx.content, v.areaId(), v.seed(), dia, ctx.climaForcado);
        String ontem = ctx.climaForcado != null ? hoje
                : etrava.client.render.ClimaTela.tempoDe(ctx.content, v.areaId(), v.seed(), dia - 1, null);
        ctx.clima.definir(hoje, ontem, v.clock().minuteOfDay());
        float chuva = Math.min(1f, ctx.clima.chuva + 0.35f * ctx.clima.fina);
        ctx.audio.rain((float) Math.sqrt(chuva), !ctx.areaDeFora);   // a fina ainda se ouve
        if (!ctx.areaDeFora) return;
        ctx.scene.climaLuz = ctx.clima.luz();
        ctx.scene.chuva = chuva;
        ctx.scene.sol = "caldris".equals(conjuntoDaArea(v.areaId())) ? ctx.clima.sol : 0;
    }

    private void desenharClima(float dt) {
        if (ctx.areaDeFora) ctx.clima.desenhar(dt, settings.detalhesAmbiente);
    }

    /** "dia N de <mês>, HH:MM" no calendário da cultura da região do jogador (F6-01); sem calendário, o relógio de sempre. */
    private String relogioDoHud(etrava.sim.api.WorldView v) {
        return etrava.client.render.ClimaTela.linhaDoHud(ctx.content, ctx.texts, v.areaId(), v.seed(), v.clock().day(),
                v.clock().hour(), v.clock().minute(), ctx.climaForcado, v.clock().format());
    }

    /** A arte ({@code art:} de regions.yaml) da região do lugar desta área; null se a área não tem lugar ou região. */
    /** U1: a pele da interface da região da área; só troca quando a pele da região muda (o comando {@code pele} vale até lá). */
    private void aplicarPeleDaArea(String areaId) {
        var regiao = etrava.sim.world.Clima.regiaoDaArea(ctx.content, areaId);
        String alvo = regiao == null || regiao.uiPele() == null || regiao.uiPele().isBlank() ? "ferrugem" : regiao.uiPele();
        if (alvo.equals(peleAplicada)) return;
        peleAplicada = alvo;
        if (tema != null) tema.pele(alvo);
    }

    private String conjuntoDaArea(String areaId) {
        var entrada = areaId == null ? null : ctx.content.areaEntry(areaId);
        var lugar = entrada == null || entrada.location() == null ? null : ctx.content.locations().get(entrada.location());
        var regiao = lugar == null || lugar.region() == null ? null : ctx.content.regions().get(lugar.region());
        return regiao == null || regiao.art() == null || regiao.art().isBlank() ? null : regiao.art();
    }

    private void rebuildScene() {
        if (ctx.scene != null) ctx.scene.dispose();
        String conjunto = conjuntoDaArea(ctx.sim.view().areaId());   // F3-01: a arte da região, antes de montar a cena
        if (conjunto != null) assets.trocarConjunto(conjunto);
        var here = ctx.content.areaEntry(ctx.sim.view().areaId());
        ctx.scene = new SceneRenderer(ctx.sim.area(), ctx.content.props(), assets, dayNight,
                here == null || !here.interior() && !here.dark());
        ctx.areaDeFora = here == null || !here.interior() && !here.dark();
        ctx.scene.propState = key -> ctx.sim.view().propState(key);
        ctx.scene.postEnabled = settings.posProcessamento;
        ctx.scene.lightingEnabled = settings.luzDinamica;
        ctx.scene.ambienteLigado = settings.detalhesAmbiente;
        ctx.scene.resize(Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        WorldView v = ctx.sim.view();
        ctx.camera.snapTo(v.playerX(), v.playerY());
        ctx.previous.clear();
        apres.esquecerQuedas();
        atores.capturePrevious(v);
        sessao.accumulator = 0;
    }

    // ---------------------------------------------------------------- salvar e carregar

    private void showNotice(String message) {
        apres.showNotice(message);
    }


    private void drawHud(WorldView v) {
        float dt = Gdx.graphics.getDeltaTime();
        // com painel grande aberto (mochila, ficha, caderno...) o HUD de baixo e do canto não aparece: o painel é o foco
        boolean painel = ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.bancadaOpen() || ctx.ui.notebookOpen() || ctx.ui.mapOpen()
                || ctx.ui.epilogueOpen() || ctx.ui.deathOpen() || ctx.ui.pageOpen() || ctx.menu.isOpen()
                || v.trade() != null || ctx.massa.ligada() && ctx.massa.comercio() != null
                || ctx.apres.viagemNaEstrada(); // R1-07: na estrada a tela de viagem é o foco, sem HUD por baixo
        ctx.hud.inicio(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), escalaK);
        if (!painel) {
            ctx.hud.perigo((float) v.health(), (float) ctx.sim.combat().maxHealth(), dt);
            String estado = (v.hunger() >= etrava.sim.economy.Economy.HUNGRY ? ctx.texts.get(v.hunger()
                    >= etrava.sim.economy.Economy.STARVING ? "fome.faminto" : "fome.com_fome") : "")
                    + (ctx.sim.economy().overloaded() ? (v.hunger() >= etrava.sim.economy.Economy.HUNGRY ? " · " : "") + ctx.texts.get("hud.carga") : "")
                    + (ctx.paused ? (estadoVazio(v) ? "" : " · ") + "pausado" : "");
            String depuracao = !debug.panelVisible() ? null : String.format(Locale.ROOT,
                    "FPS %d   pos (%.1f, %.1f)   semente %d   vel x%.1f   zoom %d   F1 console   F3 esconde",
                    Gdx.graphics.getFramesPerSecond(), v.playerX(), v.playerY(), v.seed(), ctx.timeScale, ctx.camera.pixelScale());
            ctx.hud.topo(relogioDoHud(v), v.clock().minuteOfDay(), etrava.client.render.ClimaTela.tempoDe(ctx.content,
                    v.areaId(), v.seed(), v.clock().day(), ctx.climaForcado), ctx.ui.dinheiro(v), estado, depuracao);
            var sinal = etrava.client.ui.Sinal.de(ctx.content, v, "player");
            if (sinal != null) ctx.hud.sinal(sinal.icone(), ctx.texts.get("aflicao." + sinal.tag())); // S3
            ctx.hud.rotina(etrava.client.ui.Rotina.linhasDoHud(ctx.content, ctx.sim.stateWorld(), ctx.texts)); // F4-07
            if ((v.dialogue() == null || v.dialogue().cena()) && v.trade() == null) { // a conversa e o comércio ocupam o pé da tela; a cena de grupo não
                Combat c = ctx.sim.combat();
                double st = v.stamina();
                ctx.hud.acao(etrava.client.ui.Hud.GOLPE, 0, 0, st < Combat.ATTACK_COST, (int) Combat.ATTACK_COST);
                acaoComRecarga(etrava.client.ui.Hud.PESADO, Combat.HEAVY, Combat.HEAVY_COOLDOWN, Combat.HEAVY_COST, st);
                acaoComRecarga(etrava.client.ui.Hud.EMPURRAO, Combat.PUSH, Combat.PUSH_COOLDOWN, Combat.PUSH_COST, st);
                ctx.hud.acao(etrava.client.ui.Hud.ESQUIVA, 0, 0, st < Combat.DODGE_COST, (int) Combat.DODGE_COST);
                maoNoHud(v, c);
                // os encaixes de luta só sobem quando há com quem lutar (e desacordado não luta)
                boolean emLuta = v.enemies().stream().anyMatch(e -> !EnemyState.DOWN.equals(e.state));
                ctx.hud.barraDeAcao((float) v.health(), (float) c.maxHealth(), (float) st, (float) c.maxStamina(), emLuta, dt);
                drawGrupo(v);
            }
        }
        ctx.hud.fim();
    }

    /** D-250: na briga, o encaixe do golpe mostra o que está na mão e a tecla X diz se saca ou guarda. */
    private void maoNoHud(WorldView v, Combat c) {
        if (!c.emBriga()) {
            ctx.hud.mao(false, null, null);
            return;
        }
        var item = c.naMao() == null ? null : ctx.content.items().get(c.naMao());
        String x = v.equipment().get("mainHand") == null ? null
                : ctx.texts.get(etrava.client.app.Briga.armaNaMao(v, c) ? "briga.guardar" : "briga.sacar");
        ctx.hud.mao(true, item == null ? null : ctx.assets.sprite(item.iconId()).region(), x);
    }

    /**
     * R4-07: o grupo no canto de baixo à esquerda: retrato pequeno e barra de vida de cada
     * aliado (cinza quando caído). Sem grupo, não desenha nada. Dentro da passada do HUD (unidades da tela virtual).
     */
    private void drawGrupo(WorldView v) {
        if (v.party().isEmpty()) return;
        var tema = ctx.hud.tema();
        int s = Math.max(1, Math.round(font.getLineHeight() / 28f));
        float bh = 12 * s, gap = 4 * s, lh = font.getLineHeight();
        int[] pad = tema.pad("ui.couro");
        float retrato = 2 * bh + gap;
        float bw = Math.min(220f * s, Math.max(120f, Math.round(lh * 7))) * 0.7f;
        float pw = pad[0] + pad[1] + retrato + 4 * s + bw, ph = pad[2] + pad[3] + retrato;
        float x = 8, y = 8;   // U3: o canto de baixo à esquerda ficou livre (vida e fôlego são os frascos do centro)
        for (String id : v.party()) {
            boolean caido = !"de_pe".equals(v.allyState(id));
            var npc = ctx.content.npcs().get(id);
            var ficha = npc == null || npc.companion() == null ? null : ctx.content.allies().get(npc.companion().combat());
            float frac = ficha == null || ficha.health() <= 0 ? 0f : (float) Math.max(0, Math.min(1, v.allyHealth(id) / ficha.health()));
            tema.peca("ui.couro").draw(batch, x, y, pw, ph);
            float rx = x + pad[0], ry = y + pad[3];
            tema.peca("ui.moldura_retrato").draw(batch, rx, ry, retrato, retrato);
            String idRetrato = npc == null || npc.portrait() == null || npc.portrait().isEmpty() ? "retrato." + id : npc.portrait();
            var tex = ctx.assets.portrait(idRetrato);
            if (caido) batch.setColor(0.55f, 0.55f, 0.55f, 1f);
            float in = 2 * s;
            batch.draw(tex, rx + in, ry + in, retrato - 2 * in, retrato - 2 * in);
            batch.setColor(1, 1, 1, 1);
            float bx = rx + retrato + 4 * s, by = y + pad[3] + (retrato - bh) / 2f;
            tema.peca("ui.barra_fundo").draw(batch, bx, by, bw, bh);
            float e = 3 * s, fw = (bw - 2 * e) * (caido ? 1f : frac);   // caída: a barra inteira, cinza
            if (caido) {   // cinza de verdade (a barra de vida é vermelha: tingir não tira o vermelho)
                batch.setColor(0.52f, 0.5f, 0.48f, 1f);
                batch.draw(whitePx, bx + e, by + e, fw, bh - 2 * e);
                batch.setColor(1, 1, 1, 1);
            } else if (frac > 0f) tema.peca("ui.barra_vida").draw(batch, bx + e, by + e, Math.max(4f, fw), bh - 2 * e);
            y += ph + 4;
        }
    }

    /** Os bilhetes de aviso ficam por cima de tudo (painéis inclusive), no alto à direita. */
    private void drawAvisos() {
        ctx.hud.inicio(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), escalaK);
        if (ctx.chegadaT > 0) {
            ctx.hud.chegada(ctx.chegadaNome, Math.min(1f, ctx.chegadaT / (ctx.CHEGADA * 0.7f)));
            ctx.chegadaT -= Math.min(Gdx.graphics.getDeltaTime(), 0.05f); // o primeiro quadro da área nova é longo
        }
        ctx.hud.avisos(Gdx.graphics.getDeltaTime());
        ctx.hud.fim();
    }

    /** Sem fome nem carga pesada a mostrar (o texto de estado do HUD começaria só com "pausado"). */
    private boolean estadoVazio(WorldView v) {
        return v.hunger() < etrava.sim.economy.Economy.HUNGRY && !ctx.sim.economy().overloaded();
    }

    /** Nomes dos itens, separados por vírgula ("nada" se vazio). */
    private String itemNames(List<String> ids) {
        if (ids.isEmpty()) return ctx.texts.get("encaixe.vazio");
        List<String> names = new ArrayList<>();
        for (String id : ids) {
            var def = ctx.content.items().get(id);
            names.add(def != null ? def.displayName() : id);
        }
        return String.join(", ", names);
    }

    /**
     * Combate na tela: vida e fôlego do jogador, recargas das habilidades, barrinha de
     * vida sobre os inimigos à vista (que acende quando o golpe deles vem) e os números de dano.
     */
    private void drawCombatOverlay(WorldView v, float quadro) {
        float dt = apres.pausaImpacto > 0 ? 0 : quadro; // D-249: o golpe também para no meio do gesto
        for (var it = apres.recuos.values().iterator(); it.hasNext(); ) if ((it.next()[2] -= dt) <= 0) it.remove();
        apres.flashes.replaceAll((k, t) -> t - dt);
        apres.flashes.values().removeIf(t -> t <= 0);
        apres.strikes.replaceAll((k, t) -> t - dt);
        apres.strikes.values().removeIf(t -> t <= 0);
        // inimigos: vida, e o aviso do golpe (pelo Hud, na mesma passada dos balões, que ficam por cima)
        double light = ctx.sim.combat().lightRadius();
        ActorDraw me = atores.draws.get(0);
        apres.apanharam.replaceAll((k, t) -> t - dt);
        apres.apanharam.values().removeIf(t -> t <= 0);
        int hostis = 0;
        for (EnemyState e : v.enemies()) {
            ActorDraw d = drawOf(e.id);
            if (d != null && e.hostile() && Math.hypot(d.x - me.x, d.y - me.y) <= light && headAnchor(d)) hostis++;
        }
        String alvo = ctx.sim.stateWorld().attackTarget;
        // D-250: as barras finas primeiro, as placas inteiras por cima delas; o caído não tem nenhuma das duas
        for (int volta = 0; volta < 2; volta++) for (EnemyState e : v.enemies()) {
            ActorDraw d = drawOf(e.id);
            var def = ctx.content.enemies().get(e.type);
            if (d == null || def == null || EnemyState.DOWN.equals(e.state) || Math.hypot(d.x - me.x, d.y - me.y) > light) continue;
            boolean inteira = def.lidera() && e.hostile() || etrava.client.app.Briga.placaInteira(hostis, e.id.equals(alvo),
                    e.id.equals(entrada.hoverEnemy), apres.apanharam.containsKey(e.id)); // D-252: quem puxa o bando se vê sempre
            if (inteira != (volta == 1)) continue;
            ctx.camera.worldPxToScreen(IsoProjection.sx(d.x, d.y), IsoProjection.sy(d.x, d.y, 0) + 108, px);
            float frac = (float) Math.max(0, e.health / def.health());
            boolean windup = EnemyState.WINDUP.equals(e.state);
            boolean meek = !e.hostile();
            String nome = def.displayName() + (EnemyState.SURRENDERED.equals(e.state) ? " " + ctx.texts.get("combate.rendido_rotulo") : "");
            int estado = windup ? 1 : meek ? 2 : EnemyState.GUARD.equals(e.state) ? 3 : 0;
            if (inteira) ctx.hud.barraInimigo(px[0], px[1], nome, frac, estado); // U3: a placa já leva o nome
            else ctx.hud.barraFina(px[0], px[1], frac, estado);
        }
        // números de dano
        for (int i = apres.floaters.size() - 1; i >= 0; i--) {
            Object[] f = apres.floaters.get(i);
            f[2] = (float) f[2] - dt;
            if ((float) f[2] <= 0) {
                apres.floaters.remove(i);
                continue;
            }
            ActorDraw d = drawOf((String) f[0]);
            if (d == null) continue;
            float rise = (1.1f - (float) f[2]) * 30;
            // U3: o número nasce sobre a placa do inimigo (que fica a 108 px de arte do chão), um pouco à direita; palavra, que é larga, nasce acima do nome
            boolean inimigo = (int) f[3] != 0;
            ctx.camera.worldPxToScreen(IsoProjection.sx(d.x, d.y), IsoProjection.sy(d.x, d.y, 0) + (inimigo ? 108 : 92), px);
            ctx.hud.numero(px[0] + (inimigo ? 30 * escalaK : 0), px[1] + (inimigo ? (((String) f[1]).length() > 3 ? 44 : 26) * escalaK : 0) + rise * escalaK, (String) f[1], (int) f[3] == 0, (boolean) f[4], (float) f[2]);
        }
    }

    /** U3: o encaixe de uma habilidade com recarga: a fração que falta, os segundos (arredondados para cima) e o fôlego. */
    private void acaoComRecarga(int encaixe, String ability, double recargaSeg, double custo, double folego) {
        long ticks = ctx.sim.combat().cooldownLeft(ability);
        float frac = ticks <= 0 ? 0f : (float) (ticks / (recargaSeg * etrava.sim.time.GameClock.TICKS_PER_SECOND));
        int seg = (int) ((ticks + etrava.sim.time.GameClock.TICKS_PER_SECOND - 1) / etrava.sim.time.GameClock.TICKS_PER_SECOND);
        ctx.hud.acao(encaixe, frac, seg, folego < custo, (int) custo);
    }

    // ---------------------------------------------------------------- NPCs: apontar, falar, legendas

    private void drawBalloons(WorldView v, float dt) {
        ctx.hud.inicio(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), escalaK);
        drawCombatOverlay(v, dt); // barras e números primeiro: os balões e rótulos vêm por cima
        for (int i = ctx.balloons.size() - 1; i >= 0; i--) {
            Object[] b = ctx.balloons.get(i);
            b[2] = (float) b[2] - dt;
            if ((float) b[2] <= 0) {
                ctx.balloons.remove(i);
                continue;
            }
            ActorDraw who = drawOf((String) b[0]);
            if (who != null && headAnchor(who)) ctx.hud.balao(px[0], px[1], (String) b[1], Math.min(1f, (float) b[2] / 0.4f));
        }
        DialogueView cena = v.dialogue(); // F4-08: cena de grupo: o balão fica sobre quem fala; "…" na pausa
        if (cena != null && cena.cena() && cena.speakerId() != null) {
            ActorDraw quem = drawOf(cena.speakerId());
            String fala = cena.text() == null || cena.text().isBlank() ? ctx.texts.get("cena.pausa") : cena.text();
            if (quem != null && headAnchor(quem)) ctx.hud.balao(px[0], px[1], fala, 1f);
        }
        if (entrada.hoverBancada != null) {
            ActorDraw prop = new ActorDraw();
            var pos = entrada.posicaoBancada();
            prop.x = pos[0];
            prop.y = pos[1];
            if (headAnchor(prop)) ctx.hud.rotulo(px[0], px[1], ctx.texts.get("bancada.titulo"), 1f);
        }
        if (entrada.hoverBicho != null && drawOf(entrada.hoverBicho) != null) {   // D-215
            ActorDraw d = drawOf(entrada.hoverBicho);
            String tipo = atores.fauna.carinho(d.id);
            ctx.camera.worldPxToScreen(IsoProjection.sx(d.x, d.y), IsoProjection.sy(d.x, d.y, 0) + 58, px);
            if (tipo != null) ctx.hud.rotulo(px[0], px[1], ctx.texts.get("bicho.nome." + tipo), 1f);
        }
        if (entrada.hoverNpc != null && drawOf(entrada.hoverNpc) != null && ctx.balloons.stream().noneMatch(b -> b[0].equals(entrada.hoverNpc))) {
            var def = ctx.content.npcs().get(entrada.hoverNpc);
            if (headAnchor(drawOf(entrada.hoverNpc))) {
                String nome = def != null ? def.displayName() : entrada.hoverNpc;
                var sinal = etrava.client.ui.Sinal.de(ctx.content, v, entrada.hoverNpc);
                ctx.hud.rotulo(px[0], px[1], sinal == null ? nome : nome + " · " + ctx.texts.get("aflicao." + sinal.tag()), 1f);
            }
        }
        if (v.dialogue() == null && v.trade() == null) placasDeSaida(v);
        if (entrada.hoverExit != null) {
            var p = ctx.sim.area().spots().get(entrada.hoverExit.spot());
            var to = ctx.content.areaEntry(entrada.hoverExit.to());
            var entry = ctx.content.areaEntry(ctx.sim.view().areaId());
            ActorDraw spot = new ActorDraw();
            spot.x = p.x();
            spot.y = p.y();
            String where = to != null ? to.displayName() : entrada.hoverExit.to();
            boolean leaving = entry != null && entry.interior() || to != null && !to.interior() && !"estrutura".equals(entrada.hoverExit.to());
            var casa = ctx.content.casaDaPorta(v.areaId(), entrada.hoverExit.spot()); // D-239: numa casa de gente se bate
            if (headAnchor(spot)) ctx.hud.rotulo(px[0], px[1], casa != null ? ctx.texts.get("porta.bater", casa.nome())
                    : ctx.texts.get(leaving ? "porta.ir" : "porta.entrar", where), 1f);
        }
        // D-227: com Alt, o nome do que há em volta para examinar; sem Alt, só o do que está sob o cursor. O já visto fica apagado
        boolean alt = ctx.mostrarNomes || Gdx.input.isKeyPressed(Input.Keys.ALT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.ALT_RIGHT);
        if (v.dialogue() == null && v.trade() == null) for (var d : ctx.content.details(v.areaId())) {
            boolean aponta = d == entrada.hoverDetalhe;
            double[] p = d.ponto(ctx.sim.area());
            if (!aponta && (!alt || Math.hypot(p[0] - v.playerX(), p[1] - v.playerY()) > 11)) continue;
            ctx.camera.worldPxToScreen(IsoProjection.sx(p[0], p[1]), IsoProjection.sy(p[0], p[1], 0) + 58, px);
            ctx.hud.rotulo(px[0], px[1], d.name(), aponta ? 1f : ctx.sim.stateWorld().flags.getOrDefault(d.marca(), false) ? 0.45f : 0.9f);
        }
        // D-250: o caído e o que dá para agarrar dizem o nome quando apontados (ou com Alt)
        for (EnemyState e : v.enemies()) {
            if (!EnemyState.DOWN.equals(e.state) || !alt && !e.id.equals(entrada.hoverEnemy)) continue;
            var def = ctx.content.enemies().get(e.type);
            ctx.camera.worldPxToScreen(IsoProjection.sx(e.x, e.y), IsoProjection.sy(e.x, e.y, 0) + 60, px);
            ctx.hud.rotulo(px[0], px[1], (def != null ? def.displayName() : e.type) + " " + ctx.texts.get("combate.caido_rotulo"), 1f);
        }
        for (var o : v.improvisos()) {
            if (!alt && !o.id().equals(entrada.hoverObjeto)) continue;
            var item = ctx.content.items().get(o.item());
            ctx.camera.worldPxToScreen(IsoProjection.sx(o.x(), o.y()), IsoProjection.sy(o.x(), o.y(), 0) + 44, px);
            ctx.hud.rotulo(px[0], px[1], item != null ? item.displayName() : o.item(), 1f);
        }
        if (entrada.hoverContainer != null) {
            var c = ctx.content.containers().get(entrada.hoverContainer);
            double[] p = ctx.sim.economy().containerPoint(c);
            if (p != null) {
                ActorDraw spot = new ActorDraw();
                spot.x = p[0];
                spot.y = p[1];
                if (headAnchor(spot)) ctx.hud.rotulo(px[0], px[1], c.displayName(), 1f);
            }
        }
        ctx.hud.fim();
    }

    /** Põe em {@code px} o ponto da tela logo acima da cabeça de quem está em {@code who}; false se está fora da tela. */
    /** Perto de uma saída pela beira, o nome do lugar aparece do lado da tela para onde ela leva. */
    private void placasDeSaida(WorldView v) {
        var eu = atores.draws.isEmpty() ? null : atores.draws.get(0);
        if (eu == null) return;
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        for (var exit : ctx.sim.openExits()) {
            var saida = entrada.passagem(exit.spot());
            if (saida == null || entrada.hoverExit != null && entrada.hoverExit.spot().equals(exit.spot())) continue;
            var p = ctx.sim.area().spots().get(exit.spot());
            double d = Math.hypot(p.x() - eu.x, p.y() - eu.y);
            var to = ctx.content.areaEntry(exit.to());
            if (d > 12 || to == null) continue;
            double x = p.x() + saida.rumoX() * 2, y = p.y() + saida.rumoY() * 2;
            ctx.camera.worldPxToScreen(IsoProjection.sx(x, y), IsoProjection.sy(x, y, 0), px);
            ctx.hud.rotulo(Math.max(w * 0.12f, Math.min(w * 0.88f, px[0])), Math.max(h * 0.2f, Math.min(h * 0.82f, px[1])),
                    to.place() != null ? to.place() : to.displayName(), (float) Math.min(1, (12 - d) / 4));
        }
    }

    private boolean headAnchor(ActorDraw who) {
        ctx.camera.worldPxToScreen(IsoProjection.sx(who.x, who.y), IsoProjection.sy(who.x, who.y, 0) + 122, px);
        return px[0] > -40 && px[0] < Gdx.graphics.getWidth() + 40 && px[1] > -40 && px[1] < Gdx.graphics.getHeight() + 40;
    }

    private ActorDraw drawOf(String id) {
        for (ActorDraw d : atores.draws) if (id.equals(d.id)) return d;
        if (id.startsWith("porta:")) { // D-239: a voz atrás da porta de uma casa
            var casa = ctx.content.casas().get(id.substring(6));
            if (casa == null || !casa.areaDaPorta().equals(ctx.sim.view().areaId())) return null;
            var p = ctx.sim.area().spots().get(casa.pontoDaPorta());
            ActorDraw d = new ActorDraw();
            d.x = p.x();
            d.y = p.y();
            return d;
        }
        return null;
    }

    /** Opção do diálogo: primeiro as escolhas do NPC, depois "perguntar sobre" os fatos marcados. */
    private void chooseDialogue(int index) {
        audio.ui("sfx.ui.clique");
        DialogueView d = ctx.sim.view().dialogue();
        if (d == null || index < 0) return;
        if (d.choices().isEmpty()) {
            if (index == 0) ctx.sim.submit(new Command.Advance());
        } else if (index < d.choices().size()) {
            ctx.sim.submit(new Command.Choose(index));
        } else if (index - d.choices().size() < ctx.ui.askFacts().size()) {
            ctx.sim.submit(new Command.AskAbout(ctx.ui.askFacts().get(index - d.choices().size())));
        }
    }

    /** Depuração: pinta de vermelho as células onde não se anda. */
    private void drawCollisionOverlay() {
        NavGrid nav = ctx.sim.nav();
        float[] b = ctx.camera.visibleBounds();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(ctx.camera.combined());
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.9f, 0.15f, 0.1f, 0.35f);
        double s = NavGrid.CELL_SIZE;
        for (int cy = 0; cy < nav.height(); cy++) {
            for (int cx = 0; cx < nav.width(); cx++) {
                if (!nav.isBlocked(cx, cy)) continue;
                double x = cx * s, y = cy * s;
                float px = IsoProjection.sx(x, y), py = IsoProjection.sy(x, y, 0);
                if (px < b[0] - 64 || px > b[2] + 64 || py < b[1] - 64 || py > b[3] + 64) continue;
                float x2 = IsoProjection.sx(x + s, y), y2 = IsoProjection.sy(x + s, y, 0);
                float x3 = IsoProjection.sx(x + s, y + s), y3 = IsoProjection.sy(x + s, y + s, 0);
                float x4 = IsoProjection.sx(x, y + s), y4 = IsoProjection.sy(x, y + s, 0);
                shapes.triangle(px, py, x2, y2, x3, y3);
                shapes.triangle(px, py, x3, y3, x4, y4);
            }
        }
        shapes.end();
    }

    // ---------------------------------------------------------------- entrada

    /** Teclas que valem mesmo com o console aberto. */
    private final class GlobalKeys extends InputAdapter {
        @Override
        public boolean keyDown(int keycode) {
            switch (keycode) {
                case Input.Keys.F1 -> {
                    if (ctx.console == null) return false; // fora do modo de depuração, F1 não faz nada
                    ctx.console.toggle();
                    return true;
                }
                case Input.Keys.F3 -> {
                    return debug.keyDown(keycode);
                }
                case Input.Keys.ESCAPE -> {
                    if (ctx.menu.isOpen()) ctx.menu.escape();
                    else if (ctx.console != null && ctx.console.isOpen()) ctx.console.toggle();
                    else if (ctx.ui.deathOpen()) return true; // só sai carregando um jogo
                    else if (apres.escViagem()) return true; // R1-07: fecha o painel de viagem sem viajar
                    else if (ctx.ui.epilogueOpen()) ctx.ui.closeEpilogue();
                    else if (ctx.sim.view().dialogue() != null) ctx.sim.submit(new Command.LeaveDialogue());
                    else if (ctx.sim.view().trade() != null) ctx.sim.submit(new Command.CloseTrade());
                    else if (ctx.ui.closeWindows()) return true;
                    else if (ctx.ui.notebookOpen()) ctx.ui.closeNotebook();
                    else openPause();
                    return true;
                }
                case Input.Keys.F5 -> {
                    sessao.captureThumb();
                    showNotice(sessao.saveGame("rapido"));
                    sessao.writeThumb("rapido");
                    return true;
                }
                case Input.Keys.F9 -> {
                    showNotice(sessao.loadGame("rapido"));
                    return true;
                }
                case Input.Keys.F12 -> {
                    String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
                    saveScreenshot(UserDirs.screenshots().resolve("etrava-" + stamp + ".png"));
                    return true;
                }
                default -> {
                    return false;
                }
            }
        }
    }

    // ---------------------------------------------------------------- captura

    private void saveScreenshot(Path file) {
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        Pixmap pixmap = Pixmap.createFromFrameBuffer(0, 0, w, h);
        ByteBuffer pixels = pixmap.getPixels();
        for (int i = 3; i < w * h * 4; i += 4) pixels.put(i, (byte) 0xFF); // imagem opaca
        try {
            PixmapIO.writePNG(new FileHandle(file.toFile()), pixmap, Deflater.DEFAULT_COMPRESSION, true);
            LOG.info("Captura salva em {}", file);
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível salvar a captura em {}: {}", file, e.getMessage());
        } finally {
            pixmap.dispose();
        }
    }

    @Override
    public void dispose() {
        if (ctx.scene != null) ctx.scene.dispose();
        ctx.clima.dispose();
        ctx.ui.dispose();
        whitePx.dispose();
        assets.dispose();
        shapes.dispose();
        batch.dispose();
        font.dispose();
        if (ctx.hud != null) ctx.hud.dispose();
        if (tema != null) tema.dispose();
        if (panelTitleFont != null) panelTitleFont.dispose();
        if (panelTitleShadowFont != null) panelTitleShadowFont.dispose();
        titleFont.dispose();
        if (menuOverlayFont != null) menuOverlayFont.dispose();
        if (menuItemFont != null) menuItemFont.dispose();
        if (consoleFont != null) consoleFont.dispose();
        if (audio != null) audio.dispose();
        if (ctx.menu != null) ctx.menu.dispose();
        sessao.dispose();
        if (ctx.console != null) ctx.console.dispose();
    }
}
