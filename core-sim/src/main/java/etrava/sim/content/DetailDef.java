package etrava.sim.content;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Uma coisa do mapa que se examina (RF-009, D-227): poço, lápide, porta, bota largada. O texto muda com o mundo e,
 * para quem observa bem, há uma segunda camada (RF-184). Sem {@code see} é só um enfeite no chão.
 * <p>
 * Vira um diálogo narrado comum ({@link #conversa()}), então pode ter escolhas, testes e efeitos.
 *
 * @param area onde está
 * @param at   um ponto do mapa ou [x, y] em metros
 * @param prop objeto posto ali (content/props), ou null se o mapa já o tem
 * @param reach de quão perto se examina, em metros
 * @param wide coisa grande (cama): o clique vale até esta distância do ponto, em metros no chão (D-231)
 * @param see  o que se vê: vale o primeiro cujo {@code when} passa. Cada um: when, text, effects (só na primeira vez), choices, goto
 * @param deep a segunda camada: min (Observação), when, text, effects (só na primeira vez), choices, goto
 * @param nodes outros nós, no formato dos diálogos
 */
public record DetailDef(String id, String area, JsonNode at, String name, String prop, Double reach, Double wide,
        JsonNode see, JsonNode deep, JsonNode nodes) {

    /** Marca "já examinou" e prefixo do id do diálogo. */
    public static final String VISTO = "visto.", DIALOGO = "det_";
    private static final double ALCANCE = 1.7, TREINO = 0.5;
    private static final JsonNodeFactory F = JsonNodeFactory.instance;

    @JsonIgnore public boolean examinavel() { return see != null && !see.isEmpty(); }
    @JsonIgnore public double alcance() { return reach != null ? reach : ALCANCE; }
    @JsonIgnore public String dialogo() { return DIALOGO + id; }
    @JsonIgnore public String marca() { return VISTO + id; }

    /** Onde está, em metros; null se o ponto não existe na área. */
    public double[] ponto(AreaDef a) {
        if (at == null || a == null) return null;
        if (at.isArray()) return at.size() == 2 ? new double[] {at.get(0).asDouble(), at.get(1).asDouble()} : null;
        var p = a.spots().get(at.asText());
        return p == null ? null : new double[] {p.x(), p.y()};
    }

    /** Monta o diálogo narrado. {@code pista}: o que se lê quando há mais ali do que se consegue ver. */
    DialogueDef conversa(String pista) {
        ObjectNode raiz = F.objectNode(), nos = raiz.putObject("nodes");
        raiz.put("id", dialogo());
        ArrayNode start = raiz.putArray("start");
        double min = deep == null ? 0 : deep.path("min").asDouble(0);
        for (int i = 0; i < see.size(); i++) {
            JsonNode v = see.get(i);
            String no = "v" + i, marca = marca() + "." + i;
            ArrayNode primeira = F.arrayNode();
            primeira.add(marcar(marca));
            primeira.add(marcar(marca()));
            primeira.addObject().putObject("train").put("skill", "observacao").put("amount", TREINO);
            v.path("effects").forEach(primeira::add);
            inicio(start, e(v.get("when"), nao(marca)), no + "_novo");
            inicio(start, v.get("when"), no);
            boolean fundo = deep != null && !v.has("choices") && !v.has("goto");
            nos.set(no + "_novo", desvio(primeira, no));
            if (fundo) {
                ObjectNode d = desvio(null, null);
                ArrayNode b = (ArrayNode) d.get("branch");
                ObjectNode ve = F.objectNode();
                ve.putObject("skill").put("name", "observacao").put("min", min);
                if (deep.has("when")) { // há mais ali, mas só às vezes: sem a condição, nem pista
                    ObjectNode n = F.objectNode();
                    n.set("not", deep.get("when"));
                    inicio(b, n, no + "_raso");
                    nos.set(no + "_raso", texto(v, v.path("text").asText(), null));
                }
                inicio(b, ve, no + "_ve");
                inicio(b, null, no + "_pista");
                nos.set(no, d);
                nos.set(no + "_ve", texto(v, v.path("text").asText(), "fundo"));
                nos.set(no + "_pista", texto(v, v.path("text").asText() + " " + pista, null));
            } else {
                nos.set(no, texto(v, v.path("text").asText(), null));
            }
        }
        if (deep != null) {
            String marca = marca() + ".fundo";
            ArrayNode primeira = F.arrayNode();
            primeira.add(marcar(marca));
            deep.path("effects").forEach(primeira::add);
            ObjectNode d = desvio(null, null);
            inicio((ArrayNode) d.get("branch"), nao(marca), "fundo_novo");
            inicio((ArrayNode) d.get("branch"), null, "fundo_texto");
            nos.set("fundo", d);
            nos.set("fundo_novo", desvio(primeira, "fundo_texto"));
            nos.set("fundo_texto", texto(deep, deep.path("text").asText(), null));
        }
        if (nodes != null) nodes.properties().forEach(n -> nos.set(n.getKey(), n.getValue()));
        return DialogueDef.parse(raiz);
    }

    private static ObjectNode texto(JsonNode de, String texto, String segue) {
        ObjectNode n = F.objectNode().put("text", texto);
        if (de.has("choices")) n.set("choices", de.get("choices"));
        if (segue != null) n.put("goto", segue);
        else if (de.has("goto")) n.set("goto", de.get("goto"));
        return n;
    }

    private static ObjectNode desvio(ArrayNode efeitos, String para) {
        ObjectNode n = F.objectNode();
        if (efeitos != null) n.set("effects", efeitos);
        ArrayNode b = n.putArray("branch");
        if (para != null) inicio(b, null, para);
        return n;
    }

    private static void inicio(ArrayNode em, JsonNode quando, String para) {
        ObjectNode s = em.addObject();
        if (quando != null) s.set("when", quando);
        s.put("goto", para);
    }

    private static ObjectNode marcar(String marca) { return F.objectNode().put("setFlag", marca); }

    private static ObjectNode nao(String marca) {
        ObjectNode n = F.objectNode();
        n.putObject("not").put("flag", marca);
        return n;
    }

    private static JsonNode e(JsonNode a, ObjectNode b) {
        if (a == null) return b;
        ObjectNode n = F.objectNode();
        n.putArray("all").add(a).add(b);
        return n;
    }
}
