package etrava.sim.economy;

import etrava.sim.api.SimEvent;
import etrava.sim.content.ContentDb;
import etrava.sim.content.ItemDef;
import etrava.sim.world.World;
import java.util.List;

/**
 * Desgaste e conserto (F4-04, D-180): o desgaste é por tipo de item, de 0 a 100, em {@code World.desgaste}.
 * Sem estado próprio: tudo mora no mundo, então pode-se criar uma instância onde precisar.
 */
public final class Desgaste {
    /** Cruzar estas marcas gera {@link SimEvent.ItemWorn}. */
    public static final int MEIO = 50, TOTAL = 100;

    private final ContentDb content;
    private final World world;

    public Desgaste(ContentDb content, World world) {
        this.content = content;
        this.world = world;
    }

    /** Desgaste atual do tipo de item, de 0 a 100. */
    public double de(String item) {
        return world.desgaste.getOrDefault(item, 0.0);
    }

    /** Multiplicador de dano ou proteção: 1 até 50 %, cai linear até 0,5 em 100 %. */
    public double fator(String item) {
        double d = de(item);
        return d <= MEIO ? 1.0 : 1.0 - 0.5 * (d - MEIO) / (TOTAL - MEIO);
    }

    /** Multiplicador do preço de venda: {@code 1 − desgaste/2}. */
    public double fatorVenda(String item) {
        return 1.0 - de(item) / TOTAL / 2;
    }

    /** Gasta {@code usos} usos do item; acrescenta os eventos de cruzamento. Itens sem durabilidade não gastam. */
    public void gastar(String item, double usos, List<SimEvent> events) {
        ItemDef def = item == null ? null : content.items().get(item);
        if (def == null || !def.wears() || usos <= 0) return;
        double antes = de(item);
        double depois = Math.min(TOTAL, antes + usos * TOTAL / def.durability());
        world.desgaste.put(item, depois);
        if (antes < MEIO && depois >= MEIO) events.add(new SimEvent.ItemWorn(item, MEIO));
        if (antes < TOTAL && depois >= TOTAL) events.add(new SimEvent.ItemWorn(item, TOTAL));
    }

    /** Um golpe dado com a arma na mão. */
    public void golpe(List<SimEvent> events) {
        String item = world.equipment.get("mainHand");
        ItemDef def = item == null ? null : content.items().get(item);
        if (def != null && "arma".equals(def.category())) gastar(item, 1, events);
    }

    /** Horas de trabalho com a ferramenta na mão. */
    public void trabalho(double horas, List<SimEvent> events) {
        String item = world.equipment.get("mainHand");
        ItemDef def = item == null ? null : content.items().get(item);
        if (def != null && "ferramenta".equals(def.category())) gastar(item, horas, events);
    }

    /** Passagem de dia: a roupa do corpo gasta 1 uso; some o desgaste de tipo que o jogador não tem mais. */
    public void dia(List<SimEvent> events) {
        gastar(world.equipment.get("body"), 1, events);
        world.desgaste.keySet().removeIf(i -> !possui(i));
    }

    /** Se a quantidade do tipo chegou a 0, o desgaste some (D-180). */
    public void aoPerder(String item) {
        if (!possui(item)) world.desgaste.remove(item);
    }

    private boolean possui(String item) {
        return world.inventory.getOrDefault(item, 0) > 0 || world.equipment.containsValue(item);
    }

    /** Conserta: zera com Ofício ≥ {@code repairSkill}, senão só metade do desgaste. */
    public void consertar(String item, double oficio) {
        ItemDef def = content.items().get(item);
        if (def == null) return;
        world.desgaste.compute(item, (k, v) -> {
            double novo = oficio >= def.repairSkillMin() ? 0 : (v == null ? 0 : v) / 2;
            return novo <= 0 ? null : novo;
        });
    }
}
