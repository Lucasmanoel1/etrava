package etrava.sim.content;

import java.util.List;

/**
 * Frases soltas dos figurantes de rua (content/passantes.yaml, etapa 6 da demo): o que um passante responde
 * quando o jogador clica nele. Não abre conversa, não ensina nada, não entra no save.
 *
 * @param id    nome do bloco (só para o validador apontar o lugar)
 * @param areas áreas em que valem
 * @param de    hora em que passam a valer (opcional; sem {@code de} vale o dia todo)
 * @param ate   hora em que deixam de valer (exclusiva); {@code ate <= de} atravessa a meia-noite
 * @param falas as frases, curtas
 */
public record PassanteDef(String id, List<String> areas, Integer de, Integer ate, List<String> falas) {
    public List<String> areaList() { return areas != null ? areas : List.of(); }
    public List<String> falaList() { return falas != null ? falas : List.of(); }

    public boolean vale(String area, int hora) {
        if (!areaList().contains(area)) return false;
        if (de == null || ate == null) return true;
        return de < ate ? hora >= de && hora < ate : hora >= de || hora < ate;
    }
}
