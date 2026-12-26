package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * D-239: o interior das casas de gente (content/casas.yaml). Cada casa é montada para quem mora nela: o ofício, o turno
 * e a falta aparecem nos móveis. {@code gradlew :tools:generateCasas} sobrescreve {@code fornal_casa_*.tmj}.
 * Porta no lado norte, como em todo interior; a parte reservada fica ao sul, mais perto da câmera.
 */
public final class GenerateCasas {
    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        varal().write(dir.resolve("fornal_casa_varal.tmj"));
        vidraceiro().write(dir.resolve("fornal_casa_vidraceiro.tmj"));
        turnos().write(dir.resolve("fornal_casa_turnos.tmj"));
        porao().write(dir.resolve("fornal_casa_porao.tmj"));
    }

    private static String[] parede(int n, int porta, int... janelas) {
        String[] p = new String[n];
        Arrays.fill(p, "lisa");
        for (int j : janelas) p[j] = "janela";
        if (porta >= 0) p[porta] = "porta";
        return p;
    }

    private static void entrada(MapBuilder m, double x) {
        m.spot("porta", x, 1.5);
        m.spawn("porta", x, 2.9);
        m.spawn("jogador", x, 2.9);
    }

    /** Marga e Otto Wenk, 10 x 8 m: a lavadeira divide a casa ao meio com a roupa dos outros; atrás dos lençóis, as camas. */
    static MapBuilder varal() {
        MapBuilder m = new MapBuilder(12, 10, NONE);
        m.room(1, 1, 11, 9, TABUAS, parede(10, 4, 1, 7), parede(8, -1, 2));
        m.prop("fn_fogao", 1.5, 1.6);
        m.prop("fn_estante", 8.2, 1.4);
        m.prop("fn_tanque", 9.9, 3.2);
        m.prop("fn_mesa_tabua", 2.6, 3.4);
        m.prop("fn_banco_comprido", 2.6, 4.5);
        m.prop("fn_varal", 2.7, 5.6);
        m.prop("fn_varal", 6.0, 5.6);
        m.prop("fn_cama_ferro", 1.6, 7.7);
        m.prop("fn_cama_ferro", 6.4, 7.7);
        m.prop("fn_mesinha", 4.0, 8.4);
        m.prop("fn_bau", 10.4, 8.4);
        entrada(m, 5.5);
        m.spot("fogao", 2.6, 1.9);
        m.spot("tanque", 9.9, 4.4);
        m.spot("mesa", 4.2, 4.5);
        m.spot("cama_1", 2.7, 7.6);
        m.spot("cama_2", 7.5, 7.6);
        m.spot("lencois", 8.6, 5.6);
        return m;
    }

    /** Anton Grau, vidraceiro, 8 x 7 m: nenhuma janela, e espelho por toda parte. */
    static MapBuilder vidraceiro() {
        MapBuilder m = new MapBuilder(10, 9, NONE);
        m.room(1, 1, 9, 8, TABUAS, parede(8, 4), parede(7, -1));
        m.prop("ln_espelho", 2.4, 1.4);
        m.prop("ln_espelho", 7.8, 1.4);
        m.prop("fn_bancada_ferro", 2.3, 4.0);
        m.prop("fn_mesinha", 8.4, 3.6);
        m.prop("fn_banco_comprido", 5.6, 4.6);
        m.prop("ln_biombo", 7.4, 5.5);
        m.prop("fn_cama_ferro", 8.3, 6.8);
        m.prop("fn_armario", 1.6, 7.4);
        m.prop("fn_estante", 3.4, 7.6);
        entrada(m, 5.5);
        m.spot("bancada", 2.3, 5.0);
        m.spot("cadeira", 5.6, 5.6);
        m.spot("cama", 7.2, 6.8);
        m.spot("espelho", 2.4, 2.4);
        return m;
    }

    /** Ivo Brandt e Karl Moss, 8 x 8 m: dois turnos, dois beliches e ninguém que arrume. */
    static MapBuilder turnos() {
        MapBuilder m = new MapBuilder(10, 10, NONE);
        m.room(1, 1, 9, 9, TABUAS, parede(8, 3, 6), parede(8, -1, 5));
        m.prop("fn_beliche", 1.6, 3.4);
        m.prop("fn_beliche", 1.6, 6.8);
        m.prop("fn_fogao", 7.0, 1.6);
        m.prop("barril", 8.4, 1.6);
        m.prop("fn_mesa_tabua", 6.4, 4.4);
        m.prop("fn_banco_comprido", 6.4, 5.5);
        m.prop("fn_varal", 5.6, 7.8);
        m.prop("fn_bau", 1.6, 8.5);
        m.prop("fn_armario", 8.4, 8.4);
        m.prop("caixote", 8.4, 6.6);
        entrada(m, 4.5);
        m.spot("mesa_1", 4.8, 5.4);
        m.spot("mesa_2", 7.9, 5.4);
        m.spot("cama_1", 2.7, 3.4);
        m.spot("cama_2", 2.7, 6.8);
        m.spot("bau", 2.7, 8.4);
        return m;
    }

    /** Nadia Fenn, 7 x 6 m, abaixo da calçada: laje úmida, uma cama, e o que cabe num caixote. */
    static MapBuilder porao() {
        MapBuilder m = new MapBuilder(9, 8, NONE);
        m.room(1, 1, 8, 7, LAJOTA, parede(7, 3, 5), parede(6, -1));
        m.prop("barril", 1.6, 1.6);
        m.prop("fn_cama_ferro", 1.6, 5.6);
        m.prop("caixote", 5.6, 4.4);
        m.prop("fn_banco_comprido", 5.6, 5.5);
        m.prop("fn_sacaria", 6.9, 1.7);
        m.prop("fn_mesinha", 7.4, 6.4);
        entrada(m, 4.5);
        m.spot("caixa", 4.2, 5.4);
        m.spot("cama", 2.7, 5.6);
        m.spot("lata", 2.7, 6.5);
        m.spot("agua", 2.5, 2.4);
        return m;
    }
}
