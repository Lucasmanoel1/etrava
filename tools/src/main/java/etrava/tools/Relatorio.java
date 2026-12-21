package etrava.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.sim.content.AmbientDef;
import etrava.sim.content.ArcDef;
import etrava.sim.content.AreaDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.DialogueDef;
import etrava.sim.content.FactDef;
import etrava.sim.content.ItemDef;
import etrava.sim.content.NpcDef;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Relatório de conteúdo para o diretor (ARQUITETURA 1.7): contagens, fatos com todas as suas fontes,
 * arcos como grafo Mermaid, cobertura de agenda e nomes fora do glossário. Só informa: quem reprova
 * é o validador. Uso: {@code Relatorio <content/> <saida.md>}.
 */
public final class Relatorio {
    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());
    private static final Pattern PALAVRA = Pattern.compile("\\p{Lu}[\\p{L}\\p{N}]*(?:['’-][\\p{L}\\p{N}]+)*");
    /** Palavras com inicial maiúscula que não são nomes do glossário (formas de tratamento, calendário, etc.). */
    /** Palavras com maiúscula que não são nomes próprios (cabeçalhos do edital de Caldris). */
    private static final Set<String> EXCECOES = Set.of("Cadastro", "Escritório", "Traçado", "República");

    private final ContentDb db;
    private final Path contentDir;
    private final StringBuilder md = new StringBuilder();

    private Relatorio(ContentDb db, Path contentDir) {
        this.db = db;
        this.contentDir = contentDir;
    }

    public static void main(String[] args) throws IOException {
        Path content = Path.of(args[0]);
        Path saida = Path.of(args[1]);
        String texto = gerar(content);
        Files.createDirectories(saida.toAbsolutePath().getParent());
        Files.writeString(saida, texto, StandardCharsets.UTF_8);
        System.out.println("Relatório gravado em " + saida);
    }

    public static String gerar(Path contentDir) {
        return new Relatorio(ContentDb.load(contentDir), contentDir).montar();
    }

    private String montar() {
        md.append("# Relatório de conteúdo\n\n");
        contagens();
        fatos();
        arcos();
        agendas();
        nomes();
        return md.toString();
    }

    // ------------------------------------------------------------------ 1. contagens

    private void contagens() {
        Map<String, Double> metas = metas();
        Map<String, Integer> linhas = new LinkedHashMap<>();
        linhas.put("npcs", db.npcs().size());
        for (String c : List.of("A", "B", "C")) {
            linhas.put("npcs_" + c, (int) db.npcs().values().stream().filter(n -> c.equals(n.layer())).count());
        }
        linhas.put("falas", db.dialogues().values().stream().mapToInt(d -> d.nodes().size()).sum());
        linhas.put("fatos", db.facts().size());
        for (String l : FactDef.LAYERS) {
            linhas.put("fatos_" + l, (int) db.facts().values().stream().filter(f -> l.equals(f.layer())).count());
        }
        linhas.put("arcos", db.arcs().size());
        linhas.put("estagios", db.arcs().values().stream().mapToInt(a -> a.stages().size()).sum());
        linhas.put("documentos", (int) db.items().values().stream().filter(ItemDef::document).count());
        linhas.put("conversas", db.ambients().size());
        linhas.put("trabalhos", db.jobs().size());
        linhas.put("itens", db.items().size());
        md.append("## 1. Contagens\n\n| Item | Chave | Atual | Meta |\n|---|---|---:|---:|\n");
        for (Map.Entry<String, Integer> e : linhas.entrySet()) {
            Double meta = metas.get(e.getKey());
            md.append("| ").append(rotulo(e.getKey())).append(" | `").append(e.getKey()).append("` | ")
                    .append(e.getValue()).append(" | ").append(meta == null ? "" : numero(meta)).append(" |\n");
        }
        md.append('\n');
    }

    private static String rotulo(String chave) {
        if (chave.startsWith("npcs_")) return "NPCs, camada " + chave.substring(5);
        if (chave.startsWith("fatos_")) return "Fatos, camada " + chave.substring(6);
        return switch (chave) {
            case "npcs" -> "NPCs";
            case "falas" -> "Falas (nós de diálogo)";
            case "fatos" -> "Fatos";
            case "arcos" -> "Arcos";
            case "estagios" -> "Estágios";
            case "documentos" -> "Documentos";
            case "conversas" -> "Conversas ambientes";
            case "trabalhos" -> "Trabalhos";
            default -> "Itens";
        };
    }

    private static String numero(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    /** content/metas.yaml: {@code chave: número}; sem o arquivo, sem metas. */
    private Map<String, Double> metas() {
        Map<String, Double> m = new TreeMap<>();
        Path f = contentDir.resolve("metas.yaml");
        if (!Files.exists(f)) return m;
        try {
            JsonNode raiz = YAML.readTree(f.toFile());
            if (raiz != null) for (Map.Entry<String, JsonNode> e : raiz.properties()) {
                if (e.getValue().isNumber()) m.put(e.getKey(), e.getValue().asDouble());
            }
        } catch (IOException e) {
            md.append("> Não foi possível ler metas.yaml: ").append(e.getMessage()).append("\n\n");
        }
        return m;
    }

    // ------------------------------------------------------------------ 2. fatos

    private void fatos() {
        Map<String, Set<String>> fontes = new LinkedHashMap<>();
        Map<String, Set<String>> kinds = new LinkedHashMap<>();
        Map<String, Set<String>> exigidoEm = new LinkedHashMap<>();
        coletar(fontes, kinds, exigidoEm);
        md.append("## 2. Fatos\n\nFonte = de onde o jogador pode aprender o fato. Em negrito: fato que abre"
                + " ramificação e tem menos de 2 fontes (RF-123).\n\n");
        for (FactDef f : db.facts().values()) {
            Set<String> lista = fontes.getOrDefault(f.id(), Set.of());
            Set<String> tipos = kinds.getOrDefault(f.id(), Set.of());
            Set<String> exige = exigidoEm.getOrDefault(f.id(), Set.of());
            boolean fraco = !exige.isEmpty() && tipos.size() < 2;
            String nome = "`" + f.id() + "`";
            md.append("### ").append(fraco ? "**" + nome + "**" : nome).append(" (").append(f.layer()).append(")\n\n");
            md.append(f.versionList().isEmpty() ? "_sem texto_" : "> " + f.text(f.defaultVersion())).append("\n\n");
            md.append("- Fontes (").append(tipos.size()).append("): ");
            md.append(lista.isEmpty() ? "nenhuma" : String.join("; ", lista)).append('\n');
            if (!exige.isEmpty()) md.append("- Exigido em: ").append(String.join("; ", exige)).append('\n');
            if (fraco) md.append("- **Ramificação com menos de 2 fontes.**\n");
            md.append('\n');
        }
    }

    /**
     * Acha as fontes de cada fato. O validador guarda isso em estado privado, durante a conferência;
     * aqui o caminho é o mesmo (efeitos {@code learn} do jogador, conversas ambientes), refeito de forma
     * independente para não mexer na lógica dele.
     */
    private void coletar(Map<String, Set<String>> fontes, Map<String, Set<String>> kinds,
            Map<String, Set<String>> exigidoEm) {
        Map<String, List<String>> donos = new LinkedHashMap<>();
        for (NpcDef n : db.npcs().values()) {
            if (n.dialogue() != null) donos.computeIfAbsent(n.dialogue(), k -> new ArrayList<>()).add(n.id());
        }
        for (DialogueDef d : db.dialogues().values()) {
            List<String> quem = donos.get(d.id());
            String dono = quem == null ? "diálogo " + d.id() : "NPC " + String.join("/", quem);
            String kind = "dialogo:" + d.id();
            for (DialogueDef.Start s : d.start()) exigencias(s.when(), "diálogo " + d.id(), exigidoEm);
            for (DialogueDef.Node n : d.nodes().values()) {
                String onde = dono + ", nó " + n.id();
                efeitos(n.effects(), onde, kind, fontes, kinds);
                efeitos(n.onLeave(), onde, kind, fontes, kinds);
                for (DialogueDef.Start b : n.branch()) exigencias(b.when(), "diálogo " + d.id(), exigidoEm);
                for (DialogueDef.Choice c : n.choices()) {
                    exigencias(c.when(), "diálogo " + d.id(), exigidoEm);
                    efeitos(c.effects(), onde, kind, fontes, kinds);
                }
            }
        }
        for (ArcDef a : db.arcs().values()) {
            String kind = "arco:" + a.id();
            for (ArcDef.Stage s : a.stages().values()) {
                String onde = "arco " + a.id() + ", estágio " + s.id();
                efeitos(s.onEnter(), onde, kind, fontes, kinds);
                efeitos(s.onExit(), onde, kind, fontes, kinds);
                for (ArcDef.Daily d : s.onDay()) {
                    exigencias(d.when(), "arco " + a.id(), exigidoEm);
                    efeitos(d.effects(), onde, kind, fontes, kinds);
                }
                for (ArcDef.Transition t : s.transitions()) exigencias(t.when(), "arco " + a.id(), exigidoEm);
                if (s.timeout() != null) for (ArcDef.Option o : s.timeout().options()) {
                    exigencias(o.when(), "arco " + a.id(), exigidoEm);
                }
            }
        }
        for (ItemDef i : db.items().values()) {
            try {
                efeitos(i.useEffects(), (i.document() ? "documento " : "item ") + i.id(), "item:" + i.id(), fontes, kinds);
            } catch (RuntimeException e) { /* o validador reclama */ }
        }
        db.jobs().values().forEach(j -> {
            efeitos(j.finishEffects(), "trabalho " + j.id(), "trabalho:" + j.id(), fontes, kinds);
            exigencias(j.condition(), "trabalho " + j.id(), exigidoEm);
        });
        for (AmbientDef a : db.ambients().values()) {
            for (String ref : a.facts()) {
                adicionar(AmbientDef.factId(ref), "conversa ambiente " + a.id(), "conversa:" + a.id(), fontes, kinds);
            }
            exigencias(a.when(), "conversa " + a.id(), exigidoEm);
        }
        db.deeds().values().forEach(d -> {
            if (d.fact() != null) {
                fontes.computeIfAbsent(d.fact(), k -> new LinkedHashSet<>()).add("ato " + d.id() + " (não conta)");
            }
        });
        for (NpcDef n : db.npcs().values()) {
            for (NpcDef.Block b : n.blocks()) {
                try {
                    exigencias(b.condition(), "agenda de " + n.id(), exigidoEm);
                } catch (RuntimeException e) { /* o validador reclama */ }
            }
        }
        db.merchants().values().forEach(m -> exigencias(m.condition(), "comerciante " + m.id(), exigidoEm));
        db.containers().values().forEach(c -> exigencias(c.condition(), "contêiner " + c.id(), exigidoEm));
        db.areaEntries().values().forEach(e -> e.exitList()
                .forEach(x -> exigencias(x.condition(), "saída de " + e.id(), exigidoEm)));
        db.encounters().values().forEach(e -> exigencias(e.condition(), "encontro " + e.id(), exigidoEm));
    }

    private void efeitos(List<Effect> lista, String onde, String kind, Map<String, Set<String>> fontes,
            Map<String, Set<String>> kinds) {
        for (Effect e : lista) {
            if (e instanceof Effect.Learn l && "player".equals(l.who())) adicionar(l.fact(), onde, kind, fontes, kinds);
            else if (e instanceof Effect.Schedule s) efeitos(s.effects(), onde, kind, fontes, kinds);
        }
    }

    private static void adicionar(String fato, String onde, String kind, Map<String, Set<String>> fontes,
            Map<String, Set<String>> kinds) {
        fontes.computeIfAbsent(fato, k -> new LinkedHashSet<>()).add(onde);
        kinds.computeIfAbsent(fato, k -> new TreeSet<>()).add(kind);
    }

    private void exigencias(Condition c, String onde, Map<String, Set<String>> exigidoEm) {
        percorrer(c, x -> {
            if (x instanceof Condition.Knows k && "player".equals(k.who())) {
                exigidoEm.computeIfAbsent(k.fact(), f -> new TreeSet<>()).add(onde);
            }
        });
    }

    private static void percorrer(Condition c, Consumer<Condition> f) {
        f.accept(c);
        switch (c) {
            case Condition.All a -> a.of().forEach(x -> percorrer(x, f));
            case Condition.Any a -> a.of().forEach(x -> percorrer(x, f));
            case Condition.Not n -> percorrer(n.of(), f);
            default -> { }
        }
    }

    // ------------------------------------------------------------------ 3. arcos

    private void arcos() {
        md.append("## 3. Arcos\n\nLinha cheia: transição por condição. Linha tracejada: prazo (após N horas)."
                + " Linha grossa: o caminho do desfecho padrão, o que acontece se ninguém fizer nada.\n\n");
        for (ArcDef a : db.arcs().values()) {
            List<String> padrao = caminhoPadrao(a);
            String fim = padrao.isEmpty() ? null : padrao.get(padrao.size() - 1);
            boolean fimTerminal = fim != null && a.stage(fim) != null && a.stage(fim).terminal();
            md.append("### ").append(a.displayName()).append(" (`").append(a.id()).append("`")
                    .append(a.major() ? ", arco maior" : "").append(")\n\n");
            md.append("```mermaid\nflowchart TD\n");
            for (ArcDef.Stage s : a.stages().values()) {
                String rot = s.id();
                if (s.terminal()) rot += "<br/>desfecho: " + (s.outcome() == null ? "?" : s.outcome());
                if (fimTerminal && s.id().equals(fim)) rot += "<br/>(padrão)";
                if (s.id().equals(a.start())) rot += "<br/>(início)";
                md.append("  ").append(id(s.id())).append(s.terminal() ? "([\"" : "[\"").append(rot)
                        .append(s.terminal() ? "\"])" : "\"]").append('\n');
            }
            for (ArcDef.Stage s : a.stages().values()) {
                for (ArcDef.Transition t : s.transitions()) {
                    md.append("  ").append(id(s.id())).append(" -->|\"").append(limpar(condicao(t.when())))
                            .append("\"| ").append(id(t.to())).append('\n');
                }
                if (s.timeout() == null) continue;
                String seguinte = proximoPadrao(s);
                for (ArcDef.Option o : s.timeout().options()) {
                    String rot = "após " + numero(s.timeout().hours()) + "h"
                            + (o.conditional() ? ": " + condicao(o.when())
                                    : o.weight() > 0 && s.timeout().options().size() > 1
                                            ? " (peso " + numero(o.weight()) + ")" : "");
                    boolean noPadrao = padrao.contains(s.id()) && o.to().equals(seguinte) && !o.conditional();
                    md.append("  ").append(id(s.id())).append(noPadrao ? " ==>|\"" : " -.->|\"").append(limpar(rot))
                            .append("\"| ").append(id(o.to())).append('\n');
                }
            }
            md.append("```\n\n");
            if (fimTerminal) md.append("Desfecho padrão: **").append(fim).append("** (")
                    .append(a.stage(fim).outcome()).append(").\n\n");
        }
    }

    /** Estágios visitados seguindo só os prazos, sempre pela saída incondicional de maior peso. */
    private static List<String> caminhoPadrao(ArcDef a) {
        List<String> r = new ArrayList<>();
        String atual = a.start();
        while (atual != null && a.stage(atual) != null && !r.contains(atual)) {
            r.add(atual);
            atual = proximoPadrao(a.stage(atual));
        }
        return r;
    }

    private static String proximoPadrao(ArcDef.Stage s) {
        if (s.terminal() || s.timeout() == null) return null;
        ArcDef.Option melhor = null;
        for (ArcDef.Option o : s.timeout().options()) {
            if (!o.conditional() && o.weight() > 0 && (melhor == null || o.weight() > melhor.weight())) melhor = o;
        }
        return melhor == null ? null : melhor.to();
    }

    private static String id(String estagio) {
        return "s_" + estagio.replaceAll("[^A-Za-z0-9_]", "_");
    }

    private static String limpar(String s) {
        return s.replace("\"", "'").replace("|", "/");
    }

    /** Condição escrita pelo nome do tipo (a troca pela leitura em português é nesta linha). */
    private String condicao(Condition c) {
        return LeituraDeRegras.condicao(c, db);
    }

    private static String nomeDoTipo(Condition c) {
        String nome = c.getClass().getSimpleName();
        switch (c) {
            case Condition.All a -> {
                return a.of().isEmpty() ? "Sempre" : "All(" + juntar(a.of()) + ")";
            }
            case Condition.Any a -> {
                return "Any(" + juntar(a.of()) + ")";
            }
            case Condition.Not n -> {
                return "Not(" + nomeDoTipo(n.of()) + ")";
            }
            default -> { }
        }
        if (!c.getClass().isRecord()) return nome;
        List<String> valores = new ArrayList<>();
        try {
            for (RecordComponent rc : c.getClass().getRecordComponents()) {
                Object v = rc.getAccessor().invoke(c);
                if (v != null) valores.add(String.valueOf(v));
            }
        } catch (ReflectiveOperationException e) {
            return nome;
        }
        return nome + "(" + String.join(", ", valores) + ")";
    }

    private static String juntar(List<Condition> l) {
        List<String> r = new ArrayList<>();
        for (Condition c : l) r.add(nomeDoTipo(c));
        return String.join(", ", r);
    }

    // ------------------------------------------------------------------ 4. agendas

    private void agendas() {
        md.append("## 4. Agendas\n\nHoras cobertas pela rotina normal (blocos sem condição); o esperado é 24."
                + " Pontos citados que não existem no mapa aparecem na última coluna.\n\n");
        md.append("| NPC | Horas cobertas | Pontos inexistentes |\n|---|---:|---|\n");
        for (NpcDef n : db.npcs().values()) {
            int minutos = 0;
            for (int m = 0; m < 1440; m++) {
                try {
                    if (n.blockAt(m) != null) minutos++;
                } catch (RuntimeException e) {
                    break;
                }
            }
            Set<String> faltam = new TreeSet<>();
            for (NpcDef.Block b : n.blocks()) {
                if (b.at() == null || b.at().indexOf('/') <= 0) {
                    faltam.add(String.valueOf(b.at()));
                    continue;
                }
                AreaDef area = db.area(b.area());
                if (area == null || !area.spots().containsKey(b.spot())) faltam.add(b.at());
            }
            String horas = numero(Math.round(minutos / 60.0 * 100) / 100.0);
            md.append("| ").append(n.id()).append(" | ").append(minutos == 1440 ? horas : "**" + horas + "**")
                    .append(" | ").append(faltam.isEmpty() ? "" : "**" + String.join(", ", faltam) + "**").append(" |\n");
        }
        md.append('\n');
    }

    // ------------------------------------------------------------------ 5. nomes

    private void nomes() {
        Set<String> glossario = glossario();
        Map<String, List<String>> onde = new TreeMap<>();
        for (DialogueDef d : db.dialogues().values()) {
            for (DialogueDef.Node n : d.nodes().values()) {
                registrar(onde, n.text(), "diálogo " + d.id() + "#" + n.id());
                for (DialogueDef.Choice c : n.choices()) registrar(onde, c.text(), "diálogo " + d.id() + "#" + n.id());
            }
        }
        for (AmbientDef a : db.ambients().values()) {
            for (AmbientDef.Line l : a.lines()) registrar(onde, l.text(), "conversa " + a.id());
        }
        for (ItemDef i : db.items().values()) registrar(onde, i.text(), "documento " + i.id());
        Map<String, List<String>> fora = new TreeMap<>();
        for (Map.Entry<String, List<String>> e : onde.entrySet()) {
            if (!glossario.contains(e.getKey().toLowerCase(Locale.ROOT)) && !EXCECOES.contains(e.getKey())) {
                fora.put(e.getKey(), e.getValue());
            }
        }
        md.append("## 5. Nomes fora do glossário\n\nPalavras com inicial maiúscula no meio de frase, em falas e"
                + " documentos, que não estão em glossario.yaml. Podem ser nomes novos ou falsos positivos.\n\n");
        md.append("Total: ").append(fora.size()).append("\n\n");
        for (Map.Entry<String, List<String>> e : fora.entrySet()) {
            List<String> locais = new ArrayList<>(new LinkedHashSet<>(e.getValue()));
            md.append("- ").append(e.getKey()).append(" (").append(e.getValue().size()).append("x): ")
                    .append(String.join(", ", locais.subList(0, Math.min(3, locais.size())))).append('\n');
        }
        md.append('\n');
    }

    private Set<String> glossario() {
        Set<String> r = new TreeSet<>();
        Path f = contentDir.resolve("glossario.yaml");
        try {
            JsonNode raiz = YAML.readTree(f.toFile());
            for (JsonNode secao : raiz) for (JsonNode item : secao) {
                if (!item.hasNonNull("nome")) continue;
                for (Matcher m = PALAVRA.matcher(item.get("nome").asText()); m.find(); ) {
                    r.add(m.group().toLowerCase(Locale.ROOT));
                }
            }
        } catch (IOException | RuntimeException e) {
            md.append("> Não foi possível ler glossario.yaml: ").append(e.getMessage()).append("\n\n");
        }
        return r;
    }

    private static void registrar(Map<String, List<String>> onde, String texto, String local) {
        for (String p : palavrasNoMeio(texto)) onde.computeIfAbsent(p, k -> new ArrayList<>()).add(local);
    }

    /** Palavras com inicial maiúscula que não abrem frase; siglas e iniciais soltas ficam de fora. */
    static List<String> palavrasNoMeio(String texto) {
        List<String> r = new ArrayList<>();
        if (texto == null) return r;
        Matcher m = PALAVRA.matcher(texto);
        while (m.find()) {
            String p = m.group();
            if (p.length() < 2 || p.equals(p.toUpperCase(Locale.ROOT))) continue;
            if (abreFrase(texto, m.start())) continue;
            r.add(p);
        }
        return r;
    }

    private static boolean abreFrase(String t, int pos) {
        int i = pos - 1;
        while (i >= 0 && (Character.isWhitespace(t.charAt(i)) || "\"'“”‘’«»(—–-*_[".indexOf(t.charAt(i)) >= 0)) i--;
        return i < 0 || ".!?…\n".indexOf(t.charAt(i)) >= 0;
    }
}
