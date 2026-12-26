package etrava.sim.content;

import java.util.List;
import java.util.Map;

/**
 * Uma casa de gente (content/casas.yaml, D-239): quem mora, a que horas recebe, quem deixa entrar e até onde.
 *
 * @param nome       como a porta aparece sob o cursor
 * @param porta      "area/ponto" da rua onde se bate
 * @param area       interior; ausente = casa que só responde pela porta
 * @param moradores  NPCs que mandam ali, na ordem em que falam pela casa
 * @param de         hora em que começa a receber; {@code ate}, em que para ({@code ate <= de} atravessa a meia-noite)
 * @param abre       {@code todos} | {@code conhecidos} (opinião de {@code minimo} para cima) | {@code ninguem}
 * @param minimo     opinião que abre a porta de quem só recebe conhecidos
 * @param destrancada sem ninguém em casa, a porta abre (e quem entra é intruso)
 * @param reservado  [x0, y0, x1, y1] em metros: a parte da casa que não é para visita
 * @param paciencia  horas de jogo até o dono dizer que já chega
 * @param castigo    dias sem abrir a porta depois de pôr o jogador para fora
 * @param falas      o que se ouve em cada situação (ver {@link #SITUACOES}); a que faltar usa a de textos.yaml
 */
public record CasaDef(String id, String nome, String porta, String area, List<String> moradores, int de, int ate,
        String abre, Integer minimo, boolean destrancada, double[] reservado, Double paciencia, Integer castigo,
        Map<String, List<String>> falas) {

    public static final String TODOS = "todos", CONHECIDOS = "conhecidos", NINGUEM = "ninguem";

    /**
     * ninguem: vazia e trancada; dormindo: há gente, mas dorme; tarde: fora de hora; nao: não abre para o jogador;
     * fora: foi posto para fora há pouco; entra: deixou entrar; quem: achou um intruso; aviso: passou do limite;
     * basta: pôs para fora; hora: a visita acabou.
     */
    public static final List<String> SITUACOES =
            List.of("ninguem", "dormindo", "tarde", "nao", "fora", "entra", "quem", "aviso", "basta", "hora");

    public String areaDaPorta() { return porta.substring(0, porta.indexOf('/')); }
    public String pontoDaPorta() { return porta.substring(porta.indexOf('/') + 1); }
    public List<String> gente() { return moradores != null ? moradores : List.of(); }
    public int opiniaoMinima() { return minimo != null ? minimo : 3; }
    public double horasDeVisita() { return paciencia != null ? paciencia : 2; }
    public int diasDeCastigo() { return castigo != null ? castigo : 1; }

    public boolean recebe(int hora) { return de < ate ? hora >= de && hora < ate : hora >= de || hora < ate; }

    public boolean noReservado(double x, double y) {
        return reservado != null && x >= reservado[0] && y >= reservado[1] && x < reservado[2] && y < reservado[3];
    }

    public List<String> falasDe(String situacao) {
        List<String> l = falas == null ? null : falas.get(situacao);
        return l != null ? l : List.of();
    }
}
