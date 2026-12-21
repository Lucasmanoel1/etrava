package etrava.sim.story;

import etrava.sim.api.SimEvent;
import etrava.sim.content.AfflictionDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Aflições (S1-05): o que um custo faz em quem o carrega. Estado em {@code World.afflictions} (dono → aflição →
 * quantidade; dono é {@code player} ou o id de um NPC). O estágio em vigor é o de maior {@code min} que cabe.
 * Estágio com {@code schedule} troca o conjunto de agenda do NPC (o mesmo mecanismo de {@code npcSchedule});
 * ao baixar de estágio volta o conjunto que ele tinha antes.
 */
public final class Afflictions {
    public static final String PLAYER = "player";

    private final ContentDb content;
    private final World world;
    private final Story story;

    public Afflictions(ContentDb content, World world, Story story) {
        this.content = content;
        this.world = world;
        this.story = story;
    }

    public double qty(String owner, String id) {
        Map<String, Double> m = world.afflictions.get(owner);
        return m == null ? 0 : m.getOrDefault(id, 0.0);
    }

    /** Tag do estágio em vigor da aflição, ou null. */
    public String tag(String owner, String id) {
        AfflictionDef def = content.afflictions().get(id);
        AfflictionDef.Stage s = def == null ? null : def.stageFor(qty(owner, id));
        return s == null ? null : s.tag();
    }

    /** A aflição de {@code id} com ao menos {@code min} (padrão: qualquer quantidade), ou alguma no estágio {@code tag}. */
    public boolean afflicted(String owner, String tag, String id, Double min) {
        Map<String, Double> m = world.afflictions.get(owner);
        if (m == null) return false;
        if (id != null) return m.getOrDefault(id, 0.0) >= (min == null ? Double.MIN_NORMAL : min);
        for (String a : m.keySet()) if (tag.equals(tag(owner, a))) return true;
        return false;
    }

    /** Multiplicador do ganho de trabalho de quem carrega aflições (produto dos estágios em vigor). */
    public double workFactor(String owner) {
        double f = 1.0;
        for (AfflictionDef.Stage s : estagios(owner)) f *= s.workFactor();
        return f;
    }

    /** Soma ao humor de quem carrega aflições. */
    public int mood(String owner) {
        int m = 0;
        for (AfflictionDef.Stage s : estagios(owner)) m += s.moodAdd();
        return m;
    }

    private List<AfflictionDef.Stage> estagios(String owner) {
        List<AfflictionDef.Stage> list = new ArrayList<>();
        Map<String, Double> m = world.afflictions.get(owner);
        if (m == null) return list;
        for (Map.Entry<String, Double> e : m.entrySet()) {
            AfflictionDef def = content.afflictions().get(e.getKey());
            AfflictionDef.Stage s = def == null ? null : def.stageFor(e.getValue());
            if (s != null) list.add(s);
        }
        return list;
    }

    /**
     * Soma {@code delta} (pode ser negativo) à aflição; a quantidade não desce de 0 e a entrada zerada some.
     * Muda de estágio → {@link SimEvent.AfflictionChanged} e, no NPC, a agenda é reavaliada.
     */
    public void add(String owner, String id, double delta, List<SimEvent> events) {
        if (delta == 0 || owner == null || id == null) return;
        if (!content.afflictions().containsKey(id)) {
            org.slf4j.LoggerFactory.getLogger(Afflictions.class).warn("aflição desconhecida '{}'; ignorada", id);
            return;
        }
        if (!PLAYER.equals(owner) && !world.npcs.containsKey(owner)) {
            org.slf4j.LoggerFactory.getLogger(Afflictions.class).warn("aflição '{}' em '{}', que não existe; ignorada", id, owner);
            return;
        }
        String antes = tag(owner, id);
        double novo = Math.max(0, qty(owner, id) + delta);
        Map<String, Double> m = world.afflictions.computeIfAbsent(owner, k -> new TreeMap<>());
        if (novo <= 0) m.remove(id);
        else m.put(id, novo);
        if (m.isEmpty()) world.afflictions.remove(owner);
        String depois = tag(owner, id);
        story.marcarMudou();
        if (!java.util.Objects.equals(antes, depois)) {
            if (events != null) events.add(new SimEvent.AfflictionChanged(owner, id, depois, novo));
            reavaliarAgenda(owner);
        }
    }

    /** Uma vez por dia: cada aflição recupera o que o conteúdo diz. */
    public void dia(List<SimEvent> events) {
        for (String owner : new ArrayList<>(world.afflictions.keySet())) {
            Map<String, Double> m = world.afflictions.get(owner);
            if (m == null) continue;
            for (String id : new ArrayList<>(m.keySet())) {
                AfflictionDef def = content.afflictions().get(id);
                if (def != null && def.recovery() > 0) add(owner, id, -def.recovery(), events);
            }
        }
    }

    /** O conjunto de agenda que as aflições do NPC pedem agora, ou o que ele tinha antes se nenhuma pede. */
    private void reavaliarAgenda(String owner) {
        NpcDef def = PLAYER.equals(owner) ? null : content.npcs().get(owner);
        if (def == null) return;
        String pedido = null;
        Map<String, Double> m = world.afflictions.get(owner);
        if (m != null) {
            for (Map.Entry<String, Double> e : m.entrySet()) { // ordem de id: estável
                AfflictionDef a = content.afflictions().get(e.getKey());
                AfflictionDef.Stage s = a == null ? null : a.stageFor(e.getValue());
                if (s != null && s.schedule() != null && def.scheduleSets().containsKey(s.schedule())) {
                    pedido = s.schedule();
                    break;
                }
            }
        }
        String atual = world.npcScheduleSet.getOrDefault(owner, def.initialScheduleSet());
        if (pedido != null) {
            if (!world.afflictionPrevSet.containsKey(owner)) world.afflictionPrevSet.put(owner, atual);
            if (!pedido.equals(atual)) {
                world.npcScheduleSet.put(owner, pedido);
                story.agendaMudou();
            }
        } else if (world.afflictionPrevSet.containsKey(owner)) {
            String volta = world.afflictionPrevSet.remove(owner);
            if (!volta.equals(atual)) {
                world.npcScheduleSet.put(owner, volta);
                story.agendaMudou();
            }
        }
    }
}
