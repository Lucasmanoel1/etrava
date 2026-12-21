package etrava.tools;

import etrava.sim.content.ContentDb;
import etrava.sim.content.DialogueDef;
import etrava.sim.content.NpcDef;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Roteiro de leitura: a fala inteira de cada NPC em texto corrido, com condição e efeito em nota
 * curta, em português ({@code gradlew roteiro [-Pnpc=avel]} -> build/roteiro/&lt;npc&gt;.md e indice.md).
 */
public final class Roteiro {
    private Roteiro() {}

    public static void main(String[] args) throws IOException {
        Path content = Path.of(args.length > 0 ? args[0] : "content");
        Path saida = Path.of(args.length > 1 ? args[1] : "build/roteiro");
        String so = args.length > 2 && !args[2].isBlank() ? args[2] : null;
        ContentDb db = ContentDb.load(content);
        Files.createDirectories(saida);

        List<String> linhasIndice = new ArrayList<>();
        List<String> semFala = new ArrayList<>();
        int gerados = 0;
        for (NpcDef npc : db.npcs().values()) {
            if (so != null && !so.equals(npc.id())) continue;
            DialogueDef d = npc.dialogue() == null ? null : db.dialogues().get(npc.dialogue());
            if (d == null) {
                semFala.add(npc.displayName() + " (" + npc.id() + ")");
                continue;
            }
            Files.writeString(saida.resolve(npc.id() + ".md"), gerar(npc, d, db), StandardCharsets.UTF_8);
            gerados++;
            List<String> fora = inalcancaveis(d);
            linhasIndice.add("| [" + npc.displayName() + "](" + npc.id() + ".md) | " + npc.layer() + " | "
                    + d.nodes().size() + " | " + (fora.isEmpty() ? "0" : fora.size() + " (" + String.join(", ", fora) + ")") + " |");
        }
        if (so != null && gerados == 0) {
            System.err.println("Nenhum roteiro para o NPC '" + so + "' (não existe ou não tem diálogo).");
            System.exit(1);
        }
        if (so == null) {
            StringBuilder ix = new StringBuilder("# Roteiros\n\n");
            ix.append(gerados).append(" roteiro(s). Nós inalcançáveis aparecem na última coluna.\n\n");
            ix.append("| NPC | Camada | Nós | Nunca alcançados |\n|---|---|---|---|\n");
            for (String l : linhasIndice) ix.append(l).append('\n');
            if (!semFala.isEmpty()) {
                ix.append("\n## Sem diálogo\n\n");
                for (String s : semFala) ix.append("- ").append(s).append('\n');
            }
            Files.writeString(saida.resolve("indice.md"), ix.toString(), StandardCharsets.UTF_8);
        }
        System.out.println(gerados + " roteiro(s) em " + saida.toAbsolutePath()
                + (so == null ? " (+ indice.md; " + semFala.size() + " NPC sem diálogo)" : ""));
    }

    /** O roteiro de um NPC, em Markdown. */
    public static String gerar(NpcDef npc, DialogueDef d, ContentDb db) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(npc.displayName()).append("\n\n");
        sb.append("- **Papel:** ").append(npc.about() != null ? npc.about() : "(sem descrição)").append('\n');
        sb.append("- **Camada:** ").append(npc.layer()).append('\n');
        if (npc.faction() != null) sb.append("- **Comunidade:** ").append(npc.faction()).append('\n');
        sb.append("- **ID:** ").append(npc.id()).append(" · diálogo `").append(d.id()).append("`\n\n");

        sb.append("## Como a conversa começa\n\n");
        int i = 1;
        for (DialogueDef.Start s : d.start()) {
            sb.append(i++).append(". ").append(quando(s.when(), db, npc.id())).append(" → ").append(link(s.target())).append('\n');
        }
        sb.append('\n');

        var aberturas = db.openings().get(npc.id());
        if (aberturas != null) {
            sb.append("## Aberturas\n\nQuando o jogador volta, uma destas entra no lugar da fala de início já ouvida; "
                    + "as escolhas são as mesmas.\n\n");
            aberturas(sb, "Ato I", aberturas.act1(), npc, db);
            aberturas(sb, "Ato II", aberturas.act2(), npc, db);
            aberturas(sb, "Nos dois atos", aberturas.any(), npc, db);
        }

