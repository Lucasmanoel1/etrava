package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import java.util.List;
import java.util.Map;

/**
 * Quem joga Mentira, o jogo de dados de blefe (content/games.yaml, D-226).
 *
 * @param npc       quem joga
 * @param when      quando aceita jogar (na taverna, de noite…)
 * @param stakes    apostas que aceita, na moeda do lugar
 * @param purse     quanto aceita perder por dia; passou disso, levanta da mesa
 * @param bluff     0..1: com que frequência aposta no que não tem
 * @param doubt     0..1: quanto desconfia do que o jogador aposta
 * @param loaded    joga com um dado viciado, que cai mais no seis
 * @param clarity   0..1: com que frequência o gesto entrega o blefe
 * @param tell      o gesto que faz quando blefa
 * @param habits    gestos que não querem dizer nada
 * @param lines     falas por momento ({@link #MOMENTOS})
 */
public record GameDef(String npc, JsonNode when, List<Integer> stakes, int purse, double bluff, double doubt,
        boolean loaded, double clarity, String tell, List<String> habits, Map<String, List<String>> lines) {

    /** abre a mesa, aposta, duvida do jogador, ganha ou perde a rodada, ganha ou perde a partida, sem dinheiro, pega trapaça. */
    public static final List<String> MOMENTOS =
            List.of("abre", "aposta", "duvida", "ganha_dado", "perde_dado", "ganhou", "perdeu", "quebrado", "flagrou");

    public Condition condition() { return Rules.condition(when); }
    public List<Integer> stakeList() { return stakes == null ? List.of() : stakes; }
    public List<String> habitList() { return habits == null ? List.of() : habits; }
    public List<String> lines(String momento) { return lines == null ? List.of() : lines.getOrDefault(momento, List.of()); }
}
