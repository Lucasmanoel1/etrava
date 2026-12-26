package etrava.tools.art.pixel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import etrava.tools.art.ImportPortraits;
import etrava.tools.art.PixelArt;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * Retrato de NPC feito no Blender (F4-09), no lugar da Dreamina: ficha em
 * {@code tools/blender/retratos/<npc>.yaml} → Blender (tarefa {@code busto}, passes a e b do mesmo
 * pipeline dos sprites) → {@link Pixelizador} → fundo liso → {@code assets/retratos/<npc>.png}
 * (96×128, só cores da paleta) e a entrada em {@code assets/manifest/retratos.yaml}.
 *
 * <pre>gradlew renderRetrato -Pnpc=fn_supervisor[,outro,...]</pre>
 * Os passes ficam em {@code build/retrato/<npc>/}; {@code --so-pixel} só repixeliza (sem Blender).
 */
public final class RetratoBlender {
    private static final int L = 96, A = 128;
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private RetratoBlender() {}

    public static void main(String[] args) throws Exception {
        Path raiz = Path.of(args[0]).toAbsolutePath();
        boolean soPixel = false;
        List<String> ids = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--so-pixel")) soPixel = true;
            else for (String s : args[i].split(",")) if (!s.isBlank()) ids.add(s.trim());
        }
        if (ids.isEmpty()) throw new IllegalArgumentException("uso: renderRetrato -Pnpc=<id>[,<id>] [-PsoPixel]");
        RenderArt ra = new RenderArt(raiz);
        for (String id : ids) gerar(ra, raiz, id, soPixel);
    }

    static void gerar(RenderArt ra, Path raiz, String id, boolean soPixel) throws Exception {
        Path ficha = raiz.resolve("tools/blender/retratos/" + id + ".yaml");
        JsonNode busto = RenderArt.YAML.readTree(ficha.toFile());
        Path pasta = raiz.resolve("build/retrato/" + id);
        if (!soPixel) {
            Path pers = raiz.resolve("tools/blender/personagens/" + busto.path("personagem").asText(id) + ".yaml");
            ObjectNode job = (ObjectNode) RenderArt.YAML.readTree(pers.toFile());
            // a roupa do sprite + as peças só do retrato (mesma `peca` substitui)
            ArrayNode roupa = RenderArt.JSON.createArrayNode();
            Map<String, JsonNode> extra = new HashMap<>();
            for (JsonNode e : busto.path("roupa_extra")) extra.put(e.path("peca").asText(), e);
            List<String> tirar = new ArrayList<>(); // o que o corpo leva e o busto não (saco nas costas)
            busto.path("tirar").forEach(p -> tirar.add(p.asText()));
            for (JsonNode r : job.path("roupa")) if (!tirar.contains(r.path("peca").asText())) roupa.add(extra.containsKey(r.path("peca").asText()) ? extra.remove(r.path("peca").asText()) : r);
            extra.values().forEach(roupa::add);
            ObjectNode fichaJob = job.deepCopy();
            fichaJob.set("roupa", roupa);
            ObjectNode raizJob = RenderArt.JSON.createObjectNode();
            raizJob.put("tipo", "busto");
            raizJob.put("id", id);
            raizJob.put("semente", 1);
            raizJob.set("ficha", fichaJob);
            raizJob.set("busto", busto);
            raizJob.put("saida", pasta.toString().replace('\\', '/'));
            raizJob.put("texturas", raiz.resolve("tools/blender/texturas").toString().replace('\\', '/'));
            if (Files.exists(pasta)) {
                try (Stream<Path> s = Files.walk(pasta)) {
                    for (Path p : s.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
                }
            }
            Files.createDirectories(pasta);
            Path jobFile = pasta.resolveSibling(id + ".json");
            RenderArt.JSON.writeValue(jobFile.toFile(), raizJob);
            Path exe = ra.blender();
            if (!Files.exists(exe)) throw new IllegalStateException("Blender não encontrado: " + exe);
            ProcessBuilder pb = new ProcessBuilder(exe.toString(), "-b", "--factory-startup", "-noaudio",
                    "-P", raiz.resolve("tools/blender/entrada.py").toString(), "--", jobFile.toString())
                    .redirectErrorStream(true).redirectOutput(pasta.resolve("blender.log").toFile());
            long t0 = System.currentTimeMillis();
            int code = pb.start().waitFor();
            if (code != 0 || !Files.exists(pasta.resolve("render.json"))) {
                List<String> log = Files.readAllLines(pasta.resolve("blender.log"));
                throw new IllegalStateException(id + " (código " + code + "):\n    "
                        + String.join("\n    ", log.subList(Math.max(0, log.size() - 25), log.size())));
            }
            System.out.printf("  %s: Blender em %.1f s%n", id, (System.currentTimeMillis() - t0) / 1000.0);
        }
        JsonNode rj = RenderArt.JSON.readTree(pasta.resolve("render.json").toFile());
        int ss = rj.path("ss").asInt(6);
        Map<Integer, Pixelizador.Material> mats = new HashMap<>();
        for (JsonNode m : rj.path("materiais")) {
            int[] tons = null;
            if (m.hasNonNull("tons")) tons = new int[] {m.get("tons").get(0).asInt(), m.get("tons").get(1).asInt()};
            mats.put(m.path("indice").asInt(), new Pixelizador.Material(m.path("indice").asInt(), m.path("nome").asText(),
                    m.path("rampa").asText(), m.path("k").asDouble(), m.path("pontilhar").asBoolean(),
                    m.path("emissivo").asBoolean(), m.path("contorno").asBoolean(true), m.path("luz_min").asDouble(),
                    m.path("oa").asDouble(1.0), tons, null, m.path("linhas").asBoolean(true)));
        }
        JsonNode pp = busto.path("pixelizador");
        Pixelizador.Parametros def = Pixelizador.Parametros.padrao();
        Pixelizador.Parametros par = new Pixelizador.Parametros(ss, pp.path("ambiente").asDouble(def.ambiente()),
                pp.path("difusa").asDouble(def.difusa()), pp.path("limiar_profundidade_m").asDouble(0.25) / 40.0,
                pp.path("limpar").asBoolean(true), def.contornoBase());
        Passes passes = Passes.ler(pasta.resolve(id + "_a.png"), pasta.resolve(id + "_b.png"));
        BufferedImage sprite = new Pixelizador(ra.paleta).pixelizar(passes, mats, par, List.of()).cor();
        if (sprite.getWidth() != L || sprite.getHeight() != A)
            throw new IllegalStateException("busto saiu " + sprite.getWidth() + "x" + sprite.getHeight() + ", esperado " + L + "x" + A);

        JsonNode cena = busto.path("cena");
        int c0 = 0xFF000000 | Integer.parseInt(cena.path("fundo").path(0).asText("2A2428"), 16);
        int c1 = 0xFF000000 | Integer.parseInt(cena.path("fundo").path(1).asText("3A3634"), 16);
        double[] tom = {cena.path("tom_luz").path(0).asDouble(1), cena.path("tom_luz").path(1).asDouble(1),
                cena.path("tom_luz").path(2).asDouble(1)};
        BufferedImage fim = new BufferedImage(L, A, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < A; y++) {
            for (int x = 0; x < L; x++) {
                int p = sprite.getRGB(x, y);
                if ((p >>> 24) == 0xFF) {
                    fim.setRGB(x, y, tingir(p, tom));
                    continue;
                }
                // fundo: mancha de luz no alto à esquerda, em duas cores da paleta com pontilhado
                double dx = (x - L * 0.30) / L, dy = (y - A * 0.28) / A;
                double t = Math.max(0, 1.0 - Math.sqrt(dx * dx + dy * dy) * 1.35);
                double lim = (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0;
                fim.setRGB(x, y, t * 0.9 > lim * 0.9 + 0.1 * (1 - t) ? c1 : c0);
            }
        }
        Path destino = raiz.resolve("assets/retratos/" + id + ".png");
        Files.createDirectories(destino.getParent());
        ImageIO.write(fim, "png", destino.toFile());
        System.out.println("  " + id + ": " + destino);
        registrar(raiz.resolve("assets/manifest/retratos.yaml"), id, busto.path("personagem").asText(id));
        tirarDosPendentes(raiz.resolve("assets/manifest/pendentes.yaml"), id);
    }

    /** Luz de gás fria: o tom do pixel é multiplicado e volta para a cor mais próxima da paleta. */
    private static int tingir(int argb, double[] tom) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        double lum = Paleta.luminancia(argb);
        double f = Math.min(1.0, lum * 2.2);                       // o escuro quase não tinge
        double rr = r * (1 + (tom[0] - 1) * f), gg = g * (1 + (tom[1] - 1) * f), bb = b * (1 + (tom[2] - 1) * f);
        int melhor = argb;
        double md = Double.MAX_VALUE;
        for (int c : PixelArt.PALETTE) {
            double pr = (c >> 16) & 0xFF, pg = (c >> 8) & 0xFF, pb = c & 0xFF;
            double mean = (rr + pr) / 2, dr = rr - pr, dg = gg - pg, db = bb - pb;
            double d = (2 + mean / 256) * dr * dr + 4 * dg * dg + (2 + (255 - mean) / 256) * db * db;
            if (d < md) { md = d; melhor = 0xFF000000 | c; }
        }
        return melhor;
    }

    /** Põe (ou troca) a entrada do retrato no manifesto, sem tocar nas outras. */
    static void registrar(Path manifesto, String id, String personagem) throws IOException {
        String bloco = "- id: retrato." + id + "\n  type: portrait\n  file: retratos/" + id + ".png\n"
                + "  source: \"Blender (tools/blender/retratos/" + id + ".yaml) + pixelizador\"\n"
                + "  license: \"proprio\"\n";
        List<String> blocos = ImportPortraits.lerBlocos(manifesto);
        blocos.removeIf(b -> b.startsWith("- id: retrato." + id + "\n"));
        blocos.add(bloco);
        ImportPortraits.escreverBlocos(manifesto, blocos);
    }

    private static void tirarDosPendentes(Path pendentes, String id) throws IOException {
        if (!Files.exists(pendentes)) return;
        List<String> linhas = Files.readAllLines(pendentes, StandardCharsets.UTF_8);
        List<String> fora = new ArrayList<>();
        for (int i = 0; i < linhas.size(); i++) {
            if (linhas.get(i).replace("\"", "").trim().equals("- id: retrato." + id)) {
                i++;
                while (i < linhas.size() && linhas.get(i).startsWith("  ")) i++;
                i--;
                continue;
            }
            fora.add(linhas.get(i));
        }
        boolean temEntrada = fora.stream().anyMatch(l -> l.startsWith("- ") || l.equals("[]"));
        if (!temEntrada) fora.add("[]");
        Files.writeString(pendentes, String.join("\n", fora) + "\n", StandardCharsets.UTF_8);
    }
}
