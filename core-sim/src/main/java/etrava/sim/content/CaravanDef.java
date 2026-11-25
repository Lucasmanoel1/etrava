package etrava.sim.content;

import java.util.List;

/**
 * Uma caravana (content/world/caravans.yaml): vai e volta entre dois lugares por uma rota,
 * levando carga para os comerciantes e gente para os lugares.
 *
 * @param owner   comunidade dona da caravana
 * @param route   rota de viagem (content/world/routes.yaml); {@code ends[0]} é o começo dela
 * @param ends    os dois extremos (IDs de lugar)
 * @param members NPCs que viajam com ela
 * @param guards  quantos guardas protegem (reduzem o risco de assalto)
 * @param cargo   o que leva para cada extremo
 * @param risk    perigo da estrada e chance-base de assalto por viagem
 * @param join    como o jogador pode ir junto
 */
public record CaravanDef(String id, String name, String owner, String route, List<String> ends,
        Cycle cycle, List<String> members, int guards, List<Cargo> cargo, Risk risk, Join join) {

    /** @param firstDay dia da primeira partida; @param departHour hora dela; @param stayHours quanto fica parada ao chegar */
    public record Cycle(int firstDay, int departHour, int stayHours) {}

    /**
     * @param to lugar de destino; @param merchant comerciante que recebe; @param tags marcas da carga;
     * @param intact efeitos aplicados quando a carga chega inteira a {@code to} (sem assalto; R6, ex.: {@code addVar sal_chegou_inteiro})
     */
    public record Cargo(String to, String merchant, List<String> tags, com.fasterxml.jackson.databind.JsonNode intact) {
        public Cargo(String to, String merchant, List<String> tags) { this(to, merchant, tags, null); }
        public List<String> tagList() { return tags != null ? tags : List.of(); }
        public List<etrava.sim.rules.Effect> intactEffects() { return etrava.sim.rules.Rules.effects(intact); }
    }

    /** @param danger perigo de estrada; @param perTrip chance-base de assalto por viagem, de 0 a 1 */
    public record Risk(String danger, double perTrip) {}

    /** @param fare preço da passagem; @param job trabalho que paga a passagem */
    public record Join(int fare, String job) {}

    public String displayName() { return name != null ? name : id; }
    public List<String> endList() { return ends != null ? ends : List.of(); }
    public List<String> memberList() { return members != null ? members : List.of(); }
    public List<Cargo> cargoList() { return cargo != null ? cargo : List.of(); }

    /** A carga que vai para este lugar, ou null. */
    public Cargo cargoFor(String lugar) {
        for (Cargo c : cargoList()) if (c.to() != null && c.to().equals(lugar)) return c;
        return null;
    }
}
