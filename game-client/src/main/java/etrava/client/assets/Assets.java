package etrava.client.assets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import etrava.sim.content.AssetManifest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Resolve IDs lógicos de assets em texturas (RF-420). Se o ID não está no
 * manifesto, o arquivo não existe ou não carrega, devolve um placeholder e
 * avisa uma vez no log — nunca derruba o jogo (RF-421).
 */
public final class Assets implements Disposable {
    private static final Logger LOG = LoggerFactory.getLogger(Assets.class);

    /**
     * Sombra projetada de um quadro de prop (P2-07): só a caixa que tem pixels de sombra, a
     * {@code dx} pixels de arte da borda esquerda e {@code dy} do topo do quadro.
     */
    public record Sombra(TextureRegion regiao, int dx, int dy) {}

    /**
     * Sprite com ponto de apoio no chão, em pixels de arte; {@code glow} (opcional) acende à noite.
     * {@code px}: pixels de mundo por pixel de arte (4 na arte do M8, 2 na da Fase V, D-086).
     * Com mais de um quadro, é um laço (vento, fogo) a {@code fps}. {@code world} (V5): pontos em metros a
     * partir do centro da base, vindos do JSON da folha (luzN = janela acesa, fumacaN = boca da chaminé).
     */
    public record Sprite(TextureRegion[] frames, TextureRegion[] glow, float anchorX, float anchorY, int px, float fps,
            Map<String, double[]> world, Sombra[] sombra) {
        /** Sprite sem sombra projetada à parte. */
        public Sprite(TextureRegion[] frames, TextureRegion[] glow, float anchorX, float anchorY, int px, float fps,
                Map<String, double[]> world) {
            this(frames, glow, anchorX, anchorY, px, fps, world, null);
        }

        public TextureRegion region() { return frames[0]; }

        public TextureRegion emissive() { return glow == null ? null : glow[0]; }

        /** Quadro do laço no instante {@code t} (segundos), com a fase própria do objeto (0 a 1). */
        public int frameAt(float t, float phase) {
            if (frames.length <= 1) return 0;
            return Math.floorMod((int) Math.floor(t * fps + phase * frames.length), frames.length);
        }
    }

    /**
     * Variações de um tipo de terreno. {@code world} (arte da Fase V): uma textura repetível alinhada
     * ao mundo, desenhada por máscara em vez de losangos (SPEC-visual §7.2).
     */
    public record Tiles(TextureRegion[] variants, int priority, int px, Texture world) {}

    /** Folha de sprites de personagem: linhas = direções, colunas = quadros. */
    public record Sheet(String arquivo, TextureRegion[][] quadros, int frameW, int frameH, float anchorX, float anchorY,
            int directions, Map<String, AssetManifest.Anim> animations, int px) {

        /** O quadro {@code frame} da direção {@code dir} (F3-02: região do atlas {@code comum}); índices fora da grade seguram na borda. */
        public TextureRegion region(int dir, int frame) {
            TextureRegion[] linha = quadros[Math.max(0, Math.min(quadros.length - 1, dir))];
            return linha[Math.max(0, Math.min(linha.length - 1, frame))];
        }

        public AssetManifest.Anim anim(String name) {
            AssetManifest.Anim a = animations.get(name);
            return a != null ? a : new AssetManifest.Anim(0, 1, 1);
        }

        public boolean has(String name) { return animations.containsKey(name); }
    }

    private final Path root;
    private final AssetManifest manifest;
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Sprite[]> variants = new HashMap<>();
    private final Map<String, Tiles> tiles = new HashMap<>();
    private final Map<String, Sheet> sheets = new HashMap<>();
    private final Set<String> warned = new HashSet<>();
    private Texture checker;
    /**
     * Atlas dos sprites do mundo (D-099): cada quadro de cada sprite vai para páginas grandes, para
     * o lote não quebrar a cada troca de textura (eram ~2.200 chamadas de desenho por quadro).
     * Página do atlas: 4096² quando a placa aceita (toda a arte numa textura só: o lote não quebra
     * na ordem de profundidade), senão 2048² (D-099, D-100).
     */
    private static final int PAGINA = paginaDoAtlas();

    /**
     * Atlas indexado (D-103): a arte é de paleta única, então cada pixel guarda só o índice da cor
     * (1 byte, textura de alfa) e a cor sai da {@link #paleta()} no shader {@code paleta.frag}. Um
     * quarto da memória — o que paga o vento de 96 quadros. Sprite com cor que não cabe na paleta
     * (mais de 255 cores no total) fica no atlas RGBA. No atlas RGBA só ficam as camadas de brilho e
     * o que não coube na paleta (V8): uma página de 4096² basta.
     *
     * <p>F3-01: o atlas é dividido em conjuntos. {@code comum} (gente, criaturas, itens, objetos
     * genéricos) fica sempre; o conjunto da região ({@code art:} de regions.yaml) é trocado na viagem.
     * Cada conjunto tem os seus empacotadores, o seu atlas pronto e as suas páginas, que ficam em
     * {@link #paginasIdx} na ordem de carga: as de {@code comum} primeiro, as da região depois.
     * A paleta é uma só: as cores de {@code comum} vêm primeiro (índices fixos) e as da região depois.
     */
    private final class Conjunto {
        final String nome;
        final PixmapPacker rgba = new PixmapPacker(Math.min(PAGINA, 4096), Math.min(PAGINA, 4096),
                Pixmap.Format.RGBA8888, 2, false);
        final PixmapPacker idx = new PixmapPacker(PAGINA, PAGINA, Pixmap.Format.Alpha, 2, false);
        final AtlasPronto pronto;
        final Set<String> arquivos = new HashSet<>();
        final Set<String> ids = new HashSet<>();
        /** As páginas indexadas deste conjunto, na ordem em que entraram em {@link #paginasIdx}. */
        final java.util.List<Texture> paginas = new java.util.ArrayList<>();
        int primeira;
        int paletaBase;
        boolean lido;
        Thread gravador;

