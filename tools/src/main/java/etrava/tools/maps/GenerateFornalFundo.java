package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;

/**
 * F2-06: o Fundo de Fornal (112 x 84 m; D-255): quatro ruas de oeste a leste (das Caldeiras, do Cortiço, o cais e a de
 * Baixo) entre fachadas emendadas, travessas, o canal e o pátio das fábricas.
 * {@code gradlew :tools:generateFornalFundo} sobrescreve {@code content/areas/fornal_fundo.tmj}.
 *
 * <p>O {@link MapBuilder} só conhece os terrenos do MVP: desenha com {@code terra} (a rua) e {@code lajota}
 * (a calçada) e, ao gravar, renomeia no tileset para {@link #RUA} e {@link #CALCADA}.
 * As construções {@code fn_*} ainda não têm arte nem definição de prop (F2-02/03): viram marcadores; a
 * colisão sai da grade (tudo bloqueado, só a rua, as calçadas e o beco abertos). Convenção da vila: a
 * construção fica centrada em (cx, cy) e a porta na face sul (y maior); o ponto "_porta" a 0,7 m dela.
 */
public final class GenerateFornalFundo {
    private static final int W = 112, H = 84;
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

    /** Fileira de fachadas emendadas, da borda oeste {@code x0} para leste, todas com a porta em {@code frente}. */
    private static void fileira(MapBuilder m, double x0, double frente, String... ids) {
        double x = x0;
        for (String id : ids) {
            double w = largura(id), d = id.equals("fn_caldeiraria") || id.equals("fn_casa_assembleia") ? 8 : 6;
            m.prop(id, x + w / 2, frente - (id.equals("fn_escada_meio") ? 4 : d / 2));
            x += w;
        }
    }

    private static double largura(String id) {
        return switch (id) {
            case "fn_cortico", "fn_comodos_cal", "fn_comodos_vermelho", "fn_comodos_ocre" -> 8;
            case "fn_oficinas", "fn_caldeiraria", "fn_armazem_verde", "fn_armazem_vermelho" -> 12;
            case "fn_bar" -> 7;
            case "fn_casa_assembleia" -> 10;
            case "fn_escada_meio" -> 4;
            default -> 5;
        };
    }

    /** Guarda-corpo na vertical do mapa: fecha a ponta de uma rua que corre de oeste a leste. */
    private static void grade(MapBuilder m, double x, int y0, int y1) {
        for (double y = y0 + 1; y < y1; y += 2) m.prop("fn_guarda_ponte", x, y);
    }

    private static void muro(MapBuilder m, int x0, int x1, double y) {
        for (double x = x0 + 1; x + 1 <= x1; x += 2) m.prop("fn_parapeito", x, y);
    }

    private static void postes(MapBuilder m, double[][] pontos) {
        for (double[] p : pontos) objeto(m, "fn_poste_gas", p[0], p[1], 1, 1);
    }

    private static void porta(MapBuilder m, String nome, double x, double frente) {
        m.spot(nome + "_porta", x, frente + 0.7);
        m.spawn(nome + "_porta", x, frente + 1.9);
    }

    static MapBuilder fundo() {
        MapBuilder m = new MapBuilder(W, H, LAJOTA);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) m.block(x, y);

        // ---- ruas (D-255). Um prédio de 10 m esconde uns 15 m atrás dele: por isso as ruas paralelas ficam longe
        // e entre elas há quintais fechados.
        abrir(m, 1, 8, 111, 14, LAJOTA);      // Rua das Caldeiras (ao norte)
        abrir(m, 1, 10, 111, 13, TERRA);
        abrir(m, 22, 14, 29, 32, TERRA);      // a ladeira da caldeiraria
        abrir(m, 44, 18, 47, 32, TERRA);      // o beco das Lanternas
        abrir(m, 79, 14, 86, 32, TERRA);      // a travessa da carga
        abrir(m, 1, 32, 111, 34, LAJOTA);     // Rua do Cortiço
        abrir(m, 1, 34, 111, 40, TERRA);
        abrir(m, 1, 40, 111, 42, LAJOTA);
        m.rect(0, 42, W, 49, PEDRA);          // o canal
        abrir(m, 30, 41, 34, 50, TABUAS);     // a ponte de tábuas
        abrir(m, 64, 41, 68, 50, TABUAS);     // a ponte de ferro, a que a guarda fecha (m25_ponte)
        abrir(m, 1, 49, 111, 53, LAJOTA);     // o cais
        abrir(m, 10, 53, 16, 71, TERRA);      // travessa da lavanderia
        abrir(m, 36, 53, 72, 71, TERRA);      // o pátio das fábricas
        abrir(m, 82, 53, 88, 71, TERRA);      // travessa das oficinas
        abrir(m, 1, 71, 111, 73, LAJOTA);     // Rua de Baixo
        abrir(m, 1, 73, 111, 78, TERRA);

