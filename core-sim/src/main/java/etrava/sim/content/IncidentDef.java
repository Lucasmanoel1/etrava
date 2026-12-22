package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import java.util.List;

/**
 * Um imprevisto no meio do trabalho (content/incidents.yaml, D-226): o serviço para, abre o diálogo {@code id} e
 * segue depois. Cada um acontece uma vez por partida.
 *
 * @param jobs trabalhos em que pode acontecer
 */
public record IncidentDef(String id, List<String> jobs, JsonNode when) {
    public List<String> jobList() { return jobs == null ? List.of() : jobs; }
    public Condition condition() { return Rules.condition(when); }
}