        Conjunto(String nome) {
            this.nome = nome;
            this.pronto = new AtlasPronto(nome);
        }
    }

    private final Map<String, Conjunto> carregados = new java.util.LinkedHashMap<>();
    /** O conjunto da região em uso (o que {@link #trocarConjunto} troca); null enquanto só há {@code comum}. */
    private String conjuntoDaRegiao;
    private String chaveComum = "";
    /** Retângulos vindos dos atlas prontos: nome do quadro → página (já somada à primeira do conjunto), x, y, largura, altura. */
    private final Map<String, int[]> retGlobal = new HashMap<>();
    /** Cor RGBA8888 → índice (1..255); sem caixa de Integer: a conversão passa por dezenas de milhões de pixels. */
    private final com.badlogic.gdx.utils.IntIntMap paletaIdx = new com.badlogic.gdx.utils.IntIntMap();
    private final com.badlogic.gdx.utils.IntArray paletaCores = new com.badlogic.gdx.utils.IntArray();
    private final Map<String, Boolean> arquivoIndexado = new HashMap<>();
    private final Set<Texture> indexadas = new HashSet<>();
    private final Set<String> avisadosDeConjunto = new HashSet<>();
    private Texture paletaTex;
    private boolean paletaSuja = true;

    private static int paginaDoAtlas() {
        try {
            java.nio.IntBuffer b = com.badlogic.gdx.utils.BufferUtils.newIntBuffer(16);
            com.badlogic.gdx.Gdx.gl.glGetIntegerv(com.badlogic.gdx.graphics.GL20.GL_MAX_TEXTURE_SIZE, b);
            // D-107: página grande = menos trocas de textura = menos chamadas de desenho; memória não tem teto
            int max = b.get(0);
            return max >= 8192 ? 8192 : max >= 4096 ? 4096 : 2048;
        } catch (RuntimeException | UnsatisfiedLinkError e) {
            return 2048;   // sem contexto GL (testes)
        }
    }
    private final java.util.List<Object[]> pending = new java.util.ArrayList<>();
    private boolean deferUpload;

    /**
     * Páginas do atlas indexado na ordem em que o shader as enxerga (V8): primeiro as que vieram do
     * atlas pronto em disco, depois as do empacotador. As {@link #PAGINAS_NO_LOTE} primeiras são
     * desenhadas no mesmo lote: a região aponta para a textura da página 0 e a parte inteira de
     * {@code u} diz a página ({@code paleta.frag} escolhe o sampler). Assim árvores, casas e objetos
     * intercalados na ordem de profundidade não quebram o lote a cada troca de página.
     */
    public static final int PAGINAS_MAXIMAS_DO_SHADER = 12;
    /** Quantas páginas cabem no lote nesta placa: 12 (F3-02), ou 8 se faltam unidades de textura. */
    public static int PAGINAS_NO_LOTE = 8;
    private final java.util.List<Texture> paginasIdx = new java.util.ArrayList<>();
    /** Largura e altura de cada arquivo de sprite já visto (vai para o atlas pronto: não se decodifica de novo). */
    private final Map<String, int[]> tamanhos = new HashMap<>();

    /** As páginas do atlas indexado, na ordem dos samplers de {@code paleta.frag}. */
    public java.util.List<Texture> paginasIndexadas() { return paginasIdx; }

    public Assets(Path assetsDir) {
        this.root = assetsDir;
        PAGINAS_NO_LOTE = paginasNoLote();
        this.manifest = AssetManifest.load(assetsDir);
        for (String p : manifest.problems()) LOG.warn("Manifesto: {}", p);
        LOG.info("Manifesto de assets: {} entradas", manifest.entries().size());
    }

    /** Lê GL_MAX_TEXTURE_IMAGE_UNITS: o lote usa 1 (paleta) + as páginas; 8 se a placa não der 12 + paleta. */
    private static int paginasNoLote() {
        try {
            java.nio.IntBuffer b = com.badlogic.gdx.utils.BufferUtils.newIntBuffer(16);
            com.badlogic.gdx.Gdx.gl.glGetIntegerv(0x8872, b);   // GL_MAX_TEXTURE_IMAGE_UNITS
            int unidades = b.get(0);
            boolean cabe = unidades >= PAGINAS_MAXIMAS_DO_SHADER + 1;
            LOG.info("Atlas: GL_MAX_TEXTURE_IMAGE_UNITS = {}; lote de {} páginas indexadas (+ 1 unidade da paleta)",
                    unidades, cabe ? PAGINAS_MAXIMAS_DO_SHADER : 8);
            if (!cabe) LOG.warn("Atlas: a placa tem só {} unidades de textura; lote de 8 páginas (acima disso o desenho quebra o lote)", unidades);
            return cabe ? PAGINAS_MAXIMAS_DO_SHADER : 8;
        } catch (RuntimeException | UnsatisfiedLinkError e) {
            return 8;   // sem contexto GL (testes)
        }
    }

    public AssetManifest manifest() { return manifest; }

    /** Pasta assets/ (configurações de apresentação: decoração, luz). */
    public Path root() { return root; }

    /** Empacota só o conjunto {@code comum} (sem região): testes e ferramentas. */
    public void preloadSprites() {
        preloadSprites(null);
    }

    /**
     * Empacota de uma vez os sprites do conjunto {@code comum} e os do conjunto da região (uma subida
     * por página, não uma por sprite). {@code conjuntoDaRegiao} é o {@code art:} da região da área
     * inicial; null = só {@code comum}.
     */
    public void preloadSprites(String conjuntoDaRegiao) {
        long t0 = System.nanoTime();
        carregarConjunto("comum");
        if (conjuntoDaRegiao != null && !conjuntoDaRegiao.isBlank() && !"comum".equals(conjuntoDaRegiao)) {
            carregarConjunto(conjuntoDaRegiao);
            this.conjuntoDaRegiao = conjuntoDaRegiao;
        }
        LOG.info("Atlas: {} ({} ms no total)", resumoDosConjuntos(), (System.nanoTime() - t0) / 1_000_000);
    }

