package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * D-239: o interior das casas de gente (content/casas.yaml). Cada casa é montada para quem mora nela: o ofício, o turno
 * e a falta aparecem nos móveis. {@code gradlew :tools:generateCasas} sobrescreve {@code fornal_casa_*.tmj} e as cinco
 * casas de Brasa-Velha (D-246).
 * Porta no lado norte, como em todo interior; a parte reservada fica ao sul, mais perto da câmera.
 */
public final class GenerateCasas {
    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        varal().write(dir.resolve("fornal_casa_varal.tmj"));
        vidraceiro().write(dir.resolve("fornal_casa_vidraceiro.tmj"));
        turnos().write(dir.resolve("fornal_casa_turnos.tmj"));
        porao().write(dir.resolve("fornal_casa_porao.tmj"));
        brill().write(dir.resolve("fornal_casa_brill.tmj"));
        pruss().write(dir.resolve("fornal_casa_pruss.tmj"));
        rassen().write(dir.resolve("fornal_casa_rassen.tmj"));
        hask().write(dir.resolve("fornal_casa_hask.tmj"));
        trenk().write(dir.resolve("fornal_casa_trenk.tmj"));
        mina().write(dir.resolve("bv_casa_mina.tmj"));
        silvana().write(dir.resolve("bv_casa_silvana.tmj"));
        teodoro().write(dir.resolve("bv_casa_teodoro.tmj"));
        quirino().write(dir.resolve("bv_casa_quirino.tmj"));
        cobradores().write(dir.resolve("bv_casa_cobradores.tmj"));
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

    // ---------------------------------------------------------------- o Fundo e o Meio (D-245)

    /** Henrik e Elsa Brill, 9 x 8 m: ele faz dormente para a ferrovia e prateleira para a casa. A terceira já não tem parede. */
    static MapBuilder brill() {
        MapBuilder m = new MapBuilder(11, 10, NONE);
        m.room(1, 1, 10, 9, TABUAS, parede(9, 4, 8), parede(8, -1, 5));
        m.prop("fn_fogao", 1.5, 1.6);
        m.prop("fn_estante", 3.4, 1.4);
        m.prop("fn_estante", 7.2, 1.4);
        m.prop("fn_estante", 8.4, 5.4);
        m.prop("fn_mesinha", 9.4, 1.7);
        m.prop("fn_bancada_ferro", 2.1, 3.8);
        m.prop("fn_mesa_dormente", 5.2, 4.6);
        m.prop("fn_banco_comprido", 5.2, 5.7);
        m.prop("fn_cama_ferro", 1.6, 7.7);
        m.prop("fn_cama_ferro", 4.6, 7.7);
        m.prop("fn_bau", 9.4, 8.4);
        entrada(m, 5.5);
        m.spot("fogao", 2.0, 2.7);
        m.spot("bancada", 2.1, 4.9);
        m.spot("mesa_1", 3.7, 5.2);
        m.spot("mesa_2", 6.8, 4.8);
        m.spot("janela", 8.5, 2.6);
        m.spot("cama_1", 2.7, 7.6);
        m.spot("cama_2", 5.7, 7.6);
        m.spot("bau", 8.4, 8.3);
        return m;
    }

    /** Olga Pruss, 7 x 7 m: a mudança pronta e amarrada. As trouxas somem quando o traçado passa (chave trouxas_olga). */
    static MapBuilder pruss() {
        MapBuilder m = new MapBuilder(9, 9, NONE);
        m.room(1, 1, 8, 8, TABUAS, parede(7, 3, 5), parede(7, -1));
        m.prop("fn_fogao", 1.5, 1.6);
        m.keyed("fn_trouxas", "trouxas_olga", 6.8, 3.6);
        m.keyed("fn_trouxas", "trouxas_olga", 6.8, 5.2);
        m.keyed("fn_trouxas", "trouxas_olga", 2.1, 3.8);
        m.prop("fn_banco_comprido", 4.5, 5.6);
        m.prop("fn_cama_ferro", 1.6, 6.7);
        entrada(m, 4.5);
        m.spot("fogao", 2.0, 2.7);
        m.spot("banco", 4.5, 4.5);
        m.spot("contas", 5.0, 3.4);
        m.spot("cama", 2.7, 6.6);
        return m;
    }

