package etrava.client.ui.telas;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TiledDrawable;
import com.badlogic.gdx.utils.Align;
import etrava.client.ui.Foco;
import etrava.client.ui.Ui;
import etrava.sim.api.WorldView;
import etrava.sim.content.ContentDb;
import etrava.sim.content.LocationDef;
import java.util.ArrayList;
import java.util.List;

/**
 * O mapa ilustrado (M, RF-385), no tema do V7, em duas abas (R1-08):
 * <ul>
 *   <li><b>Comarca</b>: a ilustração numa moldura, sem deformar, as marcas das áreas por onde o jogador já passou
 *   (o {@code mapPos} da área) com o nome numa etiqueta pequena de pergaminho e, onde ele está, um aro e o nome em
 *   ferrugem.</li>
 *   <li><b>Região</b>: o papel da região (ainda sem ilustração: o pergaminho do tema), só os lugares que o jogador
 *   conhece ({@link WorldView#knownLocations()}) no {@code mapPos} do lugar, com o nome. Lugar não conhecido não
 *   aparece; onde não há nada, o papel fica em branco.</li>
 * </ul>
 * Nenhum objetivo, nada que pisca. Teclado: as setas e o Tab chegam às abas; com o foco numa aba, esquerda e direita
 * trocam de aba e Enter abre a focada.
 */
public final class TelaMapa {
    private static final Logger LOG = LoggerFactory.getLogger(TelaMapa.class);
    /** As abas, na ordem. */
    public static final int COMARCA = 0, REGIAO = 1;
    private static final String[] NOMES = {"comarca", "regiao"};

    private final Contexto c;
    private final Table raiz = new Table();
    private int aba = COMARCA;
    private WorldView ultima;
    private Foco foco;

    private record Marca(double x, double y, String nome, boolean aqui) {}

    public TelaMapa(Contexto c) {
        this.c = c;
        raiz.setFillParent(true);
        raiz.center();
        Ui.esconder(raiz);
    }

    public Table raiz() { return raiz; }

    public void mostrar(boolean visivel) { Ui.mostrar(raiz, visivel); }

    /** A aba atual ({@link #COMARCA} ou {@link #REGIAO}). */
    public int aba() { return aba; }

    /** Escolhe a aba; a tela é refeita na próxima montagem. */
    public void aba(int qual) { aba = Math.floorMod(qual, NOMES.length); }

    /** Troca de aba e refaz a tela já (clique e teclado). */
    private void irParaAba(int qual, boolean focarAba) {
        aba(qual);
        if (ultima == null) return;
        boolean usavaTeclado = foco != null && foco.indice() >= 0;
        montar(ultima);
        if (focarAba || usavaTeclado) foco.restaurar(aba);
    }

