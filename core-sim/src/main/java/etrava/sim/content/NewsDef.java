package etrava.sim.content;

import java.util.List;

/**
 * Uma linha do correio entre regiões (content/world/news.yaml, ARQUITETURA §7.4).
 *
 * @param from     região de origem: onde um NPC aprende o fato
 * @param to       região de destino: onde um portador o recebe
 * @param days     atraso sorteado em dias, {@code [min, max]}
 * @param carriers portadores no destino, por ordem de preferência
 * @param spread   o que viaja: só {@code wide} (fato com {@code spread: wide})
 */
public record NewsDef(String from, String to, List<Integer> days, List<String> carriers, String spread) {
    public String id() { return from + "->" + to; }

    public List<String> carrierList() { return carriers != null ? carriers : List.of(); }

    public int minDays() { return days != null && !days.isEmpty() ? days.get(0) : 0; }

    public int maxDays() { return days != null && days.size() > 1 ? Math.max(days.get(1), minDays()) : minDays(); }
}
