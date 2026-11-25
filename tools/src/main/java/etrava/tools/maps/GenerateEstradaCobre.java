package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gera os três mapas da estrada do cobre (R5-14): {@code cobre_trecho_a} (descampado), {@code cobre_vau}
 * (o rio, a ponte caída, a passagem rasa, o pedágio e o acampamento dos agrimensores) e {@code cobre_trecho_b}
 * (a subida, com o trilho velho). {@code gradlew :tools:generateEstradaCobre} sobrescreve os três .tmj.
 *
 * <p>Convenção dos três: a estrada corre de oeste (x pequeno) a leste (x grande); cada mapa tem a saída de
 * viagem {@code oeste} e a {@code leste} (o ponto fica a 1,5 m da borda; o ponto de chegada de mesmo nome, a
 * 3,5 m). O {@link MapBuilder} não tem terreno de água: o rio sai como {@code pedra} e a passagem como {@code plantio}, renomeados no tileset para {@code agua} e {@code agua_rasa}.
 * Os IDs {@code bv_*} da arte ainda não existem; o cliente desenha um marcador no lugar.
 */
public final class GenerateEstradaCobre {
    private record Caixa(double x0, double y0, double x1, double y1) {
        boolean perto(double x, double y, double margem) {
            return x > x0 - margem && x < x1 + margem && y > y0 - margem && y < y1 + margem;
        }
    }

