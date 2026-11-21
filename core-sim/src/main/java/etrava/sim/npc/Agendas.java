package etrava.sim.npc;

import etrava.sim.api.Simulation;
import etrava.sim.content.AreaDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import etrava.sim.nav.Pathfinder;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.TrocaDeArea;
import etrava.sim.world.World;

/** Agendas dos NPCs: para onde cada um vai a cada bloco, e como chega lá. */
public final class Agendas {
    private final ContentDb content;
    private final World world;
    private final Story story;
    private final TrocaDeArea troca;

    public Agendas(ContentDb content, World world, Story story, TrocaDeArea troca) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.troca = troca;
    }

    /** Anda pelo caminho do personagem. Devolve true quando não há mais caminho. */
    public static boolean seguirCaminho(ActorState actor, double step) {
        double remaining = step;
        while (remaining > 0 && !actor.path.isEmpty()) {
            Point target = actor.path.peekFirst();
            double dx = target.x() - actor.x, dy = target.y() - actor.y;
            double dist = Math.sqrt(dx * dx + dy * dy);
            if (dist > 1e-9) actor.facing = Math.atan2(dy, dx);
            if (dist <= remaining) {
                actor.x = target.x();
                actor.y = target.y();
                remaining -= dist;
                actor.path.pollFirst();
            } else {
                actor.x += dx / dist * remaining;
                actor.y += dy / dist * remaining;
                remaining = 0;
            }
        }
        actor.moving = !actor.path.isEmpty();
        return actor.path.isEmpty();
    }


    /**
     * Confere a agenda de todos os NPCs. Na área carregada eles andam até o
     * novo lugar; fora dela (ou com {@code snap}) são postos direto lá.
     */
    public void atualizar(boolean snap) {
        for (ActorState npc : world.npcs.values()) {
            if (!npc.present()) continue; // partiu, morreu ou está fora: não segue agenda (RF-087)
            NpcDef.Block block = bloco(npc); // null também para NPC do save que saiu do conteúdo
            if (block == null) continue;
            boolean placed = npc.areaId != null;
            if (placed && block.at().equals(npc.target)) {
                // mesmo lugar, mas o bloco pode ter mudado (dormir → trabalhar à porta de casa)
                if (snap && !npc.path.isEmpty()) chegarAoAlvo(npc);
                else if (npc.path.isEmpty()) assentar(npc);
                continue;
            }
            npc.target = block.at();
            boolean here = placed && troca.area().id().equals(npc.areaId);
            boolean goingHere = troca.area().id().equals(block.area());
            if (snap || !placed || (!here && !goingHere)) {
                chegarAoAlvo(npc);
            } else if (here && goingHere) {
                Point p = ponto(block.area(), block.spot());
                andar(npc, p, false);
            } else if (here) { // sai desta área pela porta que leva aonde vai, ou pelo ponto de entrada
                Point exit = troca.doorway(block.area());
                if (exit == null) chegarAoAlvo(npc);
                else andar(npc, exit, true);
            } else { // chega de outra área, pela porta que vem de lá
                Point entry = troca.doorway(npc.areaId);
                if (entry == null) {
                    chegarAoAlvo(npc);
                } else {
                    npc.areaId = troca.area().id();
                    npc.x = entry.x();
                    npc.y = entry.y();
                    andar(npc, ponto(block.area(), block.spot()), false);
                }
            }
        }
    }

    private void andar(ActorState npc, Point to, boolean leaving) {
        npc.path.clear();
        npc.path.addAll(Pathfinder.findPath(troca.nav(), npc.x, npc.y, to.x(), to.y()));
        npc.leaving = leaving;
        npc.hidden = false;
        npc.activity = Simulation.WALKING;
        if (npc.path.isEmpty()) chegou(npc);
    }

    /** O NPC chegou ao fim do caminho. */
    public void chegou(ActorState npc) {
        if (npc.leaving) {
            chegarAoAlvo(npc);
            return;
        }
        npc.moving = false;
        assentar(npc);
    }

    /** Põe o NPC direto no destino da agenda, sem andar. */
    public void chegarAoAlvo(ActorState npc) {
        npc.path.clear();
        npc.moving = false;
        npc.leaving = false;
        if (npc.target == null) return;
        int slash = npc.target.indexOf('/');
        String areaId = npc.target.substring(0, slash);
        Point p = ponto(areaId, npc.target.substring(slash + 1));
        npc.areaId = areaId;
        npc.x = p.x();
        npc.y = p.y();
        assentar(npc);
    }

    /** Assume a atividade do bloco atual, se o NPC estiver onde o bloco manda. */
    private void assentar(ActorState npc) {
        NpcDef.Block block = bloco(npc);
        boolean inPlace = block != null && block.at().equals(npc.target);
        npc.activity = inPlace ? block.activity() : "";
        npc.hidden = inPlace && block.hidden();
    }

    /**
     * Bloco de agenda em vigor para o NPC agora: blocos com condição (estágio de
     * arco, flag…) têm prioridade sobre a rotina normal (RF-083).
     */
    public NpcDef.Block bloco(ActorState npc) {
        NpcDef def = content.npcs().get(npc.id);
        if (def == null) return null;
        int minuto = world.clock.minuteOfDay();
        for (NpcDef.Block b : def.blocks(conjuntoAtivo(npc.id, def))) {
            if (b.contains(minuto) && (!b.conditional() || story.test(b.condition(), npc.id))) return b;
        }
        return null;
    }

    /** Conjunto de agenda em vigor: o que um efeito pôs no mundo, senão o inicial do NPC. */
    public String conjuntoAtivo(String npcId, NpcDef def) {
        String conjunto = world.npcScheduleSet.get(npcId);
        return conjunto != null ? conjunto : def.initialScheduleSet();
    }

    public Point ponto(String areaId, String name) {
        AreaDef def = content.area(areaId);
        if (def == null) return new Point(0, 0);
        Point p = def.spots().get(name);
        return p != null ? p : new Point(def.width() / 2.0, def.height() / 2.0);
    }
}
