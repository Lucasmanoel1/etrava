package etrava.sim.content;

import java.util.Map;

/**
 * Um aluguel (content/rents.yaml, F4-03): quarto com cama e baú, cobrado a cada {@code period} dias.
 *
 * @param origin    origem a que vale (só ela tem o aluguel)
 * @param landlord  NPC senhorio; null = ninguém (a memória do atraso não vai para ninguém)
 * @param room      área do quarto
 * @param bed       ponto da cama (na área do quarto)
 * @param chest     contêiner do baú (esvaziado no despejo)
 * @param street    contêiner da rua, para onde vai o conteúdo do baú
 * @param price     preço de cada período
 * @param currency  moeda do preço
 * @param period    dias de cada período (padrão 7)
 * @param grace     dias de atraso até o despejo (padrão 3)
 * @param group     grupo que perde reputação no despejo (null = nenhum)
 * @param cronicas  textos de crônica: {@code aviso} e {@code despejo}
 */
public record RentDef(String id, String origin, String landlord, String room, String bed, String chest, String street,
        int price, String currency, int period, int grace, String group, Map<String, String> cronicas) {
    public Map<String, String> cronicas() { return cronicas == null ? Map.of() : cronicas; }
    public int periodOuPadrao() { return period > 0 ? period : 7; }
    public int graceOuPadrao() { return grace > 0 ? grace : 3; }
    public String flagDespejo() { return "despejado." + id; }
}
