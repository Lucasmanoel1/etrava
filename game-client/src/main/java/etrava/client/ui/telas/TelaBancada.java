package etrava.client.ui.telas;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import etrava.client.ui.Foco;
import etrava.client.ui.Ui;
import etrava.sim.api.Command;
import etrava.sim.api.WorldView;
import etrava.sim.content.ItemDef;
import etrava.sim.content.RecipeDef;
import etrava.sim.economy.Economy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A bancada (F4-08), no tema do V7: duas abas num painel de madeira. <em>Consertar</em> lista o que tem desgaste
 * (do que se carrega e do que se veste) com o material que o conserto gasta e se o Ofício basta para zerar ou só
 * pela metade; <em>Fazer</em> lista as receitas, e as que não dá para fazer ficam em cinza com o motivo.
 * Clicar (ou Enter) dispara {@code Repair} ou {@code Craft}. Abre ao usar um prop de bancada; o jogo fica parado
 * enquanto a tela está aberta (os comandos valem, como na mochila).
 */
public final class TelaBancada {
    private static final String CONSERTAR = "consertar", FAZER = "fazer";

    private final Contexto c;
    private final Table raiz = new Table();
    private String assinatura = "";
    private String aba = CONSERTAR;
    private Foco foco;
    private Runnable aoFechar = () -> { };
    private ScrollPane lista;

    public TelaBancada(Contexto c) {
        this.c = c;
        raiz.setFillParent(true);
        raiz.center();
        Ui.esconder(raiz);
    }

    public Table raiz() { return raiz; }

    public void aoFechar(Runnable acao) { this.aoFechar = acao; }

    public void invalidar() { assinatura = ""; }

    /** A aba aberta ({@code consertar} ou {@code fazer}); para o console e as capturas. */
    public void aba(String nome) {
        aba = FAZER.equals(nome) ? FAZER : CONSERTAR;
        assinatura = "";
    }

    /** Monta (quando algo mudou) ou esconde. */
    public void atualizar(WorldView view, Economy eco, boolean mostrar) {
        if (!mostrar || eco == null) {
            Ui.esconder(raiz);
            assinatura = "";
            foco = null;
            return;
        }
        String sig = aba + "|" + view.inventory() + "|" + view.equipment() + "|" + oficio(view, "oficio") + "|" + desgastes(view, eco);
        if (!sig.equals(assinatura)) {
            montar(view, eco);
            assinatura = sig;
        }
        raiz.setVisible(true);
    }

    private static int oficio(WorldView view, String habilidade) {
        return (int) Math.floor(view.skills().getOrDefault(habilidade, 0.0));
    }

    private String desgastes(WorldView view, Economy eco) {
        StringBuilder sb = new StringBuilder();
        for (String id : itensDeUso(view)) sb.append(id).append('=').append(Math.round(eco.desgaste().de(id))).append(';');
        return sb.toString();
    }

    /** Os itens que se tem, no corpo ou na mochila, sem repetir. */
    private Set<String> itensDeUso(WorldView view) {
        Set<String> ids = new LinkedHashSet<>();
        for (String e : view.equipment().values()) if (e != null) ids.add(e);
        view.inventory().forEach((id, q) -> { if (q > 0) ids.add(id); });
        return ids;
    }

    private String nomeDe(String itemId) {
        ItemDef d = c.content.items().get(itemId);
        return d == null ? itemId : d.displayName();
    }

    private String nomeDaHabilidade(String id) {
        for (var s : c.content.skills().list()) if (s.id().equals(id)) return s.displayName();
        return id;
    }

