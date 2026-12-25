package etrava.client.ui.telas;

import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import etrava.client.ui.Foco;
import etrava.client.ui.Rotina;
import etrava.client.ui.Ui;
import etrava.sim.api.Command;
import etrava.sim.api.WorldView;
import etrava.sim.content.FactDef;
import etrava.sim.content.NpcDef;
import etrava.sim.world.KnowledgeEntry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * O caderno (PRD 10.2), no tema do V7: um livro aberto em duas páginas, com as abas-fita saindo da borda direita
 * (a aba atual mais comprida). A página da esquerda é a lista da aba (ouvi dizer, vi e li, pessoas, lugares,
 * documentos); a da direita, o detalhe do item escolhido, com a de quem veio e quando. Cada página rola sozinha.
 * Nos fatos, o jogador marca o que quer poder perguntar numa conversa ({@code onToggleMark}). Só registra o que o
 * personagem ouviu, viu e leu: nenhum objetivo, nenhuma instrução (RF-121, AT-20).
 * <p>
 * Teclado: cima e baixo andam na lista, esquerda e direita trocam de aba (também com o foco nas abas), Enter marca
 * o fato escolhido (ou abre o documento), Esc fecha.
 */
public final class TelaCaderno {
    public static final int ABAS = 7;
    /** As abas, na ordem: 0 ouvi dizer, 1 vi e li, 2 pessoas, 3 lugares, 4 documentos, 5 grupos (F4-07; some sem grupos), 6 práticas (S3; some sem saber nenhuma). */
    private static final String[] NOMES = {"ouvi", "vi", "pessoas", "lugares", "documentos", "grupos", "praticas"};

    /** Onde o foco do teclado fica depois de refazer a tela. */
    private enum ModoFoco { MANTER, ABA, PRIMEIRO, NENHUM }

    /** Um item da lista e o que o detalhe mostra dele; {@code fazer} é a ação do botão do detalhe (ou null). */
    private record Item(String chave, String linha1, boolean destaque, String linha2, String titulo, String sub,
            String corpo, boolean marcado, String acao, Runnable fazer, String acao2, Runnable fazer2) {
        Item(String chave, String linha1, boolean destaque, String linha2, String titulo, String sub, String corpo,
                boolean marcado, String acao, Runnable fazer) {
            this(chave, linha1, destaque, linha2, titulo, sub, corpo, marcado, acao, fazer, null, null);
        }
    }

    private final Contexto c;
    private final Table raiz = new Table();
    private Consumer<String> aoMarcar = f -> { };
    private Runnable aoFechar = () -> { };

    private int aba;
    /** Acabou de abrir: se a aba estiver vazia, vai para a primeira com alguma coisa escrita. */
    private boolean abrindo;
    /** As abas que aparecem, na ordem: grupos só para quem tem grupos (F4-07), práticas só para quem sabe alguma (S3). */
    private List<Integer> visiveis = List.of(0, 1, 2, 3, 4);
    /** Prática que espera a confirmação do custo: 1 = fica comigo, 2 = passa adiante, 0 = nenhuma. */
    private int armada;
    private int apertarDepois;
    private final String[] escolhaPorAba = new String[ABAS];
    private boolean pendente = true;
    private String assinatura = "";
    private ModoFoco modo = ModoFoco.NENHUM;
    private WorldView ultima;

    // o que está na tela
    private Foco foco;
    private ScrollPane lista, detalhe;
    private List<Item> itens = List.of();
    private final List<Table> linhas = new ArrayList<>();
    private Label dTitulo, dSub, dNota, dCorpo;
    private TextButton dAcao, dAcao2;
    private com.badlogic.gdx.scenes.scene2d.ui.Cell<Label> cSub;

    public TelaCaderno(Contexto c) {
        this.c = c;
        raiz.setFillParent(true);
        raiz.center();
        Ui.esconder(raiz);
    }

    public Table raiz() { return raiz; }

    /** Quem trata a marca de um fato (recebe o id do fato). */
    public void aoMarcar(Consumer<String> acao) { this.aoMarcar = acao; }

    /** O que Esc faz (fechar o caderno). */
    public void aoFechar(Runnable acao) { this.aoFechar = acao; }

    /** A tela precisa ser remontada (abriu, ou a janela mudou de tamanho). */
    public void invalidar() {
        pendente = true;
        modo = ModoFoco.MANTER;
    }

