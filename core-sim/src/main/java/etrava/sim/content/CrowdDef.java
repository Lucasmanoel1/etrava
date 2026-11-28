package etrava.sim.content;

import java.util.List;

/**
 * Faixa de multidão de uma área (content/crowds.yaml): figurantes de fluxo que andam entre pontos.
 *
 * @param area       área em que existem
 * @param de         hora em que a faixa começa (0 a 23)
 * @param ate        hora em que termina (exclusiva); {@code ate <= de} atravessa a meia-noite
 * @param quantos    quantos figurantes andando ao mesmo tempo nessa faixa
 * @param aparencias ids de manifesto (personagem.*) sorteados para cada figurante
 * @param rotas      pares [ponto, ponto] de pontos da área; o figurante nasce numa ponta e some na outra
 */
public record CrowdDef(String area, int de, int ate, int quantos, List<String> aparencias, List<List<String>> rotas) {
    public List<String> aparenciaList() { return aparencias != null ? aparencias : List.of(); }
    public List<List<String>> rotaList() { return rotas != null ? rotas : List.of(); }

    public boolean cobre(int hora) {
        return de < ate ? hora >= de && hora < ate : hora >= de || hora < ate;
    }
}