    private void montar(WorldView view, Economy eco) {
        var tema = c.tema;
        int focado = foco == null ? -1 : foco.indice();
        float rolado = lista == null ? 0 : lista.getScrollY();
        raiz.clearChildren();
        foco = c.ui.foco().aoFechar(aoFechar);

        Table painel = c.ui.painel(c.texts.get("bancada.titulo"));
        float largura = c.ui.largura(c.stage, 0.86f, 36), altura = c.ui.altura(c.stage, 0.9f, 26);

        Table abas = new Table();
        abas.left();
        for (String nome : new String[] {CONSERTAR, FAZER}) {
            TextButton b = new TextButton(c.texts.get("bancada.aba." + nome), tema.aba);
            b.setChecked(nome.equals(aba));
            b.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    escolherAba(nome);
                }
            });
            foco.adicionar(b, () -> escolherAba(nome));
            abas.add(b).padRight(1);
        }
        painel.add(abas).left().growX().padBottom(2).row();

        Table itens = new Table();
        itens.top().left();
        itens.defaults().left().growX();
        int mostradas = CONSERTAR.equals(aba) ? consertos(itens, view, eco) : receitas(itens, view);
        if (mostradas == 0)
            itens.add(new Label(c.texts.get(CONSERTAR.equals(aba) ? "bancada.nada" : "bancada.sem_receitas"), tema.tintaSuave)).pad(4).row();
        lista = c.ui.rolagem(itens);
        Table fundo = c.ui.fundo("ui.pergaminho_escuro");
        fundo.add(lista).grow();
        painel.add(fundo).grow().row();

        Table rodape = new Table();
        rodape.add(new Label(c.texts.get("bancada.oficio", nomeDaHabilidade("oficio"), oficio(view, "oficio")), tema.tinta)).left().growX();
        Label dica = new Label(c.texts.get("bancada.dica"), tema.tintaSuave);
        dica.setWrap(true);
        dica.setAlignment(Align.right);
        rodape.add(dica).growX().padLeft(12);
        painel.add(rodape).growX().padTop(6);

        painel.addActor(foco);
        raiz.add(painel).width(largura).height(altura);
        foco.restaurar(focado);
        raiz.validate();
        Contexto.rolarPara(raiz, lista, rolado);
    }

    private void escolherAba(String nome) {
        if (nome.equals(aba)) return;
        aba = nome;
        assinatura = "";
    }

    // ---------------------------------------------------------------- consertar

    private int consertos(Table itens, WorldView view, Economy eco) {
        int n = 0;
        double oficio = view.skills().getOrDefault("oficio", 0.0);
        for (String id : itensDeUso(view)) {
            ItemDef def = c.content.items().get(id);
            double gasto = eco.desgaste().de(id);
            if (def == null || !def.wears() || gasto <= 0) continue;
            String material = null;
            for (String m : def.repairMaterials())
                if (view.inventory().getOrDefault(m, 0) > 0) { material = m; break; }
            boolean pode = material != null;
            String gasta = nomeDe(material != null ? material : def.repairMaterials().get(0));
            String linha2 = pode ? c.texts.get("bancada.gasta", gasta) : c.texts.get("bancada.sem_material", gasta);
            String linha3 = oficio >= def.repairSkillMin() ? c.texts.get("bancada.zera")
                    : c.texts.get("bancada.metade", def.repairSkillMin());
            Runnable acao = pode ? () -> c.comando.accept(new Command.Repair(id)) : null;
            itens.add(linha(id, nomeDe(id) + "  " + c.texts.get("bancada.desgaste", Math.round(gasto)), linha2, linha3,
                    pode, !pode || oficio < def.repairSkillMin(), acao)).padBottom(2).row();
            n++;
        }
        return n;
    }

    // ---------------------------------------------------------------- fazer

    private int receitas(Table itens, WorldView view) {
        List<Object[]> feitas = new ArrayList<>(), cinzas = new ArrayList<>();
        for (RecipeDef r : c.content.recipes().values()) {
            String motivo = motivo(r, view);
            (motivo == null ? feitas : cinzas).add(new Object[] {r, motivo});
        }
        feitas.addAll(cinzas); // as que dá para fazer vão na frente; a ordem do conteúdo se mantém em cada grupo
        for (Object[] par : feitas) {
            RecipeDef r = (RecipeDef) par[0];
            String motivo = (String) par[1];
            StringBuilder in = new StringBuilder();
            for (RecipeDef.Stack s : r.inList()) {
                if (in.length() > 0) in.append(", ");
                in.append(nomeDe(s.item())).append(" x").append(s.amount());
            }
            String horas = Contexto.kg(r.hoursOrDefault());
            String nome = nomeDe(r.out().item()) + (r.out().amount() > 1 ? " x" + r.out().amount() : "");
            String linha2 = c.texts.get("bancada.receita", in, horas, nomeDaHabilidade(r.skillId()), r.minSkill());
            Runnable acao = motivo != null ? null : () -> c.comando.accept(new Command.Craft(r.id()));
            itens.add(linha(r.out().item(), nome, linha2, motivo, motivo == null, true, acao)).padBottom(2).row();
        }
        return feitas.size();
    }

    /** Por que não dá para fazer a receita agora; null se dá. */
    private String motivo(RecipeDef r, WorldView view) {
        for (RecipeDef.Stack s : r.inList())
            if (view.inventory().getOrDefault(s.item(), 0) < s.amount()) return c.texts.get("bancada.sem_material", nomeDe(s.item()));
        int tem = oficio(view, r.skillId());
        if (tem < r.minSkill()) return c.texts.get("bancada.sem_oficio", nomeDaHabilidade(r.skillId()), r.minSkill(), tem);
        return null;
    }

    // ---------------------------------------------------------------- linha

    /** Uma linha de lista: ícone emoldurado, até três linhas de texto; cinza e sem ação quando não dá. */
    private Table linha(String itemId, String titulo, String segunda, String terceira, boolean pode,
            boolean alerta, Runnable acao) {
        var tema = c.tema;
        Table linha = new Table();
        linha.left();
        linha.pad(2, 2, 2, 4);
        linha.add(c.iconeEmoldurado(itemId, false)).padRight(6).top();
        Table info = new Table();
        info.left();
        info.defaults().left().growX();
        Label nome = new Label(titulo, pode ? tema.tinta : tema.tintaSuave);
        nome.setWrap(true);
        info.add(nome).row();
        if (segunda != null) {
            Label l = new Label(segunda, tema.tintaSuave);
            l.setWrap(true);
            info.add(l).row();
        }
        if (terceira != null) {
            Label l = new Label(terceira, alerta ? tema.ferrugem : tema.tintaSuave);
            l.setWrap(true);
            info.add(l).row();
        }
        linha.add(info).growX();
        c.clicavel(linha, acao);
        linha.setTouchable(Touchable.enabled);
        foco.adicionar(linha, acao);
        return linha;
    }
}
