package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;

/**
 * F5-05: o Meio de Fornal (84 x 40 m; D-211, antes 56 x 40): a praça de laje com o mercado, a rua das oficinas, a casa da assembleia,
 * a escada que desce ao Fundo (sul) e, ao norte, o parapeito contínuo com o Alto ao fundo, fora do andável.
 * {@code gradlew :tools:generateFornalMeio} sobrescreve {@code content/areas/fornal_meio.tmj}.
 * Convenção do Fundo: construção centrada em (cx, cy), porta na face sul (y maior); ponto "_porta" a 0,7 m.
 */
public final class GenerateFornalMeio {
    private static final int W = 84, H = 40;
    /**
     * Terrenos finais: "paralelepipedo" (rua) e "laje_caldris" (calçada), do F2-04. Enquanto não têm arte,
     * o validador os rejeita: provisório com terrenos que já existem (pedra e lajota). Troque ao juntar o F2-04.
     */
    private static final String RUA = "paralelepipedo", CALCADA = "laje_caldris";

    public static void main(String[] args) throws IOException {
        Path saida = Path.of(args.length > 0 ? args[0] : "content/areas/fornal_meio.tmj");
        MapBuilder m = meio();
        m.write(saida);
        renomearTerrenos(saida);
    }

    /** Abre [x0,x1) x [y0,y1) com o terreno t. */
    private static void abrir(MapBuilder m, int x0, int y0, int x1, int y1, int t) {
        m.rect(x0, y0, x1, y1, t);
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) m.unblock(x, y);
    }

    /** Fecha a pegada de um objeto de rua (o marcador ainda não tem definição de prop com colisão). */
    private static void fechar(MapBuilder m, double cx, double cy, double w, double d) {
        for (int y = (int) Math.floor(cy - d / 2); y < Math.ceil(cy + d / 2); y++)
            for (int x = (int) Math.floor(cx - w / 2); x < Math.ceil(cx + w / 2); x++) m.block(x, y);
    }

    private static void objeto(MapBuilder m, String id, double cx, double cy, double w, double d) {
        m.prop(id, cx, cy);
        fechar(m, cx, cy, w, d);
    }

    static MapBuilder meio() {
        MapBuilder m = new MapBuilder(W, H, LAJOTA);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) m.block(x, y);

        // ---- o chão: a praça de laje; a rua das oficinas em paralelepípedo
        abrir(m, 1, 11, 83, 39, LAJOTA);
        abrir(m, 1, 20, 43, 23, TERRA);
        abrir(m, 53, 20, 83, 23, TERRA);      // D-211: a rua das casas do traçado
        abrir(m, 66, 23, 69, 38, TERRA);
        m.rect(0, 0, W, 10, MapBuilder.NONE); // além do parapeito, o vão: sem chão, o Alto fica do outro lado (F5-10)
        abrir(m, 38, 8, 41, 11, LAJOTA);      // o beco do norte, sem saída: a grade da subida ao Alto

        // ---- construções (pegadas do cartão de arte); as oficinas e a casa da assembleia fecham a pegada
        m.prop("fn_oficinas", 8.0, 16.0);          // 2..14 x 13..19, porta ao sul em y = 19
        m.prop("fn_oficinas", 22.0, 16.0);         // 16..28 x 13..19
        m.prop("fn_casa_assembleia", 48.0, 22.0);  // 43..53 x 18..26
        // O mercado vinha com blocks: true na pegada inteira; serve (a praça é larga), fica assim.
        m.prop("fn_mercado", 34.0, 29.0);          // 29..39 x 26..32
        m.prop("fn_escada_fundo", 8.0, 35.5);      // 6..10 x 34..37: desce ao Fundo
        m.prop("fn_casa_turno", 58.5, 16.0);       // D-211: 56..61 x 13..19, as casas marcadas pelo traçado
        m.prop("fn_casa_turno", 63.5, 16.0);       // 61..66
        m.prop("fn_cortico", 74.0, 16.0);          // 70..78
        m.prop("fn_alto_fundo", 62.0, 2.0);
        m.prop("fn_alto_fundo", 28.0, 2.0);        // sem pegada: fora do andável, atrás de tudo
        for (int x = 2; x <= 82; x += 2) {         // o parapeito contínuo (peças de 2 m), com o vão do beco
            if (x == 38 || x == 40) continue;
            m.prop("fn_parapeito", x, 10.25);
        }
        for (java.awt.Rectangle r : new java.awt.Rectangle[] {
                new java.awt.Rectangle(6, 34, 4, 3), new java.awt.Rectangle(2, 13, 12, 6),
                new java.awt.Rectangle(16, 13, 12, 6), new java.awt.Rectangle(43, 18, 10, 8),
                new java.awt.Rectangle(29, 26, 10, 6), new java.awt.Rectangle(56, 13, 10, 6),
                new java.awt.Rectangle(70, 13, 8, 6)})
            for (int y = r.y; y < r.y + r.height; y++) for (int x = r.x; x < r.x + r.width; x++) m.block(x, y);
        // (a pegada fica fechada pela grade inicial; abrir() só reabriu o chão em volta)

        // ---- objetos de rua
        for (double[] p : new double[][] {{4.0, 12.2}, {20.0, 12.2}, {36.0, 12.2}, {52.0, 12.2}, {30.0, 21.5},
                {41.0, 24.6}, {16.0, 24.6}, {12.0, 33.0}, {52.0, 30.0}, {26.0, 36.5}})
            objeto(m, "fn_poste_gas", p[0], p[1], 1, 1);
        objeto(m, "fn_cano", 29.5, 15.0, 1, 4);
        objeto(m, "fn_banca", 40.5, 21.5, 2, 1);      // a mesa do fiscal
        objeto(m, "fn_banca", 31.0, 33.5, 2, 1);
        objeto(m, "fn_banca", 34.0, 33.5, 2, 1);
        objeto(m, "fn_banca", 37.0, 33.5, 2, 1);
        for (double[] p : new double[][] {{3.0, 12.5}, {14.5, 12.5}, {26.0, 12.5}, {45.0, 12.5}, {54.0, 36.0},
                {20.0, 37.0}, {44.0, 37.0}})
            m.prop("caixote", p[0], p[1]);
        m.prop("barril", 15.0, 20.2);
        // F5-10: a praça tinha muito chão vazio. Bancas de fora do telheiro, mercadoria empilhada, a borda sul
        // em mureta (o Meio é um degrau acima do Fundo), barris junto da assembleia.
        objeto(m, "fn_banca", 18.0, 30.5, 2, 1);
        objeto(m, "fn_banca", 21.5, 30.5, 2, 1);
        objeto(m, "fn_banca", 25.0, 30.5, 2, 1);
        for (double[] p : new double[][] {{18.0, 32.0}, {24.0, 33.5}, {25.0, 34.2}, {40.5, 30.5}, {41.2, 31.4},
                {13.5, 25.5}, {50.0, 33.5}})
            objeto(m, "caixote", p[0], p[1], 1, 1);
        for (double[] p : new double[][] {{42.0, 27.0}, {42.8, 27.6}, {54.0, 24.0}, {47.0, 36.0}, {28.0, 24.5}})
            objeto(m, "barril", p[0], p[1], 1, 1);
        objeto(m, "fn_cano", 54.0, 19.5, 1, 4);
        for (int x = 12; x <= 82; x += 2) objeto(m, "fn_parapeito", x, 38.75, 2, 0.5);

        // ---- D-211: a quadra do leste (casas, o galpão do carvão, um largo com bancos) e a praça menos vazia
        for (double[] p : new double[][] {{67.5, 19.5}, {80.0, 19.5}, {58.0, 24.6}, {74.0, 24.6}, {64.0, 36.5}, {78.0, 36.5}, {68.5, 12.2}, {80.0, 12.2}})
            objeto(m, "fn_poste_gas", Math.floor(p[0]) + 0.5, Math.floor(p[1]) + 0.5, 1, 1);
        for (double[] p : new double[][] {{73.5, 29.0}, {77.5, 29.0}, {75.5, 32.0}}) objeto(m, "fn_carvao", p[0], p[1], 3, 2);
        for (double[] p : new double[][] {{80.0, 30.5}, {80.0, 32.5}, {15.0, 28.5}, {27.0, 28.5}, {47.0, 32.5}}) objeto(m, "fn_sacaria", p[0], p[1], 2, 1);
        objeto(m, "carroca", 71.5, 34.5, 3, 1);
        objeto(m, "carroca", 45.5, 35.5, 3, 1);
        objeto(m, "carroca", 13.5, 23.5, 3, 1);
        for (double[] p : new double[][] {{57.0, 29.5}, {61.0, 29.5}, {57.0, 33.5}, {61.0, 33.5}, {4.0, 27.5}, {4.0, 30.5}, {48.0, 30.5}})
            objeto(m, "fn_banco_comprido", p[0], p[1], 2, 1);
        objeto(m, "fn_banca", 60.0, 25.5, 2, 1);
        objeto(m, "fn_banca", 63.0, 25.5, 2, 1);
        objeto(m, "fn_banca", 18.0, 34.5, 2, 1);
        objeto(m, "fn_banca", 21.0, 34.5, 2, 1);
        objeto(m, "fn_varal", 80.5, 15.5, 3, 0.6);
        objeto(m, "fn_varal", 80.5, 17.5, 3, 0.6);
        objeto(m, "fn_lousa", 44.0, 27.3, 2, 0.5);        // os avisos da assembleia
        for (double[] p : new double[][] {{57.5, 12.5}, {65.5, 12.5}, {72.5, 12.5}, {55.5, 36.5}, {56.5, 36.5}, {81.5, 26.5}, {70.5, 26.5},
                {81.5, 36.5}, {31.5, 24.5}, {32.5, 24.5}, {32.5, 12.5}, {2.5, 34.5}})
            objeto(m, "caixote", p[0], p[1], 1, 1);
        for (double[] p : new double[][] {{69.4, 19.5}, {54.5, 19.5}, {66.5, 26.4}, {74.5, 36.5}, {39.5, 36.5}, {3.5, 23.6}}) m.prop("barril", p[0], p[1]);

        // ---- pontos
        m.spawn("escada_fundo", 8.0, 33.0);
        m.spot("escada_fundo", 8.0, 33.0);
        m.spot("assembleia_porta", 48.0, 26.7);
        m.spawn("assembleia_porta", 48.0, 28.0);   // quem sai da assembleia aparece na praça
        m.spot("mercado", 34.0, 32.6);
        m.spot("banca_1", 31.0, 34.8);
        m.spot("banca_2", 34.0, 34.8);
        m.spot("banca_3", 37.0, 34.8);
        m.spot("oficina_trenk", 22.0, 19.7);
        m.spot("adal_mesa", 40.5, 22.7);
        m.spot("alto_subida", 39.5, 8.8);
        m.spot("rua", 25.0, 21.5);
        m.spot("gente_1", 6.0, 21.5);
        m.spot("gente_2", 20.0, 25.0);
        m.spot("gente_3", 45.0, 28.5);
        m.spot("gente_4", 24.0, 36.0);

        // D-211
        m.spot("tornearia_porta", 24.9, 19.7);
        m.spawn("tornearia_porta", 24.9, 21.0);
        m.spot("oficina_oeste", 10.9, 19.7);
        m.spot("casa_tracado_1", 58.5, 19.7);
        m.spot("casa_tracado_2", 63.5, 19.7);
        m.spot("cortico_meio", 74.0, 19.7);
        m.spot("rua_leste", 82.0, 21.5);
        m.spot("freguesia_1", 19.3, 31.7);
        m.spot("freguesia_2", 21.5, 31.7);
        m.spot("freguesia_3", 25.0, 31.7);
        m.spot("freguesia_4", 60.0, 26.7);
        m.spot("freguesia_5", 63.0, 26.7);
        m.spot("roda_1", 17.0, 26.5);
        m.spot("roda_2", 36.0, 24.3);
        m.spot("roda_3", 59.0, 31.5);
        m.spot("roda_4", 51.0, 36.0);
        m.spot("avisos", 44.0, 28.4);
        m.spot("banco_1", 4.0, 28.6);
        m.spot("banco_2", 57.0, 30.6);
        m.spot("banco_3", 61.0, 34.6);
        m.spot("carvao_1", 73.5, 30.6);
        m.spot("carvao_2", 77.5, 30.6);
        m.spot("sacas", 80.0, 31.5);
        m.spot("varal", 80.5, 16.5);
        m.spot("parapeito", 24.0, 11.4);
        m.spot("vista", 24.0, 12.4);

        // D-245: as duas casas do traçado são a de Hask e a de Trenk, parede com parede
        m.spawn("casa_tracado_1", 58.5, 20.9);
        m.spawn("casa_tracado_2", 63.5, 20.9);
        m.spot("casa_tracado_1_fora", 60.3, 20.4);

        conferirAlcance(m);
        return m;
    }

    /** Todo ponto marcado tem de estar em tile aberto e ser alcançável a pé de escada_fundo. */
    private static void conferirAlcance(MapBuilder m) {
        boolean[] visto = new boolean[W * H];
        ArrayDeque<Integer> fila = new ArrayDeque<>();
        int ini = 33 * W + 8;
        fila.add(ini);
        visto[ini] = true;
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
        if (ruim.length() > 0) throw new IllegalStateException("pontos que não se alcança a pé da chegada:" + ruim);
    }

    private static void renomearTerrenos(Path arquivo) throws IOException {
        ObjectMapper json = new ObjectMapper();
        JsonNode raiz = json.readTree(arquivo.toFile());
        for (JsonNode tile : raiz.get("tilesets").get(0).get("tiles"))
            for (JsonNode prop : tile.get("properties")) {
                String v = prop.get("value").asText();
                if (v.equals("terra")) ((ObjectNode) prop).put("value", RUA);
                else if (v.equals("lajota")) ((ObjectNode) prop).put("value", CALCADA);
            }
        json.writeValue(arquivo.toFile(), raiz);
    }
}
