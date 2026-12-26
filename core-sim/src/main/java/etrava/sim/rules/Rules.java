package etrava.sim.rules;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lê condições e efeitos do formato dos arquivos de conteúdo (e grava efeitos
 * no mesmo formato, para o save). Exemplos:
 * <pre>
 *   when: {knows: {who: player, fact: arvore_voltou}}
 *   when: {all: [{flag: festa}, {not: {opinion: {npc: moleiro, max: -10}}}]}
 *   effects: [{learn: {who: player, fact: arvore_voltou, certainty: claim}}, {opinion: {npc: npc, add: -5}}]
 * </pre>
 * Erros de conteúdo viram {@link IllegalArgumentException} com mensagem clara.
 */
public final class Rules {
    private static final JsonNodeFactory F = JsonNodeFactory.instance;

    private Rules() {}

    // ---------------------------------------------------------------- condições

    /** Nó ausente = sempre verdadeiro. Um objeto com várias chaves exige todas. */
    public static Condition condition(JsonNode n) {
        if (n == null || n.isNull() || n.isMissingNode()) return Condition.ALWAYS;
        if (!n.isObject()) throw new IllegalArgumentException("condição deve ser um objeto: " + n);
        List<Condition> all = new ArrayList<>();
        for (Map.Entry<String, JsonNode> e : n.properties()) all.add(condition(e.getKey(), e.getValue()));
        return all.size() == 1 ? all.get(0) : new Condition.All(all);
    }

    private static Condition condition(String key, JsonNode v) {
        return switch (key) {
            case "all" -> new Condition.All(conditions(v));
            case "any" -> new Condition.Any(conditions(v));
            case "not" -> new Condition.Not(condition(v));
            case "flag" -> v.isTextual() ? new Condition.Flag(v.asText(), true)
                    : new Condition.Flag(text(v, "name"), v.path("value").asBoolean(true));
            case "var" -> new Condition.Var(text(v, "name"), number(v, "min"), number(v, "max"));
            case "varDay" -> new Condition.VarDay(text(v, "name"), v.path("offset").asInt(0));
            case "knows" -> new Condition.Knows(v.path("who").asText("player"), text(v, "fact"));
            case "opinion" -> new Condition.Opinion(v.path("npc").asText("npc"), integer(v, "min"), integer(v, "max"));
            case "time" -> time(v);
            case "weather" -> new Condition.Weather(v.isTextual() ? List.of(v.asText()) : strings(v));
            case "weekday" -> new Condition.Weekday(strings(v));
            case "npc" -> v.has("status") ? new Condition.NpcStatus(text(v, "id"), text(v, "status"))
                    : new Condition.NpcIn(text(v, "id"), text(v, "area"));
            case "arc" -> new Condition.Arc(text(v, "id"), strings(v.get("stage")), optional(v, "outcome"));
            case "prop" -> new Condition.Prop(text(v, "key"), text(v, "state"));
            case "remembers" -> new Condition.Remembers(v.path("npc").asText("npc"), text(v, "type"),
                    optional(v, "subject"));
            case "chance" -> new Condition.Chance(v.asDouble());
            case "roll" -> new Condition.Roll(text(v, "skill"), v.path("base").asDouble(0.4));
            case "has" -> new Condition.Has(optional(v, "item"), v.path("qty").asInt(1), integer(v, "money"));
            case "skill" -> new Condition.Skill(text(v, "name"), number(v, "min"), number(v, "max"));
            case "reputation" -> new Condition.Reputation(text(v, "faction"), integer(v, "min"), integer(v, "max"));
            case "group" -> new Condition.Group(text(v, "id"), integer(v, "min"), integer(v, "max"));
            case "job" -> new Condition.Job(v.isTextual() ? v.asText() : text(v, "id"));
            case "selling" -> new Condition.Selling(v.isTextual() ? v.asText() : text(v, "id"));
            case "here" -> new Condition.Here(v.isTextual() ? v.asText() : text(v, "area"));
            case "location" -> location(v);
            case "knowsPlace" -> new Condition.KnowsPlace(v.isTextual() ? v.asText() : text(v, "id"));
            case "caravan" -> new Condition.Caravan(text(v, "id"), optional(v, "phase"), optional(v, "at"));
            case "companion" -> new Condition.Companion(v.isTextual() ? v.asText() : text(v, "npc"));
            case "afflicted" -> afflicted(v);
            case "knowsPractice" -> new Condition.KnowsPractice(v.isTextual() ? v.asText() : text(v, "id"));
            default -> throw new IllegalArgumentException("condição desconhecida: '" + key + "'");
        };
    }

