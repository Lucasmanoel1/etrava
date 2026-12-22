package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * F1-04: a oficina de máquinas de Fornal, sala de 14 x 10 com tornos, estantes e bancada (D-211). {@code gradlew generateFornal} sobrescreve o arquivo.
 */
public final class GenerateFornal {
    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        oficina().write(dir.resolve("fornal_oficina.tmj"));
    }

    static MapBuilder oficina() {
        MapBuilder m = new MapBuilder(16, 12, NONE);
        String[] norte = new String[14];
        Arrays.fill(norte, "lisa");
        norte[3] = "janela";
        norte[10] = "janela";
        norte[6] = "porta";   // F2-06: a saída para o Fundo, em x = 7,5
        String[] oeste = new String[10];
        Arrays.fill(oeste, "lisa");
        oeste[4] = "janela";
        m.room(1, 1, 15, 11, LAJOTA, norte, oeste);
        m.prop("caixote", 13.4, 2.0);
        m.prop("caixote", 14.4, 2.0);
        // D-211: a oficina equipada
        for (double y : new double[] {5.0, 8.5}) for (double x : new double[] {3.5, 11.0}) m.prop("fn_torno", x, y);
        m.prop("fn_estante", 9.4, 1.4);
        m.prop("fn_estante", 11.6, 1.4);
        m.prop("fn_mesa_tabua", 7.2, 9.6);
        m.prop("fn_banco_comprido", 7.2, 10.5);
        m.prop("fn_lousa", 13.4, 4.4);
        m.prop("fn_mesinha", 1.6, 10.3);
        m.prop("fn_mesinha", 7.4, 7.4);
        m.prop("fn_sacaria", 13.5, 10.3);
        m.prop("barril", 14.4, 7.0);
        m.spot("torno_1", 3.5, 6.2);
        m.spot("torno_2", 11.0, 6.2);
        m.spot("torno_3", 3.5, 9.7);
        m.spot("bancada", 4.5, 3.6);
        m.prop("barril", 2.0, 2.0);
        m.prop("fn_bancada_ferro", 4.5, 2.5);   // F5-06: a bancada da oficina (a caixa de aluguel foi para o quarto)
        m.spot("porta", 7.5, 1.5);
        m.spawn("porta", 7.5, 2.9);
        m.spawn("jogador", 7.5, 5.5);
        return m;
    }
}
