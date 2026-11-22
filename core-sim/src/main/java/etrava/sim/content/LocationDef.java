package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;

/**
 * Um lugar nomeado (content/world/locations.yaml): uma ou mais áreas de {@code areas.yaml}
 * apontam para ele pelo campo {@code location}.
 *
 * @param region  região em que o lugar fica
 * @param mapPos  onde o lugar fica no mapa da região, de 0 a 1 em cada eixo
 * @param comarca grupo de lugares vizinhos
 * @param known   {@code start} (conhecido desde o início), {@code debug} (só o console revela; lugar de teste)
 *                ou lista de fatos: saber qualquer um revela o lugar
 */
public record LocationDef(String id, String name, String region, List<Double> mapPos, String comarca,
        JsonNode known) {

    public static final String START = "start", DEBUG = "debug";

    /** Lugar de teste: só o console revela; fica fora da regra das duas fontes (R1-09). */
    public boolean debug() { return known != null && known.isTextual() && DEBUG.equals(known.asText()); }

    /** Conhecido desde o início da partida. */
    public boolean start() { return known != null && known.isTextual() && START.equals(known.asText()); }

    /** Fatos que revelam o lugar; vazio quando o lugar é {@code start} ou não declara nenhum. */
    public List<String> knownFacts() {
        List<String> list = new ArrayList<>();
        if (known == null || known.isNull()) return list;
        if (known.isArray()) known.forEach(n -> list.add(n.asText()));
        else if (known.isTextual() && !START.equals(known.asText()) && !DEBUG.equals(known.asText())) list.add(known.asText());
        return list;
    }

    public String displayName() { return name != null ? name : id; }
}
