package etrava.sim.content;

/**
 * Uma região do mundo (content/world/regions.yaml): o mapa grande onde ficam os lugares.
 *
 * @param civilization civilização a que a região pertence
 * @param art          conjunto de arte da região
 * @param map          ID do asset da ilustração do mapa da região
 * @param currency     moeda da região (id de currencies.yaml; padrão cobre)
 * @param calendar     cultura cujo calendário nomeia os meses (id de world/calendars.yaml); null = sem mês nomeado (F6-01)
 * @param weather      clima: chance por tipo de tempo, na ordem do arquivo (soma 1); null = sem clima (F6-01)
 */
public record RegionDef(String id, String name, String civilization, String art, String map, String currency,
        String calendar, java.util.Map<String, Double> weather) {
    /** Região sem calendário nem clima (testes e conteúdo antigo). */
    public RegionDef(String id, String name, String civilization, String art, String map, String currency) {
        this(id, name, civilization, art, map, currency, null, null);
    }
    public String moedaOuPadrao() { return currency != null ? currency : "cobre"; }
    public String displayName() { return name != null ? name : id; }
}