    /**
     * F3-01: troca o conjunto da região. Solta as páginas do atual e carrega o outro (do atlas pronto,
     * ou montando e gravando). Chamar antes de montar a cena da área nova: os {@link Sprite} do conjunto
     * antigo deixam de valer e são refeitos na primeira vez que alguém os pede. {@code comum} não sai.
     */
    public void trocarConjunto(String novo) {
        if (novo == null || novo.isBlank() || "comum".equals(novo) || novo.equals(conjuntoDaRegiao)) return;
        long t0 = System.nanoTime();
        if (conjuntoDaRegiao != null && carregados.containsKey(conjuntoDaRegiao)) soltar(carregados.get(conjuntoDaRegiao));
        carregarConjunto(novo);
        conjuntoDaRegiao = novo;
        LOG.info("Atlas: troca para '{}': {} ({} ms)", novo, resumoDosConjuntos(), (System.nanoTime() - t0) / 1_000_000);
    }

    /** O conjunto da região em uso, ou null. */
    public String conjuntoDaRegiao() { return conjuntoDaRegiao; }

    /** Páginas indexadas por conjunto carregado, em ordem de carga (testes e log). */
    public Map<String, Integer> paginasPorConjunto() {
        Map<String, Integer> m = new java.util.LinkedHashMap<>();
        for (Conjunto c : carregados.values()) m.put(c.nome, c.paginas.size());
        return m;
    }

    private String resumoDosConjuntos() {
        StringBuilder sb = new StringBuilder("páginas por conjunto: ");
        int total = 0;
        boolean primeiro = true;
        for (Conjunto c : carregados.values()) {
            if (!primeiro) sb.append(", ");
            primeiro = false;
            sb.append(c.nome).append(' ').append(c.paginas.size()).append(" indexada(s) + ").append(c.rgba.getPages().size)
                    .append(" RGBA (").append(c.lido ? "lido" : "montado").append(')');
            total += c.paginas.size();
        }
        sb.append("; total ").append(total).append(" indexada(s) de ").append(PAGINA).append("×").append(PAGINA)
                .append(" (lote: ").append(PAGINAS_NO_LOTE).append("); paleta com ").append(paletaIdx.size).append(" cores");
        if (total > PAGINAS_NO_LOTE) LOG.error("Atlas: {} páginas indexadas, mais que as {} do lote: o desenho quebra o lote", total, PAGINAS_NO_LOTE);
        else if (total > 10) LOG.warn("Atlas: {} páginas indexadas (o lote comporta {}; acima de 10 é hora de dividir mais)", total, PAGINAS_NO_LOTE);
        return sb.toString();
    }

    private Conjunto carregarConjunto(String nome) {
        long t0 = System.nanoTime();
        Conjunto c = new Conjunto(nome);
        c.primeira = paginasIdx.size();
        c.paletaBase = paletaCores.size;
        carregados.put(nome, c);
        deferUpload = true;
        // V5: do menor para o maior (pelo tamanho do arquivo). Casas, objetos e decoração ficam juntos
        // na primeira página e só as árvores (192 quadros cada) ocupam as outras: o lote quebra menos
        // na ordem de profundidade (eram 276 chamadas por quadro na vila com as casas novas).
        java.util.List<AssetManifest.Entry> ordem = new java.util.ArrayList<>();
        for (AssetManifest.Entry e : manifest.entries().values())
            if (("sprite".equals(e.type()) || "spritesheet".equals(e.type())) && nome.equals(e.conjunto())) ordem.add(e);
        Map<String, Long> peso = new HashMap<>();
        for (AssetManifest.Entry e : ordem) {
            long t = 0;
            try {
                if (e.file() != null) t = Files.size(root.resolve(e.file()));
            } catch (java.io.IOException | RuntimeException ex) {
                t = 0;
            }
            peso.put(e.id(), t);
        }
        ordem.sort(java.util.Comparator.comparingLong(e -> peso.get(e.id())));
        // V8: o atlas indexado pronto, se o que está em disco é destes mesmos arquivos
        String chave = AtlasPronto.chave(root, ordem, PAGINA, nome, "comum".equals(nome) ? "" : chaveComum);
        if ("comum".equals(nome)) chaveComum = chave;
        Path casa = root.toAbsolutePath().getParent();
        c.lido = c.pronto.ler(chave, PAGINA, casa == null ? null : casa.resolve("cache"), paletaCores);
        if (c.lido) {
            for (int k = paletaCores.size; k < c.pronto.paleta.length; k++) {
                paletaCores.add(c.pronto.paleta[k]);
                paletaIdx.put(c.pronto.paleta[k], paletaCores.size);
            }
            paletaSuja = true;
            arquivoIndexado.putAll(c.pronto.indexado);
            tamanhos.putAll(c.pronto.tamanhos);
            for (var r : c.pronto.retangulos.entrySet()) {
                int[] v = r.getValue().clone();
                v[0] += c.primeira;
                retGlobal.put(r.getKey(), v);
            }
            for (Texture t : c.pronto.paginas) {
                paginasIdx.add(t);
                indexadas.add(t);
                c.paginas.add(t);
                textures.put("(atlas pronto " + nome + " " + paginasIdx.size() + ")", t);
            }
        }
        int n = 0;
        for (AssetManifest.Entry e : ordem) {
            c.ids.add(e.id());
            if ("spritesheet".equals(e.type())) sheet(e.id());
            else variants(e.id());
            n++;
        }
        deferUpload = false;
        flushAtlas();
        LOG.info("Atlas '{}': {} sprites; {} página(s) indexada(s) de {}×{} e {} RGBA; {}; paleta com {} cores; {} ms",
                nome, n, c.paginas.size(), PAGINA, PAGINA, c.rgba.getPages().size, c.lido ? "lido do disco" : "montado",
                paletaIdx.size, (System.nanoTime() - t0) / 1_000_000);
        if (!c.lido && c.idx.getPages().size > 0) {
            // grava em segundo plano: a próxima abertura não decodifica nem empacota nada
            Map<String, Boolean> meus = new HashMap<>();
            for (var e : arquivoIndexado.entrySet()) if (c.arquivos.contains(e.getKey())) meus.put(e.getKey(), e.getValue());
            Map<String, int[]> meusTamanhos = new HashMap<>();
            for (var e : tamanhos.entrySet()) if (c.arquivos.contains(arquivoDe(e.getKey()))) meusTamanhos.put(e.getKey(), e.getValue());
            c.gravador = c.pronto.gravar(chave, PAGINA, c.idx, paletaCores, meus, meusTamanhos);
        }
        return c;
    }

