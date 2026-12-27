package etrava.client.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import etrava.sim.content.AssetManifest;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * O HUD sobre o cenário (V7): plaquinha de dia, hora e dinheiro, vida e fôlego, avisos em bilhetes,
 * balões de fala e rótulos. Desenhado no {@link Batch} do jogo, na mesma escala inteira k da
 * interface ({@link Escala}): as peças do {@link Tema} (filtro nearest) são ampliadas por k e a
 * fonte é a das telas (gerada em k vezes, reduzida a 1/k), então o texto fica no tamanho físico e nítido.
 * Todas as medidas aqui são em unidades da tela virtual (altura de 360 a 719); cada passada é
 * {@link #inicio} … {@link #fim}. Nada aqui é objetivo, marcador ou imperativo (PRD 10.1).
 * <p>
 * Não é um {@code Stage}: os limites da tela são garantidos pelo próprio desenho (tudo é preso a
 * uma margem de {@value #M} unidades das bordas).
 */
public final class Hud implements Disposable {
    private static final int M = 8, ICONE_BASE = 18;
    private static final float ENTRA = 0.3f, SAI = 0.35f;
    /** Onde fica a ponta da cauda do balão, a partir da borda esquerda da peça (pixels de arte). */
    private static final float CAUDA_X = 11f;
    private static final int MAX_AVISOS = 4;
    private static final Color NUMERO_DANO = new Color(0.95f, 0.45f, 0.38f, 1f);
    private static final Color PESADO_COR = new Color(1f, 0.84f, 0.63f, 1f), PERIGO = new Color(0.94f, 0.7f, 0.63f, 1f);
    private static final Color CUSTO = new Color(0.86f, 0.47f, 0.35f, 1f);
    private static final String ID_BALAO_DIR = "ui.balao_dir";

    private final Tema tema;
    private final boolean donoDoTema;
    private final Ui ui;
    /** Tinta (sem sombra, na escala das telas) e a mesma fonte com sombra, para texto solto sobre o cenário. */
    private final BitmapFont tinta, claro;
    private final Color cTinta, cClara;
    private final GlyphLayout lay = new GlyphLayout();
    private final Matrix4 proj = new Matrix4(), salvo = new Matrix4();
    private final Color tmp = new Color();
    private final List<float[]> ocupados = new ArrayList<>();
    private final List<Aviso> avisos = new ArrayList<>();

    private Batch b;
    private float largura, altura;
    private int k = 1;
    /** Intensidade da vinheta de perigo (anda até o alvo) e um relógio para os pulsos. */
    private float perigoA, relogioT;
    /** Onde acaba a plaquinha do topo (e a linha de depuração): as linhas da rotina (F4-07) começam abaixo. */
    private float baixoDoTopo;

    private static final class Aviso {
        final String texto;
        float t, dur, y = Float.NaN;

        Aviso(String texto) {
            this.texto = texto;
            this.dur = Math.max(3.5f, 2f + texto.length() * 0.045f);
        }
    }

    /**
     * @param raiz     pasta {@code assets/}
     * @param manifest o manifesto de assets
     * @param tinta    a fonte das telas (sem sombra, escala 1/k)
     * @param claro    a mesma fonte com sombra (texto claro sobre o cenário)
     */
    public Hud(Path raiz, AssetManifest manifest, BitmapFont tinta, BitmapFont claro) {
        this(new Tema(raiz, manifest, tinta), true, tinta, claro);
    }

    /** O HUD sobre um tema compartilhado (quem o criou o descarta). */
    public Hud(Tema tema, BitmapFont tinta, BitmapFont claro) {
        this(tema, false, tinta, claro);
    }

    private Hud(Tema tema, boolean dono, BitmapFont tinta, BitmapFont claro) {
        this.tema = tema;
        this.donoDoTema = dono;
        this.ui = new Ui(tema);
        this.tinta = tinta;
        this.claro = claro;
        this.cTinta = tema.corViva("tinta_papel");   // balões e bilhetes são papel
        this.cClara = tema.corViva("tinta_clara");
    }

    public Tema tema() { return tema; }

    /** O {@link Ui} do HUD: é dele o cursor do mouse (apontar, falar, entrar, pegar, atacar, esperar). */
    public Ui ui() { return ui; }

    // ---------------------------------------------------------------- passada

    /** Começa uma passada de desenho em unidades da tela virtual; {@code telaL} × {@code telaA} em pixels. */
    public void inicio(Batch batch, int telaL, int telaA, int k) {
        this.b = batch;
        this.k = Math.max(1, k);
        largura = telaL / (float) this.k;
        altura = telaA / (float) this.k;
        ui.escala(this.k);
        ocupados.clear();
        salvo.set(batch.getProjectionMatrix());
        proj.setToOrtho2D(0, 0, largura, altura);
        batch.setProjectionMatrix(proj);
        batch.begin();
    }

    public void fim() {
        b.end();
        b.setProjectionMatrix(salvo);
        b.setColor(1, 1, 1, 1);
    }

    // ---------------------------------------------------------------- canto de cima: medalhão, dia, hora, dinheiro

    /**
     * U3 (maquete do U0): o medalhão com o céu da hora ({@link #medalhao}) no canto de cima à esquerda, a placa com "Dia N · HH:MM"
     * saindo de trás dele e a placa da bolsa com o dinheiro; sob elas, o estado (fome, carga, pausa) e a linha
     * de depuração quando houver.
     */
    public void topo(String relogio, int minutoDoDia, String tempo, String dinheiro, String status, String depuracao) {
        float mdW = largura("ui.medalhao", 46), mdH = altura("ui.medalhao", 46);
        float mx = 5, my = altura - 3 - mdH;
        float lh = claro.getLineHeight(), cap = claro.getCapHeight();
        float fh = Math.max(20, (float) Math.ceil(lh) + 6);
        float fx = mx + mdW - 16, fy = Math.round(altura - 13 - fh), centro = fy + fh / 2f;
        lay.setText(claro, relogio);
        float fw = (float) Math.ceil(16 + lay.width + 12);
        peca("ui.placa", fx, fy, fw, fh, 1f);
        lay.setText(claro, dinheiro);
        float dx = fx + fw + 5, dw = (float) Math.ceil(6 + ICONE_BASE + 4 + lay.width + 10);
        peca("ui.placa", dx, fy, dw, fh, 1f);
        float iy = Math.round(centro - ICONE_BASE / 2f);
        peca("ui.bolsa", dx + 6, iy, ICONE_BASE, ICONE_BASE, 1f);
        texto(claro, dinheiro, cClara, 1f, dx + 6 + ICONE_BASE + 4, centro + cap / 2f);
        texto(claro, relogio, cClara, 1f, fx + 16, centro + cap / 2f);

        medalhao(mx, my, mdW, mdH, minutoDoDia / 60f, tempo);

        float baixo = Math.min(my, fy);
        if (status != null && !status.isEmpty()) {
            texto(claro, status, cClara, 0.9f, fx + 16, fy - 3);
            baixo = Math.min(my, fy - 3 - lh);
        }
        if (depuracao != null && !depuracao.isEmpty()) {
            texto(claro, depuracao, cClara, 1f, mx, baixo - 3);
            baixo -= 3 + lh;
        }
        baixoDoTopo = baixo;
    }

    /**
     * O céu dentro do aro (D-204): noite por baixo, crepúsculo e dia por cima conforme a hora, o astro no caminho
     * dele, a nuvem do tempo de hoje e o horizonte da região, atrás do qual o astro nasce e se põe.
     */
    private void medalhao(float x, float y, float w, float h, float hora, String tempo) {
        boolean chove = "chuva".equals(tempo) || "chuva_fina".equals(tempo);
        boolean nuvem = "nublado".equals(tempo) || "fumaca".equals(tempo);
        float dia = rampa(hora, 6.2f, 8f) * (1 - rampa(hora, 17f, 18.6f));
        float claro = rampa(hora, 5f, 6f) * (1 - rampa(hora, 19f, 20.5f));
        camada("ceu_noite", x, y, 1f, 1f);
        camada("ceu_crepusculo", x, y, claro, 1f);
        camada("ceu_dia", x, y, dia, 1f);
        if (!chove) {
            astro("ceu_sol", x + w / 2f, y + h / 2f, (hora - 5.5f) / 14f);
            astro("ceu_lua", x + w / 2f, y + h / 2f, ((hora + 5f) % 24f) / 11f);
        }
        if (chove || nuvem) camada(chove ? "ceu_chuva" : "ceu_nuvem", x, y, 1f, 0.45f + 0.35f * claro + 0.2f * dia);
        camada("caldris".equals(tema.pele()) ? "ceu_chamines" : "ceu_serra", x, y, 1f, 0.7f + 0.3f * claro);
        peca("ui.medalhao", x, y, w, h, 1f);
    }

    /** 0 antes de {@code de}, 1 depois de {@code ate}, reto entre os dois. */
    static float rampa(float v, float de, float ate) { return MathUtils.clamp((v - de) / (ate - de), 0f, 1f); }

    /** O astro no arco do céu: {@code p} de 0 (nasce à esquerda) a 1 (põe-se à direita); fora disso não aparece. */
    private void astro(String nome, float cx, float cy, float p) {
        com.badlogic.gdx.graphics.Texture t = tema.ornado(nome);
        if (t == null || p <= 0f || p >= 1f) return;
        float ax = cx - 9 * MathUtils.cos(MathUtils.PI * p), ay = cy - 9 + 15 * MathUtils.sin(MathUtils.PI * p);
        camada(nome, Math.round(ax - t.getWidth() / 2f), Math.round(ay - t.getHeight() / 2f), Math.min(1f, Math.min(p, 1 - p) / 0.05f), 1f);
    }

    /** Uma camada de {@code assets/ui/ornado/} no tamanho natural; sem o arquivo, nada. {@code luz} escurece a cor. */
    private void camada(String nome, float x, float y, float alfa, float luz) {
        com.badlogic.gdx.graphics.Texture t = alfa <= 0f ? null : tema.ornado(nome);
        if (t == null) return;
        b.setColor(luz, luz, luz, alfa);
        b.draw(t, x, y);
        b.setColor(1, 1, 1, 1);
    }

    /** S3: o que o corpo do jogador carrega, com o ícone, sob a placa do topo. */
    public void sinal(String icone, String frase) {
        float lh = claro.getLineHeight(), y = baixoDoTopo - 4;
        peca(icone, M + 4, Math.round(y - lh / 2f - 8), 16, 16, 1f);
        texto(claro, frase, cClara, 0.95f, M + 4 + 16 + 4, y);
        baixoDoTopo = y - Math.max(lh, 16);
    }

    /** F4-07: linhas discretas sob a plaquinha do topo (turno do dia, aluguel, despejo): texto claro com sombra, sem peça. */
    public void rotina(List<String> linhas) {
        float lh = claro.getLineHeight(), y = baixoDoTopo - 6;
        for (String l : linhas) {
            texto(claro, l, cClara, 0.9f, M + 4, y);
            y -= lh;
        }
    }

    // ---------------------------------------------------------------- perigo: vida baixa

    /** Vida abaixo de 25 %: as bordas da tela ficam vermelhas e pulsam (mais forte quanto menos vida). Antes do resto do HUD. */
    public void perigo(float vida, float vidaMax, float dt) {
        float frac = vidaMax <= 0 ? 1f : vida / vidaMax;
        float alvo = frac > 0f && frac < 0.25f ? 0.55f + 0.45f * (0.25f - frac) / 0.25f : 0f;
        perigoA += Math.signum(alvo - perigoA) * Math.min(Math.abs(alvo - perigoA), dt * 1.5f);
        relogioT += dt;
        if (perigoA <= 0.01f) return;
        float pulso = perigoA * (0.7f + 0.3f * MathUtils.sin(relogioT * MathUtils.PI2 / 1.2f));
        float[] alfas = {0.55f, 0.43f, 0.33f, 0.24f, 0.17f, 0.11f, 0.06f, 0.03f};
        for (int i = 0; i < alfas.length; i++) {
            b.setColor(0.6f, 0.03f, 0.02f, alfas[i] * pulso);
            moldura(i * 7, i * 7, largura - 14 * i, altura - 14 * i, 7);
        }
        b.setColor(1, 1, 1, 1);
    }

    /** Chegada por uma saída pela beira: a tela escura que clareia, com o nome do lugar no meio. */
    public void chegada(String nome, float alfa) {
        b.setColor(0.02f, 0.03f, 0.02f, alfa);
        b.draw(tema.pixel(), 0, 0, largura, altura);
        b.setColor(1, 1, 1, 1);
        tmp.set(cClara.r, cClara.g, cClara.b, Math.min(1f, alfa * 1.4f));
        lay.setText(claro, nome, tmp, largura, Align.center, false);
        claro.draw(b, lay, 0, Math.round(altura * 0.62f));
    }

    // ---------------------------------------------------------------- pé da tela: barra de ação

    /** Os encaixes da barra de ação, da esquerda para a direita. */
    public static final int GOLPE = 0, PESADO = 1, EMPURRAO = 2, ESQUIVA = 3;
    private static final int ACOES = 4, GAP = 5;
    private static final String[] ICONES = {"ui.ic_golpe", "ui.ic_pesado", "ui.ic_empurrao", "ui.ic_esquiva"};
    /** A tecla de cada encaixe; null é o clique do mouse (desenhado). */
    private static final String[] TECLAS = {null, "Q", "E", "Shift"};
    private final float[] recarga = new float[ACOES], brilho = new float[ACOES], treme = new float[ACOES];
    private final int[] segundos = new int[ACOES], custo = new int[ACOES];
    private final boolean[] semFolego = new boolean[ACOES];
    private final TextureRegion corte = new TextureRegion();
    /** 0 fora de luta, 1 em luta: anda em 0,2 s para os encaixes subirem e descerem. */
    private float luta;

    /** D-250: na briga, o que está na mão e o que a tecla X faz; sem briga, o encaixe do golpe é o de sempre. */
    private boolean naBriga;
    private TextureRegion mao;
    private String rotuloX;

    /**
     * D-250: o encaixe do golpe mostra a mão: {@code icone} do item, ou null = punho. {@code acaoX} é o que a tecla X faz
     * agora ("sacar", "guardar"), ou null se não há arma. Fora da briga, {@code naBriga} falso.
     */
    public void mao(boolean naBriga, TextureRegion icone, String acaoX) {
        this.naBriga = naBriga;
        this.mao = icone;
        this.rotuloX = naBriga ? acaoX : null;
    }

    /** O punho fechado, em pixels de arte: # contorno, o pele, + sombra. */
    private static final String[] PUNHO = {
        "................",
        "...####.####....",
        "..#oo#oo#oo###..",
        "..#oo#oo#oo#oo#.",
        "..#oo#oo#oo#oo#.",
        "..#o+#o+#o+#o+#.",
        ".##############.",
        ".#oooooooo#ooo#.",
        ".#ooooooo#oooo#.",
        ".#+oooooo#ooo+#.",
        "..#+oooooo##+#..",
        "...#++oooo++#...",
        "....#oooooo#....",
        "....#oooooo#....",
        "....#++++++#....",
        "................"};

    private void punho(float x, float y, float alfa) {
        for (int l = 0; l < PUNHO.length; l++)
            for (int c = 0; c < PUNHO[l].length(); c++) {
                char p = PUNHO[l].charAt(c);
                if (p == '.') continue;
                if (p == '#') b.setColor(0.1f, 0.06f, 0.05f, alfa);
                else if (p == 'o') b.setColor(0.8f, 0.58f, 0.43f, alfa);
                else b.setColor(0.56f, 0.36f, 0.27f, alfa);
                b.draw(tema.pixel(), x + c, y + PUNHO.length - 1 - l, 1, 1);
            }
        b.setColor(1, 1, 1, 1);
    }

    /** O encaixe pequeno da arma (X), à esquerda do frasco de vida: o que a tecla faz agora, escrito embaixo dela. */
    private void encaixeDaArma(float xDireita, float y, float alfa) {
        float w = largura("ui.encaixe_peq", 20), x = xDireita - w;
        peca("ui.encaixe_peq", x, y, w, w, alfa);
        peca("ui.ic_golpe", x + 2, y + 2, w - 4, w - 4, alfa);
        tecla("X", x - 4, y - 4, alfa);
        float s0 = pequena(claro, 0.75f);
        centrado(claro, rotuloX, cClara, alfa, x + w / 2f, y + w + 4 + claro.getCapHeight());
        claro.getData().setScale(s0);
    }

    /**
     * O estado de um encaixe neste quadro: {@code recargaFrac} é a fração que falta (0 = pronto), {@code seg} os
     * segundos que faltam, {@code semFolego} se o fôlego não paga o {@code custo}. Voltar a ficar pronto acende o encaixe uma vez.
     */
    public void acao(int i, float recargaFrac, int seg, boolean semFolego, int custo) {
        if (recarga[i] > 0f && recargaFrac <= 0f) brilho[i] = 0.6f;
        recarga[i] = Math.max(0f, Math.min(1f, recargaFrac));
        segundos[i] = seg;
        this.semFolego[i] = semFolego;
        this.custo[i] = custo;
    }

    /** A tecla foi apertada e a ação não vai sair: o encaixe treme. */
    public void recusa(int i) {
        if (i >= 0 && i < ACOES) treme[i] = 0.3f;
    }

    /**
     * O pé da tela (maquete U0): frasco de vida à esquerda e de fôlego à direita, com o número em cima; em luta,
     * entre eles, a placa com os encaixes (ícone, tecla, recarga, custo) e, à direita, o encaixe pequeno de
     * render-se. Fora de luta só os frascos, sobre um suporte, meio transparentes.
     */
    public void barraDeAcao(float vida, float vidaMax, float folego, float folegoMax, boolean emLuta, float dt) {
        luta = Math.max(0f, Math.min(1f, luta + (emLuta ? dt : -dt) / 0.2f));
        float e = luta * luta * (3 - 2 * luta);
        float fw = largura("ui.frasco_vida", 44), fh = altura("ui.frasco_vida", 48);
        float ew = largura("ui.encaixe_acao", 28);
        float slots = ACOES * ew + (ACOES - 1) * GAP, wLuta = slots + 2 * fw + 20, wFora = 2 * fw + 24;
        float wBarra = Math.round(wFora + (wLuta - wFora) * e);   // os frascos se afastam quando os encaixes sobem
        float x0 = Math.round((largura - wBarra) / 2f);
        float alfa = 0.85f + 0.15f * e;

        if (e < 1f) {
            float sw = largura("ui.suporte", 64), sh = altura("ui.suporte", 14);
            peca("ui.suporte", Math.round((largura - sw) / 2f), 10, sw, sh, (1f - e) * alfa);
        }
        if (e > 0f) {
            float desce = Math.round((1f - e) * 44);
            float pw = slots + 32, ph = 38;
            peca("ui.placa", Math.round((largura - pw) / 2f), 2 - desce, pw, ph, e);
            float sx = Math.round((largura - slots) / 2f);
            for (int i = 0; i < ACOES; i++) encaixe(i, sx + i * (ew + GAP), 8 - desce, ew, e, dt);
            render(Math.round((largura + wLuta) / 2f) + 2, 9 - desce, e);
            if (rotuloX != null) encaixeDaArma(Math.round((largura - wLuta) / 2f) - 2, 9 - desce, e);
        }
        frasco("ui.frasco_vida", x0, 3, fw, fh, vidaMax <= 0 ? 0 : vida / vidaMax, alfa);
        frasco("ui.frasco_folego", x0 + wBarra - fw, 3, fw, fh, folegoMax <= 0 ? 0 : folego / folegoMax, alfa);
        float s0 = pequena(claro, 0.8f), cap = claro.getCapHeight();
        Color suave = tema.corViva("tinta_suave");
        centrado(claro, Math.round(vida) + "/" + Math.round(vidaMax), suave, alfa, x0 + fw / 2f, 3 + fh + 4 + cap);
        centrado(claro, Math.round(folego) + "/" + Math.round(folegoMax), suave, alfa, x0 + wBarra - fw / 2f, 3 + fh + 4 + cap);
        claro.getData().setScale(s0);
    }

    /** Frasco: o vazio inteiro e, por cima, o cheio cortado na altura do líquido (linhas 9 a 43 de 48 da arte). */
    private void frasco(String id, float x, float y, float w, float h, float frac, float alfa) {
        peca("ui.frasco_vazio", x, y, w, h, alfa);
        TextureRegion cheio = tema.regiao(id);
        frac = Math.max(0f, Math.min(1f, frac));
        if (cheio == null || frac <= 0f) return;
        int topo = 9, fundo = 43, alto = cheio.getRegionHeight();
        int n = Math.round(fundo - (fundo - topo) * frac);
        corte.setRegion(cheio, 0, n, cheio.getRegionWidth(), alto - n);
        b.setColor(1, 1, 1, alfa);
        b.draw(corte, x, y, w, (alto - n) * h / alto);
        b.setColor(1, 1, 1, 1);
    }

    private void encaixe(int i, float x, float y, float ew, float alfa, float dt) {
        if (brilho[i] > 0) brilho[i] -= dt;
        if (treme[i] > 0) treme[i] -= dt;
        float dx = treme[i] > 0 ? Math.round(MathUtils.sin(treme[i] * 70f) * 2f) : 0;
        x += dx;
        peca("ui.encaixe_acao", x, y, ew, ew, alfa);
        float ic = largura(ICONES[i], 24), in = (ew - ic) / 2f;
        float a = alfa * (semFolego[i] ? 0.4f : 1f);
        if (i != GOLPE || !naBriga) peca(ICONES[i], x + in, y + in, ic, ic, a);
        else if (mao == null) punho(Math.round(x + (ew - 16) / 2f), Math.round(y + (ew - 16) / 2f), a);
        else {
            b.setColor(1, 1, 1, a);
            b.draw(mao, x + in, y + in, ic, ic);
            b.setColor(1, 1, 1, 1);
        }
        Color brasa = tema.corViva("brasa");
        if (recarga[i] > 0f) {
            setor(x + in, y + in, ic, recarga[i], 0.68f * alfa);
            noCentro(claro, String.valueOf(segundos[i]), cClara, alfa, x + ew / 2f, y + ew / 2f);
        } else if ((i == PESADO || i == EMPURRAO) && !semFolego[i]) {
            b.setColor(brasa.r, brasa.g, brasa.b, alfa * (0.3f + 0.15f * MathUtils.sin(relogioT * 3f)));
            moldura(x + 1, y + 1, ew - 2, ew - 2, 1);
        }
        if (brilho[i] > 0f) {
            float u = brilho[i] / 0.6f;
            b.setColor(brasa.r, brasa.g, brasa.b, alfa * u);
            moldura(x - 1, y - 1, ew + 2, ew + 2, 2);
        }
        b.setColor(1, 1, 1, 1);
        if (semFolego[i]) {
            float s0 = pequena(claro, 0.75f);
            lay.setText(claro, String.valueOf(custo[i]));
            texto(claro, String.valueOf(custo[i]), CUSTO, alfa, x + ew - 3 - lay.width, y + ew - 3);
            claro.getData().setScale(s0);
        }
        tecla(TECLAS[i], x - 3, y - 3, alfa);
    }

    /** O encaixe pequeno de render-se (R), à direita do frasco de fôlego. */
    private void render(float x, float y, float alfa) {
        float w = largura("ui.encaixe_peq", 20);
        peca("ui.encaixe_peq", x, y, w, w, alfa);
        peca("ui.ic_render", x + 2, y + 2, w - 4, w - 4, alfa);
        tecla("R", x + w - 8, y - 4, alfa);
    }

    /** Plaquinha de tecla com a letra; {@code nome} null desenha o mouse com o botão esquerdo em brasa. */
    private void tecla(String nome, float x, float y, float alfa) {
        float s0 = pequena(tinta, 0.72f);
        float th = altura("ui.tecla", 12);
        if (nome == null) {
            peca("ui.tecla", x, y, th, th, alfa);
            // o mouse em pixels de arte: corpo 6x8 de cantos cortados, botão esquerdo em brasa, fio sob os botões
            Color brasa = tema.corViva("brasa");
            float mx = x + 3, my = y + 2;
            b.setColor(cClara.r, cClara.g, cClara.b, alfa);
            b.draw(tema.pixel(), mx + 1, my, 4, 8);
            b.draw(tema.pixel(), mx, my + 1, 6, 6);
            b.setColor(0.12f, 0.09f, 0.08f, alfa);
            b.draw(tema.pixel(), mx + 1, my + 1, 4, 3);
            b.draw(tema.pixel(), mx + 3, my + 5, 2, 2);
            b.setColor(brasa.r, brasa.g, brasa.b, alfa);
            b.draw(tema.pixel(), mx + 1, my + 5, 2, 2);
            b.setColor(1, 1, 1, 1);
        } else {
            lay.setText(tinta, nome);
            boolean larga = nome.length() > 1;
            float tw = larga ? Math.max(largura("ui.tecla_larga", 24), (float) Math.ceil(lay.width) + 8) : th;
            peca(larga ? "ui.tecla_larga" : "ui.tecla", x, y, tw, th, alfa);
            noCentro(tinta, nome, cClara, alfa, x + tw / 2f, y + th / 2f + 0.5f);
        }
        tinta.getData().setScale(s0);
    }

    /** A sombra da recarga: um setor que começa no alto e gira no sentido do relógio, em pixels de arte. */
    private void setor(float x, float y, float lado, float frac, float alfa) {
        b.setColor(0f, 0f, 0f, alfa);
        int n = Math.round(lado);
        float c = n / 2f, limite = frac * 360f;
        for (int j = 0; j < n; j++) {
            int ini = -1;
            for (int i = 0; i <= n; i++) {
                boolean dentro = false;
                if (i < n) {
                    float ang = MathUtils.atan2(i + 0.5f - c, j + 0.5f - c) * MathUtils.radDeg;   // 0 no alto, horário
                    if (ang < 0) ang += 360f;
                    dentro = ang < limite;
                }
                if (dentro && ini < 0) ini = i;
                else if (!dentro && ini >= 0) {
                    b.draw(tema.pixel(), x + ini, y + j, i - ini, 1);
                    ini = -1;
                }
            }
        }
        b.setColor(1, 1, 1, 1);
    }

    // ---------------------------------------------------------------- avisos

    /** Um aviso entra como bilhete deslizando; o mesmo texto ainda na tela só reinicia o tempo. */
    public void aviso(String texto) {
        if (texto == null || texto.isBlank()) return;
        for (Aviso a : avisos) {
            if (a.texto.equals(texto) && a.t < a.dur - SAI) {
                a.t = Math.min(a.t, ENTRA);
                return;
            }
        }
        if (avisos.size() >= MAX_AVISOS) {
            Aviso velho = avisos.get(0);
            velho.t = Math.max(velho.t, velho.dur - SAI);
        }
        avisos.add(new Aviso(texto));
    }

    /** Tira todos os avisos da tela (novo jogo pelo console: o bilhete do jogo anterior não fica). */
    public void limparAvisos() { avisos.clear(); }

    /** Fitas no canto de cima à direita (losango e texto claro): o mais novo no alto, os outros descem; ninguém se sobrepõe. */
    public void avisos(float dt) {
        for (int i = avisos.size() - 1; i >= 0; i--) {
            Aviso a = avisos.get(i);
            a.t += dt;
            if (a.t >= a.dur) avisos.remove(i);
        }
        if (avisos.isEmpty()) return;
        float maxW = Math.min(largura * 0.4f, 24 * claro.getLineHeight());
        float los = largura(tema.pele() != null ? "ui.aviso" : "ui.losango", 10); // U5: o sinal de aviso ornado
        float y = altura - 11;
        for (int i = avisos.size() - 1; i >= 0; i--) {
            Aviso a = avisos.get(i);
            lay.setText(claro, a.texto, cClara, maxW - 27, Align.left, true);
            float w = (float) Math.ceil(lay.width) + 27;
            float h = Math.max((float) Math.ceil(lay.height) + 10, 18f);
            float alvo = y - h;
            a.y = Float.isNaN(a.y) ? alvo : a.y + (alvo - a.y) * Math.min(1f, dt * 14f);
            float desliza = 0f, alfa = 1f;
            if (a.t < ENTRA) {
                float u = 1f - a.t / ENTRA;
                desliza = u * u * u;
            } else if (a.t > a.dur - SAI) {
                alfa = 1f - (a.t - (a.dur - SAI)) / SAI;
            }
            float x = Math.round(largura - 9 - w + desliza * (w + 9));
            float ay = Math.round(a.y);
            peca("ui.placa", x, ay, w, h, alfa);
            float topo = Math.round(ay + (h + lay.height) / 2f);
            peca(tema.pele() != null ? "ui.aviso" : "ui.losango", x + 6, Math.round(topo - claro.getCapHeight() / 2f - los / 2f), los, los, alfa);
            if (alfa < 1f) lay.setText(claro, a.texto, tmp.set(cClara.r, cClara.g, cClara.b, alfa), maxW - 27, Align.left, true);
            claro.draw(b, lay, x + 20, topo);
            y = alvo - 4;
        }
    }

    // ---------------------------------------------------------------- sobre o cenário: balões e rótulos

    /**
     * Balão de fala: a ponta da cauda (embutida embaixo à esquerda da peça) fica em ({@code sx}, {@code sy}),
     * em pixels de tela com y para cima (a cabeça de quem fala). Quebra de linha numa largura máxima; sobe
     * para não cobrir outro balão ou rótulo já desenhado nesta passada.
     */
    public void balao(float sx, float sy, String texto, float alfa) {
        flutuante("ui.balao", texto, cTinta, Math.min(largura * 0.3f, 16 * tinta.getLineHeight()), sx, sy, CAUDA_X, alfa);
    }

    /** Rótulo escuro com o nome de quem (ou do que) está sob o mouse, centrado sobre o ponto. */
    public void rotulo(float sx, float sy, String texto, float alfa) {
        flutuante("ui.dica", texto, cClara, Math.min(largura * 0.3f, 16 * tinta.getLineHeight()), sx, sy, -1f, alfa);
    }

    private void flutuante(String id, String s, Color cor, float larguraMax, float sx, float sy, float dx, float alfa) {
        int[] p = tema.pad(id);
        tmp.set(cor.r, cor.g, cor.b, alfa);
        lay.setText(tinta, s, tmp, larguraMax - p[0] - p[1], Align.left, true);
        float w = Math.max((float) Math.ceil(lay.width) + p[0] + p[1], 28f);
        float h = (float) Math.ceil(lay.height) + p[2] + p[3] + 3;
        float ax = sx / k, ay = sy / k;
        float x = Math.round(ax - (dx < 0 ? w / 2f : dx));
        float y = Math.round(ay);
        if (dx >= 0 && x + w > largura - M) {
            // perto da borda direita: a cauda passa para o lado direito da peça e continua apontando para quem fala
            id = ID_BALAO_DIR;
            p = tema.pad(id);
            x = Math.round(ax - (w - dx));
        }
        x = Math.max(M, Math.min(x, largura - M - w));
        // dois balões não ficam um em cima do outro: o que veio depois sobe
        for (int i = 0; i < ocupados.size(); i++) {
            float[] r = ocupados.get(i);
            if (x < r[0] + r[2] && x + w > r[0] && y < r[1] + r[3] && y + h > r[1]) {
                y = r[1] + r[3] + 3;
                i = -1;
            }
        }
        y = Math.min(y, altura - M - h);
        ocupados.add(new float[] {x, y, w, h});
        peca(id, x, y, w, h, alfa);
        tinta.draw(b, lay, x + p[0], y + h - p[2]);
    }

    // ---------------------------------------------------------------- combate: placa do inimigo e número de dano

    /** O contorno de quem está em guarda (D-251). */
    private static final Color ACO = new Color(0.62f, 0.72f, 0.8f, 1f);

    /**
     * Placa do inimigo (maquete U0): o nome em cima e a barra de vida embaixo, centrada em ({@code sx}, {@code sy})
     * (pixels de tela, y para cima). {@code estado}: 0 comum, 1 golpe a caminho (nome avermelhado e brilho vermelho
     * pulsando em volta), 2 inimigo manso (barra verde),
     * 3 em guarda (contorno de aço, parado; D-251). Entra nos ocupados: um balão desenhado depois sobe.
     */
    public void barraInimigo(float sx, float sy, String nome, float frac, int estado) {
        float s0 = pequena(claro, 0.8f);
        int[] p = tema.pad("ui.placa");
        lay.setText(claro, nome);
        float w = Math.max(66, (float) Math.ceil(lay.width) + 14);
        float h = (float) Math.ceil(p[2] + claro.getCapHeight() + 4 + 4 + p[3]);
        float x = Math.round(sx / k - w / 2f), y = Math.round(sy / k);
        x = Math.max(M, Math.min(x, largura - M - w));
        y = Math.max(M, Math.min(y, altura - M - h));
        if (estado == 1) {
            float pulso = 0.6f + 0.4f * MathUtils.sin(relogioT * 12f);
            for (int i = 3; i >= 1; i--) {
                b.setColor(0.9f, 0.16f, 0.1f, pulso * (0.55f - i * 0.14f));
                moldura(x - i, y - i, w + 2 * i, h + 2 * i, 1);
            }
            b.setColor(1, 1, 1, 1);
        } else if (estado == 3) {
            b.setColor(ACO);
            moldura(x - 2, y - 2, w + 4, h + 4, 2);
            b.setColor(1, 1, 1, 1);
        }
        peca("ui.placa", x, y, w, h, 1f);
        noCentro(claro, nome, estado == 1 ? PERIGO : cClara, 1f, x + w / 2f, y + h - p[2] - claro.getCapHeight() / 2f);
        claro.getData().setScale(s0);
        float bx = x + 5, bw = w - 10, by = y + p[3] - 1, bh = 4;
        b.setColor(0.055f, 0.03f, 0.027f, 1f);
        b.draw(tema.pixel(), bx, by, bw, bh);
        frac = Math.max(0f, Math.min(1f, frac));
        float fw = Math.round(bw * frac);
        if (fw > 0) {
            if (estado == 2) b.setColor(0.27f, 0.45f, 0.22f, 1f);
            else b.setColor(0.59f, 0.1f, 0.086f, 1f);
            b.draw(tema.pixel(), bx, by, fw, bh);
            if (estado == 2) b.setColor(0.45f, 0.65f, 0.35f, 1f);
            else b.setColor(0.82f, 0.27f, 0.2f, 1f);
            b.draw(tema.pixel(), bx, by + bh - 1, fw, 1);
        }
        b.setColor(1, 1, 1, 1);
        ocupados.add(new float[] {x, y, w, h});
    }

    /** D-250: com muitos inimigos juntos, só a barra de vida, fina e sem nome; os estados são os da {@link #barraInimigo}. */
    public void barraFina(float sx, float sy, float frac, int estado) {
        float w = 30, h = 4, x = Math.round(sx / k - w / 2f), y = Math.round(sy / k);
        if (x < 0 || x + w > largura || y < 0 || y + h > altura) return;
        if (estado == 1) {
            b.setColor(0.9f, 0.16f, 0.1f, 0.6f + 0.4f * MathUtils.sin(relogioT * 12f));
            moldura(x - 2, y - 2, w + 4, h + 4, 1);
        } else if (estado == 3) {
            b.setColor(ACO);
            moldura(x - 2, y - 2, w + 4, h + 4, 1);
        }
        b.setColor(0.055f, 0.03f, 0.027f, 1f);
        b.draw(tema.pixel(), x - 1, y - 1, w + 2, h + 1);
        float fw = Math.round(w * Math.max(0f, Math.min(1f, frac)));
        if (estado == 2) b.setColor(0.27f, 0.45f, 0.22f, 1f);
        else b.setColor(0.72f, 0.16f, 0.13f, 1f);
        b.draw(tema.pixel(), x, y, fw, h - 1);
        ocupados.add(new float[] {x - 1, y - 1, w + 2, h + 1});   // o balão sobe em vez de cobrir a barra
        b.setColor(1, 1, 1, 1);
    }

    /**
     * Número de dano em ({@code sx}, {@code sy}) (pixels de tela) com contorno escuro de um pixel de arte: rosado
     * no dano em quem apanha, claro nos demais, maior e dourado no golpe pesado. {@code t} é o tempo que falta
     * (de 1,1 a 0): no começo o número dá um pulinho de tamanho.
     */
    public void numero(float sx, float sy, String texto, boolean dano, boolean pesado, float t) {
        float alfa = Math.min(1f, t * 2f);
        float pulo = t > 0.9f ? 1f + (t - 0.9f) / 0.2f * 0.35f : 1f;
        float s0 = pequena(tinta, (pesado ? 1.5f : 1.2f) * pulo);
        Color c = dano ? NUMERO_DANO : pesado ? PESADO_COR : cClara;
        lay.setText(tinta, texto);
        float x = Math.round(sx / k - lay.width / 2f), y = Math.round(sy / k);
        tmp.set(0.08f, 0.024f, 0.016f, alfa);
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++)
                if (dx != 0 || dy != 0) {
                    lay.setText(tinta, texto, tmp, 0, Align.left, false);
                    tinta.draw(b, lay, x + dx, y + dy);
                }
        tmp.set(c.r, c.g, c.b, alfa);
        lay.setText(tinta, texto, tmp, 0, Align.left, false);
        tinta.draw(b, lay, x, y);
        tinta.getData().setScale(s0);
    }

    // ---------------------------------------------------------------- baixo nível

    /** Largura natural da peça (pixels de arte), ou {@code padrao} se for 9-patch ou faltar. */
    private float largura(String id, float padrao) {
        TextureRegion r = tema.regiao(id);
        return r == null ? padrao : r.getRegionWidth();
    }

    private float altura(String id, float padrao) {
        TextureRegion r = tema.regiao(id);
        return r == null ? padrao : r.getRegionHeight();
    }

    /** Muda a escala da fonte para {@code fator} vezes a dela (1/k) e devolve a de antes, para restaurar. */
    private static float pequena(BitmapFont f, float fator) {
        float s0 = f.getScaleX();
        f.getData().setScale(s0 * fator);
        return s0;
    }

    /** Uma moldura de {@code e} unidades por dentro do retângulo, na cor do batch. */
    private void moldura(float x, float y, float w, float h, float e) {
        if (w <= 0 || h <= 0) return;
        b.draw(tema.pixel(), x, y, w, e);
        b.draw(tema.pixel(), x, y + h - e, w, e);
        b.draw(tema.pixel(), x, y + e, e, h - 2 * e);
        b.draw(tema.pixel(), x + w - e, y + e, e, h - 2 * e);
    }

    /** Texto de uma linha centrado em ({@code cx}, {@code cy}) (pela altura das maiúsculas). */
    private void noCentro(BitmapFont f, String s, Color cor, float alfa, float cx, float cy) {
        tmp.set(cor.r, cor.g, cor.b, cor.a * alfa);
        lay.setText(f, s, tmp, 0, Align.left, false);
        f.draw(b, lay, Math.round(cx - lay.width / 2f), Math.round(cy + f.getCapHeight() / 2f));
    }

    private void centrado(BitmapFont f, String s, Color cor, float alfa, float cx, float topo) {
        tmp.set(cor.r, cor.g, cor.b, cor.a * alfa);
        lay.setText(f, s, tmp, 0, Align.left, false);
        f.draw(b, lay, Math.round(cx - lay.width / 2f), Math.round(topo));
    }

    private void peca(String id, float x, float y, float w, float h, float alfa) {
        if (alfa <= 0f) return;
        b.setColor(1, 1, 1, alfa);
        tema.peca(id).draw(b, x, y, w, h);
        b.setColor(1, 1, 1, 1);
    }

    private void texto(BitmapFont f, String s, Color cor, float alfa, float x, float topo) {
        tmp.set(cor.r, cor.g, cor.b, cor.a * alfa);
        lay.setText(f, s, tmp, 0, Align.left, false);
        f.draw(b, lay, Math.round(x), Math.round(topo));
    }

    @Override
    public void dispose() {
        if (donoDoTema) tema.dispose();
    }
}
