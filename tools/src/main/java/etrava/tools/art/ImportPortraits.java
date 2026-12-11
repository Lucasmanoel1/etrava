package etrava.tools.art;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Importa retratos brutos (gerados por IA) para o jogo: recorta a marca d'água,
 * reduz para 96×128 na paleta do jogo e regenera o manifesto {@code retratos.yaml}.
 * Uso: {@code ImportPortraits <pasta de entrada> <pasta assets>}.
 */
public final class ImportPortraits {
    private static final int W = 96, H = 128;

    private ImportPortraits() {}

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("Uso: ImportPortraits <pasta com PNGs brutos> <pasta assets>");
            System.exit(1);
        }
        Path in = Path.of(args[0]);
        Path assets = Path.of(args[1]);
        if (!Files.isDirectory(in)) {
            System.err.println("Pasta de entrada não existe: " + in);
            System.exit(1);
        }
        List<Path> files = listPngs(in);
        if (files.isEmpty()) {
            System.err.println("Nenhum PNG encontrado em: " + in);
            System.exit(1);
        }

        Path outDir = assets.resolve("retratos");
        Files.createDirectories(outDir);
        int count = 0;
        for (Path f : files) {
            String name = f.getFileName().toString();
            BufferedImage raw = ImageIO.read(f.toFile());
            if (raw == null) {
                System.err.println("Ignorado (não é uma imagem válida): " + name);
                continue;
            }
            // corta a marca d'água "AI" no canto superior esquerdo e mantém a proporção 3:4
            int w = raw.getWidth(), h = raw.getHeight();
            int x0 = (int) Math.round(w * 0.06), x1 = (int) Math.round(w * 0.94);
            int y0 = (int) Math.round(h * 0.08), y1 = (int) Math.round(h * 0.96);
            BufferedImage cropped = raw.getSubimage(x0, y0, x1 - x0, y1 - y0);
            BufferedImage px = PixelArt.pixelize(cropped, W, H);
            ImageIO.write(px, "png", outDir.resolve(name).toFile());
            System.out.println("Retrato importado: " + name + " (" + w + "x" + h + " -> " + W + "x" + H + ")");
            count++;
        }

        writeManifest(assets.resolve("manifest").resolve("retratos.yaml"), listPngs(outDir), files);
        System.out.println("Pronto: " + count + " retrato(s) importado(s); manifesto retratos.yaml atualizado.");
    }

    private static List<Path> listPngs(Path dir) throws IOException {
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase().endsWith(".png"))
                    .sorted()
                    .toList();
        }
    }

    /** Regrava o manifesto: cada entrada antiga fica como está, exceto o provisório do Blender que ganhou PNG bruto (D-181). */
    private static void writeManifest(Path manifest, List<Path> portraits, List<Path> files) throws IOException {
        Files.createDirectories(manifest.getParent());
        // Entradas já no manifesto guardam a origem (Dreamina, Blender). Retrato novo de arte-bruta vale como
        // "IA externa" e passa por cima do provisório do Blender; o do Blender sem PNG bruto sobrevive.
        java.util.Map<String, String> antigos = new java.util.LinkedHashMap<>();
        for (String b : lerBlocos(manifest)) antigos.put(b.lines().findFirst().orElse("").trim(), b);
        java.util.Set<String> brutos = new java.util.HashSet<>();
        for (Path f : files) { String n = f.getFileName().toString(); brutos.add("- id: retrato." + n.substring(0, n.length() - 4)); }
        List<String> blocos = new ArrayList<>();
        for (Path p : portraits) {
            String file = p.getFileName().toString();
            String id = file.substring(0, file.length() - 4);
            String chave = "- id: retrato." + id;
            String velho = antigos.get(chave);
            if (velho != null && (!(velho.contains("source: \"Blender") || velho.contains("source: \"Vazio")) || !brutos.contains(chave))) { blocos.add(velho); continue; }
            blocos.add(chave + "\n"
                    + "  type: portrait\n"
                    + "  file: retratos/" + file + "\n"
                    + "  source: \"Gerado por IA externa (prompt em docs/arte/retratos-prompts.md) e convertido para a paleta do jogo\"\n"
                    + "  license: \"conferir termos de uso comercial da ferramenta antes do release\"\n");
        }
        escreverBlocos(manifest, blocos);
    }

    /** Lê o manifesto como blocos "- id: ..." (texto de cada entrada, com a quebra de linha final). */
    public static List<String> lerBlocos(Path manifest) throws IOException {
        List<String> blocos = new ArrayList<>();
        if (!Files.exists(manifest)) return blocos;
        StringBuilder atual = null;
        for (String l : Files.readAllLines(manifest, StandardCharsets.UTF_8)) {
            if (l.startsWith("- id:")) {
                if (atual != null) blocos.add(atual.toString());
                atual = new StringBuilder();
            }
            if (atual != null) atual.append(l).append('\n');
        }
        if (atual != null) blocos.add(atual.toString());
        return blocos;
    }

    /** Grava o cabeçalho e os blocos ordenados pelo nome do arquivo (a ordem de sempre do manifesto). */
    public static void escreverBlocos(Path manifest, List<String> blocos) throws IOException {
        List<String> ord = new ArrayList<>(blocos);
        ord.sort(java.util.Comparator.comparing(b -> b.lines().skip(2).findFirst().orElse("")));
        StringBuilder sb = new StringBuilder("# Gerado por `gradlew importPortraits` (e `renderRetrato` para os do Blender). Não edite à mão.\n");
        ord.forEach(sb::append);
        Files.writeString(manifest, sb.toString(), StandardCharsets.UTF_8);
    }
}
