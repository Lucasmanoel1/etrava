package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;

/**
 * F2-06: o Fundo de Fornal, dois bairros e um canal (96 x 59 m; D-211, antes 54 x 36): rua de paralelepípedo de 6 m entre fachadas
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
    private static final int W = 96, H = 59;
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
        abrir(m, 1, 24, 95, 26, LAJOTA);     // calçada norte, diante das fachadas
        abrir(m, 1, 26, 95, 32, TERRA);      // a rua principal: 6 m
        abrir(m, 1, 32, 95, 35, LAJOTA);     // calçada sul, junto ao parapeito
        abrir(m, 22, 14, 23, 24, LAJOTA);    // a rua que sobe à caldeiraria: calçada oeste, 7 m de largura
        abrir(m, 23, 14, 28, 24, TERRA);
        abrir(m, 28, 14, 29, 24, LAJOTA);
        abrir(m, 22, 12, 29, 14, LAJOTA);    // o pátio diante do portão
        abrir(m, 36, 12, 39, 24, TERRA);     // o beco, entre o bar e o cortiço do leste: 3 m, sem saída

        // D-211: o leste do bairro (um beco, o armazém, o pátio de carga)
        abrir(m, 64, 14, 66, 24, TERRA);
        abrir(m, 78, 12, 83, 24, TERRA);
        // D-211: o canal (pedra vira água ao gravar), as duas pontes e a margem de lá
        m.rect(0, 36, W, 43, PEDRA);
        abrir(m, 24, 35, 28, 44, TABUAS);    // a ponte de tábuas
        abrir(m, 62, 35, 66, 44, TABUAS);    // a ponte de ferro, a que a guarda fecha (m25_ponte)
        abrir(m, 1, 43, 95, 46, LAJOTA);     // o cais
        abrir(m, 17, 46, 80, 52, TERRA);     // o pátio: varais, carvão, carga
        abrir(m, 1, 52, 95, 57, TERRA);      // a rua de baixo

        // ---- fachadas, de oeste a leste, todas com a porta ao sul em y = 24 (pegadas da tabela do F2)
        m.prop("fn_cortico", 8.0, 21.0);        // 4..12 x 18..24, variante a
        m.prop("fn_casa_turno", 14.5, 21.0);    // 12..17 x 18..24: a casa da oficina
        m.prop("fn_casa_turno", 19.5, 21.0);    // 17..22 x 18..24
        m.prop("fn_caldeiraria", 25.5, 8.0);    // 19.5..31.5 x 4..12, no fundo da rua; chaminé de 18 m
        m.prop("fn_bar", 32.5, 21.0);           // 29..36 x 18..24, a esquina
        m.prop("fn_cortico", 43.0, 21.0);       // 39..47 x 18..24, variante b
        m.prop("fn_escada_meio", 50.0, 20.0);   // 48..52 x 16..24: sobe ao Meio (só cenário)

        m.prop("fn_casa_turno", 56.5, 21.0);    // 54..59
        m.prop("fn_casa_turno", 61.5, 21.0);    // 59..64
        m.prop("fn_oficinas", 72.0, 21.0);      // 66..78: o armazém da Companhia; o portão em x = 74,9
        m.prop("fn_cortico", 87.0, 21.0);       // 83..91
        m.prop("fn_casa_turno", 93.5, 21.0);    // 91..96
        // a margem de lá: as casas nas pontas, o pátio aberto no meio
        m.prop("fn_cortico", 6.0, 49.0);        // 2..10 x 46..52
        m.prop("fn_casa_turno", 13.5, 49.0);    // 11..16: a lavanderia
        m.prop("fn_oficinas", 87.0, 49.0);      // 81..93 x 46..52

        // ---- objetos de rua
        for (double[] p : new double[][] {{3.0, 25.4}, {17.0, 25.4}, {35.0, 25.4}, {48.0, 25.4}, {24.0, 13.4}})
            objeto(m, "fn_poste_gas", p[0], p[1], 1, 1);
        // canos rentes às paredes (1 x 4, na vertical do mapa), nas laterais da rua que sobe e no beco
        objeto(m, "fn_cano", 22.5, 16.0, 1, 4);
        objeto(m, "fn_cano", 28.5, 17.0, 1, 4);
        objeto(m, "fn_cano", 36.5, 15.0, 1, 4);
        objeto(m, "fn_banca", 10.0, 33.6, 2, 1);
        objeto(m, "fn_banca", 31.0, 33.6, 2, 1);
        objeto(m, "fn_banca", 46.0, 25.2, 2, 1);
        // F2-07: o lado sul fica baixo (parapeito sobre o Fundo que desce): fachada de 10 m ali cobriria
        // 15 m de rua na tela. Caixotes, bancas e postes no parapeito; a cidade densa é o lado norte.
        // F5-04: o lado sul fecha com mureta de ferro (fn_parapeito, 2 x 0,5 ao longo de x), contínua
        for (double x = 2; x < 95; x += 2) {
            m.prop("fn_parapeito", x, 57.5);
            if (x >= 24 && x <= 28 || x >= 62 && x <= 66) continue;   // as pontes
            m.prop("fn_parapeito", x, 35.5);
            m.prop("fn_parapeito", x, 43.25);
        }
        for (double y = 36; y <= 42; y += 2)
            for (double x : new double[] {24.25, 27.75, 62.25, 65.75}) m.prop("fn_guarda_ponte", x, y);
        m.keyed("fn_cordao", "ponte_do_canal", 64.0, 35.5);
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

        // ---- D-211: o leste da rua
        for (double[] p : new double[][] {{58.0, 25.4}, {70.0, 25.4}, {82.0, 25.4}, {92.0, 25.4}, {54.0, 34.6}, {76.0, 34.6},
                {88.0, 34.6}, {12.0, 45.0}, {32.0, 45.0}, {52.0, 45.0}, {72.0, 45.0}, {90.0, 45.0}, {10.5, 56.4}, {30.0, 56.4},
                {50.0, 56.4}, {70.0, 56.4}, {88.0, 56.4}})
            objeto(m, "fn_poste_gas", p[0], p[1], 1, 1);
        objeto(m, "fn_cano", 64.5, 17.0, 1, 4);
        objeto(m, "fn_banca", 57.0, 33.6, 2, 1);
        objeto(m, "fn_banca", 60.0, 33.6, 2, 1);
        objeto(m, "fn_carvao", 81.0, 13.5, 3, 2);         // o pátio de carga, ao lado do armazém
        objeto(m, "fn_sacaria", 79.5, 17.5, 2, 1);
        objeto(m, "fn_sacaria", 79.5, 19.0, 2, 1);
        objeto(m, "carroca", 86.0, 33.4, 3, 1);
        objeto(m, "carroca", 71.0, 33.4, 3, 1);
        for (double[] p : new double[][] {{68.0, 25.4}, {69.0, 25.4}, {77.0, 25.4}, {82.2, 21.0}, {82.2, 22.0}, {74.0, 33.8},
                {92.0, 33.8}, {93.0, 33.8}, {93.0, 32.8}, {66.4, 34.2}})
            objeto(m, "caixote", Math.floor(p[0]) + 0.5, Math.floor(p[1]) + 0.5, 1, 1);
        for (double[] p : new double[][] {{60.0, 25.4}, {65.4, 15.0}, {84.5, 25.4}, {90.5, 25.4}, {64.0, 45.4}}) m.prop("barril", p[0], p[1]);
        // ---- D-211: a margem de lá
        for (double[] p : new double[][] {{20.0, 47.3}, {20.0, 49.3}, {75.0, 47.3}, {75.0, 49.5}}) objeto(m, "fn_varal", p[0] + 0.5, p[1], 3, 0.6);
        objeto(m, "fn_tanque", 19.0, 51.5, 2, 1);
        objeto(m, "fn_tanque", 22.0, 51.5, 2, 1);
        objeto(m, "fn_tanque", 71.0, 47.5, 2, 1);
        for (double[] p : new double[][] {{33.5, 48.0}, {37.5, 48.0}, {41.5, 48.0}, {35.5, 51.0}}) objeto(m, "fn_carvao", p[0], p[1], 3, 2);
        for (double[] p : new double[][] {{46.0, 47.5}, {46.0, 49.5}, {49.0, 47.5}, {90.0, 44.5}}) objeto(m, "fn_sacaria", p[0], p[1], 2, 1);
        objeto(m, "carroca", 50.5, 50.5, 3, 1);
        objeto(m, "fn_banca", 57.0, 48.5, 2, 1);          // a sopa do cais
        objeto(m, "fn_banco_comprido", 57.0, 51.5, 2, 1);
        objeto(m, "fn_banco_comprido", 60.0, 50.5, 2, 1);
        objeto(m, "fn_banco_comprido", 71.0, 51.5, 2, 1);
        for (double[] p : new double[][] {{43.5, 51.5}, {44.5, 51.5}, {44.5, 50.5}, {54.5, 47.5}, {68.5, 47.5}, {78.5, 47.5},
                {84.5, 44.5}, {85.5, 44.5}, {3.5, 44.5}, {40.5, 56.5}, {63.5, 56.5}, {92.5, 56.5}})
            objeto(m, "caixote", p[0], p[1], 1, 1);
        for (double[] p : new double[][] {{17.5, 47.0}, {29.5, 47.5}, {53.4, 47.5}, {67.0, 51.4}, {20.0, 56.4}, {80.0, 56.4}, {2.0, 56.4}})
            m.prop("barril", p[0], p[1]);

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

        // D-211: portas novas
        m.spot("dormitorio_porta", 43.0, 24.7);
        m.spawn("dormitorio_porta", 43.0, 25.9);
        m.spot("armazem_porta", 74.9, 24.7);
        m.spawn("armazem_porta", 74.9, 25.9);
        m.spot("lavanderia_porta", 13.5, 52.7);
        m.spawn("lavanderia_porta", 13.5, 53.9);
        // de onde a multidão vem, onde para e o que faz (content/crowds.yaml)
        m.spot("casa_leste", 56.5, 24.7);
        m.spot("casa_leste_2", 61.5, 24.7);
        m.spot("cortico_leste", 87.0, 24.7);
        m.spot("cortico_sul", 6.0, 52.7);
        m.spot("oficina_sul", 89.9, 52.7);
        m.spot("rua_leste", 94.0, 29.0);
        m.spot("rua_sul", 94.0, 54.5);
        m.spot("ponte_tabuas", 26.0, 39.5);
        m.spot("ponte_ferro", 64.0, 39.5);
        m.spot("freguesia_1", 10.0, 32.5);
        m.spot("freguesia_2", 46.0, 26.4);
        m.spot("freguesia_3", 57.0, 32.5);
        m.spot("freguesia_4", 60.0, 32.5);
        m.spot("roda_1", 18.0, 30.3);
        m.spot("roda_2", 48.5, 29.0);
        m.spot("roda_3", 68.0, 28.5);
        m.spot("roda_4", 84.0, 30.0);
        m.spot("roda_cais", 45.0, 44.8);
        m.spot("roda_sul", 34.0, 54.5);
        m.spot("carga_1", 79.5, 20.3);
        m.spot("carga_2", 81.0, 15.3);
        m.spot("carvao_1", 33.5, 49.5);
        m.spot("carvao_2", 41.5, 49.7);
        m.spot("sacas", 47.5, 48.5);
        m.spot("varal_1", 20.5, 48.4);
        m.spot("varal_2", 75.5, 48.4);
        m.spot("tanque_1", 19.0, 52.6);
        m.spot("tanque_2", 22.0, 52.6);
        m.spot("tanque_3", 71.0, 48.6);
        m.spot("sopa", 57.0, 49.6);
        m.spot("sopa_fila", 55.0, 50.2);
        m.spot("banco_cais", 60.0, 51.4);
        m.spot("banco_cais_2", 71.0, 52.4);
        m.spot("mureta", 36.0, 34.5);

        // D-234: as duas pontas da Rua das Lanternas (só pontos; a colisão aprovada não muda)
        m.spot("beco_lanternas", 37.5, 22.8);
        m.spawn("beco_lanternas", 37.5, 24.6);
        m.spawn("rua_leste", 92.0, 29.0);

        // D-245: três portas que se abrem; "_fora" é onde o morador fica quando está à porta
        m.spawn("casa_leste", 56.5, 25.9);
        m.spawn("casa_leste_2", 61.5, 25.9);
        m.spawn("cortico_sul", 6.0, 53.9);
        m.spot("casa_leste_fora", 55.0, 25.4);
        m.spot("casa_leste_2_fora", 63.4, 25.4);
        m.spot("cortico_sul_fora", 8.2, 53.4);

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
                else if (v.equals("pedra")) ((ObjectNode) prop).put("value", "agua");
                else if (v.equals("lajota")) ((ObjectNode) prop).put("value", CALCADA);
            }
        json.writeValue(arquivo.toFile(), raiz);
    }
}
