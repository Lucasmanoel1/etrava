package etrava.sim.api;

/** Vista de um figurante de fluxo (F3-03): só posição e aparência; não tem nome, memória nem fala. */
public interface FiguranteView {
    String id();
    /** ID de manifesto da aparência (personagem.*). */
    String aparencia();
    double x();
    double y();
    boolean andando();
    /** Direção para onde está virado, em radianos no plano do mundo. */
    double direcao();
    /** O que faz parado (atividade da animação), ou "" se só está parado ou andando. */
    String atividade();
}
