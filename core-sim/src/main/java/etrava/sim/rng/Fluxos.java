package etrava.sim.rng;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Fluxos de sorteio nomeados: um gerador por nome, derivado da semente do mundo.
 * Assim, um sistema novo que sorteia não muda o resultado dos outros.
 */
public final class Fluxos {
    private final long sementeDoMundo;
    private final Map<String, SplitMix64> fluxos = new TreeMap<>();

    public Fluxos(long sementeDoMundo) {
        this.sementeDoMundo = sementeDoMundo;
    }

    /** Nome do fluxo único dos saves antigos (esquema 6 e anteriores). */
    public static final String LEGADO = "legado";

    /**
     * O fluxo do nome; criado na primeira vez com semente = mix(semente do mundo, fnv1a64(nome)).
     * Modo legado: se existe o fluxo {@value #LEGADO} (save migrado do esquema 6), todo nome ainda não
     * criado devolve esse mesmo gerador, como era antes dos fluxos separados. O modo é só a presença do
     * fluxo, então sobrevive a salvar e carregar.
     */
    public SplitMix64 de(String nome) {
        SplitMix64 f = fluxos.get(nome);
        if (f != null) return f;
        SplitMix64 legado = fluxos.get(LEGADO);
        if (legado != null) return legado;
        return criar(nome);
    }

    private SplitMix64 criar(String nome) {
        return fluxos.computeIfAbsent(nome, n -> new SplitMix64(mix(sementeDoMundo ^ fnv1a64(n))));
    }

    /**
     * Gerador de um fluxo que não é registrado: não entra em {@link #estados()}, então não vai para o save nem
     * para o hash, e não mexe nos outros fluxos. Para sistemas só de apresentação (multidão de figurantes).
     * A cada chamada devolve um gerador novo, na mesma semente.
     */
    public SplitMix64 efemero(String nome) {
        return new SplitMix64(mix(sementeDoMundo ^ fnv1a64(nome)));
    }

    /** Estado atual de cada fluxo já criado, em ordem de nome (para o save). */
    public SortedMap<String, Long> estados() {
        SortedMap<String, Long> r = new TreeMap<>();
        for (Map.Entry<String, SplitMix64> e : fluxos.entrySet()) r.put(e.getKey(), e.getValue().state());
        return r;
    }

    /** Põe o fluxo no estado salvo, criando-o se preciso. */
    public void restaurar(String nome, long estado) {
        criar(nome).restore(estado);
    }

    static long fnv1a64(String nome) {
        long h = 0xcbf29ce484222325L;
        for (byte b : nome.getBytes(StandardCharsets.UTF_8)) {
            h ^= (b & 0xffL);
            h *= 0x100000001b3L;
        }
        return h;
    }

    static long mix(long x) {
        long z = x;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