    /** Abre o caderno: o foco do teclado recomeça sem ninguém escolhido. */
    public void abrir() {
        abrindo = true;
        pendente = true;
        modo = ModoFoco.NENHUM;
    }

    public void irParaAba(int tab) {
        abrindo = false;
        aba = Math.floorMod(tab, ABAS);
        pendente = true;
        modo = ModoFoco.NENHUM;
    }

    public void mudarAba(int delta) {
        irParaAba(visiveis.get(Math.floorMod(visiveis.indexOf(aba) + delta, visiveis.size())));
    }

    /** Monta (se algo mudou) ou esconde. */
    public void atualizar(WorldView view, boolean aberto) {
        if (!aberto) {
            Ui.esconder(raiz);
            return;
        }
        List<Integer> mostra = new ArrayList<>(List.of(0, 1, 2, 3, 4));
        if (!gruposVisiveis(view).isEmpty()) mostra.add(5);
        if (!view.practices().isEmpty()) mostra.add(6);
        visiveis = mostra;
        if (!visiveis.contains(aba)) aba = 0;
        if (abrindo && itens(view).isEmpty()) {
            int antes = aba;
            for (int t : visiveis) {
                aba = t;
                if (!itens(view).isEmpty()) break;
                aba = antes;
            }
        }
        abrindo = false;
        String sig = view.knowledge().size() + "|" + view.markedFacts().size() + "|" + visiveis + "|" + view.grupos()
                + (aba == 6 ? "|" + view.practices() + view.inventory() : "");
        if (pendente || !sig.equals(assinatura)) {
            assinatura = sig;
            pendente = false;
            montar(view);
            if (apertarDepois != 0) apertar(apertarDepois);
            apertarDepois = 0;
        }
        raiz.setVisible(true);
    }

    // ---------------------------------------------------------------- montagem

