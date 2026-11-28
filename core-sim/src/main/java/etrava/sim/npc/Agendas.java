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
            if (world.noGrupo(npc.id)) continue; // no grupo a agenda fica suspensa (R4-03)
            if (!npc.present()) continue; // partiu, morreu ou está fora: não segue agenda (RF-087)
            if (world.encenado(npc.id)) continue; // numa cena (F4-06): a agenda volta quando ela acaba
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

    /** Tolerância além de {@code follows.distance} em que o companheiro fica parado. */
    private static final double FOLGA_PARADO = 0.5;

    /**
     * R4-03, todo passo: o companheiro refaz o caminho até um ponto atrás do jogador quando o destino do
     * caminho atual já ficou a mais de meio metro de onde deve estar (o caminho é o estado salvo, então
     * não há relógio próprio), e reaparece junto se está longe ou noutra área. Quem saiu do grupo volta
     * ao bloco atual da agenda.
     */
    public void seguirGrupo() {
        for (ActorState npc : world.npcs.values()) {
            if (TrocaDeArea.SEGUINDO.equals(npc.activity) && !world.noGrupo(npc.id)) voltarParaAgenda(npc);
        }
        for (String id : world.party) {
            ActorState npc = troca.membroDoGrupo(id);
            if (npc == null) continue;
            if (etrava.sim.combat.Aliados.LUTANDO.equals(npc.activity)) continue; // em luta, quem move é o combate (R4-04b)
            if (!troca.area().id().equals(npc.areaId)
                    || Math.hypot(npc.x - world.player.x, npc.y - world.player.y) > TrocaDeArea.DISTANCIA_REAPARECER) {
                troca.reaparecer(npc);
                continue;
            }
            NpcDef def = content.npcs().get(id);
            double distancia = def != null && def.companion() != null && def.companion().follows() != null
                    ? def.companion().follows().distance() : 1.0;
            npc.activity = TrocaDeArea.SEGUINDO;
            npc.hidden = false;
            npc.target = null;
            if (Math.hypot(npc.x - world.player.x, npc.y - world.player.y) <= distancia + FOLGA_PARADO) {
                npc.path.clear();
                npc.moving = false;
                continue;
            }
            Point alvo = troca.atrasDoJogador(distancia);
            alvo = troca.pontoLivrePerto(alvo.x(), alvo.y());
            if (alvo == null) continue;
            Point fim = npc.path.peekLast();
            if (fim != null && Math.hypot(fim.x() - alvo.x(), fim.y() - alvo.y()) <= FOLGA_PARADO) continue;
            npc.path.clear();
            npc.path.addAll(Pathfinder.findPath(troca.nav(), npc.x, npc.y, alvo.x(), alvo.y()));
            npc.moving = !npc.path.isEmpty();
        }
    }

    /** Dois NPCs parados a menos disto um do outro contam como empilhados. */
    static final double SOBREPOSTO = 0.4;
    /** Raios e direções da roda de vagas em volta do ponto, e a folga entre vizinhos. */
    private static final double[] VAGA_RAIO = {0.9, 1.6};
    private static final int VAGA_DIRECOES = 8;
    private static final double VAGA_FOLGA = 0.6;

    /**
     * Na área carregada, todo passo: NPC parado em cima de outro (dois blocos de agenda no mesmo ponto)
     * anda até a vaga livre mais perto, numa roda em volta de onde está, em ordem fixa. O primeiro da lista
     * fica no ponto. Determinístico; fora da área carregada ninguém é visto, então nada muda.
     */
    public void separar() {
        String area = troca.area().id();
        java.util.List<ActorState> aqui = new java.util.ArrayList<>();
        for (ActorState npc : world.npcs.values()) {
            if (!area.equals(npc.areaId) || !npc.present() || npc.hidden || world.noGrupo(npc.id)
                    || world.encenado(npc.id)) continue;
            aqui.add(npc);
        }
        for (int i = 1; i < aqui.size(); i++) {
            ActorState npc = aqui.get(i);
            if (npc.moving || !npc.path.isEmpty() || etrava.sim.combat.Aliados.LUTANDO.equals(npc.activity)) continue;
            boolean empilhado = false;
            for (int j = 0; j < i && !empilhado; j++) {
                ActorState outro = aqui.get(j);
                empilhado = Math.hypot(outro.x - npc.x, outro.y - npc.y) < SOBREPOSTO;
            }
            if (!empilhado) continue;
            Point vaga = vaga(npc, aqui);
            if (vaga == null) continue;
            npc.path.clear();
            npc.path.addAll(Pathfinder.findPath(troca.nav(), npc.x, npc.y, vaga.x(), vaga.y()));
            npc.moving = !npc.path.isEmpty();
        }
    }

    private Point vaga(ActorState npc, java.util.List<ActorState> aqui) {
        for (double r : VAGA_RAIO) {
            for (int k = 0; k < VAGA_DIRECOES; k++) {
                double a = 2 * Math.PI * k / VAGA_DIRECOES;
                double x = npc.x + Math.cos(a) * r, y = npc.y + Math.sin(a) * r;
                if (troca.nav().isBlockedAt(x, y)) continue;
                boolean livre = true;
                for (ActorState o : aqui) {
                    if (o == npc) continue;
                    Point fim = o.path.peekLast();
                    double ox = fim != null ? fim.x() : o.x, oy = fim != null ? fim.y() : o.y;
                    if (Math.hypot(ox - x, oy - y) < VAGA_FOLGA) { livre = false; break; }
                }
                if (livre) return new Point(x, y);
            }
        }
        return null;
    }

    /** O NPC saiu do grupo: assume o bloco atual da agenda, direto no lugar dele. */
    private void voltarParaAgenda(ActorState npc) {
        npc.activity = "";
        npc.path.clear();
        NpcDef.Block block = bloco(npc);
        if (block == null) {
            npc.moving = false;
            return;
        }
        npc.target = block.at();
        chegarAoAlvo(npc);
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
        if (world.encenado(npc.id)) { // chegou ao ponto da cena: fica ali até ela acabar
            npc.moving = false;
            npc.activity = "";
            return;
        }
        if (npc.leaving) {
            chegarAoAlvo(npc);
            return;
        }
        npc.moving = false;
        assentar(npc);
    }

    /** Põe o NPC direto no destino da agenda, sem andar. */
    public void chegarAoAlvo(ActorState npc) {
        if (world.noGrupo(npc.id)) { // quem é do grupo chega ao lado do jogador, não à agenda
            troca.reaparecer(npc);
            return;
        }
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

    // ---------------------------------------------------------------- encenação (F4-06)

    /** O NPC vai ao ponto da cena: anda se está na área carregada, senão aparece lá. */
    public void encenarIrPara(ActorState npc, String areaId, String spot) {
        Point p = ponto(areaId, spot);
        npc.leaving = false;
        npc.hidden = false;
        npc.path.clear();
        if (areaId.equals(npc.areaId) && troca.area().id().equals(areaId)) {
            npc.path.addAll(Pathfinder.findPath(troca.nav(), npc.x, npc.y, p.x(), p.y()));
            npc.moving = !npc.path.isEmpty();
            npc.activity = npc.moving ? Simulation.WALKING : "";
        } else {
            npc.areaId = areaId;
            npc.x = p.x();
            npc.y = p.y();
            npc.moving = false;
            npc.activity = "";
        }
    }

    /** O NPC vira o rosto para o alvo: {@code player}, outro NPC ou um ponto da área dele. */
    public void encenarOlhar(ActorState npc, String alvo) {
        double x, y;
        ActorState outro = "player".equals(alvo) ? world.player : world.npcs.get(alvo);
        if (outro != null) {
            x = outro.x;
            y = outro.y;
        } else {
            Point p = ponto(npc.areaId, alvo);
            x = p.x();
            y = p.y();
        }
        if (Math.hypot(x - npc.x, y - npc.y) > 1e-9) npc.facing = Math.atan2(y - npc.y, x - npc.x);
    }

    /** Fim da cena: o NPC esquece o ponto da cena e a próxima conferência da agenda o leva de volta. */
    public void encenarLiberar(ActorState npc) {
        npc.path.clear();
        npc.moving = false;
        npc.leaving = false;
        npc.activity = "";
        npc.target = null;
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
