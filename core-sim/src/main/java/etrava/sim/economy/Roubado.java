package etrava.sim.economy;

import etrava.sim.content.ContentDb;
import etrava.sim.content.ItemDef;
import etrava.sim.content.NpcDef;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * De quem era o que o jogador levou (D-244). Só marca peça que se reconhece (comida, papel e coisa única não contam).
 * O estado mora em variáveis do mundo ({@code roubado.<item>.<dono>} = quantas), então vai no save sem campo novo.
 */
public final class Roubado {
    static final String MARCA = "roubado.";
    private static final List<String> SEM_DONO = List.of("consumivel", "documento", "especial");

    private final World world;
    private final ContentDb content;
    private final Economy economy;

    Roubado(World world, ContentDb content, Economy economy) {
        this.world = world;
        this.content = content;
        this.economy = economy;
    }

    void marcar(String item, String dono) {
        ItemDef def = content.items().get(item);
        if (def == null || SEM_DONO.contains(def.category())) return;
        world.vars.merge(MARCA + item + "." + dono, 1.0, Double::sum);
    }

    /** Os donos das peças marcadas deste tipo, um por peça que ainda está com o jogador. */
    public List<String> donos(String item) {
        List<String> l = new ArrayList<>();
        String prefixo = MARCA + item + ".";
        for (String v : new TreeSet<>(world.vars.keySet()))
            if (v.startsWith(prefixo)) for (int i = 0; i < world.var(v); i++) l.add(v.substring(prefixo.length()));
        int tem = economy.count(item);
        return l.size() > tem ? new ArrayList<>(l.subList(0, tem)) : l;
    }

    /** Todas as que o jogador tem deste tipo são de alguém: não sobra uma limpa para mostrar. */
    public boolean soRoubado(String item) {
        int n = donos(item).size();
        return n > 0 && n >= economy.count(item);
    }

    /** Uma peça deste dono saiu das mãos do jogador. */
    void soltar(String item, String dono) {
        String v = MARCA + item + "." + dono;
        if (world.var(v) > 1) world.vars.put(v, world.var(v) - 1);
        else world.vars.remove(v);
    }

    /** Depois de perder peças deste tipo: a marca não pode passar do que sobrou (a limpa sai primeiro). */
    void aparar(String item) {
        String prefixo = MARCA + item + ".";
        int sobra = economy.count(item);
        for (String v : new TreeSet<>(world.vars.keySet())) {
            if (!v.startsWith(prefixo)) continue;
            int n = Math.min(sobra, (int) world.var(v));
            sobra -= n;
            if (n > 0) world.vars.put(v, (double) n);
            else world.vars.remove(v);
        }
    }

    /** O dono da peça é da mesma gente que {@code npc}: a loja daqui conhece a coisa do vizinho. */
    boolean deCasa(String dono, String npc) {
        NpcDef a = content.npcs().get(dono), b = content.npcs().get(npc);
        return a != null && b != null && a.faction() != null && a.faction().equals(b.faction());
    }

    /** Este comerciante reconheceria a peça: só há roubada, e uma delas é de gente dele. */
    boolean reconhece(String item, String comerciante) {
        return soRoubado(item) && donos(item).stream().anyMatch(d -> deCasa(d, comerciante));
    }
}
