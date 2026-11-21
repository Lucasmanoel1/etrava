package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Um perigo de estrada (content/world/dangers.yaml).
 *
 * @param perHour     chance de encontro por hora de viagem
 * @param nightFactor multiplicador da chance à noite
 * @param encounters  encontros possíveis (content/encounters.yaml)
 * @param protectedBy o que reduz o risco (variável e fator)
 * @param place       área onde o encontro acontece
 */
public record DangerDef(String id, double perHour, double nightFactor, List<String> encounters,
        JsonNode protectedBy, String place) {
    public List<String> encounterList() { return encounters != null ? encounters : List.of(); }
}
