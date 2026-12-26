package etrava.sim.combat;

import etrava.sim.api.SimEvent;
import etrava.sim.content.AllyDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.EnemyDef;
import etrava.sim.content.NpcDef;
import etrava.sim.nav.NavGrid;
import etrava.sim.nav.Pathfinder;
import etrava.sim.rules.Effect;
import etrava.sim.story.Story;
import etrava.sim.time.GameClock;
import etrava.sim.world.ActorState;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * Os aliados do grupo em combate (R4-04b, A5): a escolha de alvo dos inimigos, o golpe do inimigo num aliado e o
 * aliado que ataca e recua. Com o grupo vazio, nada daqui roda nem sorteia.
 *
 * <p>O que fica fora do save: o instante do golpe anunciado de cada aliado ({@link #golpeEm}) e o do próximo
 * ({@link #proximoGolpe}). O jogo não salva no meio de uma luta (é recusado), então esses tempos nascem de novo
 * a cada luta. A histerese do alvo também não guarda nada: cada inimigo só reavalia o alvo na sua fase própria,
 * uma vez a cada {@link #HISTERESE} s (a fase vem do id do inimigo), então troca de alvo no máximo a cada 2 s.
 */
public final class Aliados {
    /** {@code ActorState.activity} do aliado que está lutando: o {@code Agendas.seguirGrupo} o deixa em paz. */
    public static final String LUTANDO = "luta_grupo";
    /** Segundos mínimos entre duas trocas de alvo de um inimigo. */
    public static final double HISTERESE = 2;
    /** O aliado só luta contra inimigos a esta distância do jogador. */
    public static final double RAIO_DA_LUTA = 14;
    /** O ato (deeds.yaml) da morte de um companheiro; se o conteúdo não o define, só não se dá o ato. */
    public static final String MORTE_DEED = "companheira_morreu";

    private final ContentDb content;
    private final World world;
    private final Supplier<NavGrid> nav;
    private final Combat combat;
    private final Story story;
    /** Eventos de quem levantou fora do {@link #tick} (troca de área); saem no próximo tick. */
    private final List<SimEvent> pendentes = new ArrayList<>();
    private final Map<String, Long> golpeEm = new TreeMap<>();
    private final Map<String, Long> proximoGolpe = new TreeMap<>();

    /** Vida com que o aliado caído se levanta no fim da luta, em fração da vida máxima da ficha. */
    public static final double VIDA_AO_LEVANTAR = 0.3;

    Aliados(ContentDb content, World world, Supplier<NavGrid> nav, Combat combat, Story story) {
        this.content = content;
        this.world = world;
        this.nav = nav;
        this.combat = combat;
        this.story = story;
    }

    private static long ticks(double segundos) {
        return Math.max(1, Math.round(segundos * GameClock.TICKS_PER_SECOND));
    }

    // ---------------------------------------------------------------- alvo dos inimigos

    /** O aliado está de pé, na área e pode ser atacado. */
    boolean valido(String id) {
        World.AllyState a = world.allies.get(id);
        ActorState npc = world.npcs.get(id);
        return a != null && npc != null && World.DE_PE.equals(a.estado) && !npc.hidden
                && world.areaId != null && world.areaId.equals(npc.areaId);
    }

    /**
     * O inimigo escolhe o hostil mais perto (o jogador ou um aliado de pé). Sem aliado válido, não mexe em nada.
     * Só troca se o novo estiver estritamente mais perto, e só na fase do inimigo (a cada {@link #HISTERESE} s),
     * salvo se o alvo atual já não vale ou {@code livre} (acabou de acordar).
     */
    void reavaliarAlvo(EnemyState e, long agora, boolean livre) {
        if (world.party.isEmpty()) return;
        String atual = e.alvo == null ? Combat.PLAYER : e.alvo;
        boolean atualVale = Combat.PLAYER.equals(atual) || valido(atual);
        long periodo = ticks(HISTERESE);
        boolean naFase = Math.floorMod(e.id.hashCode(), periodo) == agora % periodo;
        if (atualVale && !livre && !naFase) return;
        String melhor = Combat.PLAYER;
        double dMelhor = Math.hypot(e.x - world.player.x, e.y - world.player.y);
        for (String id : world.party) {
            if (!valido(id)) continue;
            ActorState npc = world.npcs.get(id);
            double d = Math.hypot(e.x - npc.x, e.y - npc.y);
            if (d < dMelhor) {
                melhor = id;
                dMelhor = d;
            }
        }
        if (atualVale && !atual.equals(melhor)) {
            double dAtual = Combat.PLAYER.equals(atual) ? Math.hypot(e.x - world.player.x, e.y - world.player.y)
                    : Math.hypot(e.x - world.npcs.get(atual).x, e.y - world.npcs.get(atual).y);
            if (dMelhor >= dAtual) melhor = atual; // empate ou pior: fica
        }
        e.alvo = Combat.PLAYER.equals(melhor) ? null : melhor;
    }

    /** O golpe anunciado de um inimigo num aliado: a conta do golpe no jogador, com a vida e a ficha do aliado. */
    void golpeEmAliado(EnemyState e, EnemyDef d, String id, double dist, boolean lit, List<SimEvent> events) {
        World.AllyState a = world.allies.get(id);
        AllyDef f = ficha(id);
        if (a == null || f == null || dist > d.reachOr() * 1.3) {
            events.add(new SimEvent.Hit(e.id, id, 0, false));
            return;
        }
        double chance = clamp(0.75 + (d.skill() - f.skill()) / 200, 0.2, 0.95);
        if (!world.fluxos.de("combate").chance(chance)) {
            events.add(new SimEvent.Hit(e.id, id, 0, false));
            return;
        }
        double dmg = Math.max(1, d.damage() * (0.85 + world.fluxos.de("combate").nextDouble() * 0.3) - f.protection());
        if (lit) dmg *= 0.7;
        a.vida = Math.max(0, a.vida - dmg);
        events.add(new SimEvent.Hit(e.id, id, dmg, false));
        if (a.vida <= 0) {
            ActorState npc = world.npcs.get(id);
            if (npc != null) npc.activity = "";
            golpeEm.remove(id);
            for (EnemyState o : world.enemies) if (id.equals(o.alvo)) o.alvo = null; // quem caiu é ignorado
            ContentDb.AreaEntry area = world.areaId == null ? null : content.areaEntry(world.areaId);
            boolean letal = (area != null && area.lethal()) || d.lethal() || !f.downs(); // o critério do jogador (defeat)
            if (letal) morrer(id, d, events);
            else {
                a.estado = World.CAIDO;
                events.add(new SimEvent.AllyDown(id));
            }
        }
    }

    /** Zero em contexto letal (ou sem {@code downs}): sai do grupo, morre, vira ato, memória e crônica. */
    private void morrer(String id, EnemyDef por, List<SimEvent> events) {
        NpcDef def = content.npcs().get(id);
        String nome = def != null ? def.displayName() : id;
        story.grupo(id, false, events);
        story.applyAll(List.of(new Effect.NpcStatus(id, "dead")), id, "combate", events);
        if (content.deeds().containsKey(MORTE_DEED)) story.deed(MORTE_DEED);
        else org.slf4j.LoggerFactory.getLogger(Aliados.class).warn("ato '{}' não existe; a morte de {} fica sem ato", MORTE_DEED, id);
        for (NpcDef outro : content.npcs().values()) {
            if (outro.id().equals(id)) continue;
            boolean conhecia = outro.relationList().stream().anyMatch(r -> id.equals(r.npc()))
                    || (def != null && def.relationList().stream().anyMatch(r -> outro.id().equals(r.npc())));
            if (conhecia) story.remember(outro.id(), MORTE_DEED, id);
        }
        world.chronicle.add(new etrava.sim.world.ChronicleEntry(world.clock.tick(), "morte", id,
                nome + " morreu" + (por == null ? "" : " (" + por.displayName() + ")")));
        events.add(new SimEvent.AllyDied(id));
    }

    // ---------------------------------------------------------------- levantar

    /** Quem estava caído se levanta com {@link #VIDA_AO_LEVANTAR} da vida máxima da ficha. */
    private void levantar(String id, List<SimEvent> events) {
        World.AllyState a = world.allies.get(id);
        AllyDef f = ficha(id);
        a.vida = f == null ? 0 : f.health() * VIDA_AO_LEVANTAR;
        a.estado = World.DE_PE;
        events.add(new SimEvent.AllyUp(id));
    }

    private AllyDef ficha(String id) {
        NpcDef def = content.npcs().get(id);
        return def == null || def.companion() == null ? null : content.allies().get(def.companion().combat());
    }

    // ---------------------------------------------------------------- aliado que luta

    /** A luta acabou ou a área mudou: ninguém mais luta, e o grupo volta a seguir o jogador. */
    void encerrar() {
        golpeEm.clear();
        proximoGolpe.clear();
        for (String id : world.party) {
            World.AllyState a = world.allies.get(id);
            if (a != null && World.CAIDO.equals(a.estado)) levantar(id, pendentes);
            ActorState npc = world.npcs.get(id);
            if (npc != null && LUTANDO.equals(npc.activity)) npc.activity = "";
        }
    }

    /** O inimigo que o aliado ataca: o alvo do jogador ou, sem ele, o hostil mais perto do jogador. */
    private EnemyState escolherInimigo() {
        EnemyState alvo = world.attackTarget == null ? null : combat.enemy(world.attackTarget);
        if (alvo != null && alvo.hostile() && Math.hypot(alvo.x - world.player.x, alvo.y - world.player.y) <= RAIO_DA_LUTA)
            return alvo;
        EnemyState melhor = null;
        double dMelhor = RAIO_DA_LUTA;
        for (EnemyState e : world.enemies) {
            if (!e.hostile()) continue;
            double d = Math.hypot(e.x - world.player.x, e.y - world.player.y);
            if (d <= dMelhor) {
                melhor = e;
                dMelhor = d;
            }
        }
        return melhor;
    }

    /**
     * Todo tick: cada aliado de pé ataca, anda até o inimigo ou, abaixo de {@code flee} da vida, deixa de lutar e
     * volta a seguir o jogador (o {@code seguirGrupo} o põe atrás dele). Quem luta fica com {@link #LUTANDO}.
     */
    void tick(List<SimEvent> events) {
        events.addAll(pendentes);
        pendentes.clear();
        if (world.party.isEmpty()) return;
        long agora = world.clock.tick();
        EnemyState inimigo = escolherInimigo();
        if (inimigo == null) { // fim da luta: quem caiu se levanta
            for (String id : new ArrayList<>(world.party)) {
                World.AllyState a = world.allies.get(id);
                if (a != null && World.CAIDO.equals(a.estado)) levantar(id, events);
            }
        }
        for (String id : world.party) {
            ActorState npc = world.npcs.get(id);
            AllyDef f = ficha(id);
            if (npc == null || f == null || !valido(id)) {
                golpeEm.remove(id);
                continue;
            }
            World.AllyState a = world.allies.get(id);
            boolean recua = f.flee() > 0 && a.vida < f.health() * f.flee();
            if (inimigo == null || recua) {
                if (LUTANDO.equals(npc.activity)) npc.activity = "";
                golpeEm.remove(id);
                continue;
            }
            npc.activity = LUTANDO;
            npc.target = null;
            double dist = Math.hypot(inimigo.x - npc.x, inimigo.y - npc.y);
            if (EnemyState.DOWN.equals(inimigo.state)) continue; // outro aliado acabou de derrubá-lo neste tick
            Long saida = golpeEm.get(id);
            if (saida != null && agora >= saida) {
                golpeEm.remove(id);
                golpear(id, f, inimigo, dist, events);
                if (combat.enemy(inimigo.id) == null || EnemyState.DOWN.equals(inimigo.state)) continue;
            }
            if (dist <= f.reachOr() * 0.9) {
                npc.path.clear();
                npc.moving = false;
                npc.facing = Math.atan2(inimigo.y - npc.y, inimigo.x - npc.x);
                if (!golpeEm.containsKey(id) && agora >= proximoGolpe.getOrDefault(id, 0L)) {
                    golpeEm.put(id, agora + ticks(f.windupOr()));
                    proximoGolpe.put(id, agora + ticks(f.attackTimeOr()));
                }
            } else {
                Pathfinder.Point fim = npc.path.peekLast();
                boolean velho = fim == null || Math.hypot(fim.x() - inimigo.x, fim.y() - inimigo.y) > 1.0;
                if (velho && (npc.path.isEmpty() || agora % 6 == 0)) {
                    npc.path.clear();
                    npc.path.addAll(Pathfinder.findPath(nav.get(), npc.x, npc.y, inimigo.x, inimigo.y));
                    npc.moving = !npc.path.isEmpty();
                }
            }
        }
    }

    /** O golpe do aliado: a mesma conta do golpe do inimigo, com a ficha do aliado e a proteção do alvo. */
    private void golpear(String id, AllyDef f, EnemyState e, double dist, List<SimEvent> events) {
        EnemyDef d = combat.def(e);
        if (d == null) return;
        if (dist > f.reachOr() * 1.3) {
            events.add(new SimEvent.Hit(id, e.id, 0, false));
            return;
        }
        double chance = clamp(0.75 + (f.skill() - d.skill()) / 200, 0.2, 0.95);
        if (!world.fluxos.de("combate").chance(chance)) {
            events.add(new SimEvent.Hit(id, e.id, 0, false));
            return;
        }
        double dmg = Math.max(1, f.damage() * (0.85 + world.fluxos.de("combate").nextDouble() * 0.3) - d.protection());
        e.health -= dmg;
        events.add(new SimEvent.Hit(id, e.id, dmg, false));
        combat.reagirAoDano(e, d, events);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
