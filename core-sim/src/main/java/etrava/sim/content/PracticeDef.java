package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Uma prática do sobrenatural (content/practices.yaml, S1-01): poucas, caras, lentas e sociais.
 * O custo nunca some: {@code cost.bearer} diz onde cai. Nenhuma prática pesa em luta.
 *
 * @param needs    o que a prática exige (item e/ou habilidade); ausente = nada
 * @param time     horas de relógio que ela gasta (padrão 1)
 * @param does     lista de efeitos de regra (mesmo formato dos diálogos), lida por {@code Rules.effects}
 * @param cost     o custo
 * @param about    o que o caderno diz dela (o que se viu fazer, nunca como o mundo funciona)
 * @param redirect como o custo muda de dono com um objeto de transferência; ausente = não redireciona
 */
public record PracticeDef(String id, String name, String culture, String layer, Needs needs, Double time,
        JsonNode does, Cost cost, Redirect redirect, String about) {

    /** Tipos de custo aceitos. */
    public static final java.util.List<String> KINDS = java.util.List.of("sono", "calor", "memoria", "vigor", "anos");
    /** Onde o custo cai. */
    public static final java.util.List<String> BEARERS = java.util.List.of("caster", "target", "bystanders", "redirected");

    /** @param when condição do mundo para poder fazer (lugar, o que ainda falta achar); ausente = sempre. */
    public record Needs(String item, Integer qty, SkillNeed skill, JsonNode when) {
        public int itemQty() { return qty == null ? 1 : qty; }
        public etrava.sim.rules.Condition condition() { return etrava.sim.rules.Rules.condition(when); }
    }

    public record SkillNeed(String name, Double min) {}

    /** @param kind sono|calor|memoria|vigor|anos; @param amount unidades; @param bearer onde cai. */
    public record Cost(String kind, Double amount, String bearer) {}

    /** @param with objeto de transferência; @param to nearest|chosen|location:&lt;id&gt;; @param leak parte que volta a quem fez. */
    public record Redirect(With with, String to, Double leak) {
        public double leakOrZero() { return leak == null ? 0 : leak; }
    }

    public record With(String item) {}

    /** Os efeitos de {@code does}, lidos. */
    public java.util.List<etrava.sim.rules.Effect> effects() { return etrava.sim.rules.Rules.effects(does); }

    public double hours() { return time == null ? 1.0 : time; }
    public String displayName() { return name != null ? name : id; }
}
