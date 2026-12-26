package etrava.tools;

import etrava.sim.content.ArcDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.FactDef;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Traduz condição e efeito para uma frase curta em português, do jeito que o diretor lê
 * (nunca o YAML cru). Usada pelo {@link Roteiro}.
 */
public final class LeituraDeRegras {
    private LeituraDeRegras() {}

    /** Frase da condição, sem o "só se:" na frente. Condição sempre verdadeira vira "sempre". */
    public static String condicao(Condition c, ContentDb db) {
        return cond(c, db, false);
    }

    /** Como {@link #condicao(Condition, ContentDb)}, mas "o NPC" vira o nome do NPC dono da conversa. */
    public static String condicao(Condition c, ContentDb db, String npcDono) {
        return comDono(npcDono, () -> condicao(c, db));
    }

    /** Como {@link #efeito(Effect, ContentDb)}, mas "o NPC" vira o nome do NPC dono da conversa. */
    public static String efeito(Effect e, ContentDb db, String npcDono) {
        return comDono(npcDono, () -> efeito(e, db));
    }

    /** Como {@link #efeitos(List, ContentDb)}, com o NPC dono da conversa. */
    public static String efeitos(List<Effect> es, ContentDb db, String npcDono) {
        return comDono(npcDono, () -> efeitos(es, db));
    }

    private static final ThreadLocal<String> DONO = new ThreadLocal<>();

    private static String comDono(String npcDono, java.util.function.Supplier<String> f) {
        String antes = DONO.get();
        DONO.set(npcDono);
        try {
            return f.get();
        } finally {
            DONO.set(antes);
        }
    }

    /** "de" + quem, com a contração: "do jogador", "do NPC", "de Avel". */
    private static String de(String id, ContentDb db) {
        String q = quem(id, db);
        return q.startsWith("o ") ? "d" + q : "de " + q;
    }

    /** Alvo de uma lembrança: "player", "npc", "npc:id" ou um ID de NPC, sempre por nome. */
    private static String alvo(String id, ContentDb db) {
        if (id.startsWith("npc:")) return quem(id.substring(4), db);
        return quem(id, db);
    }

