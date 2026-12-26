package etrava.sim.rules;

import java.util.List;

/**
 * Efeitos sobre o estado do mundo (SPEC 4.1). O vocabulário cresce com os
 * sistemas; cada tipo novo precisa de leitura/escrita em {@link Rules}.
 * Em {@code who}/{@code npc}, o valor "npc" significa "o NPC desta conversa".
 */
public sealed interface Effect {
    record SetFlag(String name, boolean value) implements Effect {}

    record SetVar(String name, double value) implements Effect {}

    record AddVar(String name, double value) implements Effect {}

    /** Grava na variável o dia de hoje mais {@code plusDays} (R3-04: "pago até daqui a D dias"). */
    record SetVarDay(String name, int plusDays) implements Effect {}

    /**
     * Alguém passa a conhecer um fato.
     *
     * @param who       "player" ou um NPC
     * @param version   versão do fato; null = a primeira
     * @param certainty rumor | claim | witnessed | read | verified
     */
    record Learn(String who, String fact, String version, String certainty) implements Effect {}

    /** Muda a opinião de um NPC sobre o jogador. */
    record Opinion(String npc, int add) implements Effect {}

    /** Escreve uma linha na crônica do mundo. */
    record Chronicle(String type, String ref, String text) implements Effect {}

    /** Agenda outros efeitos para daqui a algumas horas de jogo (consequência tardia, RF-162). */
    record Schedule(double hours, boolean interrupts, List<Effect> effects) implements Effect {}

    /** Troca a variante de um objeto do cenário (RF-043). */
    record SetProp(String key, String state) implements Effect {}

    /** Leva um arco de mundo direto para um estágio. */
    record Arc(String id, String to) implements Effect {}

    /** Muda a situação de um NPC: present | away | departed | dead (RF-087). */
    record NpcStatus(String npc, String status) implements Effect {}

    /** O NPC guarda um acontecimento na memória (RF-084). */
    record Remember(String npc, String type, String subject) implements Effect {}

    /** O jogador comete um ato (content/deeds.yaml); só pesa para quem viu ou ficou sabendo (RF-089, RF-281). */
    record Deed(String id) implements Effect {}

    /** O jogador recebe um item (item != null) e/ou dinheiro. */
    record Give(String item, int qty, int money) implements Effect {}

    /** O jogador perde um item e/ou dinheiro (só até o que tem). */
    record Take(String item, int qty, int money) implements Effect {}

    /** Multiplica o modificador de preço dos itens com esta categoria ou marca (RF-263; E2 → sal). */
    record PriceMod(String tag, double factor) implements Effect {}

    /** Treina uma habilidade do jogador; o ganho real diminui conforme ela sobe (RF-182). */
    record Train(String skill, double amount) implements Effect {}

    /** Começa um trabalho de content/jobs.yaml assim que a conversa acabar. */
    record StartJob(String id) implements Effect {}
    /** Dormir até de manhã (D-231): começa quando a conversa ou o exame fechar. */
    record Sleep() implements Effect {}

    /** Passam estas horas, com o mundo andando, assim que a conversa fechar: banho, espetáculo, corte de cabelo (D-242). */
    record Pass(double hours) implements Effect {}

    /** Abre o balcão de penhores com o NPC desta conversa ({@link etrava.sim.economy.Penhor}, D-242). */
    record Pawn() implements Effect {}

    /** Abre o comércio de content/merchants.yaml assim que a conversa acabar. */
    record StartTrade(String id) implements Effect {}

    /** Inicia um encontro de content/encounters.yaml (RF-102, "iniciar combate"), se o jogador estiver na área dele. */
    record Encounter(String id) implements Effect {}

    /** Troca o conjunto de agenda em vigor de um NPC ({@code schedules:} do NPC; {@code padrao} = a lista {@code schedule:}). */
    record NpcSchedule(String npc, String set) implements Effect {}

    /** Põe o jogador em viagem por uma rota de content/world/routes.yaml, rumo ao lugar {@code to} (null = o fim da rota). */
    record Travel(String route, String to) implements Effect {}

    /** Soma à reputação guardada do jogador num grupo (F4-01); o valor fica entre −100 e 100. */
    record Group(String id, int add) implements Effect {}

    /** O NPC entra ({@code add}) ou sai do grupo do jogador (R4-02); só muda {@code party}/{@code allies}. */
    record Party(String npc, boolean add) implements Effect {}

    /** Encenação (F4-06): o NPC anda até o ponto da área da cena. Só vale dentro de uma cena. */
    record IrPara(String npc, String ponto) implements Effect {}

    /** Encenação (F4-06): o NPC vira o rosto para outro NPC, para {@code player} ou para um ponto da área. */
    record Olhar(String npc, String alvo) implements Effect {}

    /** Encenação (F4-06): a fala do nó dura mais estes segundos antes de a cena seguir sozinha. */
    record Esperar(double segundos) implements Effect {}

    /**
     * Cena de grupo (F4-06): abre o diálogo {@code id} se o jogador está na área {@code at}; senão roda por inteiro
     * sem ele (só efeitos e crônica, sem tela).
     */
    record Scene(String id, String at) implements Effect {}

    /** Soma {@code qty} à aflição de alguém ("player", um NPC ou "npc"); a quantidade nunca fica abaixo de 0 (S1-03). */
    record Afflict(String owner, String id, double qty) implements Effect {}

    /** Mantém a aflição de alguém em pelo menos {@code qty}: a causa continua lá e o descanso não basta (S2). */
    record Sustain(String owner, String id, double qty) implements Effect {}

    /** Cura vida (S1-03). {@code target}: "player", "npc"/"chosen" (o NPC da conversa ou o alvo da prática). */
    record Heal(String target, double amount) implements Effect {}

    /** O jogador pratica uma prática inteira, com custo (S1-03); {@code target} = alvo ("npc", um NPC ou "player"). */
    record Practice(String id, String target) implements Effect {}

    /** O jogador passa a conhecer uma prática (S1-03). */
    record LearnPractice(String id) implements Effect {}
}
