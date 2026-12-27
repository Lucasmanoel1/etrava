package etrava.client.render;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** As saídas pela beira de uma área e a profundidade da mata além dela ({@code assets/config/passagens.yaml}). */
public record Passagens(int mata, Map<String, Saida> saidas) {
    private static final Logger LOG = LoggerFactory.getLogger(Passagens.class);

    /** Uma saída pela beira: rumo em metros no mapa e, se houver, onde fica a placa. */
    public record Saida(double rumoX, double rumoY, double[] placa) {
        /** Para que canto da tela o rumo aponta: {@code ne}, {@code se}, {@code so} ou {@code no}. */
        public String canto() {
            if (Math.abs(rumoX) >= Math.abs(rumoY)) return rumoX > 0 ? "se" : "no";
            return rumoY > 0 ? "so" : "ne";
        }
    }

    public static Passagens carregar(Path assetsDir, String areaId) {
        Map<String, Saida> saidas = new HashMap<>();
        int mata = 0;
        Path file = assetsDir.resolve("config/passagens.yaml");
        if (Files.exists(file)) {
            try {
                JsonNode c = new ObjectMapper(new YAMLFactory()).readTree(file.toFile()).path(areaId);
                mata = c.path("mata").asInt(0);
                for (var e : c.path("saidas").properties()) {
                    JsonNode s = e.getValue(), p = s.path("placa");
                    saidas.put(e.getKey(), new Saida(s.path("rumo").path(0).asDouble(), s.path("rumo").path(1).asDouble(),
                            p.isArray() ? new double[] {p.path(0).asDouble(), p.path(1).asDouble()} : null));
                }
            } catch (Exception ex) {
                LOG.warn("passagens.yaml ilegível ({}): saídas sem placa nem mata funda", ex.getMessage());
            }
        }
        return new Passagens(mata, saidas);
    }
}