        // ---- fachadas emendadas (D-256: cores e alturas misturadas; porta que abre fica no meio da fachada)
        fileira(m, 1, 8, "ln_casa_porao", "fn_casa_cal", "ln_casa_varal", "fn_casa_alta",
                "fn_caldeiraria", "ln_casa_andaime", "fn_casa_ocre", "fn_comodos_vermelho", "ln_barbeiro", "fn_casa_verde",
                "ln_casa_janela_tapada", "fn_armazem_verde", "fn_casa_zinco", "ln_casa_porao", "fn_comodos_cal", "fn_casa_ocre");
        fileira(m, 2, 32, "fn_casa_ocre", "fn_casa_alta", "fn_casa_verde", "fn_casa_cal");     // 2..22
        fileira(m, 29, 32, "fn_bar", "fn_cortico");                                            // 29..44: o cortiço do jogador
        fileira(m, 47, 32, "fn_casa_zinco", "fn_comodos_vermelho", "fn_escada_meio", "fn_casa_cal", "fn_casa_verde",
                "ln_casa_andaime");                                                            // 47..79
        fileira(m, 86, 32, "fn_oficinas", "fn_comodos_ocre", "fn_casa_alta");                  // 86..111
        fileira(m, 2, 71, "fn_comodos_ocre");
        fileira(m, 16, 71, "fn_casa_cal", "ln_casa_porao", "ln_casa_varal", "fn_casa_zinco");   // 16..36
        fileira(m, 72, 71, "ln_casa_andaime", "fn_casa_alta");                                  // 72..82
        fileira(m, 88, 71, "fn_armazem_vermelho", "fn_casa_ocre", "ln_casa_janela_tapada");     // 88..110

        // ---- nada acaba no vazio: grade nas pontas, muro no fundo do bairro e nos quintais
        for (double x : new double[] {0.75, 111.25}) {
            grade(m, x, 8, 14);
            grade(m, x, 32, 42);
            grade(m, x, 49, 53);
            grade(m, x, 71, 78);
        }
        for (double x = 2; x < 111; x += 2) {
            m.prop("fn_parapeito", x, 78.5);
            if (!(x >= 30 && x <= 34 || x >= 64 && x <= 68)) {
                m.prop("fn_parapeito", x, 41.75);
                m.prop("fn_parapeito", x, 49.25);
            }
        }
        for (double y = 43; y <= 47; y += 2)
            for (double x : new double[] {30.25, 33.75, 64.25, 67.75}) m.prop("fn_guarda_ponte", x, y);
        m.keyed("fn_cordao", "ponte_do_canal", 66.0, 41.5);
        muro(m, 1, 22, 14.25);
        muro(m, 29, 79, 14.25);
        muro(m, 86, 111, 14.25);
        muro(m, 44, 48, 17.75);               // o beco acaba num muro
        muro(m, 16, 30, 53.25);
        muro(m, 72, 82, 53.25);
        muro(m, 88, 111, 53.25);

        // ---- quintais atrás das casas (só se veem de longe)
        for (double[] p : new double[][] {{4, 17}, {16, 18}, {34, 17}, {52, 17}, {70, 18}, {92, 17}, {104, 18}, {20, 56}, {94, 56}})
            m.prop("fn_varal", p[0], p[1]);
        for (double[] p : new double[][] {{9, 17}, {38, 17}, {60, 18}, {75, 17}, {99, 17}, {26, 56}, {76, 56}, {103, 56}})
            m.prop("fn_carvao", p[0], p[1]);
        for (double[] p : new double[][] {{13, 17}, {57, 17}, {96, 18}, {30, 57}, {108, 56}}) m.prop("caixote", p[0], p[1]);

        // ---- luz
        postes(m, new double[][] {{3.5, 13.5}, {17.5, 13.5}, {35.5, 13.5}, {50.5, 13.5}, {66.5, 13.5}, {90.5, 13.5}, {106.5, 13.5},
                {3.5, 41.0}, {19.5, 41.0}, {37.5, 41.0}, {52.5, 41.0}, {76.5, 41.0}, {88.5, 41.0}, {104.5, 41.0},
                {12.5, 49.8}, {28.5, 49.8}, {44.5, 49.8}, {60.5, 49.8}, {76.5, 49.8}, {94.5, 49.8}, {108.5, 49.8},
                {8.5, 77.5}, {30.5, 77.5}, {50.5, 77.5}, {70.5, 77.5}, {90.5, 77.5}, {106.5, 77.5}, {37.5, 54.5}, {71.5, 70.5}});