    public void montar(WorldView view) {
        ultima = view;
        raiz.clearChildren();
        JsonNode cidade = cidade(view); // D-262: cidade com planta própria (Fornal) mostra a planta, sem abas
        boolean semMapa = cidade == null && semIlustracao(view); // D-231: região sem mapa desenhado mostra só a lista
        boolean semAbas = semMapa || cidade != null;
        if (semAbas) aba = COMARCA;
        var tema = c.tema;
        Stage stage = c.stage;
        Texture arte = c.assets.texture(cidade != null ? "ilustracao.cidade_" + lugarAtual(view).id() : "ilustracao.mapa");
        float aspecto = arte == null ? 16f / 9f : (float) arte.getWidth() / arte.getHeight();

        int[] pm = tema.pad("ui.painel_madeira"), pr = tema.pad("ui.moldura_retrato"), pa = tema.pad("ui.aba");
        float lh = tema.fonte.getLineHeight();
        float abaA = lh + pa[2] + pa[3];
        float painelMax = c.ui.largura(stage, 0.94f, 80);
        float livreL = painelMax - pm[0] - pm[1] - pr[0] - pr[1];
        // altura: o painel todo cabe em 94% da tela (título, divisória, abas, dica e recuos incluídos)
        float livreA = stage.getHeight() * 0.94f - pm[2] - pm[3] - pr[2] - pr[3] - (lh + 12) - (abaA + 4) - (lh + 8);
        float w = Math.max(80, Math.min(livreL, livreA * aspecto)), h = w / aspecto;

        Group mapa = cidade != null ? planta(view, cidade, arte, w, h)
                : semMapa ? lista(view, w, h) : aba == REGIAO ? regiao(view, w, h) : comarca(view, arte, w, h);

        foco = c.ui.foco();
        Table painel = c.ui.painel(semAbas ? lugarAtual(view).displayName() : c.texts.get("mapa.titulo"));
        Table abas = new Table();
        abas.left().bottom();
        float textoMax = 0; // as abas com a mesma largura; a atual um pouco mais comprida e mais alta, como no caderno
        for (String n : NOMES) textoMax = Math.max(textoMax, new GlyphLayout(tema.fonte, c.texts.get("mapa.aba." + n)).width);
        float abaLarg = (float) Math.ceil(textoMax) + pa[0] + pa[1] + 2;
        for (int i = 0; i < NOMES.length && !semAbas; i++) {
            final int destino = i;
            TextButton b = new TextButton(c.texts.get("mapa.aba." + NOMES[i]), tema.aba);
            b.setChecked(i == aba);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (destino != aba) irParaAba(destino, false);
                    else b.setChecked(true); // clicar na aba atual não a desmarca
                }
            });
            if (i != aba) b.setColor(0.78f, 0.74f, 0.70f, 1f); // a de trás fica mais apagada
            abas.add(b).left().bottom().padRight(4).width(i == aba ? abaLarg + 12 : abaLarg)
                    .padTop(i == aba ? 0 : 3);
            foco.adicionar(b, () -> irParaAba(destino, true), d -> irParaAba(aba + d, true));
        }
        painel.add(abas).left().padBottom(4).row();
        Table moldura = c.ui.fundo("ui.moldura_retrato"); // um Group não tem tamanho preferido: a célula o fixa
        moldura.add(mapa).size(w, h);
        painel.add(moldura).center().row();
        painel.add(c.ui.teclas(c.texts.get(aba == REGIAO ? "mapa.dica.regiao" : "mapa.dica"))).right().padTop(6);
        raiz.add(painel).width(w + pm[0] + pm[1] + pr[0] + pr[1]);
        raiz.addActor(foco);
        raiz.validate();
    }

    private LocationDef lugarAtual(WorldView view) {
        ContentDb.AreaEntry area = c.content.areaEntries().get(view.areaId());
        return area == null || area.location() == null ? null : c.content.locations().get(area.location());
    }

    private String regiaoDe(ContentDb.AreaEntry e) {
        LocationDef l = e.location() == null ? null : c.content.locations().get(e.location());
        return l == null ? null : l.region();
    }

    private boolean semIlustracao(WorldView view) {
        LocationDef l = lugarAtual(view);
        var reg = l == null || l.region() == null ? null : c.content.regions().get(l.region());
        return reg != null && reg.map() == null;
    }

    /** O pedaço de {@code config/mapa_cidade.yaml} do lugar atual, se ele tem planta desenhada; senão null. */
    private JsonNode cidade(WorldView view) {
        LocationDef l = lugarAtual(view);
        if (l == null || !c.assets.temEntrada("ilustracao.cidade_" + l.id())) return null;
        try {
            JsonNode n = new ObjectMapper(new YAMLFactory()).readTree(c.assets.root().resolve("config/mapa_cidade.yaml").toFile()).get(l.id());
            return n;
        } catch (java.io.IOException e) {
            LOG.warn("mapa_cidade.yaml ilegível ({}): a cidade fica sem planta", e.getMessage());
            return null;
        }
    }

    /**
     * D-262: a planta da cidade. O nome dos bairros por onde o jogador já passou e um ponto em cada porta por onde já
     * entrou; o nome do lugar aparece onde cabe sem cobrir outro. "Você" fica no bairro ou na porta de onde se está.
     */
    private Group planta(WorldView view, JsonNode cidade, Texture arte, float w, float h) {
        Group mapa = new Group();
        mapa.setSize(w, h);
        Image img = new Image(arte);
        img.setSize(w, h);
        img.setTouchable(Touchable.disabled);
        mapa.addActor(img);
        List<Marca> bairros = new ArrayList<>(), portas = new ArrayList<>();
        for (var e : cidade.path("bairros").properties()) {
            var area = c.content.areaEntries().get(e.getKey());
            boolean aqui = e.getKey().equals(view.areaId());
            if (area == null || (!aqui && !view.flag("visitou." + e.getKey()))) continue;
            JsonNode b = e.getValue();
            bairros.add(new Marca((b.path(0).asDouble() + b.path(2).asDouble()) / 2, b.path(1).asDouble(), area.displayName(), aqui));
        }
        for (var e : cidade.path("portas").properties()) {
            var area = c.content.areaEntries().get(e.getKey());
            boolean aqui = e.getKey().equals(view.areaId());
            if (area == null || (!aqui && !view.flag("visitou." + e.getKey()))) continue;
            JsonNode em = e.getValue().path("em");
            portas.add(new Marca(em.path(0).asDouble(), em.path(1).asDouble(), area.displayName(), aqui));
        }
        portas.sort(java.util.Comparator.comparing((Marca m) -> !m.aqui()));
        List<Rectangle> ocupado = new ArrayList<>();
        for (Marca m : bairros) etiqueta(mapa, m, w, h, ocupado, false);
        for (Marca m : portas) ocupado.add(new Rectangle((float) (m.x() * w) - 3, (float) ((1 - m.y()) * h) - 3, 6, 6));
        for (Marca m : portas) {
            Image ponto = new Image(c.tema.peca(m.aqui() ? "ui.barra_vida" : "ui.barra_fundo"));
            ponto.setBounds((float) (m.x() * w) - 3, (float) ((1 - m.y()) * h) - 3, 6, 6);
            ponto.setTouchable(Touchable.disabled);
            mapa.addActor(ponto);
        }
        for (Marca m : portas) etiqueta(mapa, m, w, h, ocupado, true);
        return mapa;
    }

    /** Uma etiqueta acima, abaixo ou ao lado do ponto, no primeiro canto livre; sem canto, a de quem está "aqui" fica acima. */
    private void etiqueta(Group mapa, Marca m, float w, float h, List<Rectangle> ocupado, boolean noPonto) {
        var tema = c.tema;
        Table etiqueta = c.ui.fundo(m.aqui() ? "ui.botao_sobre" : "ui.pergaminho_escuro");
        etiqueta.pad(1, 4, 2, 4);
        etiqueta.setTouchable(Touchable.disabled);
        etiqueta.add(new Label(m.aqui() ? c.texts.get("mapa.voce", m.nome()) : m.nome(), m.aqui() ? tema.ferrugem : tema.tinta));
        etiqueta.pack();
        float x = (float) (m.x() * w), y = (float) ((1 - m.y()) * h), lw = etiqueta.getWidth(), lh = etiqueta.getHeight();
        float[][] cantos = noPonto
                ? new float[][] {{x - lw / 2, y + 5}, {x - lw / 2, y - 5 - lh}, {x + 6, y - lh / 2}, {x - 6 - lw, y - lh / 2},
                        {x + 2, y + 5}, {x - 2 - lw, y + 5}, {x + 2, y - 5 - lh}, {x - 2 - lw, y - 5 - lh}}
                : new float[][] {{x - lw / 2, y - lh / 4}};
        Rectangle escolhido = null;
        for (float[] p : cantos) {
            Rectangle r = new Rectangle(Math.round(Math.min(w - lw, Math.max(0, p[0]))),
                    Math.round(Math.min(h - lh, Math.max(0, p[1]))), lw, lh);
            if (ocupado.stream().noneMatch(r::overlaps)) { escolhido = r; break; }
            if (escolhido == null && m.aqui()) escolhido = r;
        }
        if (escolhido == null) return; // sem lugar: fica só o ponto
        ocupado.add(escolhido);
        etiqueta.setPosition(escolhido.x, escolhido.y);
        mapa.addActor(etiqueta);
    }

    /** Sem mapa desenhado: a folha com os nomes de onde o jogador já passou, na ordem do conteúdo. */
    private Group lista(WorldView view, float w, float h) {
        var tema = c.tema;
        Group folha = new Group();
        folha.setSize(w, h);
        Image papel = new Image(tema.peca("ui.pergaminho"));
        papel.setSize(w, h);
        papel.setTouchable(Touchable.disabled);
        folha.addActor(papel);
        String regiao = lugarAtual(view).region();
        Table nomes = new Table();
        nomes.setTouchable(Touchable.disabled);
        int n = 0;
        for (var e : c.content.areaEntries().values()) {
            if (!view.flag("visitou." + e.id()) || !java.util.Objects.equals(regiao, regiaoDe(e))) continue;
            boolean aqui = e.id().equals(view.areaId());
            nomes.add(new Label(aqui ? c.texts.get("mapa.voce", e.displayName()) : e.displayName(), aqui ? tema.ferrugem : tema.tinta))
                    .left().width(w / 2 - 24).padBottom(6);
            if (++n % 2 == 0) nomes.row();
        }
        nomes.pack();
        nomes.setPosition(20, Math.round(h - nomes.getHeight() - 18));
        folha.addActor(nomes);
        return folha;
    }

    /** A aba Comarca: a ilustração e as áreas visitadas (o mapa de antes do R1-08). */
    private Group comarca(WorldView view, Texture arte, float w, float h) {
        Group mapa = new Group();
        mapa.setSize(w, h);
        if (arte != null) {
            Image img = new Image(arte);
            img.setSize(w, h);
            img.setTouchable(Touchable.disabled);
            mapa.addActor(img);
        }
        List<Marca> marcas = new ArrayList<>();
        for (var e : c.content.areaEntries().values()) {
            if (e.mapPos() == null || e.mapPos().size() < 2 || !view.flag("visitou." + e.id())) continue;
            var reg = c.content.regions().get(regiaoDe(e));
            if (reg != null && reg.map() == null) continue; // lugar de outra região
            marcas.add(new Marca(e.mapPos().get(0), e.mapPos().get(1), e.displayName(), e.id().equals(view.areaId())));
        }
        marcar(mapa, marcas, w, h);
        return mapa;
    }

    /**
     * A aba Região: a ilustração da região (R5-16; sem ela, o pergaminho do tema com a trama) e, da região onde o jogador está, os lugares conhecidos
     * no {@code mapPos} do lugar. O nome da região vai no canto de cima, à esquerda.
     */
    private Group regiao(WorldView view, float w, float h) {
        var tema = c.tema;
        Group mapa = new Group();
        mapa.setSize(w, h);
        ContentDb.AreaEntry area = c.content.areaEntries().get(view.areaId());
        String aqui = area == null ? null : area.location();
        LocationDef local = aqui == null ? null : c.content.locations().get(aqui);
        String regiaoId = local != null ? local.region()
                : c.content.regions().isEmpty() ? null : c.content.regions().keySet().iterator().next();
        var reg = regiaoId == null ? null : c.content.regions().get(regiaoId);
        // R5-16: a ilustração da região (regions.yaml `map`); sem ela, o pergaminho em branco do R1-08
        Texture ilustracao = reg == null || reg.map() == null ? null : c.assets.texture(reg.map());
        if (ilustracao != null) {
            Image img = new Image(ilustracao);
            img.setSize(w, h);
            img.setTouchable(Touchable.disabled);
            mapa.addActor(img);
        } else {
            Image papel = new Image(tema.peca("ui.pergaminho"));
            papel.setSize(w, h);
            papel.setTouchable(Touchable.disabled);
            mapa.addActor(papel);
            if (tema.peca("ui.papel_trama") instanceof TextureRegionDrawable trama && trama.getRegion().getTexture() != null) {
                Image t = new Image(new TiledDrawable(trama.getRegion()));
                t.setBounds(1, 1, w - 2, h - 2);
                t.setColor(0.94f, 0.90f, 0.84f, 1f); // um papel mais velho que o do painel, para a folha se destacar dele
                t.setTouchable(Touchable.disabled);
                mapa.addActor(t);
            }
        }

        if (reg != null) {
            Table faixa = c.ui.fundo("ui.pergaminho_escuro"); // D-231: solto sobre as árvores, o nome sumia
            faixa.pad(2, 8, 3, 8);
            faixa.setTouchable(Touchable.disabled);
            faixa.add(new Label(reg.name() != null ? reg.name() : reg.id(), tema.tinta));
            faixa.pack();
            faixa.setPosition(6, Math.round(h - faixa.getHeight() - 6));
            mapa.addActor(faixa);
        }

        List<Marca> marcas = new ArrayList<>();
        for (String id : view.knownLocations()) {
            LocationDef l = c.content.locations().get(id);
            if (l == null || l.mapPos() == null || l.mapPos().size() < 2) continue;
            if (regiaoId != null && l.region() != null && !regiaoId.equals(l.region())) continue;
            marcas.add(new Marca(l.mapPos().get(0), l.mapPos().get(1), l.displayName(), id.equals(aqui)));
        }
        marcar(mapa, marcas, w, h);
        return mapa;
    }

    /** As marcas em duas passadas: primeiro todos os pontos, depois as etiquetas por cima. */
    private void marcar(Group mapa, List<Marca> marcas, float w, float h) {
        var tema = c.tema;
        for (Marca m : marcas) {
            float x = (float) (m.x() * w), y = (float) ((1 - m.y()) * h);
            if (m.aqui()) {
                Image aro = new Image(tema.peca("ui.moldura_icone_sel"));
                aro.setBounds(x - 11, y - 11, 22, 22);
                aro.setTouchable(Touchable.disabled);
                mapa.addActor(aro);
            }
            Image ponto = new Image(tema.peca(m.aqui() ? "ui.barra_vida" : "ui.barra_fundo"));
            ponto.setBounds(x - 4, y - 4, 8, 8);
            ponto.setTouchable(Touchable.disabled);
            mapa.addActor(ponto);
        }
        for (Marca m : marcas) {
            float x = (float) (m.x() * w), y = (float) ((1 - m.y()) * h);
            Table etiqueta = c.ui.fundo(m.aqui() ? "ui.botao_sobre" : "ui.pergaminho_escuro"); // U4: o "aqui" com o fio aceso
            etiqueta.pad(1, 4, 2, 4);
            etiqueta.setTouchable(Touchable.disabled);
            String nome = m.aqui() ? c.texts.get("mapa.voce", m.nome()) : m.nome();
            etiqueta.add(new Label(nome, m.aqui() ? tema.ferrugem : tema.tinta));
            etiqueta.pack();
            float ex = Math.min(w - etiqueta.getWidth(), Math.max(0, x - etiqueta.getWidth() / 2));
            float ey = y + (m.aqui() ? 14 : 7);
            if (ey + etiqueta.getHeight() > h) ey = y - 7 - etiqueta.getHeight(); // sem espaço em cima: vai para baixo
            etiqueta.setPosition(Math.round(ex), Math.round(ey));
            mapa.addActor(etiqueta);
        }
    }
}
