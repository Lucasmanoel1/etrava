package etrava.client.render;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.LoggerFactory;

/**
 * Copas e mato que balançam (D-217, {@code assets/config/vento.yaml}). O sprite é um só: para balançar, sai em faixas
 * horizontais, cada uma deslocada um número inteiro de pixels de arte em relação à de baixo. Assim o pé fica firme,
 * o topo cede e nenhum pixel é borrado.
 */
final class Vento {
    /** @param forca deslocamento do topo na rajada, em pixels de arte; {@code firme}: fração de baixo que não mexe */
    record Planta(float forca, float firme) {}

    private final Map<String, Planta> plantas = new HashMap<>();
    /** Força do vento agora, 0..1; 0 = tudo parado (opção de detalhes desligada, interiores). */
    float agora;
    float tempo;

    static Vento carregar(Path assetsDir) {
        Vento v = new Vento();
        Path f = assetsDir.resolve("config/vento.yaml");
        if (!Files.exists(f)) return v;
        try {
            JsonNode raiz = new ObjectMapper(new YAMLFactory()).readTree(f.toFile());
            raiz.path("plantas").properties().forEach(e -> v.plantas.put(e.getKey(),
                    new Planta((float) e.getValue().path("forca").asDouble(1), (float) e.getValue().path("firme").asDouble(0.2))));
        } catch (Exception e) {
            LoggerFactory.getLogger(Vento.class).warn("vento.yaml ilegível ({}): nada balança", e.getMessage());
            v.plantas.clear();
        }
        return v;
    }

    Map<String, Planta> plantas() { return plantas; }

    /** Como balança este sprite, ou null. */
    Planta de(String spriteId) { return plantas.get(spriteId); }

    /** Rajadas lentas por soma de senos, iguais para a cena toda (0..1). */
    static float rajada(float t) {
        return (float) Math.max(0, 0.5 + 0.3 * Math.sin(t * 0.21) + 0.2 * Math.sin(t * 0.53 + 1.3));
    }

    /**
     * Quanto o topo cede agora, em pixels de arte (com sinal). A onda atravessa o mapa: vizinhos cedem quase juntos, e
     * o vento empurra mais para um lado do que devolve.
     */
    float topo(Planta p, double x, double y, float fase) {
        if (agora <= 0) return 0;
        double onda = Math.sin(tempo * 1.25 - (x - y) * 0.42 + fase * 1.1);
        return (float) (p.forca() * agora * (0.30 + 0.85 * onda));
    }

    /** Fração da altura (0 = pé, 1 = topo) a partir da qual a faixa anda {@code k} pixels; maior que 1 = não chega lá. */
    static float inicioDaFaixa(Planta p, float topo, int k) {
        float r = (k - 0.5f) / Math.abs(topo);
        return r >= 1 ? 2f : p.firme() + (1 - p.firme()) * (float) Math.pow(r, 0.75);
    }

    /** Desenha a região em faixas. {@code px}: pixels de mundo por pixel de arte. */
    void desenhar(SpriteBatch batch, TextureRegion region, float left, float bottom, float w, float h, int px, Planta p,
            double x, double y, float fase) {
        float topo = p == null ? 0 : topo(p, x, y, fase);
        int passos = Math.round(Math.abs(topo)), lado = topo < 0 ? -1 : 1;
        if (passos == 0) {
            batch.draw(region, left, bottom, w, h);
            return;
        }
        int alt = region.getRegionHeight(), larg = region.getRegionWidth(), de = 0;   // linhas contadas do pé
        for (int k = 0; k <= passos && de < alt; k++) {
            int ate = k == passos ? alt : Math.min(alt, Math.round(alt * inicioDaFaixa(p, topo, k + 1)));
            if (ate <= de) continue;
            batch.draw(region.getTexture(), left + lado * k * px, bottom + de * px, w, (ate - de) * px,
                    region.getRegionX(), region.getRegionY() + alt - ate, larg, ate - de, region.isFlipX(), region.isFlipY());
            de = ate;
        }
    }
}
