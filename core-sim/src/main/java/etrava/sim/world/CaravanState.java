package etrava.sim.world;

import java.util.Map;
import java.util.TreeMap;

/**
 * O que muda numa caravana (save 8, R3-01): em que fase está, onde, em que trecho, e o que leva.
 * Vai para o save; caravana ausente do save começa {@code esperando} no primeiro extremo.
 */
public final class CaravanState {
    public static final String ESPERANDO = "esperando";
    public static final String VIAJANDO = "viajando";
    public static final String PARADA = "parada";
    public static final String PERDIDA = "perdida";

    /** {@code esperando | viajando | parada | perdida}. */
    public String fase = ESPERANDO;
    /**
     * Esperando e parada: onde está. Viajando e perdida: o lugar de onde saiu (o destino é o outro extremo).
     */
    public String lugar;
    /** Viajando: o trecho atual, na ordem em que a rota é andada (0 = o primeiro). */
    public int trecho;
    /** Viajando: horas que faltam no trecho atual. */
    public double horasRestantes;
    /**
     * Quando muda de fase: esperando = tick da partida; parada = tick em que acaba a parada;
     * perdida = tick em que a gente nova volta a esperar. -1 = ainda não calculado.
     */
    public long saiNoTick = -1;
    /** Viajando: marca → fração da carga normal que vai no carro (de 0 a 1). */
    public final Map<String, Double> carga = new TreeMap<>();
    /** Viagens concluídas (chegadas e perdas). */
    public int viagens;
    /** Viagens em que houve assalto (roubada ou perdida). */
    public int roubadas;

    public boolean emFase(String f) { return fase.equals(f); }
}
