package etrava.client.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TiledDrawable;
import com.badlogic.gdx.utils.Disposable;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.sim.content.AssetManifest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * O tema da interface (SPEC-visual §8.3): as peças de pixel art de {@code assets/ui/}
 * (declaradas em {@code assets/manifest/ui.yaml}, com 9-patches e recuos em
 * {@code assets/config/ui.yaml}), as cores de tinta, os cursores e os estilos prontos dos
 * componentes. Peça ausente ou sem metadado vira um placeholder de cor chapada e um aviso no
 * log por ID, nunca uma exceção (RF-421); sem o arquivo de configuração valem os padrões embutidos.
 * <pre>
 * pecas:
 *   ui.painel_madeira: {split: [esq, dir, cima, baixo], pad: [esq, dir, cima, baixo]}
 *   ui.sol: {}
 * cursores:
 *   ui.cursor_apontar: {ponto: [x, y]}
 * cores: {tinta: "241C18", tinta_suave: "...", ferrugem: "...", tinta_clara: "...", desativado: "..."}
 * Peles (U1): {@code config/ui_peles.yaml} troca peças e cores por região; {@link #pele(String)} aplica sem refazer widgets.
 * </pre>
 * Tudo em pixels de arte: com a escala da interface ({@link Escala}) um pixel de arte é uma unidade do Stage.
 */
public final class Tema implements Disposable {
    private static final Logger LOG = LoggerFactory.getLogger(Tema.class);

    /** Peças sem 9-patch: imagem simples, usada pelo tamanho natural (valem mesmo sem metadado). */
    private static final Set<String> SIMPLES = Set.of("ui.sol", "ui.lua", "ui.bolsa", "ui.divisoria", "ui.divisoria_v");

    /** Placeholder: preenchimento, borda, espessura da borda, recuo, tamanho mínimo (largura, altura). */
    private record Padrao(String fill, String borda, int b, int pad, int minL, int minA) {}

    private static final Map<String, Padrao> PADROES = new HashMap<>();
    private static final Padrao GENERICO = new Padrao("D8CCB0", "2E2018", 1, 6, 0, 0);

    static {
        padrao("painel_madeira", "D8CCB0", "2E2018", 3, 12, 0, 0);
        padrao("pergaminho", "D8CCB0", "B9A888", 1, 8, 0, 0);
        padrao("pergaminho_escuro", "B9A888", "8A7A5C", 1, 8, 0, 0);
        padrao("couro", "5A3A28", "2E2018", 1, 8, 0, 0);
        padrao("bilhete", "E6DCC0", "8A7A5C", 1, 8, 0, 0);
        padrao("balao", "EEE6D2", "2E2018", 1, 6, 0, 0);
        padrao("dica", "D8CCB0", "2E2018", 1, 6, 0, 0);
        padrao("livro_esq", "D8CCB0", "2E2018", 2, 12, 0, 0);
        padrao("livro_dir", "D8CCB0", "2E2018", 2, 12, 0, 0);
        padrao("documento", "E6DCC0", "5A3A28", 2, 12, 0, 0);
        padrao("botao", "C4B48F", "2E2018", 1, 6, 0, 0);
        padrao("botao_sobre", "D8CCB0", "2E2018", 1, 6, 0, 0);
        padrao("botao_press", "A89870", "2E2018", 1, 6, 0, 0);
        padrao("botao_desativado", "B9A888", "8A7A5C", 1, 6, 0, 0);
        padrao("aba", "B9A888", "2E2018", 1, 6, 0, 0);
        padrao("aba_ativa", "D8CCB0", "2E2018", 1, 6, 0, 0);
        padrao("rolagem_trilho", "B9A888", "B9A888", 1, 0, 9, 8);
        padrao("rolagem_pegador", "5A3A28", "2E2018", 1, 0, 9, 24);
        padrao("divisoria", "5A3A28", "5A3A28", 0, 0, 0, 3);
        padrao("divisoria_v", "5A3A28", "5A3A28", 0, 0, 3, 0);
        padrao("moldura_retrato", "00000000", "2E2018", 2, 3, 0, 0);
        padrao("moldura_icone", "00000000", "2E2018", 2, 3, 0, 0);
        padrao("moldura_icone_sel", "00000000", "6E2C22", 2, 3, 0, 0);
        padrao("encaixe", "B9A888", "2E2018", 1, 3, 0, 0);
        padrao("foco", "00000000", "6E2C22", 2, 0, 0, 0);
        padrao("barra_fundo", "2E2018", "2E2018", 1, 1, 0, 0);
        padrao("barra_vida", "7A2A22", "7A2A22", 1, 0, 0, 0);
        padrao("barra_folego", "5A7A3A", "5A7A3A", 1, 0, 0, 0);
        padrao("caixa", "D8CCB0", "2E2018", 1, 0, 16, 16);
        padrao("caixa_marcada", "A8503A", "2E2018", 1, 0, 16, 16);
        padrao("deslizante_trilho", "5A3A28", "2E2018", 1, 0, 8, 6);
        padrao("deslizante_pino", "D8CCB0", "2E2018", 1, 0, 10, 18);
        padrao("sol", "E0B040", "E0B040", 0, 0, 16, 16);
        padrao("lua", "C8C8D8", "C8C8D8", 0, 0, 16, 16);
        padrao("bolsa", "5A3A28", "5A3A28", 0, 0, 16, 16);
    }

    private static void padrao(String nome, String fill, String borda, int b, int pad, int minL, int minA) {
        PADROES.put("ui." + nome, new Padrao(fill, borda, b, pad, minL, minA));
    }

    private record Meta(int[] split, int[] pad) {}

    /** Uma pele (assets/config/ui_peles.yaml): as peças que ela troca e as cores de texto. */
    private record Pele(Map<String, Meta> pecas, Map<String, Color> cores) {}

    /**
     * A peça que o código guarda: o objeto é sempre o mesmo e o desenho de dentro troca com a pele,
     * então os widgets que já a usam não precisam ser refeitos.
     */
    private static final class Peca extends BaseDrawable {
        private Drawable atual;

        Peca(Drawable inicial) { trocar(inicial); }

        void trocar(Drawable novo) {
            atual = novo;
            setLeftWidth(novo.getLeftWidth());
            setRightWidth(novo.getRightWidth());
            setTopHeight(novo.getTopHeight());
            setBottomHeight(novo.getBottomHeight());
            setMinWidth(novo.getMinWidth());
            setMinHeight(novo.getMinHeight());
        }

        @Override
        public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float x, float y, float width, float height) {
            atual.draw(batch, x, y, width, height);
        }
    }

    /**
     * Moldura 9-patch de miolo transparente com um ladrilho desenhado por baixo, só na área do miolo, e uma
     * vinheta em degraus de pixel por dentro (U1b): as bordas do couro escurecem, o meio fica com a luz.
     */
    private final class ComMiolo extends BaseDrawable {
        private final Drawable moldura;
        private final TiledDrawable ladrilho;
        private final int[] split;
        /** Largura de cada degrau da vinheta (px de arte) e a opacidade de cada um, da borda para dentro. */
        private final int degrau;
        private final float[] alfas;

        ComMiolo(Drawable moldura, TiledDrawable ladrilho, int[] split, int degrau, float[] alfas) {
            this.moldura = moldura;
            this.ladrilho = ladrilho;
            this.split = split;
            this.degrau = degrau;
            this.alfas = alfas;
            setLeftWidth(moldura.getLeftWidth());
            setRightWidth(moldura.getRightWidth());
            setTopHeight(moldura.getTopHeight());
            setBottomHeight(moldura.getBottomHeight());
            setMinWidth(moldura.getMinWidth());
            setMinHeight(moldura.getMinHeight());
        }

        @Override
        public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float x, float y, float width, float height) {
            float mx = x + split[0], my = y + split[3];
            float w = width - split[0] - split[1], h = height - split[2] - split[3];
            if (w > 0 && h > 0) {
                ladrilho.getColor().set(batch.getColor());
                ladrilho.draw(batch, mx, my, w, h);
                vinheta(batch, mx, my, w, h, degrau, alfas);
            }
            moldura.draw(batch, x, y, width, height);
        }
    }

    private Texture pixel;

    /** Um pixel branco (para tingir: recarga, vinheta, barras desenhadas); criado na primeira vez, do tema. */
    public Texture pixel() {
        if (pixel == null) {
            Pixmap px = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            px.setColor(Color.WHITE);
            px.fill();
            pixel = new Texture(px);
            px.dispose();
        }
        return pixel;
    }

    /** Anéis escuros em degraus por dentro de um retângulo: o de fora com {@code alfas[0]}. */
    void vinheta(com.badlogic.gdx.graphics.g2d.Batch batch, float x, float y, float w, float h, int degrau, float[] alfas) {
        if (alfas == null || alfas.length == 0) return;
        pixel();
        Color antes = batch.getColor().cpy();
        for (int i = 0; i < alfas.length; i++) {
            float in = i * degrau, rx = x + in, ry = y + in, rw = w - 2 * in, rh = h - 2 * in;
            if (rw <= 2 * degrau || rh <= 2 * degrau) break;
            batch.setColor(0.03f, 0.02f, 0.02f, alfas[i] * antes.a);
            batch.draw(pixel, rx, ry, rw, degrau);                       // baixo
            batch.draw(pixel, rx, ry + rh - degrau, rw, degrau);         // cima
            batch.draw(pixel, rx, ry + degrau, degrau, rh - 2 * degrau);  // esquerda
            batch.draw(pixel, rx + rw - degrau, ry + degrau, degrau, rh - 2 * degrau); // direita
        }
        batch.setColor(antes);
    }

    private final Path raiz;
    private final AssetManifest manifesto;
    private final Map<String, Meta> metas = new HashMap<>();
    private final Map<String, int[]> pontos = new HashMap<>();
    /** Cores de hoje (config/ui.yaml e padrões embutidos): valem sem pele. */
    private final Map<String, Color> coresBase = new HashMap<>();
    /** Cores em vigor: as de hoje com as da pele por cima. */
    private final Map<String, Color> cores = new HashMap<>();
    /** Os {@link Color} entregues aos estilos, por nome: a troca de pele muda o valor no lugar. */
    private final Map<String, List<Color>> vivas = new HashMap<>();
    private final Map<String, Peca> pecas = new HashMap<>();
    private final Map<String, int[]> pads = new HashMap<>();
    /** Texturas das peças de hoje e dos placeholders, por ID (carregadas uma vez). */
    private final Map<String, Texture> texturasBase = new HashMap<>();
    /** Texturas da pele em vigor: liberadas na troca. */
    private final List<Texture> texturasPele = new ArrayList<>();
    private final Map<String, Pele> peles = new HashMap<>();
    private String peleAtual;
    private final Map<String, Cursor> cursores = new HashMap<>();
    private final Set<String> avisados = new HashSet<>();

    public final Label.LabelStyle tinta, tintaSuave, ferrugem, tintaClara, desativado;
    /** Tinta sobre papel (caderno, documento, balão, dica, bilhete): escura em qualquer pele. */
    public final Label.LabelStyle tintaPapel, tintaPapelSuave, tituloPapel, ferrugemPapel;
    /** Título de painel e de tela: a fonte de título do jogo (Alegreya SC) em ferrugem. */
    public final Label.LabelStyle titulo;
    /** Botão com os quatro estados (normal, sobre, pressionado, desativado). */
    public final TextButton.TextButtonStyle botao;
    /** Aba: normal e marcada ({@code checked}). */
    public final TextButton.TextButtonStyle aba;
    public final ScrollPane.ScrollPaneStyle rolagem;
    public final CheckBox.CheckBoxStyle caixa;
    public final Slider.SliderStyle deslizante;
    public final TextTooltip.TextTooltipStyle dica;
    public final BitmapFont fonte;
    /** A fonte do texto claro sobre metal e couro (com sombra, se houver); {@link #fonte} é a do papel. */
    public final BitmapFont fonteClara;
    /** Texto em brasa: o item em foco das listas (U1b). */
    public final Label.LabelStyle brasa;

    /**
     * @param raiz      pasta {@code assets/}
     * @param manifesto o manifesto de assets (as entradas {@code ui.*}); pode ser null (tudo placeholder)
     * @param fonte     a fonte dos estilos (já na escala do Stage, {@link Fonts})
     */
    public Tema(Path raiz, AssetManifest manifesto, BitmapFont fonte) {
        this(raiz, manifesto, fonte, null);
    }

    /**
     * @param fonteTitulo a fonte dos títulos ({@link Fonts#panelTitle}, já na escala do Stage); null usa {@code fonte}
     */
    public Tema(Path raiz, AssetManifest manifesto, BitmapFont fonte, BitmapFont fonteTitulo) {
        this(raiz, manifesto, fonte, fonteTitulo, null, null);
    }

    /**
     * Com as fontes de sombra (U1b, D-193): o texto claro sobre metal e couro usa {@code fonteSombra} e
     * {@code tituloSombra} (sombra de 1 px de arte); o texto de papel usa as fontes limpas. Null usa a limpa.
     */
    public Tema(Path raiz, AssetManifest manifesto, BitmapFont fonte, BitmapFont fonteTitulo, BitmapFont fonteSombra, BitmapFont tituloSombra) {
        this.raiz = raiz;
        this.manifesto = manifesto;
        this.fonte = fonte;
        lerConfig();
        lerPeles();
        cores.putAll(coresBase);
        Color c = viva("tinta");
        BitmapFont fTitulo = fonteTitulo != null ? fonteTitulo : fonte;
        BitmapFont fs = fonteSombra != null ? fonteSombra : fonte, ts = tituloSombra != null ? tituloSombra : fTitulo;
        fonteClara = fs;
        tinta = new Label.LabelStyle(fs, c);
        tintaSuave = new Label.LabelStyle(fs, viva("tinta_suave"));
        ferrugem = new Label.LabelStyle(fs, viva("ferrugem"));
        tintaClara = new Label.LabelStyle(fs, viva("tinta_clara"));
        desativado = new Label.LabelStyle(fs, viva("desativado"));
        brasa = new Label.LabelStyle(fs, viva("brasa"));
        titulo = new Label.LabelStyle(ts, viva("ferrugem"));
        tintaPapel = new Label.LabelStyle(fonte, viva("tinta_papel"));
        tintaPapelSuave = new Label.LabelStyle(fonte, viva("tinta_papel_suave"));
        tituloPapel = new Label.LabelStyle(fTitulo, viva("ferrugem_papel"));
        ferrugemPapel = new Label.LabelStyle(fonte, viva("ferrugem_papel"));

        botao = new TextButton.TextButtonStyle(peca("ui.botao"), peca("ui.botao_press"), null, fs);
        botao.over = peca("ui.botao_sobre");
        botao.disabled = peca("ui.botao_desativado");
        Color clara = viva("tinta_clara"); // botão e aba são de madeira escura e fita vermelha: letra clara
        botao.fontColor = clara;
        botao.overFontColor = clara;
        botao.downFontColor = clara;
        botao.disabledFontColor = viva("desativado");
        aba = new TextButton.TextButtonStyle(peca("ui.aba"), peca("ui.aba_ativa"), peca("ui.aba_ativa"), fs);
        aba.fontColor = clara;
        aba.checkedFontColor = Color.WHITE; // a aba marcada se destaca das outras
        aba.downFontColor = Color.WHITE;

        rolagem = new ScrollPane.ScrollPaneStyle();
        rolagem.vScroll = peca("ui.rolagem_trilho");
        rolagem.vScrollKnob = peca("ui.rolagem_pegador");

        caixa = new CheckBox.CheckBoxStyle(peca("ui.caixa"), peca("ui.caixa_marcada"), fs, c);
        deslizante = new Slider.SliderStyle(peca("ui.deslizante_trilho"), peca("ui.deslizante_pino"));

        dica = new TextTooltip.TextTooltipStyle(new Label.LabelStyle(fonte, viva("tinta_clara")), peca("ui.dica"));
    }

    // ---------------------------------------------------------------- configuração

    private void lerConfig() {
        coresBase.put("tinta", Color.valueOf("241C18"));
        coresBase.put("tinta_suave", Color.valueOf("5A4636"));
        coresBase.put("ferrugem", Color.valueOf("6E2C22"));
        coresBase.put("tinta_clara", Color.valueOf("EEE6D2"));
        coresBase.put("desativado", Color.valueOf("8A7C68"));
        lerArquivoConfig();
        // tinta de papel: sem valor próprio, é a tinta de hoje
        coresBase.putIfAbsent("tinta_papel", new Color(coresBase.get("tinta")));
        coresBase.putIfAbsent("tinta_papel_suave", new Color(coresBase.get("tinta_suave")));
        coresBase.putIfAbsent("ferrugem_papel", new Color(coresBase.get("ferrugem")));
        coresBase.putIfAbsent("brasa", Color.valueOf("FF7828"));
    }

    private void lerArquivoConfig() {
        Path arquivo = raiz.resolve("config/ui.yaml");
        if (!Files.exists(arquivo)) {
            LOG.warn("Tema: {} ausente; usando os padrões embutidos", arquivo);
            return;
        }
        try {
            JsonNode no = new ObjectMapper(new YAMLFactory()).readTree(arquivo.toFile());
            if (no == null) return;
            for (var it = no.path("pecas").fields(); it.hasNext(); ) {
                var e = it.next();
                JsonNode v = e.getValue();
                metas.put(e.getKey(), new Meta(inteiros(v.path("split"), 4), inteiros(v.path("pad"), 4)));
            }
            for (var it = no.path("cursores").fields(); it.hasNext(); ) {
                var e = it.next();
                int[] p = inteiros(e.getValue().path("ponto"), 2);
                pontos.put(e.getKey(), p == null ? new int[] {0, 0} : p);
            }
            for (var it = no.path("cores").fields(); it.hasNext(); ) {
                var e = it.next();
                try {
                    coresBase.put(e.getKey(), Color.valueOf(e.getValue().asText()));
                } catch (RuntimeException ex) {
                    LOG.warn("Tema: cor '{}' inválida ({})", e.getKey(), e.getValue().asText());
                }
            }
        } catch (Exception ex) {
            LOG.warn("Tema: {} não pôde ser lido ({}); usando os padrões embutidos", arquivo, ex.getMessage());
        }
    }

    private static int[] inteiros(JsonNode n, int quantos) {
        if (n == null || !n.isArray() || n.size() != quantos) return null;
        int[] r = new int[quantos];
        for (int i = 0; i < quantos; i++) r[i] = n.get(i).asInt();
        return r;
    }

    // ---------------------------------------------------------------- consulta

    /** Cor de tinta pelo nome ({@code tinta, tinta_suave, ferrugem, tinta_clara, desativado, tinta_papel, ...}); sempre uma cópia. */
    public Color cor(String nome) {
        Color c = cores.get(nome);
        return c == null ? new Color(Color.WHITE) : new Color(c);
    }

    /** Uma cor que acompanha a troca de pele (a mesma instância muda de valor). */
    public Color corViva(String nome) { return viva(nome); }

    private Color viva(String nome) {
        Color c = cor(nome);
        vivas.computeIfAbsent(nome, k -> new ArrayList<>()).add(c);
        return c;
    }

    /** A pele em vigor; null é o tema de hoje (sem pele). */
    public String pele() { return peleAtual; }

    /**
     * Troca a pele (ex.: {@code ferrugem}, {@code caldris}) sem refazer widgets: as peças já entregues
     * mudam o desenho por dentro e as cores dos estilos mudam no lugar. Libera as texturas da pele
     * anterior. Pele desconhecida (ou null) volta ao tema de hoje, com aviso no log; nunca lança.
     */
    public void pele(String id) {
        String novo = id;
        if (novo != null && !peles.containsKey(novo)) {
            if (avisados.add("pele:" + novo)) LOG.warn("Tema: pele '{}' ausente em config/ui_peles.yaml — usando o tema de hoje", novo);
            novo = null;
        }
        if (java.util.Objects.equals(novo, peleAtual)) return;
        peleAtual = novo;
        cores.clear();
        cores.putAll(coresBase);
        if (novo != null) cores.putAll(peles.get(novo).cores());
        for (var e : vivas.entrySet()) {
            Color alvo = cores.get(e.getKey());
            if (alvo != null) for (Color c : e.getValue()) c.set(alvo);
        }
        List<Texture> velhas = new ArrayList<>(texturasPele);
        texturasPele.clear();
        for (var e : pecas.entrySet()) e.getValue().trocar(carregar(e.getKey()));
        for (Texture t : velhas) t.dispose();
    }

    /** A peça pelo ID ({@code ui.painel_madeira}); placeholder se faltar. Nunca null; é sempre o mesmo objeto. */
    public Drawable peca(String id) {
        Peca d = pecas.get(id);
        if (d == null) {
            d = new Peca(carregar(id));
            pecas.put(id, d);
        }
        return d;
    }

    /** A imagem de uma peça simples na pele em vigor (para desenhos compostos, como a divisória ornada); null se for 9-patch. */
    public TextureRegion regiao(String id) {
        Drawable d = ((Peca) peca(id)).atual;
        return d instanceof TextureRegionDrawable r ? r.getRegion() : null;
    }

    /** Recuo do conteúdo da peça {@code {esquerda, direita, cima, baixo}}, em pixels de arte. */
    public int[] pad(String id) {
        peca(id);
        return pads.get(id).clone();
    }

    private void avisar(String id, String motivo) {
        if (avisados.add(id)) LOG.warn("Tema: peça '{}': {} — usando placeholder", id, motivo);
    }

    /** A peça na pele em vigor; o que a pele não tem vale a peça de hoje. */
    private Drawable carregar(String id) {
        Drawable folha = folhaNoLugar(id);
        if (folha != null) return folha;
        Pele pele = peleAtual == null ? null : peles.get(peleAtual);
        Meta meta = pele == null ? null : pele.pecas().get(id);
        if (meta != null) {
            String nome = id.startsWith("ui.") ? id.substring(3) : id;
            Path arquivo = raiz.resolve("ui/peles/" + peleAtual + "/" + nome + ".png");
            if (Files.exists(arquivo)) {
                try {
                    Texture t = new Texture(Gdx.files.absolute(arquivo.toString()));
                    t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                    texturasPele.add(t);
                    Drawable peca = montarPeca(id, new TextureRegion(t), meta.split(), meta.pad(), null);
                    // U1: miolo de couro/feltro repetido por baixo da moldura (esticar levaria a luz junto)
                    Path miolo = raiz.resolve("ui/peles/" + peleAtual + "/" + nome + "_miolo.png");
                    if (meta.split() != null && Files.exists(miolo)) {
                        Texture tm = new Texture(Gdx.files.absolute(miolo.toString()));
                        tm.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                        texturasPele.add(tm);
                        boolean grande = id.equals("ui.painel_madeira");
                        return new ComMiolo(peca, new TiledDrawable(new TextureRegion(tm)), meta.split(), grande ? 3 : 2,
                                grande ? new float[] {0.30f, 0.20f, 0.12f, 0.06f} : new float[] {0.22f, 0.12f, 0.05f});
                    }
                    return peca;
                } catch (RuntimeException ex) {
                    avisarPele(id, "falha ao carregar: " + ex.getMessage());
                }
            } else {
                avisarPele(id, "arquivo ausente");
            }
        }
        return montar(id);
    }

    /**
     * U4 (D-196): numa pele, a moldura grande, os poços, os botões, as abas e a moldura de retrato deixam de ser
     * ferro e viram a folha de couro desenhada em código ({@link Folha}), a mesma das telas do menu (D-195).
     * Sem pele (o tema de hoje), nada muda. O recuo de cada peça passa a ser o da folha.
     */
    private Drawable folhaNoLugar(String id) {
        if (peleAtual == null) return null;
        Drawable o = ornadoNoLugar(id);
        if (o != null) {
            pads.put(id, new int[] {(int) o.getLeftWidth(), (int) o.getRightWidth(), (int) o.getTopHeight(), (int) o.getBottomHeight()});
            return o;
        }
        Folha f = switch (id) {
            case "ui.painel_madeira" -> Folha.painel(this);
            case "ui.pergaminho_escuro" -> Folha.poco(this);
            case "ui.botao" -> Folha.botao(this, 0, 8, 8, 3, 4);
            case "ui.botao_sobre" -> Folha.botao(this, 1, 8, 8, 3, 4);
            case "ui.botao_press" -> Folha.botao(this, 2, 8, 8, 4, 3);
            case "ui.botao_desativado" -> Folha.botao(this, 3, 8, 8, 3, 4);
            case "ui.aba" -> Folha.botao(this, 0, 7, 7, 2, 3);
            case "ui.aba_ativa" -> Folha.botao(this, 1, 7, 7, 2, 3);
            case "ui.moldura_retrato" -> Folha.quadro(this);
            case "ui.encaixe" -> Folha.encaixe(this);
            case "ui.placa" -> Folha.botao(this, 0, 8, 8, 4, 5);
            case "ui.tecla_larga" -> Folha.de(this, 0.36f, 0.35f, false, 4, 4, 1, 2, 12, 12);
            case "ui.barra_fundo" -> Folha.de(this, 0.16f, 0.28f, false, 3, 3, 3, 3, 10, 10);
            case "ui.rolagem_trilho" -> Folha.de(this, 0.12f, 0.15f, false, 0, 0, 0, 0, 6, 10);
            case "ui.rolagem_pegador" -> Folha.de(this, 0.34f, 0.6f, false, 0, 0, 0, 0, 6, 12);
            case "ui.moldura_icone" -> Folha.molduraIcone(this, false);
            case "ui.moldura_icone_sel" -> Folha.molduraIcone(this, true);
            default -> null;
        };
        if (f == null && id.startsWith("ui.encaixe_") && !id.equals("ui.encaixe_acao") && !id.equals("ui.encaixe_peq"))
            return encaixeComSilhueta(id);
        if (f != null)
            pads.put(id, new int[] {(int) f.getLeftWidth(), (int) f.getRightWidth(), (int) f.getTopHeight(), (int) f.getBottomHeight()});
        return f;
    }

    /**
     * Encaixe de equipamento (cabeça, corpo, mãos, acessório) no couro: o poço da folha e, por cima, a silhueta
     * da peça da pele sem a borda de ferro (o miolo da imagem, 5 px para dentro). Sem a imagem, só o poço.
     */
    private Drawable encaixeComSilhueta(String id) {
        Texture t = ladrilho(id.substring(3));
        Folha poco = Folha.encaixe(this);
        int borda = 5;
        Texture silhueta = ornado(id.substring(3)); // U5: a silhueta de um item de verdade, sem borda
        TextureRegion miolo = silhueta != null ? new TextureRegion(silhueta)
                : t == null || t.getWidth() <= 2 * borda ? null
                : new TextureRegion(t, borda, borda, t.getWidth() - 2 * borda, t.getHeight() - 2 * borda);
        int lado = t == null ? 26 : t.getWidth();
        BaseDrawable d = new BaseDrawable() {
            @Override
            public void draw(com.badlogic.gdx.graphics.g2d.Batch batch, float x, float y, float w, float h) {
                poco.draw(batch, x, y, w, h);
                if (miolo == null) return;
                float mw = miolo.getRegionWidth(), mh = miolo.getRegionHeight();
                batch.draw(miolo, Math.round(x + (w - mw) / 2), Math.round(y + (h - mh) / 2), mw, mh);
            }
        };
        d.setMinWidth(lado);
        d.setMinHeight(lado);
        pads.put(id, new int[] {4, 4, 4, 4});
        return d;
    }

    private void avisarPele(String id, String motivo) {
        if (avisados.add(peleAtual + ":" + id))
            LOG.warn("Tema: pele '{}': peça '{}': {} — usando a peça de hoje", peleAtual, id, motivo);
    }

    private void lerPeles() {
        Path arquivo = raiz.resolve("config/ui_peles.yaml");
        if (!Files.exists(arquivo)) return;
        try {
            JsonNode no = new ObjectMapper(new YAMLFactory()).readTree(arquivo.toFile());
            if (no == null) return;
            for (var it = no.path("peles").fields(); it.hasNext(); ) {
                var e = it.next();
                Map<String, Meta> mp = new HashMap<>();
                for (var ip = e.getValue().path("pecas").fields(); ip.hasNext(); ) {
                    var p = ip.next();
                    mp.put(p.getKey(), new Meta(inteiros(p.getValue().path("split"), 4), inteiros(p.getValue().path("pad"), 4)));
                }
                Map<String, Color> mc = new HashMap<>();
                for (var ic = e.getValue().path("cores").fields(); ic.hasNext(); ) {
                    var c = ic.next();
                    try {
                        mc.put(c.getKey(), Color.valueOf(c.getValue().asText()));
                    } catch (RuntimeException ex) {
                        LOG.warn("Tema: pele '{}': cor '{}' inválida ({})", e.getKey(), c.getKey(), c.getValue().asText());
                    }
                }
                peles.put(e.getKey(), new Pele(mp, mc));
            }
        } catch (Exception ex) {
            LOG.warn("Tema: {} não pôde ser lido ({}); sem peles", arquivo, ex.getMessage());
            peles.clear();
        }
    }

    /** A peça de hoje ({@code assets/ui/}) ou, faltando, o placeholder. */
    private Drawable montar(String id) {
        AssetManifest.Entry e = manifesto == null ? null : manifesto.get(id);
        Meta meta = metas.get(id);
        Path arquivo = e == null || e.file() == null ? null : raiz.resolve(e.file());
        String motivo = null;
        if (e == null) motivo = "fora do manifesto";
        else if (arquivo == null || !Files.exists(arquivo)) motivo = "arquivo ausente";
        else if (meta == null && !SIMPLES.contains(id)) motivo = "sem metadado em config/ui.yaml";
        if (motivo == null) {
            try {
                Texture t = texturasBase.get(id);
                if (t == null) {
                    t = new Texture(Gdx.files.absolute(arquivo.toString()));
                    t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                    texturasBase.put(id, t);
                }
                return montarPeca(id, new TextureRegion(t), meta == null ? null : meta.split(), meta == null ? null : meta.pad(), null);
            } catch (RuntimeException ex) {
                motivo = "falha ao carregar: " + ex.getMessage();
            }
        }
        avisar(id, motivo);
        return placeholder(id);
    }

    private Drawable montarPeca(String id, TextureRegion regiao, int[] split, int[] pad, Padrao ph) {
        int[] p = pad != null ? pad : new int[] {0, 0, 0, 0};
        pads.put(id, p);
        BaseDrawable d;
        if (split != null) {
            NinePatch np = new NinePatch(regiao, split[0], split[1], split[2], split[3]);
            np.setPadding(p[0], p[1], p[2], p[3]);
            d = new NinePatchDrawable(np);
        } else {
            d = new TextureRegionDrawable(regiao);
        }
        if (ph != null) {
            if (ph.minL() > 0) d.setMinWidth(ph.minL());
            if (ph.minA() > 0) d.setMinHeight(ph.minA());
        }
        return d;
    }

    /** Placeholder de cor chapada: moldura de 1 a 3 pixels, miolo liso, recuo coerente. */
    private Drawable placeholder(String id) {
        Padrao ph = PADROES.getOrDefault(id, GENERICO);
        int b = Math.max(ph.b(), 1), lado = 2 * b + 2;
        Texture guardada = texturasBase.get(id);
        if (guardada != null) {
            int[] sp = SIMPLES.contains(id) ? null : new int[] {b, b, b, b};
            return montarPeca(id, new TextureRegion(guardada), sp, new int[] {ph.pad(), ph.pad(), ph.pad(), ph.pad()}, ph);
        }
        Pixmap px = new Pixmap(lado, lado, Pixmap.Format.RGBA8888);
        px.setBlending(Pixmap.Blending.None);
        px.setColor(Color.valueOf(ph.borda()));
        px.fill();
        px.setColor(Color.valueOf(ph.fill()));
        px.fillRectangle(b, b, lado - 2 * b, lado - 2 * b);
        Texture t = new Texture(px);
        px.dispose();
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texturasBase.put(id, t);
        int[] split = SIMPLES.contains(id) ? null : new int[] {b, b, b, b};
        int[] pad = {ph.pad(), ph.pad(), ph.pad(), ph.pad()};
        return montarPeca(id, new TextureRegion(t), split, pad, ph);
    }

    // ---------------------------------------------------------------- cursores

    /** A menor potência de 2 que comporta {@code n}. */
    static int potenciaDe2(int n) {
        int p = Integer.highestOneBit(n = Math.max(1, n));
        return p == n ? p : p * 2;
    }

    /**
     * O cursor com a imagem do tema ({@code apontar, falar, entrar, pegar, atacar, esperar}), ampliado
     * por {@code k} sem filtro; null se a imagem (ou o sistema de janelas) não existir: quem chama
     * volta ao cursor padrão do sistema.
     */
    public Cursor cursor(String nome, int k) {
        String chave = nome + "@" + k;
        if (cursores.containsKey(chave)) return cursores.get(chave);
        Cursor c = null;
        String id = "ui.cursor_" + nome;
        AssetManifest.Entry e = manifesto == null ? null : manifesto.get(id);
        Path arquivo = e == null || e.file() == null ? null : raiz.resolve(e.file());
        if (arquivo != null && Files.exists(arquivo)) {
            try {
                Pixmap origem = new Pixmap(Gdx.files.absolute(arquivo.toString()));
                int lw = origem.getWidth() * k, lh = origem.getHeight() * k;
                // a libGDX só aceita lado em potência de 2: em escala 3 (96 px) sobra margem transparente (D-224)
                Pixmap grande = new Pixmap(potenciaDe2(lw), potenciaDe2(lh), Pixmap.Format.RGBA8888);
                grande.setFilter(Pixmap.Filter.NearestNeighbour);
                grande.drawPixmap(origem, 0, 0, origem.getWidth(), origem.getHeight(), 0, 0, lw, lh);
                int[] p = pontos.getOrDefault(id, new int[] {0, 0});
                if (Gdx.graphics != null) c = Gdx.graphics.newCursor(grande, p[0] * k, p[1] * k);
                origem.dispose();
                grande.dispose();
            } catch (RuntimeException ex) {
                avisar(id, "cursor não carregou: " + ex.getMessage());
            }
        } else {
            avisar(id, e == null ? "fora do manifesto" : "arquivo ausente");
        }
        cursores.put(chave, c);
        return c;
    }

    /**
     * U5 (D-197): a linguagem ornada da referência do diretor por cima da folha de couro: moldura de bronze nos
     * painéis, placa com pontas de losango, moldura de retrato, tecla e as peças novas da conversa. Peça sem PNG
     * em {@code assets/ui/ornado/} devolve null e vale a folha do U4.
     */
    private Drawable ornadoNoLugar(String id) {
        return switch (id) {
            case "ui.painel_madeira" -> Ornado.painel(this);
            case "ui.placa" -> Ornado.placa(this, 9, 9, 4, 4);
            case "ui.moldura_retrato" -> Ornado.retrato(this);
            case "ui.tecla_larga" -> Ornado.simples(this, "tecla", 4, 4, 4, 2, 3);
            case "ui.caixa_numero" -> Ornado.simples(this, "caixa_numero", 4, 3, 3, 1, 2);
            case "ui.opcao_sel" -> Ornado.simples(this, "opcao_sel", 5, 6, 6, 2, 2);
            case "ui.opcao_sobre" -> Ornado.simples(this, "opcao_sobre", 5, 6, 6, 2, 2);
            case "ui.mesa_jogo" -> nove("mesa_jogo", 6, 6, 6, 6);
            case "ui.divisoria" -> nove("divisoria", 6, 6, 0, 0);
            case "ui.tecla" -> nove("tecla", 4, 4, 4, 4);
            case "ui.divisoria_v" -> nove("divisoria_v", 0, 0, 6, 6);
            case "ui.deslizante_trilho" -> nove("deslizante_trilho", 3, 3, 0, 0);
            case "ui.losango" -> {
                Texture t = ornado("losango_ponta");
                yield t == null ? null : new com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable(new TextureRegion(t));
            }
            case "ui.seta", "ui.setas", "ui.aviso", "ui.losango_ponta", "ui.divisoria_ornada", "ui.deslizante_pino", "ui.medalhao",
                    "ui.dado_1", "ui.dado_2", "ui.dado_3", "ui.dado_4", "ui.dado_5", "ui.dado_6", "ui.dado_coberto",
                    "ui.encaixe_acao", "ui.encaixe_peq", "ui.custo_sono", "ui.custo_calor", "ui.custo_memoria", "ui.custo_vigor", "ui.custo_anos", "ui.ic_golpe", "ui.ic_pesado", "ui.ic_empurrao", "ui.ic_esquiva", "ui.ic_render" -> {
                Texture t = ornado(id.substring(3));
                yield t == null ? null : new com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable(new TextureRegion(t));
            }
            default -> null;
        };
    }

    private Drawable nove(String nome, int esq, int dir, int cima, int baixo) {
        Texture t = ornado(nome);
        return t == null ? null : new com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable(
                new com.badlogic.gdx.graphics.g2d.NinePatch(t, esq, dir, cima, baixo));
    }

    /** Uma peça de {@code assets/ui/ornado/} (U5), a mesma em toda pele; null sem o arquivo. */
    Texture ornado(String nome) {
        String chave = "ornado/" + nome;
        if (ladrilhos.containsKey(chave)) return ladrilhos.get(chave);
        Path p = raiz.resolve("ui/ornado/" + nome + ".png");
        Texture t = null;
        if (Files.exists(p) && Gdx.files != null) {
            t = new Texture(Gdx.files.absolute(p.toString()));
            t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        ladrilhos.put(chave, t);
        return t;
    }

    private final Map<String, Texture> ladrilhos = new HashMap<>();

    /**
     * Um ladrilho da pele em vigor ({@code ui/peles/<pele>/<nome>.png}), com repetição ligada; null sem pele
     * ou sem o arquivo. Fica guardado por pele e é descartado com o tema (U2: o couro da folha).
     */
    public Texture ladrilho(String nome) {
        if (peleAtual == null) return null;
        String chave = peleAtual + "/" + nome;
        if (ladrilhos.containsKey(chave)) return ladrilhos.get(chave);
        Path p = raiz.resolve("ui/peles/" + chave + ".png");
        Texture t = null;
        if (Files.exists(p) && Gdx.files != null) {
            t = new Texture(Gdx.files.absolute(p.toString()));
            t.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        }
        ladrilhos.put(chave, t);
        return t;
    }

    @Override
    public void dispose() {
        for (Texture t : ladrilhos.values()) if (t != null) t.dispose();
        ladrilhos.clear();
        for (Texture t : texturasBase.values()) t.dispose();
        texturasBase.clear();
        for (Texture t : texturasPele) t.dispose();
        texturasPele.clear();
        for (Cursor c : cursores.values()) if (c != null) c.dispose();
        cursores.clear();
        pecas.clear();
        if (pixel != null) pixel.dispose();
        pixel = null;
    }
}
