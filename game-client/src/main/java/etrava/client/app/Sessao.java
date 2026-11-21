package etrava.client.app;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import etrava.client.UserDirs;
import etrava.client.ui.MenuUi;
import etrava.sim.api.Simulation;
import etrava.sim.save.SaveGame;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Deflater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A partida em andamento: novo jogo, carregar, salvar, salvamento automático, lista de saves e miniaturas,
 * tempo jogado e o acumulador de ticks. A {@link Simulation} atual continua em {@code ctx.sim}, que esta classe atualiza.
 */
public final class Sessao {
    private static final Logger LOG = LoggerFactory.getLogger(Sessao.class);

    private final Contexto ctx;
    private final Apresentador apres;
    private final Entrada entrada;
    private final Runnable reconstruirCena;
    private final InputProcessor gameInput;
    /** Tempo real de jogo desta partida, em segundos (vai no cabeçalho do save). */
    public double playedSeconds;
    /** Tempo de quadro ainda não gasto em ticks da simulação. */
    public float accumulator;
    private final Map<String, Texture> thumbs = new HashMap<>();
    private Pixmap thumbPending;
    private int autosaveCount;

    public Sessao(Contexto ctx, Apresentador apres, Entrada entrada, Runnable reconstruirCena, InputProcessor gameInput) {
        this.ctx = ctx;
        this.apres = apres;
        this.entrada = entrada;
        this.reconstruirCena = reconstruirCena;
        this.gameInput = gameInput;
    }

    public void dispose() {
        for (Texture t : thumbs.values()) t.dispose();
        if (thumbPending != null) thumbPending.dispose();
    }

    /** Põe uma simulação em jogo (novo jogo ou carregado) e fecha os menus. */
    public void startGame(Simulation s) {
        ctx.sim = s;
        playedSeconds = 0;
        apres.strikes.clear();
        reconstruirCena.run();
        entrada.lastDirX = entrada.lastDirY = 0;
        ctx.paused = false;
        entrada.attacking = false;
        ctx.balloons.clear();
        apres.floaters.clear();
        ctx.ui.closeWindows();
        ctx.ui.closeNotebook();
        ctx.ui.closeDeath();
        ctx.menu.close();
        Gdx.input.setInputProcessor(gameInput);
    }

    /** Lista de saves para o menu: os três manuais, o rápido e os automáticos. */
    public List<MenuUi.Slot> saveSlots(boolean saving) {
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
    public void captureThumb() {
        if (thumbPending != null) thumbPending.dispose();
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        Pixmap full = Pixmap.createFromFrameBuffer(0, 0, w, h);
        thumbPending = new Pixmap(192, 108, Pixmap.Format.RGBA8888);
        thumbPending.setFilter(Pixmap.Filter.BiLinear);
        thumbPending.drawPixmap(full, 0, 0, w, h, 0, 0, 192, 108);
        full.dispose();
    }

    public void writeThumb(String name) {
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

    public Path savePath(String name) {
        return UserDirs.saves().resolve(name + SaveGame.EXTENSION);
    }

    public String saveGame(String name) {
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
    public String loadGame(String name) {
        entrada.esperaT = 0.6f;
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

    /**
     * R1-11 (RF-427): relê {@code content/} sem reiniciar. Salva a partida num arquivo temporário, carrega o
     * conteúdo de novo e, se ele não tiver problema, recria a simulação a partir desse save com o conteúdo novo
     * e reconstrói a área atual. Conteúdo com problema (ou save que não abre com ele): nada é trocado e a
     * resposta lista o porquê. O tempo jogado e o acumulador da sessão não mudam.
     */
    public static String recarregarConteudo(Contexto ctx, Path contentDir, Runnable reconstruirCena) {
        Path temp = null;
        try {
            temp = java.nio.file.Files.createTempFile("etrava-recarregar-", SaveGame.EXTENSION);
            ctx.sim.save(temp, LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            long t0 = System.nanoTime();
            etrava.sim.content.ContentDb novo = etrava.sim.content.ContentDb.load(contentDir);
            if (!novo.problems().isEmpty()) {
                LOG.warn("Recarregar: conteúdo com {} problema(s); nada foi trocado", novo.problems().size());
                return "conteúdo com " + novo.problems().size() + " problema(s); nada foi trocado:\n"
                        + String.join("\n", novo.problems());
            }
            Simulation s = Simulation.load(novo, temp);
            etrava.sim.content.ContentDb antigoConteudo = ctx.content;
            Simulation antigaSim = ctx.sim;
            ctx.content = novo;
            ctx.sim = s;
            try {
                reconstruirCena.run();
            } catch (RuntimeException e) { // a cena nova não montou: volta tudo como estava
                ctx.content = antigoConteudo;
                ctx.sim = antigaSim;
                reconstruirCena.run();
                throw e;
            }
            ctx.balloons.clear();
            LOG.info("Conteúdo recarregado em {} ms", (System.nanoTime() - t0) / 1_000_000);
            return "conteúdo recarregado (" + s.view().areaId() + ", " + s.view().clock().format() + ")";
        } catch (SaveGame.SaveException e) {
            LOG.warn("Recarregar: falhou", e);
            return "não recarregado; nada foi trocado: " + e.getMessage();
        } catch (java.io.IOException | RuntimeException e) {
            LOG.warn("Recarregar: falhou", e);
            return "não recarregado; nada foi trocado: " + e;
        } finally {
            if (temp != null) {
                try {
                    java.nio.file.Files.deleteIfExists(temp);
                } catch (java.io.IOException e) {
                    LOG.warn("Arquivo temporário do recarregar não apagado: {}", temp);
                }
            }
        }
    }

    /** Salvamento automático rotativo em 3 arquivos, ao dormir e ao trocar de área (RF-361). */
    public void autosave() {
        entrada.esperaT = 0.6f;
        String name = "auto_" + (autosaveCount++ % 3 + 1);
        String result = saveGame(name);
        LOG.info("Salvamento automático: {}", result);
    }
}