    /** Frase do efeito, sem o "faz:" na frente. */
    public static String efeito(Effect e, ContentDb db) {
        return switch (e) {
            case Effect.SetFlag x -> "a marca \"" + x.name() + "\" fica " + (x.value() ? "ligada" : "desligada");
            case Effect.SetVar x -> "a variável \"" + x.name() + "\" passa a valer " + num(x.value());
            case Effect.SetVarDay x -> "a variável \"" + x.name() + "\" guarda o dia de hoje"
                    + (x.plusDays() != 0 ? " mais " + x.plusDays() : "");
            case Effect.AddVar x -> "a variável \"" + x.name() + "\" " + (x.value() >= 0 ? "sobe " : "desce ")
                    + num(Math.abs(x.value()));
            case Effect.Learn x -> quem(x.who(), db) + " aprende " + fato(x.fact(), x.version(), db)
                    + " (" + certeza(x.certainty()) + ")";
            case Effect.Opinion x -> "a opinião " + de(x.npc(), db) + " sobre o jogador "
                    + (x.add() >= 0 ? "sobe " : "cai ") + Math.abs(x.add());
            case Effect.Chronicle x -> "escreve na crônica: \"" + x.text() + "\"";
            case Effect.Schedule x -> "daqui a " + num(x.hours()) + " h" + (x.interrupts() ? " (interrompe a cena)" : "")
                    + ": " + efeitos(x.effects(), db);
            case Effect.SetProp x -> "o objeto \"" + x.key() + "\" passa ao estado \"" + x.state() + "\"";
            case Effect.Arc x -> "leva o arco " + arco(x.id(), db) + " ao estágio \"" + x.to() + "\"";
            case Effect.NpcStatus x -> quem(x.npc(), db) + " " + situacao(x.status(), true);
            case Effect.Remember x -> quem(x.npc(), db) + " guarda na memória \"" + x.type() + "\""
                    + (x.subject() != null ? " (sobre " + alvo(x.subject(), db) + ")" : "");
            case Effect.Deed x -> {
                var d = db.deeds().get(x.id());
                yield "o jogador comete o ato \"" + (d != null ? d.name() : x.id()) + "\"";
            }
            case Effect.Give x -> "o jogador recebe " + itens(x.item(), x.qty(), x.money(), db);
            case Effect.Take x -> "o jogador perde " + itens(x.item(), x.qty(), x.money(), db);
            case Effect.PriceMod x -> "os preços de \"" + x.tag() + "\" ficam multiplicados por " + num(x.factor());
            case Effect.Train x -> "treina a habilidade \"" + x.skill() + "\" (+" + num(x.amount()) + ")";
            case Effect.Sleep x -> "dorme até de manhã ao fim da conversa";
            case Effect.Pass x -> "passam " + num(x.hours()) + " h ao fim da conversa";
            case Effect.Pawn x -> "abre o balcão de penhores";
            case Effect.StartJob x -> {
                var j = db.jobs().get(x.id());
                yield "começa o trabalho \"" + (j != null ? j.name() : x.id()) + "\" ao fim da conversa";
            }
            case Effect.StartTrade x -> "abre o comércio \"" + x.id() + "\" ao fim da conversa";
            case Effect.Encounter x -> "inicia o encontro \"" + x.id() + "\"";
            case Effect.NpcSchedule x -> quem(x.npc(), db) + " passa a seguir a agenda \"" + x.set() + "\"";
            case Effect.Group x -> "a reputação do jogador com o grupo \"" + x.id() + "\" muda em " + (x.add() > 0 ? "+" : "") + x.add();
            case Effect.Party x -> quem(x.npc(), db) + (x.add() ? " entra no grupo do jogador" : " sai do grupo do jogador");
            case Effect.IrPara x -> quem(x.npc(), db) + " anda até o ponto \"" + x.ponto() + "\"";
            case Effect.Olhar x -> quem(x.npc(), db) + " olha para \"" + x.alvo() + "\"";
            case Effect.Esperar x -> "a cena espera " + num(x.segundos()) + " s";
            case Effect.Scene x -> "começa a cena \"" + x.id() + "\" em " + x.at();
            case Effect.Afflict x -> quem(x.owner(), db) + (x.qty() < 0 ? " melhora de \"" : " passa a carregar \"") + x.id()
                    + "\" (" + num(Math.abs(x.qty())) + ")";
            case Effect.Sustain x -> quem(x.owner(), db) + " continua carregando ao menos " + num(x.qty()) + " de \"" + x.id() + "\"";
            case Effect.Heal x -> (x.target().equals("chosen") ? "o alvo" : quem(x.target(), db)) + " recupera " + num(x.amount()) + " de vida";
            case Effect.Practice x -> {
                var p = db.practices().get(x.id());
                yield "o jogador pratica \"" + (p != null ? p.displayName() : x.id()) + "\" ao fim da conversa";
            }
            case Effect.LearnPractice x -> {
                var p = db.practices().get(x.id());
                yield "o jogador aprende a prática \"" + (p != null ? p.displayName() : x.id()) + "\"";
            }
            case Effect.Travel x -> {
                var r = db.routes().get(x.route());
                yield "o jogador viaja pela rota \"" + (r != null && r.name() != null ? r.name() : x.route()) + "\""
                        + (x.to() != null ? " até " + lugar(x.to(), db) : "");
            }
        };
    }

    /** Vários efeitos numa frase só, separados por "; ". */
    public static String efeitos(List<Effect> es, ContentDb db) {
        return es.stream().map(e -> efeito(e, db)).collect(Collectors.joining("; "));
    }

