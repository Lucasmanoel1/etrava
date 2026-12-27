package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;

/**
 * F5-05: o Meio de Fornal (96 x 70 m; D-255): a Rua do Traçado, o largo da assembleia e do mercado e a Rua das Oficinas,
 * entre fachadas emendadas, com travessas e um pátio. A escada desce ao Fundo (sul); além do muro norte, o Alto.
 * {@code gradlew :tools:generateFornalMeio} sobrescreve {@code content/areas/fornal_meio.tmj}.
 * Convenção do Fundo: construção centrada em (cx, cy), porta na face sul (y maior); ponto "_porta" a 0,7 m.
 */
public final class GenerateFornalMeio {
    private static final int W = 96, H = 70;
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

    /** Fileira de fachadas emendadas, da borda oeste {@code x0} para leste, todas com a porta em {@code frente}. */
    private static void fileira(MapBuilder m, double x0, double frente, String... ids) {
        double x = x0;
        for (String id : ids) {
            double w = switch (id) {
                case "fn_cortico", "fn_comodos_cal", "fn_comodos_vermelho", "fn_comodos_ocre" -> 8;
                case "fn_oficinas", "fn_armazem_verde", "fn_armazem_vermelho" -> 12;
                case "fn_casa_assembleia" -> 10;
                default -> 5;
            };
            m.prop(id, x + w / 2, frente - (id.equals("fn_casa_assembleia") ? 4 : 3));
            x += w;
        }
    }

    private static void grade(MapBuilder m, double x, int y0, int y1) {
        for (double y = y0 + 1; y < y1; y += 2) m.prop("fn_guarda_ponte", x, y);
    }

    private static void muro(MapBuilder m, int x0, int x1, double y) {
        for (double x = x0 + 1; x + 1 <= x1; x += 2) m.prop("fn_parapeito", x, y);
    }

    private static void porta(MapBuilder m, String nome, double x, double frente) {
        m.spot(nome, x, frente + 0.7);
        m.spawn(nome, x, frente + 1.9);
    }

    static MapBuilder meio() {
        MapBuilder m = new MapBuilder(W, H, LAJOTA);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) m.block(x, y);

        // ---- ruas (D-255)
        abrir(m, 1, 8, 95, 15, LAJOTA);       // Rua do Traçado (ao norte)
        abrir(m, 1, 10, 95, 13, TERRA);
        abrir(m, 47, 3, 52, 8, LAJOTA);       // o beco que dá na grade do Alto
        abrir(m, 14, 15, 21, 31, TERRA);      // travessa oeste
        abrir(m, 72, 15, 79, 31, TERRA);      // travessa leste
        abrir(m, 1, 31, 95, 45, LAJOTA);      // o largo da assembleia e do mercado
        abrir(m, 1, 34, 95, 37, TERRA);
        abrir(m, 14, 45, 21, 59, TERRA);      // travessas para as oficinas
        abrir(m, 43, 45, 57, 59, LAJOTA);     // o pátio
        abrir(m, 72, 45, 79, 59, TERRA);
        abrir(m, 1, 59, 95, 66, LAJOTA);      // Rua das Oficinas
        abrir(m, 1, 61, 95, 64, TERRA);
        m.rect(0, 0, W, 2, MapBuilder.NONE);  // além do muro do norte, o Alto (F5-10)

        // ---- fachadas emendadas (D-256)
        fileira(m, 1, 8, "fn_casa_alta", "ln_casa_varal", "fn_comodos_cal", "ln_casa_porao", "fn_casa_ocre",
                "ln_casa_andaime", "fn_comodos_ocre", "fn_casa_cal");                            // 1..47
        fileira(m, 52, 8, "fn_casa_verde", "fn_comodos_vermelho", "ln_casa_janela_tapada", "fn_casa_ocre", "fn_armazem_vermelho",
                "ln_casa_porao", "ln_barbeiro");                                                 // 52..97
        fileira(m, 2, 31, "fn_oficinas");                                                        // 2..14
        fileira(m, 21, 31, "fn_casa_cal", "fn_casa_verde", "fn_comodos_ocre", "ln_casa_varal",
                "fn_casa_assembleia", "ln_casa_porao", "fn_casa_alta", "fn_comodos_cal");        // 21..72
        fileira(m, 79, 31, "fn_oficinas", "fn_casa_ocre");                                       // 79..96
        fileira(m, 2, 59, "fn_armazem_verde");
        fileira(m, 21, 59, "fn_casa_zinco", "fn_armazem_vermelho", "ln_casa_andaime");           // 21..43
        fileira(m, 57, 59, "ln_casa_varal", "fn_casa_cal", "ln_casa_janela_tapada");             // 57..72
        fileira(m, 79, 59, "fn_comodos_vermelho", "fn_comodos_cal");                             // 79..95

