package etrava.sim.content;

import java.util.List;

/** Quem é o figurante que usa esta aparência (content/figuras.yaml, D-240): decide que frases ele pode dizer. */
public record FiguraDef(String id, List<String> tipos) {
    /** Menor de idade: só diz as frases de blocos com {@code quem: [jovem]}. */
    public static final String JOVEM = "jovem";
    public static final List<String> TIPOS = List.of("homem", "mulher", "velho", "velha", "pele_escura", "pele_clara", "guarda", JOVEM);

    public List<String> tipoList() { return tipos != null ? tipos : List.of(); }
}
