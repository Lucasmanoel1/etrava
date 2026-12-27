package etrava.sim.multidao;

import etrava.sim.rules.Condition;
import etrava.sim.content.ContentDb;
import etrava.sim.content.FiguraDef;
import etrava.sim.content.PassanteDef;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/**
 * O baralho das frases de rua (D-240). Nada repete até acabar o que serve para aquela pessoa, naquele lugar e hora.
 * Só memória da sessão: não mexe no mundo, no gerador dele nem no save.
 */
public final class FalasDeRua {
    /** Chance de sair uma fala particular (de quem é ou de quem ouve) quando há as duas. */
    private static final double PARTICULAR = 0.65;

    private final ContentDb content;
    private final Random sorteio;
    private final Set<String> ditas = new HashSet<>();

    public FalasDeRua(ContentDb content, Random sorteio) {
        this.content = content;
        this.sorteio = sorteio;
    }

    /** O que diz quem tem esta aparência ao {@code vez}-ésimo clique; null = nada escrito para ele aqui. */
    public String responde(String aparencia, String area, int hora, int vez, Predicate<Condition> vale) {
        for (int v = Math.min(vez, PassanteDef.VEZES); v >= 1; v--) {
            String f = tira(aparencia, area, hora, v, false, false, vale);
            if (f != null) return f;
        }
        return null;
    }

    /** O comentário de quem está ao lado vendo o jogador insistir; null = ninguém comenta. */
    public String plateia(String aparencia, String area, int hora, Predicate<Condition> vale) {
        return tira(aparencia, area, hora, 1, true, false, vale);
    }

    /** O que alguém diz ao jogador que passa, sem ser chamado (D-259); null = ninguém tem o que dizer. */
    public String solta(String aparencia, String area, int hora, Predicate<Condition> vale) {
        return tira(aparencia, area, hora, 1, false, true, vale);
    }

    private String tira(String aparencia, String area, int hora, int vez, boolean plateia, boolean solto, Predicate<Condition> vale) {
        FiguraDef figura = content.figuras().get(aparencia);
        List<String> tipos = figura == null ? List.of() : figura.tipoList();
        List<String> comuns = new ArrayList<>(), particulares = new ArrayList<>();
        for (PassanteDef p : content.passantes().values()) {
            if (p.plateia() != plateia || p.solto() != solto || p.daVez() != vez || !p.vale(area, hora) || !p.serve(tipos)) continue;
            if (p.when() != null && !vale.test(p.condition())) continue;
            (p.particular() ? particulares : comuns).addAll(p.falaList());
        }
        if (comuns.isEmpty() && particulares.isEmpty()) return null;
        List<String> c = novas(comuns), p = novas(particulares);
        if (c.isEmpty() && p.isEmpty()) { // acabou o baralho: recomeça
            comuns.forEach(ditas::remove);
            particulares.forEach(ditas::remove);
            c = comuns;
            p = particulares;
        }
        List<String> de = p.isEmpty() ? c : c.isEmpty() || sorteio.nextDouble() < PARTICULAR ? p : c;
        String f = de.get(sorteio.nextInt(de.size()));
        ditas.add(f);
        return f;
    }

    private List<String> novas(List<String> l) {
        List<String> n = new ArrayList<>(l);
        n.removeAll(ditas);
        return n;
    }
}