        // ---- o que fecha
        for (double x : new double[] {0.75, 95.25}) {
            grade(m, x, 8, 15);
            grade(m, x, 31, 45);
            grade(m, x, 59, 66);
        }
        muro(m, 47, 53, 2.75);
        muro(m, 1, 14, 15.25);
        muro(m, 21, 72, 15.25);
        muro(m, 79, 95, 15.25);
        muro(m, 1, 14, 45.25);
        muro(m, 21, 43, 45.25);
        muro(m, 57, 72, 45.25);
        muro(m, 79, 95, 45.25);
        muro(m, 1, 95, 66.75);                // a mureta: o Meio é um degrau acima do Fundo
        m.prop("fn_alto_fundo", 62.0, 2.0);
        m.prop("fn_alto_fundo", 28.0, 2.0);
        m.prop("fn_mercado", 33.0, 38.0);
        m.prop("fn_escada_fundo", 8.0, 68.0);

        // ---- quintais
        for (double[] p : new double[][] {{5, 19}, {28, 19}, {62, 19}, {90, 19}, {8, 49}, {30, 49}, {64, 49}, {90, 49}})
            m.prop("fn_varal", p[0], p[1]);
        for (double[] p : new double[][] {{10, 19}, {36, 20}, {68, 19}, {84, 19}, {37, 49}, {85, 49}}) m.prop("fn_carvao", p[0], p[1]);

        // ---- luz
        for (double[] p : new double[][] {{3.5, 14.5}, {23.5, 14.5}, {43.5, 14.5}, {58.5, 14.5}, {76.5, 14.5}, {92.5, 14.5},
                {12.5, 32.5}, {29.5, 32.5}, {61.5, 32.5}, {86.5, 32.5}, {16.5, 44.0}, {44.5, 44.0}, {62.5, 44.0}, {86.5, 44.0},
                {3.5, 65.5}, {25.5, 65.5}, {49.5, 65.5}, {70.5, 65.5}, {92.5, 65.5}})
            objeto(m, "fn_poste_gas", p[0], p[1], 1, 1);

        // ---- coisas de rua
        objeto(m, "fn_banca", 40.5, 36.0, 2, 1);      // a mesa do fiscal
        objeto(m, "fn_banca", 30.0, 43.0, 2, 1);
        objeto(m, "fn_banca", 33.0, 43.0, 2, 1);
        objeto(m, "fn_banca", 36.0, 43.0, 2, 1);
        objeto(m, "fn_banca", 18.0, 41.5, 2, 1);
        objeto(m, "fn_banca", 21.5, 41.5, 2, 1);
        objeto(m, "fn_banca", 25.0, 41.5, 2, 1);
        objeto(m, "fn_banca", 64.0, 38.5, 2, 1);
        objeto(m, "fn_banca", 68.0, 38.5, 2, 1);
        objeto(m, "fn_lousa", 44.0, 33.0, 2, 0.5);    // os avisos da assembleia
        for (double[] p : new double[][] {{57.0, 40.5}, {61.0, 40.5}, {57.0, 43.5}, {61.0, 43.5}, {4.0, 39.5}, {4.0, 42.5}, {50.0, 43.0}})
            objeto(m, "fn_banco_comprido", p[0], p[1], 2, 1);
        for (double[] p : new double[][] {{46.0, 52.0}, {50.0, 52.0}, {48.0, 55.0}}) objeto(m, "fn_carvao", p[0], p[1], 3, 2);
        for (double[] p : new double[][] {{54.5, 52.0}, {54.5, 54.0}, {88.0, 40.0}}) objeto(m, "fn_sacaria", p[0], p[1], 2, 1);
        objeto(m, "carroca", 72.0, 42.5, 3, 1);
        objeto(m, "carroca", 10.0, 36.0, 3, 1);
        objeto(m, "carroca", 34.0, 63.0, 3, 1);
        for (double[] p : new double[][] {{3.0, 9.0}, {26.5, 9.0}, {54.5, 9.0}, {93.5, 9.0}, {40.5, 32.5}, {55.5, 32.5}, {70.5, 32.5},
                {13.5, 44.5}, {42.5, 44.5}, {47.5, 46.5}, {78.5, 46.5}, {18.5, 58.5}, {40.5, 65.5}, {66.5, 65.5}, {82.5, 65.5}})
            objeto(m, "caixote", p[0], p[1], 1, 1);
        for (double[] p : new double[][] {{15.0, 25.0}, {77.5, 22.0}, {41.5, 39.0}, {54.0, 33.0}, {89.0, 44.0}, {20.0, 52.0}, {58.0, 60.0}})
            m.prop("barril", p[0], p[1]);