    /** Campo trocado (from em vez de hourFrom) daria uma condição sempre verdadeira, sem ninguém perceber (D-227). */
    private static Condition time(JsonNode v) {
        for (String campo : (Iterable<String>) v::fieldNames)
            if (!List.of("dayMin", "dayMax", "hourFrom", "hourTo").contains(campo)) throw new IllegalArgumentException("time: campo desconhecido '" + campo + "'");
        return new Condition.Time(integer(v, "dayMin"), integer(v, "dayMax"), number(v, "hourFrom"), number(v, "hourTo"));
    }

    /** {@code {location: pedra_mansa}}, {@code {location: {id: …}}} ou {@code {location: {comarca: …}}}. */
    private static Condition location(JsonNode v) {
        if (v.isTextual()) return new Condition.Location(text(v), null);
        String id = optional(v, "id"), comarca = optional(v, "comarca");
        if ((id == null) == (comarca == null))
            throw new IllegalArgumentException("location precisa de 'id' ou de 'comarca' (só um): " + v);
        return new Condition.Location(id, comarca);
    }

    /** {@code {afflicted: {npc: belmiro, tag: exausto}}} ou {@code {afflicted: {who: player, id: insonia, min: 2}}}. */
    private static Condition afflicted(JsonNode v) {
        String quem = v.has("npc") ? text(v, "npc") : v.path("who").asText("npc");
        String tag = optional(v, "tag"), id = optional(v, "id");
        if ((tag == null) == (id == null))
            throw new IllegalArgumentException("afflicted precisa de 'tag' ou de 'id' (só um): " + v);
        return new Condition.Afflicted(quem, tag, id, number(v, "min"));
    }

    /** {@code {party: {add: vessa}}} ou {@code {party: {remove: vessa}}}: exatamente um dos dois. */
    private static Effect party(JsonNode v) {
        String add = optional(v, "add"), remove = optional(v, "remove");
        if ((add == null) == (remove == null))
            throw new IllegalArgumentException("party precisa de 'add' ou de 'remove' (só um): " + v);
        return new Effect.Party(add != null ? add : remove, add != null);
    }

    private static String text(JsonNode v) {
        if (v.asText().isBlank()) throw new IllegalArgumentException("valor vazio: " + v);
        return v.asText();
    }

    private static List<Condition> conditions(JsonNode array) {
        List<Condition> list = new ArrayList<>();
        for (JsonNode n : array) list.add(condition(n));
        return list;
    }

    // ---------------------------------------------------------------- efeitos

    public static List<Effect> effects(JsonNode array) {
        List<Effect> list = new ArrayList<>();
        if (array == null || array.isNull() || array.isMissingNode()) return list;
        if (!array.isArray()) throw new IllegalArgumentException("efeitos devem ser uma lista: " + array);
        for (JsonNode n : array) list.add(effect(n));
        return list;
    }

