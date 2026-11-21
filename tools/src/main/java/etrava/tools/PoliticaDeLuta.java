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
 */
public final class PoliticaDeLuta {
    /** Frações da vida máxima. */
    public static final double CURA_ABAIXO = 0.35, FUGA_ABAIXO = 0.20;
    /**
     * A esquiva sai quando faltam até tantos ticks para o golpe anunciado: aplicada neste tick, ela
     * ainda dura no tick do acerto ({@code Combat.DODGE_TIME} = 9 ticks, um gasto no próprio tick).
     */
    static final long JANELA_DA_ESQUIVA = 7;

    private final ContentDb conteudo;
    private final boolean foge;
    private boolean fugindo;
    /** Inimigo → tick do golpe contra o qual já se esquivou (uma esquiva por golpe anunciado). */
    private final Map<String, Long> esquivados = new HashMap<>();

    public PoliticaDeLuta(ContentDb conteudo, boolean foge) {
        this.conteudo = conteudo;
        this.foge = foge;
    }

    public boolean fugindo() { return fugindo; }

    /** O que mandar neste tick (lista vazia = nada a mudar). */
    public List<Command> decidir(WorldView v, double vidaMaxima) {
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

        // 4. ataque
        EnemyState alvo = null;
        double melhor = Double.MAX_VALUE;
        for (EnemyState e : hostis) {
            double dist = Math.hypot(e.x - px, e.y - py);
            if (dist < melhor) {
                melhor = dist;
                alvo = e;
            }
        }
        if (alvo != null && !alvo.id.equals(v.attackTarget())) out.add(new Command.Attack(alvo.id, true));
        return out;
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
