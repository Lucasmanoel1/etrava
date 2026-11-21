package etrava.client.app;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import etrava.client.LaunchOptions;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Medição e teste de resistência: {@code --bench}, {@code --bot} e {@code --paineis}. */
public final class Automatico {
    private static final Logger LOG = LoggerFactory.getLogger(etrava.client.EtravaGame.class);

    private final Contexto ctx;
    private final AcoesDoJogo acoes;
    private final LaunchOptions options;
    private Bench bench;

    public Automatico(Contexto ctx, AcoesDoJogo acoes) {
        this.ctx = ctx;
        this.acoes = acoes;
        this.options = ctx.options;
        if (options.bench() > 0) bench = new Bench();
    }

    /** Está medindo desempenho ({@code --bench})? */
    public boolean medindo() {
        return bench != null;
    }

    /** Fim de cada quadro: a medição do {@code --bench}. */
    public void frame() {
        if (bench != null) bench.frame();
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
}
