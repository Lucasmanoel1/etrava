package etrava.client.assets;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import etrava.client.UserDirs;
import etrava.sim.content.AssetManifest;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * O atlas indexado pronto, em disco (V8). Montar o atlas na abertura custava ~6 s: decodificar as
 * folhas das árvores (192 quadros cada, ~370 milhões de pixels), trocar cor por índice e empacotar.
 * Na primeira abertura o jogo ainda faz isso, e grava o resultado em {@code cache/atlas-CHAVE.bin}
 * (páginas comprimidas, retângulos, paleta); nas seguintes só lê, descomprime em paralelo e sobe
 * as páginas. A chave muda com qualquer arquivo de sprite (nome, tamanho e a soma de verificação
 * que o próprio PNG traz no fim): arte nova refaz o atlas sozinha. Como a chave não depende de data
 * nem de pasta, o pacote do jogo já leva um atlas pronto em {@code cache/} ({@code gradlew
 * atlasPronto}): a primeira abertura de quem instala também é rápida, se a placa aceitar a mesma
 * página. Arquivo ausente, velho ou estragado nunca é erro: monta-se de novo.
 *
 * <p>F3-01: um arquivo por conjunto de atlas ({@code cache/atlas-CONJUNTO-CHAVE.bin}). A paleta
 * gravada é a inteira no fim da montagem; um conjunto de região só vale se a paleta que o jogo já
 * tem (a de {@code comum}) for o começo dela.
 */
final class AtlasPronto {
    private static final Logger LOG = LoggerFactory.getLogger(AtlasPronto.class);
    private static final int MAGIA = 0x45544154;   // "ETAT"
    private static final int VERSAO = 4;

    private final String conjunto;

    AtlasPronto(String conjunto) {
        this.conjunto = conjunto;
    }

    /** Nome do quadro ({@code arquivo#n}) → página, x, y, largura, altura. */
    final Map<String, int[]> retangulos = new HashMap<>();
    final Map<String, int[]> tamanhos = new HashMap<>();
    final Map<String, Boolean> indexado = new HashMap<>();
    final List<Texture> paginas = new ArrayList<>();
    int[] paleta = new int[0];

