package etrava.sim.rules;

import java.util.List;

/**
 * Condições sobre o estado do mundo (SPEC 4.1). São dados, não script: o
 * validador consegue analisá-las sem executar nada.
 * Em {@code who}/{@code npc}, o valor "npc" significa "o NPC desta conversa".
 */
public sealed interface Condition {
    /** Sempre verdadeira; é o que vale quando o conteúdo não declara condição. */
    Condition ALWAYS = new All(List.of());

    record All(List<Condition> of) implements Condition {}

    record Any(List<Condition> of) implements Condition {}

    record Not(Condition of) implements Condition {}

    record Flag(String name, boolean value) implements Condition {}

    /** Variável numérica dentro de [min, max]; limites ausentes não restringem. */
    record Var(String name, Double min, Double max) implements Condition {}

    /**
     * A variável guarda um dia que ainda vale: {@code var(name) >= dia de hoje + offset} (R3-04: pedágio
     * pago até o dia X). Variável ausente vale 0, então nunca passa.
     */
    record VarDay(String name, int offset) implements Condition {}

    /** Alguém ("player" ou um NPC) conhece o fato, em qualquer versão. */
    record Knows(String who, String fact) implements Condition {}

    /** Opinião do NPC sobre o jogador dentro de [min, max]. */
    record Opinion(String npc, Integer min, Integer max) implements Condition {}

    /** Dia e hora do jogo; a faixa de horas pode atravessar a meia-noite. */
    record Time(Integer dayMin, Integer dayMax, Double hourFrom, Double hourTo) implements Condition {}

    /** O tempo de hoje na região do jogador é um destes (chaves de {@code weather} em world/regions.yaml). */
    record Weather(List<String> kinds) implements Condition {}

    /** Hoje é um destes dias da semana ({@code seg ter qua qui sex sab dom}; o dia 1 é segunda), F6-01. */
    record Weekday(List<String> days) implements Condition {}

    /** O NPC está numa área. */
    record NpcIn(String npc, String area) implements Condition {}

    /** O NPC está presente, fora (away), foi embora (departed) ou morreu (dead). */
    record NpcStatus(String npc, String status) implements Condition {}

    /**
     * Estado de um arco de mundo.
     *
     * @param stages  o arco está num destes estágios (vazio = qualquer)
     * @param outcome o arco terminou com este desfecho (null = não importa)
     */
    record Arc(String id, List<String> stages, String outcome) implements Condition {}

    /** Um objeto do cenário com variantes está neste estado (árvore viva, morta, cortada). */
    record Prop(String key, String state) implements Condition {}

    /** O NPC guarda na memória um acontecimento deste tipo (e, se dito, com este sujeito). */
    record Remembers(String npc, String type, String subject) implements Condition {}

    /** Verdadeira com a probabilidade dada; usa o gerador da simulação. */
    record Chance(double probability) implements Condition {}

    /**
     * Um teste de habilidade (D-226): passa com a chance {@link #chance}. Testar treina. A escolha que leva a um desvio
     * que começa por um teste mostra a habilidade e o tamanho do risco.
     */
    record Roll(String skill, double base) implements Condition {
        public double chance(double valor) { return Math.max(0.05, Math.min(0.95, base + valor / 100 * 0.7)); }
    }

    /** O jogador tem o item (na mochila ou no corpo), na quantidade dada, e/ou ao menos este dinheiro. */
    record Has(String item, int qty, Integer money) implements Condition {}

    /** Habilidade do jogador dentro de [min, max] (RF-180). Escolha de diálogo com esta condição treina a habilidade. */
    record Skill(String name, Double min, Double max) implements Condition {}

    /** Reputação do jogador numa comunidade: média das opiniões dos membros presentes (RF-280). */
    record Reputation(String faction, Integer min, Integer max) implements Condition {}

    /** Reputação guardada do jogador num grupo de content/world/groups.yaml dentro de [min, max] (F4-01). */
    record Group(String id, Integer min, Integer max) implements Condition {}

    /** O trabalho pode começar agora: na janela de horário, com quem o dá disponível, ainda não feito hoje. */
    record Job(String id) implements Condition {}

    /** O comerciante está no ponto de venda dele ({@code at} em merchants.yaml), e não de passagem pela rua. */
    record Selling(String id) implements Condition {}

    /** O jogador está nesta área agora ({@code {here: estrada}}). */
    record Here(String area) implements Condition {}

    /**
     * O jogador está num lugar ({@code {location: {id: pedra_mansa}}}) ou numa comarca
     * ({@code {location: {comarca: pedra_mansa}}}). Um dos dois campos vem preenchido.
     */
    record Location(String id, String comarca) implements Condition {}

    /** A caravana está nesta fase ({@code esperando|viajando|parada|perdida}) e/ou neste lugar; campo nulo não restringe. */
    record Caravan(String id, String phase, String at) implements Condition {}

    /** O jogador conhece o lugar (content/world/locations.yaml): começa conhecido ou sabe um fato de {@code known}. */
    record KnowsPlace(String id) implements Condition {}

    /** O NPC está no grupo do jogador (R4-02): {@code {companion: vessa}}. */
    record Companion(String npc) implements Condition {}

    /**
     * Alguém ("player" ou um NPC) carrega uma aflição (S1-03): ou a de id {@code id} com ao menos {@code min}
     * (padrão: qualquer quantidade acima de 0), ou qualquer aflição que esteja no estágio {@code tag}.
     */
    record Afflicted(String owner, String tag, String id, Double min) implements Condition {}

    /** O jogador conhece a prática (S1-03). */
    record KnowsPractice(String id) implements Condition {}
}
