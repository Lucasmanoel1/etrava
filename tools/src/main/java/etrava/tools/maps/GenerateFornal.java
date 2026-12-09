package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * F1-04: a oficina de máquinas de Fornal, provisória: sala de 14 x 10 com o chão e as paredes
 * que já existem, sem arte nova e sem porta. {@code gradlew generateFornal} sobrescreve o arquivo.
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
        m.prop("barril", 2.0, 2.0);
        m.prop("caixa_aluguel", 4.5, 2.4);   // F4-07: onde se paga o aluguel do quarto, entre a cama e o baú
        m.spot("porta", 7.5, 1.5);
        m.spot("cama", 3.5, 3.5);            // F4-03: a cama e o baú do quarto alugado (estavam só no .tmj)
        m.spot("bau", 5.5, 3.5);
        m.spawn("porta", 7.5, 2.9);
        m.spawn("jogador", 7.5, 5.5);
        return m;
    }
}
