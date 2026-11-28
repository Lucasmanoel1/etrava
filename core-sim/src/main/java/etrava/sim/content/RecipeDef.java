package etrava.sim.content;

import java.util.List;

/**
 * Uma receita de oficina (content/recipes.yaml, F4-05): materiais viram uma peça na bancada, com horas e Ofício.
 *
 * @param out   o que sai
 * @param in    o que se gasta
 * @param hours horas de trabalho (padrão 1)
 * @param skill habilidade exigida (padrão {@code oficio})
 * @param min   valor mínimo da habilidade (padrão 15)
 * @param at    onde se faz: {@code bancada} ou ausente = em qualquer lugar
 */
public record RecipeDef(String id, Stack out, List<Stack> in, Double hours, String skill, Integer min, String at) {

    /** Item e quantidade. */
    public record Stack(String item, Integer qty) {
        public int amount() { return qty == null ? 1 : qty; }
    }

    public List<Stack> inList() { return in == null ? List.of() : in; }
    public double hoursOrDefault() { return hours == null ? 1.0 : hours; }
    public String skillId() { return skill == null ? "oficio" : skill; }
    public int minSkill() { return min == null ? 15 : min; }
    public boolean needsBench() { return "bancada".equals(at); }
}
