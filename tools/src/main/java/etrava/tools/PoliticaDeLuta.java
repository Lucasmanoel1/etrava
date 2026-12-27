package etrava.tools;

import etrava.sim.api.Command;
import etrava.sim.api.WorldView;
import etrava.sim.combat.Combat;
import etrava.sim.content.ContentDb;
import etrava.sim.content.EnemyDef;
import etrava.sim.content.ItemDef;
import etrava.sim.world.EnemyState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Um jogador simples para o {@link Lutas} (R4-01). Determinística e só com comandos públicos:
 * esquiva quando um inimigo ao alcance está para soltar o golpe; abaixo de 35 % da vida usa um
 * item de cura, se tiver; abaixo de 20 % foge (anda para longe) se a configuração mandar;
 * no resto, ataca com golpe normal o inimigo hostil mais perto.
 *
 * <p>Numa briga (D-250, {@link #deBriga}), em vez de fugir pede para parar e, se a configuração mandar, larga o
 * que faz para agarrar o improviso mais perto sempre que está de mão vazia.
 */
public final class PoliticaDeLuta {
    /** Frações da vida máxima. */
    public static final double CURA_ABAIXO = 0.35, FUGA_ABAIXO = 0.20;
    /**
     * A esquiva sai quando faltam até tantos ticks para o golpe anunciado: aplicada neste tick, ela
     * ainda dura no tick do acerto ({@code Combat.DODGE_TIME} = 9 ticks, um gasto no próprio tick).
     */
    static final long JANELA_DA_ESQUIVA = 7;
    /** Quanto insiste em chegar a um improviso antes de desistir dele. */
    static final long PRAZO_DO_IMPROVISO = 8L * etrava.sim.time.GameClock.TICKS_PER_SECOND;

    private final ContentDb conteudo;
    private final boolean foge;
    private final boolean briga, agarra;
    private boolean fugindo;
    /** D-252: vai primeiro em quem puxa o bando. */
    boolean miraOChefe;
    /** Improviso → tick em que começou a ir até ele. */
    private final Map<String, Long> buscando = new HashMap<>();
    /** Inimigo → tick do golpe contra o qual já se esquivou (uma esquiva por golpe anunciado). */
    private final Map<String, Long> esquivados = new HashMap<>();

    public PoliticaDeLuta(ContentDb conteudo, boolean foge) {
        this(conteudo, foge, false, false);
    }

    private PoliticaDeLuta(ContentDb conteudo, boolean foge, boolean briga, boolean agarra) {
        this.conteudo = conteudo;
        this.foge = foge;
        this.briga = briga;
        this.agarra = agarra;
    }

    /** A política da briga: nunca saca a arma; {@code agarra} = usa os objetos do chão. */
    static PoliticaDeLuta deBriga(ContentDb conteudo, boolean agarra) {
        return new PoliticaDeLuta(conteudo, false, true, agarra);
    }

    public boolean fugindo() { return fugindo; }

    /** O que mandar neste tick (lista vazia = nada a mudar). */
    public List<Command> decidir(WorldView v, double vidaMaxima) {
        return decidir(v, vidaMaxima, null);
    }

    /** @param naMao o que o jogador tem na mão ({@code Combat.naMao}); só a briga usa */
    List<Command> decidir(WorldView v, double vidaMaxima, String naMao) {
        List<Command> out = new ArrayList<>();
        List<EnemyState> hostis = new ArrayList<>();
        for (EnemyState e : v.enemies()) if (e.hostile()) hostis.add(e);
        if (hostis.isEmpty()) return out;
        double px = v.playerX(), py = v.playerY();
        long agora = v.clock().tick();

        // 1. esquiva
        if (v.stamina() >= Combat.DODGE_COST) {
            for (EnemyState e : hostis) {
                EnemyDef d = conteudo.enemies().get(e.type);
                if (d == null || !EnemyState.WINDUP.equals(e.state)) continue;
                long falta = e.hitTick - agora;
                if (falta < 0 || falta > JANELA_DA_ESQUIVA) continue;
                if (Math.hypot(e.x - px, e.y - py) > d.reachOr()) continue;
                Long ja = esquivados.get(e.id);
                if (ja != null && ja == e.hitTick) continue;
                esquivados.put(e.id, e.hitTick);
                out.add(new Command.Dodge(px - e.x, py - e.y));
                return out;
            }
        }

        // 2. cura
        if (v.health() < vidaMaxima * CURA_ABAIXO) {
            String item = itemDeCura(v);
            if (item != null) {
                out.add(new Command.UseItem(item));
                return out;
            }
        }

        // 3. fuga
        if (foge && (fugindo || v.health() < vidaMaxima * FUGA_ABAIXO)) {
            fugindo = true;
            double cx = 0, cy = 0;
            for (EnemyState e : hostis) {
                cx += e.x;
                cy += e.y;
            }
            cx /= hostis.size();
            cy /= hostis.size();
            double dx = px - cx, dy = py - cy;
            if (Math.hypot(dx, dy) < 1e-6) dx = 1;
            out.add(new Command.MoveDir(dx, dy));
            return out;
        }

        if (briga && v.health() < vidaMaxima * FUGA_ABAIXO) {
            out.add(new Command.Surrender());
            return out;
        }
        if (agarra && naMao == null && buscarImproviso(v, px, py, agora, out)) return out;

        // 4. ataque
        EnemyState alvo = null;
        double melhor = Double.MAX_VALUE;
        for (EnemyState e : hostis) {
            double dist = Math.hypot(e.x - px, e.y - py);
            EnemyDef d = conteudo.enemies().get(e.type);
            if (miraOChefe && d != null && d.lidera()) dist = -1;
            if (dist < melhor) {
                melhor = dist;
                alvo = e;
            }
        }
        if (alvo != null && !alvo.id.equals(v.attackTarget())) out.add(new Command.Attack(alvo.id, true));
        return out;
    }

    /** Vai ao improviso mais perto e o agarra; false se não há nenhum a que valha a pena ir. */
    private boolean buscarImproviso(WorldView v, double px, double py, long agora, List<Command> out) {
        WorldView.Improviso perto = null;
        double melhor = Double.MAX_VALUE;
        for (WorldView.Improviso o : v.improvisos()) {
            if (agora - buscando.getOrDefault(o.id(), agora) > PRAZO_DO_IMPROVISO) continue;
            double dist = Math.hypot(o.x() - px, o.y() - py);
            if (dist < melhor) {
                melhor = dist;
                perto = o;
            }
        }
        if (perto == null) return false;
        buscando.putIfAbsent(perto.id(), agora);
        if (melhor <= Combat.GRAB_RANGE) out.add(new Command.Grab(perto.id()));
        else if (v.attackTarget() != null || agora % 10 == 0 || agora == buscando.get(perto.id()))
            out.add(new Command.MoveTo(perto.x(), perto.y()));
        return true;
    }

    /** O primeiro item da mochila (em ordem de id) que cura. */
    private String itemDeCura(WorldView v) {
        for (Map.Entry<String, Integer> e : new TreeMap<>(v.inventory()).entrySet()) {
            ItemDef item = conteudo.items().get(e.getKey());
            if (e.getValue() > 0 && item != null && item.stat("cura") > 0) return e.getKey();
        }
        return null;
    }
}
