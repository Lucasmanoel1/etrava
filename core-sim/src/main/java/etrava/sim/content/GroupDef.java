package etrava.sim.content;

import java.util.Map;

/**
 * Um grupo com reputação guardada (content/world/groups.yaml, F4-01).
 *
 * @param region   região a que pertence
 * @param name     nome mostrado
 * @param start    valor inicial (−100..100)
 * @param cronicas texto da crônica por limiar com sinal ("25", "50", "-25", "-50"); ausente = sem crônica
 */
public record GroupDef(String id, String region, String name, int start, Map<String, String> cronicas) {
    public Map<String, String> cronicas() { return cronicas == null ? Map.of() : cronicas; }
}