    /** Tamo e Neva Rassen, 9 x 8 m, no cortiço da outra margem: três camas para dois; a terceira é de quem chega. */
    static MapBuilder rassen() {
        MapBuilder m = new MapBuilder(11, 10, NONE);
        m.room(1, 1, 10, 9, TABUAS, parede(9, 4, 2), parede(8, -1, 4));
        m.prop("fn_fogao", 1.5, 1.6);
        m.prop("fn_esteiras", 8.4, 1.7);
        m.prop("fn_mesa_tabua", 4.8, 4.2);
        m.prop("fn_banco_comprido", 4.8, 5.3);
        m.keyed("fn_trouxas_chegam", "trouxas_olga_sul", 8.8, 5.2);
        m.prop("fn_cama_ferro", 1.6, 7.7);
        m.prop("fn_cama_ferro", 4.6, 7.7);
        m.prop("fn_cama_ferro", 7.6, 7.7);
        entrada(m, 5.5);
        m.spot("fogao", 2.0, 2.7);
        m.spot("mesa_1", 3.2, 4.6);
        m.spot("mesa_2", 6.4, 4.6);
        m.spot("esteiras", 8.4, 3.0);
        m.spot("cama_1", 2.7, 7.6);
        m.spot("cama_2", 5.7, 7.6);
        m.spot("cama_visita", 8.7, 7.6);
        return m;
    }

    /** Brenn e Meta Hask, 9 x 8 m: tudo passado a ferro, um sofá em que ninguém senta e outra lousa. */
    static MapBuilder hask() {
        MapBuilder m = new MapBuilder(11, 10, NONE);
        m.room(1, 1, 10, 9, TABUAS, parede(9, 4, 2), parede(8, -1, 4));
        m.prop("fn_fogao", 1.5, 1.6);
        m.prop("fn_armario", 3.4, 1.6);
        m.prop("fn_lousa", 8.0, 1.4);
        m.prop("fn_mesa_tabua", 4.4, 4.2);
        m.prop("fn_banco_comprido", 4.4, 5.3);
        m.prop("ln_sofa", 8.6, 4.6);
        m.prop("fn_mesinha", 9.4, 6.2);
        m.prop("fn_cama_ferro", 1.6, 7.7);
        m.prop("fn_cama_ferro", 4.6, 7.7);
        m.prop("fn_bau", 9.4, 8.4);
        entrada(m, 5.5);
        m.spot("fogao", 2.0, 2.7);
        m.spot("mesa_1", 2.8, 4.6);
        m.spot("mesa_2", 6.1, 4.6);
        m.spot("lousa", 7.6, 2.6);
        m.spot("sofa", 8.2, 5.8);
        m.spot("cama_1", 2.7, 7.6);
        m.spot("cama_2", 5.7, 7.6);
        return m;
    }

    /** Rosa Trenk, 8 x 7 m: quarto de quem quase não para em casa. O que não é para visita não é a cama, é o prelo. */
    static MapBuilder trenk() {
        MapBuilder m = new MapBuilder(10, 9, NONE);
        m.room(1, 1, 9, 8, TABUAS, parede(8, 3, 1), parede(7, -1));
        m.prop("fn_fogao", 1.5, 1.6);
        m.prop("fn_estante", 7.4, 1.4);
        m.prop("fn_mesa_tabua", 2.4, 3.9);
        m.prop("fn_banco_comprido", 2.4, 5.0);
        m.prop("fn_prelo", 7.4, 3.4);
        m.prop("fn_varal", 7.0, 5.9);
        m.prop("caixote", 8.4, 7.4);
        m.prop("fn_cama_ferro", 1.6, 6.9);
        entrada(m, 4.5);
        m.spot("fogao", 2.0, 2.7);
        m.spot("mesa", 4.1, 4.4);
        m.spot("prelo", 7.2, 4.6);
        m.spot("cama", 2.7, 6.8);
        m.spot("varal", 6.6, 7.0);
        return m;
    }

    // ---------------------------------------------------------------- Brasa-Velha (D-246)

    /** Mina, 8 x 7 m: uma cama morna, duas cadeiras para uma pessoa, e a prateleira que ela vê deitada. */
    static MapBuilder mina() {
        MapBuilder m = new MapBuilder(10, 9, NONE);
        m.room(1, 1, 9, 8, TABUAS, parede(8, 4), parede(7, -1, 2));
        m.prop("bv_m_fogareiro_chapa", 1.7, 1.7);
        m.prop("bv_m_cadeira_espaldar", 3.1, 1.7);
        m.prop("bv_m_prateleira_chapa", 7.6, 1.45);
        m.prop("bv_m_mesa_cadinho", 6.0, 4.2);
        m.prop("bv_m_banco_tijolo", 6.0, 5.1);
        m.prop("bv_c_cama_tijolo", 2.1, 7.2);
        m.prop("bau", 8.3, 7.4);
        m.prop("barril", 8.4, 3.0);
        entrada(m, 5.5);
        m.spot("fogo", 1.9, 2.8);
        m.spot("mesa", 6.0, 5.8);
        m.spot("cama", 2.1, 6.3);
        m.spot("bau", 7.3, 7.2);
        return m;
    }

