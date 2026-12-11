package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * F5-06: os quatro interiores de Fornal (quarto do cortiço, caldeiraria, casa da assembleia e bar),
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
    }

    private static String[] parede(int n, int porta, int... janelas) {
        String[] p = new String[n];
        Arrays.fill(p, "lisa");
        for (int j : janelas) p[j] = "janela";
        if (porta >= 0) p[porta] = "porta";
        return p;
    }

    /** O quarto alugado: 5 x 4 m, cama, baú, a caixa de aluguel na parede norte e uma janela. */
    static MapBuilder quarto() {
        MapBuilder m = new MapBuilder(8, 7, NONE);
        m.room(1, 1, 6, 5, TABUAS, parede(5, 2, 4), parede(4, -1, 1));
        m.prop("fn_cama_ferro", 1.5, 2.0);
        m.prop("fn_caixa_aluguel", 4.5, 1.5);
        m.prop("fn_bau", 5.5, 4.5);
        m.spot("porta", 3.5, 1.5);
        m.spot("cama", 2.6, 2.0);
        m.spot("bau", 4.9, 3.8);
        m.spot("caixa_aluguel", 4.5, 2.5);
        m.spawn("porta", 3.5, 2.9);
        m.spawn("jogador", 3.5, 3.5);
        return m;
    }

    /** A caldeiraria: 24 x 16 m, duas caldeiras ao fundo, a prensa no meio, bancos e o posto do supervisor. */
    static MapBuilder caldeiraria() {
        MapBuilder m = new MapBuilder(26, 18, NONE);
        m.room(1, 1, 25, 17, LAJOTA, parede(24, 11, 7, 16), parede(16, -1, 4, 11));
        m.prop("fn_caldeira_int", 4.0, 3.0);
        m.prop("fn_caldeira_int", 21.0, 3.0);
        m.prop("fn_prensa", 14.5, 8.0);
        m.prop("fn_banco_comprido", 4.0, 14.5);
        m.prop("fn_banco_comprido", 8.0, 14.5);
        m.prop("fn_mesa_tabua", 20.0, 12.0);
        m.prop("fn_banco_comprido", 20.0, 13.2);
        m.spot("porta", 12.5, 1.5);
        m.spot("turno_1", 4.0, 7.0);
        m.spot("turno_2", 7.0, 7.0);
        m.spot("turno_3", 4.0, 10.0);
        m.spot("turno_4", 7.0, 10.0);
        m.spot("prensa", 14.5, 9.8);
        m.spot("supervisor", 19.5, 7.0);
        m.spawn("porta", 12.5, 2.9);
        m.spawn("jogador", 12.5, 5.0);
        return m;
    }

    /** A casa da assembleia: 16 x 12 m, a tribuna ao fundo, os bancos em fileiras e os editais na parede. */
    static MapBuilder assembleia() {
        MapBuilder m = new MapBuilder(18, 14, NONE);
        m.room(1, 1, 17, 13, TABUAS, parede(16, 3, 8, 11), parede(12, -1, 3, 8));
        m.prop("fn_tribuna", 13.5, 2.0);
        m.prop("fn_cartaz", 6.5, 1.5);
        m.prop("fn_cartaz", 8.5, 1.5);
        for (double y : new double[] {6.5, 9.5})
            for (double x : new double[] {4.0, 7.0, 10.0, 13.0}) m.prop("fn_banco_comprido", x, y);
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
        m.spawn("porta", 4.5, 2.9);
        m.spawn("jogador", 8.5, 4.6);
        return m;
    }

    /** O bar: 12 x 10 m, o balcão ao fundo e três mesas com banco. */
    static MapBuilder bar() {
        MapBuilder m = new MapBuilder(14, 12, NONE);
        m.room(1, 1, 13, 11, TABUAS, parede(12, 8, 2, 11), parede(10, -1, 4));
        m.prop("fn_balcao_bar", 4.5, 2.5);
        m.prop("fn_mesa_tabua", 4.0, 7.0);
        m.prop("fn_banco_comprido", 4.0, 8.0);
        m.prop("fn_mesa_tabua", 9.0, 6.0);
        m.prop("fn_banco_comprido", 9.0, 7.0);
        m.prop("fn_mesa_tabua", 9.0, 9.0);
        m.prop("fn_banco_comprido", 9.0, 10.0);
        m.spot("porta", 9.5, 1.5);
        m.spot("balcao", 4.5, 3.8);
        m.spot("mesa_1", 4.0, 9.2);
        m.spot("mesa_2", 11.2, 6.0);
        m.spot("mesa_3", 11.2, 9.0);
        m.spawn("porta", 9.5, 2.9);
        m.spawn("jogador", 9.5, 4.2);
        return m;
    }
}
