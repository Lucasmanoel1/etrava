package etrava.sim.content;

import java.util.List;

/**
 * Faixa de multidão de uma área (content/crowds.yaml): figurantes que andam entre pontos e gente parada fazendo algo.
 *
 * @param area       área em que existem
 * @param de         hora em que a faixa começa (0 a 23)
 * @param ate        hora em que termina (exclusiva); {@code ate <= de} atravessa a meia-noite
 * @param quantos    quantos figurantes de passagem ao mesmo tempo nessa faixa
 * @param aparencias ids de manifesto (personagem.*) sorteados para cada figurante
 * @param rotas      listas de 2 ou mais pontos da área; o figurante nasce numa ponta e some na outra, e às vezes
 *                   para um pouco nos pontos do meio (uma banca, uma porta)
 * @param paradas    gente que fica: rodas de conversa, filas, trabalho
 * @param saidas     de onde vem e para onde vai quem fica; ausente = as pontas das rotas
 * @param dias       só nesses dias da semana (seg…dom); ausente = todos (D-236)
 * @param tempo      só com esse tempo na região (sol, nublado…); ausente = qualquer. Faixa com dias ou tempo passa na frente
 */
public record CrowdDef(String area, int de, int ate, int quantos, List<String> aparencias, List<List<String>> rotas,
        List<Parada> paradas, List<String> saidas, List<String> dias, List<String> tempo) {

    /**
     * Um grupo parado. O posto de cada um sai do ponto, da quantidade e do jeito:
     * {@code roda} (em volta do ponto, virados para dentro; um só fica no ponto), {@code fileira} (lado a lado, de
     * frente para {@code olhar}) ou {@code fila} (um atrás do outro, de frente para {@code olhar}).
     *
     * @param faz        atividade da animação (assets/config/animacoes.yaml): conversar, trabalhar, sentar...
     * @param raio       raio da roda ou distância entre um e outro, em metros; ausente = 0,8
     * @param aparencias se vierem, valem no lugar das da faixa
     */
    public record Parada(String ponto, int quantos, String jeito, String faz, String olhar, Double raio,
            List<String> aparencias) {
        public static final List<String> JEITOS = List.of("roda", "fileira", "fila");
        public String modo() { return jeito != null ? jeito : "roda"; }
        public double distancia() { return raio != null ? raio : 0.8; }
        public String atividade() { return faz != null ? faz : ""; }
    }

    public List<String> aparenciaList() { return aparencias != null ? aparencias : List.of(); }
    public List<List<String>> rotaList() { return rotas != null ? rotas : List.of(); }
    public List<Parada> paradaList() { return paradas != null ? paradas : List.of(); }

    /** Quantos ficam parados nesta faixa, somando os grupos. */
    public int parados() { return paradaList().stream().mapToInt(Parada::quantos).sum(); }

    /** Pontos por onde a gente que fica entra e sai. */
    public List<String> saidaList() {
        if (saidas != null && !saidas.isEmpty()) return saidas;
        java.util.LinkedHashSet<String> s = new java.util.LinkedHashSet<>();
        for (List<String> r : rotaList()) {
            if (r.isEmpty()) continue;
            s.add(r.get(0));
            s.add(r.get(r.size() - 1));
        }
        return List.copyOf(s);
    }

    /** Tem dia ou tempo marcado: passa na frente da faixa comum da mesma hora. */
    public boolean especial() { return dias != null && !dias.isEmpty() || tempo != null && !tempo.isEmpty(); }

    public boolean serve(int dia, String tempoDeHoje) {
        return (dias == null || dias.isEmpty() || dias.contains(ShiftDef.nomeDoDia(dia)))
                && (tempo == null || tempo.isEmpty() || tempo.contains(tempoDeHoje));
    }

    public boolean cobre(int hora) {
        return de < ate ? hora >= de && hora < ate : hora >= de || hora < ate;
    }
}
