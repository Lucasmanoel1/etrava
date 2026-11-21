package etrava.sim.content;

/**
 * Uma região do mundo (content/world/regions.yaml): o mapa grande onde ficam os lugares.
 *
 * @param civilization civilização a que a região pertence
 * @param art          conjunto de arte da região
 * @param map          ID do asset da ilustração do mapa da região
 */
public record RegionDef(String id, String name, String civilization, String art, String map) {
    public String displayName() { return name != null ? name : id; }
}
