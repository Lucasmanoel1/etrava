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
    private Assets assets;
    /** Roupa e chapéu do jogador → folha e camada (V2, assets/config/jogador.yaml). */
    private etrava.client.render.Vestimenta vestimenta;
    /** V3: o golpe pela arma (assets/config/animacoes.yaml). */
    private etrava.client.render.Animacoes animacoesCfg;
    private DayNight dayNight;
    private etrava.client.debug.DebugMode debug;
    /** Roteiro de capturas em andamento ({@code --roteiro}), ou null. */
    private etrava.client.debug.CaptureScript capture;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private etrava.client.ui.Fonts fonts;
    /** Texto das telas de papel. */
    private BitmapFont font, titleFont, consoleFont, panelTitleFont;
    /** O tema da interface, um só para as telas, o menu e o HUD (uma cópia das texturas). */
    private etrava.client.ui.Tema tema;
    private float fontScale;
    private int alturaFonte;
    /** Escala inteira da interface ({@link etrava.client.ui.Escala}); muda quando a janela cruza um múltiplo de 540 de altura. */
    private int escalaK = 1;
    /** Texto claro sobre a ilustração do menu (Stage, na escala da interface). */
    private BitmapFont menuOverlayFont;
    /** As opções pediram outro tamanho de texto: as telas são refeitas no começo do próximo quadro. */
    private boolean uiDirty;
    /** Tempo real de jogo desta partida, em segundos (vai no cabeçalho do save). */
    private double playedSeconds;
    /** Quem está no meio de um golpe → segundos que faltam da animação. */
    private final Map<String, Float> strikes = new HashMap<>();
    private static final float STRIKE_TIME = 0.32f;
    private Bot bot;
    private Bench bench;

    private float accumulator;
    private boolean paused;
    private double lastDirX, lastDirY;
    private long lastDragTick = -1;
    private int frame;
    private final double[] worldPoint = new double[2];
    private final InputMultiplexer gameInput = new InputMultiplexer();
    private final Map<String, Texture> thumbs = new HashMap<>();
    private Pixmap thumbPending;
    private Settings settings;
    private etrava.client.audio.AudioPlayer audio;
    /** Metros andados desde o último passo (som de passos por superfície, RF-402). */
    private double stepMeters;
    private double lastPlayerX = Double.NaN, lastPlayerY = Double.NaN;
    private Texture whitePx;
    private final float[] px = new float[2];
    private String hoverNpc;
    /** Contêiner sob o cursor (quando não há NPC), ou null. */
    private String hoverContainer;
    /** Porta ou passagem sob o cursor (saída de área, D-064). */
    private etrava.sim.content.ContentDb.Exit hoverExit;
    /** Inimigo sob o cursor, ou null. */
    private String hoverEnemy;
    /** O botão está apertado sobre um inimigo: continua atacando até soltar (RF-220). */
    private boolean attacking;
    /** Números de dano subindo da cabeça de quem apanhou: {id, texto, segundos, cor (0 = jogador)}. */
    private final List<Object[]> floaters = new ArrayList<>();
    /** Personagem → segundos de lampejo depois de um golpe. */
    private final Map<String, Float> flashes = new HashMap<>();
    /** Segundos de ampulheta no cursor depois de salvar, carregar ou deixar o tempo passar. */
    private float esperaT;
    private final com.badlogic.gdx.math.Vector2 mouseTmp = new com.badlogic.gdx.math.Vector2();
    private int autosaveCount;
    private final List<ActorDraw> draws = new ArrayList<>();
    /** V3: o último golpe de cada um foi o pesado (escolhe a animação do golpe). */
    private final Map<String, Boolean> pesados = new HashMap<>();
    /** V3: o último desenho de cada inimigo, para deixar o corpo no chão quando ele é abatido. */
    private final Map<String, ActorDraw> ultimoInimigo = new HashMap<>();
    /** V3: corpos no chão (só apresentação): o desenho, o tempo desde a queda e quanto dura. */
    private final List<Object[]> corpos = new ArrayList<>();
    private static final float CORPO_DURA = 25f, QUEDA = 0.6f;
    /** V3: inimigos que estão armando o golpe (o brilho do aviso sai uma vez, no começo). */
    private final java.util.Set<String> armandoAntes = new java.util.HashSet<>();
    /** V3: o jogador acabou de perder e vai se levantar quando a página da derrota fechar. */
    private boolean levantarPendente;
    private float levantarT = -1f;
    /** Por personagem: última posição desenhada, metros andados e velocidade suavizada. */
    private final java.util.Map<String, double[]> motion = new java.util.HashMap<>();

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
        vestimenta = etrava.client.render.Vestimenta.carregar(options.assetsDir());
        animacoesCfg = etrava.client.render.Animacoes.carregar(options.assetsDir());
        assets.preloadSprites();
        settings = Settings.load();
        audio = new etrava.client.audio.AudioPlayer(options.assetsDir(), assets.manifest(), settings);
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
        if (options.bench() > 0) bench = new Bench();
        applySettings();
        ctx.timeScale = options.speed();
        if (options.bot() > 0) bot = new Bot();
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
            startGame(Simulation.newGame(ctx.content, seed, areaId));
            LOG.info("Novo jogo: semente={}, área={}", seed, areaId);
            if (ctx.console != null) for (String cmd : options.commands()) ctx.console.run(cmd);
        } else {
            ctx.menu.showMain(!saveSlots(false).isEmpty());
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
        if (titleFont != null) titleFont.dispose();
        if (consoleFont != null) consoleFont.dispose();
        if (ctx.hud != null) ctx.hud.dispose();
        if (tema != null) tema.dispose();
        if (panelTitleFont != null) panelTitleFont.dispose();
        fontScale = settings.tamanhoTexto;
        escalaK = etrava.client.ui.Escala.k(Gdx.graphics.getHeight());
        // as telas (Stage) usam fontes geradas em k vezes e reduzidas a 1/k; o HUD no Batch, em pixels, fica no tamanho físico
        // tamanho físico = 19 × altura/720 × tamanho de texto (SPEC-visual §8.2): a letra ocupa a mesma fração da tela em toda resolução
        alturaFonte = Gdx.graphics.getHeight();
        float porAltura = fontScale * Math.max(1f, alturaFonte / 720f);
        font = fonts.text(porAltura / escalaK, escalaK);
        menuOverlayFont = fonts.overlay(porAltura / escalaK, escalaK);
        titleFont = fonts.title(Math.max(1f, alturaFonte / 720f), escalaK);
        panelTitleFont = fonts.panelTitle(porAltura / escalaK, escalaK);
        tema = new etrava.client.ui.Tema(assets.root(), assets.manifest(), font, panelTitleFont);
        ctx.hud = new etrava.client.ui.Hud(tema, font, menuOverlayFont);
        ctx.hud.ui().escala(escalaK);
        if (debug.enabled()) {
            consoleFont = fonts.text(0.75f, escalaK);
            DebugConsole old = ctx.console;
            ctx.console = new DebugConsole(consoleFont, ctx.hud.tema(), this::runConsoleCommand);
            if (old != null) old.dispose();
        }

        ctx.ui = new GameUi(tema, font, assets, ctx.content, ctx.texts);
        ctx.ui.onChoice(this::chooseDialogue);
        ctx.ui.onToggleMark(f -> ctx.sim.submit(new Command.MarkFact(f, !ctx.sim.view().markedFacts().contains(f))));
        ctx.ui.onCommand(c -> ctx.sim.submit(c));
        ctx.ui.onLoad(name -> {
            String result = loadGame(name);
            showNotice(result);
            if (!ctx.sim.view().dead()) ctx.ui.closeDeath();
        });
        ctx.menu = new MenuUi(tema, font, menuOverlayFont, titleFont, assets, ctx.texts, settings, new MenuActions());
        if (capture != null) ctx.menu.fixedStep(1f / 30f); // camadas do menu em passo fixo nas capturas

        ctx.menuInput.clear();
        ctx.menuInput.addProcessor(new MenuKeys());
        ctx.menuInput.addProcessor(ctx.menu.stage());
        gameInput.clear();
        gameInput.addProcessor(new GlobalKeys());
        gameInput.addProcessor(ctx.menu.stage());
        if (ctx.console != null) gameInput.addProcessor(ctx.console.stage());
        gameInput.addProcessor(ctx.ui.stage());
        gameInput.addProcessor(new GameInput());
        ctx.ui.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        ctx.menu.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        if (ctx.console != null) ctx.console.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        uiDirty = false;

        if (reopen && inGame) {
            ctx.menu.showPause();
            ctx.menu.showOptions(ctx.menu::showPause);
        } else if (reopen) {
            boolean canContinue = !saveSlots(false).isEmpty();
            ctx.menu.showMain(canContinue);
            ctx.menu.showOptions(() -> ctx.menu.showMain(canContinue));
        }
    }

    /** Põe uma simulação em jogo (novo jogo ou carregado) e fecha os menus. */
    private void startGame(Simulation s) {
        ctx.sim = s;
        playedSeconds = 0;
        strikes.clear();
        rebuildScene();
        lastDirX = lastDirY = 0;
        paused = false;
        attacking = false;
        ctx.balloons.clear();
        floaters.clear();
        ctx.ui.closeWindows();
        ctx.ui.closeNotebook();
        ctx.ui.closeDeath();
        ctx.menu.close();
        Gdx.input.setInputProcessor(gameInput);
    }

    /** Vale as opções na hora (RF-383). */
    private void applySettings() {
        Gdx.graphics.setVSync(settings.vsync);
        Gdx.graphics.setForegroundFPS(settings.limiteFps);
        if (settings.telaCheia && !Gdx.graphics.isFullscreen()) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        else if (!settings.telaCheia && Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1280, 720);
        if (settings.tamanhoTexto != fontScale) uiDirty = true; // refeito fora do clique que pediu a mudança
        if (bench != null) { // medindo: sem nada que segure os quadros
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

    /** Lista de saves para o menu: os três manuais, o rápido e os automáticos. */
    private List<MenuUi.Slot> saveSlots(boolean saving) {
        List<MenuUi.Slot> out = new ArrayList<>();
        for (String name : MenuUi.slotNames(saving)) {
            SaveGame.Meta meta = SaveGame.readMeta(savePath(name));
            if (meta == null && !saving) continue;
            String title = ctx.texts.get("slot." + name.replaceAll("_\\d", ""), name.replaceAll("\\D", ""));
            String detail;
            if (meta == null) {
                detail = ctx.texts.get("slot.livre");
            } else {
                var area = ctx.content.areaEntry(meta.areaId());
                String when = meta.savedAt().length() >= 16 ? meta.savedAt().substring(0, 16).replace('T', ' ') : meta.savedAt();
                detail = ctx.texts.get("slot.detalhe", meta.day(), meta.time(), area != null ? area.displayName() : meta.areaId(), when);
                if (meta.playedSeconds() >= 60) detail += " · " + ctx.texts.get("slot.tempo",
                        meta.playedSeconds() / 3600, String.format("%02d", meta.playedSeconds() / 60 % 60));
            }
            out.add(new MenuUi.Slot(name, title, detail, thumbnail(name)));
        }
        return out;
    }

    private Texture thumbnail(String name) {
        Texture old = thumbs.remove(name);
        if (old != null) old.dispose();
        Path file = UserDirs.saves().resolve(name + ".png");
        if (!java.nio.file.Files.exists(file)) return null;
        try {
            Texture t = new Texture(new FileHandle(file.toFile()));
            thumbs.put(name, t);
            return t;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Guarda o quadro de agora, pequeno, para virar a miniatura do próximo save. */
    private void captureThumb() {
        if (thumbPending != null) thumbPending.dispose();
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        Pixmap full = Pixmap.createFromFrameBuffer(0, 0, w, h);
        thumbPending = new Pixmap(192, 108, Pixmap.Format.RGBA8888);
        thumbPending.setFilter(Pixmap.Filter.BiLinear);
        thumbPending.drawPixmap(full, 0, 0, w, h, 0, 0, 192, 108);
        full.dispose();
    }

    private void writeThumb(String name) {
        if (thumbPending == null) return;
        try {
            ByteBuffer pixels = thumbPending.getPixels();
            for (int i = 3; i < 192 * 108 * 4; i += 4) pixels.put(i, (byte) 0xFF);
            PixmapIO.writePNG(new FileHandle(UserDirs.saves().resolve(name + ".png").toFile()), thumbPending,
                    Deflater.DEFAULT_COMPRESSION, true);
        } catch (RuntimeException e) {
            LOG.warn("Miniatura do save não gravada: {}", e.getMessage());
        }
    }

    private void openPause() {
        captureThumb();
        ctx.menu.showPause();
    }

    private final class MenuActions implements MenuUi.Actions {
        @Override public void newGame(String name, boolean contemplative) {
            Simulation s = Simulation.newGame(ctx.content, System.nanoTime(), null,
                    contemplative ? Simulation.PACE_CONTEMPLATIVE : Simulation.PACE_NORMAL);
            s.stateWorld().playerName = name == null ? "" : name;
            startGame(s);
            LOG.info("Novo jogo: semente={}, nome='{}', ritmo={}", s.view().seed(), name, contemplative ? "contemplativo" : "normal");
        }

        @Override public void load(String slot) {
            String name = slot;
            if (name == null) { // "continuar": o save mais recente
                long best = -1;
                for (String n : MenuUi.slotNames(false)) {
                    java.io.File f = savePath(n).toFile();
                    if (f.exists() && f.lastModified() > best) {
                        best = f.lastModified();
                        name = n;
                    }
                }
                if (name == null) return;
            }
            String result = loadGame(name);
            showNotice(result);
        }

        @Override public void save(String slot) {
            String result = saveGame(slot);
            writeThumb(slot);
            showNotice(result);
            ctx.menu.close();
        }

        @Override public void resume() { ctx.menu.close(); }

        @Override public void toMainMenu() {
            ctx.menu.showMain(!saveSlots(false).isEmpty());
            Gdx.input.setInputProcessor(ctx.menuInput);
        }

        @Override public void quit() { Gdx.app.exit(); }
        @Override public void settingsChanged() { applySettings(); }
        @Override public List<MenuUi.Slot> slots(boolean forSaving) { return saveSlots(forSaving); }
        @Override public String originName() { return ctx.content.origin().name(); }
        @Override public String originDescription() {
            return ctx.content.origin().description() != null ? ctx.content.origin().description() : "";
        }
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

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), MAX_FRAME_TIME);
        if (uiDirty) buildUi();
        if (bot != null) bot.update(dt);
        if (ctx.sim == null || (ctx.menu.isOpen() && !ctx.menu.inGame())) {
            renderMenuScreen(dt);
            return;
        }
        WorldView v = ctx.sim.view();
        if (!ctx.menu.isOpen()) playedSeconds += dt;

        if (paused || ctx.menu.isOpen() || ctx.ui.epilogueOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen()) {
            // mundo parado (pausa, epílogo, mochila, ficha): só os comandos de mochila valem, sem gastar tempo
            List<SimEvent> events = ctx.sim.stepPaused();
            if (!events.isEmpty()) handleEvents(events);
        } else {
            pollMovementKeys();
            accumulator += dt * ctx.timeScale;
            while (accumulator >= Simulation.DT) {
                capturePrevious(v);
                List<SimEvent> events = ctx.sim.step();
                accumulator -= (float) Simulation.DT;
                if (!events.isEmpty()) handleEvents(events);
                v = ctx.sim.view();
            }
        }
        v = ctx.sim.view();
        float alpha = paused ? 1f : (float) (accumulator / Simulation.DT);
        buildDraws(v, alpha);
        ActorDraw player = draws.get(0);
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
        ctx.scene.render(ctx.camera, draws, hour, animTime, v.hasDestination(), v.destinationX(), v.destinationY());

        if (ctx.showCollision) drawCollisionOverlay();
        updateAudio(v, hour, dt);
        updateHover(v);
        updateCursor(dt);
        drawBalloons(v, dt);
        if (ctx.showHud) drawHud(v);
        if (ctx.massa.ligada()) ctx.ui.render(ctx.massa.sobre(v), ctx.massa.comercio() != null ? ctx.massa.comercio() : ctx.sim.tradeView(), ctx.sim.economy(), dt);
        else ctx.ui.render(v, ctx.sim.tradeView(), ctx.sim.economy(), dt);
        if (ctx.showHud) drawAvisos();
        ctx.menu.render(dt);
        if (ctx.console != null) ctx.console.render(dt);
        if (bench != null) bench.frame();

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
            startGame(Simulation.newGame(ctx.content, seed, area));
        }

        @Override public String console(String command) {
            String out = runConsoleCommand(command);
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
    private void rebuildScene() {
        if (ctx.scene != null) ctx.scene.dispose();
        var here = ctx.content.areaEntry(ctx.sim.view().areaId());
        ctx.scene = new SceneRenderer(ctx.sim.area(), ctx.content.props(), assets, dayNight,
                here == null || !here.interior() && !here.dark());
        ctx.scene.propState = key -> ctx.sim.view().propState(key);
        ctx.scene.postEnabled = settings.posProcessamento;
        ctx.scene.lightingEnabled = settings.luzDinamica;
        ctx.scene.ambienteLigado = settings.detalhesAmbiente;
        ctx.scene.resize(Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        WorldView v = ctx.sim.view();
        ctx.camera.snapTo(v.playerX(), v.playerY());
        ctx.previous.clear();
        capturePrevious(v);
        accumulator = 0;
    }

    private void handleEvents(List<SimEvent> events) {
        for (SimEvent e : events) {
            switch (e) {
                case SimEvent.AreaChanged a -> {
                    rebuildScene();
                    corpos.clear();
                    ultimoInimigo.clear();
                    audio.sfx("sfx.porta", 0.7f, 1f);
                    autosave();
                }
                case SimEvent.PlaceDiscovered p -> showNotice(ctx.texts.get("lugar.novo", p.place()));
                case SimEvent.PropChanged p -> {
                    if ("arvore_nalia".equals(p.key()) && "viva".equals(p.state())) audio.sfx("sfx.fenomeno.arvore");
                }
                case SimEvent.ItemUsed u -> {
                    var item = ctx.content.items().get(u.itemId());
                    if (item != null && item.document()) {
                        audio.ui("sfx.ui.pagina");
                        ctx.ui.showDocument(item.displayName(), item.text() != null ? item.text() : item.description());
                    } else if (item != null && item.food() > 0) {
                        audio.sfx("sfx.comer");
                    } else {
                        audio.sfx("sfx.item");
                    }
                }
                case SimEvent.TimeSkipped t -> {
                    esperaT = 0.6f;
                    ctx.previous.clear(); // todo mundo mudou de lugar: nada de deslizar pela tela
                    capturePrevious(ctx.sim.view());
                    if (t.interrupted()) showNotice("Algo interrompeu " + (t.slept() ? "o sono." : "a espera."));
                    if (t.slept()) autosave();
                }
                case SimEvent.AmbientLine l -> {
                    ctx.balloons.removeIf(b -> b[0].equals(l.npcId()));
                    ctx.balloons.add(new Object[] {l.npcId(), l.text(), (2.2f + l.text().length() * 0.045f) * settings.velocidadeTexto});
                }
                case SimEvent.FactLearned f -> {
                    showNotice(ctx.texts.get("caderno.atualizado"));
                    audio.ui("sfx.ui.anotado");
                }
                case SimEvent.JobFinished j -> {
                    var job = ctx.content.jobs().get(j.jobId());
                    String hours = String.format(Locale.ROOT, "%.1f", j.hours()).replace('.', ',');
                    showNotice(ctx.texts.get(j.interrupted() ? "trabalho.interrompido" : "trabalho.feito",
                            job != null ? job.displayName() : j.jobId(), hours, ctx.ui.coins(j.pay())));
                    if (j.pay() > 0) audio.sfx("sfx.moedas");
                    if (j.heard() != null) {
                        var giver = ctx.content.npcs().get(j.giver());
                        ctx.balloons.add(new Object[] {"jogador", ctx.texts.get("trabalho.ouviu",
                                giver != null ? giver.displayName() : j.giver(), j.heard()), 7f});
                    }
                    ctx.previous.clear();
                    capturePrevious(ctx.sim.view());
                }
                case SimEvent.JobRefused r -> showNotice(ctx.texts.get("trabalho.recusado"));
                case SimEvent.DeedSeen d -> showNotice(ctx.texts.get("ato.visto"));
                case SimEvent.Hit h -> {
                    String who = h.target();
                    floaters.add(new Object[] {who, h.damage() <= 0 ? ctx.texts.get("combate.errou")
                            : String.valueOf(Math.max(1, Math.round(h.damage()))), 1.1f, Combat.PLAYER.equals(who) ? 0 : 1});
                    if (h.damage() > 0) flashes.put(who, 0.25f);
                    strikes.put(h.attacker(), STRIKE_TIME);
                    pesados.put(h.attacker(), h.heavy());
                    if (h.damage() > 0 && ctx.scene != null) {
                        double[] pos = posicao(who);
                        if (pos != null) {
                            String tipo = tipoInimigo(who);
                            ctx.scene.particulas.impacto(pos[0], pos[1], !"vulto".equals(tipo), "vulto".equals(tipo), h.heavy());
                        }
                    }
                    // a voz de quem ataca: o lobo rosna, o vulto geme (D-139)
                    String atacante = Combat.PLAYER.equals(h.attacker()) ? null : tipoInimigo(h.attacker());
                    if ("lobo".equals(atacante)) audio.sfx("sfx.combate.lobo", 0.6f, 1f);
                    else if ("vulto".equals(atacante)) audio.sfx("sfx.combate.vulto", 0.6f, 1f);
                    if (h.damage() <= 0) audio.sfx("sfx.combate.golpe");
                    else audio.sfx(Combat.PLAYER.equals(who) ? "sfx.combate.dano" : "sfx.combate.acerto",
                            h.heavy() ? 1f : 0.8f, h.heavy() ? 0.8f : 1f);
                }
                case SimEvent.EnemiesAppeared a -> {
                    showNotice(ctx.texts.get("combate.apareceram"));
                    if (a.encounterId().startsWith("lobos")) audio.sfx("sfx.combate.uivo");
                    if (a.encounterId().startsWith("vulto")) audio.sfx("sfx.fenomeno.eco");
                }
                case SimEvent.EnemyChanged c -> {
                    if ("morreu".equals(c.what()) || "executado".equals(c.what())) deixarCorpo(c.enemyId());
                    if (c.line() != null) {
                        ctx.balloons.removeIf(b -> b[0].equals(c.enemyId()));
                        ctx.balloons.add(new Object[] {c.enemyId(), c.line(), 2.2f + c.line().length() * 0.045f});
                    }
                    if ("desistiu".equals(c.what()) || "fugiu".equals(c.what())) showNotice(ctx.texts.get("combate." + c.what()));
                    if ("rendeu".equals(c.what())) showNotice(ctx.texts.get("combate.rendeu"));
                }
                case SimEvent.Looted l -> {
                    showNotice(ctx.texts.get("combate.pegou", itemNames(l.items()), ctx.ui.coins(l.money())));
                    audio.sfx("sfx.moedas");
                }
                case SimEvent.Refused r -> showNotice(ctx.texts.get(r.reason()));
                case SimEvent.PlayerSurrendered s -> showNotice(ctx.texts.get("combate.rendicao", ctx.ui.coins(s.moneyLost())));
                case SimEvent.PlayerDefeated d -> {
                    attacking = false;
                    levantarPendente = true;
                    audio.sfx("sfx.derrota");
                    ctx.previous.clear();
                    capturePrevious(ctx.sim.view());
                    List<String> lines = new ArrayList<>();
                    long hours = Math.round((d.toTick() - d.fromTick()) / (double) ctx.sim.view().clock().ticksPerHour());
                    lines.add(ctx.texts.get("derrota.acorda", hours));
                    if (d.moneyLost() > 0) lines.add(ctx.texts.get("derrota.dinheiro", ctx.ui.coins(d.moneyLost())));
                    if (!d.itemsLost().isEmpty()) lines.add(ctx.texts.get("derrota.itens", itemNames(d.itemsLost())));
                    if (d.finder() != null) {
                        var finder = ctx.content.npcs().get(d.finder());
                        lines.add(ctx.texts.get("derrota.achou", finder != null ? finder.displayName() : d.finder()));
                    }
                    ctx.ui.showWake(lines);
                }
                case SimEvent.PlayerDied d -> {
                    attacking = false;
                    Map<String, String> saves = new java.util.LinkedHashMap<>();
                    for (String name : List.of("rapido", "auto_1", "auto_2", "auto_3")) {
                        SaveGame.Meta meta = SaveGame.readMeta(savePath(name));
                        if (meta != null) saves.put(name, ctx.texts.get("morte.save." + (name.startsWith("auto") ? "auto" : name),
                                meta.day(), meta.time()));
                    }
                    List<String> lines = new ArrayList<>();
                    lines.add(ctx.texts.get("morte.texto"));
                    lines.addAll(d.summary());
                    ctx.ui.showDeath(lines, saves);
                }
                case SimEvent.ChapterEnded c -> {
                    ctx.ui.showEpilogue(c.epilogue());
                    autosave();
                }
                default -> { /* nada a fazer na apresentação */ }
            }
        }
    }

    /**
     * Som de fundo e passos (RF-400–402). Música: combate &gt; festa &gt; a da área (à noite, lá fora,
     * a da noite). Ambiente: o da área, na versão de dia ou de noite.
     */
    private void updateAudio(WorldView v, double hour, float dt) {
        var entry = ctx.content.areaEntry(v.areaId());
        boolean night = hour >= 20 || hour < 5;
        String music;
        if (v.dead()) music = null;
        else if (ctx.sim.combat().inCombat()) music = "musica.combate";
        else if (v.flag("festa") && "vila".equals(v.areaId())) music = "musica.taverna";
        else if (entry != null && entry.music() != null)
            music = !entry.interior() && night && "musica.vila".equals(entry.music()) ? "musica.noite" : entry.music();
        else music = "musica.vila";
        audio.music(music);
        audio.ambience(entry == null ? null : entry.ambience(), night);
        audio.update(dt);
        // passos: um a cada pouco mais de um metro, pelo chão em que se pisa
        double x = v.playerX(), y = v.playerY();
        if (!Double.isNaN(lastPlayerX) && v.playerMoving()) {
            double d = Math.hypot(x - lastPlayerX, y - lastPlayerY);
            if (d < 2) stepMeters += d; // um salto (troca de área, teleporte) não conta
            if (stepMeters > 1.15) {
                stepMeters = 0;
                String t = ctx.sim.area().terrainAt((int) Math.floor(x), (int) Math.floor(y));
                String id = switch (t) {
                    case "pedra", "lajota" -> "sfx.passo.pedra";
                    case "tabuas" -> "sfx.passo.madeira";
                    default -> "sfx.passo.terra";
                };
                audio.sfx(id, 0.35f, 1f);
            }
        }
        lastPlayerX = x;
        lastPlayerY = y;
    }

    private void capturePrevious(WorldView v) {
        store(v.player());
        for (ActorView a : v.actors()) store(a);
        for (ActorView a : v.enemies()) store(a);
    }

    private void store(ActorView a) {
        double[] slot = ctx.previous.computeIfAbsent(a.id(), id -> new double[2]);
        slot[0] = a.x();
        slot[1] = a.y();
    }

    private void buildDraws(WorldView v, float alpha) {
        int n = 1 + v.actors().size() + v.enemies().size();
        while (draws.size() < n) draws.add(new ActorDraw());
        while (draws.size() > n) draws.remove(draws.size() - 1);
        fill(draws.get(0), v.player(), alpha);
        ActorDraw jogador = draws.get(0);
        jogador.sprite = vestimenta.corpo(v.equipment(), jogador.sprite, assets::temEntrada);
        jogador.camadas = vestimenta.camadas(v.equipment(), assets::temEntrada);
        // V3: o golpe pela arma na mão principal; o pesado quando foi o golpe forte
        jogador.golpe = jogador.attack >= 0 ? animacoesCfg.golpe(v.equipment() == null ? null
                : v.equipment().get("mainHand"), pesados.getOrDefault(Combat.PLAYER, false)) : null;
        // V3: depois da derrota, quando a página fecha, ele se levanta do chão
        if (levantarPendente && !ctx.ui.pageOpen()) {
            levantarPendente = false;
            levantarT = 0f;
        }
        jogador.unica = null;
        if (levantarT >= 0) {
            levantarT += Gdx.graphics.getDeltaTime();
            if (levantarT > 0.9f || jogador.moving) levantarT = -1f;
            else {
                jogador.unica = "levantar";
                jogador.unicaT = levantarT / 0.8f;
                jogador.fim = null;
            }
        }
        for (int i = 0; i < v.actors().size(); i++) fill(draws.get(i + 1), v.actors().get(i), alpha);
        int base = 1 + v.actors().size();
        for (int i = 0; i < v.enemies().size(); i++) {
            ActorDraw d = draws.get(base + i);
            fill(d, v.enemies().get(i), alpha);
            d.sprite = animacoesCfg.variante(d.sprite, d.id, assets::temEntrada);
            ActorDraw copia = ultimoInimigo.computeIfAbsent(d.id, k -> new ActorDraw());
            copia.id = d.id;
            copia.sprite = d.sprite;
            copia.x = d.x;
            copia.y = d.y;
            copia.facing = d.facing;
        }
        // os corpos no chão vão no fim da lista, ordenados com o resto pela profundidade
        float dt = Gdx.graphics.getDeltaTime();
        corpos.removeIf(c -> (float) c[1] > (float) c[2]);
        for (Object[] c : corpos) {
            c[1] = (float) c[1] + dt;
            ActorDraw d = (ActorDraw) c[0];
            d.unicaT = (float) c[1] / QUEDA;
            draws.add(d);
        }
    }

    /** Onde está alguém agora (jogador, NPC ou inimigo), pelo desenho do quadro anterior. */
    private double[] posicao(String id) {
        for (ActorDraw d : draws) if (id.equals(d.id)) return new double[] {d.x, d.y};
        return null;
    }

    /** O tipo do inimigo pelo id (lobo, saqueador, vulto), ou null se não for inimigo. */
    private String tipoInimigo(String id) {
        if (ctx.sim == null) return null;
        for (var e : ctx.sim.view().enemies()) if (e.id().equals(id) && e instanceof EnemyState s) return s.type;
        return null;
    }

    /** O inimigo abatido fica no chão (V3): cai, morre ou se desfaz, conforme a folha dele. */
    private void deixarCorpo(String id) {
        ActorDraw u = ultimoInimigo.remove(id);
        if (u == null || u.sprite == null) return;
        var sheet = assets.sheet(u.sprite);
        ActorDraw d = new ActorDraw();
        d.id = id + "#corpo";
        d.sprite = u.sprite;
        d.x = u.x;
        d.y = u.y;
        d.facing = u.facing;
        float dura = CORPO_DURA;
        if (sheet != null && sheet.has("morrer")) {
            d.unica = "morrer";
            d.fim = "morto";
        } else if (sheet != null && sheet.has("cair")) {
            d.unica = "cair";
            d.fim = "caido";
        } else if (sheet != null && sheet.has("desfazer")) {
            d.unica = "desfazer";                 // o vulto não deixa corpo: some ao se desfazer
            dura = QUEDA * 1.05f;
        } else return;
        corpos.add(new Object[] {d, 0f, dura});
        if (ctx.scene != null) ctx.scene.particulas.queda(d.x, d.y);
    }

    private void fill(ActorDraw d, ActorView a, float alpha) {
        double[] prev = ctx.previous.get(a.id());
        double px = prev != null ? prev[0] : a.x(), py = prev != null ? prev[1] : a.y();
        d.id = a.id();
        d.sprite = a.sprite();
        d.x = px + (a.x() - px) * alpha;
        d.y = py + (a.y() - py) * alpha;
        d.facing = a.facing();
        d.moving = a.moving();
        d.activity = a.activity() == null ? "" : a.activity();
        // distância andada e velocidade (arte da Fase V: o quadro do andar sai da distância)
        double[] m = motion.computeIfAbsent(a.id(), id -> new double[] {d.x, d.y, 0, 0});
        double step = Math.hypot(d.x - m[0], d.y - m[1]);
        float dt = Math.max(1e-4f, Gdx.graphics.getDeltaTime());
        if (step > 2.0) step = 0; // teleporte, troca de área
        m[2] += step;
        m[3] += (step / dt - m[3]) * Math.min(1.0, dt * 6.0);
        m[0] = d.x;
        m[1] = d.y;
        // poeira da corrida: um punhado a cada ~0,9 m (V3)
        if (d.moving && m[3] > 2.4 && ctx.scene != null && Math.floor(m[2] / 0.9) != Math.floor((m[2] - step) / 0.9))
            ctx.scene.particulas.passo(d.x, d.y, d.facing);
        d.travel = m[2];
        d.speed = d.moving ? m[3] : 0;
        d.flash = Math.min(1f, flashes.getOrDefault(a.id(), 0f) * 4f);
        d.dano = Math.min(1f, flashes.getOrDefault(a.id(), 0f) / 0.25f);   // o recuo dura o lampejo
        d.unica = null;
        d.golpe = null;
        // golpe (D-078): o inimigo ergue o braço enquanto anuncia (primeira metade) e desce quando o golpe sai;
        // o do jogador é imediato, então a animação inteira passa depois do golpe
        Float strike = strikes.get(a.id());
        d.attack = -1f;
        if (a instanceof EnemyState e) {
            boolean armando = EnemyState.WINDUP.equals(e.state);
            if (armando && !armandoAntes.contains(e.id) && ctx.scene != null) ctx.scene.particulas.aviso(d.x, d.y, 1.9);
            if (armando) armandoAntes.add(e.id);
            else armandoAntes.remove(e.id);
            if (EnemyState.WINDUP.equals(e.state)) {
                var def = ctx.content.enemies().get(e.type);
                double total = Math.max(1, (def != null ? def.windupOr() : 0.45) / Simulation.DT);
                double left = e.hitTick - ctx.sim.view().clock().tick() - alpha;
                d.attack = (float) Math.max(0, Math.min(0.499, 0.5 * (1 - left / total)));
            } else if (strike != null) {
                d.attack = 0.5f + 0.499f * (1f - strike / STRIKE_TIME);
            }
        } else if (strike != null) {
            d.attack = 0.25f + 0.749f * (1f - strike / STRIKE_TIME);
        }
    }

    // ---------------------------------------------------------------- salvar e carregar

    private void showNotice(String message) {
        ctx.hud.aviso(message);
        LOG.info(message);
    }

    private Path savePath(String name) {
        return UserDirs.saves().resolve(name + SaveGame.EXTENSION);
    }

    private String saveGame(String name) {
        try {
            long t0 = System.nanoTime();
            ctx.sim.save(savePath(name), LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                    Math.round(playedSeconds));
            LOG.info("Save '{}' gravado em {} ms", name, (System.nanoTime() - t0) / 1_000_000); // RNF-022
            return "Jogo salvo: " + name;
        } catch (SaveGame.SaveException e) {
            LOG.warn("Falha ao salvar '{}'", name, e);
            return e.getMessage();
        }
    }

    /** Carrega um save. Se der errado, o jogo atual continua como estava (RF-365). */
    private String loadGame(String name) {
        esperaT = 0.6f;
        try {
            SaveGame.Meta meta = SaveGame.readMeta(savePath(name));
            long t0 = System.nanoTime();
            startGame(Simulation.load(ctx.content, savePath(name)));
            LOG.info("Save '{}' carregado em {} ms", name, (System.nanoTime() - t0) / 1_000_000); // RNF-021
            playedSeconds = meta != null ? meta.playedSeconds() : 0;
            return "Jogo carregado: " + name + " (" + ctx.sim.view().clock().format() + ")";
        } catch (SaveGame.SaveException e) {
            LOG.warn("Falha ao carregar '{}'", name, e);
            return e.getMessage();
        } catch (RuntimeException e) {
            LOG.warn("Falha ao carregar '{}'", name, e);
            return "Não foi possível carregar o jogo: " + e.getMessage();
        }
    }

    /** Salvamento automático rotativo em 3 arquivos, ao dormir e ao trocar de área (RF-361). */
    private void autosave() {
        esperaT = 0.6f;
        String name = "auto_" + (autosaveCount++ % 3 + 1);
        String result = saveGame(name);
        LOG.info("Salvamento automático: {}", result);
    }

    private void drawHud(WorldView v) {
        float dt = Gdx.graphics.getDeltaTime();
        // com painel grande aberto (mochila, ficha, caderno...) o HUD de baixo e do canto não aparece: o painel é o foco
        boolean painel = ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.notebookOpen() || ctx.ui.mapOpen()
                || ctx.ui.epilogueOpen() || ctx.ui.deathOpen() || ctx.ui.pageOpen() || ctx.menu.isOpen()
                || v.trade() != null || ctx.massa.ligada() && ctx.massa.comercio() != null;
        ctx.hud.inicio(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), escalaK);
        if (!painel) {
            String estado = (v.hunger() >= etrava.sim.economy.Economy.HUNGRY ? ctx.texts.get(v.hunger()
                    >= etrava.sim.economy.Economy.STARVING ? "fome.faminto" : "fome.com_fome") : "")
                    + (ctx.sim.economy().overloaded() ? (v.hunger() >= etrava.sim.economy.Economy.HUNGRY ? " · " : "") + ctx.texts.get("hud.carga") : "")
                    + (paused ? (estadoVazio(v) ? "" : " · ") + "pausado" : "");
            String depuracao = !debug.panelVisible() ? null : String.format(Locale.ROOT,
                    "FPS %d   pos (%.1f, %.1f)   semente %d   vel x%.1f   zoom %d   F1 console   F3 esconde",
                    Gdx.graphics.getFramesPerSecond(), v.playerX(), v.playerY(), v.seed(), ctx.timeScale, ctx.camera.pixelScale());
            ctx.hud.topo(v.clock().format(), v.clock().minuteOfDay(), Integer.toString(v.money()), estado, depuracao, dt);
            if (v.dialogue() == null && v.trade() == null) { // a conversa e o comércio ocupam o pé da tela
                String habilidades = v.enemies().isEmpty() ? null // as teclas de luta só aparecem quando há com quem lutar
                        : ctx.texts.get("hud.habilidades", cooldownText(Combat.HEAVY), cooldownText(Combat.PUSH));
                ctx.hud.barras((float) v.health(), (float) ctx.sim.combat().maxHealth(), (float) v.stamina(), (float) ctx.sim.combat().maxStamina(),
                        ctx.texts.get("hud.vida", Math.round(v.health()), Math.round(ctx.sim.combat().maxHealth())),
                        ctx.texts.get("hud.folego") + " " + Math.round(v.stamina()) + "/" + Math.round(ctx.sim.combat().maxStamina()),
                        habilidades, dt);
            }
        }
        ctx.hud.fim();
    }

    /** Os bilhetes de aviso ficam por cima de tudo (painéis inclusive), no alto à direita. */
    private void drawAvisos() {
        ctx.hud.inicio(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), escalaK);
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
    private void drawCombatOverlay(WorldView v, float dt) {
        flashes.replaceAll((k, t) -> t - dt);
        flashes.values().removeIf(t -> t <= 0);
        strikes.replaceAll((k, t) -> t - dt);
        strikes.values().removeIf(t -> t <= 0);
        // inimigos: vida, e o aviso do golpe (pelo Hud, na mesma passada dos balões, que ficam por cima)
        double light = ctx.sim.combat().lightRadius();
        ActorDraw me = draws.get(0);
        for (EnemyState e : v.enemies()) {
            ActorDraw d = drawOf(e.id);
            var def = ctx.content.enemies().get(e.type);
            if (d == null || def == null || Math.hypot(d.x - me.x, d.y - me.y) > light) continue;
            ctx.camera.worldPxToScreen(IsoProjection.sx(d.x, d.y), IsoProjection.sy(d.x, d.y, 0) + 108, px);
            float frac = (float) Math.max(0, e.health / def.health());
            boolean windup = EnemyState.WINDUP.equals(e.state);
            boolean meek = !e.hostile();
            ctx.hud.barraInimigo(px[0], px[1], frac, windup ? 1 : meek ? 2 : 0);
            if (e.id.equals(hoverEnemy)) {
                String label = def.displayName() + (EnemyState.SURRENDERED.equals(e.state) ? " " + ctx.texts.get("combate.rendido_rotulo") : "");
                ctx.hud.rotulo(px[0], px[1] + 22 * escalaK, label, 1f);
            }
        }
        // números de dano
        for (int i = floaters.size() - 1; i >= 0; i--) {
            Object[] f = floaters.get(i);
            f[2] = (float) f[2] - dt;
            if ((float) f[2] <= 0) {
                floaters.remove(i);
                continue;
            }
            ActorDraw d = drawOf((String) f[0]);
            if (d == null) continue;
            float rise = (1.1f - (float) f[2]) * 30;
            ctx.camera.worldPxToScreen(IsoProjection.sx(d.x, d.y), IsoProjection.sy(d.x, d.y, 0) + 92, px);
            ctx.hud.numero(px[0], px[1] + rise * escalaK, (String) f[1], (int) f[3] == 0, Math.min(1f, (float) f[2] * 2));
        }
    }

    private String cooldownText(String ability) {
        long ticks = ctx.sim.combat().cooldownLeft(ability);
        return ticks <= 0 ? ctx.texts.get("hud.pronto") : String.valueOf((ticks + 29) / 30);
    }

    // ---------------------------------------------------------------- NPCs: apontar, falar, legendas

    /**
     * O cursor do mouse pelo que o clique faria (V7): atacar, falar, pegar, entrar; ampulheta logo depois de
     * salvar, carregar ou deixar o tempo passar; apontar sobre a interface e em todo o resto.
     */
    private void updateCursor(float dt) {
        var tipo = etrava.client.ui.Ui.Tipo.APONTAR;
        if (esperaT > 0) {
            esperaT -= dt;
            tipo = etrava.client.ui.Ui.Tipo.ESPERAR;
        } else if (!overInterface()) {
            if (hoverEnemy != null) tipo = etrava.client.ui.Ui.Tipo.ATACAR;
            else if (hoverNpc != null) tipo = etrava.client.ui.Ui.Tipo.FALAR;
            else if (hoverContainer != null) tipo = etrava.client.ui.Ui.Tipo.PEGAR;
            else if (hoverExit != null) tipo = etrava.client.ui.Ui.Tipo.ENTRAR;
        }
        ctx.hud.ui().cursor(tipo);
    }

    /** O mouse está sobre algum ator tocável da interface (painel, botão, console)? */
    private boolean overInterface() {
        int mx = Gdx.input.getX(), my = Gdx.input.getY();
        return hits(ctx.ui.stage(), mx, my) || ctx.menu.isOpen() && hits(ctx.menu.stage(), mx, my)
                || ctx.console != null && ctx.console.isOpen() && hits(ctx.console.stage(), mx, my);
    }

    private boolean hits(com.badlogic.gdx.scenes.scene2d.Stage stage, int mx, int my) {
        stage.screenToStageCoordinates(mouseTmp.set(mx, my));
        return stage.hit(mouseTmp.x, mouseTmp.y, true) != null;
    }

    /** Qual NPC está sob o cursor (RF-004). Compara em pixels de mundo com o retângulo do sprite. */
    private void updateHover(WorldView v) {
        hoverNpc = null;
        hoverContainer = null;
        hoverEnemy = null;
        hoverExit = null;
        if (v.dead() || ctx.ui.epilogueOpen()) return;
        if (v.dialogue() != null || v.trade() != null || ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen()
                || (ctx.console != null && ctx.console.isOpen())) return;
        ctx.camera.screenToWorldPx(Gdx.input.getX(), Gdx.input.getY(), px);
        double best = Double.MAX_VALUE;
        double light = ctx.sim.combat().lightRadius();
        for (ActorDraw d : draws) {
            if (d == draws.get(0)) continue; // o próprio jogador
            boolean enemy = ctx.sim.combat().enemy(d.id) != null;
            // no escuro, só se mira em quem está no raio de luz (RF-008)
            if (enemy && Math.hypot(d.x - draws.get(0).x, d.y - draws.get(0).y) > light) continue;
            float fx = IsoProjection.sx(d.x, d.y), fy = IsoProjection.sy(d.x, d.y, 0);
            if (px[0] < fx - 40 || px[0] > fx + 40 || px[1] < fy - 8 || px[1] > fy + 116) continue;
            if (enemy) { // inimigo tem prioridade sobre NPC: no meio da luta, o clique é golpe
                if (hoverEnemy == null || d.x + d.y > best) {
                    best = d.x + d.y;
                    hoverEnemy = d.id;
                }
            } else if (hoverEnemy == null && (hoverNpc == null || d.x + d.y > best)) { // se houver dois, o da frente
                best = d.x + d.y;
                hoverNpc = d.id;
            }
        }
        if (hoverEnemy != null) hoverNpc = null;
        if (hoverNpc != null || hoverEnemy != null) return;
        // sem NPC sob o cursor: algum contêiner perto do ponto do chão apontado?
        ctx.camera.screenToWorld(Gdx.input.getX(), Gdx.input.getY(), worldPoint);
        for (var c : ctx.content.containers().values()) {
            double[] p = ctx.sim.economy().containerPoint(c);
            if (p != null && Math.hypot(p[0] - worldPoint[0], p[1] - worldPoint[1]) <= 0.9) hoverContainer = c.id();
        }
        if (hoverContainer != null) return;
        // portas: o ponto fica no chão, diante da porta; vale apontar para a porta desenhada, logo acima
        for (var exit : ctx.sim.openExits()) {
            var p = ctx.sim.area().spots().get(exit.spot());
            float fx = IsoProjection.sx(p.x(), p.y()), fy = IsoProjection.sy(p.x(), p.y(), 0);
            if (px[0] > fx - 34 && px[0] < fx + 34 && px[1] > fy - 14 && px[1] < fy + 120) hoverExit = exit;
        }
    }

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
        if (hoverNpc != null && drawOf(hoverNpc) != null && ctx.balloons.stream().noneMatch(b -> b[0].equals(hoverNpc))) {
            var def = ctx.content.npcs().get(hoverNpc);
            if (headAnchor(drawOf(hoverNpc))) ctx.hud.rotulo(px[0], px[1], def != null ? def.displayName() : hoverNpc, 1f);
        }
        if (hoverExit != null) {
            var p = ctx.sim.area().spots().get(hoverExit.spot());
            var to = ctx.content.areaEntry(hoverExit.to());
            var entry = ctx.content.areaEntry(ctx.sim.view().areaId());
            ActorDraw spot = new ActorDraw();
            spot.x = p.x();
            spot.y = p.y();
            String where = to != null ? to.displayName() : hoverExit.to();
            boolean leaving = entry != null && entry.interior() || to != null && !to.interior() && !"estrutura".equals(hoverExit.to());
            if (headAnchor(spot)) ctx.hud.rotulo(px[0], px[1], ctx.texts.get(leaving ? "porta.ir" : "porta.entrar", where), 1f);
        }
        if (hoverContainer != null) {
            var c = ctx.content.containers().get(hoverContainer);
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
    private boolean headAnchor(ActorDraw who) {
        ctx.camera.worldPxToScreen(IsoProjection.sx(who.x, who.y), IsoProjection.sy(who.x, who.y, 0) + 122, px);
        return px[0] > -40 && px[0] < Gdx.graphics.getWidth() + 40 && px[1] > -40 && px[1] < Gdx.graphics.getHeight() + 40;
    }

    private ActorDraw drawOf(String id) {
        for (ActorDraw d : draws) if (id.equals(d.id)) return d;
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

    /** WASD relativo à câmera (RF-002): "cima" na tela é noroeste→(-1,-1) no mundo isométrico. */
    private void pollMovementKeys() {
        double dx = 0, dy = 0;
        boolean busy = ctx.sim.view().dialogue() != null || ctx.sim.view().trade() != null || ctx.ui.notebookOpen()
                || (ctx.console != null && ctx.console.isOpen());
        if (!busy) {
            if (Gdx.input.isKeyPressed(Input.Keys.W)) { dx -= 1; dy -= 1; }
            if (Gdx.input.isKeyPressed(Input.Keys.S)) { dx += 1; dy += 1; }
            if (Gdx.input.isKeyPressed(Input.Keys.A)) { dx -= 1; dy += 1; }
            if (Gdx.input.isKeyPressed(Input.Keys.D)) { dx += 1; dy -= 1; }
        }
        if (dx != lastDirX || dy != lastDirY) {
            ctx.sim.submit(new Command.MoveDir(dx, dy));
            lastDirX = dx;
            lastDirY = dy;
        }
    }

    private void moveToScreenPoint(int screenX, int screenY) {
        ctx.camera.screenToWorld(screenX, screenY, worldPoint);
        ctx.sim.submit(new Command.MoveTo(worldPoint[0], worldPoint[1]));
    }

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
                    else if (ctx.ui.epilogueOpen()) ctx.ui.closeEpilogue();
                    else if (ctx.sim.view().dialogue() != null) ctx.sim.submit(new Command.LeaveDialogue());
                    else if (ctx.sim.view().trade() != null) ctx.sim.submit(new Command.CloseTrade());
                    else if (ctx.ui.closeWindows()) return true;
                    else if (ctx.ui.notebookOpen()) ctx.ui.closeNotebook();
                    else openPause();
                    return true;
                }
                case Input.Keys.F5 -> {
                    captureThumb();
                    showNotice(saveGame("rapido"));
                    writeThumb("rapido");
                    return true;
                }
                case Input.Keys.F9 -> {
                    showNotice(loadGame("rapido"));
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

    private final class GameInput extends InputAdapter {
        @Override
        public boolean keyDown(int keycode) {
            if (ctx.ui.epilogueOpen()) {
                if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) ctx.ui.closeEpilogue();
                return true;
            }
            if (ctx.sim.view().dead()) return true;
            if (ctx.sim.view().dialogue() != null) { // na conversa, o teclado só escolhe falas
                if (keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_9) chooseDialogue(keycode - Input.Keys.NUM_1);
                else if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) chooseDialogue(0);
                return true;
            }
            if (ctx.sim.view().trade() != null) return true; // no comércio, só o mouse e o Esc
            if (keycode == Input.Keys.J || keycode == Input.Keys.N) {
                ctx.ui.closeWindows();
                ctx.ui.toggleNotebook();
                return true;
            }
            if (keycode == Input.Keys.I) {
                ctx.ui.closeNotebook();
                ctx.ui.toggleInventory();
                return true;
            }
            if (keycode == Input.Keys.C) {
                ctx.ui.closeNotebook();
                ctx.ui.toggleCharacter();
                return true;
            }
            if (keycode == Input.Keys.M) {
                ctx.ui.closeNotebook();
                ctx.ui.toggleMap();
                return true;
            }
            if (ctx.ui.notebookOpen() && (keycode == Input.Keys.LEFT || keycode == Input.Keys.RIGHT)) {
                ctx.ui.notebookTab(keycode == Input.Keys.LEFT ? -1 : 1);
                return true;
            }
            if (ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen()) return true;
            if (keycode == Input.Keys.SPACE) {
                paused = !paused;
                return true;
            }
            if (keycode == Input.Keys.T && !paused) { // esperar uma hora
                ctx.sim.submit(new Command.Wait(1));
                return true;
            }
            if (paused) return false;
            switch (keycode) { // combate (RF-221, RF-222)
                case Input.Keys.Q -> ctx.sim.submit(new Command.Ability(Combat.HEAVY));
                case Input.Keys.E -> ctx.sim.submit(new Command.Ability(Combat.PUSH));
                case Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT -> ctx.sim.submit(new Command.Dodge(lastDirX, lastDirY));
                case Input.Keys.R -> ctx.sim.submit(new Command.Surrender());
                default -> {
                    return false;
                }
            }
            return true;
        }

        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            if (button != Input.Buttons.LEFT || paused) return false;
            if (ctx.sim.view().dialogue() != null || ctx.sim.view().trade() != null || ctx.ui.notebookOpen() || ctx.ui.epilogueOpen()
                    || ctx.ui.inventoryOpen() || ctx.ui.characterOpen()) return true;
            if (hoverEnemy != null) {
                EnemyState e = ctx.sim.combat().enemy(hoverEnemy);
                if (e != null && EnemyState.SURRENDERED.equals(e.state)) {
                    var def = ctx.content.enemies().get(e.type);
                    ctx.ui.showResolve(e.id, def != null ? def.displayName() : e.type, def != null ? def.line("rende") : null);
                } else {
                    ctx.sim.submit(new Command.Attack(hoverEnemy, true));
                    attacking = true;
                }
            } else if (hoverNpc != null) {
                boolean ctrl = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
                ctx.sim.submit(ctrl ? new Command.Strike(hoverNpc) : new Command.Talk(hoverNpc));
            } else if (hoverContainer != null) ctx.sim.submit(new Command.OpenContainer(hoverContainer));
            else if (hoverExit != null) { // anda até a porta; chegando, entra
                var p = ctx.sim.area().spots().get(hoverExit.spot());
                ctx.sim.submit(new Command.MoveTo(p.x(), p.y()));
            } else moveToScreenPoint(screenX, screenY);
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            if (button != Input.Buttons.LEFT || !attacking) return false;
            attacking = false;
            ctx.sim.submit(new Command.ReleaseAttack()); // soltou: termina o golpe em curso e para
            return true;
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            if (paused || !Gdx.input.isButtonPressed(Input.Buttons.LEFT)) return false;
            if (ctx.sim.view().dialogue() != null || ctx.sim.view().trade() != null || ctx.ui.notebookOpen() || ctx.ui.inventoryOpen()
                    || ctx.ui.characterOpen() || hoverNpc != null || hoverContainer != null || attacking) return true;
            long tick = ctx.sim.view().clock().tick();
            if (tick - lastDragTick >= 6) { // segurar o botão: recalcula o caminho 5 vezes por segundo
                lastDragTick = tick;
                moveToScreenPoint(screenX, screenY);
            }
            return true;
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            // touchpad manda pedacinhos de passo: acumula até um passo inteiro (D-088)
            wheel += amountY;
            float step = Math.abs(amountY) >= 1f ? amountY : wheel; // roda comum: um entalhe, um passo
            if (Math.abs(step) >= 1f) {
                ctx.camera.zoomBy(Math.signum(step));
                wheel = 0;
            }
            return true;
        }

        private float wheel;
    }

    // ---------------------------------------------------------------- console

    private String runConsoleCommand(String line) {
        String[] p = line.trim().split("\\s+");
        WorldView v = ctx.sim.view();
        switch (p[0].toLowerCase(Locale.ROOT)) {
            case "ajuda":
                return "pos | tp X Y | ir X Y | area ID | hora [H] | avancar HORAS | esperar HORAS | dormir\n"
                        + "salvar [NOME] | carregar [NOME] | saves | npcs | cronica | agendar HORAS TEXTO\n"
                        + "falar NPC | escolher N | caderno [ABA 0-4] | sabe NPC\n"
                        + "telas (depuração): mochila | ficha | caderno [ABA] | mapa | comercio ID | conteiner ID | conversa NPC | pausa\n"
                        + "  opcoes | salvar | carregar (sem nome: abrem a tela) | menu | novo | epilogo | derrota | morte | documento ITEM\n"
                        + "  fechar | vt08 comercio|caderno|conversa|tudo|off (massa de teste do VT-08, só na tela)\n"
                        + "arcos | arco ID ESTAGIO | prop CHAVE ESTADO | status NPC SITUACAO | ato ID | epilogo\n"
                        + "trabalhar ID | comercio ID | abrir CONTEINER | mochila | ficha | dar ITEM [N] | dinheiro N\n"
                        + "fome N | vida | precos\n"
                        + "encontro ID | saude N | inimigos | equipar ITEM\n"
                        + "vel FATOR | zoom VALOR | semente | luz on/off | pos-fx on/off | colisao | hud | validar | sair\n"
                        + "aviso TEXTO | balao ID TEXTO | cursor (V7: HUD e mouse)";
            case "pos":
                return String.format(Locale.ROOT, "(%.2f, %.2f) em %s", v.playerX(), v.playerY(), v.areaId());
            case "tp":
                if (ctx.sim.nav().isBlockedAt(num(p, 1), num(p, 2))) {
                    double[] livre = pontoLivrePerto(num(p, 1), num(p, 2), 12);
                    if (livre == null) return "teletransporte recusado: nenhum ponto livre a 12 células do pedido";
                    irPerto(livre[0], livre[1], 0);
                    WorldView w = ctx.sim.view();
                    return String.format(Locale.ROOT, "teletransporte para (%.2f, %.2f): o ponto pedido estava bloqueado",
                            w.playerX(), w.playerY());
                }
                ctx.sim.submit(new Command.Teleport(num(p, 1), num(p, 2)));
                return "teletransporte pedido";
            case "ir":
                ctx.sim.submit(new Command.MoveTo(num(p, 1), num(p, 2)));
                return "andando";
            case "hora":
                if (p.length > 1) { // avança até a próxima vez que o relógio marcar essa hora
                    double target = num(p, 1) % 24, now = v.clock().minuteOfDay() / 60.0;
                    double delta = (target - now + 24) % 24;
                    ctx.sim.fastForward(Math.round(delta * v.clock().ticksPerHour()));
                }
                return v.clock().format() + " (tick " + v.clock().tick() + ")";
            case "falar":
                if (p.length < 2) return "use: falar NPC";
                ctx.sim.submit(new Command.Talk(p[1]));
                return "indo falar com " + p[1];
            case "escolher":
                chooseDialogue((int) num(p, 1) - 1);
                return "";
            case "caderno": {
                boolean was = ctx.ui.notebookOpen();
                fecharTudo();
                if (!was || p.length > 1) {
                    ctx.ui.toggleNotebook();
                    if (p.length > 1) ctx.ui.notebookTabTo((int) num(p, 1));
                }
                return "";
            }
            case "arcos": {
                StringBuilder sb = new StringBuilder();
                GameClockStamp stamp = new GameClockStamp(v);
                for (var def : ctx.content.arcs().values()) {
                    var state = v.arcs().get(def.id());
                    String outcome = ctx.sim.arcOutcome(def.id());
                    sb.append(def.id()).append(": ").append(state.stage()).append(outcome != null
                            ? " (desfecho " + outcome + ")" : " (prazo: " + stamp.format(state.deadline()) + ")").append("\n");
                }
                return sb.length() == 0 ? "nenhum arco" : sb.toString().trim();
            }
            case "arco":
                if (p.length < 3) return "use: arco ID ESTAGIO";
                if (!ctx.content.arcs().containsKey(p[1])) return "arco inexistente: " + p[1];
                if (ctx.content.arcs().get(p[1]).stage(p[2]) == null)
                    return "estágios de " + p[1] + ": " + String.join(", ", ctx.content.arcs().get(p[1]).stages().keySet());
                ctx.sim.applyNow(List.of(new Effect.Arc(p[1], p[2])));
                return p[1] + " agora em " + v.arcs().get(p[1]).stage();
            case "prop":
                if (p.length < 3) return "use: prop CHAVE ESTADO";
                if (ctx.content.keyedProp(p[1]) == null) return "nenhum prop com a chave " + p[1];
                if (!ctx.content.keyedProp(p[1]).stateMap().containsKey(p[2]))
                    return "estados de " + p[1] + ": " + String.join(", ", ctx.content.keyedProp(p[1]).stateMap().keySet());
                ctx.sim.applyNow(List.of(new Effect.SetProp(p[1], p[2])));
                return p[1] + ": " + p[2];
            case "status":
                if (p.length < 3 || !ctx.content.npcs().containsKey(p[1])) return "use: status NPC present|away|departed|dead";
                if (!etrava.sim.content.NpcDef.STATUSES.contains(p[2])) return "situação inválida: " + p[2];
                ctx.sim.applyNow(List.of(new Effect.NpcStatus(p[1], p[2])));
                return p[1] + ": " + v.npcStatus(p[1]);
            case "ato": // comete um ato onde o jogador está: só pesa para quem estiver vendo
                if (p.length < 2 || !ctx.content.deeds().containsKey(p[1]))
                    return "atos: " + String.join(", ", ctx.content.deeds().keySet());
                ctx.sim.applyNow(List.of(new Effect.Deed(p[1])));
                return v.chronicle().get(v.chronicle().size() - 1).text();
            case "mapa": {
                boolean was = ctx.ui.mapOpen();
                fecharTudo();
                if (!was) ctx.ui.toggleMap();
                return "";
            }
            case "epilogo": {
                List<String> lines = v.epilogue().isEmpty() ? ctx.sim.previewEpilogue() : v.epilogue();
                if (lines.isEmpty()) return "sem epílogo no conteúdo";
                ctx.ui.showEpilogue(lines);
                return v.epilogue().isEmpty() ? "prévia: o capítulo ainda não terminou" : "";
            }
            case "sabe": {
                if (p.length < 2) return "use: sabe NPC";
                StringBuilder sb = new StringBuilder("opinião " + v.opinion(p[1]) + " · " + v.npcStatus(p[1]) + "\n");
                v.memories(p[1]).forEach(m -> sb.append("lembra: ").append(m.type()).append(" (").append(m.subject())
                        .append(", dia ").append(m.day()).append(")\n"));
                v.npcKnowledge(p[1]).values().forEach(k -> sb.append(k.fact()).append(" (").append(k.version())
                        .append(", ").append(k.certainty()).append(", ").append(k.source()).append(")\n"));
                return sb.toString().trim();
            }
            case "trabalhar":
                if (p.length < 2) return "trabalhos: " + String.join(", ", ctx.content.jobs().keySet());
                ctx.sim.submit(new Command.Work(p[1]));
                return ctx.sim.economy().canWork(ctx.content.jobs().get(p[1])) ? "trabalhando" : "agora não dá (hora, quem dá, ou já feito hoje)";
            case "mochila": {
                boolean was = ctx.ui.inventoryOpen();
                fecharTudo();
                if (!was) ctx.ui.toggleInventory();
                return "";
            }
            case "ficha": {
                boolean was = ctx.ui.characterOpen();
                fecharTudo();
                if (!was) ctx.ui.toggleCharacter();
                return "";
            }
            case "abrir":
                if (p.length < 2) return "contêineres: " + String.join(", ", ctx.content.containers().keySet());
                ctx.sim.submit(new Command.OpenContainer(p[1]));
                return "indo até " + p[1];
            case "comercio":
                if (p.length < 2) return "comércios: " + String.join(", ", ctx.content.merchants().keySet());
                fecharTudo();
                ctx.sim.submit(new Command.OpenTrade(p[1]));
                return "abrindo " + p[1];
            case "conteiner": { // como "abrir", mas põe o jogador ao lado (depuração, capturas)
                if (p.length < 2 || !ctx.content.containers().containsKey(p[1]))
                    return "contêineres: " + String.join(", ", ctx.content.containers().keySet());
                fecharTudo();
                double[] at = ctx.sim.economy().containerPoint(ctx.content.containers().get(p[1]));
                if (at == null) return "esse contêiner não está nesta área (" + v.areaId() + ")";
                irPerto(at[0], at[1], 0);
                ctx.sim.submit(new Command.OpenContainer(p[1]));
                return "abrindo " + p[1];
            }
            case "conversa": { // como "falar", mas põe o jogador ao lado do NPC (depuração, capturas)
                if (p.length < 2) return "use: conversa NPC";
                var npc = ctx.sim.stateWorld().npcs.get(p[1]);
                if (npc == null || !npc.present() || npc.hidden) return p[1] + " não está presente";
                if (!v.areaId().equals(npc.areaId)) return p[1] + " está em " + npc.areaId + "; use: area " + npc.areaId;
                fecharTudo();
                irPerto(npc.x, npc.y, 1);
                ctx.sim.submit(new Command.Talk(p[1]));
                return "falando com " + p[1];
            }
            case "pausa":
                fecharTudo();
                openPause();
                return "";
            case "opcoes":
                fecharTudo();
                ctx.menu.showPause();
                ctx.menu.showOptions(ctx.menu::showPause);
                return "";
            case "menu":
                fecharTudo();
                ctx.menu.showMain(!saveSlots(false).isEmpty());
                Gdx.input.setInputProcessor(ctx.menuInput);
                return "";
            case "creditos": { // P0-03: a tela de créditos, do menu principal ou ("creditos epilogo") do epílogo
                if (p.length > 1 && p[1].equals("epilogo")) {
                    List<String> lines = v.epilogue().isEmpty() ? ctx.sim.previewEpilogue() : v.epilogue();
                    if (lines.isEmpty()) return "sem epílogo no conteúdo";
                    ctx.ui.showEpilogue(lines);
                    ctx.ui.abrirCreditos(lines);
                    return "";
                }
                fecharTudo();
                boolean continuar = !saveSlots(false).isEmpty();
                ctx.menu.showMain(continuar);
                ctx.menu.showCredits(() -> ctx.menu.showMain(continuar));
                Gdx.input.setInputProcessor(ctx.menuInput);
                return "";
            }
            case "novo":
                fecharTudo();
                ctx.menu.showMain(!saveSlots(false).isEmpty());
                ctx.menu.showNewGame();
                Gdx.input.setInputProcessor(ctx.menuInput);
                return "";
            case "derrota": {
                fecharTudo();
                List<String> lines = new ArrayList<>();
                lines.add(ctx.texts.get("derrota.acorda", 9L));
                lines.add(ctx.texts.get("derrota.dinheiro", ctx.ui.coins(12)));
                lines.add(ctx.texts.get("derrota.itens", itemNames(List.of("pao", "faca"))));
                lines.add(ctx.texts.get("derrota.achou", "Avel"));
                ctx.ui.showWake(lines);
                return "";
            }
            case "morte": {
                fecharTudo();
                List<String> lines = new ArrayList<>();
                lines.add(ctx.texts.get("morte.texto"));
                var chronicle = v.chronicle();
                for (int i = Math.max(0, chronicle.size() - 4); i < chronicle.size(); i++) lines.add(chronicle.get(i).text());
                if (chronicle.isEmpty()) lines.add("Avel fechou a oficina e ninguém perguntou por quê.");
                Map<String, String> saves = new java.util.LinkedHashMap<>();
                saves.put("rapido", ctx.texts.get("morte.save.rapido", 3, "14:20"));
                saves.put("auto_1", ctx.texts.get("morte.save.auto", 2, "08:05"));
                ctx.ui.showDeath(lines, saves);
                return "";
            }
            case "rendido": { // a folha de decidir sobre um rendido (depuração, capturas); nada acontece com ninguém
                fecharTudo();
                ctx.ui.showResolve("teste", "Salteador", "Chega. Eu me rendo, deixa eu ir.");
                return "";
            }
            case "documento": {
                var docs = ctx.content.items().values().stream().filter(i -> i.document()).map(i -> i.id()).toList();
                if (p.length < 2 || !docs.contains(p[1])) return "documentos: " + String.join(", ", docs);
                fecharTudo();
                var item = ctx.content.items().get(p[1]);
                ctx.ui.showDocument(item.displayName(), item.text() != null ? item.text() : item.description());
                return "";
            }
            case "fechar":
                fecharTudo();
                return "";
            case "vt08": {
                String what = p.length > 1 ? p[1] : "tudo";
                if (!List.of("comercio", "caderno", "conversa", "tudo", "off").contains(what))
                    return "use: vt08 comercio|caderno|conversa|tudo|off";
                fecharTudo();
                if (what.equals("off")) return "massa desligada";
                ctx.massa.ligar(what);
                if (what.equals("caderno") || what.equals("tudo")) ctx.ui.toggleNotebook();
                return "massa do VT-08: " + what + " (só na tela; o jogo não muda)";
            }
            case "dar":
                if (p.length < 2 || !ctx.content.items().containsKey(p[1]))
                    return "itens: " + String.join(", ", ctx.content.items().keySet());
                ctx.sim.applyNow(List.of(new Effect.Give(p[1], p.length > 2 ? (int) num(p, 2) : 1, 0)));
                return "recebeu " + p[1];
            case "dinheiro":
                ctx.sim.applyNow(List.of(new Effect.Give(null, 0, (int) num(p, 1))));
                return v.money() + " moedas";
            case "encontro": // força um encontro de encounters.yaml, se o jogador estiver na área dele
                ctx.sim.applyNow(List.of(new Effect.Encounter(p[1])));
                return v.enemies().size() + " inimigo(s) na área";
            case "equipar":
                ctx.sim.submit(new Command.Equip(p[1]));
                ctx.sim.stepPaused();
                return "corpo: " + v.equipment();
            case "saude":
                ctx.sim.stateWorld().health = Math.max(1, Math.min(ctx.sim.combat().maxHealth(), num(p, 1)));
                return "vida " + Math.round(v.health());
            case "inimigos": {
                StringBuilder sb = new StringBuilder();
                for (var e : v.enemies())
                    sb.append(String.format(Locale.ROOT, "%s %s vida %.0f (%.1f, %.1f)%n", e.id, e.state, e.health, e.x, e.y));
                return sb.length() == 0 ? "ninguém" : sb.toString().trim();
            }
            case "puxar": { // depuração (V3, capturas): traz os inimigos da área para 4 m do jogador
                var w = ctx.sim.stateWorld();
                int i = 0;
                for (var e : w.enemies) {
                    double a = 2 * Math.PI * i++ / Math.max(1, w.enemies.size()) + 0.6;
                    e.x = w.player.x + 4 * Math.cos(a);
                    e.y = w.player.y + 4 * Math.sin(a);
                    e.homeX = e.x;
                    e.homeY = e.y;
                    e.path.clear();
                }
                ctx.previous.clear();
                return w.enemies.size() + " inimigo(s) a 4 m";
            }
            case "fome":
                ctx.sim.stateWorld().hunger = Math.max(0, Math.min(100, num(p, 1)));
                return "fome " + v.hunger();
            case "vida": {
                StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "%d moedas · fome %.0f · carga %.1f/%.1f kg%n",
                        v.money(), v.hunger(), ctx.sim.economy().weight(), ctx.sim.economy().capacity()));
                v.skills().forEach((k, val) -> sb.append(String.format(Locale.ROOT, "%s %.1f  ", k, val)));
                sb.append("\nmochila ").append(v.inventory()).append("\ncorpo ").append(v.equipment());
                ctx.content.factionsInUse().forEach(f -> sb.append("\nreputação em ").append(f).append(": ")
                        .append(ctx.sim.economy().reputation(f)));
                return sb.toString();
            }
            case "precos": {
                StringBuilder sb = new StringBuilder("modificadores: " + ctx.sim.stateWorld().priceMods + "\n");
                for (var m : ctx.content.merchants().values()) {
                    sb.append(m.id()).append(": ");
                    for (var e : m.stockList()) {
                        var item = ctx.content.items().get(e.item());
                        sb.append(e.item()).append(" ").append(ctx.sim.economy().buyPrice(m, item)).append("  ");
                    }
                    sb.append("\n");
                }
                return sb.toString().trim();
            }
            case "esperar":
                ctx.sim.submit(new Command.Wait((int) num(p, 1)));
                return "esperando";
            case "dormir":
                ctx.sim.submit(new Command.Sleep());
                return "dormindo até de manhã";
            case "area":
                if (p.length < 2) return "áreas: " + String.join(", ", ctx.content.areas().keySet());
                if (ctx.content.area(p[1]) == null) return "área inexistente: " + p[1];
                ctx.sim.submit(new Command.EnterArea(p[1], null));
                return "indo para " + p[1];
            case "salvar":
                if (p.length < 2) { // sem nome: a tela de salvar
                    fecharTudo();
                    openPause();
                    ctx.menu.showSlots(true, ctx.menu::showPause);
                    return "";
                }
                return saveGame(p[1]);
            case "carregar":
                if (p.length < 2) {
                    fecharTudo();
                    ctx.menu.showPause();
                    ctx.menu.showSlots(false, ctx.menu::showPause);
                    return "";
                }
                return loadGame(p[1]);
            case "saves": {
                StringBuilder sb = new StringBuilder();
                java.io.File[] files = UserDirs.saves().toFile().listFiles((d, n) -> n.endsWith(SaveGame.EXTENSION));
                if (files != null) {
                    for (java.io.File f : files) {
                        SaveGame.Meta m = SaveGame.readMeta(f.toPath());
                        sb.append(f.getName().replace(SaveGame.EXTENSION, "")).append(": ")
                                .append(m == null ? "ilegível" : "Dia " + m.day() + ", " + m.time() + ", " + m.areaId())
                                .append("\n");
                    }
                }
                return sb.length() == 0 ? "nenhum save" : sb.toString().trim();
            }
            case "npcs": {
                StringBuilder sb = new StringBuilder();
                for (String id : ctx.content.npcs().keySet()) {
                    ActorView n = v.npc(id);
                    sb.append(String.format(Locale.ROOT, "%s: %s em %s (%.1f, %.1f)%n", id, n.activity(),
                            v.npcArea(id), n.x(), n.y()));
                }
                return sb.toString().trim();
            }
            case "cronica": {
                StringBuilder sb = new StringBuilder();
                List<etrava.sim.world.ChronicleEntry> all = v.chronicle();
                for (int i = Math.max(0, all.size() - 10); i < all.size(); i++) {
                    sb.append("tick ").append(all.get(i).tick()).append(" [").append(all.get(i).type()).append("] ")
                            .append(all.get(i).text()).append("\n");
                }
                return sb.length() == 0 ? "crônica vazia" : sb.toString().trim();
            }
            case "agendar": { // agendar HORAS TEXTO — cria um evento que interrompe sono e espera
                long at = v.clock().tick() + Math.round(num(p, 1) * v.clock().ticksPerHour());
                String text = p.length > 2 ? String.join(" ", java.util.Arrays.copyOfRange(p, 2, p.length)) : "evento";
                ctx.sim.schedule(at, true, List.of(new Effect.Chronicle("depuracao", "", text)));
                return "agendado para daqui a " + p[1] + " h";
            }
            case "avancar":
                ctx.sim.fastForward((long) (num(p, 1) * v.clock().ticksPerHour()));
                return "agora: " + v.clock().format();
            case "vel":
                ctx.timeScale = (float) Math.max(0, Math.min(20, num(p, 1)));
                return "velocidade x" + ctx.timeScale;
            case "zoom":
                ((IsoCameraRig) ctx.camera).setPixelScale((int) num(p, 1));
                return "zoom: cada pixel de arte ocupa " + (int) num(p, 1) + " px da tela (0 = vista de longe, 1 a 4)";
            case "semente":
                return "semente " + v.seed();
            case "luz":
                ctx.scene.lightingEnabled = onOff(p);
                return "luz " + (ctx.scene.lightingEnabled ? "ligada" : "desligada");
            case "presenca":
                if (ctx.scene != null) ctx.scene.presenceEnabled = p.length < 2 || !p[1].equals("off");
                return "luz de presença " + (ctx.scene != null && ctx.scene.presenceEnabled ? "ligada" : "desligada");
            case "pos-fx":
                ctx.scene.postEnabled = onOff(p);
                return "pós-processamento " + (ctx.scene.postEnabled ? "ligado" : "desligado");
            case "colisao":
                ctx.showCollision = !ctx.showCollision;
                return "";
            case "hud":
                ctx.showHud = !ctx.showHud;
                return "";
            case "validar":
                ContentValidator.Report report = ContentValidator.validate(options.contentDir(), options.assetsDir());
                List<String> out = new ArrayList<>(report.errors());
                for (String w : report.warnings()) out.add("aviso: " + w);
                return out.isEmpty() ? "conteúdo válido" : String.join("\n", out);
            case "console":
                if (ctx.console == null) return "o console só existe com --debug";
                ctx.console.toggle();
                return "";
            case "aviso": // depuração (V7, capturas): um bilhete de aviso com o texto dado
                ctx.hud.aviso(line.trim().substring(Math.min(line.trim().length(), 5)).trim());
                return "";
            case "balao": // depuração (V7, capturas): balão de fala: balao ID texto
                if (p.length < 3) return "use: balao ID TEXTO (jogador para o jogador)";
                ctx.balloons.removeIf(b -> b[0].equals(p[1]));
                ctx.balloons.add(new Object[] {p[1], line.trim().substring(line.trim().indexOf(p[1]) + p[1].length()).trim(), 60f});
                return "";
            case "cursor": // depuração (V7): o cursor atual e se o mouse está sobre a interface
                return ctx.hud.ui().cursorAtual() + (overInterface() ? " (sobre a interface)" : "");
            case "sair":
                Gdx.app.exit();
                return "";
            default:
                return "comando desconhecido: " + p[0] + " (digite 'ajuda')";
        }
    }

    /** Fecha toda tela aberta por comando (depuração): janelas, caderno, folhas, comércio, conversa, menu e a massa do VT-08. */
    private void fecharTudo() {
        ctx.massa.desligar();
        ctx.ui.closeWindows();
        ctx.ui.closeNotebook();
        ctx.ui.closeDeath();
        if (ctx.sim != null) {
            if (ctx.sim.view().trade() != null) ctx.sim.submit(new Command.CloseTrade());
            if (ctx.sim.view().dialogue() != null) ctx.sim.submit(new Command.LeaveDialogue());
        }
        if (ctx.menu.isOpen() && ctx.menu.inGame()) ctx.menu.close();
    }

    /** Põe o jogador num ponto livre perto de (x, y), a {@code raio} de distância se possível (depuração). */
    private void irPerto(double x, double y, double raio) {
        double[][] desvios = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0.7, 0.7}, {-0.7, 0.7}, {0.7, -0.7}, {-0.7, -0.7},
                {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {0, 0}};
        for (double[] d : desvios) {
            double tx = x + d[0] * Math.max(raio, 0.5), ty = y + d[1] * Math.max(raio, 0.5);
            ctx.sim.submit(new Command.Teleport(tx, ty));
            List<SimEvent> events = ctx.sim.stepPaused();
            if (!events.isEmpty()) handleEvents(events);
            WorldView w = ctx.sim.view();
            if (Math.hypot(w.playerX() - tx, w.playerY() - ty) < 0.01) {
                ctx.camera.snapTo(w.playerX(), w.playerY());
                ctx.previous.clear();
                capturePrevious(w);
                return;
            }
        }
    }

    /** O centro de célula livre mais perto de (x, y), em anéis de até {@code raio} células; null se não houver (depuração). */
    private double[] pontoLivrePerto(double x, double y, int raio) {
        int cx = (int) Math.floor(x), cy = (int) Math.floor(y);
        for (int r = 1; r <= raio; r++) {
            double melhor = Double.MAX_VALUE;
            double[] achado = null;
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    if (!ctx.sim.nav().inBounds(cx + dx, cy + dy)) continue;
                    double tx = cx + dx + 0.5, ty = cy + dy + 0.5;
                    if (ctx.sim.nav().isBlockedAt(tx, ty)) continue;
                    double d = Math.hypot(tx - x, ty - y);
                    if (d < melhor) {
                        melhor = d;
                        achado = new double[] {tx, ty};
                    }
                }
            }
            if (achado != null) return achado;
        }
        return null;
    }

    /** Escreve um tick como "Dia N, HH:MM" (para o console). */
    private static final class GameClockStamp {
        private final etrava.sim.time.GameClock clock;

        GameClockStamp(WorldView v) {
            clock = new etrava.sim.time.GameClock(v.clock().ticksPerDay());
        }

        String format(long tick) {
            clock.setTick(tick);
            return clock.format();
        }
    }

    private static boolean onOff(String[] parts) {
        if (parts.length < 2) throw new IllegalArgumentException("use on ou off");
        return parts[1].equalsIgnoreCase("on");
    }

    private static double num(String[] parts, int index) {
        if (index >= parts.length) throw new IllegalArgumentException("faltou um número");
        try {
            return Double.parseDouble(parts[index].replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("número inválido: " + parts[index]);
        }
    }

    // ---------------------------------------------------------------- medição e teste de resistência

    /**
     * Medição de desempenho (AT-17, {@code --bench=SEGUNDOS}): sem V-Sync nem limite, descarta os
     * três primeiros segundos, mede os seguintes e grava no log a média, o 1% pior e a memória.
     */
    private final class Bench {
        private static final float WARMUP = 3f;
        private final float[] times = new float[1 << 20];
        private int count, calls0;
        private float elapsed;

        void frame() {
            float raw = Gdx.graphics.getDeltaTime();
            elapsed += raw;
            if (elapsed < WARMUP) return;
            if (count == 0) calls0 = ctx.scene.totalRenderCalls();
            if (count < times.length) times[count++] = raw;
            if (elapsed < WARMUP + options.bench()) return;
            float[] sorted = java.util.Arrays.copyOf(times, count);
            java.util.Arrays.sort(sorted);
            double sum = 0;
            for (float t : sorted) sum += t;
            int worst = Math.max(1, count / 100);
            double low = 0;
            for (int i = count - worst; i < count; i++) low += sorted[i];
            Runtime rt = Runtime.getRuntime();
            String result = String.format(Locale.ROOT,
                    "BENCH área=%s %s NPCs=%d inimigos=%d %dx%d luz=%s pós=%s | média %.0f FPS | 1%% pior %.0f FPS | "
                            + "pior quadro %.1f ms | %d chamadas/quadro | heap %d MB | %s",
                    ctx.sim.view().areaId(), ctx.sim.view().clock().format(), ctx.sim.view().actors().size(),
                    ctx.sim.view().enemies().size(), Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight(),
                    ctx.scene.lightingEnabled, ctx.scene.postEnabled, count / sum, worst / low, sorted[count - 1] * 1000,
                    (ctx.scene.totalRenderCalls() - calls0) / Math.max(1, count),
                    (rt.totalMemory() - rt.freeMemory()) >> 20, Gdx.gl.glGetString(GL20.GL_RENDERER));
            LOG.info(result);
            System.out.println(result);
            Gdx.app.exit();
        }
    }

    /**
     * Jogador automático ({@code --bot=SEGUNDOS}): a cada instante faz alguma coisa ao acaso — anda,
     * conversa e escolhe falas, abre telas, compra, trabalha, dorme, luta, troca de área, salva e
     * carrega. Não testa se o jogo é bom; testa se ele aguenta horas de uso sem cair nem travar.
     */
    private final class Bot {
        private final java.util.Random rnd = new java.util.Random(options.seed() != null ? options.seed() : 7);
        private final MenuActions actions = new MenuActions();
        private float wait = 1f, elapsed;
        private int count;
        /** VT-01: quantas vezes a roda foi conferida depois de fechar um painel, e quantas não deu zoom. */
        private int zoomChecks, zoomFails;
        private boolean closedSomething;

        void update(float dt) {
            elapsed += dt;
            if (elapsed >= options.bot()) {
                Runtime rt = Runtime.getRuntime();
                String result = String.format(Locale.ROOT, "BOT terminou: %d ações em %.0f s, %s, heap %d MB", count, elapsed,
                        ctx.sim != null ? crashContext : "no menu", (rt.totalMemory() - rt.freeMemory()) >> 20)
                        + (options.panels() ? String.format(Locale.ROOT, "; VT-01 zoom: %d verificações, %d falhas", zoomChecks,
                                zoomFails) : "");
                LOG.info(result);
                System.out.println(result);
                Gdx.app.exit();
                return;
            }
            wait -= dt;
            if (wait > 0) return;
            wait = options.panels() ? 0.06f : 0.25f + rnd.nextFloat() * 1.4f;
            count++;
            if (count % 400 == 0) LOG.info("Bot: {} ações, {} s, {}", count, Math.round(elapsed), crashContext);
            act();
        }

        /**
         * Modo painéis (VT-01): abre um painel, rola com ele aberto, fecha com Esc — tudo pelo
         * processador de entrada de verdade, o mesmo do teclado e do mouse — e, com a tela
         * livre, confere que a roda muda o zoom.
         */
        private void panels() {
            WorldView v = ctx.sim.view();
            InputProcessor input = Gdx.input.getInputProcessor();
            boolean open = ctx.menu.isOpen() || (ctx.console != null && ctx.console.isOpen()) || ctx.ui.epilogueOpen() || v.dialogue() != null
                    || v.trade() != null || ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen();
            if (open) {
                if (rnd.nextInt(3) > 0) input.scrolled(0, rnd.nextBoolean() ? 1 : -1); // rola com o painel aberto
                else {
                    input.keyDown(Input.Keys.ESCAPE);
                    input.keyUp(Input.Keys.ESCAPE);
                    closedSomething = true;
                }
                return;
            }
            if (closedSomething) {
                closedSomething = false;
                int before = ctx.camera.pixelScale();
                float dir = before >= IsoCameraRig.MAX_PIXEL_SCALE ? 1 : before <= IsoCameraRig.MIN_PIXEL_SCALE ? -1
                        : rnd.nextBoolean() ? 1 : -1;
                input.scrolled(0, dir);
                zoomChecks++;
                if (ctx.camera.pixelScale() == before) {
                    zoomFails++;
                    LOG.warn("VT-01: a roda não mudou o zoom (escala {}, {})", before, crashContext);
                }
                return;
            }
            switch (rnd.nextInt(ctx.console != null ? 9 : 8)) {
                case 0 -> ctx.ui.toggleNotebook();
                case 1 -> ctx.ui.toggleInventory();
                case 2 -> ctx.ui.toggleCharacter();
                case 3 -> ctx.ui.toggleMap();
                case 4 -> openPause();
                case 5 -> {
                    if (!v.actors().isEmpty()) ctx.sim.submit(new Command.Talk(v.actors().get(rnd.nextInt(v.actors().size())).id()));
                }
                case 6 -> {
                    List<String> near = new ArrayList<>();
                    for (var c : ctx.content.containers().values()) if (ctx.sim.economy().containerPoint(c) != null) near.add(c.id());
                    if (!near.isEmpty()) ctx.sim.submit(new Command.OpenContainer(near.get(rnd.nextInt(near.size()))));
                    else ctx.sim.submit(new Command.MoveTo(v.playerX() + rnd.nextInt(21) - 10, v.playerY() + rnd.nextInt(21) - 10));
                }
                case 7 -> ctx.sim.submit(new Command.MoveTo(v.playerX() + rnd.nextInt(21) - 10, v.playerY() + rnd.nextInt(21) - 10));
                default -> ctx.console.toggle();
            }
        }

        private void act() {
            if (ctx.sim == null || (ctx.menu.isOpen() && !ctx.menu.inGame())) {
                actions.newGame("Bot", rnd.nextBoolean());
                return;
            }
            if (options.panels() && !ctx.ui.deathOpen()) {
                panels();
                return;
            }
            WorldView v = ctx.sim.view();
            if (ctx.menu.isOpen()) {
                if (rnd.nextInt(4) == 0 && actions.canSave()) actions.save("jogo_3");
                else ctx.menu.escape();
                return;
            }
            if (ctx.ui.deathOpen()) { // morreu: volta ao último save; sem save, começa outra vida
                String latest = null;
                long best = -1;
                for (String n : MenuUi.slotNames(false)) {
                    java.io.File f = savePath(n).toFile();
                    if (f.exists() && f.lastModified() > best) {
                        best = f.lastModified();
                        latest = n;
                    }
                }
                if (latest != null) loadGame(latest);
                if (ctx.sim.view().dead()) actions.newGame("Bot", false);
                ctx.ui.closeDeath();
                return;
            }
            if (ctx.ui.epilogueOpen()) {
                ctx.ui.closeEpilogue();
                return;
            }
            if (v.dialogue() != null) {
                DialogueView d = v.dialogue();
                if (rnd.nextInt(12) == 0) ctx.sim.submit(new Command.LeaveDialogue());
                else chooseDialogue(d.choices().isEmpty() ? 0 : rnd.nextInt(d.choices().size() + ctx.ui.askFacts().size()));
                return;
            }
            if (v.trade() != null) {
                var t = ctx.sim.tradeView();
                int r = rnd.nextInt(10);
                if (t == null || r < 3) ctx.sim.submit(new Command.CloseTrade());
                else if (r < 7 && !t.offers().isEmpty()) {
                    String item = t.offers().get(rnd.nextInt(t.offers().size())).item();
                    ctx.sim.submit(t.container() ? new Command.TakeItem(item) : new Command.Buy(item));
                } else if (!t.container() && !t.wants().isEmpty()) {
                    ctx.sim.submit(new Command.Sell(t.wants().get(rnd.nextInt(t.wants().size())).item()));
                }
                return;
            }
            if (ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen()) {
                int r = rnd.nextInt(10);
                if (ctx.ui.notebookOpen() && r < 5) ctx.ui.notebookTab(rnd.nextBoolean() ? 1 : -1);
                else if (ctx.ui.inventoryOpen() && r < 5 && !v.inventory().isEmpty()) {
                    List<String> items = new ArrayList<>(v.inventory().keySet());
                    String item = items.get(rnd.nextInt(items.size()));
                    ctx.sim.submit(rnd.nextBoolean() ? new Command.UseItem(item) : new Command.Equip(item));
                } else {
                    ctx.ui.closeWindows();
                    ctx.ui.closeNotebook();
                }
                return;
            }
            paused = false;
            int r = rnd.nextInt(100);
            if (!v.enemies().isEmpty() && r < 45) { // há inimigos: metade do tempo, luta
                EnemyState e = v.enemies().get(rnd.nextInt(v.enemies().size()));
                switch (rnd.nextInt(6)) {
                    case 0 -> ctx.sim.submit(new Command.Ability(Combat.HEAVY));
                    case 1 -> ctx.sim.submit(new Command.Ability(Combat.PUSH));
                    case 2 -> ctx.sim.submit(new Command.Dodge(rnd.nextInt(3) - 1, rnd.nextInt(3) - 1));
                    case 3 -> ctx.sim.submit(new Command.Surrender());
                    case 4 -> ctx.sim.submit(new Command.ReleaseAttack());
                    default -> ctx.sim.submit(new Command.Attack(e.id, true));
                }
            } else if (r < 32) {
                ctx.sim.submit(new Command.MoveTo(v.playerX() + rnd.nextInt(31) - 15, v.playerY() + rnd.nextInt(31) - 15));
            } else if (r < 47 && !v.actors().isEmpty()) {
                String npc = v.actors().get(rnd.nextInt(v.actors().size())).id();
                ctx.sim.submit(rnd.nextInt(40) == 0 ? new Command.Strike(npc) : new Command.Talk(npc));
            } else if (r < 57 && !ctx.sim.openExits().isEmpty()) {
                var exit = ctx.sim.openExits().get(rnd.nextInt(ctx.sim.openExits().size()));
                var spot = ctx.sim.area().spots().get(exit.spot());
                ctx.sim.submit(new Command.MoveTo(spot.x(), spot.y()));
            } else if (r < 62) {
                List<String> near = new ArrayList<>();
                for (var c : ctx.content.containers().values()) if (ctx.sim.economy().containerPoint(c) != null) near.add(c.id());
                if (!near.isEmpty()) ctx.sim.submit(new Command.OpenContainer(near.get(rnd.nextInt(near.size()))));
            } else if (r < 68) {
                switch (rnd.nextInt(4)) {
                    case 0 -> ctx.ui.toggleNotebook();
                    case 1 -> ctx.ui.toggleInventory();
                    case 2 -> ctx.ui.toggleCharacter();
                    default -> ctx.ui.toggleMap();
                }
            } else if (r < 72) {
                ctx.sim.submit(new Command.Wait(1 + rnd.nextInt(3)));
            } else if (r < 74) {
                ctx.sim.submit(new Command.Sleep());
            } else if (r < 79 && !ctx.content.jobs().isEmpty()) {
                List<String> jobs = new ArrayList<>(ctx.content.jobs().keySet());
                ctx.sim.submit(new Command.Work(jobs.get(rnd.nextInt(jobs.size()))));
            } else if (r < 83 && !ctx.content.merchants().isEmpty()) {
                List<String> shops = new ArrayList<>(ctx.content.merchants().keySet());
                ctx.sim.submit(new Command.OpenTrade(shops.get(rnd.nextInt(shops.size()))));
            } else if (r < 85) {
                captureThumb();
                saveGame("rapido");
                writeThumb("rapido");
            } else if (r < 86) {
                loadGame("rapido");
            } else if (r < 88) {
                openPause();
            } else if (r < 91) { // atalho de desenvolvimento: exercita a troca de área e o carregamento de cenário
                List<String> areas = new ArrayList<>(ctx.content.areas().keySet());
                ctx.sim.submit(new Command.EnterArea(areas.get(rnd.nextInt(areas.size())), null));
            } else if (r < 93) {
                ctx.camera.zoomBy(rnd.nextBoolean() ? 1 : -1);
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
        ctx.ui.dispose();
        whitePx.dispose();
        assets.dispose();
        shapes.dispose();
        batch.dispose();
        font.dispose();
        if (ctx.hud != null) ctx.hud.dispose();
        if (tema != null) tema.dispose();
        if (panelTitleFont != null) panelTitleFont.dispose();
        titleFont.dispose();
        if (menuOverlayFont != null) menuOverlayFont.dispose();
        if (consoleFont != null) consoleFont.dispose();
        if (audio != null) audio.dispose();
        if (ctx.menu != null) ctx.menu.dispose();
        for (Texture t : thumbs.values()) t.dispose();
        if (thumbPending != null) thumbPending.dispose();
        if (ctx.console != null) ctx.console.dispose();
    }
}
