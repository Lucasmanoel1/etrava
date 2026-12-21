package etrava.sim.content;

import java.util.List;

/**
 * O que um custo faz em quem o carrega (content/afflictions.yaml, S1-01). Cada estágio vale a partir de
 * {@code min}; o estágio em vigor é o de maior {@code min} que não passa da quantidade.
 *
 * @param from          o tipo de custo que a origina (sono, calor, memoria, vigor, anos)
 * @param stages        estágios, do mais leve ao mais pesado
 * @param recoversPerDay quanto some por dia (ausente ou 0 = não recupera sozinha)
 */
public record AfflictionDef(String id, String from, List<Stage> stages, Double recoversPerDay) {

    /**
     * @param tag      nome do estágio ({@code cansado}); é o que as condições de fala leem
     * @param schedule conjunto de agenda que o NPC adota (ausente = a agenda não muda)
     * @param work     multiplicador do ganho de trabalho (ausente = 1)
     * @param mood     soma ao humor (ausente = 0)
     * @param lines    arquivo de falas ambiente do estágio (opcional)
     */
    public record Stage(double min, String tag, String schedule, Double work, Integer mood, String lines) {
        public double workFactor() { return work == null ? 1.0 : work; }
        public int moodAdd() { return mood == null ? 0 : mood; }
    }

    public List<Stage> stageList() { return stages == null ? List.of() : stages; }
    public double recovery() { return recoversPerDay == null ? 0 : recoversPerDay; }

    /** Estágio em vigor para a quantidade, ou {@code null} se ainda abaixo do primeiro. */
    public Stage stageFor(double qty) {
        Stage best = null;
        for (Stage s : stageList()) if (s.min() <= qty && (best == null || s.min() >= best.min())) best = s;
        return best;
    }
}
