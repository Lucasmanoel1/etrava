package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/**
 * Um turno de trabalho com cota (content/shifts.yaml, F4-02).
 *
 * @param job       o trabalho (jobs) que é o turno
 * @param origin    a origem a que o turno vale; null = qualquer
 * @param days      "todos" ou lista de dias da semana (seg, ter, qua, qui, sex, sab, dom); o dia 1 é segunda
 * @param start     hora de início, "HH:MM"
 * @param tolerance horas depois do início em que ainda dá para começar
 * @param quota     produção mínima do turno
 * @param fine      multa por cota não cumprida ou por falta
 * @param currency  moeda da multa
 * @param group     grupo cuja reputação sobe/desce com a cota
 */
public record ShiftDef(String id, String job, String origin, JsonNode days, String start, double tolerance,
        int quota, int fine, String currency, String group) {
    public static final List<String> SEMANA = List.of("seg", "ter", "qua", "qui", "sex", "sab", "dom");

    /** Nome do dia da semana ({@code seg}…{@code dom}); {@code dia} começa em 1 (segunda). */
    public static String nomeDoDia(int dia) { return SEMANA.get(Math.floorMod(dia - 1, 7)); }

    /** É dia de turno? {@code dia} começa em 1 (segunda). */
    public boolean diaDeTurno(int dia) {
        if (todos()) return true;
        String nome = nomeDoDia(dia);
        for (JsonNode d : days) if (nome.equals(d.asText())) return true;
        return false;
    }

    private boolean todos() {
        return days == null || days.isNull() || days.isTextual() && "todos".equals(days.asText());
    }

    public boolean diasValidos() {
        if (todos()) return true;
        if (!days.isArray() || days.isEmpty()) return false;
        for (JsonNode d : days) if (!SEMANA.contains(d.asText())) return false;
        return true;
    }

    public boolean valeParaOrigem(String origem) { return origin == null || origin.equals(origem); }
}
