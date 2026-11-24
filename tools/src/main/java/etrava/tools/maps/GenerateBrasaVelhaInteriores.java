package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import java.io.IOException;
import java.nio.file.Path;

/**
 * R5-11: os cinco interiores de Brasa-Velha (Cadinho, casa do prático, entreposto, casa dos
 * fornos e casa da Rota), no modelo da oficina e da taverna de Pedra-Mansa
 * ({@link GenerateRegion}). Móveis {@code bv_m_*} (R5-10) onde há; o resto são móveis
 * discretos de Pedra-Mansa. {@code gradlew generateBrasaVelhaInteriores} sobrescreve os arquivos.
 *
 * <p>Convenção igual à da região: a porta fica na parede norte; no índice i ela está em
 * x = 1 + i + 0,5, e o spawn "porta" fica a mais de 1 m dela.
 */
public final class GenerateBrasaVelhaInteriores {
    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        cadinho().write(dir.resolve("bv_cadinho.tmj"));
        pratico().write(dir.resolve("bv_pratico.tmj"));
        entreposto().write(dir.resolve("bv_entreposto.tmj"));
        casaFornos().write(dir.resolve("bv_casa_fornos.tmj"));
        rota().write(dir.resolve("bv_rota.tmj"));
    }

    /** Salão do Cadinho: mesas e bancos de tijolo, balcão com prateleira e fogareiro; a escada é a porta da parede oeste. */
    static MapBuilder cadinho() {
        MapBuilder m = new MapBuilder(14, 11, NONE);
        m.room(1, 1, 13, 10, TABUAS,
                new String[] {"janela", "lisa", "lisa", "lisa", "lisa", "porta", "lisa", "janela", "lisa", "lisa", "lisa", "lisa"},
                new String[] {"lisa", "lisa", "lisa", "porta", "lisa", "lisa", "janela", "lisa", "lisa"});
        m.prop("bv_m_prateleira_chapa", 10.2, 1.45);
        m.prop("balcao", 10.5, 3.0);
        m.prop("bv_m_fogareiro_chapa", 12.4, 1.8);
        m.prop("barril", 8.4, 1.6);
        m.prop("barril", 2.5, 1.6);
        m.prop("bv_m_escada", 2.4, 3.4);
        m.prop("bv_m_mesa_cadinho", 4.0, 5.4);
        m.prop("bv_m_banco_tijolo", 4.0, 6.4);
        m.prop("bv_m_mesa_cadinho", 8.8, 6.0);
        m.prop("bv_m_banco_tijolo", 8.8, 7.0);
        m.prop("bv_m_mesa_cadinho", 4.0, 8.4);
        m.prop("bv_m_banco_tijolo", 4.0, 9.3);
        m.prop("bv_m_mesa_cadinho", 11.2, 8.6);
        m.prop("caixote", 12.4, 5.6);
        m.spot("porta", 6.5, 1.5);
        m.spot("balcao", 10.5, 4.1);
        m.spot("atras_balcao", 10.4, 2.1);
        m.spot("escada", 2.5, 4.5);
        m.spot("mesa_a", 4.0, 4.4);
        m.spot("mesa_b", 8.8, 4.9);
        m.spot("mesa_c", 5.6, 8.4);
        m.spot("mesa_d", 11.2, 7.5);
        m.spot("fogareiro", 12.2, 3.0);
        m.spawn("porta", 6.5, 2.9);
        m.spawn("jogador", 6.5, 4.4);
        return m;
    }

    /** Casa do prático: catre de ferro, mesa de trabalho, armário de frascos, fogareiro. */
    static MapBuilder pratico() {
        MapBuilder m = new MapBuilder(11, 10, NONE);
        m.room(1, 1, 10, 8, TABUAS,
                new String[] {"lisa", "lisa", "porta", "lisa", "janela", "lisa", "lisa", "lisa", "lisa"},
                new String[] {"lisa", "janela", "lisa", "lisa", "lisa", "lisa", "lisa"});
        m.prop("bv_m_armario_frascos", 7.2, 1.45);
        m.prop("bv_m_fogareiro_chapa", 9.2, 1.8);
        m.prop("bv_m_mesa_pratico", 6.4, 4.4);
        m.prop("caixote", 8.8, 4.6);
        m.prop("bv_m_catre_ferro", 8.4, 6.9);
        m.prop("barril", 2.0, 1.6);
        m.prop("bau", 2.0, 6.9);
        m.spot("porta", 3.5, 1.5);
        m.spot("mesa", 6.4, 5.4);
        m.spot("armario", 7.2, 2.4);
        m.spot("fogareiro", 9.0, 3.0);
        m.spot("cama_pratico", 6.6, 6.9);
        m.spawn("porta", 3.5, 2.9);
        m.spawn("jogador", 4.0, 4.4);
        return m;
    }

    /** Entreposto: sacas de sal, balança e balcão; prateleiras de chapa na parede. */
    static MapBuilder entreposto() {
        MapBuilder m = new MapBuilder(13, 10, NONE);
        m.room(1, 1, 12, 9, LAJOTA,
                new String[] {"lisa", "janela", "lisa", "lisa", "porta", "lisa", "lisa", "janela", "lisa", "lisa", "lisa"},
                new String[] {"lisa", "lisa", "janela", "lisa", "lisa", "lisa", "lisa", "lisa"});
        m.prop("bv_m_prateleira_chapa", 8.8, 1.45);
        m.prop("bv_m_prateleira_chapa", 10.6, 1.45);
        m.prop("balcao", 8.8, 3.2);
        m.prop("bv_m_balanca_sal", 11.0, 3.2);
        m.prop("bv_m_sacas_sal", 2.5, 1.7);
        m.prop("bv_m_sacas_sal", 3.9, 1.7);
        m.prop("bv_m_sacas_sal", 2.5, 7.6);
        m.prop("bv_m_sacas_sal", 3.9, 7.6);
        m.prop("bv_m_sacas_sal", 10.4, 7.6);
        m.prop("bv_m_sacas_sal", 10.4, 6.5);
        m.prop("caixote", 7.6, 7.8);
        m.prop("barril", 6.9, 1.6);
        m.spot("porta", 5.5, 1.5);
        m.spot("balcao", 8.8, 4.3);
        m.spot("atras_balcao", 8.8, 2.2);
        m.spot("balanca", 11.0, 4.3);
        m.spot("sacas", 3.2, 3.2);
        m.spawn("porta", 5.5, 2.9);
        m.spawn("jogador", 5.5, 4.6);
        return m;
    }

    /** Casa dos fornos: a mesa comprida dos mestres, cadeiras de espaldar, sino de mesa. */
    static MapBuilder casaFornos() {
        MapBuilder m = new MapBuilder(13, 10, NONE);
        m.room(1, 1, 12, 9, LAJOTA,
                new String[] {"lisa", "janela", "porta", "lisa", "lisa", "janela", "lisa", "lisa", "lisa", "lisa", "lisa"},
                new String[] {"lisa", "lisa", "janela", "lisa", "lisa", "lisa", "janela", "lisa"});
        m.prop("lareira", 9.6, 1.6);
        m.prop("bv_m_prateleira_chapa", 6.8, 1.45);
        m.prop("bv_m_mesa_mestres", 6.5, 5.4);
        m.prop("bv_m_sino_mesa", 7.3, 5.4);
        m.prop("bv_m_cadeira_espaldar", 5.5, 4.4);
        m.prop("bv_m_cadeira_espaldar", 6.5, 4.4);
        m.prop("bv_m_cadeira_espaldar", 7.5, 4.4);
        m.prop("bv_m_cadeira_espaldar", 5.5, 6.4);
        m.prop("bv_m_cadeira_espaldar", 6.5, 6.4);
        m.prop("bv_m_cadeira_espaldar", 7.5, 6.4);
        m.prop("bv_m_cadeira_espaldar", 4.7, 5.4);
        m.prop("bv_m_cadeira_espaldar", 8.3, 5.4);
        m.prop("bau", 2.5, 7.9);
        m.prop("barril", 11.0, 7.9);
        m.spot("porta", 3.5, 1.5);
        m.spot("mesa_mestres", 6.5, 3.4);
        m.spot("cabeceira", 9.6, 5.4);
        m.spot("lareira", 9.6, 3.0);
        m.spawn("porta", 3.5, 2.9);
        m.spawn("jogador", 3.5, 4.8);
        return m;
    }

    /** Casa da Rota: balcão da Rota, cofre de ferro, bancos de espera. */
    static MapBuilder rota() {
        MapBuilder m = new MapBuilder(12, 10, NONE);
        m.room(1, 1, 11, 9, LAJOTA,
                new String[] {"lisa", "janela", "lisa", "porta", "lisa", "lisa", "janela", "lisa", "lisa", "lisa"},
                new String[] {"lisa", "lisa", "janela", "lisa", "lisa", "lisa", "lisa", "lisa"});
        m.prop("bv_m_prateleira_chapa", 6.4, 1.45);
        m.prop("bv_m_cofre_ferro", 9.8, 1.6);
        m.prop("bv_m_balcao_rota", 7.2, 3.6);
        m.prop("bv_m_banco_tijolo", 3.0, 7.4);
        m.prop("bv_m_banco_tijolo", 8.4, 7.6);
        m.prop("barril", 2.0, 1.6);
        m.prop("caixote", 9.7, 5.4);
        m.spot("porta", 4.5, 1.5);
        m.spot("balcao", 7.2, 4.7);
        m.spot("atras_balcao", 7.2, 2.4);
        m.spot("cofre", 9.8, 2.5);
        m.spawn("porta", 4.5, 2.9);
        m.spawn("jogador", 4.5, 5.0);
        return m;
    }
}
