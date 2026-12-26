package etrava.sim.api;

import java.util.List;

/** O que a tela de diálogo precisa mostrar. */
public interface DialogueView {
    /** Uma escolha visível. {@code tag} é o rótulo entre colchetes (ex.: "Lábia"), ou null. */
    record Choice(String text, String tag) {}

    /** Uma fala já dita nesta conversa. */
    record Line(String speaker, String text) {}

    String npcId();
    String npcName();
    /** ID do asset de retrato do NPC. */
    String portrait();
    String speakerName();
    String text();
    List<Choice> choices();
    /** Sem escolhas: a conversa segue (ou termina) quando o jogador avança. */
    boolean canContinue();
    List<Line> history();

    /** Cena de grupo (F4-06): o mundo segue andando e a conversa avança por tempo; sem tela cheia. */
    default boolean cena() { return false; }
    /** Id de quem fala agora (o balão fica sobre ele); null se não se sabe. */
    default String speakerId() { return null; }
    /** Posição de quem fala agora, na área carregada (vale quando {@link #speakerId()} não é null). */
    default double speakerX() { return 0; }
    default double speakerY() { return 0; }
    /** Segundos que faltam para a cena seguir sozinha (fala, pausa ou prazo da escolha); 0 = espera o jogador. */
    default double segundosRestantes() { return 0; }
    /** A mesa de dados aberta nesta conversa (D-226), ou null. */
    default GameView jogo() { return null; }
    /** Quem atende está num balcão (penhor): só valem as opções dele, sem perguntas do caderno. */
    default boolean balcao() { return false; }
    /** Imprevisto do trabalho: quem conta é o narrador, e não há o que perguntar a ele. */
    default boolean narrada() { return false; }
}