    private final List<Caixa> ocupado = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        new GenerateEstradaCobre().trechoA().write(dir.resolve("cobre_trecho_a.tmj"));
        Path vau = dir.resolve("cobre_vau.tmj");
        new GenerateEstradaCobre().vau().write(vau);
        renomearTerrenos(vau);
        new GenerateEstradaCobre().trechoB().write(dir.resolve("cobre_trecho_b.tmj"));
    }

    /**
     * O MapBuilder não conhece água: o rio sai como {@code pedra} (só ele usa pedra no vau) e a passagem rasa como
     * {@code plantio} (só ela); aqui o tileset passa a dizer {@code agua} e {@code agua_rasa}. A colisão não muda.
     */
    private static void renomearTerrenos(Path arquivo) throws IOException {
        ObjectMapper json = new ObjectMapper();
        JsonNode raiz = json.readTree(arquivo.toFile());
        for (JsonNode tile : raiz.get("tilesets").get(0).get("tiles"))
            for (JsonNode prop : tile.get("properties")) {
                String v = prop.get("value").asText();
                if (v.equals("pedra")) ((ObjectNode) prop).put("value", "agua");
                else if (v.equals("plantio")) ((ObjectNode) prop).put("value", "agua_rasa");
            }
        json.writeValue(arquivo.toFile(), raiz);
    }

    // ---------------------------------------------------------------- ajudantes

    private void coisa(MapBuilder m, String id, double x, double y) {
        m.prop(id, x, y);
        ocupado.add(new Caixa(x - 0.6, y - 0.6, x + 0.6, y + 0.6));
    }

    private void grande(MapBuilder m, String id, double cx, double cy, double w, double d) {
        m.prop(id, cx, cy);
        ocupado.add(new Caixa(cx - w / 2, cy - d / 2, cx + w / 2, cy + d / 2));
    }

    /** Água do rio do vau (null nos outros mapas): nada de árvore ou pedra a menos de 2 tiles dela. */
    private boolean[] agua;

    private static double ruido(int a, int b) {
        long h = a * 73856093L ^ b * 19349663L ^ 0x9E3779B97F4A7C15L;
        h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    /** Põe o rio no terreno e na colisão: agua = pedra bloqueada, rasa = plantio livre. */
    private void aplicarRio(MapBuilder m, boolean[] rasa) {
        for (int i = 0; i < agua.length; i++) {
            if (!agua[i]) continue;
            int x = i % m.w, y = i / m.w;
            m.set(x, y, rasa[i] ? PLANTIO : PEDRA);
            if (rasa[i]) m.unblock(x, y); else m.block(x, y);
        }
    }

    private boolean pertoDaAgua(MapBuilder m, double x, double y) {
        if (agua == null) return false;
        for (int dy = -2; dy <= 2; dy++)
            for (int dx = -2; dx <= 2; dx++) {
                int tx = (int) x + dx, ty = (int) y + dy;
                if (tx >= 0 && ty >= 0 && tx < m.w && ty < m.h && agua[ty * m.w + tx]) return true;
            }
        return false;
    }

    private boolean livre(MapBuilder m, double x, double y, double margem) {
        if (pertoDaAgua(m, x, y)) return false;
        if (x < 2 || y < 2 || x > m.w - 2 || y > m.h - 2) return false;
        if (m.collision[(int) y * m.w + (int) x] != 0) return false;
        for (Caixa c : ocupado) if (c.perto(x, y, margem)) return false;
        return m.marked.stream().noneMatch(p -> Math.hypot(p[0] - x, p[1] - y) < 2.2);
    }

    /** Tem estrada, trilho ou pedra de leito a menos de um passo? */
    private static boolean perto(MapBuilder m, double x, double y, int folga) {
        for (int dy = -folga; dy <= folga; dy++)
            for (int dx = -folga; dx <= folga; dx++) {
                int t = m.terrainAt((int) x + dx, (int) y + dy);
                if (t == TERRA || t == PEDRA || t == PLANTIO) return true;
            }
        return false;
    }

    /** Espalha {@code n} coisas pela grama livre, longe da estrada e dos pontos. */
    private void espalhar(MapBuilder m, Random rnd, int n, double margem, String... ids) {
        for (int i = 0; i < n; i++) {
            double x = Math.floor(2 + rnd.nextDouble() * (m.w - 4)) + 0.5 + (rnd.nextDouble() - 0.5) * 0.6;
            double y = Math.floor(2 + rnd.nextDouble() * (m.h - 4)) + 0.5 + (rnd.nextDouble() - 0.5) * 0.6;
            String id = ids[rnd.nextInt(ids.length)];
            if (m.terrainAt((int) x, (int) y) != GRAMA || !livre(m, x, y, margem) || perto(m, x, y, 1)) continue;
            coisa(m, id, x, y);
        }
    }

    private static void saidas(MapBuilder m, double yOeste, double yLeste) {
        m.spot("oeste", 1.5, yOeste);
        m.spot("leste", m.w - 1.5, yLeste);
        m.spawn("oeste", 3.5, yOeste);
        m.spawn("leste", m.w - 3.5, yLeste);
        m.spawn("jogador", 3.5, yOeste);
    }

    private void conferir(MapBuilder m) {
        for (double[] p : m.marked) {
            int x = (int) p[0], y = (int) p[1];
            if (p[0] < 1 || p[1] < 1 || p[0] > m.w - 1 || p[1] > m.h - 1)
                throw new IllegalStateException("ponto fora do mapa: " + p[0] + "," + p[1]);
            if (m.collision[y * m.w + x] != 0)
                throw new IllegalStateException("ponto em cima de colisão: " + p[0] + "," + p[1]);
            for (Caixa c : ocupado)
                if (p[0] > c.x0() && p[0] < c.x1() && p[1] > c.y0() && p[1] < c.y1())
                    throw new IllegalStateException("ponto dentro de uma pegada: " + p[0] + "," + p[1]);
        }
    }

    // ---------------------------------------------------------------- trecho A: o descampado

    private MapBuilder trechoA() {
        MapBuilder m = new MapBuilder(48, 32, GRAMA);
        Random rnd = new Random(4801);
        m.border();
        m.road(0, 16, 12, 17, 3.0, TERRA);
        m.road(12, 17, 24, 15, 3.0, TERRA);
        m.road(24, 15, 36, 17, 3.0, TERRA);
        m.road(36, 17, 48, 16, 3.0, TERRA);
        saidas(m, 16.2, 16.2);
        // pontos dos encontros: o mato aberto dos dois lados da estrada
        m.spot("mato_norte", 14.0, 6.0);
        m.spot("mato_sul", 30.0, 26.0);
        m.spot("beira_estrada", 22.0, 13.0);
        // descampado: quase sem árvore, mato seco e pedra solta; um afloramento no meio
        for (double[] p : new double[][] {{18.5, 7.5}, {19.6, 8.4}, {17.6, 8.6}, {19.0, 9.6}}) coisa(m, "pedras", p[0], p[1]);
        for (double[] p : new double[][] {{33.0, 24.0}, {34.2, 24.8}, {32.4, 25.4}}) coisa(m, "pedras", p[0], p[1]);
        coisa(m, "arvore_morta", 8.5, 9.5);
        coisa(m, "arvore_morta", 38.5, 8.0);
        coisa(m, "arvore_morta", 26.5, 24.5);
        coisa(m, "marco", 24.6, 18.4);
        espalhar(m, rnd, 14, 2.0, "pedras"); // o mato é a camada de decoração (decoracao.yaml)
        espalhar(m, rnd, 8, 2.0, "arvore_morta", "arvore_b");
        conferir(m);
        return m;
    }

    // ---------------------------------------------------------------- trecho B: a subida e o trilho velho

    private MapBuilder trechoB() {
        MapBuilder m = new MapBuilder(48, 32, GRAMA);
        Random rnd = new Random(4802);
        m.border();
        // a estrada sobe de sudoeste para nordeste
        double[][] estrada = {{0, 24}, {14, 22}, {26, 16}, {38, 10}, {48, 9}};
        for (int i = 0; i < estrada.length - 1; i++)
            m.road(estrada[i][0], estrada[i][1], estrada[i + 1][0], estrada[i + 1][1], 3.0, TERRA);
        // o trilho velho: um leito de pedra a quatro metros ao sul da estrada, com dormentes (estacas) e
        // postes de cerca caídos; o trecho some por baixo do mato e volta adiante
        double[][] trilho = new double[estrada.length][];
        for (int i = 0; i < estrada.length; i++) trilho[i] = new double[] {estrada[i][0], estrada[i][1] + 4.5};
        for (int i = 0; i < trilho.length - 1; i++)
            m.road(trilho[i][0], trilho[i][1], trilho[i + 1][0], trilho[i + 1][1], 1.6, PEDRA);
        saidas(m, 24.2, 9.2);
        m.spot("mato_norte", 12.0, 8.0);
        m.spot("mato_sul", 14.0, 29.0);
        m.spot("beira_estrada", 20.0, 17.5);
        m.spot("trilho", 29.0, 24.5);
        for (int i = 0; i < trilho.length - 1; i++) {
            double dx = trilho[i + 1][0] - trilho[i][0], dy = trilho[i + 1][1] - trilho[i][1];
            double len = Math.hypot(dx, dy);
            for (double s = 2.0; s < len - 1; s += 3.2) {
                if (rnd.nextInt(4) == 0) continue; // dormente que sumiu
                double x = trilho[i][0] + dx * s / len, y = trilho[i][1] + dy * s / len;
                if (x > 2 && x < m.w - 2 && y > 2 && y < m.h - 2 && livre(m, x, y, 0.4)) coisa(m, "estaca", x, y);
            }
        }
        // trilho velho abandonado: trilhos soltos em fila torta, meio enterrados, à beira do caminho
        double[][] soltos = {{16.0, 27.0}, {18.3, 26.6}, {20.8, 26.0}, {23.0, 24.9}, {25.6, 24.6}, {34.5, 20.2}, {36.8, 19.4}};
        for (double[] p : soltos) if (livre(m, p[0], p[1], 0.3)) coisa(m, "bv_trilho_solto", p[0], p[1]);
        // uma carroça tombada no trilho, o que sobrou da última carga
        coisa(m, "carroca", 31.0, 22.4);
        coisa(m, "caixote", 32.6, 22.0);
        coisa(m, "barril", 29.2, 21.0);
        coisa(m, "pedras", 12.0, 26.0);
        coisa(m, "marco", 20.6, 19.4);
        // mato baixo por toda a subida, pedra, uma ou outra árvore seca
        espalhar(m, rnd, 16, 2.0, "pedras"); // o mato é a camada de decoração (decoracao.yaml)
        espalhar(m, rnd, 14, 2.0, "arvore_b", "arvore", "arvore_morta");
        conferir(m);
        return m;
    }

    // ---------------------------------------------------------------- o vau

    private MapBuilder vau() {
        MapBuilder m = new MapBuilder(56, 40, GRAMA);
        Random rnd = new Random(5640);
        m.border();
        // a estrada vem do oeste até o pedágio, segue até a ponte caída (onde acaba) e desvia para a passagem rasa
        m.road(0, 20, 14, 20, 3.4, TERRA);
        m.road(14, 20, 23, 19.5, 3.2, TERRA);     // até a cabeceira da ponte
        m.road(14, 20, 20, 24, 3.0, TERRA);       // o desvio até a passagem rasa
        m.road(20, 24, 24, 24.5, 3.0, TERRA);
        // o rio: de borda a borda (norte -> sul), serpenteando, 6 a 9 m de largura, margem recortada tile a tile.
        // A passagem rasa fica nas linhas 23 a 25. Fora dela, alguns tiles rasos na beira (andáveis).
        agua = new boolean[m.w * m.h];
        boolean[] rasa = new boolean[m.w * m.h];
        for (int y = 0; y < m.h; y++) {
            double centro = 28.5 + 2.4 * Math.sin((y - 22) * 0.17) + 0.8 * Math.sin(y * 0.43);
            double larg = 7.5 + 1.5 * Math.sin(y * 0.31 + 1.0);
            double oeste = centro - larg / 2 + (ruido(y, 1) - 0.5) * 1.4;
            double leste = centro + larg / 2 + (ruido(y, 2) - 0.5) * 1.4;
            for (int x = 1; x < m.w - 1; x++) // linhas 0 e H-1 (a borda) também: o rio chega até o fim do mapa
                if (x + 0.5 >= oeste && x + 0.5 <= leste) agua[y * m.w + x] = true;
        }
        for (int y = 2; y < m.h - 2; y++)
            for (int x = 2; x < m.w - 2; x++) {
                int i = y * m.w + x;
                if (!agua[i]) continue;
                boolean beira = !agua[i - 1] || !agua[i + 1] || !agua[i - m.w] || !agua[i + m.w];
                if (beira && y != 22 && y != 26 && ruido(x * 57 + y, 3) < 0.3) rasa[i] = true;
            }
        for (int y = 23; y <= 25; y++)
            for (int x = 1; x < m.w - 1; x++) if (agua[y * m.w + x]) rasa[y * m.w + x] = true;
        for (int y = 23; y <= 25; y++) // a terra da estrada até as duas margens da passagem
            for (int x = 18; x < 40; x++) if (!agua[y * m.w + x]) m.set(x, y, TERRA);
        aplicarRio(m, rasa);
        // a estrada do outro lado: da cabeceira leste da ponte e da passagem até a saída
        m.road(32, 19.5, 44, 21, 3.2, TERRA);
        m.road(31, 24.5, 38, 23, 3.0, TERRA);
        m.road(38, 23, 44, 21, 3.0, TERRA);
        m.road(44, 21, 56, 21, 3.4, TERRA);
        aplicarRio(m, rasa); // as estradas não passam por cima da água
        saidas(m, 20.2, 21.2);

        // ---- a ponte caída, no meio do rio (bloqueada: o rio já bloqueia)
        grande(m, "bv_ponte_caida", 28.0, 19.5, 9, 4);
        // pedras do leito na passagem rasa, para marcar o vau
        for (int y : new int[] {22, 27}) { // pedras do leito nas duas beiras, nunca na água
            int xo = -1, xl = -1;
            for (int x = 0; x < m.w; x++) if (agua[y * m.w + x]) { if (xo < 0) xo = x; xl = x; }
            coisa(m, "pedras", xo - 2.5, y + 0.5);
            coisa(m, "pedras", xl + 3.5, y + 0.5);
        }

        // ---- o pedágio, na estrada antes do vau: a barreira cobre a metade norte da estrada (3,4 m de largura);
        // a metade sul fica livre até a arte dizer a pegada e o conteúdo do pedágio (R6) fechar a passagem
        grande(m, "bv_barreira_pedagio", 16.0, 18.9, 1.4, 1.6);
        coisa(m, "barril", 14.6, 17.6);
        coisa(m, "caixote", 17.4, 17.4);
        coisa(m, "lampiao", 15.0, 22.2);

        // ---- o acampamento dos agrimensores, na margem leste, ao sul da estrada
        grande(m, "bv_tenda_agrimensor", 42.0, 29.5, 4, 4);
        grande(m, "bv_tenda_agrimensor", 46.5, 30.5, 4, 4);
        grande(m, "bv_tenda_agrimensor", 37.0, 32.5, 4, 4);
        coisa(m, "bv_estacas", 36.0, 27.0);
        coisa(m, "bv_estacas", 48.5, 26.0);
        coisa(m, "bv_estacas", 34.5, 21.2);
        // ---- as estacas do F2 (R8-02): aparecem quando a notícia chega (setProp estacas_vau). Uma fileira ao norte da
        // estrada, que desce até a margem oeste junto da ponte caída e aponta para o outro lado do rio, por onde a
        // ferrovia passaria. Fora do caminho raso (linhas 23 a 25) e do pedágio; keyed não bloqueia (bv_estacas é blocks: false).
        m.keyed("bv_estacas_vau", "estacas_vau", 17.6, 13.8);
        m.keyed("bv_estacas_vau", "estacas_vau", 19.3, 14.4);
        m.keyed("bv_estacas_vau", "estacas_vau", 21.0, 15.0);
        m.keyed("bv_estacas_vau", "estacas_vau", 22.5, 15.6);
        coisa(m, "caixote", 44.2, 27.0);
        coisa(m, "caixote", 45.0, 27.2);
        coisa(m, "barril", 39.4, 31.0);
        coisa(m, "banca", 43.5, 26.0);
        coisa(m, "lampiao", 42.0, 24.8);
        coisa(m, "lampiao", 38.0, 24.8);

        // ---- pontos
        m.spot("pedagio", 16.0, 21.4);              // onde fica o cobrador
        m.spot("ponte", 21.5, 18.6);                // a cabeceira oeste da ponte caída
        m.spot("passagem", 28.0, 24.0);             // a passagem rasa
        m.spot("acampamento", 40.0, 25.8);          // o fogo dos agrimensores
        m.spot("agrimensora", 38.6, 26.4);          // onde Sena Brask trabalha
        m.spot("beira_estrada", 10.0, 22.0);
        m.spot("mato_norte", 14.0, 8.0);
        m.spot("mato_sul", 48.0, 34.0);
        // a saída de mato que contorna o pedágio (R3-04: "furar"): sem efeito por ora
        m.spot("mato_pedagio", 15.0, 31.0);

        // ---- árvores e mato: só em grama livre e longe da estrada, do rio e do acampamento
        espalhar(m, rnd, 12, 2.0, "pedras"); // o mato é a camada de decoração (decoracao.yaml)
        espalhar(m, rnd, 60, 2.0, "arvore", "arvore_b", "arvore_morta");
        // um par de fardos junto ao acampamento (a carga dos agrimensores)
        coisa(m, "feno", 40.6, 29.2);
        coisa(m, "feno", 49.0, 29.0);
        conferir(m);
        return m;
    }
}
