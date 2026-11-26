package etrava.sim.content;

/**
 * Uma moeda (content/world/currencies.yaml). Cada região diz a sua.
 *
 * @param name   nome no singular ("moeda")
 * @param plural nome no plural ("moedas")
 */
public record CurrencyDef(String id, String name, String plural) {
    public String displayName() { return name != null ? name : id; }
    public String displayPlural() { return plural != null ? plural : displayName(); }
}
