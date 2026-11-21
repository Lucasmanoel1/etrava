package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Uma rota (content/world/routes.yaml): sequência de trechos entre áreas com saída de viagem.
 *
 * @param open      condição para a rota estar aberta; ausente = sempre
 * @param backwards os trechos valem nos dois sentidos
 */
public record RouteDef(String id, String name, List<Leg> legs, JsonNode open, boolean backwards) {

    /**
     * Um trecho da rota.
     *
     * @param from   "area/ponto" de partida
     * @param to     "area/ponto" de chegada
     * @param hours  duração em horas de jogo, sem fatores
     * @param danger perigo do trecho (content/world/dangers.yaml); ausente = sem perigo
     */
    public record Leg(String from, String to, double hours, String danger) {}

    public List<Leg> legList() { return legs != null ? legs : List.of(); }
}
