package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Gera o mapa da fatia de Brasa-Velha (R2-06): um quarteirão de 44 x 32 m, ruas estreitas de escória com calçadas
 * de tijolo, seis construções, a Velha com o forno morto ao pé, a casca da fundição (paredes) ao norte e a oeste e a paliçada de trilho ao sul.
 * {@code gradlew :tools:generateBrasaVelha} sobrescreve {@code content/areas/brasa_velha.tmj}.
 *
 * <p>O {@link MapBuilder} só conhece os terrenos do MVP: o gerador desenha com {@code terra} (a rua)
 * e {@code lajota} (os pátios) e, ao gravar, renomeia no tileset para {@code escoria} e {@code tijolo}
 * (os terrenos novos do R2-04). Mesma convenção da vila: a construção fica centrada em (cx, cy) e a
 * porta está na face sul (y maior); o ponto "_porta" fica a ~0,7 m à frente dela.
 */
public final class GenerateBrasaVelha {
    private record Caixa(double x0, double y0, double x1, double y1) {
        boolean contem(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }

    private final List<Caixa> ocupado = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        Path saida = Path.of(args.length > 0 ? args[0] : "content/areas/brasa_velha.tmj");
        MapBuilder m = new GenerateBrasaVelha().quarteirao();
        m.write(saida);
        renomearTerrenos(saida);
    }

    private void predio(MapBuilder m, String id, double cx, double cy, double w, double d) {
        m.prop(id, cx, cy);
        ocupado.add(new Caixa(cx - w / 2, cy - d / 2, cx + w / 2, cy + d / 2));
    }

    private void coisa(MapBuilder m, String id, double x, double y) {
        m.prop(id, x, y);
        ocupado.add(new Caixa(x - 0.6, y - 0.6, x + 0.6, y + 0.6));
    }

    /** Uma barraca do pátio da escória: a banca, caixotes e barris em volta. */
    private void barraca(MapBuilder m, double x, double y) {
        coisa(m, "banca", x, y);
        coisa(m, "caixote", x - 1.9, y + 0.3);
        coisa(m, "barril", x + 1.8, y + 0.2);
        coisa(m, "caixote", x + 0.4, y + 1.5);
    }

    /** Monte de pedra e entulho que está virando jardim. */
    private void jardim(MapBuilder m, double x, double y, String planta) {
        coisa(m, "entulho", x, y);
        coisa(m, "pedras", x + 1.1, y + 0.5);
        coisa(m, planta, x - 0.4, y + 1.2);
    }

