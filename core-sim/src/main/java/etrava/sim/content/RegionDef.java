package etrava.sim.content;

/**
 * Uma região do mundo (content/world/regions.yaml): o mapa grande onde ficam os lugares.
 *
 * @param civilization civilização a que a região pertence
 * @param art          conjunto de arte da região
 * @param map          ID do asset da ilustração do mapa da região
 * @param currency     moeda da região (id de currencies.yaml; padrão cobre)
 */
public record RegionDef(String id, String name, String civilization, String art, String map, String currency) {
    public String moedaOuPadrao() { return currency != null ? currency : "cobre"; }
    public String displayName() { return name != null ? name : id; }
}