        // ---- pontos
        m.spawn("escada_fundo", 8.0, 64.5);
        m.spawn("jogador", 8.0, 64.5);
        m.spot("escada_fundo", 8.0, 64.5);
        porta(m, "assembleia_porta", 49.0, 31);
        porta(m, "tornearia_porta", 87.9, 31);
        m.spot("mercado", 33.0, 41.7);
        m.spot("banca_1", 30.0, 44.3);
        m.spot("banca_2", 33.0, 44.3);
        m.spot("banca_3", 36.0, 44.3);
        m.spot("oficina_trenk", 83.9, 31.7);
        m.spot("adal_mesa", 40.5, 37.2);
        m.spot("alto_subida", 49.5, 3.8);
        m.spot("rua", 25.0, 35.5);
        m.spot("gente_1", 6.0, 35.5);
        m.spot("gente_2", 20.0, 39.0);
        m.spot("gente_3", 52.0, 39.0);
        m.spot("gente_4", 30.0, 62.0);
        m.spot("oficina_oeste", 10.9, 31.7);
        m.spot("casa_tracado_1", 23.5, 31.7);
        m.spot("casa_tracado_2", 28.5, 31.7);
        m.spot("cortico_meio", 35.0, 31.7);
        m.spot("rua_leste", 94.0, 35.5);
        m.spot("freguesia_1", 18.0, 42.7);
        m.spot("freguesia_2", 21.5, 42.7);
        m.spot("freguesia_3", 25.0, 42.7);
        m.spot("freguesia_4", 64.0, 39.7);
        m.spot("freguesia_5", 68.0, 39.7);
        m.spot("roda_1", 17.0, 33.0);
        m.spot("roda_2", 48.0, 40.0);
        m.spot("roda_3", 59.0, 42.0);
        m.spot("roda_4", 51.0, 62.0);
        m.spot("avisos", 44.0, 34.1);
        m.spot("banco_1", 4.0, 40.6);
        m.spot("banco_2", 57.0, 41.6);
        m.spot("banco_3", 61.0, 44.6);
        m.spot("carvao_1", 46.0, 53.6);
        m.spot("carvao_2", 50.0, 53.6);
        m.spot("sacas", 54.5, 55.4);
        m.spot("varal", 92.0, 40.0);
        m.spot("parapeito", 24.0, 65.5);
        m.spot("vista", 24.0, 64.3);
        m.spawn("casa_tracado_1", 23.5, 32.9);
        m.spawn("casa_tracado_2", 28.5, 32.9);
        m.spot("casa_tracado_1_fora", 25.3, 32.4);

        // D-257: gente à porta (figurantes), quintais cheios e soleiras
        m.spot("vizinha_1", 63.0, 32.0);
        m.spot("vizinha_2", 60.5, 60.0);
        m.spot("vizinha_3", 90.0, 60.0);
        Enchimento.quintal(m, 1, 16, 13, 25, 21);
        Enchimento.quintal(m, 22, 16, 71, 24, 22);
        Enchimento.quintal(m, 80, 16, 95, 25, 23);
        Enchimento.quintal(m, 1, 46, 13, 53, 24);
        Enchimento.quintal(m, 22, 46, 42, 53, 25);
        Enchimento.quintal(m, 58, 46, 71, 53, 26);
        Enchimento.quintal(m, 80, 46, 95, 53, 27);
        Enchimento.soleiras(m, 1, 47, 8, 31);
        Enchimento.soleiras(m, 52, 95, 8, 32);
        Enchimento.soleiras(m, 2, 14, 31, 33);
        Enchimento.soleiras(m, 21, 72, 31, 34);
        Enchimento.soleiras(m, 79, 95, 31, 35);
        Enchimento.soleiras(m, 2, 14, 59, 36);
        Enchimento.soleiras(m, 21, 43, 59, 37);
        Enchimento.soleiras(m, 57, 72, 59, 38);
        Enchimento.soleiras(m, 79, 95, 59, 39);
        for (double[] p : new double[][] {{13.5, 65.4}, {56.5, 65.4}, {77.5, 65.4}, {8.5, 14.4}, {66.5, 14.4}, {88.5, 14.4},
                {44.5, 57.5}, {74.5, 44.4}})
            Enchimento.monte(m, p[0], p[1]);

        conferirAlcance(m);
        return m;
    }

    /** Todo ponto marcado tem de estar em tile aberto e ser alcançável a pé de escada_fundo. */
    private static void conferirAlcance(MapBuilder m) {
        boolean[] visto = new boolean[W * H];
        ArrayDeque<Integer> fila = new ArrayDeque<>();
        int ini = 64 * W + 8;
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