    private MapBuilder quarteirao() {
        MapBuilder m = new MapBuilder(44, 32, TERRA); // TERRA vira tile.escoria na gravação
        m.border();
        // Brasa-Velha cresceu dentro da casca de uma fundição morta: tudo apertado, vielas de 1,5 a 2,5 m,
        // frentes coladas numa rua estreita e torta. Portas ao sul (o sprite não gira): a fileira A dá para
        // a rua; a B, colada nas costas da fileira A, dá para o pátio da escória (o mercado), ao sul.
        // ---- chão: calçadas de tijolo pequenas diante das portas (LAJOTA vira tile.tijolo)
        m.rect(4, 14, 10, 17, LAJOTA);   // cadinho
        m.rect(13, 15, 23, 18, LAJOTA);  // forno de todos: o largo do meio
        m.rect(26, 14, 32, 17, LAJOTA);  // entreposto
        m.rect(13, 24, 32, 26, LAJOTA);  // calçada das casas da fileira B
        // ---- a rua: estreita e torta; o resto é escória batida
        m.road(2, 17.2, 12, 16.8, 2.4, TERRA);
        m.road(12, 16.8, 22, 17.8, 2.6, TERRA);
        m.road(22, 17.8, 32, 16.5, 2.4, TERRA);
        m.road(32, 16.5, 42, 17.0, 2.4, TERRA);

        // ---- construções (pegadas = content/props/ferrugem_cidade.yaml e tabela do R2)
        predio(m, "bv_cadinho", 7.0, 11.0, 8, 6);
        predio(m, "bv_forno_de_todos", 18.5, 11.0, 10, 8);
        predio(m, "bv_entreposto", 29.5, 11.0, 7, 6);
        predio(m, "bv_forno_morto", 38.5, 12.0, 6, 5);
        predio(m, "bv_velha", 39.5, 5.5, 4, 4);   // no canto: a chaminé sobe para fora da rua
        predio(m, "bv_casa_tijolo", 15.5, 21.5, 5, 6);   // fileira B, viela de 1,5 m entre as três
        predio(m, "bv_casa_tijolo", 22.0, 21.5, 5, 6);
        predio(m, "bv_casa_pratico", 28.5, 21.0, 5, 5);

        // ---- a casca da fundição: paredes altas ao norte e a oeste, entulho onde caíram
        // (PROVISÓRIO: não há prop de parede sem enxaimel; a casca definitiva é do R5)
        for (int x = 2; x < 42; x++) m.prop("parede_x_lisa", x + 0.5, 1.4);
        for (int y = 2; y < 30; y++) m.prop("parede_y_lisa", 1.4, y + 0.5);
        for (double[] e : new double[][] {{5.0, 3.2}, {12.0, 3.4}, {22.0, 3.2}, {31.0, 3.6}, {3.2, 9.0},
                {3.2, 15.5}, {3.2, 23.5}})
            coisa(m, "entulho", e[0], e[1]);
        // paliçada de trilho ao sul e a leste (objeto simples reaproveitado; a definitiva é do R5)
        for (int x = 3; x < 42; x++) coisa(m, "cerca_x", x + 0.5, 30.4);
        for (int y = 22; y < 30; y++) coisa(m, "cerca_y", 42.4, y + 0.5);

        // ---- o pátio da escória (o mercado): barracas agrupadas e montes virando jardim
        barraca(m, 5.5, 20.8); barraca(m, 9.5, 20.4);
        barraca(m, 5.5, 25.6); barraca(m, 9.5, 25.8);
        barraca(m, 35.5, 20.6); barraca(m, 39.5, 21.2);
        barraca(m, 35.5, 25.8); barraca(m, 39.3, 26.2);
        coisa(m, "carroca", 14.5, 27.8); coisa(m, "caixote", 13.0, 28.4); coisa(m, "barril", 16.6, 28.4);
        coisa(m, "carroca", 28.5, 27.6); coisa(m, "barril", 30.7, 27.4); coisa(m, "caixote", 31.2, 28.5);
        coisa(m, "bancada", 17.8, 26.6); coisa(m, "tenda", 25.8, 26.9);
        jardim(m, 3.6, 28.0, "feno");
        jardim(m, 40.6, 29.0, "arvore_morta");
        jardim(m, 11.6, 23.0, "feno");
        jardim(m, 33.2, 23.4, "arvore_morta");
        coisa(m, "barril", 32.4, 19.4); coisa(m, "caixote", 33.4, 19.4);
        // ao redor do forno e do entreposto
        coisa(m, "bigorna", 24.4, 15.2); coisa(m, "bancada", 25.4, 19.6); coisa(m, "barril", 12.8, 15.2);
        coisa(m, "barril", 12.6, 19.0); coisa(m, "caixote", 12.6, 20.1);
        coisa(m, "estaca", 33.4, 8.2); coisa(m, "pedras", 34.0, 9.6);
        coisa(m, "barril", 42.0, 14.6); coisa(m, "caixote", 42.0, 15.8); coisa(m, "caixote", 42.0, 18.8);
        coisa(m, "banco", 21.0, 29.0);
        // atrás da fileira A: lenha, entulho e sucata da fundição velha (nada de chão limpo)
        coisa(m, "caixote", 6.6, 3.4); coisa(m, "barril", 7.6, 4.0); coisa(m, "entulho", 3.8, 5.0);
        coisa(m, "pedras", 9.4, 3.8); coisa(m, "feno", 10.5, 5.2);
        coisa(m, "barril", 14.0, 3.4); coisa(m, "caixote", 15.2, 3.6); coisa(m, "entulho", 17.0, 4.6);
        coisa(m, "pedras", 13.2, 5.0); coisa(m, "estaca", 20.4, 4.4);
        coisa(m, "caixote", 24.0, 4.0); coisa(m, "barril", 25.4, 3.4); coisa(m, "pedras", 26.6, 5.2);
        coisa(m, "entulho", 28.6, 4.0); coisa(m, "caixote", 32.4, 3.6); coisa(m, "barril", 33.4, 4.8);
        coisa(m, "caixote", 2.4, 12.5); coisa(m, "barril", 2.4, 13.6);
        coisa(m, "barril", 26.4, 14.8); coisa(m, "caixote", 33.2, 15.4); coisa(m, "pedras", 3.6, 16.2);
        for (double[] l : new double[][] {{12.0, 17.8}, {23.8, 18.6}, {32.5, 18.0}, {7.0, 17.6}, {19.0, 24.9},
                {31.8, 25.0}, {12.6, 25.0}, {23.0, 29.4}, {40.0, 17.6}})
            coisa(m, "lampiao", l[0], l[1]);

        // ---- pontos
        m.spot("forno", 18.5, 15.9);
        m.spot("cadinho_porta", 7.0, 14.7);
        m.spot("entreposto_porta", 29.5, 14.7);
        m.spot("pratico_porta", 28.5, 24.3);
        m.spot("velha", 35.0, 6.5);
        m.spot("rua", 36.0, 17.0);
        m.spawn("chegada", 22.0, 28.0);
        // R5-14: o portão oeste, onde a estrada do cobre chega (saída de viagem em areas.yaml). Provisório: o
        // mapa da cidade inteira (outro cartão) move isto. O ponto fica na rua, diante da muralha.
        m.spot("portao", 2.6, 17.2);
        m.spawn("portao", 3.8, 17.2);

        // conferência: nenhum ponto dentro de uma pegada nem fora do mapa jogável
        for (double[] p : m.marked) {
            for (Caixa c : ocupado)
                if (c.contem(p[0], p[1])) throw new IllegalStateException("ponto dentro de uma pegada: " + p[0] + "," + p[1]);
            if (p[0] < 1 || p[1] < 1 || p[0] > m.w - 1 || p[1] > m.h - 1)
                throw new IllegalStateException("ponto fora do mapa: " + p[0] + "," + p[1]);
        }
        return m;
    }

    private static void renomearTerrenos(Path arquivo) throws IOException {
        ObjectMapper json = new ObjectMapper();
        JsonNode raiz = json.readTree(arquivo.toFile());
        for (JsonNode tile : raiz.get("tilesets").get(0).get("tiles"))
            for (JsonNode prop : tile.get("properties")) {
                String v = prop.get("value").asText();
                if (v.equals("terra")) ((ObjectNode) prop).put("value", "escoria");
                else if (v.equals("lajota")) ((ObjectNode) prop).put("value", "tijolo");
            }
        json.writeValue(arquivo.toFile(), raiz);
    }
}
