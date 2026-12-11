package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;

/**
 * F2-06: o Fundo de Fornal, um quarteirão apertado (54 x 36 m): rua de paralelepípedo de 6 m entre fachadas
 * contínuas, calçada de laje junto às portas, um beco, a rua que sobe ao norte até a caldeiraria.
 * {@code gradlew :tools:generateFornalFundo} sobrescreve {@code content/areas/fornal_fundo.tmj}.
 *
 * <p>O {@link MapBuilder} só conhece os terrenos do MVP: desenha com {@code terra} (a rua) e {@code lajota}
 * (a calçada) e, ao gravar, renomeia no tileset para {@link #RUA} e {@link #CALCADA}.
 * As construções {@code fn_*} ainda não têm arte nem definição de prop (F2-02/03): viram marcadores; a
 * colisão sai da grade (tudo bloqueado, só a rua, as calçadas e o beco abertos). Convenção da vila: a
 * construção fica centrada em (cx, cy) e a porta na face sul (y maior); o ponto "_porta" a 0,7 m dela.
 */
public final class GenerateFornalFundo {
    private static final int W = 54, H = 36;
    /**
     * Terrenos finais: "paralelepipedo" (rua) e "laje_caldris" (calçada), do F2-04. Enquanto não têm arte,
     * o validador os rejeita: provisório com terrenos que já existem (pedra e lajota). Troque ao juntar o F2-04.
     */
    private static final String RUA = "paralelepipedo", CALCADA = "laje_caldris";