        Set<String> alcancados = alcancaveis(d);
        for (DialogueDef.Node n : d.nodes().values()) {
            if (alcancados.contains(n.id())) no(sb, n, npc, db);
        }
        List<String> fora = inalcancaveis(d);
        if (!fora.isEmpty()) {
            sb.append("---\n\n## Nunca é alcançado\n\n");
            sb.append("Os nós abaixo não têm entrada: nenhum início, escolha, seguimento ou desvio leva a eles.\n\n");
            for (String id : fora) {
                DialogueDef.Node n = d.nodes().get(id);
                no(sb, n, npc, db);
                sb.append("_Aviso: este nó nunca é alcançado._\n\n");
            }
        }
        return sb.toString();
    }

    private static void aberturas(StringBuilder sb, String ato, List<etrava.sim.content.OpeningsDef.Line> falas,
            NpcDef npc, ContentDb db) {
        if (falas.isEmpty()) return;
        sb.append("### ").append(ato).append("\n\n");
        for (var l : falas) {
            sb.append("- ").append(l.text());
            if (!l.free()) sb.append(" _(").append(quando(l.when(), db, npc.id())).append(")_");
            sb.append('\n');
        }
        sb.append('\n');
    }

    private static void no(StringBuilder sb, DialogueDef.Node n, NpcDef npc, ContentDb db) {
        sb.append("## ").append(n.id()).append("\n\n");
        if (n.speaker() != null) sb.append("_Fala: ").append(LeituraDeRegras.quem(n.speaker(), db)).append("_\n\n");
        if (!n.text().isBlank()) sb.append(n.text()).append("\n\n");
        if (n.gossip() != null) {
            sb.append("> novidades: o NPC conta um fato que sabe e o jogador não; se não tiver nada de novo, vai para ")
                    .append(link(n.gossip())).append("\n\n");
        }
        for (DialogueDef.Start b : n.branch()) {
            sb.append("> desvia para ").append(link(b.target())).append(" ").append(quando(b.when(), db, npc.id())).append("\n\n");
        }
        if (!n.effects().isEmpty()) sb.append("> faz: ").append(LeituraDeRegras.efeitos(n.effects(), db, npc.id())).append("\n\n");
        if (!n.choices().isEmpty()) {
            int k = 1;
            for (DialogueDef.Choice c : n.choices()) {
                sb.append(k++).append(". ");
                if (c.tag() != null) sb.append("**[").append(c.tag()).append("]** ");
                sb.append('"').append(c.text()).append("\"\n");
                if (!isAlways(c.when())) sb.append("   - só se: ").append(LeituraDeRegras.condicao(c.when(), db, npc.id())).append('\n');
                for (Effect e : c.effects()) sb.append("   - faz: ").append(LeituraDeRegras.efeito(e, db, npc.id())).append('\n');
                if (c.relevant()) {
                    sb.append("   - escolha relevante: muda o mundo em ")
                            .append(c.channels().isEmpty() ? "(canais não declarados)" : c.channels().stream().map(Roteiro::canal).collect(java.util.stream.Collectors.joining(", ")))
                            .append('\n');
                }
                sb.append("   - ").append(c.target() == null ? "encerra a conversa" : "vai para " + link(c.target())).append('\n');
            }
            sb.append('\n');
        } else if (n.next() != null) {
            sb.append("→ segue para ").append(link(n.next())).append("\n\n");
        } else if (n.gossip() == null && n.branch().isEmpty()) {
            sb.append("→ a conversa termina.\n\n");
        }
        if (!n.onLeave().isEmpty()) {
            sb.append("> se o jogador sair da conversa aqui, faz: ").append(LeituraDeRegras.efeitos(n.onLeave(), db, npc.id())).append("\n\n");
        }
    }

    private static String quando(Condition c, ContentDb db, String dono) {
        return isAlways(c) ? "sempre" : "só se: " + LeituraDeRegras.condicao(c, db, dono);
    }

    private static boolean isAlways(Condition c) {
        return c instanceof Condition.All a && a.of().isEmpty();
    }

    private static String canal(String k) {
        return switch (k) {
            case "dialogue" -> "conversas";
            case "npc" -> "gente";
            case "ambiente" -> "lugar";
            case "economia" -> "economia";
            case "caderno" -> "caderno";
            default -> k;
        };
    }

    private static String link(String id) {
        return "[" + id + "](#" + id.toLowerCase() + ")";
    }

    private static Set<String> alcancaveis(DialogueDef d) {
        Set<String> vistos = new LinkedHashSet<>();
        ArrayDeque<String> fila = new ArrayDeque<>();
        for (DialogueDef.Start s : d.start()) fila.add(s.target());
        while (!fila.isEmpty()) {
            String id = fila.poll();
            DialogueDef.Node n = d.nodes().get(id);
            if (n == null || !vistos.add(id)) continue;
            if (n.next() != null) fila.add(n.next());
            if (n.gossip() != null) fila.add(n.gossip());
            for (DialogueDef.Choice c : n.choices()) if (c.target() != null) fila.add(c.target());
            for (DialogueDef.Start b : n.branch()) fila.add(b.target());
        }
        return vistos;
    }

    private static List<String> inalcancaveis(DialogueDef d) {
        Set<String> ok = alcancaveis(d);
        List<String> fora = new ArrayList<>();
        for (String id : d.nodes().keySet()) if (!ok.contains(id)) fora.add(id);
        return fora;
    }
}