        // ---- coisas de rua
        objeto(m, "fn_banca", 14.0, 40.5, 2, 1);
        objeto(m, "fn_banca", 37.0, 40.5, 2, 1);
        objeto(m, "fn_banca", 55.0, 40.5, 2, 1);
        objeto(m, "fn_banca", 58.0, 40.5, 2, 1);
        objeto(m, "carroca", 74.0, 40.0, 3, 1);
        objeto(m, "carroca", 97.0, 40.0, 3, 1);
        objeto(m, "fn_carvao", 84.0, 15.5, 3, 2);
        objeto(m, "fn_sacaria", 80.5, 22.5, 2, 1);
        objeto(m, "fn_sacaria", 80.5, 24.0, 2, 1);
        objeto(m, "fn_cano", 22.5, 20.0, 1, 4);
        objeto(m, "fn_cano", 28.5, 24.0, 1, 4);
        objeto(m, "fn_cano", 44.5, 24.0, 1, 4);
        for (double[] p : new double[][] {{39.5, 55.5}, {43.5, 55.5}, {47.5, 55.5}, {41.5, 58.5}}) objeto(m, "fn_carvao", p[0], p[1], 3, 2);
        for (double[] p : new double[][] {{52.0, 55.5}, {52.0, 57.5}, {55.0, 55.5}, {100.0, 50.5}}) objeto(m, "fn_sacaria", p[0], p[1], 2, 1);
        for (double[] p : new double[][] {{62.5, 56.0}, {62.5, 58.0}, {68.5, 56.0}, {68.5, 58.0}}) objeto(m, "fn_varal", p[0], p[1], 3, 0.6);
        objeto(m, "fn_tanque", 61.0, 61.5, 2, 1);
        objeto(m, "fn_tanque", 64.0, 61.5, 2, 1);
        objeto(m, "fn_tanque", 69.0, 61.5, 2, 1);
        objeto(m, "carroca", 57.5, 65.0, 3, 1);
        objeto(m, "fn_banca", 49.0, 63.0, 2, 1);           // a sopa do pátio
        objeto(m, "fn_banco_comprido", 45.0, 66.5, 2, 1);
        objeto(m, "fn_banco_comprido", 49.0, 66.5, 2, 1);
        objeto(m, "fn_banco_comprido", 55.0, 68.0, 2, 1);
        for (double[] p : new double[][] {{3.5, 39.5}, {18.5, 34.0}, {48.5, 40.5}, {69.5, 34.0}, {91.5, 40.5}, {92.5, 40.5},
                {6.5, 52.5}, {23.5, 52.5}, {56.5, 52.5}, {57.5, 52.5}, {87.5, 52.5}, {36.5, 62.5}, {71.5, 53.5},
                {40.5, 76.5}, {63.5, 76.5}, {99.5, 76.5}})
            objeto(m, "caixote", p[0], p[1], 1, 1);
        for (double[] p : new double[][] {{21.0, 34.0}, {50.0, 34.0}, {101.0, 34.0}, {10.5, 60.0}, {53.4, 62.5}, {70.5, 66.0},
                {20.0, 76.5}, {80.0, 76.5}, {2.0, 76.5}, {86.0, 26.0}})
            m.prop("barril", p[0], p[1]);