    public static void main(String[] args) throws IOException {
        Path saida = Path.of(args.length > 0 ? args[0] : "content/areas/fornal_fundo.tmj");
        MapBuilder m = fundo();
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

    static MapBuilder fundo() {
        MapBuilder m = new MapBuilder(W, H, LAJOTA);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) m.block(x, y);

        // ---- o chão: a rua (paralelepípedo) com calçada de laje junto às portas
        abrir(m, 1, 24, 53, 26, LAJOTA);     // calçada norte, diante das fachadas
        abrir(m, 1, 26, 53, 32, TERRA);      // a rua principal: 6 m
        abrir(m, 1, 32, 53, 35, LAJOTA);     // calçada sul, junto ao parapeito
        abrir(m, 22, 14, 23, 24, LAJOTA);    // a rua que sobe à caldeiraria: calçada oeste, 7 m de largura
        abrir(m, 23, 14, 28, 24, TERRA);
        abrir(m, 28, 14, 29, 24, LAJOTA);
        abrir(m, 22, 12, 29, 14, LAJOTA);    // o pátio diante do portão
        abrir(m, 36, 12, 39, 24, TERRA);     // o beco, entre o bar e o cortiço do leste: 3 m, sem saída

        // ---- fachadas, de oeste a leste, todas com a porta ao sul em y = 24 (pegadas da tabela do F2)
        m.prop("fn_cortico", 8.0, 21.0);        // 4..12 x 18..24, variante a
        m.prop("fn_casa_turno", 14.5, 21.0);    // 12..17 x 18..24: a casa da oficina
        m.prop("fn_casa_turno", 19.5, 21.0);    // 17..22 x 18..24
        m.prop("fn_caldeiraria", 25.5, 8.0);    // 19.5..31.5 x 4..12, no fundo da rua; chaminé de 18 m
        m.prop("fn_bar", 32.5, 21.0);           // 29..36 x 18..24, a esquina
        m.prop("fn_cortico", 43.0, 21.0);       // 39..47 x 18..24, variante b
        m.prop("fn_escada_meio", 50.0, 20.0);   // 48..52 x 16..24: sobe ao Meio (só cenário)

        // ---- objetos de rua
        for (double[] p : new double[][] {{3.0, 25.4}, {17.0, 25.4}, {35.0, 25.4}, {48.0, 25.4}, {24.0, 13.4}})
            objeto(m, "fn_poste_gas", p[0], p[1], 1, 1);
        // canos rentes às paredes (1 x 4, na vertical do mapa), nas laterais da rua que sobe e no beco
        objeto(m, "fn_cano", 22.5, 16.0, 1, 4);
        objeto(m, "fn_cano", 28.5, 17.0, 1, 4);
        objeto(m, "fn_cano", 36.5, 15.0, 1, 4);
        objeto(m, "fn_banca", 10.0, 33.6, 2, 1);
        objeto(m, "fn_banca", 31.0, 33.6, 2, 1);
        objeto(m, "fn_banca", 44.0, 25.2, 2, 1);
        // F2-07: o lado sul fica baixo (parapeito sobre o Fundo que desce): fachada de 10 m ali cobriria
        // 15 m de rua na tela. Caixotes, bancas e postes no parapeito; a cidade densa é o lado norte.
        // F5-04: o lado sul fecha com mureta de ferro (fn_parapeito, 2 x 0,5 ao longo de x), contínua
        for (double x = 2; x < 53; x += 2) m.prop("fn_parapeito", x, 35.5);
        for (double x : new double[] {4, 14, 22, 38, 47}) m.prop("caixote", x, 34.4);
        // F5-04: a rua mais cheia: caixotes, barris e canos onde estava vazia
        for (double[] p : new double[][] {{2.5, 26.6}, {12.0, 26.5}, {20.0, 26.6}, {29.5, 26.6}, {40.5, 26.6}, {51.5, 26.6}})
            m.prop("caixote", p[0], p[1]);
        for (double[] p : new double[][] {{16.2, 26.4}, {37.5, 26.5}, {49.5, 31.5}}) m.prop("barril", p[0], p[1]);
        objeto(m, "fn_cano", 12.5, 20.0, 1, 4);
        objeto(m, "fn_cano", 38.5, 20.0, 1, 4);
        objeto(m, "fn_banca", 20.0, 25.2, 2, 1);
        for (double x : new double[] {6, 18, 42}) objeto(m, "fn_poste_gas", x, 34.6, 1, 1);
        m.prop("barril", 37.5, 13.2);

        // ---- pontos
        m.spawn("chegada", 4.5, 29.0);
        m.spot("chegada", 4.5, 29.0);
        m.spot("oficina_porta", 14.5, 24.7);         // a casa de turno do meio: a oficina de máquinas
        m.spawn("oficina_porta", 14.5, 25.9);
        m.spot("cortico_porta", 8.0, 24.7);          // F5-04: -> fornal_quarto
        m.spawn("cortico_porta", 8.0, 25.9);
        m.spot("bar_porta", 32.5, 24.7);
        m.spawn("bar_porta", 32.5, 25.9);
        m.spot("caldeiraria_porta", 25.5, 13.0);     // F5-04: -> fornal_caldeiraria
        m.spawn("caldeiraria_porta", 25.5, 13.9);
        m.spot("caldeiraria", 25.5, 13.0);
        m.spot("escada", 50.0, 24.7);                // F5-04: -> fornal_meio (e o Meio volta aqui)
        m.spawn("escada", 50.0, 25.9);
        m.spot("cortico_escada", 10.5, 25.3);        // Gerst sentado
        m.spot("lom_porta", 6.5, 25.3);              // a senhoria
        m.spot("ronda_1", 6.0, 29.0);
        m.spot("ronda_2", 25.5, 29.5);
        m.spot("ronda_3", 46.0, 29.0);
        m.spot("ambulante", 31.0, 32.4);
        m.spot("rua", 25.5, 28.5);
        m.spot("gente_1", 8.0, 25.2);
        m.spot("gente_2", 21.0, 27.5);
        m.spot("gente_3", 33.5, 28.0);
        m.spot("gente_4", 42.0, 25.2);

        conferirAlcance(m);
        return m;
    }

    /** Todo ponto marcado tem de estar em tile aberto e ser alcançável a pé da chegada. */
    private static void conferirAlcance(MapBuilder m) {
        boolean[] visto = new boolean[W * H];
        ArrayDeque<Integer> fila = new ArrayDeque<>();
        int ini = 29 * W + 4;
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