    public static Effect effect(JsonNode n) {
        if (!n.isObject() || n.size() != 1)
            throw new IllegalArgumentException("cada efeito deve ser um objeto com uma chave: " + n);
        Map.Entry<String, JsonNode> e = n.properties().iterator().next();
        JsonNode v = e.getValue();
        return switch (e.getKey()) {
            case "setFlag" -> v.isTextual() ? new Effect.SetFlag(v.asText(), true)
                    : new Effect.SetFlag(text(v, "name"), v.path("value").asBoolean(true));
            case "setVar" -> new Effect.SetVar(text(v, "name"), v.path("value").asDouble());
            case "addVar" -> new Effect.AddVar(text(v, "name"), v.path("value").asDouble(1));
            case "setVarDay" -> new Effect.SetVarDay(text(v, "name"), v.path("plusDays").asInt(0));
            case "learn" -> new Effect.Learn(v.path("who").asText("player"), text(v, "fact"),
                    optional(v, "version"), v.path("certainty").asText("claim"));
            case "opinion" -> new Effect.Opinion(v.path("npc").asText("npc"), v.path("add").asInt());
            case "chronicle" -> new Effect.Chronicle(v.path("type").asText("nota"), v.path("ref").asText(""),
                    text(v, "text"));
            case "schedule" -> new Effect.Schedule(v.path("hours").asDouble(), v.path("interrupts").asBoolean(false),
                    effects(v.path("effects")));
            case "setProp" -> new Effect.SetProp(text(v, "key"), text(v, "state"));
            case "arc" -> new Effect.Arc(text(v, "id"), text(v, "to"));
            case "npcStatus" -> new Effect.NpcStatus(text(v, "id"), text(v, "status"));
            case "remember" -> new Effect.Remember(v.path("npc").asText("npc"), text(v, "type"),
                    v.path("subject").asText("player"));
            case "deed" -> new Effect.Deed(v.isTextual() ? v.asText() : text(v, "id"));
            case "give" -> new Effect.Give(optional(v, "item"), v.path("qty").asInt(1), v.path("money").asInt(0));
            case "take" -> new Effect.Take(optional(v, "item"), v.path("qty").asInt(1), v.path("money").asInt(0));
            case "priceMod" -> new Effect.PriceMod(text(v, "tag"), v.path("factor").asDouble(1));
            case "train" -> new Effect.Train(text(v, "skill"), v.path("amount").asDouble(1));
            case "sleep" -> new Effect.Sleep();
            case "pass" -> passar(v);
            case "pawn" -> new Effect.Pawn();
            case "startJob" -> new Effect.StartJob(v.isTextual() ? v.asText() : text(v, "id"));
            case "startTrade" -> new Effect.StartTrade(v.isTextual() ? v.asText() : text(v, "id"));
            case "encounter" -> new Effect.Encounter(v.isTextual() ? v.asText() : text(v, "id"));
            case "npcSchedule" -> new Effect.NpcSchedule(text(v, "npc"), text(v, "set"));
            case "travel" -> new Effect.Travel(text(v, "route"), optional(v, "to"));
            case "party" -> party(v);
            case "group" -> new Effect.Group(text(v, "id"), v.path("add").asInt(0));
            case "irPara" -> new Effect.IrPara(text(v, "npc"), text(v, "ponto"));
            case "olhar" -> new Effect.Olhar(text(v, "npc"), text(v, "alvo"));
            case "esperar" -> new Effect.Esperar(v.isNumber() ? v.asDouble() : v.path("segundos").asDouble());
            case "scene" -> new Effect.Scene(text(v, "id"), text(v, "at"));
            case "afflict" -> new Effect.Afflict(v.path("npc").asText(v.path("who").asText("npc")), text(v, "id"),
                    v.path("qty").asDouble(1));
            case "sustain" -> new Effect.Sustain(v.path("npc").asText(v.path("who").asText("npc")), text(v, "id"),
                    v.path("qty").asDouble(1));
            case "heal" -> new Effect.Heal(v.path("target").asText("chosen"), v.path("amount").asDouble());
            case "practice" -> new Effect.Practice(text(v, "id"), v.path("target").asText("npc"));
            case "learnPractice" -> new Effect.LearnPractice(v.isTextual() ? v.asText() : text(v, "id"));
            default -> throw new IllegalArgumentException("efeito desconhecido: '" + e.getKey() + "'");
        };
    }

    /** {@code {pass: 1}} ou {@code {pass: {hours: 1}}}, até 12 horas. */
    private static Effect passar(JsonNode v) {
        double horas = v.isNumber() ? v.asDouble() : v.path("hours").asDouble();
        if (horas <= 0 || horas > 12) throw new IllegalArgumentException("pass precisa de horas entre 0 e 12: " + v);
        return new Effect.Pass(horas);
    }

