package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Rules;
import java.util.List;

/**
 * Frases soltas dos figurantes de rua (content/passantes.yaml, D-207 e D-240): o que um passante responde
 * quando o jogador clica nele. Não abre conversa, não ensina nada, não entra no save.
 *
 * @param id      nome do bloco (só para o validador apontar o lugar)
 * @param areas   áreas em que valem
 * @param de      hora em que passam a valer (opcional; sem {@code de} vale o dia todo)
 * @param ate     hora em que deixam de valer (exclusiva); {@code ate <= de} atravessa a meia-noite
 * @param quem    tipos de figura que dizem (basta um; figuras.yaml); ausente = qualquer adulto
 * @param when    condição do mundo ou do jogador (opcional; sem sorteio nem teste)
 * @param vez     1 (padrão) no primeiro clique na mesma pessoa, 2 no segundo, 3 daí em diante
 * @param plateia quem diz não é o incomodado, é alguém ao lado, vendo o jogador insistir
 * @param falas   as frases, curtas
 * @param solto   dita sem clique, por quem o jogador passa perto (D-259)
 */
public record PassanteDef(String id, List<String> areas, Integer de, Integer ate, List<String> quem, JsonNode when,
        Integer vez, boolean plateia, List<String> falas, boolean solto) {
    public static final int VEZES = 3;

    public List<String> areaList() { return areas != null ? areas : List.of(); }
    public List<String> falaList() { return falas != null ? falas : List.of(); }
    public List<String> quemList() { return quem != null ? quem : List.of(); }
    public int daVez() { return vez != null ? vez : 1; }
    public Condition condition() { return Rules.condition(when); }
    /** Fala de quem é, de onde se vem ou do que se fez: vale mais que a conversa de qualquer um. */
    public boolean particular() { return when != null || !quemList().isEmpty(); }

    public boolean vale(String area, int hora) {
        if (!areaList().contains(area)) return false;
        if (de == null || ate == null) return true;
        return de < ate ? hora >= de && hora < ate : hora >= de || hora < ate;
    }

    public boolean serve(List<String> tipos) {
        if (tipos.contains(FiguraDef.JOVEM)) return quemList().contains(FiguraDef.JOVEM);
        return quemList().isEmpty() || quemList().stream().anyMatch(tipos::contains);
    }
}