    private static String cond(Condition c, ContentDb db, boolean aninhada) {
        return switch (c) {
            case Condition.All x -> {
                if (x.of().isEmpty()) yield "sempre";
                String s = x.of().stream().map(y -> cond(y, db, true)).collect(Collectors.joining(" e "));
                yield aninhada && x.of().size() > 1 ? "(" + s + ")" : s;
            }
            case Condition.Any x -> {
                String s = x.of().stream().map(y -> cond(y, db, true)).collect(Collectors.joining(" ou "));
                yield aninhada && x.of().size() > 1 ? "(" + s + ")" : s;
            }
            case Condition.Not x -> "não (" + cond(x.of(), db, false) + ")";
            case Condition.Flag x -> "a marca \"" + x.name() + "\" está " + (x.value() ? "ligada" : "desligada");
            case Condition.Var x -> "a variável \"" + x.name() + "\" " + faixa(x.min(), x.max());
            case Condition.VarDay x -> "o dia guardado em \"" + x.name() + "\" ainda não passou"
                    + (x.offset() != 0 ? " (com " + x.offset() + " dia(s) de folga)" : "");
            case Condition.Knows x -> quem(x.who(), db) + " sabe " + fato(x.fact(), null, db);
            case Condition.Opinion x -> "a opinião " + de(x.npc(), db) + " sobre o jogador "
                    + faixa(x.min() == null ? null : (double) x.min(), x.max() == null ? null : (double) x.max());
            case Condition.Time x -> tempo(x);
            case Condition.Weather x -> "o tempo é " + String.join(" ou ", x.kinds());
            case Condition.Weekday x -> "é " + String.join(" ou ", x.days());
            case Condition.NpcIn x -> quem(x.npc(), db) + " está em " + area(x.area(), db);
            case Condition.NpcStatus x -> quem(x.npc(), db) + " " + situacao(x.status(), false);
            case Condition.Arc x -> {
                String s = arco(x.id(), db);
                if (!x.stages().isEmpty()) s += " está em " + String.join(" ou ", x.stages());
                if (x.outcome() != null) {
                    s += (x.stages().isEmpty() ? " terminou" : ", terminado") + " com desfecho \"" + x.outcome() + "\"";
                }
                yield x.stages().isEmpty() && x.outcome() == null ? s + " existe" : s;
            }
            case Condition.Prop x -> "o objeto \"" + x.key() + "\" está no estado \"" + x.state() + "\"";
            case Condition.Remembers x -> quem(x.npc(), db) + " guarda na memória \"" + x.type() + "\""
                    + (x.subject() != null ? " (sobre " + alvo(x.subject(), db) + ")" : "");
            case Condition.Chance x -> "com " + num(x.probability() * 100) + "% de chance";
            case Condition.Roll x -> "passando num teste de \"" + x.skill() + "\" (base " + num(x.base() * 100) + "%)";
            case Condition.Has x -> {
                List<String> p = new ArrayList<>();
                if (x.item() != null) p.add(itens(x.item(), x.qty(), 0, db));
                if (x.money() != null) p.add("ao menos " + x.money() + " de dinheiro");
                yield "o jogador tem " + String.join(" e ", p);
            }
            case Condition.Skill x -> "a habilidade \"" + x.name() + "\" do jogador " + faixa(x.min(), x.max());
            case Condition.Reputation x -> "a reputação do jogador em \"" + x.faction() + "\" "
                    + faixa(x.min() == null ? null : (double) x.min(), x.max() == null ? null : (double) x.max());
            case Condition.Group x -> "a reputação do jogador com o grupo \"" + x.id() + "\" "
                    + faixa(x.min() == null ? null : (double) x.min(), x.max() == null ? null : (double) x.max());
            case Condition.Job x -> {
                var j = db.jobs().get(x.id());
                yield "o trabalho \"" + (j != null ? j.name() : x.id()) + "\" pode começar agora";
            }
            case Condition.Selling x -> "\"" + x.id() + "\" está no ponto de venda";
            case Condition.Here x -> "o jogador está em " + area(x.area(), db);
            case Condition.Location x -> x.id() != null ? "o jogador está em " + lugar(x.id(), db)
                    : "o jogador está na comarca \"" + x.comarca() + "\"";
            case Condition.KnowsPlace x -> "o jogador conhece " + lugar(x.id(), db);
            case Condition.Companion x -> quem(x.npc(), db) + " está no grupo do jogador";
            case Condition.Afflicted x -> quem(x.owner(), db) + (x.tag() != null ? " está \"" + x.tag() + "\""
                    : " carrega \"" + x.id() + "\"" + (x.min() != null ? " (" + num(x.min()) + " ou mais)" : ""));
            case Condition.KnowsPractice x -> {
                var p = db.practices().get(x.id());
                yield "o jogador conhece a prática \"" + (p != null ? p.displayName() : x.id()) + "\"";
            }
            case Condition.Caravan x -> "a caravana \"" + x.id() + "\""
                    + (x.phase() != null ? " está " + x.phase() : "")
                    + (x.at() != null ? " em " + lugar(x.at(), db) : "");
        };
    }

