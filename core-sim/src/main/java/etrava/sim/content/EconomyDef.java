package etrava.sim.content;

import java.util.Map;

/**
 * Números da economia de rota (content/economy.yaml).
 *
 * @param scarcity marca → k da escassez; ausente = 0 (o preço não reage ao estoque)
 */
public record EconomyDef(Map<String, Double> scarcity) {
    /** O que vale quando o arquivo falta. */
    public static final EconomyDef PADRAO = new EconomyDef(Map.of());

    public Map<String, Double> scarcityMap() { return scarcity != null ? scarcity : Map.of(); }

    /** O k da marca (0 se não declarado). */
    public double k(String marca) { return scarcityMap().getOrDefault(marca, 0.0); }
}
