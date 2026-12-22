package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * F5-06: os interiores de Fornal (quarto do cortiço, caldeiraria, casa da assembleia e bar; do D-211, o dormitório, a lavanderia,
 * o armazém e a tornearia),
 * com os props {@code fn_*} do kit de interior de Caldris (F5-01). A porta fica na parede norte, como
 * nos outros interiores. Os props são posicionados pelo centro da pegada.
 * {@code gradlew generateFornalInteriores} sobrescreve os arquivos.
 */
public final class GenerateFornalInteriores {
    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        quarto().write(dir.resolve("fornal_quarto.tmj"));
        caldeiraria().write(dir.resolve("fornal_caldeiraria.tmj"));
        assembleia().write(dir.resolve("fornal_assembleia.tmj"));
        bar().write(dir.resolve("fornal_bar.tmj"));
        dormitorio().write(dir.resolve("fornal_dormitorio.tmj"));
        lavanderia().write(dir.resolve("fornal_lavanderia.tmj"));
        armazem().write(dir.resolve("fornal_armazem.tmj"));
        tornearia().write(dir.resolve("fornal_tornearia.tmj"));
    }

    private static String[] parede(int n, int porta, int... janelas) {
        String[] p = new String[n];
        Arrays.fill(p, "lisa");
        for (int j : janelas) p[j] = "janela";
        if (porta >= 0) p[porta] = "porta";
        return p;
    }

    private static void varios(MapBuilder m, String id, double[]... onde) {
        for (double[] p : onde) m.prop(id, p[0], p[1]);
    }

    /** O quarto alugado: 7 x 5 m. Cama, armário, fogão, mesinha com lampião, mesa e banco, baú e a caixa de aluguel. */
    static MapBuilder quarto() {
        MapBuilder m = new MapBuilder(10, 8, NONE);
        m.room(1, 1, 8, 6, TABUAS, parede(7, 2, 5), parede(5, -1, 1));
        m.prop("fn_cama_ferro", 1.5, 2.0);
        m.prop("fn_mesinha", 1.5, 3.5);
        m.prop("fn_caixa_aluguel", 4.5, 1.5);
        m.prop("fn_armario", 5.5, 1.5);
        m.prop("fn_fogao", 6.5, 1.5);
        m.prop("fn_mesa_tabua", 6.0, 3.5);
        m.prop("fn_banco_comprido", 6.0, 4.5);
        m.prop("fn_bau", 1.5, 5.5);
        m.prop("barril", 7.5, 1.6);
        m.spot("porta", 3.5, 1.5);
        m.spot("cama", 2.6, 2.0);
        m.spot("bau", 2.6, 5.5);
        m.spot("caixa_aluguel", 4.5, 2.5);
        m.spawn("porta", 3.5, 2.9);
        m.spawn("jogador", 3.5, 3.5);
        return m;
    }

    /** A caldeiraria: 24 x 16 m. Caldeiras e carvão ao fundo, a prensa no meio, tornos a oeste, o posto do supervisor a leste. */
    static MapBuilder caldeiraria() {
        MapBuilder m = new MapBuilder(26, 18, NONE);
        m.room(1, 1, 25, 17, LAJOTA, parede(24, 11, 7, 16), parede(16, -1, 4, 11));
        varios(m, "fn_caldeira_int", new double[] {4, 3}, new double[] {21, 3}, new double[] {17.5, 3});
        m.prop("fn_prensa", 14.5, 8.0);
        m.prop("fn_prensa", 14.5, 13.0);
        varios(m, "fn_banco_comprido", new double[] {4, 15.5}, new double[] {8, 15.5}, new double[] {20, 13.2});
        m.prop("fn_mesa_tabua", 20.0, 12.0);
        m.prop("fn_carvao", 8.0, 2.5);
        m.prop("fn_relogio_ponto", 10.5, 1.4);
        m.prop("fn_lousa", 14.5, 1.4);
        varios(m, "fn_estante", new double[] {23.5, 1.5}, new double[] {23.5, 7.0});
        varios(m, "fn_torno", new double[] {2.5, 8.5}, new double[] {2.5, 12.0}, new double[] {6.0, 12.0});
        varios(m, "fn_bancada_ferro", new double[] {23.5, 10.0}, new double[] {10.5, 12.0});
        varios(m, "caixote", new double[] {17.5, 9.5}, new double[] {17.5, 10.5}, new double[] {12.0, 15.8}, new double[] {23.8, 15.5}, new double[] {22.8, 15.8});
        varios(m, "barril", new double[] {1.8, 5.2}, new double[] {13.0, 15.8}, new double[] {24.0, 13.8});
        m.spot("porta", 12.5, 1.5);
        m.spot("turno_1", 4.0, 7.0);
        m.spot("turno_2", 7.0, 7.0);
        m.spot("turno_3", 4.0, 10.0);
        m.spot("turno_4", 7.0, 10.0);
        m.spot("prensa", 14.5, 9.8);
        m.spot("supervisor", 19.5, 7.0);
        m.spot("caldeira_1", 4.0, 4.6);
        m.spot("caldeira_2", 17.5, 4.6);
        m.spot("caldeira_3", 21.0, 4.6);
        m.spot("carvao", 8.0, 4.2);
        m.spot("prensa_2", 14.5, 14.8);
        m.spot("prensa_3", 12.4, 8.0);
        m.spot("torno_1", 2.5, 13.2);
        m.spot("torno_2", 6.0, 13.2);
        m.spot("bancada", 23.5, 11.2);
        m.spot("lousa", 14.5, 2.4);
        m.spot("ponto", 10.5, 2.3);
        m.spot("descanso", 8.0, 14.6);
        m.spawn("porta", 12.5, 2.9);
        m.spawn("jogador", 12.5, 5.0);
        return m;
    }

    /** A casa da assembleia: 16 x 12 m, a tribuna ao fundo, os bancos em fileiras, os editais e a lousa das queixas. */
    static MapBuilder assembleia() {
        MapBuilder m = new MapBuilder(18, 14, NONE);
        m.room(1, 1, 17, 13, TABUAS, parede(16, 3, 8, 11), parede(12, -1, 3, 8));
        m.prop("fn_tribuna", 13.5, 2.0);
        varios(m, "fn_cartaz", new double[] {6.5, 1.5}, new double[] {8.5, 1.5});
        for (double y : new double[] {6.5, 9.5})
            for (double x : new double[] {4.0, 7.0, 10.0, 13.0}) m.prop("fn_banco_comprido", x, y);
        m.prop("fn_estante", 2.2, 1.5);
        m.prop("fn_lousa", 10.4, 1.4);
        m.prop("fn_fogao", 1.5, 6.5);
        m.prop("fn_armario", 1.5, 9.5);
        m.prop("fn_mesa_tabua", 15.6, 7.0);
        m.prop("fn_mesinha", 1.5, 12.4);
        varios(m, "caixote", new double[] {16.3, 12.3}, new double[] {15.3, 12.4});
        m.prop("barril", 16.4, 11.2);
        m.spot("porta", 4.5, 1.5);
        m.spot("tribuna", 13.5, 3.8);
        m.spot("fala_1", 11.0, 3.0);
        m.spot("fala_2", 16.0, 3.0);
        m.spot("fala_3", 11.0, 4.6);
        m.spot("fala_4", 16.0, 4.6);
        m.spot("plateia_1", 4.0, 8.0);
        m.spot("plateia_2", 7.0, 8.0);
        m.spot("plateia_3", 10.0, 8.0);
        m.spot("plateia_4", 4.0, 11.2);
        m.spot("plateia_5", 7.0, 11.2);
        m.spot("plateia_6", 10.0, 11.2);
        m.spot("mesa", 15.6, 8.0);
        m.spot("editais", 7.5, 2.8);
        m.spawn("porta", 4.5, 2.9);
        m.spawn("jogador", 8.5, 4.6);
        return m;
    }

    /** O bar: 14 x 11 m. O balcão e as prateleiras ao fundo, o fogão, cinco mesas com banco. */
    static MapBuilder bar() {
        MapBuilder m = new MapBuilder(16, 13, NONE);
        m.room(1, 1, 15, 12, TABUAS, parede(14, 8, 3, 12), parede(11, -1, 4));
        m.prop("fn_balcao_bar", 4.5, 2.5);
        m.prop("fn_fogao", 1.5, 1.5);
        varios(m, "fn_estante", new double[] {7.5, 1.4}, new double[] {12.0, 1.4});
        varios(m, "barril", new double[] {1.6, 3.4}, new double[] {1.6, 4.4}, new double[] {14.2, 1.7}, new double[] {14.3, 2.7});
        varios(m, "fn_mesa_tabua", new double[] {4, 7}, new double[] {9, 6}, new double[] {9, 9}, new double[] {13, 5}, new double[] {4, 10.2});
        varios(m, "fn_banco_comprido", new double[] {4, 8}, new double[] {9, 7}, new double[] {9, 10}, new double[] {13, 6}, new double[] {4, 11.2});
        m.prop("fn_sacaria", 13.5, 11.4);
        m.prop("fn_mesinha", 14.4, 8.6);
        m.spot("porta", 9.5, 1.5);
        m.spot("balcao", 4.5, 3.8);
        m.spot("mesa_1", 4.0, 9.2);
        m.spot("mesa_2", 11.2, 6.0);
        m.spot("mesa_3", 11.2, 9.0);
        m.spot("banco_1", 3.4, 8.8);
        m.spot("banco_2", 9.0, 7.8);
        m.spot("banco_3", 9.0, 10.8);
        m.spot("banco_4", 13.0, 6.8);
        m.spot("carteado", 12.6, 9.4);
        m.spot("pe_do_balcao", 7.0, 3.6);
        m.spawn("porta", 9.5, 2.9);
        m.spawn("jogador", 9.5, 4.2);
        return m;
    }

    /** D-211: o dormitório do cortiço do leste, 14 x 9 m: beliches por turno, roupa secando, uma mesa e um fogão para todos. */
    static MapBuilder dormitorio() {
        MapBuilder m = new MapBuilder(16, 11, NONE);
        m.room(1, 1, 15, 10, TABUAS, parede(14, 6, 2, 10), parede(9, -1, 5));
        for (double x : new double[] {1.5, 3.5, 5.5, 9.5, 11.5, 13.5}) m.prop("fn_beliche", x, 2.0);
        varios(m, "fn_beliche", new double[] {1.5, 6}, new double[] {1.5, 9});
        varios(m, "fn_bau", new double[] {2.5, 1.5}, new double[] {4.5, 1.5}, new double[] {10.5, 1.5}, new double[] {12.5, 1.5});
        m.prop("fn_armario", 14.5, 1.5);
        m.prop("fn_fogao", 14.5, 5.5);
        m.prop("fn_mesa_tabua", 10.0, 6.5);
        varios(m, "fn_banco_comprido", new double[] {10, 7.5}, new double[] {10, 5.4});
        m.prop("fn_varal", 5.5, 8.5);
        m.prop("fn_mesinha", 14.5, 9.5);
        m.prop("barril", 14.4, 7.0);
        m.spot("porta", 7.5, 1.5);
        m.spot("mesa", 10.0, 8.4);
        m.spot("fogao", 13.4, 5.5);
        m.spot("varal", 5.5, 7.4);
        m.spot("catre", 2.7, 6.0);
        m.spot("centro", 6.5, 5.4);
        m.spawn("porta", 7.5, 2.9);
        m.spawn("jogador", 7.5, 4.0);
        return m;
    }

    /** D-211: a lavanderia da margem de lá, 12 x 9 m: tanques em fila, o fogão da água quente e os varais. */
    static MapBuilder lavanderia() {
        MapBuilder m = new MapBuilder(14, 11, NONE);
        m.room(1, 1, 13, 10, LAJOTA, parede(12, 5, 2, 9), parede(9, -1, 4));
        varios(m, "fn_tanque", new double[] {2.5, 4}, new double[] {5.5, 4}, new double[] {2.5, 6.5}, new double[] {5.5, 6.5});
        varios(m, "fn_fogao", new double[] {1.5, 1.5}, new double[] {2.5, 1.5});
        varios(m, "fn_varal", new double[] {10.5, 4.5}, new double[] {10.5, 6.5}, new double[] {10.5, 8.5});
        m.prop("fn_estante", 9.0, 1.4);
        m.prop("fn_armario", 11.5, 1.5);
        m.prop("fn_mesa_tabua", 5.0, 9.3);
        varios(m, "barril", new double[] {3.6, 1.6}, new double[] {4.5, 1.6}, new double[] {12.4, 1.6});
        varios(m, "caixote", new double[] {1.5, 9.4});
        m.spot("porta", 6.5, 1.5);
        m.spot("tanque_1", 2.5, 5.1);
        m.spot("tanque_2", 5.5, 5.1);
        m.spot("tanque_3", 2.5, 7.6);
        m.spot("tanque_4", 5.5, 7.6);
        m.spot("varal", 10.5, 5.5);
        m.spot("varal_2", 10.5, 7.5);
        m.spot("mesa", 5.0, 8.4);
        m.spawn("porta", 6.5, 2.9);
        m.spawn("jogador", 7.6, 3.6);
        return m;
    }

    /** D-211: o armazém da Companhia, 18 x 12 m: estantes de peça, caixotes com selo, sacaria e a mesa do conferente. */
    static MapBuilder armazem() {
        MapBuilder m = new MapBuilder(20, 14, NONE);
        m.room(1, 1, 19, 13, LAJOTA, parede(18, 13, 4, 9), parede(12, -1, 5));
        for (double x : new double[] {2.2, 4.4, 6.6, 8.8, 11.0}) m.prop("fn_estante", x, 1.4);
        for (double x : new double[] {3.0, 5.2, 8.6, 10.8}) m.prop("fn_estante", x, 5.0);
        for (double x : new double[] {3.0, 5.2}) m.prop("fn_estante", x, 8.0);
        varios(m, "fn_sacaria", new double[] {9.0, 8.5}, new double[] {9.0, 10.0}, new double[] {11.5, 10.0});
        m.prop("fn_carvao", 17.2, 11.8);
        varios(m, "caixote", new double[] {1.6, 11.5}, new double[] {2.6, 11.5}, new double[] {1.6, 12.4}, new double[] {4.6, 12.3},
                new double[] {5.6, 12.3}, new double[] {5.6, 11.3}, new double[] {17.5, 1.7}, new double[] {18.4, 1.7}, new double[] {18.4, 2.7});
        varios(m, "barril", new double[] {18.4, 5.0}, new double[] {18.4, 6.0}, new double[] {13.5, 12.4});
        m.prop("fn_mesa_tabua", 15.0, 7.0);
        varios(m, "fn_mesinha", new double[] {16.6, 7.0}, new double[] {7.3, 11.0}, new double[] {12.6, 3.4});
        m.prop("fn_relogio_ponto", 16.2, 1.3);
        m.prop("fn_lousa", 13.0, 7.5);
        m.spot("porta", 14.5, 1.5);
        m.spot("conferente", 15.0, 6.0);
        m.spot("estante_1", 4.4, 2.5);
        m.spot("estante_2", 8.8, 2.5);
        m.spot("estante_3", 5.2, 6.1);
        m.spot("caixotes", 3.8, 11.0);
        m.spot("sacas", 10.3, 11.4);
        m.spawn("porta", 14.5, 2.9);
        m.spawn("jogador", 14.5, 4.2);
        return m;
    }

    /** D-211: a tornearia de Rosa Trenk, 13 x 9 m: quatro tornos, a bancada, a estante de ferro bom. */
    static MapBuilder tornearia() {
        MapBuilder m = new MapBuilder(15, 11, NONE);
        m.room(1, 1, 14, 10, LAJOTA, parede(13, 6, 3, 10), parede(9, -1, 4));
        varios(m, "fn_torno", new double[] {3.5, 4}, new double[] {3.5, 7}, new double[] {10, 4}, new double[] {10, 7});
        varios(m, "fn_bancada_ferro", new double[] {2.5, 1.6}, new double[] {5.0, 1.6});
        varios(m, "fn_estante", new double[] {9.5, 1.4}, new double[] {12.0, 1.4});
        varios(m, "fn_mesinha", new double[] {6.8, 6.5}, new double[] {13.3, 2.6});
        m.prop("fn_mesa_tabua", 6.5, 9.4);
        m.prop("fn_cartaz", 13.4, 3.5);
        varios(m, "caixote", new double[] {13.3, 8.4}, new double[] {13.3, 9.4}, new double[] {12.3, 9.4});
        varios(m, "barril", new double[] {1.6, 9.4}, new double[] {13.4, 6.0});
        m.spot("porta", 7.5, 1.5);
        m.spot("torno_1", 3.5, 5.2);
        m.spot("torno_2", 3.5, 8.2);
        m.spot("torno_3", 10.0, 5.2);
        m.spot("torno_4", 10.0, 8.2);
        m.spot("bancada", 5.0, 2.7);
        m.spawn("porta", 7.5, 2.9);
        m.spawn("jogador", 7.0, 4.0);
        return m;
    }
}