    private static String lugar(String id, ContentDb db) {
        var l = db.locations().get(id);
        return l != null ? l.displayName() : id;
    }

    private static String tempo(Condition.Time t) {
        List<String> p = new ArrayList<>();
        if (t.dayMin() != null && t.dayMax() != null) p.add("do dia " + t.dayMin() + " ao dia " + t.dayMax());
        else if (t.dayMin() != null) p.add("a partir do dia " + t.dayMin());
        else if (t.dayMax() != null) p.add("até o dia " + t.dayMax());
        if (t.hourFrom() != null && t.hourTo() != null) p.add("entre " + hora(t.hourFrom()) + " e " + hora(t.hourTo()));
        else if (t.hourFrom() != null) p.add("depois das " + hora(t.hourFrom()));
        else if (t.hourTo() != null) p.add("antes das " + hora(t.hourTo()));
        return p.isEmpty() ? "a qualquer hora" : "é " + String.join(", ", p);
    }

    private static String hora(double h) {
        int min = (int) Math.round(h * 60);
        return String.format(Locale.ROOT, "%dh%02d", min / 60 % 24, min % 60);
    }

    private static String faixa(Double min, Double max) {
        if (min != null && max != null) return "está entre " + num(min) + " e " + num(max);
        if (min != null) return "é " + num(min) + " ou mais";
        if (max != null) return "é " + num(max) + " ou menos";
        return "tem qualquer valor";
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v);
    }

    static String quem(String id, ContentDb db) {
        if (id == null) return "alguém";
        if (id.equals("player")) return "o jogador";
        if (id.equals("npc")) {
            String dono = DONO.get();
            if (dono == null) return "o NPC";
            var d = db.npcs().get(dono);
            return d != null ? d.displayName() : dono;
        }
        var n = db.npcs().get(id);
        return n != null ? n.displayName() : id;
    }

    private static String fato(String id, String versao, ContentDb db) {
        FactDef f = db.facts().get(id);
        if (f == null) return "\"" + id + "\" (fato desconhecido)";
        String t = f.text(versao == null ? f.defaultVersion() : versao);
        return "\"" + t + "\" (" + id + ")";
    }

    private static String certeza(String c) {
        if (c == null) return "sem certeza declarada";
        return switch (c) {
            case "rumor" -> "ouviu como rumor";
            case "claim" -> "alguém afirmou";
            case "witnessed" -> "testemunhou";
            case "read" -> "leu";
            case "verified" -> "verificou";
            default -> c;
        };
    }

    private static String situacao(String s, boolean efeito) {
        return switch (s) {
            case "present" -> efeito ? "passa a estar presente" : "está presente";
            case "away" -> efeito ? "sai por um tempo" : "está fora";
            case "departed" -> efeito ? "vai embora de vez" : "foi embora";
            case "dead" -> efeito ? "morre" : "morreu";
            default -> (efeito ? "passa à situação " : "está na situação ") + s;
        };
    }

    private static String arco(String id, ContentDb db) {
        ArcDef a = db.arcs().get(id);
        return "\"" + (a != null && a.name() != null ? a.name() : id) + "\"";
    }

    private static String area(String id, ContentDb db) {
        var e = db.areaEntry(id);
        return e != null ? e.displayName() : id;
    }

    private static String itens(String item, int qty, int money, ContentDb db) {
        List<String> p = new ArrayList<>();
        if (item != null) {
            var i = db.items().get(item);
            p.add((qty != 1 ? qty + " × " : "") + (i != null ? i.name() : item));
        }
        if (money > 0) p.add(money + " de dinheiro");
        return p.isEmpty() ? "nada" : String.join(" e ", p);
    }
}
