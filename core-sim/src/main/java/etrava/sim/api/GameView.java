package etrava.sim.api;

import java.util.List;

/** A mesa de Mentira, para a tela (D-226). */
public interface GameView {
    /** Os dados do jogador nesta rodada. */
    List<Integer> mine();
    /** Os dados do outro; valor 0 = ainda embaixo do copo. */
    List<Integer> theirs();
    /** A aposta na mesa: há pelo menos {@code bidCount} dados com a face {@code bidFace}; 0 = ninguém apostou ainda. */
    int bidCount();
    int bidFace();
    /** A aposta na mesa é do jogador? */
    boolean bidMine();
    /** O que vale a partida; 0 = ainda escolhendo. */
    int stake();
    /** O que cada escolha visível é: "3x4" para uma aposta, ou null para as outras. */
    List<int[]> bids();
    /** O gesto do outro ao apostar, ou null. */
    String gesture();
}
