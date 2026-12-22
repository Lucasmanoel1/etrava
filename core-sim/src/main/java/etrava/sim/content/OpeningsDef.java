package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import java.util.ArrayList;
import java.util.List;

/**
 * Aberturas de conversa de um NPC (demo, etapa 2; content/openings/&lt;npc&gt;.yaml): a primeira fala de cada
 * contato, para ninguém abrir duas vezes com a mesma frase. Não muda escolhas nem efeitos do diálogo.
 *
 * @param passing quem só passa pela história: pede menos falas e pode ter um ato só
 * @param act1    falas do Ato I (Capítulo I)
 * @param act2    falas do Ato II (do Capítulo II em diante)
 * @param any     falas dos dois atos; é onde ficam as do momento (com condição)
 */
public record OpeningsDef(String npc, boolean passing, List<Line> act1, List<Line> act2, List<Line> any) {
    /** Falas sem condição que cada ato precisa ter. */
    public static final int MINIMO = 20, MINIMO_DE_PASSAGEM = 8;

    /**
     * @param when só entra no baralho enquanto passa (chuva, hora, doença, opinião)
     * @param reply o que o jogador pode responder a esta fala; toma o lugar da despedida do diálogo
     * @param back  a réplica do NPC a essa resposta; null = a conversa acaba na resposta
     * @param only enquanto passa, só as falas marcadas assim valem (quem está de cama não fala do quintal)
     * @param now  dita antes de qualquer outra, uma vez só: a reação a algo que o jogador fez (D-228)
     */
    public record Line(String text, Condition when, boolean only, String reply, String back, boolean now) {
        public boolean free() { return Condition.ALWAYS.equals(when); }
        /** Como o save lembra que esta fala já saiu; mexer no texto faz dela uma fala nova. */
        public String key() { return Integer.toHexString(text.hashCode()); }
    }

    public int minimo() { return passing ? MINIMO_DE_PASSAGEM : MINIMO; }

    /** Ato é capítulo (D-201): 1 no Capítulo I, 2 do II em diante. Sem falas do ato, valem as do outro. */
    public List<Line> lines(int act) {
        List<Line> l = act == 1 ? act1 : act2;
        List<Line> todas = new ArrayList<>(l.isEmpty() ? (act == 1 ? act2 : act1) : l);
        todas.addAll(any);
        return todas;
    }

    public static OpeningsDef parse(JsonNode root) {
        String npc = root.path("npc").asText("");
        if (npc.isBlank()) throw new IllegalArgumentException("aberturas sem 'npc'");
        return new OpeningsDef(npc, root.path("passing").asBoolean(false), lines(root.path("act1"), npc),
                lines(root.path("act2"), npc), lines(root.path("any"), npc));
    }

    private static String opcional(JsonNode n, String campo) {
        String v = n.path(campo).asText("");
        return v.isBlank() ? null : v;
    }

    private static List<Line> lines(JsonNode array, String npc) {
        List<Line> l = new ArrayList<>();
        for (JsonNode n : array) {
            String text = n.isTextual() ? n.asText() : n.path("text").asText("");
            if (text.isBlank()) throw new IllegalArgumentException("abertura sem texto em " + npc);
            l.add(new Line(text, n.isTextual() ? Condition.ALWAYS : Rules.condition(n.get("when")),
                    n.path("only").asBoolean(false), opcional(n, "reply"), opcional(n, "back"), n.path("now").asBoolean(false)));
        }
        return List.copyOf(l);
    }
}