    private void montar(WorldView view) {
        var tema = c.tema;
        ultima = view;
        boolean manter = modo == ModoFoco.MANTER;
        int focado = foco == null ? -1 : foco.indice();
        float rolado = lista == null || !manter ? 0 : lista.getScrollY();
        raiz.clearChildren();
        linhas.clear();
        foco = c.ui.foco().aoFechar(aoFechar);
        itens = itens(view);
        String esc = escolhaPorAba[aba];
        if (itens.stream().noneMatch(i -> i.chave().equals(esc))) escolhaPorAba[aba] = itens.isEmpty() ? null : itens.get(0).chave();

        // medidas: o livro e a coluna de abas juntos cabem na tela, centrados, com largura máxima
        float lh = tema.fonte.getLineHeight();
        float textoMax = 0;
        for (String n : NOMES) textoMax = Math.max(textoMax, new GlyphLayout(tema.fonte, c.texts.get("caderno.aba." + n)).width);
        int[] pa = tema.pad("ui.aba");
        float abaLarg = (float) Math.ceil(textoMax) + pa[0] + pa[1] + 2, abaAtivaLarg = abaLarg + 12, encosto = 8;
        // largura máxima: nunca mais larga que 1,75 vezes a altura da tela (21:9 não estica o livro)
        float total = Math.min(Math.min(c.stage.getWidth() * 0.97f, 64 * lh), c.stage.getHeight() * 1.75f);
        float livroL = Math.max(200, total - abaAtivaLarg + encosto);
        float pw = (float) Math.floor(livroL / 2), ph = c.ui.altura(c.stage, 0.92f, 34);

        // página da esquerda: a lista
        Table esq = c.ui.fundo("ui.livro_esq");
        esq.top();
        esq.add(new Label(c.texts.get("caderno.aba." + NOMES[aba]), tema.tituloPapel)).left().growX().row();
        esq.add(c.ui.divisoria()).growX().padTop(2).padBottom(4).row();
        Table col = new Table();
        col.top().left();
        col.defaults().left().growX();
        if (itens.isEmpty()) {
            Label vazio = new Label(c.texts.get("caderno.vazio"), tema.tintaPapelSuave);
            vazio.setWrap(true);
            col.add(vazio).padTop(4).row();
        }
        for (Item it : itens) col.add(linha(it)).padBottom(2).row();
        lista = c.ui.rolagem(col);
        esq.add(lista).grow().row();

        // página da direita: o detalhe
        Table dir = c.ui.fundo("ui.livro_dir");
        dir.top();
        dTitulo = new Label("", tema.tituloPapel);
        dTitulo.setWrap(true);
        dSub = new Label("", tema.tintaPapelSuave);
        dSub.setWrap(true);
        dNota = new Label(c.texts.get("caderno.marcado"), tema.ferrugemPapel);
        dNota.setWrap(true);
        dCorpo = new Label("", tema.tintaPapel);
        dCorpo.setWrap(true);
        dir.add(dTitulo).growX().row();
        dir.add(c.ui.divisoria()).growX().padTop(2).padBottom(4).row();
        cSub = dir.add(dSub).growX();
        dir.row();
        Table texto = new Table();
        texto.top().left();
        texto.defaults().left().growX();
        texto.add(dCorpo).padTop(4).row();
        texto.add(dNota).padTop(6).row();
        detalhe = c.ui.rolagem(texto);
        dir.add(detalhe).grow().row();
        dAcao = c.botao("", this::acionar);
        dAcao2 = c.botao("", () -> escolhido().fazer2().run());
        Table acoes = new Table();
        acoes.add(dAcao2).padRight(6);
        acoes.add(dAcao);
        dir.add(acoes).right().padTop(6).row();
        dir.add(c.ui.teclas(c.texts.get(aba == 6 ? "caderno.dica_pratica" : "caderno.dica"), true)).right().padTop(4);

        Table livro = new Table();
        livro.add(esq).size(pw, ph);
        livro.add(dir).size(pw, ph);

        // o foco: as linhas, o botão do detalhe, depois as abas
        for (int i = 0; i < itens.size(); i++) {
            Item it = itens.get(i);
            foco.adicionar(linhas.get(i), () -> ativar(it.chave()), d -> mudar(d, ModoFoco.PRIMEIRO));
        }
        foco.adicionar(dAcao);
        foco.adicionar(dAcao2);
        foco.aoFocar(i -> {
            if (i < itens.size()) selecionar(itens.get(i).chave());
        });

        // as abas-fita saem da borda direita do livro, por cima dele
        Table abas = new Table();
        abas.top().left();
        for (int i : visiveis) {
            int destino = i;
            final TextButton[] ref = new TextButton[1];
            TextButton b = new TextButton(c.texts.get("caderno.aba." + NOMES[i]), c.tema.aba);
            ref[0] = b;
            b.getLabel().setAlignment(Align.left);
            b.setProgrammaticChangeEvents(false);
            b.setChecked(i == aba);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (destino != aba) irParaAba(destino);
                    else ref[0].setChecked(true); // clicar na aba atual não a desmarca
                }
            });
            abas.add(b).left().width(i == aba ? abaAtivaLarg : abaLarg).padBottom(3).row();
            foco.adicionar(b, () -> irParaAba(destino), d -> mudar(d, ModoFoco.ABA));
        }
        Table conj = new Table();
        conj.top();
        conj.add(livro);
        conj.add(abas).top().padLeft(-encosto).padTop(22);
        raiz.add(conj);
        raiz.addActor(foco);

        selecionar(escolhaPorAba[aba]);
        int n = itens.size(), total2 = n + 2 + visiveis.size(), naAba = n + 2 + visiveis.indexOf(aba);
        switch (modo) {
            case MANTER -> foco.restaurar(focado < total2 ? focado : -1);
            case ABA -> foco.restaurar(naAba);
            case PRIMEIRO -> foco.restaurar(n > 0 ? 0 : naAba);
            default -> foco.restaurar(-1);
        }
        modo = ModoFoco.MANTER;
        raiz.validate();
        raiz.invalidateHierarchy();
        raiz.validate();
        Contexto.rolarPara(raiz, lista, rolado);
    }

    /** Troca de aba por tecla (setas): o foco acompanha. */
    private void mudar(int delta, ModoFoco depois) {
        mudarAba(delta);
        modo = depois;
    }

    // ---------------------------------------------------------------- itens

    private List<Item> itens(WorldView view) {
        List<Item> r = new ArrayList<>();
        switch (aba) {
            case 0, 1 -> {
                for (KnowledgeEntry k : view.knowledge()) {
                    boolean visto = !k.certainty().equals("rumor") && !k.certainty().equals("claim");
                    if (visto != (aba == 1)) continue;
                    FactDef fato = c.content.facts().get(k.fact());
                    if (fato == null) continue;
                    boolean marcado = view.markedFacts().contains(k.fact());
                    String dia = c.texts.get("caderno.dia", k.day()), fonte = fonte(k), texto = fato.text(k.version());
                    r.add(new Item(k.fact(), (marcado ? "* " : "") + dia + " · " + fonte, false, texto, dia, fonte, texto, marcado,
                            c.texts.get(marcado ? "caderno.desmarcar" : "caderno.marcar"), () -> aoMarcar.accept(k.fact())));
                }
            }
            case 2 -> {
                for (NpcDef npc : c.content.npcs().values()) {
                    if (!view.flag("conheceu." + npc.id())) continue;
                    String estado = switch (String.valueOf(view.npcStatus(npc.id()))) {
                        case "departed" -> c.texts.get("pessoas.partiu");
                        case "dead" -> c.texts.get("pessoas.morreu");
                        default -> "";
                    };
                    int op = view.opinion(npc.id());
                    String humor = c.texts.get(op >= 40 ? "pessoas.gosta" : op >= 10 ? "pessoas.simpatia"
                            : op > -10 ? "pessoas.neutro" : op > -40 ? "pessoas.desconfia" : "pessoas.detesta");
                    String sobre = npc.about() != null ? npc.about() : "";
                    r.add(new Item(npc.id(), npc.displayName() + (estado.isEmpty() ? "" : " · " + estado), true,
                            (sobre.isEmpty() ? "" : sobre + " ") + humor, npc.displayName(), estado,
                            (sobre.isEmpty() ? "" : sobre + "\n\n") + humor, false, null, null));
                }
            }
            case 3 -> {
                Map<String, List<String>> porLugar = new LinkedHashMap<>();
                for (var e : c.content.areaEntries().values()) {
                    if (!view.flag("visitou." + e.id())) continue;
                    String lugar = e.place() != null ? e.place() : e.displayName();
                    porLugar.computeIfAbsent(lugar, k -> new ArrayList<>()).add(e.displayName());
                }
                for (Map.Entry<String, List<String>> e : porLugar.entrySet()) {
                    List<String> partes = e.getValue().stream().filter(n -> !n.equals(e.getKey())).toList(); // o próprio nome não repete
                    r.add(new Item(e.getKey(), e.getKey(), true, String.join(" · ", partes), e.getKey(), "",
                            String.join("\n", partes), false, null, null));
                }
            }
            case 5 -> {
                for (var g : gruposVisiveis(view)) {
                    String palavra = c.texts.get("grupo.palavra." + Rotina.palavraDoGrupo(view.grupos().getOrDefault(g.id(), g.start())));
                    r.add(new Item(g.id(), g.name(), true, palavra, g.name(), "", c.texts.get("grupo.detalhe", palavra), false, null, null));
                }
            }
            case 6 -> {
                for (String id : view.practices()) {
                    var p = c.content.practices().get(id);
                    if (p != null) r.add(pratica(p, view));
                }
            }
            default -> {
                for (String id : view.inventory().keySet()) {
                    var item = c.content.items().get(id);
                    if (item == null || !item.document()) continue;
                    String desc = item.description() == null ? "" : item.description();
                    r.add(new Item(id, item.displayName(), true, desc, item.displayName(), "", desc, false,
                            c.texts.get("caderno.ler"), () -> c.comando.accept(new Command.UseItem(id))));
                }
            }
        }
        return r;
    }

    /**
     * Uma prática (S3): o que pede, quanto tempo leva, o que custa e com quem fica o custo — antes de fazer. Se o
     * custo passa adiante, o caderno diz que passa, nunca para quem.
     */
    private Item pratica(etrava.sim.content.PracticeDef p, WorldView view) {
        var custo = p.cost();
        String peso = custo == null ? "" : c.texts.get("custo." + custo.kind() + (custo.amount() == 1 ? ".um" : ""), Contexto.numero(custo.amount()));
        boolean sempreDesvia = custo != null && "redirected".equals(custo.bearer());
        boolean temNo = p.redirect() != null && view.inventory().getOrDefault(p.redirect().with().item(), 0) > 0;
        StringBuilder corpo = new StringBuilder(p.about() == null ? "" : p.about() + "\n\n");
        var pede = p.needs();
        if (pede != null && pede.item() != null) {
            var item = c.content.items().get(pede.item());
            corpo.append(c.texts.get("pratica.pede", item == null ? pede.item() : item.displayName(), pede.itemQty(),
                    view.inventory().getOrDefault(pede.item(), 0))).append("\n");
        }
        if (pede != null && pede.skill() != null) {
            var h = c.content.skills().skill(pede.skill().name());
            corpo.append(c.texts.get("pratica.mao", h == null ? pede.skill().name() : h.displayName(), Contexto.numero(pede.skill().min()),
                    (int) Math.floor(view.skills().getOrDefault(pede.skill().name(), 0.0)))).append("\n");
        }
        corpo.append(c.texts.get(p.hours() == 1 ? "pratica.leva_uma" : "pratica.leva", Contexto.numero(p.hours())));
        if (custo != null) corpo.append("\n\n").append(c.texts.get("pratica.custa", peso)).append("\n")
                .append(c.texts.get(sempreDesvia ? "pratica.fica.outro" : "pratica.fica." + custo.bearer()));
        if (custo != null && temNo && !sempreDesvia)
            corpo.append("\n").append(c.texts.get(p.redirect().leakOrZero() > 0 ? "pratica.no_volta" : "pratica.no"));
        boolean dois = custo != null && temNo && !sempreDesvia;
        return new Item(p.id(), p.displayName(), true, peso, p.displayName(), "", corpo.toString(), false,
                c.texts.get("pratica.fazer"), () -> confirmar(p.id(), 1, sempreDesvia ? "pratica.confirma.outro" : "pratica.confirma.eu", peso),
                dois ? c.texts.get("pratica.passar") : null, dois ? () -> confirmar(p.id(), 2, "pratica.confirma.outro", peso) : null);
    }

    /** O primeiro aperto mostra o preço; o segundo, no mesmo botão, faz. */
    private void confirmar(String id, int qual, String aviso, String peso) {
        if (armada == qual) {
            armada = 0;
            aoFechar.run();
            c.comando.accept(new Command.Practice(id, null, qual == 2));
            return;
        }
        armada = qual;
        dNota.setText(c.texts.get(aviso, peso));
        dNota.setVisible(true);
        Item it = escolhido();
        dAcao.setText(qual == 1 ? c.texts.get("pratica.confirmar") : it.acao());
        if (it.acao2() != null) dAcao2.setText(qual == 2 ? c.texts.get("pratica.confirmar") : it.acao2());
        raiz.validate();
        detalhe.setScrollY(detalhe.getMaxY());
    }

    private Item escolhido() {
        for (Item it : itens) if (it.chave().equals(escolhaPorAba[aba])) return it;
        return null;
    }

    /** Os grupos do caderno: os da região da origem e os que já mudaram (sem número, só a palavra). */
    private List<etrava.sim.content.GroupDef> gruposVisiveis(WorldView view) {
        String origem = view instanceof etrava.sim.world.World w ? w.origin : null;
        return Rotina.gruposVisiveis(c.content.groups(), view.grupos(), Rotina.regiaoDaOrigem(c.content, origem));
    }

    /** "Fulano disse:", "Ouvi de passagem:"… — de onde veio a anotação (RF-104). */
    private String fonte(KnowledgeEntry k) {
        String src = k.source();
        if (src.startsWith("npc:")) {
            NpcDef npc = c.content.npcs().get(src.substring(4));
            String nome = npc != null ? npc.displayName() : src.substring(4);
            return c.texts.get(k.certainty().equals("rumor") ? "fonte.rumor" : "fonte.claim", nome);
        }
        if (src.startsWith("conversa:")) return c.texts.get("fonte.conversa");
        return switch (k.certainty()) {
            case "witnessed" -> c.texts.get("fonte.witnessed");
            case "read" -> c.texts.get("fonte.read");
            case "verified" -> c.texts.get("fonte.verified");
            default -> c.texts.get("fonte.mundo");
        };
    }

    // ---------------------------------------------------------------- lista e detalhe

    /** O começo do texto para a lista (até uma frase curta, cortado numa palavra); o resto está no detalhe. */
    private static String previa(String texto) {
        final int max = 96;
        String t = texto.replace("\n", " ");
        if (t.length() <= max) return t;
        int corte = t.lastIndexOf(' ', max);
        return t.substring(0, corte > 40 ? corte : max).stripTrailing() + "…";
    }

    private Table linha(Item it) {
        var tema = c.tema;
        var sobre = tema.peca(tema.pele() == null ? "ui.pergaminho_escuro" : "ui.bilhete"); // na pele escura o poço escuro não serve de fundo para tinta de papel
        Table l = new Table();
        l.pad(3, 6, 4, 6);
        l.left();
        l.defaults().left().growX();
        Label a = new Label(it.linha1(), it.destaque() || it.marcado() ? tema.ferrugemPapel : tema.tintaPapelSuave);
        Label b = new Label(previa(it.linha2()), it.marcado() ? tema.ferrugemPapel : tema.tintaPapel);
        a.setWrap(true);
        b.setWrap(true);
        l.add(a).row();
        if (!it.linha2().isEmpty()) l.add(b).row();
        l.setTouchable(Touchable.enabled);
        l.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                ativar(it.chave());
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                super.enter(event, x, y, pointer, from);
                if (!it.chave().equals(escolhaPorAba[aba])) l.setBackground(sobre);
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor to) {
                super.exit(event, x, y, pointer, to);
                if (!it.chave().equals(escolhaPorAba[aba])) l.setBackground((com.badlogic.gdx.scenes.scene2d.utils.Drawable) null);
            }
        });
        linhas.add(l);
        return l;
    }

    /** Marca a linha escolhida e mostra o detalhe dela, sem refazer a tela. */
    private void selecionar(String chave) {
        escolhaPorAba[aba] = chave;
        Item sel = null;
        for (int i = 0; i < itens.size(); i++) {
            boolean s = itens.get(i).chave().equals(chave);
            linhas.get(i).setBackground(s ? c.tema.peca(c.tema.pele() == null ? "ui.encaixe" : "ui.bilhete") : null);
            if (s) sel = itens.get(i);
        }
        boolean mudou = sel != null && !sel.titulo().contentEquals(dTitulo.getText());
        if (sel == null) {
            dTitulo.setText("");
            dSub.setText("");
            cSub.height(com.badlogic.gdx.scenes.scene2d.ui.Value.zero);
            dCorpo.setText(itens.isEmpty() ? "" : c.texts.get("caderno.sem_selecao"));
            dNota.setVisible(false);
            dAcao.setVisible(false);
            dAcao2.setVisible(false);
            return;
        }
        dTitulo.setText(sel.titulo());
        dSub.setText(sel.sub());
        cSub.height(sel.sub().isEmpty() ? com.badlogic.gdx.scenes.scene2d.ui.Value.zero : com.badlogic.gdx.scenes.scene2d.ui.Value.prefHeight);
        dCorpo.setText(sel.corpo());
        armada = 0;
        dNota.setText(c.texts.get("caderno.marcado"));
        dNota.setVisible(sel.marcado());
        dAcao2.setVisible(sel.acao2() != null);
        if (sel.acao2() != null) dAcao2.setText(sel.acao2());
        dAcao.setVisible(sel.acao() != null);
        if (sel.acao() != null) dAcao.setText(sel.acao());
        dCorpo.invalidateHierarchy();
        if (mudou) detalhe.setScrollY(0);
    }

    /** Clicar (ou Enter) numa linha escolhe; na que já está escolhida, faz a ação do detalhe (marcar, ler). */
    private void ativar(String chave) {
        if (!chave.equals(escolhaPorAba[aba])) {
            selecionar(chave);
            return;
        }
        if (aba != 6) acionar(); // prática custa caro: só pelo botão
    }

    /** Aperta o botão 1 ou 2 do detalhe (capturas e testes). */
    public void apertar(int botao) {
        if (pendente) { // ainda não montou: aperta assim que montar
            apertarDepois = botao;
            return;
        }
        Item it = escolhido();
        Runnable r = it == null ? null : botao == 2 ? it.fazer2() : it.fazer();
        if (r != null) r.run();
    }

    private void acionar() {
        for (Item it : itens)
            if (it.chave().equals(escolhaPorAba[aba]) && it.fazer() != null) {
                it.fazer().run();
                return;
            }
    }
}
