package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * D-234: a Rua das Lanternas (Fornal grande, onda 1), 84 x 50 m, e os seis interiores dela. Todo prop {@code ln_*}
 * tem arte (D-235, D-237, D-238); as pegadas vêm de content/props/lanternas.yaml.
 * {@code gradlew :tools:generateFornalLanternas} sobrescreve {@code fornal_lanternas.tmj} e os interiores.
 *
 * <p>A rua sobe em três degraus para nordeste: do beco do bar (sudoeste) ao largo do teatro (nordeste). A ordem
 * importa: uma fachada só tapa o que está a noroeste dela, então cada trecho recua para o norte em relação ao
 * anterior e nenhuma casa cobre a rua. Pelo mesmo motivo, ao sul só há muro baixo e quintal.
 * Convenção de Fornal: construção centrada em (cx, cy), porta no meio da face sul, ponto "_porta" a 0,7 m.
 */
public final class GenerateFornalLanternas {
    private static final int W = 84, H = 50;

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        Path saida = dir.resolve("fornal_lanternas.tmj");
        rua().write(saida);
        renomearTerrenos(saida);
        celeste().write(dir.resolve("fornal_celeste.tmj"));
        penhores().write(dir.resolve("fornal_penhores.tmj"));
        coreto().write(dir.resolve("fornal_coreto.tmj"));
        banhos().write(dir.resolve("fornal_banhos.tmj"));
        pensao().write(dir.resolve("fornal_pensao.tmj"));
        barbeiro().write(dir.resolve("fornal_barbeiro.tmj"));
    }

    // ------------------------------------------------------------------ a rua

    private record Casa(String id, double cx, double cy, double w, double d) {}

    private final MapBuilder m = new MapBuilder(W, H, NONE);
    private final List<Casa> casas = new ArrayList<>();

    static MapBuilder rua() {
        GenerateFornalLanternas g = new GenerateFornalLanternas();
        g.montar();
        return g.m;
    }

    /** Abre [x0,x1) x [y0,y1) com o terreno t. */
    private void abrir(int x0, int y0, int x1, int y1, int t) {
        m.rect(x0, y0, x1, y1, t);
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) m.unblock(x, y);
    }

    private void casa(String id, double cx, double cy, double w, double d) {
        m.prop(id, cx, cy);
        casas.add(new Casa(id, cx, cy, w, d));
        m.rect((int) (cx - w / 2), (int) (cy - d / 2), (int) (cx + w / 2), (int) (cy + d / 2), LAJOTA);
    }

    /** Objeto de rua: fecha a pegada e confere se não seria desenhado atrás da casa que tem ao fundo. */
    private void objeto(String id, double cx, double cy, double w, double d) {
        m.prop(id, cx, cy);
        for (int y = (int) Math.floor(cy - d / 2); y < Math.ceil(cy + d / 2); y++)
            for (int x = (int) Math.floor(cx - w / 2); x < Math.ceil(cx + w / 2); x++) m.block(x, y);
        for (Casa c : casas) {
            boolean naFrente = cy >= c.cy + c.d / 2 || cx >= c.cx + c.w / 2;
            double tela = cx - cy, esq = c.cx - c.w / 2 - c.cy - c.d / 2, dir = c.cx + c.w / 2 - c.cy + c.d / 2;
            if (naFrente && tela > esq - 1 && tela < dir + 1 && cx + cy <= c.cx + c.cy)
                throw new IllegalStateException(id + " em (" + cx + "," + cy + ") sairia atrás de " + c.id);
        }
    }

    private void porta(String nome, double x, double fachada) {
        m.spot(nome + "_porta", x, fachada + 0.7);
        m.spawn(nome + "_porta", x, fachada + 1.9);
    }

    private void muro(double x0, double x1, double y) {
        for (double x = x0; x < x1; x += 2) objeto("fn_parapeito", x + 1, y, 2, 0.5);
    }

    private void montar() {
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) m.block(x, y);

        // ---- o chão (terra = paralelepípedo, lajota = calçada, pedra = terra batida, depois de renomear)
        abrir(1, 40, 32, 47, LAJOTA);        // 1º trecho: a parte pobre
        abrir(1, 42, 32, 46, TERRA);
        abrir(9, 47, 12, 50, TERRA);         // o beco que vem do Fundo, ao lado do bar
        abrir(25, 30, 32, 42, LAJOTA);       // sobe
        abrir(26, 32, 31, 46, TERRA);
        abrir(25, 30, 62, 37, LAJOTA);       // 2º trecho: as portas da noite
        abrir(26, 32, 60, 36, TERRA);
        abrir(54, 20, 83, 34, LAJOTA);       // o largo do teatro
        abrir(56, 23, 60, 36, TERRA);
        abrir(56, 23, 82, 27, TERRA);
        abrir(77, 34, 83, 46, LAJOTA);       // a ladeira que desce à ponta leste do Fundo
        abrir(78, 23, 82, 46, TERRA);
        m.rect(32, 37, 77, 47, PEDRA);       // os quintais, ao sul
        m.rect(62, 34, 77, 37, PEDRA);
        abrir(40, 38, 53, 45, PEDRA);        // o das lavadeiras é aberto
        abrir(45, 37, 47, 38, PEDRA);

        // ---- 1º trecho, portas em y = 40
        casa("ln_casa_porao", 4.5, 37, 5, 6);
        casa("ln_pensao", 11, 37, 8, 6);
        casa("ln_barbeiro", 17.5, 37, 5, 6);
        casa("ln_casa_andaime", 22.5, 37, 5, 6);
        // ---- 2º trecho, portas em y = 30
        casa("ln_penhores", 29.5, 27, 7, 6);
        casa("ln_casa_varal", 35.5, 27, 5, 6);
        casa("ln_casa_celeste", 43.5, 26, 11, 8);
        casa("ln_casa_janela_tapada", 51.5, 27, 5, 6);
        // ---- o largo, portas em y = 20
        casa("ln_banhos", 59.5, 16, 9, 8);
        casa("ln_coreto", 71.5, 15, 13, 10);
        casa("ln_casa_andaime", 80.5, 17, 5, 6);
        // ---- os fundos: telhado atrás de telhado
        for (double[] p : new double[][] {{5, 31}, {13, 31}, {21, 31}, {29, 21}, {44, 19}, {59, 9}}) casa("ln_fundos_a", p[0], p[1], 8, 6);
        for (double[] p : new double[][] {{23, 25}, {36, 19}, {51, 21}, {68, 7}, {74, 7}, {80, 11}}) casa("ln_fundos_b", p[0], p[1], 6, 6);

        // ---- muros baixos do lado sul
        muro(1, 9, 47.5);
        muro(12, 32, 47.5);
        for (double y = 38; y < 47; y += 2) objeto("fn_guarda_ponte", 32.5, y, 0.5, 2);
        muro(33, 45, 37.5);
        muro(47, 61, 37.5);
        muro(63, 77, 34.5);
        for (double y = 36; y < 47; y += 2) objeto("fn_guarda_ponte", 76.5, y, 0.5, 2);
        muro(77, 83, 46.5);
        muro(33, 77, 47.25);                 // o fundo dos quintais
        for (double y = 41; y < 47; y += 2) objeto("fn_guarda_ponte", 0.5, y, 0.5, 2);     // as pontas: nada acaba no vazio
        for (double y = 21; y < 47; y += 2) objeto("fn_guarda_ponte", 83.25, y, 0.5, 2);

        // ---- luz: a rua acende depois do apito
        for (double[] p : new double[][] {{3.5, 46.5}, {14.5, 46.5}, {23.5, 46.5}, {15.5, 40.5}, {25.5, 38.5}, {31.5, 41.5},
                {33.5, 30.5}, {39.5, 36.5}, {50.5, 36.5}, {49.5, 30.5}, {55.5, 28.5}, {61.5, 36.5}, {64.5, 20.5}, {78.5, 20.5},
                {66.5, 33.5}, {75.5, 33.5}, {82.5, 32.5}, {77.5, 40.5}})
            objeto("fn_poste_gas", p[0], p[1], 1, 1);

        // ---- coisas de rua
        objeto("fn_banca", 20, 46.5, 2, 1);                 // castanha e gim
        objeto("fn_banca", 57, 28.5, 2, 1);
        objeto("fn_banca", 70, 30.5, 2, 1);                 // o que se come antes do teatro
        objeto("fn_banca", 73, 30.5, 2, 1);
        for (double[] p : new double[][] {{66, 27.5}, {70, 27.5}, {74, 27.5}, {42, 36.5}, {7, 46.5}}) objeto("fn_banco_comprido", p[0], p[1], 2, 1);
        objeto("fn_cartaz", 66.5, 21.5, 1, 1);              // o programa da noite
        objeto("carroca", 65.5, 31.5, 3, 1);
        for (double[] p : new double[][] {{1.5, 41.5}, {2.5, 41.5}, {29.5, 46.5}, {53.5, 36.5}, {62.5, 33.5}, {63.5, 33.5}, {81.5, 45.5}})
            objeto("caixote", p[0], p[1], 1, 1);
        for (double[] p : new double[][] {{20.5, 40.5}, {38.5, 36.5}, {54.5, 30.5}, {77.5, 34.5}, {12.5, 46.5}}) objeto("barril", p[0], p[1], 1, 1);
        objeto("fn_cano", 25.5, 36, 1, 4);
        // os quintais
        objeto("fn_varal", 42.5, 41.5, 3, 0.6);
        objeto("fn_varal", 42.5, 43.5, 3, 0.6);
        objeto("fn_varal", 50.5, 42.5, 3, 0.6);
        objeto("fn_tanque", 48, 44.5, 2, 1);
        objeto("fn_tanque", 45, 44.5, 2, 1);
        for (double[] p : new double[][] {{36.5, 41}, {58.5, 41}, {69.5, 38}}) objeto("fn_carvao", p[0], p[1], 3, 2);
        for (double[] p : new double[][] {{35, 44.5}, {62, 43.5}, {65, 38.5}, {72, 42.5}}) objeto("fn_sacaria", p[0], p[1], 2, 1);
        for (double[] p : new double[][] {{38.5, 44.5}, {55.5, 43.5}, {56.5, 43.5}, {63.5, 40.5}, {74.5, 38.5}, {73.5, 45.5}}) objeto("caixote", p[0], p[1], 1, 1);

        // ---- pontos
        m.spot("beco", 10.5, 48.6);          // -> o Fundo, ao lado do bar
        m.spawn("beco", 10.5, 46.6);
        m.spawn("jogador", 10.5, 46.6);
        m.spot("ladeira", 80, 44.6);         // -> a ponta leste do Fundo
        m.spawn("ladeira", 80, 42.6);
        porta("pensao", 11, 40);
        porta("barbeiro", 17.5, 40);
        porta("penhores", 29.5, 30);
        porta("celeste", 43.5, 30);
        porta("banhos", 59.5, 20);
        porta("coreto", 71.5, 20);
        m.spot("casa_1", 4.5, 40.7);
        m.spawn("casa_1", 4.5, 41.9);
        m.spot("casa_2", 22.5, 40.7);
        m.spawn("casa_2", 22.5, 41.9);
        m.spot("casa_3", 35.5, 30.7);
        m.spawn("casa_3", 35.5, 31.9);
        m.spot("casa_4", 51.5, 30.7);
        m.spawn("casa_4", 51.5, 31.9);
        m.spot("casa_5", 80.5, 20.7);
        m.spawn("casa_5", 80.5, 21.9);
        m.spot("roda_1", 8, 44);
        m.spot("roda_2", 28.5, 38);
        m.spot("roda_3", 46.5, 34);
        m.spot("roda_4", 63, 24);
        m.spot("roda_5", 76, 25);
        m.spot("fila_teatro", 71.5, 22.4);
        m.spot("fila_teatro_fim", 71.5, 26);
        m.spot("freguesia_1", 20, 45.4);
        m.spot("freguesia_2", 71.5, 32);
        m.spot("tanque_1", 45, 43.5);
        m.spot("tanque_2", 48, 43.5);
        m.spot("quintal", 46, 40);

        conferirAlcance(m, 10, 46);
    }

    /** Todo ponto marcado tem de estar em tile aberto e ser alcançável a pé do beco. */
    private static void conferirAlcance(MapBuilder m, int x0, int y0) {
        boolean[] visto = new boolean[W * H];
        ArrayDeque<Integer> fila = new ArrayDeque<>();
        fila.add(y0 * W + x0);
        visto[y0 * W + x0] = true;
        while (!fila.isEmpty()) {
            int c = fila.poll(), x = c % W, y = c / W;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= W || ny >= H) continue;
                int n = ny * W + nx;
                if (visto[n] || m.collision[n] != 0) continue;
                visto[n] = true;
                fila.add(n);
            }
        }
        StringBuilder ruim = new StringBuilder();
        for (double[] p : m.marked)
            if (!visto[(int) p[1] * W + (int) p[0]]) ruim.append(" (").append(p[0]).append(",").append(p[1]).append(")");
        if (ruim.length() > 0) throw new IllegalStateException("pontos que não se alcança a pé do beco:" + ruim);
    }

    private static void renomearTerrenos(Path arquivo) throws IOException {
        ObjectMapper json = new ObjectMapper();
        JsonNode raiz = json.readTree(arquivo.toFile());
        for (JsonNode tile : raiz.get("tilesets").get(0).get("tiles"))
            for (JsonNode prop : tile.get("properties")) {
                String v = prop.get("value").asText();
                if (v.equals("terra")) ((ObjectNode) prop).put("value", "paralelepipedo");
                else if (v.equals("pedra")) ((ObjectNode) prop).put("value", "terra");
                else if (v.equals("lajota")) ((ObjectNode) prop).put("value", "laje_caldris");
            }
        json.writeValue(arquivo.toFile(), raiz);
    }

    // ------------------------------------------------------------------ os interiores

    private static String[] parede(int n, int[] portas, int... janelas) {
        String[] p = new String[n];
        Arrays.fill(p, "lisa");
        for (int j : janelas) p[j] = "janela";
        for (int j : portas) p[j] = "porta";
        return p;
    }

    private static void varios(MapBuilder m, String id, double[]... onde) {
        for (double[] p : onde) m.prop(id, p[0], p[1]);
    }

    private static double[] em(double x, double y) { return new double[] {x, y}; }

    private static void entrada(MapBuilder m, double x) {
        m.spot("porta", x, 1.5);
        m.spawn("porta", x, 2.9);
        m.spawn("jogador", x, 4.0);
    }

    /** A Casa de Dona Celeste, 18 x 12 m: o salão com bar e piano e, atrás dos biombos, as quatro portas dos quartos (fechadas). */
    static MapBuilder celeste() {
        MapBuilder m = new MapBuilder(20, 14, NONE);
        m.room(1, 1, 19, 13, TABUAS, parede(18, new int[] {4, 10, 12, 14, 16}, 2, 7), parede(12, new int[0], 3, 9));
        varios(m, "ln_biombo", em(12, 4.5), em(14.4, 4.5), em(16.8, 4.5));
        m.prop("fn_balcao_bar", 2.6, 6.0);
        m.prop("fn_estante", 2.2, 1.4);
        m.prop("fn_estante", 8.6, 1.4);
        m.prop("fn_fogao", 1.5, 3.5);
        m.prop("ln_piano", 8.5, 5.5);
        varios(m, "ln_sofa", em(12, 6.5), em(16, 6.5), em(16, 11.5));
        varios(m, "fn_mesa_tabua", em(6, 10), em(11, 10));
        varios(m, "fn_banco_comprido", em(6, 11.2), em(11, 11.2));
        varios(m, "fn_mesinha", em(14, 6.5), em(18.4, 9), em(1.6, 12.4));
        varios(m, "barril", em(1.6, 8.5), em(1.6, 9.5));
        entrada(m, 5.5);
        m.spot("balcao", 2.6, 7.4);
        m.spot("piano", 8.5, 6.8);
        m.spot("dona", 6.5, 4.0);
        m.spot("sofa_1", 12, 7.6);
        m.spot("sofa_2", 16, 7.6);
        m.spot("mesa_1", 6, 8.8);
        m.spot("mesa_2", 11, 8.8);
        m.spot("corredor", 14.4, 2.8);
        return m;
    }

    /** Penhores Azambuja, 9 x 7 m: a vitrine corta a loja; atrás dela, o que é dos outros. */
    static MapBuilder penhores() {
        MapBuilder m = new MapBuilder(11, 9, NONE);
        m.room(1, 1, 10, 8, TABUAS, parede(9, new int[] {4}, 7), parede(7, new int[0], 2));
        varios(m, "ln_vitrine", em(2.5, 5.0), em(5.5, 5.0));
        varios(m, "fn_estante", em(2.2, 1.4), em(8.4, 1.4));
        m.prop("fn_armario", 1.5, 7.5);
        varios(m, "fn_bau", em(3.0, 7.5), em(4.2, 7.5));
        m.prop("fn_mesinha", 9.4, 7.4);
        m.spot("porta", 5.5, 1.5);
        m.spawn("porta", 5.5, 2.9);
        m.spawn("jogador", 5.5, 3.4);
        m.spot("dono", 4, 6.3);
        m.spot("vitrine", 2.5, 3.2);
        return m;
    }

    /** O Coreto, 24 x 16 m: palco ao fundo, bancos, camarotes a leste e o ringue da luta de fim de noite. */
    static MapBuilder coreto() {
        MapBuilder m = new MapBuilder(26, 18, NONE);
        m.room(1, 1, 25, 17, TABUAS, parede(24, new int[] {3}, 6), parede(16, new int[0], 5, 11));
        m.prop("ln_palco", 15, 2.6);
        varios(m, "ln_camarote", em(23.4, 6), em(23.4, 9), em(23.4, 12));
        for (double y : new double[] {6.5, 8.5, 10.5}) for (double x : new double[] {11.5, 15, 18.5}) m.prop("fn_banco_comprido", x, y);
        m.prop("ln_ringue", 13, 14.4);
        m.prop("fn_balcao_bar", 2.6, 7);
        varios(m, "fn_estante", em(2.2, 1.4), em(7.2, 1.4));
        varios(m, "fn_mesa_tabua", em(4, 11.5), em(4, 14.5));
        varios(m, "fn_banco_comprido", em(4, 12.7), em(4, 15.7));
        varios(m, "barril", em(1.6, 8.6), em(1.6, 9.6), em(24.3, 15.6));
        entrada(m, 4.5);
        m.spot("frente_do_palco", 15, 5.1);
        m.spot("plateia_1", 11.5, 7.5);
        m.spot("plateia_2", 15, 7.5);
        m.spot("plateia_3", 18.5, 9.5);
        m.spot("camarote", 21.2, 9);
        m.spot("ringue", 10, 14.4);
        m.spot("balcao", 2.6, 8.4);
        m.spot("mesa", 4, 10.4);
        return m;
    }

    /** Os banhos públicos, 14 x 10 m: caldeira, seis banheiras e a mesa das fichas junto à porta. */
    static MapBuilder banhos() {
        MapBuilder m = new MapBuilder(16, 12, NONE);
        m.room(1, 1, 15, 11, LAJOTA, parede(14, new int[] {5}, 9, 12), parede(10, new int[0], 6));
        m.prop("ln_caldeira_banho", 2.2, 2.2);
        varios(m, "ln_banheira", em(9.5, 3.5), em(11.5, 3.5), em(13.5, 3.5), em(9.5, 8), em(11.5, 8), em(13.5, 8));
        varios(m, "ln_biombo", em(8, 5.8));
        varios(m, "fn_tanque", em(2.2, 6.5), em(2.2, 8.5));
        m.prop("fn_mesa_tabua", 4.6, 4.6);
        m.prop("fn_banco_comprido", 5.5, 8.5);
        m.prop("fn_armario", 1.5, 10.5);
        m.prop("barril", 4.2, 1.6);
        entrada(m, 6.5);
        m.spot("fichas", 4.6, 5.8);
        m.spot("banheira_1", 10.5, 5.2);
        m.spot("banheira_2", 12.5, 9.6);
        m.spot("caldeira", 2.2, 4.0);
        m.spot("banco", 5.5, 9.7);
        return m;
    }

    /** A pensão da cama quente, 12 x 9 m: oito camas, dois turnos em cada uma. */
    static MapBuilder pensao() {
        MapBuilder m = new MapBuilder(14, 11, NONE);
        m.room(1, 1, 13, 10, TABUAS, parede(12, new int[] {5}, 2, 9), parede(9, new int[0], 4));
        for (double x : new double[] {1.6, 3.6, 9.4, 11.4}) for (double y : new double[] {2.2, 6.6}) m.prop("fn_cama_ferro", x, y);
        varios(m, "fn_bau", em(2.6, 1.6), em(10.4, 1.6));
        m.prop("fn_armario", 12.5, 1.6);
        m.prop("fn_fogao", 6.5, 9.4);
        m.prop("fn_mesa_tabua", 6.5, 6.4);
        m.prop("fn_mesinha", 12.4, 9.4);
        entrada(m, 6.5);
        m.spot("cama", 4.7, 2.6);
        m.spot("bilhetes", 6.5, 5.2);
        m.spot("fogao", 7.7, 8.6);
        return m;
    }

    /** O barbeiro, 8 x 7 m: duas cadeiras e, atrás do biombo, a mesa de jogo. */
    static MapBuilder barbeiro() {
        MapBuilder m = new MapBuilder(10, 9, NONE);
        m.room(1, 1, 9, 8, LAJOTA, parede(8, new int[] {4}), parede(7, new int[0], 2));
        varios(m, "ln_espelho", em(2.4, 1.4), em(7.8, 1.4));
        varios(m, "ln_cadeira_barbeiro", em(2.4, 2.7), em(7.8, 2.7));
        m.prop("ln_biombo", 2.4, 4.6);
        m.prop("fn_mesa_tabua", 2.8, 6.2);
        m.prop("fn_banco_comprido", 2.8, 7.4);
        m.prop("fn_banco_comprido", 7.8, 7.4);
        m.prop("fn_mesinha", 8.4, 5.4);
        entrada(m, 5.5);
        m.spot("cadeira", 3.8, 2.8);
        m.spot("jogo", 4.8, 6.2);
        m.spot("espera", 7.0, 6.2);
        return m;
    }
}
