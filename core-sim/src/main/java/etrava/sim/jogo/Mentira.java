package etrava.sim.jogo;

import etrava.sim.rng.SplitMix64;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * As regras de Mentira (D-226), sem texto nem mundo. Cada um tem até {@link #DADOS} dados embaixo do copo e aposta que
 * há, na mesa inteira, pelo menos N dados com a face F. Quem aposta depois sobe a quantidade, ou mantém a quantidade e
 * sobe a face; ou chama de mentira, e todo mundo mostra. Quem errou perde um dado; sem dados, perde a partida.
 */
public final class Mentira {
    public static final int DADOS = 3;
    /** Chance de o dado viciado cair no seis. */
    static final double VICIO = 0.65;

    /** Uma aposta: pelo menos {@code quantos} dados com a face {@code face}. */
    public record Aposta(int quantos, int face) {
        public boolean supera(Aposta outra) {
            return outra == null || quantos > outra.quantos || quantos == outra.quantos && face > outra.face;
        }
    }

    private final SplitMix64 sorte;
    private final double blefe, desconfia;
    private final boolean viciado;
    public int[] meus = new int[DADOS], dele = new int[DADOS];
    public Aposta aposta;
    public boolean apostaMinha;

    public Mentira(SplitMix64 sorte, double blefe, double desconfia, boolean viciado) {
        this.sorte = sorte;
        this.blefe = blefe;
        this.desconfia = desconfia;
        this.viciado = viciado;
        rolar();
    }

    /** Nova rodada: todos rolam os dados que ainda têm. */
    public void rolar() {
        for (int i = 0; i < meus.length; i++) meus[i] = 1 + sorte.nextInt(6);
        for (int i = 0; i < dele.length; i++) dele[i] = 1 + sorte.nextInt(6);
        if (viciado && dele.length > 0 && sorte.chance(VICIO)) dele[0] = 6;
        Arrays.sort(meus);
        aposta = null;
    }

    public int naMesa() { return meus.length + dele.length; }

    /** A menor aposta possível em cada face; a abertura já começa em dois quando há dados para isso. */
    public List<Aposta> possiveis() {
        List<Aposta> l = new ArrayList<>();
        for (int f = 1; f <= 6; f++) {
            int q = aposta == null ? (naMesa() >= 4 ? 2 : 1) : f > aposta.face ? aposta.quantos : aposta.quantos + 1;
            if (q <= naMesa()) l.add(new Aposta(q, f));
        }
        return l;
    }

    public void apostar(Aposta a, boolean minha) {
        aposta = a;
        apostaMinha = minha;
    }

    public static int contar(int[] dados, int face) {
        int n = 0;
        for (int d : dados) if (d == face) n++;
        return n;
    }

    /** Quantos dados na mesa têm a face da aposta. */
    public int verdade() { return contar(meus, aposta.face) + contar(dele, aposta.face); }

    /** Alguém chamou de mentira: true se quem apostou mentiu, ou seja, perde o dado. */
    public boolean eraMentira() { return verdade() < aposta.quantos; }

    /** Tira um dado de quem perdeu a rodada. */
    public void tirarDado(boolean meu) {
        if (meu) meus = Arrays.copyOf(meus, meus.length - 1);
        else dele = Arrays.copyOf(dele, dele.length - 1);
    }

    /** Chance de {@code n} dados quaisquer terem ao menos {@code k} com uma face. */
    static double aoMenos(int n, int k) {
        if (k <= 0) return 1;
        if (k > n) return 0;
        double soma = 0;
        for (int i = k; i <= n; i++) {
            double c = 1;
            for (int j = 0; j < i; j++) c = c * (n - j) / (j + 1);
            soma += c * Math.pow(1 / 6.0, i) * Math.pow(5 / 6.0, n - i);
        }
        return soma;
    }

    /** Aos olhos dele, a chance de a aposta ser verdade só com o que ele vê. */
    double chance(Aposta a) { return aoMenos(meus.length, a.quantos - contar(dele, a.face)); }

    /** Ele aposta em algo que os próprios dados não sustentam? */
    public boolean blefando(Aposta a) { return chance(a) < 0.40; }

    /**
     * A vez dele: a nova aposta, ou null para chamar de mentira. Decide só pelos próprios dados e pelo que o jogador
     * apostou; nunca olha os dados do jogador.
     */
    public Aposta jogadaDele() {
        List<Aposta> opcoes = possiveis();
        Aposta melhor = null;
        for (Aposta a : opcoes) if (melhor == null || chance(a) > chance(melhor)) melhor = a;
        if (aposta != null) {
            int falta = aposta.quantos - contar(dele, aposta.face);
            // quem aposta numa face costuma ter uma; quanto mais ele desconfia, menos conta com isso
            double crivel = desconfia * aoMenos(meus.length, falta) + (1 - desconfia) * aoMenos(meus.length - 1, falta - 1);
            if (melhor == null) return null;
            double subir = Math.max(chance(melhor), 0.35 + 0.3 * blefe);
            if (1 - crivel > subir + (sorte.nextDouble() - 0.5) * 0.3) return null;
        }
        if (sorte.chance(blefe)) return opcoes.get(sorte.nextInt(opcoes.size()));
        return melhor;
    }
}
