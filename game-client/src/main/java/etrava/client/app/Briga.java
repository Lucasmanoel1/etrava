package etrava.client.app;

import etrava.client.render.SceneRenderer.ActorDraw;
import etrava.sim.api.SimEvent;
import etrava.sim.api.WorldView;
import etrava.sim.combat.Combat;
import etrava.sim.world.EnemyState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A briga na tela (D-250): as regras puras do que se mostra e os objetos de briga no chão. Só apresentação. */
public final class Briga {
    /** Id de desenho dos objetos de briga: {@code improviso:<id>}; não são gente nem estão em content/npcs. */
    public static final String PREFIXO_OBJETO = "improviso:";
    /** Com esta quantidade de hostis à vista, só quem interessa mostra a placa com o nome. */
    public static final int MUITOS = 4;
    /** Segundos em que quem levou um golpe ainda mostra a placa inteira. */
    public static final float GOLPE_RECENTE = 1.2f;
    /** O alcance de {@code Command.Grab}, em metros (BRIGA.md). */
    public static final double ALCANCE = 2.2;

    private final Contexto ctx;
    private final List<ActorDraw> pool = new ArrayList<>();
    /** Item → o ID do asset que o mostra no chão. O sprite em si não se guarda: a troca de região refaz o atlas. */
    private final Map<String, String> assetsDoChao = new HashMap<>();
    /** O objeto sob o cursor (id do improviso), ou null. */
    public String apontado;

    public Briga(Contexto ctx) {
        this.ctx = ctx;
    }

    public static boolean ehObjeto(String id) {
        return id != null && id.startsWith(PREFIXO_OBJETO);
    }

    /** A placa com o nome, ou só a barra fina? Com poucos hostis, todas inteiras; com muitos, o alvo, o apontado e quem apanhou. */
    public static boolean placaInteira(int hostisAVista, boolean alvo, boolean apontado, boolean apanhouHaPouco) {
        return hostisAVista < MUITOS || alvo || apontado || apanhouHaPouco;
    }

    /**
     * Com o que o jogador bateu neste lote de eventos (null = punho). O golpe que quebra o objeto chega junto com
     * a mão já vazia: quem bateu foi o objeto que quebrou.
     */
    public static String maoDoGolpe(List<SimEvent> lote, String naMao) {
        for (SimEvent e : lote) if (e instanceof SimEvent.HandChanged h && "quebrou".equals(h.what())) return h.itemId();
        return naMao;
    }

    /** O equipamento como se vê no corpo: a arma guardada durante a briga não aparece na mão. */
    public static Map<String, String> aVista(Map<String, String> equipamento, String naMao) {
        if (equipamento == null || java.util.Objects.equals(equipamento.get("mainHand"), naMao)) return equipamento;
        Map<String, String> m = new HashMap<>(equipamento);
        if (naMao == null) m.remove("mainHand");
        else m.put("mainHand", naMao);
        return m;
    }

    /** O improviso mais perto do jogador, ou null. */
    public static WorldView.Improviso maisPerto(WorldView v) {
        WorldView.Improviso melhor = null;
        for (var i : v.improvisos()) if (melhor == null || distancia(v, i) < distancia(v, melhor)) melhor = i;
        return melhor;
    }

    public static double distancia(WorldView v, WorldView.Improviso i) {
        return Math.hypot(i.x() - v.playerX(), i.y() - v.playerY());
    }

    /** O caído mais perto do jogador, ou null. */
    public static EnemyState caidoMaisPerto(WorldView v) {
        EnemyState melhor = null;
        double menor = Double.MAX_VALUE;
        for (EnemyState e : v.enemies()) {
            double d = Math.hypot(e.x - v.playerX(), e.y - v.playerY());
            if (!EnemyState.DOWN.equals(e.state) || d >= menor) continue;
            menor = d;
            melhor = e;
        }
        return melhor;
    }

    /** O jogador tem arma equipada e ela está na mão agora (e não guardada nem trocada por um objeto)? */
    public static boolean armaNaMao(WorldView v, Combat c) {
        String arma = v.equipment().get("mainHand");
        return arma != null && arma.equals(c.naMao());
    }

    /** Os objetos de briga do chão entram na lista de desenho, na ordem de profundidade com o resto. */
    void desenhar(WorldView v, List<ActorDraw> draws) {
        var lista = v.improvisos();
        while (pool.size() < lista.size()) pool.add(new ActorDraw());
        for (int i = 0; i < lista.size(); i++) {
            var o = lista.get(i);
            ActorDraw d = pool.get(i);
            d.id = PREFIXO_OBJETO + o.id();
            d.x = o.x();
            d.y = o.y();
            d.sombra = 0.45f;
            String asset = assetsDoChao.computeIfAbsent(o.item(), this::assetDoChao);
            d.objeto = ctx.assets.sprite(asset);
            d.objetoPx = asset.startsWith("objeto.") ? d.objeto.px() : 1;   // o ícone é desenhado grande demais para o chão
            d.realce = o.id().equals(apontado);
            draws.add(d);
        }
    }

    /** O sprite de mundo; sem ele, o ícone do item; sem os dois, o de mundo, que vira placeholder com um aviso só (Assets). */
    private String assetDoChao(String item) {
        String mundo = "objeto." + item;
        if (ctx.assets.temEntrada(mundo)) return mundo;
        var def = ctx.content.items().get(item);
        String icone = def != null ? def.iconId() : "icone." + item;
        return ctx.assets.temEntrada(icone) ? icone : mundo;
    }
}
