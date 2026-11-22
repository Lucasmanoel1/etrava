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
 * Gera o mapa da fatia de Brasa-Velha (R2-06): um quarteirão de 56 x 46 m, rua de escória com pátios
 * de tijolo, seis construções, a Velha com o forno morto ao pé e a paliçada de trilho ao sul.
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
        MapBuilder m = new MapBuilder(56, 46, TERRA); // TERRA vira tile.escoria na gravação
        m.border();
        // pátios de tijolo (LAJOTA vira tile.tijolo): um diante de cada construção
        m.rect(9, 16, 23, 21, LAJOTA);   // forno de todos
        m.rect(24, 15, 35, 20, LAJOTA);  // cadinho
        m.rect(36, 15, 47, 20, LAJOTA);  // entreposto
        m.rect(8, 31, 40, 35, LAJOTA);   // as casas

        // ---- construções (pegadas = content/props/ferrugem_cidade.yaml e tabela do R2)
        predio(m, "bv_forno_de_todos", 16.0, 12.0, 10, 8);
        predio(m, "bv_cadinho", 29.0, 12.0, 8, 6);
        predio(m, "bv_entreposto", 41.0, 12.0, 7, 6);
        predio(m, "bv_casa_pratico", 12.0, 28.0, 5, 5);
        predio(m, "bv_casa_tijolo", 24.0, 28.0, 5, 6);
        predio(m, "bv_casa_tijolo", 36.0, 28.0, 5, 6);
        // a Velha no canto nordeste: a chaminé sobe para fora da rua; o forno morto ao pé dela
        predio(m, "bv_velha", 51.5, 5.5, 4, 4);
        predio(m, "bv_forno_morto", 49.5, 12.0, 6, 5);

        // ---- paliçada de trilho ao sul (objeto simples reaproveitado; a definitiva é do R5)
        for (int x = 4; x < 52; x++) coisa(m, "cerca_x", x + 0.5, 42.5);
        // ---- miudezas
        coisa(m, "barril", 36.2, 17.0);
        coisa(m, "barril", 37.0, 17.4);
        coisa(m, "caixote", 44.6, 17.2);
        coisa(m, "caixote", 44.6, 18.3);
        coisa(m, "bigorna", 22.4, 19.0);
        coisa(m, "banco", 33.5, 36.6);
        for (double[] l : new double[][] {{23.0, 21.5}, {35.5, 21.5}, {16.0, 24.0}, {44.0, 24.0}, {30.0, 33.0}})
            coisa(m, "lampiao", l[0], l[1]);

        // ---- pontos
        m.spot("forno", 16.0, 17.2);
        m.spot("cadinho_porta", 29.0, 15.7);
        m.spot("entreposto_porta", 41.0, 15.7);
        m.spot("pratico_porta", 12.0, 31.1);
        m.spot("velha", 47.5, 6.5);
        m.spot("rua", 28.0, 22.5);
        m.spawn("chegada", 28.0, 38.5);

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
