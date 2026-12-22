package etrava.client.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.client.render.SceneRenderer.ActorDraw;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.slf4j.LoggerFactory;

/**
 * O trabalho que se ouve (D-218, {@code assets/config/oficios.yaml}): o martelo soa no quadro em que bate, a enxada
 * quando puxa a terra, com o volume da distância. Só apresentação: lê a animação que está na tela.
 */
public final class Oficios {
    /** @param quadro quadro da animação em que soa; {@code chance}: 0..1 por ciclo; {@code alcance} em metros;
     *  {@code serie} e {@code pausa}: segundos batendo e calado (0 = sem pausa) */
    record Regra(String som, int quadro, double chance, float volume, double alcance, double serie, double pausa) {}

    /** Um som pedido neste quadro. */
    public record Toque(String som, float volume, float tom) {}

    private final Map<String, Regra> porAnimacao = new HashMap<>();
    /** Por atividade, só o que muda em relação à regra da animação. */
    private final Map<String, JsonNode> porAtividade = new HashMap<>();
    private final Map<String, Integer> ultimo = new HashMap<>();
    private final Map<String, Double> descanso = new HashMap<>();
    private final Random rnd = new Random();
    private double agora;

    public static Oficios carregar(Path assetsDir) {
        Oficios o = new Oficios();
        Path f = assetsDir.resolve("config/oficios.yaml");
        if (!Files.exists(f)) return o;
        try {
            o.ler(new ObjectMapper(new YAMLFactory()).readTree(f.toFile()));
        } catch (Exception e) {
            LoggerFactory.getLogger(Oficios.class).warn("oficios.yaml ilegível ({}): trabalho sem som", e.getMessage());
            o.porAnimacao.clear();
        }
        return o;
    }

    static Oficios de(String yaml) throws Exception {
        Oficios o = new Oficios();
        o.ler(new ObjectMapper(new YAMLFactory()).readTree(yaml));
        return o;
    }

    private void ler(JsonNode raiz) {
        raiz.path("animacoes").properties().forEach(e -> porAnimacao.put(e.getKey(), junta(e.getValue(), new Regra(null, 0, 1, 0.3f, 14, 0, 0))));
        raiz.path("atividades").properties().forEach(e -> porAtividade.put(e.getKey(), e.getValue()));
    }

    private static Regra junta(JsonNode n, Regra base) {
        return new Regra(n.path("som").asText(base.som()), n.path("quadro").asInt(base.quadro()), n.path("chance").asDouble(base.chance()),
                (float) n.path("volume").asDouble(base.volume()), n.path("alcance").asDouble(base.alcance()),
                n.path("serie").asDouble(base.serie()), n.path("pausa").asDouble(base.pausa()));
    }

    Regra regra(String animacao, String atividade) {
        Regra base = porAnimacao.get(animacao);
        JsonNode n = atividade == null ? null : porAtividade.get(atividade);
        return base == null || n == null ? base : junta(n, base);
    }

    java.util.Set<String> sons() {
        java.util.Set<String> s = new java.util.TreeSet<>();
        porAnimacao.values().forEach(r -> { if (r.som() != null) s.add(r.som()); });
        porAtividade.values().forEach(n -> { if (n.has("som")) s.add(n.path("som").asText()); });
        return s;
    }

    /** Os sons deste quadro. {@code dt}: segundos reais; com o mundo parado o quadro da animação não anda, e nada soa. */
    public List<Toque> passo(List<ActorDraw> quem, double jx, double jy, float dt) {
        agora += dt;
        List<Toque> sai = new ArrayList<>();
        for (ActorDraw a : quem) {
            if (a.id == null || a.moving || a.animAgora == null) continue;
            Regra r = regra(a.animAgora, a.activity);
            if (r == null || r.som() == null) continue;
            Integer antes = ultimo.put(a.id, a.quadroAgora);
            if (antes == null || antes == a.quadroAgora || a.quadroAgora != r.quadro()) continue;
            if (r.pausa() > 0 && (agora + Math.floorMod(a.id.hashCode(), 60)) % (r.serie() + r.pausa()) >= r.serie()) continue;
            double dist = Math.hypot(a.x - jx, a.y - jy);
            float vol = r.volume() * (float) Math.pow(Math.max(0, 1 - dist / r.alcance()), 1.4);
            if (vol < 0.015f || rnd.nextDouble() >= r.chance()) continue;
            if (agora - descanso.getOrDefault(r.som(), -9.0) < 0.18) continue;     // rua cheia não vira metralhadora
            descanso.put(r.som(), agora);
            sai.add(new Toque(r.som(), vol, 1f));
        }
        if (ultimo.size() > 400) ultimo.clear();   // figurantes trocam de id: não acumula
        return sai;
    }
}
