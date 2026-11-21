package etrava.sim.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Números da viagem (content/world/travel.yaml). Campo ausente = o padrão.
 *
 * @param loadFactor          multiplicador da duração com o jogador sobrecarregado
 * @param nightFactor         multiplicador da duração à noite
 * @param awakeHoursLimit     horas acordado na estrada a partir das quais se chega exausto
 * @param exhaustedStaminaCut fração do fôlego máximo perdida até dormir
 */
public record TravelDef(double loadFactor, double nightFactor, double awakeHoursLimit, double exhaustedStaminaCut) {

    public static final TravelDef PADRAO = new TravelDef(1.25, 1.2, 16, 0.3);

    @JsonCreator
    public static TravelDef ler(@JsonProperty("loadFactor") Double loadFactor,
            @JsonProperty("nightFactor") Double nightFactor,
            @JsonProperty("awakeHoursLimit") Double awakeHoursLimit,
            @JsonProperty("exhaustedStaminaCut") Double exhaustedStaminaCut) {
        return new TravelDef(loadFactor != null ? loadFactor : PADRAO.loadFactor,
                nightFactor != null ? nightFactor : PADRAO.nightFactor,
                awakeHoursLimit != null ? awakeHoursLimit : PADRAO.awakeHoursLimit,
                exhaustedStaminaCut != null ? exhaustedStaminaCut : PADRAO.exhaustedStaminaCut);
    }
}
