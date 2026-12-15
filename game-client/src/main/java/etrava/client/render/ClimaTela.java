package etrava.client.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import etrava.client.ui.Texts;
import etrava.sim.content.ContentDb;
import etrava.sim.world.Clima;
import java.util.Locale;

/**
 * F8-02: o clima na tela. Procedural, em espaço de tela, por cima do mundo e por baixo da interface.
 * O tempo vem de {@link Clima#tempo}; a mudança na virada do dia leva meia hora de jogo (sem estalo),
 * calculada só pela hora do relógio, sem estado. Cores da paleta (tools/art/paleta.yaml).
 */
public final class ClimaTela implements Disposable {
    /** Meia hora de jogo de transição na virada do dia. */
    public static final int TRANSICAO_MINUTOS = 30;
    private static final Color CHUVA = Color.valueOf("7A808A");      // ardósia
    private static final Color FINA = Color.valueOf("A39A8A");       // pedra clara
    private static final Color NUBLADO = Color.valueOf("3B4048");    // ardósia escura, fria
    private static final Color FUMACA = Color.valueOf("8C7E66");     // reboco, cinza-amarelado

    private SpriteBatch batch;
    private Texture ponto;
    private float tempo;
    /** Peso atual de cada tempo, para teste e depuração. */
    public float chuva, fina, nublado, fumaca;

    /** O tempo de hoje na região da área; {@code forcado} (console) vence o sorteio. Null: sem clima. */
    public static String tempoDe(ContentDb content, String areaId, long semente, int dia, String forcado) {
        if (forcado != null) return forcado;
        return Clima.tempo(Clima.regiaoDaArea(content, areaId), semente, dia);
    }

    /** A linha da data do HUD; com clima, "dia N de Mês · tempo · HH:MM" (chave hud.data_clima). */
    public static String linhaDoHud(ContentDb content, Texts texts, String areaId, long semente, int dia,
            int hora, int minuto, String forcado, String padrao) {
        var cal = Clima.calendario(content, Clima.regiaoDaArea(content, areaId));
        if (cal == null) return padrao;
        String hhmm = String.format(Locale.ROOT, "%02d:%02d", hora, minuto);
        String tempo = tempoDe(content, areaId, semente, dia, forcado);
        if (tempo == null) return texts.get("hud.data", String.valueOf(cal.diaDoMes(dia)), cal.mes(dia), hhmm);
        return texts.get("hud.data_clima", String.valueOf(cal.diaDoMes(dia)), cal.mes(dia), texts.get("clima." + tempo), hhmm);
    }

    /** Pesos do dia: o tempo de ontem some e o de hoje entra nos primeiros 30 minutos do dia. */
    public void definir(String hoje, String ontem, int minutoDoDia) {
        float w = Math.min(1f, minutoDoDia / (float) TRANSICAO_MINUTOS);
        w = w * w * (3 - 2 * w);
        chuva = peso("chuva", hoje, ontem, w);
        fina = peso("chuva_fina", hoje, ontem, w);
        nublado = peso("nublado", hoje, ontem, w);
        fumaca = peso("fumaca", hoje, ontem, w);
    }

    private static float peso(String id, String hoje, String ontem, float w) {
        return (id.equals(hoje) ? w : 0f) + (id.equals(ontem) ? 1f - w : 0f);
    }

    public void desenhar(float dt, boolean particulas) {
        if (chuva + fina + nublado + fumaca < 0.01f) return;
        if (batch == null) {
            batch = new SpriteBatch();
            Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pm.setColor(1f, 1f, 1f, 1f);
            pm.fill();
            ponto = new Texture(pm);
            pm.dispose();
        }
        tempo += dt;
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        Gdx.gl.glViewport(0, 0, w, h);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, w, h);
        batch.setTransformMatrix(batch.getTransformMatrix().idt());
        batch.enableBlending();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.begin();
        if (nublado > 0.01f) {
            batch.setColor(NUBLADO.r, NUBLADO.g, NUBLADO.b, 0.34f * nublado);
            batch.draw(ponto, 0, 0, w, h);
        }
        if (chuva > 0.01f || fina > 0.01f) { // o céu de chuva também abaixa a luz
            batch.setColor(NUBLADO.r, NUBLADO.g, NUBLADO.b, 0.12f * Math.max(chuva, fina));
            batch.draw(ponto, 0, 0, w, h);
        }
        if (fumaca > 0.01f) {
            batch.setColor(FUMACA.r, FUMACA.g, FUMACA.b, 0.10f * fumaca);
            batch.draw(ponto, 0, 0, w, h);
            // gradiente: mais denso perto do chão (embaixo da tela); faixas finas com bordas inteiras e sem
            // sobreposição (sobrepor dobra o alfa e desenha uma linha a cada faixa)
            int alto = Math.round(h * 0.6f), faixas = Math.max(1, alto / 4);
            for (int i = 0; i < faixas; i++) {
                int y0 = Math.round(i * alto / (float) faixas), y1 = Math.round((i + 1) * alto / (float) faixas);
                float t = 1f - (i + 0.5f) / faixas;
                batch.setColor(FUMACA.r, FUMACA.g, FUMACA.b, 0.20f * t * fumaca);
                batch.draw(ponto, 0, y0, w, y1 - y0);
            }
        }
        if (particulas) {
            if (chuva > 0.01f) traços(w, h, 190, 22, 1.5f, 1.6f, CHUVA, 0.85f * chuva, 1.0f);
            if (fina > 0.01f) traços(w, h, 120, 10, 1f, 1.2f, FINA, 0.5f * fina, 7.0f);
        }
        batch.setColor(1f, 1f, 1f, 1f);
        batch.end();
    }

    /** Traços em diagonal leve; posição por função do índice e do tempo, sem alocar nem sortear. */
    private void traços(int w, int h, int n, float comprimento, float largura, float velocidade, Color cor, float alfa, float sal) {
        int e = Math.max(1, Math.round(h / 720f)); // escala em pixels inteiros
        float vel = velocidade * h * 0.9f, deriva = 0.18f;
        batch.setColor(cor.r, cor.g, cor.b, alfa);
        for (int i = 0; i < n; i++) {
            float a = fracao(i * 12.9898f + sal), b = fracao(i * 78.233f + sal * 3f), c = 0.7f + 0.6f * fracao(i * 37.719f + sal);
            float y = h - ((b * h + tempo * vel * c) % (h + 40 * e)) + 20 * e;
            float x = a * (w + h * deriva) + (h - y) * deriva - h * deriva;
            x = Math.round(x);
            y = Math.round(y);
            // rotação de ~10 graus para a diagonal leve
            batch.draw(ponto, x, y, 0, 0, largura * e, comprimento * e * c, 1f, 1f, 10f, 0, 0, 1, 1, false, false);
        }
    }

    private static float fracao(float v) {
        double s = Math.sin(v) * 43758.5453;
        return (float) (s - Math.floor(s));
    }

    @Override
    public void dispose() {
        if (batch != null) batch.dispose();
        if (ponto != null) ponto.dispose();
        batch = null;
        ponto = null;
    }
}