    /** Grava um efeito no mesmo formato em que é lido. */
    public static ObjectNode toJson(Effect effect) {
        ObjectNode root = F.objectNode();
        switch (effect) {
            case Effect.SetFlag f -> root.putObject("setFlag").put("name", f.name()).put("value", f.value());
            case Effect.SetVar v -> root.putObject("setVar").put("name", v.name()).put("value", v.value());
            case Effect.AddVar v -> root.putObject("addVar").put("name", v.name()).put("value", v.value());
            case Effect.SetVarDay v -> root.putObject("setVarDay").put("name", v.name()).put("plusDays", v.plusDays());
            case Effect.Learn l -> {
                ObjectNode n = root.putObject("learn").put("who", l.who()).put("fact", l.fact())
                        .put("certainty", l.certainty());
                if (l.version() != null) n.put("version", l.version());
            }
            case Effect.Opinion o -> root.putObject("opinion").put("npc", o.npc()).put("add", o.add());
            case Effect.Chronicle c -> root.putObject("chronicle").put("type", c.type()).put("ref", c.ref())
                    .put("text", c.text());
            case Effect.Schedule s -> {
                ObjectNode n = root.putObject("schedule").put("hours", s.hours()).put("interrupts", s.interrupts());
                ArrayNode list = n.putArray("effects");
                for (Effect inner : s.effects()) list.add(toJson(inner));
            }
            case Effect.SetProp p -> root.putObject("setProp").put("key", p.key()).put("state", p.state());
            case Effect.Arc a -> root.putObject("arc").put("id", a.id()).put("to", a.to());
            case Effect.NpcStatus n -> root.putObject("npcStatus").put("id", n.npc()).put("status", n.status());
            case Effect.Remember r -> root.putObject("remember").put("npc", r.npc()).put("type", r.type())
                    .put("subject", r.subject());
            case Effect.Deed d -> root.putObject("deed").put("id", d.id());
            case Effect.Give g -> root.putObject("give").put("item", g.item()).put("qty", g.qty()).put("money", g.money());
            case Effect.Take t -> root.putObject("take").put("item", t.item()).put("qty", t.qty()).put("money", t.money());
            case Effect.PriceMod p -> root.putObject("priceMod").put("tag", p.tag()).put("factor", p.factor());
            case Effect.Train t -> root.putObject("train").put("skill", t.skill()).put("amount", t.amount());
            case Effect.Sleep sl -> root.put("sleep", true);
            case Effect.Pass p -> root.putObject("pass").put("hours", p.hours());
            case Effect.Pawn p -> root.put("pawn", true);
            case Effect.StartJob j -> root.putObject("startJob").put("id", j.id());
            case Effect.StartTrade t -> root.putObject("startTrade").put("id", t.id());
            case Effect.Encounter en -> root.putObject("encounter").put("id", en.id());
            case Effect.NpcSchedule ns -> root.putObject("npcSchedule").put("npc", ns.npc()).put("set", ns.set());
            case Effect.Group g -> root.putObject("group").put("id", g.id()).put("add", g.add());
            case Effect.Party p -> root.putObject("party").put(p.add() ? "add" : "remove", p.npc());
            case Effect.IrPara x -> root.putObject("irPara").put("npc", x.npc()).put("ponto", x.ponto());
            case Effect.Olhar x -> root.putObject("olhar").put("npc", x.npc()).put("alvo", x.alvo());
            case Effect.Esperar x -> root.putObject("esperar").put("segundos", x.segundos());
            case Effect.Scene x -> root.putObject("scene").put("id", x.id()).put("at", x.at());
            case Effect.Afflict a -> root.putObject("afflict").put("npc", a.owner()).put("id", a.id()).put("qty", a.qty());
            case Effect.Sustain a -> root.putObject("sustain").put("npc", a.owner()).put("id", a.id()).put("qty", a.qty());
            case Effect.Heal h -> root.putObject("heal").put("target", h.target()).put("amount", h.amount());
            case Effect.Practice p -> root.putObject("practice").put("id", p.id()).put("target", p.target());
            case Effect.LearnPractice l -> root.putObject("learnPractice").put("id", l.id());
            case Effect.Travel tr -> {
                ObjectNode n = root.putObject("travel").put("route", tr.route());
                if (tr.to() != null) n.put("to", tr.to());
            }
        }
        return root;
    }

    // ---------------------------------------------------------------- leitura de campos

    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        if (v == null || v.isNull() || v.asText().isBlank())
            throw new IllegalArgumentException("falta o campo '" + field + "' em " + n);
        return v.asText();
    }

    /** Um texto ou uma lista de textos; ausente = lista vazia. */
    private static List<String> strings(JsonNode n) {
        List<String> list = new ArrayList<>();
        if (n == null || n.isNull()) return list;
        if (n.isArray()) n.forEach(x -> list.add(x.asText()));
        else list.add(n.asText());
        return list;
    }

    private static String optional(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v == null || v.isNull() ? null : v.asText();
    }

    private static Double number(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v == null || v.isNull() ? null : v.asDouble();
    }

    private static Integer integer(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v == null || v.isNull() ? null : v.asInt();
    }
}