    /** O arquivo de um nome de quadro ({@code arquivo#n}, {@code arquivo#n~sombra}) ou o próprio nome. */
    private static String arquivoDe(String nome) {
        int i = nome.indexOf('#');
        return i < 0 ? nome : nome.substring(0, i);
    }

    /** Solta as páginas, as regiões, os sprites e as cores de um conjunto (o da região que se deixa). */
    private void soltar(Conjunto c) {
        if (c.gravador != null) {   // o gravador lê as páginas do empacotador: espera antes de soltá-las
            try {
                c.gravador.join(20_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        for (String id : c.ids) {
            variants.remove(id);
            sheets.remove(id);
        }
        tamanhos.keySet().removeIf(k -> c.arquivos.contains(arquivoDe(k)));
        arquivoIndexado.keySet().removeIf(c.arquivos::contains);
        retGlobal.keySet().removeIf(c.pronto.retangulos::containsKey);
        for (Texture t : c.paginas) {
            paginasIdx.remove(t);
            indexadas.remove(t);
        }
        textures.values().removeIf(t -> t != null && c.paginas.contains(t));
        for (Texture t : c.paginas) t.dispose();
        for (PixmapPacker pk : new PixmapPacker[] {c.idx, c.rgba}) {
            for (PixmapPacker.Page pg : pk.getPages()) {
                Texture t = pg.getTexture();
                if (t != null && !c.paginas.contains(t)) t.dispose();
                Pixmap pm = pg.getPixmap();
                if (pm != null && !pm.isDisposed()) pm.dispose();
            }
            pk.dispose();
        }
        carregados.remove(c.nome);
        truncarPaleta(c.paletaBase);
    }

    /** Volta a paleta às suas primeiras {@code n} cores (as de {@code comum}). */
    private void truncarPaleta(int n) {
        paletaCores.truncate(n);
        paletaIdx.clear();
        for (int k = 0; k < paletaCores.size; k++) paletaIdx.put(paletaCores.get(k), k + 1);
        paletaSuja = true;
    }

    /**
     * O conjunto em que o sprite deste ID é empacotado: o do manifesto, se está carregado. Se não está
     * (arte de uma região usada fora dela), vai para o conjunto da região em uso, com um aviso: some
     * junto com ele na próxima troca.
     */
    private Conjunto alvo(AssetManifest.Entry e) {
        Conjunto c = carregados.get(e.conjunto());
        if (c != null) return c;
        if (carregados.isEmpty()) {   // sem preload (testes): tudo no comum
            c = new Conjunto("comum");
            carregados.put("comum", c);
            return c;
        }
        c = conjuntoDaRegiao != null ? carregados.get(conjuntoDaRegiao) : null;
        if (c == null) c = carregados.get("comum");
        if (avisadosDeConjunto.add(e.id()))
            LOG.warn("Asset '{}' é do conjunto '{}', que não está carregado: vai para '{}'", e.id(), e.conjunto(), c.nome);
        return c;
    }

    /** Sufixo do nome da região da sombra projetada de um quadro de prop (P2-07). */
    static final String SUFIXO_SOMBRA = "~sombra";

    /** O pixel da sombra assada pelo pixelizador (preto com alfa 0x5A), em RGBA8888 empacotado. */
    static final int PIXEL_SOMBRA = 0x0000005A;

    /**
     * P2-07: parte um quadro (RGBA8888 empacotado em int) em corpo e sombra. O corpo é o quadro sem os
     * pixels de sombra; a sombra tem só eles. Devolve {corpo, sombra} com {@code sombra == null} se o
     * quadro não tem nenhum pixel de sombra.
     */
    public static int[][] partirSombra(int[] quadro) {
        int[] corpo = null, sombra = null;
        for (int i = 0; i < quadro.length; i++) {
            if (quadro[i] != PIXEL_SOMBRA) continue;
            if (corpo == null) {
                corpo = quadro.clone();
                sombra = new int[quadro.length];
            }
            corpo[i] = 0;
            sombra[i] = PIXEL_SOMBRA;
        }
        return corpo == null ? new int[][] {quadro, null} : new int[][] {corpo, sombra};
    }

    /** Caixa dos pixels não vazios de um quadro de {@code fw}×{@code h}: {x, y, largura, altura} (o quadro não é vazio). */
    public static int[] caixa(int[] quadro, int fw, int h) {
        int x0 = fw, y0 = h, x1 = -1, y1 = -1;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < fw; x++)
                if (quadro[y * fw + x] != 0) {
                    if (x < x0) x0 = x;
                    if (x > x1) x1 = x;
                    if (y < y0) y0 = y;
                    y1 = y;
                }
        return new int[] {x0, y0, x1 - x0 + 1, y1 - y0 + 1};
    }

    /** A sombra do quadro, ou null se o quadro não tem sombra (ver {@link #partirSombra}). */
    private Sombra sombraDe(String file, int frame, Conjunto c) {
        String nome = file + "#" + frame + SUFIXO_SOMBRA;
        int[] desloc = tamanhos.get(nome);
        if (desloc == null) return null;
        if (!retGlobal.containsKey(nome) && c.rgba.getRect(nome) == null && c.idx.getRect(nome) == null)
            return null;
        TextureRegion r = new TextureRegion();
        pending.add(new Object[] {r, nome, c});
        return new Sombra(r, desloc[0], desloc[1]);
    }

    /** @param indexar pode ir para o atlas indexado (só sprites do mundo; a interface usa o shader padrão) */
    private TextureRegion packed(String id, String file, int frame, int frames, boolean indexar, boolean prop, Conjunto c) {
        return packed(id, file, frame, frames, 0, 1, indexar, prop, c);
    }

    /** Uma folha de grade (F3-02): {@code linha} de {@code linhas} (as direções), {@code frame} de {@code frames}. */
    private TextureRegion packed(String id, String file, int frame, int frames, int linha, int linhas, boolean indexar,
            boolean prop, Conjunto c) {
        String name = linhas == 1 ? file + "#" + frame : file + "#" + linha + "x" + frame;
        TextureRegion r = new TextureRegion();
        boolean idx;
        c.arquivos.add(file);
        if (retGlobal.containsKey(name)) {
            pending.add(new Object[] {r, name, c});
            if (!deferUpload) flushAtlas();
            return r;
        }
        if (c.rgba.getRect(name) == null && c.idx.getRect(name) == null) {
            Pixmap whole = pixmap(id, file);
            if (whole == null) return null;
            idx = indexar && indexavel(file, whole);
            int fw = whole.getWidth() / frames, h = whole.getHeight() / linhas;
            int[] quadro = new int[fw * h];
            java.nio.ByteBuffer src = whole.getPixels();
            int W = whole.getWidth();
            for (int y = 0; y < h; y++)
                for (int x = 0; x < fw; x++) quadro[y * fw + x] = rgba(src, ((linha * h + y) * W + frame * fw + x) * 4);
            int[][] partes = prop ? partirSombra(quadro) : new int[][] {quadro, null};
            empacotar(name, partes[0], fw, h, idx, c);
            if (partes[1] != null) {
                int[] c2 = caixa(partes[1], fw, h);
                int[] corte = new int[c2[2] * c2[3]];
                for (int y = 0; y < c2[3]; y++) System.arraycopy(partes[1], (c2[1] + y) * fw + c2[0], corte, y * c2[2], c2[2]);
                empacotar(name + SUFIXO_SOMBRA, corte, c2[2], c2[3], idx, c);
                tamanhos.put(name + SUFIXO_SOMBRA, new int[] {c2[0], c2[1]});   // viaja no atlas pronto
            }
        }
        pending.add(new Object[] {r, name, c});
        if (!deferUpload) flushAtlas();
        return r;
    }

    /** Empacota um quadro (RGBA8888 empacotado): índices da paleta no atlas indexado, RGBA no outro. */
    private void empacotar(String nome, int[] cores, int fw, int h, boolean idx, Conjunto conj) {
        Pixmap one;
        if (idx) {
            one = new Pixmap(fw, h, Pixmap.Format.Alpha);
            one.setBlending(Pixmap.Blending.None);
            java.nio.ByteBuffer dst = one.getPixels();
            int ultima = 0, ultimoIndice = 0;   // vizinhos repetem a cor: poupa a consulta ao mapa
            for (int i = 0; i < cores.length; i++) {
                int c = cores[i];
                if (c != ultima) {
                    ultima = c;
                    ultimoIndice = indice(c);
                }
                dst.put(i, (byte) ultimoIndice);
            }
            conj.idx.pack(nome, one);
        } else {
            one = new Pixmap(fw, h, Pixmap.Format.RGBA8888);
            one.setBlending(Pixmap.Blending.None);
            java.nio.ByteBuffer dst = one.getPixels();
            for (int i = 0; i < cores.length; i++) {
                int c = cores[i];
                dst.put(i * 4, (byte) (c >>> 24)).put(i * 4 + 1, (byte) (c >>> 16))
                        .put(i * 4 + 2, (byte) (c >>> 8)).put(i * 4 + 3, (byte) c);
            }
            conj.rgba.pack(nome, one);
        }
        one.dispose();
    }

    private static int rgba(java.nio.ByteBuffer b, int i) {
        return (b.get(i) & 0xFF) << 24 | (b.get(i + 1) & 0xFF) << 16 | (b.get(i + 2) & 0xFF) << 8 | (b.get(i + 3) & 0xFF);
    }

    /** O arquivo inteiro cabe na paleta? Se sim, as cores novas entram nela (índice 0 = vazio). */
    private boolean indexavel(String file, Pixmap pm) {
        return arquivoIndexado.computeIfAbsent(file, f -> {
            if (pm.getFormat() != Pixmap.Format.RGBA8888) return false;
            java.nio.ByteBuffer b = pm.getPixels();
            com.badlogic.gdx.utils.IntArray novas = new com.badlogic.gdx.utils.IntArray();
            com.badlogic.gdx.utils.IntSet vistas = new com.badlogic.gdx.utils.IntSet();
            int n = pm.getWidth() * pm.getHeight(), ultima = 0;
            for (int i = 0; i < n; i++) {
                int c = rgba(b, i * 4);
                if ((c & 0xFF) == 0 || c == ultima) continue;
                ultima = c;
                if (paletaIdx.containsKey(c) || !vistas.add(c)) continue;
                novas.add(c);
                if (paletaIdx.size + novas.size > 255) {
                    LOG.info("Atlas: {} fica em RGBA (a paleta passaria de 255 cores)", file);
                    return false;
                }
            }
            for (int k = 0; k < novas.size; k++) {
                paletaCores.add(novas.get(k));
                paletaIdx.put(novas.get(k), paletaCores.size);
            }
            if (novas.size > 0) paletaSuja = true;
            return true;
        });
    }

    /** Índice da cor RGBA8888 (0 = vazio). */
    private int indice(int rgba) {
        if ((rgba & 0xFF) == 0) return 0;
        return paletaIdx.get(rgba, 0);
    }

    /** Textura 256×1 com a cor de cada índice (0 = transparente), para {@code paleta.frag}. */
    public Texture paleta() {
        if (paletaSuja || paletaTex == null) {
            Pixmap pm = new Pixmap(256, 1, Pixmap.Format.RGBA8888);
            pm.setBlending(Pixmap.Blending.None);
            pm.setColor(0, 0, 0, 0);
            pm.fill();
            for (int k = 0; k < paletaCores.size; k++) pm.drawPixel(k + 1, 0, paletaCores.get(k));
            if (paletaTex == null) {
                paletaTex = new Texture(pm);
                paletaTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            } else {
                paletaTex.draw(pm, 0, 0);
            }
            pm.dispose();
            paletaSuja = false;
        }
        return paletaTex;
    }

    /** A textura é uma página do atlas indexado (desenhar com {@code paleta.frag})? */
    public boolean indexada(Texture t) {
        return t != null && indexadas.contains(t);
    }

    private final Map<String, Pixmap> pixmaps = new HashMap<>();

    private Pixmap pixmap(String id, String file) {
        if (pixmaps.containsKey(file)) return pixmaps.get(file);
        Path path = root.resolve(file);
        Pixmap pm = null;
        if (!Files.exists(path)) missing(id, "arquivo ausente: " + file);
        else {
            try {
                pm = new Pixmap(Gdx.files.absolute(path.toString()));
            } catch (RuntimeException ex) {
                missing(id, "falha ao carregar " + file + ": " + ex.getMessage());
            }
        }
        pixmaps.put(file, pm);
        return pm;
    }

    private void flushAtlas() {
        for (Conjunto c : carregados.values()) {
            c.rgba.updatePageTextures(Texture.TextureFilter.Linear, Texture.TextureFilter.Nearest, false);
            // índice não se filtra (misturaria cores): a média da vista de longe é feita no shader
            c.idx.updatePageTextures(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest, false);
            // páginas novas do empacotador entram no fim da lista (depois das do atlas pronto)
            for (PixmapPacker.Page pg : c.idx.getPages()) {
                Texture t = pg.getTexture();
                if (t != null && indexadas.add(t)) {
                    paginasIdx.add(t);
                    c.paginas.add(t);
                }
            }
        }
        for (Object[] p : pending) {
            String name = (String) p[1];
            TextureRegion r = (TextureRegion) p[0];
            Conjunto c = (Conjunto) p[2];
            int[] rp = retGlobal.get(name);
            if (rp == null && c.idx.getRect(name) == null) {
                PixmapPacker.PixmapPackerRectangle rc = c.rgba.getRect(name);
                r.setTexture(c.rgba.getPage(name).getTexture());
                r.setRegion((int) rc.getX(), (int) rc.getY(), (int) rc.getWidth(), (int) rc.getHeight());
                continue;
            }
            int pagina, x, y, w, h;
            if (rp != null) {
                pagina = rp[0]; x = rp[1]; y = rp[2]; w = rp[3]; h = rp[4];
            } else {
                PixmapPacker.PixmapPackerRectangle rc = c.idx.getRect(name);
                pagina = paginasIdx.indexOf(c.idx.getPage(name).getTexture());
                x = (int) rc.getX(); y = (int) rc.getY(); w = (int) rc.getWidth(); h = (int) rc.getHeight();
            }
            if (pagina < PAGINAS_NO_LOTE) {
                // mesma textura para o lote; a página vai na parte inteira de u (x/8192 é exato em float)
                Texture t0 = paginasIdx.get(0);
                r.setTexture(t0);
                float tw = t0.getWidth(), th = t0.getHeight();
                r.setRegion(pagina + x / tw, y / th, pagina + (x + w) / tw, (y + h) / th);
                r.setRegionWidth(w);
                r.setRegionHeight(h);
            } else {
                r.setTexture(paginasIdx.get(pagina));
                r.setRegion(x, y, w, h);
            }
        }
        pending.clear();
        for (Pixmap pm : pixmaps.values()) if (pm != null) pm.dispose();
        pixmaps.clear();
    }

    public Sprite sprite(String id) {
        return variants(id)[0];
    }

    /** Todas as variantes de um sprite (ao menos uma); o cliente escolhe pela posição. */
    public Sprite[] variants(String id) {
        return variants.computeIfAbsent(id, key -> {
            AssetManifest.Entry e = manifest.get(key);
            if (e == null) {
                missing(key, "ID fora do manifesto");
                return new Sprite[] {placeholderSprite()};
            }
            if (CINZA.equals(e.type())) return new Sprite[] {placeholderSprite()}; // mapa cinza: ainda sem arte, de propósito
            java.util.List<String> files = e.variants() != null && !e.variants().isEmpty() ? e.variants()
                    : java.util.Collections.singletonList(e.file());
            java.util.List<Sprite> list = new java.util.ArrayList<>();
            Conjunto conj = alvo(e);
            conj.ids.add(key);
            for (int i = 0; i < files.size(); i++) {
                String file = files.get(i);
                int[] tam = tamanhos.get(file);
                if (tam == null) {
                    Pixmap whole = pixmap(key, file);
                    if (whole == null) continue;
                    tam = new int[] {whole.getWidth(), whole.getHeight()};
                    tamanhos.put(file, tam);
                }
                conj.arquivos.add(file);
                int tw = tam[0], th = tam[1];
                String glowFile = e.emissive() == null ? null : i == 0 ? e.emissive() : file.replace(".png", "_brilho.png");
                boolean glow = glowFile != null && Files.exists(root.resolve(glowFile));
                int n = e.frames() != null && e.frames() > 1 ? e.frames() : 1;
                int fw = tw / n;
                TextureRegion[] fr = new TextureRegion[n];
                TextureRegion[] gl = glow ? new TextureRegion[n] : null;
                boolean prop = key.startsWith("prop.");
                Sombra[] sb = null;
                boolean defer = deferUpload;
                deferUpload = true; // um sprite inteiro antes de subir
                // só a arte nova do mundo vai para o atlas indexado; ícones são desenhados pela interface
                boolean indexar = e.scaleOr() == 2 && !key.startsWith("icone.");
                for (int f = 0; f < n; f++) {
                    fr[f] = packed(key, file, f, n, indexar, prop, conj);
                    if (gl != null) gl[f] = packed(key, glowFile, f, n, indexar, false, conj);
                    if (prop && fr[f] != null) {
                        Sombra rs = sombraDe(file, f, conj);
                        if (rs != null) {
                            if (sb == null) sb = new Sombra[n];
                            sb[f] = rs;
                        }
                    }
                }
                deferUpload = defer;
                if (!defer) flushAtlas();
                float ax = e.anchor() != null ? (float) e.anchor()[0] : fw / 2f;
                float ay = e.anchor() != null ? (float) e.anchor()[1] : th;
                list.add(new Sprite(fr, gl, ax, ay, e.scaleOr(), e.fps() != null ? e.fps().floatValue() : 6f,
                        key.startsWith("prop.") ? worldPoints(file) : Map.of(), sb));
            }
            if (list.isEmpty()) list.add(placeholderSprite());
            return list.toArray(new Sprite[0]);
        });
    }

    /** Tipo de entrada do manifesto para o que está no mapa cinza: declarado, com pegada, e ainda sem arte (D-234). */
    private static final String CINZA = "cinza";

    /** O sprite deste ID é o xadrez de "não há imagem"? */
    public boolean semArte(Sprite s) {
        return s.region().getTexture() == checker;
    }

    /** O volume de um prop sem arte: uma caixa cinza com a pegada e a altura dele e o nome na face da porta. */
    public Sprite caixaCinza(etrava.sim.content.PropDef def) {
        Texture t = textures.computeIfAbsent("(caixa cinza " + def.id() + ")", k -> CaixaCinza.textura(def));
        float base = (float) ((def.width() + def.depth()) * 16);
        return new Sprite(new TextureRegion[] {new TextureRegion(t)}, null, base, t.getHeight() - base / 2, 2, 1f, Map.of());
    }

    private Sprite placeholderSprite() {
        TextureRegion r = new TextureRegion(checker(), 0, 0, 12, 18);
        return new Sprite(new TextureRegion[] {r}, null, 6, 18, 4, 1f, Map.of());
    }

    /** Pontos {@code world} do JSON que acompanha a folha (SPEC-visual §7.1); vazio se não houver. */
    private Map<String, double[]> worldPoints(String file) {
        Path json = root.resolve(file.replace(".png", ".json"));
        if (!Files.exists(json)) return Map.of();
        try {
            com.badlogic.gdx.utils.JsonValue w = new com.badlogic.gdx.utils.JsonReader()
                    .parse(Files.readString(json)).get("world");
            if (w == null) return Map.of();
            Map<String, double[]> out = new java.util.TreeMap<>();
            for (com.badlogic.gdx.utils.JsonValue v = w.child; v != null; v = v.next) out.put(v.name, v.asDoubleArray());
            return out;
        } catch (Exception ex) {
            LOG.warn("pontos do asset ilegíveis em {}: {}", json, ex.toString());
            return Map.of();
        }
    }

    public Tiles tiles(String terrain) {
        return tiles.computeIfAbsent(terrain, key -> {
            String id = "tile." + key;
            AssetManifest.Entry e = manifest.get(id);
            java.util.List<TextureRegion> list = new java.util.ArrayList<>();
            if (e == null) missing(id, "ID fora do manifesto");
            else if (e.files() != null) {
                for (String f : e.files()) {
                    Texture t = load(id, f);
                    if (t != null) list.add(new TextureRegion(t));
                }
            } else if (e.file() != null) {
                Texture t = load(id, e.file());
                if (t != null) list.add(new TextureRegion(t));
            }
            if (list.isEmpty()) list.add(new TextureRegion(placeholderTile(key)));
            int priority = e != null && e.priority() != null ? e.priority() : 0;
            int px = e != null ? e.scaleOr() : 4;
            Texture world = null;
            if (e != null && px == 2 && e.files() == null && list.get(0).getTexture() != null) {
                // textura de mundo (Fase V): repete alinhada ao mundo, sem losango
                world = list.get(0).getTexture();
                world.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            }
            return new Tiles(list.toArray(new TextureRegion[0]), priority, px, world);
        });
    }

    /** O manifesto tem esta entrada (sem carregar nada)? */
    public boolean temEntrada(String id) {
        return id != null && manifest.get(id) != null;
    }

    public Sheet sheet(String id) {
        return sheets.computeIfAbsent(id == null ? "(sem sprite)" : id, key -> {
            AssetManifest.Entry e = manifest.get(key);
            if (e == null) missing(key, "ID fora do manifesto");
            else if (e.file() == null) missing(key, "entrada sem arquivo");
            if (e == null || e.file() == null || e.frame() == null) return folhaPlaceholder();
            int fw = e.frame()[0], fh = e.frame()[1];
            int[] tam = tamanhos.get(e.file());
            if (tam == null) {
                Pixmap whole = pixmap(key, e.file());
                if (whole == null) return folhaPlaceholder();
                tam = new int[] {whole.getWidth(), whole.getHeight()};
                tamanhos.put(e.file(), tam);
            }
            int colunas = Math.max(1, tam[0] / fw), linhas = Math.max(1, tam[1] / fh);
            Conjunto conj = alvo(e);
            conj.ids.add(key);
            conj.arquivos.add(e.file());
            boolean indexar = e.scaleOr() == 2;
            TextureRegion[][] q = new TextureRegion[linhas][colunas];
            boolean defer = deferUpload;
            deferUpload = true;   // a folha inteira antes de subir
            for (int d = 0; d < linhas; d++)
                for (int f = 0; f < colunas; f++) q[d][f] = packed(key, e.file(), f, colunas, d, linhas, indexar, false, conj);
            deferUpload = defer;
            if (!defer) flushAtlas();
            float ax = e.anchor() != null ? (float) e.anchor()[0] : fw / 2f;
            float ay = e.anchor() != null ? (float) e.anchor()[1] : fh;
            return new Sheet(e.file(), q, fw, fh, ax, ay, e.directions() != null ? e.directions() : 1,
                    e.animations() != null ? e.animations() : Map.of(), e.scaleOr());
        });
    }

    private Sheet folhaPlaceholder() {
        Texture t = placeholderCharacter();
        return new Sheet(null, new TextureRegion[][] {{new TextureRegion(t)}}, t.getWidth(), t.getHeight(),
                t.getWidth() / 2f, t.getHeight() - 1, 1, Map.of(), 4);
    }

    /** A folha inteira como textura solta (fora do atlas): para a interface, que usa o shader padrão. */
    public Texture texturaDaFolha(Sheet folha) {
        if (folha.arquivo() == null) return folha.region(0, 0).getTexture();
        Texture t = load(folha.arquivo(), folha.arquivo());
        return t != null ? t : placeholderCharacter();
    }

    /** Retrato de NPC para a tela de diálogo; xadrez se faltar. */
    public Texture portrait(String id) {
        AssetManifest.Entry e = manifest.get(id);
        Texture tex = e == null ? missing(id, "ID fora do manifesto") : load(id, e.file());
        return tex != null ? tex : checker();
    }

    /** Textura inteira de uma ilustração ou outra imagem do manifesto; null se faltar (o chamador decide o que pôr). */
    public Texture texture(String id) {
        AssetManifest.Entry e = manifest.get(id);
        if (e == null) return missing(id, "ID fora do manifesto");
        return load(id, e.file());
    }

    private Texture load(String id, String file) {
        if (file == null) return missing(id, "entrada sem arquivo");
        if (textures.containsKey(file)) return textures.get(file);
        Path path = root.resolve(file);
        Texture tex = null;
        if (!Files.exists(path)) {
            missing(id, "arquivo ausente: " + file);
        } else {
            try {
                tex = new Texture(Gdx.files.absolute(path.toString()));
                // pixel art: ampliar sem filtro; reduzir (só na vista de longe, D-098) com média
                tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Nearest);
            } catch (RuntimeException ex) {
                missing(id, "falha ao carregar " + file + ": " + ex.getMessage());
            }
        }
        textures.put(file, tex);
        return tex;
    }

    private Texture missing(String id, String reason) {
        if (warned.add(id)) LOG.warn("Asset '{}': {} — usando placeholder", id, reason);
        return null;
    }

    // ---------------------------------------------------------------- placeholders

    private Texture checker() {
        if (checker == null) {
            Pixmap px = new Pixmap(16, 24, Pixmap.Format.RGBA8888);
            for (int y = 0; y < 24; y += 2)
                for (int x = 0; x < 16; x += 2) {
                    px.setColor(((x + y) / 2) % 2 == 0 ? new Color(0.85f, 0.1f, 0.75f, 1f) : new Color(0.1f, 0.1f, 0.1f, 1f));
                    px.fillRectangle(x, y, 2, 2);
                }
            checker = new Texture(px);
            checker.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            px.dispose();
            textures.put("(placeholder xadrez)", checker);
        }
        return checker;
    }

    private Texture placeholderTile(String terrain) {
        int hash = terrain.hashCode();
        Color c = new Color(0.35f + (hash & 0xFF) / 640f, 0.35f + ((hash >> 8) & 0xFF) / 640f,
                0.35f + ((hash >> 16) & 0xFF) / 640f, 1f);
        Pixmap px = new Pixmap(32, 16, Pixmap.Format.RGBA8888);
        px.setColor(c);
        px.fillTriangle(0, 8, 16, 0, 32, 8);
        px.fillTriangle(0, 8, 16, 16, 32, 8);
        Texture t = new Texture(px);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        px.dispose();
        textures.put("(placeholder tile " + terrain + ")", t);
        return t;
    }

    private Texture placeholderCharacter() {
        String key = "(placeholder personagem)";
        if (textures.get(key) != null) return textures.get(key);
        Pixmap px = new Pixmap(12, 26, Pixmap.Format.RGBA8888);
        px.setColor(0.72f, 0.52f, 0.24f, 1f);
        px.fillRectangle(3, 6, 6, 19);
        px.setColor(0.86f, 0.70f, 0.55f, 1f);
        px.fillRectangle(3, 0, 6, 6);
        Texture t = new Texture(px);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        px.dispose();
        textures.put(key, t);
        return t;
    }

    @Override
    public void dispose() {
        for (Conjunto c : carregados.values()) {   // o gravador lê as páginas do empacotador: espera antes de soltá-las
            if (c.gravador == null) continue;
            try {
                c.gravador.join(20_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        for (Texture t : textures.values()) if (t != null) t.dispose();
        for (Conjunto c : carregados.values()) {
            c.rgba.dispose();
            c.idx.dispose();
        }
        if (paletaTex != null) paletaTex.dispose();
    }
}
