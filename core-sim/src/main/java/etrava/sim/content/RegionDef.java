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
 * @param weatherByDay clima próprio de um dia da semana ({@code dom: {sol: 0.7, ...}}); os outros dias usam weather (D-236)
 * @param uiPele       pele da interface da região (ui_pele; só dado para o cliente, o core-sim não usa); null = ferrugem (U1)
 */
public record RegionDef(String id, String name, String civilization, String art, String map, String currency,
        String calendar, java.util.Map<String, Double> weather,
        java.util.Map<String, java.util.Map<String, Double>> weatherByDay,
        @com.fasterxml.jackson.annotation.JsonProperty("ui_pele") String uiPele) {
    /** Região com calendário e clima, sem pele da interface. */
    public RegionDef(String id, String name, String civilization, String art, String map, String currency,
            String calendar, java.util.Map<String, Double> weather) {
        this(id, name, civilization, art, map, currency, calendar, weather, null, null);
    }
    /** Região sem calendário nem clima (testes e conteúdo antigo). */
    public RegionDef(String id, String name, String civilization, String art, String map, String currency) {
        this(id, name, civilization, art, map, currency, null, null, null, null);
    }
    /** As chances de tempo do dia (1 = segunda): a tabela do dia da semana, se houver, ou a de sempre. */
    public java.util.Map<String, Double> weatherOn(int dia) {
        var doDia = weatherByDay == null ? null : weatherByDay.get(ShiftDef.nomeDoDia(dia));
        return doDia != null ? doDia : weather;
    }
    public String moedaOuPadrao() { return currency != null ? currency : "cobre"; }
    public String displayName() { return name != null ? name : id; }
}