    /** Mestra Silvana, 9 x 7 m: duas estantes de tijolo solto. A casa é pequena para tanto nome. */
    static MapBuilder silvana() {
        MapBuilder m = new MapBuilder(11, 9, NONE);
        m.room(1, 1, 10, 8, LAJOTA, parede(9, 4), parede(7, -1, 3));
        m.prop("bv_c_tijolos", 2.4, 1.5);
        m.prop("bv_c_tijolos", 7.4, 1.5);
        m.prop("bv_m_fogareiro_chapa", 4.2, 1.7);
        m.prop("bv_m_mesa_cadinho", 7.2, 4.4);
        m.prop("bv_m_cadeira_espaldar", 7.2, 3.6);
        m.prop("bv_m_banco_tijolo", 7.2, 5.4);
        m.prop("bv_c_cama_tijolo", 2.2, 7.2);
        m.prop("bau", 9.3, 7.4);
        entrada(m, 5.5);
        m.spot("fogo", 4.2, 2.8);
        m.spot("mesa", 5.7, 4.4);
        m.spot("estante", 2.4, 2.5);
        m.spot("cama", 2.2, 6.3);
        return m;
    }

    /** Teodoro, 9 x 8 m: a loja e o quarto são a mesma mercadoria. Dorme no mostruário. */
    static MapBuilder teodoro() {
        MapBuilder m = new MapBuilder(11, 10, NONE);
        m.room(1, 1, 10, 9, TABUAS, parede(9, 4, 2), parede(8, -1));
        m.prop("bv_m_fogareiro_chapa", 1.7, 1.7);
        m.prop("bv_m_prateleira_chapa", 8.4, 1.45);
        m.prop("bv_c_caixao", 2.4, 4.2);
        m.prop("bv_m_mesa_cadinho", 7.4, 4.4);
        m.prop("bv_m_cadeira_espaldar", 7.4, 5.3);
        m.prop("bv_m_cadeira_espaldar", 6.2, 7.6);
        m.prop("bv_m_cadeira_espaldar", 7.1, 7.6);
        m.prop("bv_m_cadeira_espaldar", 8.0, 7.6);
        m.prop("bv_c_caixao", 2.2, 8.1);
        m.prop("bau", 9.3, 6.4);
        entrada(m, 5.5);
        m.spot("mesa", 7.4, 3.2);
        m.spot("mostruario", 4.0, 4.4);
        m.spot("ensaio", 7.1, 6.6);
        m.spot("cama", 2.2, 7.2);
        return m;
    }

    /** Quirino, 8 x 7 m: mapa secando, mapa de molho, mapa por fazer. O chapéu está atrás da porta. */
    static MapBuilder quirino() {
        MapBuilder m = new MapBuilder(10, 9, NONE);
        m.room(1, 1, 9, 8, TABUAS, parede(8, 3, 1), parede(7, -1, 3));
        m.prop("bv_m_fogareiro_chapa", 1.7, 1.7);
        m.prop("bv_c_varal_mapas", 7.4, 1.6);
        m.prop("bv_c_varal_mapas", 7.0, 6.6);
        m.prop("bv_c_mesa_mapas", 2.4, 4.2);
        m.prop("bv_c_cama_tijolo", 2.2, 7.2);
        m.prop("bau", 8.3, 4.2);
        m.prop("caixote", 5.2, 7.4);
        entrada(m, 4.5);
        m.spot("mesa", 3.9, 4.4);
        m.spot("varal", 7.0, 5.6);
        m.spot("cama", 2.2, 6.3);
        m.spot("bau", 7.2, 4.2);
        return m;
    }

    /** Rui e Vicente, 10 x 7 m: um risco de giz. A oeste, o balcão que Vicente ainda não tem; a leste, o caixote de Rui. */
    static MapBuilder cobradores() {
        MapBuilder m = new MapBuilder(12, 9, NONE);
        m.room(1, 1, 11, 8, LAJOTA, parede(10, 5, 2, 8), parede(7, -1));
        m.prop("bv_m_prateleira_chapa", 1.9, 1.45);
        m.prop("bv_m_mesa_cadinho", 2.6, 4.0);
        m.prop("bv_m_cadeira_espaldar", 2.6, 3.1);
        m.prop("bv_m_catre_ferro", 2.2, 7.2);
        m.prop("bv_c_risco", 4.6, 5.8);
        m.prop("bv_m_fogareiro_chapa", 4.6, 1.7);
        m.prop("caixote", 7.6, 4.0);
        m.prop("bv_m_banco_tijolo", 7.6, 5.0);
        m.prop("bv_m_catre_ferro", 9.7, 7.2);
        m.prop("bau", 10.3, 4.6);
        entrada(m, 6.5);
        m.spot("balcao", 3.9, 4.0);
        m.spot("mesa", 7.6, 5.7);
        m.spot("cama_vicente", 2.2, 6.3);
        m.spot("cama_rui", 9.7, 6.3);
        m.spot("bau", 9.2, 4.6);
        return m;
    }
}
