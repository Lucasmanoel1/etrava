package etrava.client.render;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.sim.content.AreaDef;
import etrava.sim.content.PropDef;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * D-243: os telhados do bairro de baixo, além do muro de uma rua alta ({@code assets/config/telhados.yaml}). Pura
 * apresentação: reaproveita a arte das casas, rebaixada pela altura delas, e é desenhada antes do chão.
 */
final class Telhados {
    private static final Logger LOG = LoggerFactory.getLogger(Telhados.class);

    /** Uma casa: prop, centro da base (m), altura da base em relação à rua (negativa) e claridade. */
    record Casa(String prop, double x, double y, double z, float luz) {}

    /** De trás para a frente. */
    final List<Casa> casas;
    /** Tiles de chão além da borda do mapa; -1 = o de sempre. */
    final int chao;

    private Telhados(List<Casa> casas, int chao) {
        this.casas = casas;
        this.chao = chao;
    }

    static Telhados carregar(Path assetsDir, AreaDef area, Map<String, PropDef> props) {
        Telhados nenhum = new Telhados(List.of(), -1);
        Path file = assetsDir.resolve("config/telhados.yaml");
        if (!Files.exists(file)) return nenhum;
        JsonNode c;
        try {
            c = new ObjectMapper(new YAMLFactory()).readTree(file.toFile()).path(area.id());
        } catch (Exception ex) {
            LOG.warn("telhados.yaml ilegível ({}): rua sem fundo", ex.getMessage());
            return nenhum;
        }
        List<PropDef> tipos = new ArrayList<>();
        for (JsonNode id : c.path("casas")) {
            PropDef d = props.get(id.asText());
            if (d == null) LOG.warn("telhados.yaml: prop desconhecido '{}'", id.asText());
            else tipos.add(d);
        }
        if (tipos.isEmpty()) return nenhum;
        double desce = c.path("desce").asDouble(0), ruas = c.path("ruas").asDouble(2);
        double becoMin = c.path("beco").path(0).asDouble(0.5), becoMax = Math.max(becoMin + 0.01, c.path("beco").path(1).asDouble(1.5));
        float perto = (float) c.path("perto").asDouble(0.6), longe = (float) c.path("longe").asDouble(0.1);
        List<Casa> casas = new ArrayList<>();
        SplittableRandom r = new SplittableRandom(area.id().hashCode());
        for (JsonNode b : c.path("blocos")) {
            double x0 = b.path(0).asDouble(), y0 = b.path(1).asDouble(), x1 = b.path(2).asDouble(), y1 = b.path(3).asDouble();
            int anterior = -1;
            for (double y = y0; y < y1; ) {
                double fundo = 0;
                for (double x = x0 - r.nextDouble() * 5; x < x1; ) {
                    int i = r.nextInt(tipos.size());
                    if (i == anterior) i = (i + 1) % tipos.size(); // duas iguais lado a lado parecem carimbo
                    anterior = i;
                    PropDef d = tipos.get(i);
                    double cx = x + d.width() / 2, cy = y + d.depth() / 2;
                    if (x >= x0) casas.add(new Casa(d.id(), cx, cy, -d.height() - desce, luz(area, cx, cy, perto, longe)));
                    x += d.width() + becoMin + r.nextDouble() * (becoMax - becoMin);
                    fundo = Math.max(fundo, d.depth());
                }
                y += fundo + ruas;
            }
        }
        casas.sort(Comparator.comparingDouble(k -> k.x() + k.y()));
        return new Telhados(casas, c.path("chao").asInt(-1));
    }

    /** Escurece com a distância à borda do mapa. */
    private static float luz(AreaDef area, double x, double y, float perto, float longe) {
        double dx = Math.max(0, Math.max(-x, x - area.width())), dy = Math.max(0, Math.max(-y, y - area.height()));
        double t = Math.min(1, Math.hypot(dx, dy) / 38);
        return (float) (perto + (longe - perto) * Math.pow(t, 0.8));
    }
}