    /**
     * Impressão digital dos arquivos de sprite, na ordem em que entram no atlas. {@code base} é a chave
     * do conjunto de que este depende (a paleta de {@code comum}): mudou a base, muda esta.
     */
    static String chave(Path root, List<AssetManifest.Entry> ordem, int pagina, String conjunto, String base) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            StringBuilder sb = new StringBuilder().append(VERSAO).append('|').append(pagina).append('|')
                    .append(conjunto).append('|').append(base).append('\n');
            for (AssetManifest.Entry e : ordem) {
                sb.append(e.id()).append('|').append(e.frames()).append('|').append(e.scaleOr()).append('\n');
                List<String> arquivos = new ArrayList<>();
                for (String f : e.allFiles()) {
                    if (!f.endsWith(".png")) continue;
                    arquivos.add(f);
                    if (!f.endsWith("_brilho.png")) arquivos.add(f.replace(".png", "_brilho.png"));
                }
                for (String f : arquivos) {
                    Path p = root.resolve(f);
                    sb.append(f).append('|');
                    if (Files.exists(p)) sb.append(Files.size(p)).append('|').append(somaDoPng(p));
                    else sb.append("-");
                    sb.append('\n');
                }
            }
            byte[] d = md.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 10; i++) hex.append(String.format("%02x", d[i]));
            return hex.toString();
        } catch (Exception ex) {
            return "sem-chave";
        }
    }

    /**
     * Os 8 bytes antes do bloco IEND: o Adler-32 de todos os pixels (fim do fluxo zlib) e o CRC do
     * último IDAT. Vale como soma do conteúdo sem ler o arquivo inteiro.
     */
    private static String somaDoPng(Path p) throws IOException {
        try (java.nio.channels.SeekableByteChannel c = Files.newByteChannel(p)) {
            long n = c.size();
            if (n < 20) return "curto";
            ByteBuffer b = ByteBuffer.allocate(8);
            c.position(n - 20);
            while (b.hasRemaining() && c.read(b) > 0) { /* lê os 8 bytes */ }
            return Long.toHexString(b.getLong(0));
        }
    }

    private Path arquivo(String chave) {
        return UserDirs.cache().resolve("atlas-" + conjunto + "-" + chave + ".bin");
    }

    /**
     * Lê o atlas pronto desta chave e sobe as páginas. Procura na pasta do usuário e depois em
     * {@code instalado} (a pasta {@code cache/} que vem com o jogo). Falso se não há ou falhou.
     */
    boolean ler(String chave, int pagina, Path instalado, com.badlogic.gdx.utils.IntArray paletaAtual) {
        Path arq = arquivo(chave);
        if (!Files.isRegularFile(arq) && instalado != null) arq = instalado.resolve(arq.getFileName().toString());
        if (!Files.isRegularFile(arq)) return false;
        List<Pixmap> pixmaps = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(arq), 1 << 20))) {
            if (in.readInt() != MAGIA || in.readInt() != VERSAO || in.readInt() != pagina) return false;
            int[] pal = new int[in.readInt()];
            for (int i = 0; i < pal.length; i++) pal[i] = in.readInt();
            if (pal.length < paletaAtual.size) return false;
            for (int i = 0; i < paletaAtual.size; i++) if (pal[i] != paletaAtual.get(i)) return false;
            Map<String, int[]> tam = new HashMap<>();
            for (int i = in.readInt(); i > 0; i--) tam.put(in.readUTF(), new int[] {in.readInt(), in.readInt()});
            Map<String, Boolean> idx = new HashMap<>();
            for (int i = in.readInt(); i > 0; i--) idx.put(in.readUTF(), in.readBoolean());
            Map<String, int[]> ret = new HashMap<>();
            for (int i = in.readInt(); i > 0; i--)
                ret.put(in.readUTF(), new int[] {in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt()});
            int n = in.readInt();
            if (n < 1 || n > 64) return false;
            byte[][] comprimidas = new byte[n][];
            for (int i = 0; i < n; i++) {
                comprimidas[i] = new byte[in.readInt()];
                in.readFully(comprimidas[i]);
            }
            for (int i = 0; i < n; i++) pixmaps.add(new Pixmap(pagina, pagina, Pixmap.Format.Alpha));
            boolean[] ok = new boolean[n];
            IntStream.range(0, n).parallel().forEach(i -> ok[i] = descomprimir(comprimidas[i], pixmaps.get(i).getPixels()));
            for (boolean b : ok) if (!b) throw new IOException("página incompleta");
            for (Pixmap pm : pixmaps) {
                Texture t = new Texture(pm);
                t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                paginas.add(t);
            }
            paleta = pal;
            tamanhos.putAll(tam);
            indexado.putAll(idx);
            retangulos.putAll(ret);
            return true;
        } catch (IOException | RuntimeException ex) {
            LOG.warn("Atlas pronto ilegível ({}): monto de novo", ex.toString());
            for (Texture t : paginas) t.dispose();
            paginas.clear();
            return false;
        } finally {
            for (Pixmap pm : pixmaps) pm.dispose();
        }
    }

    private static boolean descomprimir(byte[] dados, ByteBuffer destino) {
        Inflater inf = new Inflater();
        try {
            ByteBuffer d = destino.duplicate();
            d.clear();
            inf.setInput(dados);
            while (!inf.finished() && d.hasRemaining()) if (inf.inflate(d) == 0 && inf.needsInput()) break;
            return !d.hasRemaining();
        } catch (Exception ex) {
            return false;
        } finally {
            inf.end();
        }
    }

    /**
     * Grava o atlas recém-montado, numa linha à parte (as páginas do empacotador só são lidas).
     * Devolve a linha: quem solta o empacotador espera por ela.
     */
    Thread gravar(String chave, int pagina, PixmapPacker packer, com.badlogic.gdx.utils.IntArray cores,
            Map<String, Boolean> arquivoIndexado, Map<String, int[]> tamanhosVistos) {
        int[] pal = cores.toArray();
        Map<String, int[]> tam = new HashMap<>(tamanhosVistos);
        Map<String, Boolean> idx = new HashMap<>(arquivoIndexado);
        Map<String, int[]> ret = new HashMap<>();
        List<ByteBuffer> paginasBrutas = new ArrayList<>();
        for (int i = 0; i < packer.getPages().size; i++) {
            PixmapPacker.Page pg = packer.getPages().get(i);
            for (var r : pg.getRects().entries())
                ret.put(r.key, new int[] {i, (int) r.value.getX(), (int) r.value.getY(), (int) r.value.getWidth(), (int) r.value.getHeight()});
            ByteBuffer b = pg.getPixmap().getPixels().duplicate();
            b.clear();
            paginasBrutas.add(b);
        }
        Thread t = new Thread(() -> {
            long t0 = System.nanoTime();
            Path arq = arquivo(chave);
            Path tmp = arq.resolveSibling(arq.getFileName() + ".tmp");
            try {
                byte[][] comprimidas = new byte[paginasBrutas.size()][];
                IntStream.range(0, comprimidas.length).parallel().forEach(i -> comprimidas[i] = comprimir(paginasBrutas.get(i)));
                try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp), 1 << 20))) {
                    out.writeInt(MAGIA);
                    out.writeInt(VERSAO);
                    out.writeInt(pagina);
                    out.writeInt(pal.length);
                    for (int c : pal) out.writeInt(c);
                    out.writeInt(tam.size());
                    for (var e : tam.entrySet()) {
                        out.writeUTF(e.getKey());
                        out.writeInt(e.getValue()[0]);
                        out.writeInt(e.getValue()[1]);
                    }
                    out.writeInt(idx.size());
                    for (var e : idx.entrySet()) {
                        out.writeUTF(e.getKey());
                        out.writeBoolean(e.getValue());
                    }
                    out.writeInt(ret.size());
                    for (var e : ret.entrySet()) {
                        out.writeUTF(e.getKey());
                        for (int v : e.getValue()) out.writeInt(v);
                    }
                    out.writeInt(comprimidas.length);
                    for (byte[] c : comprimidas) {
                        out.writeInt(c.length);
                        out.write(c);
                    }
                }
                // um atlas por conjunto: os de outras chaves são de arte que já mudou (e os da v3, sem conjunto)
                try (Stream<Path> velhos = Files.list(arq.getParent())) {
                    for (Path p : velhos.toList()) {
                        String nome = p.getFileName().toString();
                        if (!nome.endsWith(".bin")) continue;
                        if (nome.startsWith("atlas-" + conjunto + "-") || nome.matches("atlas-[0-9a-f]{20}\\.bin"))
                            Files.deleteIfExists(p);
                    }
                }
                Files.move(tmp, arq, StandardCopyOption.REPLACE_EXISTING);
                LOG.info("Atlas pronto gravado em {} ({} MB, {} ms)", arq, Files.size(arq) / (1 << 20),
                        (System.nanoTime() - t0) / 1_000_000);
            } catch (IOException | RuntimeException ex) {
                LOG.warn("Não gravei o atlas pronto ({}); a próxima abertura monta de novo", ex.toString());
                try {
                    Files.deleteIfExists(tmp);
                } catch (IOException ignorada) {
                    // nada a fazer
                }
            }
        }, "atlas-pronto");
        t.setDaemon(true);
        t.start();
        return t;
    }

    private static byte[] comprimir(ByteBuffer bruto) {
        Deflater def = new Deflater(Deflater.BEST_SPEED);
        try {
            def.setInput(bruto);
            def.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(1 << 22);
            byte[] bloco = new byte[1 << 16];
            while (!def.finished()) out.write(bloco, 0, def.deflate(bloco));
            return out.toByteArray();
        } finally {
            def.end();
        }
    }
}