        // ---- pontos
        m.spawn("chegada", 4.5, 36.5);
        m.spawn("jogador", 4.5, 36.5);
        m.spot("chegada", 4.5, 36.5);
        porta(m, "oficina", 14.5, 32);
        porta(m, "cortico", 40.0, 32);               // o cortiço do jogador, no meio do quarteirão
        porta(m, "bar", 32.5, 32);
        m.spot("caldeiraria_porta", 27.0, 9.0);      // o portão no alto da ladeira
        m.spawn("caldeiraria_porta", 27.0, 9.9);
        m.spot("caldeiraria", 27.0, 9.0);
        m.spot("escada", 62.0, 32.7);
        m.spawn("escada", 62.0, 33.9);
        m.spot("cortico_escada", 43.0, 33.3);        // Gerst sentado
        m.spot("lom_porta", 37.5, 33.3);             // a senhoria
        m.spot("ronda_1", 8.0, 37.0);
        m.spot("ronda_2", 30.0, 37.5);
        m.spot("ronda_3", 70.0, 37.0);
        m.spot("ambulante", 34.0, 39.4);
        m.spot("rua", 25.5, 36.5);
        m.spot("gente_1", 36.0, 33.2);
        m.spot("gente_2", 20.0, 35.5);
        m.spot("gente_3", 33.5, 36.0);
        m.spot("gente_4", 50.0, 33.2);
        porta(m, "dormitorio", 56.0, 32);
        porta(m, "armazem", 94.9, 32);
        porta(m, "lavanderia", 18.5, 71);
        m.spot("casa_leste", 66.5, 32.7);
        m.spot("casa_leste_2", 71.5, 32.7);
        m.spot("cortico_leste", 102.0, 32.7);
        m.spot("cortico_sul", 6.0, 71.7);
        m.spot("oficina_sul", 90.9, 71.7);
        m.spot("rua_leste", 110.0, 36.0);
        m.spot("rua_sul", 110.0, 75.5);
        m.spot("ponte_tabuas", 32.0, 45.5);
        m.spot("ponte_ferro", 66.0, 45.5);
        m.spot("freguesia_1", 14.0, 39.3);
        m.spot("freguesia_2", 55.0, 39.3);
        m.spot("freguesia_3", 58.0, 39.3);
        m.spot("freguesia_4", 37.0, 39.3);
        m.spot("roda_1", 17.0, 37.5);
        m.spot("roda_2", 52.0, 36.0);
        m.spot("roda_3", 75.0, 36.0);
        m.spot("roda_4", 100.0, 37.0);
        m.spot("roda_cais", 48.0, 51.0);
        m.spot("roda_sul", 30.0, 75.5);
        m.spot("carga_1", 80.5, 26.0);
        m.spot("carga_2", 84.0, 17.3);
        m.spot("carvao_1", 39.5, 57.3);
        m.spot("carvao_2", 45.5, 58.5);
        m.spot("sacas", 53.5, 56.5);
        m.spot("varal_1", 62.5, 59.6);
        m.spot("varal_2", 68.5, 59.6);
        m.spot("tanque_1", 61.0, 62.6);
        m.spot("tanque_2", 64.0, 62.6);
        m.spot("tanque_3", 69.0, 62.6);
        m.spot("sopa", 49.0, 64.1);
        m.spot("sopa_fila", 47.0, 64.6);
        m.spot("banco_cais", 49.0, 67.4);
        m.spot("banco_cais_2", 55.0, 69.6);
        m.spot("mureta", 46.0, 40.5);
        m.spot("beco_lanternas", 45.8, 19.5);
        m.spawn("beco_lanternas", 45.8, 21.3);
        m.spawn("rua_leste", 108.0, 37.0);

        // D-245: três portas que se abrem; "_fora" é onde o morador fica quando está à porta
        m.spawn("casa_leste", 66.5, 33.9);
        m.spawn("casa_leste_2", 71.5, 33.9);
        m.spawn("cortico_sul", 6.0, 72.9);
        m.spot("casa_leste_fora", 65.0, 33.4);
        m.spot("casa_leste_2_fora", 73.4, 33.4);
        m.spot("cortico_sul_fora", 8.2, 72.4);

        // D-257: gente à porta (figurantes), quintais cheios e soleiras
        m.spot("vizinha_1", 9.0, 33.1);
        m.spot("vizinha_2", 89.5, 33.1);
        m.spot("vizinha_3", 21.0, 72.1);
        m.spot("vizinha_4", 97.0, 72.1);
        Enchimento.quintal(m, 1, 15, 21, 30, 1);
        Enchimento.quintal(m, 30, 15, 43, 25, 2);
        Enchimento.quintal(m, 48, 15, 78, 25, 3);
        Enchimento.quintal(m, 87, 15, 111, 25, 4);
        Enchimento.quintal(m, 17, 54, 35, 64, 5);
        Enchimento.quintal(m, 73, 54, 81, 64, 6);
        Enchimento.quintal(m, 89, 54, 111, 64, 7);
        Enchimento.soleiras(m, 1, 111, 8, 11);
        Enchimento.soleiras(m, 2, 22, 32, 12);
        Enchimento.soleiras(m, 29, 79, 32, 13);
        Enchimento.soleiras(m, 86, 111, 32, 14);
        Enchimento.soleiras(m, 2, 10, 71, 15);
        Enchimento.soleiras(m, 16, 36, 71, 16);
        Enchimento.soleiras(m, 72, 110, 71, 17);
        for (double[] p : new double[][] {{6.5, 77.4}, {44.5, 77.4}, {57.5, 77.4}, {86.5, 77.4}, {96.5, 37.0}, {105.5, 40.5},
                {3.5, 52.5}, {76.5, 52.5}})
            Enchimento.monte(m, p[0], p[1]);

        conferirAlcance(m);
        return m;
    }

    /** Todo ponto marcado tem de estar em tile aberto e ser alcançável a pé da chegada. */
    private static void conferirAlcance(MapBuilder m) {
        boolean[] visto = new boolean[W * H];
        ArrayDeque<Integer> fila = new ArrayDeque<>();
        int ini = 36 * W + 4;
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
