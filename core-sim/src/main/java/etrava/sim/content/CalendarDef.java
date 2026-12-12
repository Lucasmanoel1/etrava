package etrava.sim.content;

import java.util.List;

/**
 * Calendário de uma cultura (content/world/calendars.yaml, F6-01): os meses, em ordem, de {@code daysPerMonth}
 * dias cada. O dia 1 do jogo é o primeiro dia do primeiro mês; passado o último mês, o ano recomeça.
 *
 * @param months       nomes dos meses
 * @param daysPerMonth dias por mês (padrão 30)
 */
public record CalendarDef(String id, List<String> months, Integer daysPerMonth) {

    public int diasPorMes() { return daysPerMonth != null ? daysPerMonth : 30; }

    /** Nome do mês do dia de jogo {@code dia} (começa em 1). */
    public String mes(int dia) {
        return months.get(Math.floorMod((dia - 1) / diasPorMes(), months.size()));
    }

    /** Dia do mês (a partir de 1) do dia de jogo {@code dia}. */
    public int diaDoMes(int dia) {
        return Math.floorMod(dia - 1, diasPorMes()) + 1;
    }
}
