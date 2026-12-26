package etrava.tools.art.pixel;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pixeliza os quadros de um render e monta as folhas (SPEC-visual §5.2.8): todos os quadros de um
 * objeto são cortados à menor caixa comum (a âncora acompanha), as linhas são as direções e as
 * colunas os quadros das animações, em sequência. Grava PNG (+ brilho) e JSON com os pontos, e
 * deixa a entrada do manifesto pronta.
 */
final class Montagem {
    private Montagem() {}

    record Quadro(String anim, int dir, int f, Pixelizador.Resultado r, JsonNode pontos) {}

    static void montar(RenderArt ra, Pixelizador px, RenderArt.Objeto o, JsonNode rj, Path pasta,
                       Map<String, Map<String, Object>> manifesto) throws IOException, InterruptedException {
        JsonNode desc = o.desc();
        int ss = rj.path("ss").asInt(4);
        Map<Integer, Pixelizador.Material> mats = new HashMap<>();
        for (JsonNode m : rj.path("materiais")) {
            int[] tons = null;
            if (m.hasNonNull("tons")) tons = new int[] {m.get("tons").get(0).asInt(), m.get("tons").get(1).asInt()};
            mats.put(m.path("indice").asInt(), new Pixelizador.Material(m.path("indice").asInt(), m.path("nome").asText(),
                    m.path("rampa").asText(), m.path("k").asDouble(), m.path("pontilhar").asBoolean(),
                    m.path("emissivo").asBoolean(), m.path("contorno").asBoolean(true), m.path("luz_min").asDouble(),
                    m.path("oa").asDouble(1.0), tons, m.hasNonNull("rampa_brilho") ? m.get("rampa_brilho").asText() : null,
                    m.path("linhas").asBoolean(true), m.hasNonNull("pincel") ? m.get("pincel").asText() : null,
                    m.hasNonNull("grupo") ? m.get("grupo").asText() : null, m.path("opacidade").asDouble(1.0)));
        }
        JsonNode pp = desc.path("pixelizador");
        Pixelizador.Parametros def = Pixelizador.Parametros.padrao();
        Pixelizador.Parametros par = new Pixelizador.Parametros(ss, pp.path("ambiente").asDouble(def.ambiente()),
                pp.path("difusa").asDouble(def.difusa()), pp.path("limiar_profundidade").asDouble(0.25) / 40.0, pp.path("limpar").asBoolean(true),
                pp.path("contorno_base").asBoolean(true) ? def.contornoBase() : 0);
        int olho = ra.paleta.rampa("olho")[0];
        // decalques: olhos sempre; outros pontos (óculos, fivela) com a cor pedida no YAML
        Map<String, Integer> decalques = new LinkedHashMap<>();
        decalques.put("olho_e", olho);
        decalques.put("olho_d", olho);
        pp.path("decalques").fields().forEachRemaining(e -> {
            int argb = 0xFF000000 | Integer.parseInt(e.getValue().asText(), 16);
            if (!ra.paleta.contem(argb)) throw new IllegalStateException(o.id() + ": decalque fora da paleta: " + e.getValue().asText());
            decalques.put(e.getKey(), argb);
        });

        // pixeliza cada quadro de cada folha
        Map<String, List<Quadro>> porFolha = new LinkedHashMap<>();
        for (JsonNode folha : rj.path("folhas")) {
            List<Quadro> qs = new ArrayList<>();
            for (JsonNode q : folha.path("quadros")) {
                String arq = q.path("arquivo").asText();
                Passes passes = Passes.ler(pasta.resolve(arq + "_a.png"), pasta.resolve(arq + "_b.png"));
                List<Pixelizador.Decalque> dec = new ArrayList<>();
                for (Map.Entry<String, Integer> d : decalques.entrySet()) {
                    JsonNode p = q.path("pontos").path(d.getKey());
                    if (p.isMissingNode() || !p.path("visivel").asBoolean()) continue;
                    dec.add(new Pixelizador.Decalque((int) Math.floor(p.path("x").asDouble()),
                            (int) Math.floor(p.path("y").asDouble()), d.getValue()));
                }
                qs.add(new Quadro(q.path("anim").asText(), q.path("dir").asInt(), q.path("f").asInt(),
                        px.pixelizar(passes, mats, par, dec, ancoras(mats, q.path("pontos"))), q.path("pontos")));
            }
            porFolha.put(folha.path("nome").asText(), qs);
        }

        // caixa comum a todos os quadros de todas as folhas do objeto
        int w = rj.path("largura").asInt(), h = rj.path("altura").asInt();
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        boolean recortar = desc.path("recortar").asBoolean(true);
        if (recortar) {
            for (List<Quadro> qs : porFolha.values()) {
                for (Quadro q : qs) {
                    BufferedImage img = q.r().cor();
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            if ((img.getRGB(x, y) >>> 24) == 0) continue;
                            x0 = Math.min(x0, x);
                            y0 = Math.min(y0, y);
                            x1 = Math.max(x1, x);
                            y1 = Math.max(y1, y);
                        }
                    }
                }
            }
        }
        if (!recortar || x1 < 0) {
            x0 = 0;
            y0 = 0;
            x1 = w - 1;
            y1 = h - 1;
        }
        // V3: o desenho que encosta na borda do quadro de render foi cortado pela câmera (o lobo
        // vazava para o quadro vizinho no M8). Avisa com o lado, para aumentar o `quadro` da ficha.
        if (recortar && x1 >= 0 && (x0 == 0 || y0 == 0 || x1 == w - 1 || y1 == h - 1))
            System.out.printf("  AVISO %s: o desenho encosta na borda do quadro de render (%s%s%s%s): pode estar cortado; aumente `quadro`%n",
                    o.id(), x0 == 0 ? "esquerda " : "", x1 == w - 1 ? "direita " : "", y0 == 0 ? "cima " : "",
                    y1 == h - 1 ? "baixo" : "");
        int fw = x1 - x0 + 1, fh = y1 - y0 + 1;
        double ax = rj.path("ancora").get(0).asDouble() - x0, ay = rj.path("ancora").get(1).asDouble() - y0;

        String tipo = desc.path("tipo").asText();
        String sub = switch (tipo) {
            case "personagem", "lobo", "vulto" -> "personagens";
            case "bicho" -> "bichos";   // D-215: galinha, gato, ovelha... (tools/blender/bichos)
            case "chao", "pisos" -> "chao";   // V6: pisos de interior (tarefas/pisos.py)
            case "decoracao" -> "decoracao";
            case "casa", "predio", "predio_caldris", "casa_noite" -> "construcoes";   // R2-02: o prédio de Brasa-Velha (ferrugem_cidade/); F2-02: o de Caldris
            case "objetos", "objetos_caldris", "moveis_noite", "moveis_casas", "moveis_brasa", "objetos_ao_vento" -> "objetos";   // F2-03: os objetos de rua de Caldris
            case "moveis", "moveis_covelas" -> "moveis";   // V6: móveis dos interiores (tools/blender/interiores)
            case "paredes" -> "interiores";   // V6: casca dos cômodos (paredes de fundo e de corte)
            case "itens" -> "itens";   // V6: ícones dos itens (tools/blender/itens)
            case "estrutura" -> "interiores";   // V6: a estrutura enterrada (paredes, objetos, chão)
            case "spike_mpfb" -> "spike";
            default -> "natureza";
        };
        Map<String, String> arquivos = new LinkedHashMap<>(), brilhos = new LinkedHashMap<>();
        Map<String, Object> anims = new LinkedHashMap<>();
        Map<String, Map<String, Object>> animsPorFolha = new LinkedHashMap<>();
        int direcoes = 1;
        for (JsonNode folha : rj.path("folhas")) {
            String nome = folha.path("nome").asText();
            List<Quadro> qs = porFolha.get(nome);
            // colunas: animações em sequência; linhas: direções
            Map<String, int[]> inicio = new LinkedHashMap<>();
            int col = 0;
            direcoes = 1;
            anims.clear();
            for (JsonNode a : folha.path("animacoes")) {
                int nq = a.path("quadros").asInt(1);
                inicio.put(a.path("nome").asText(), new int[] {col, nq});
                direcoes = Math.max(direcoes, a.path("direcoes").asInt(1));
                Map<String, Object> am = new LinkedHashMap<>();
                am.put("start", col);
                am.put("frames", nq);
                am.put("fps", a.path("fps").asDouble(8));
                if (a.hasNonNull("passada")) am.put("stride", a.get("passada").asDouble());
                anims.put(a.path("nome").asText(), am);
                col += nq;
            }
            animsPorFolha.put(nome, new LinkedHashMap<>(anims));
            BufferedImage folhaImg = new BufferedImage(fw * col, fh * direcoes, BufferedImage.TYPE_INT_ARGB);
            BufferedImage brilhoImg = null;
            int[] matFolha = new int[folhaImg.getWidth() * folhaImg.getHeight()];
            Map<String, Object> pontos = new LinkedHashMap<>();
            for (Quadro q : qs) {
                int[] ini = inicio.get(q.anim());
                int cx = (ini[0] + q.f()) * fw, cy = q.dir() * fh;
                if (GENTE.contains(tipo)) semIsolados(q.r().cor());   // VT-15: nada de pixel solto em quem anda
                copiar(q.r().cor(), x0, y0, fw, fh, folhaImg, cx, cy);
                int iw = q.r().cor().getWidth(), ih = q.r().cor().getHeight();
                for (int y = 0; y < fh; y++)
                    for (int x = 0; x < fw; x++)
                        if (x0 + x < iw && y0 + y < ih)
                            matFolha[(cy + y) * folhaImg.getWidth() + cx + x] = q.r().materialDoPixel()[(y0 + y) * iw + x0 + x];
                if (q.r().brilho() != null) {
                    if (brilhoImg == null) brilhoImg = new BufferedImage(folhaImg.getWidth(), folhaImg.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    copiar(q.r().brilho(), x0, y0, fw, fh, brilhoImg, cx, cy);
                }
                if (q.pontos() != null && q.pontos().size() > 0) {
                    Map<String, Object> pq = new LinkedHashMap<>();
                    final int ox = x0, oy = y0;
                    q.pontos().fields().forEachRemaining(e -> {
                        if (!e.getKey().startsWith("tufo")) pq.put(e.getKey(), List.of(
                            Math.round((e.getValue().path("x").asDouble() - ox) * 10) / 10.0,
                            Math.round((e.getValue().path("y").asDouble() - oy) * 10) / 10.0));
                    });
                    if (!pq.isEmpty()) pontos.put(q.anim() + "/" + q.dir() + "/" + q.f(), pq);
                }
            }
            if (desc.path("pixelorama").asBoolean(false)) {
                folhaImg = Acabamento.pelaPixelorama(ra, sub, nome, folhaImg, matFolha, mats, fw, fh, col, direcoes, inicio,
                        anims.isEmpty() ? 5.0 : ((Number) ((Map<?, ?>) anims.values().iterator().next()).get("fps")).doubleValue());
            }
            String rel = "arte/" + sub + "/" + nome + ".png";
            RenderArt.escreverPng(folhaImg, ra.assetsDir.resolve(rel));
            arquivos.put(nome, rel);
            if (brilhoImg != null) {
                String relB = "arte/" + sub + "/" + nome + "_brilho.png";
                RenderArt.escreverPng(brilhoImg, ra.assetsDir.resolve(relB));
                brilhos.put(nome, relB);
            }
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("frame", List.of(fw, fh));
            meta.put("anchor", List.of(ax, ay));
            meta.put("directions", direcoes);
            meta.put("animations", new LinkedHashMap<>(anims));
            meta.put("points", pontos);
            // V5: pontos em metros do jogo (luz das janelas, fumaça), para o cliente pôr a luz e a
            // fumaça no lugar certo sem adivinhar a altura a partir da tela
            JsonNode mundo = rj.path("mundo").path(nome);
            if (!mundo.isMissingNode()) meta.put("world", RenderArt.JSON.convertValue(mundo, Map.class));
            RenderArt.JSON.writeValue(ra.assetsDir.resolve("arte/" + sub + "/" + nome + ".json").toFile(), meta);
        }

        // entrada(s) do manifesto
        String fonte = "Blender (tools/blender/" + ra.blenderDir.relativize(o.yaml()).toString().replace('\\', '/')
                + ") + pixelizador";
        JsonNode man = desc.path("manifesto");
        List<JsonNode> entradas = new ArrayList<>();
        if (man.isArray()) man.forEach(entradas::add);
        else if (!man.isMissingNode()) entradas.add(man);
        for (JsonNode e : entradas) {
            Map<String, Object> m = new LinkedHashMap<>();
            String id = e.path("id").asText();
            m.put("id", id);
            List<String> folhas = new ArrayList<>();
            if (e.has("folhas")) e.get("folhas").forEach(f -> folhas.add(f.asText()));
            else folhas.addAll(arquivos.keySet());
            String primeira = arquivos.get(folhas.get(0));
            if (primeira == null) throw new IllegalStateException(o.id() + ": folha desconhecida no manifesto: " + folhas);
            anims = animsPorFolha.get(folhas.get(0));
            // V6: uma entrada com `tile: true` vira terreno mesmo fora da ficha de chão (estrutura)
            switch (e.path("tile").asBoolean(false) ? "chao" : tipo) {
                case "personagem", "lobo", "vulto", "bicho" -> {
                    m.put("type", "spritesheet");
                    m.put("file", primeira);
                    m.put("meta", primeira.replace(".png", ".json"));
                    m.put("frame", List.of(fw, fh));
                    m.put("anchor", List.of(ax, ay));
                    m.put("directions", direcoes);
                    m.put("animations", new LinkedHashMap<>(anims));
                    if (e.has("papel")) m.put("role", e.get("papel").asText());
                }
                case "chao", "pisos" -> {
                    m.put("type", "tile");
                    m.put("file", primeira);
                    if (e.has("prioridade")) m.put("priority", e.get("prioridade").asInt());
                }
                default -> {
                    m.put("type", "sprite");
                    m.put("file", primeira);
                    if (folhas.size() > 1) m.put("variants", folhas.stream().map(arquivos::get).toList());
                    m.put("anchor", List.of(ax, ay));
                    @SuppressWarnings("unchecked")
                    Map<String, Object> primeiraAnim = anims.isEmpty() ? null : (Map<String, Object>) anims.values().iterator().next();
                    if (primeiraAnim != null && ((Integer) primeiraAnim.get("frames")) > 1) {
                        m.put("frames", primeiraAnim.get("frames"));
                        m.put("fps", primeiraAnim.get("fps"));
                    }
                    if (brilhos.containsKey(folhas.get(0))) m.put("emissive", brilhos.get(folhas.get(0)));
                    m.put("meta", primeira.replace(".png", ".json"));
                }
            }
            m.put("scale", 2);
            m.put("set", conjunto(ra.blenderDir.relativize(o.yaml()).toString().replace('\\', '/'), id));
            m.put("source", fonte);
            m.put("license", "proprio");
            manifesto.put(id, m);
        }
        System.out.printf("  %s: %d folha(s), quadro %d×%d, âncora (%.0f, %.0f)%n", o.id(), arquivos.size(), fw, fh, ax, ay);
    }

    /** Terrenos que só existem em Caldris: o chão não tem ficha própria por região, então vale o terreno (F3-01). */
    static final java.util.Set<String> TERRENOS_DE_CALDRIS = java.util.Set.of("tile.paralelepipedo", "tile.laje_caldris");

    /**
     * O conjunto de atlas (F3-01) de uma entrada: sai da pasta da ficha ({@code fichaRelativa}, a partir de
     * tools/blender), porque os PNGs de Caldris e de Brasa-Velha dividem assets/arte/construcoes/. Pasta
     * desconhecida: {@code comum}, com aviso.
     */
    static String conjunto(String fichaRelativa, String id) {
        if (TERRENOS_DE_CALDRIS.contains(id)) return "caldris";
        String pasta = fichaRelativa.contains("/") ? fichaRelativa.substring(0, fichaRelativa.indexOf('/')) : "";
        return switch (pasta) {
            case "caldris" -> "caldris";
            case "ferrugem_cidade", "natureza", "construcoes", "chao", "decoracao" -> "ferrugem";
            case "personagens", "criaturas", "bichos", "itens", "objetos", "anim", "kit_humano", "interiores" -> "comum";   // interiores: as paredes aparecem em Fornal e em Covelas (F3-02)
            default -> {
                System.out.printf("  AVISO %s: pasta de ficha desconhecida '%s': conjunto comum%n", id, pasta);
                yield "comum";
            }
        };
    }

    /** O mesmo, a partir do campo {@code source} de uma entrada já gravada ("Blender (tools/blender/PASTA/x.yaml) + ..."). */
    static String conjuntoDaFonte(String source, String id) {
        String marca = "tools/blender/";
        int i = source == null ? -1 : source.indexOf(marca);
        if (i < 0) return TERRENOS_DE_CALDRIS.contains(id) ? "caldris" : null;
        String resto = source.substring(i + marca.length());
        int fim = resto.indexOf(')');
        return conjunto(fim < 0 ? resto : resto.substring(0, fim), id);
    }

    private static final java.util.regex.Pattern NUMERO_FINAL = java.util.regex.Pattern.compile("_([0-9]+)$");

    /** Âncora de cada tufo pintado com pincel: material folha_x_NN ↔ ponto tufoNNN do quadro. */
    static Map<Integer, int[]> ancoras(Map<Integer, Pixelizador.Material> mats, JsonNode pontos) {
        Map<Integer, int[]> out = new HashMap<>();
        for (Pixelizador.Material m : mats.values()) {
            if (m.pincel() == null) continue;
            var mt = NUMERO_FINAL.matcher(m.nome());
            if (!mt.find()) continue;
            JsonNode p = pontos.path(String.format("tufo%03d", Integer.parseInt(mt.group(1))));
            if (p.isMissingNode()) continue;
            out.put(m.indice(), new int[] {(int) Math.round(p.path("x").asDouble()), (int) Math.round(p.path("y").asDouble())});
        }
        return out;
    }

    static void copiar(BufferedImage src, int x0, int y0, int w, int h, BufferedImage dst, int dx, int dy) {
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int sx = x0 + x, sy = y0 + y;
                if (sx < src.getWidth() && sy < src.getHeight()) dst.setRGB(dx + x, dy + y, src.getRGB(sx, sy));
            }
    }

    /** Folhas de quem anda (gente e criaturas): o pixel solto, sem vizinho, pisca no jogo (VT-15). */
    static final java.util.Set<String> GENTE = java.util.Set.of("personagem", "lobo", "vulto", "bicho");

    /**
     * Apaga o pixel opaco sem nenhum vizinho opaco nas 8 direções (sobra do pontilhado da fumaça,
     * ponta de alça que a mão encobre). A sombra no chão não conta como vizinho nem é apagada.
     */
    static void semIsolados(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        java.util.List<int[]> soltos = new java.util.ArrayList<>();
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int c = img.getRGB(x, y);
                if ((c >>> 24) == 0 || c == Pixelizador.COR_SOMBRA) continue;
                boolean viz = false;
                for (int dy = -1; dy <= 1 && !viz; dy++)
                    for (int dx = -1; dx <= 1 && !viz; dx++) {
                        int xx = x + dx, yy = y + dy;
                        if ((dx == 0 && dy == 0) || xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
                        int v = img.getRGB(xx, yy);
                        viz = (v >>> 24) != 0 && v != Pixelizador.COR_SOMBRA;
                    }
                if (!viz) soltos.add(new int[] {x, y});
            }
        for (int[] p : soltos) img.setRGB(p[0], p[1], 0);
    }
}
