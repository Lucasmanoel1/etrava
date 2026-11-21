package etrava.sim.world;

/**
 * Viagem em andamento (save 8, R1-01): a rota, o trecho atual, as horas já andadas nele
 * e o modo ({@code a_pe}, caravana…). Nulo em {@link World#journey} fora de viagem.
 */
public record Journey(String route, int leg, double hoursDone, String mode) {}
