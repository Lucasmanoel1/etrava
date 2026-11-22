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
 * Gera o mapa da fatia de Brasa-Velha (R2-06): um quarteirão de 48 x 40 m, ruas estreitas de escória com calçadas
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

    private MapBuilder quarteirao() {
        MapBuilder m = new MapBuilder(48, 36, TERRA); // TERRA vira tile.escoria na gravação
        m.border();
        // Brasa-Velha cresceu dentro da casca de uma fundição morta: tudo apertado, vielas de 1,5 a 2,5 m,
        // frentes coladas numa rua estreita e torta. Portas ao sul; a fileira A dá para a rua 1, a B para a rua 2.
        // ---- chão: calçadas de tijolo pequenas diante das portas (LAJOTA vira tile.tijolo)
        m.rect(5, 14, 12, 17, LAJOTA);   // cadinho
        m.rect(15, 15, 25, 18, LAJOTA);  // forno de todos: o largo do meio
        m.rect(28, 14, 34, 17, LAJOTA);  // entreposto
        m.rect(14, 26, 33, 28, LAJOTA);  // calçada das casas da fileira B
        // ---- a rua 1 (entre as fileiras) e a rua 2 (sob a B): estreitas e tortas; o resto é escória batida
        m.road(2, 17.5, 14, 17, 2.4, TERRA);
        m.road(14, 17, 24, 18, 2.6, TERRA);
        m.road(24, 18, 36, 16.5, 2.4, TERRA);
        m.road(36, 16.5, 46, 17.2, 2.4, TERRA);
        m.rect(12, 26, 14, 30, TERRA);
        m.road(2, 29, 14, 29.5, 2.6, TERRA);
        m.road(14, 29.5, 26, 28.6, 2.6, TERRA);
        m.road(26, 28.6, 38, 30, 2.6, TERRA);
        m.road(38, 30, 46, 29.5, 2.6, TERRA);

        // ---- construções (pegadas = content/props/ferrugem_cidade.yaml e tabela do R2)
        predio(m, "bv_cadinho", 8.0, 11.0, 8, 6);
        predio(m, "bv_forno_de_todos", 19.5, 11.0, 10, 8);
        predio(m, "bv_entreposto", 30.5, 11.0, 7, 6);
        predio(m, "bv_forno_morto", 39.5, 12.0, 6, 5);
        predio(m, "bv_velha", 40.5, 6.0, 4, 4);   // no canto: a chaminé sobe para fora das ruas
        predio(m, "bv_casa_tijolo", 16.5, 23.0, 5, 6);
        predio(m, "bv_casa_tijolo", 23.0, 23.0, 5, 6);
        predio(m, "bv_casa_pratico", 29.5, 22.5, 5, 5);

        // ---- a casca da fundição: paredes altas ao norte e a oeste, entulho onde caíram
        for (int x = 2; x < 46; x++) m.prop("parede_x_lisa", x + 0.5, 1.4);
        for (int y = 2; y < 33; y++) m.prop("parede_y_lisa", 1.4, y + 0.5);
        for (double[] e : new double[][] {{6.5, 3.2}, {13.0, 3.5}, {24.0, 3.2}, {33.5, 3.6}, {3.2, 8.0},
                {3.2, 22.0}, {2.8, 29.5}, {45.0, 20.0}, {45.0, 25.0}})
            coisa(m, "entulho", e[0], e[1]);
        // paliçada de trilho ao sul (objeto simples reaproveitado; a definitiva é do R5)
        for (int x = 3; x < 45; x++) coisa(m, "cerca_x", x + 0.5, 33.6);
        for (int y = 28; y < 33; y++) coisa(m, "cerca_y", 45.5, y + 0.5);

        // ---- o que enche os vazios
        // estoque do cadinho, atrás do largo
        coisa(m, "barril", 3.6, 19.5); coisa(m, "barril", 4.5, 20.1); coisa(m, "caixote", 3.8, 21.0);
        coisa(m, "caixote", 6.6, 20.0); coisa(m, "caixote", 6.6, 21.1); coisa(m, "barril", 9.2, 19.8);
        coisa(m, "pedras", 9.0, 24.5); coisa(m, "caixote", 4.2, 25.6); coisa(m, "barril", 8.4, 25.8);
        coisa(m, "feno", 6.4, 24.0);
        // pátio do entreposto e a carga que sai dele
        coisa(m, "carroca", 40.0, 20.5); coisa(m, "caixote", 36.0, 20.0); coisa(m, "caixote", 36.0, 21.1);
        coisa(m, "barril", 43.5, 22.5); coisa(m, "barril", 44.3, 23.1); coisa(m, "banca", 38.0, 24.5);
        coisa(m, "caixote", 42.0, 25.0); coisa(m, "estaca", 35.0, 26.0);
        // oficina ao lado do forno: bigorna, bancada e lenha
        coisa(m, "bigorna", 25.4, 15.2); coisa(m, "bancada", 26.3, 20.0); coisa(m, "barril", 14.2, 15.0);
        coisa(m, "caixote", 13.6, 19.2); coisa(m, "caixote", 13.6, 20.3);
        // entre o Cadinho e o forno, e ao pé da Velha
        coisa(m, "barril", 13.4, 15.4); coisa(m, "estaca", 35.4, 8.2); coisa(m, "pedras", 36.0, 9.5);
        // sul das casas
        coisa(m, "banco", 22.0, 31.5); coisa(m, "caixote", 8.0, 31.8); coisa(m, "barril", 8.8, 32.3);
        coisa(m, "feno", 32.0, 32.5); coisa(m, "caixote", 36.5, 32.2); coisa(m, "barril", 5.0, 32.0);
        coisa(m, "estaca", 14.0, 32.4); coisa(m, "pedras", 41.0, 32.3); coisa(m, "barril", 44.0, 14.6); coisa(m, "caixote", 44.4, 15.8); coisa(m, "caixote", 43.5, 27.0); coisa(m, "barril", 40.0, 27.6);
        for (double[] l : new double[][] {{13.0, 17.8}, {26.0, 18.2}, {35.0, 18.0}, {19.0, 28.0}, {33.0, 28.0},
                {7.0, 17.6}, {44.0, 28.2}, {10.0, 30.4}})
            coisa(m, "lampiao", l[0], l[1]);

        // ---- pontos
        m.spot("forno", 19.5, 15.9);
        m.spot("cadinho_porta", 8.0, 14.7);
        m.spot("entreposto_porta", 30.5, 14.7);
        m.spot("pratico_porta", 29.5, 25.7);
        m.spot("velha", 37.0, 6.5);
        m.spot("rua", 40.5, 17.0);
        m.spawn("chegada", 24.0, 31.3);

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
