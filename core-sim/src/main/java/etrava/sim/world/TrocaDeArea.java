package etrava.sim.world;

import etrava.sim.api.SimEvent;
import etrava.sim.api.Simulation;
import etrava.sim.combat.Combat;
import etrava.sim.content.AreaDef;
import etrava.sim.content.ChapterDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.LocationDef;
import etrava.sim.content.RegionDef;
import etrava.sim.nav.NavGrid;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.story.Story;
import etrava.sim.travel.Viagem;
import java.util.ArrayList;
import java.util.List;

/**
 * Dona da área carregada e da sua grade de navegação: carrega a área, põe o jogador,
 * troca de área, toma as saídas e diz quem está à vista.
 */
public final class TrocaDeArea {
    /** O que a troca de área pede à simulação (não é API pública). */
    public interface Apoio {
        void stopPlayer();

        /** Põe o NPC direto no destino da agenda, sem andar. */
        void arriveAtTarget(ActorState npc);

        void chronicle(String type, String ref, String text);
    }

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final Combat combat;
    private final List<SimEvent> buffered;
    private final Apoio apoio;
    private etrava.sim.casa.Casas casas;
    private AreaDef area;
    private NavGrid nav;
    /** Estado dos props com que a grade atual foi feita. */
    private java.util.Map<String, String> propsDaGrade = java.util.Map.of();

    public TrocaDeArea(ContentDb content, World world, Story story, Combat combat,
                       List<SimEvent> buffered, Apoio apoio) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.combat = combat;
        this.buffered = buffered;
        this.apoio = apoio;
        world.lugares = new Lugares(content, world);
        world.moedaDaArea = areaId -> {
            String lugar = world.lugares.daArea(areaId);
            LocationDef loc = lugar == null ? null : content.locations().get(lugar);
            RegionDef regiao = loc == null ? null : content.regions().get(loc.region());
            return regiao == null ? World.MOEDA_PADRAO : regiao.moedaOuPadrao();
        };
    }

    public void setCasas(etrava.sim.casa.Casas casas) { this.casas = casas; }

    public AreaDef area() { return area; }

    /** A grade da área; refeita se algum objeto do mapa mudou de estado (a ponte que fecha). */
    public NavGrid nav() {
        if (area != null && !world.props.equals(propsDaGrade)) {
            NavGrid nova = area.buildNavGrid(content.props(), world.props);
            // com o jogador em cima do que fechou, a grade espera ele sair
            if (!nova.isBlockedAt(world.player.x, world.player.y) || nav.isBlockedAt(world.player.x, world.player.y)) {
                nav = nova;
                propsDaGrade = java.util.Map.copyOf(world.props);
            }
        }
        return nav;
    }

    public void loadArea(String areaId) {
        AreaDef def = content.area(areaId);
        if (def == null) throw new IllegalArgumentException("área inexistente: " + areaId);
        this.area = def;
        this.nav = def.buildNavGrid(content.props(), world.props);
        this.propsDaGrade = java.util.Map.copyOf(world.props);
        world.areaId = areaId;
        world.player.areaId = areaId;
        // primeira vez num lugar: vai para o caderno e para o mapa (RF-007), uma vez por lugar
        if (!world.flag(Simulation.VISITED + areaId)) world.flags.put(Simulation.VISITED + areaId, true);
        ContentDb.AreaEntry entry = content.areaEntry(areaId);
        String loc = entry == null ? null : entry.location();
        if (loc != null && !world.flag(Lugares.VISITADO + loc)) {
            world.flags.put(Lugares.VISITADO + loc, true);
            buffered.add(new SimEvent.PlaceDiscovered(loc, areaId));
        }
    }

    public void placePlayer(String spawn) {
        Point p = area.spawns().get(spawn);
        if (p == null) p = area.spawns().get(AreaDef.PLAYER_SPAWN);
        if (p == null) p = new Point(area.width() / 2.0, area.height() / 2.0);
        world.player.x = p.x();
        world.player.y = p.y();
        apoio.stopPlayer();
    }

    /** Atividade de quem está no grupo: a agenda fica suspensa e o NPC segue o jogador (R4-03). */
    public static final String SEGUINDO = "seguindo";
    /** Flag posta na primeira vez que o jogador entra num lugar de outra comarca (R7-01). */
    public static final String ESTEVE_FORA = "esteve_fora";
    /** Var-dia com o dia dessa primeira saída (R7-01). */
    public static final String SAIU_DA_COMARCA = "saiu_da_comarca";
    /** Distância do jogador a partir da qual o companheiro reaparece junto em vez de andar. */
    public static final double DISTANCIA_REAPARECER = 12.0;
    private static final double[] ANEIS_RAIO = {0.5, 1.0, 1.5, 2.0, 3.0, 4.0, 6.0, 8.0};
    private static final int ANEIS_DIRECOES = 16;

    /** O NPC do grupo que ainda existe no mundo (não partiu nem morreu), senão null. */
    public ActorState membroDoGrupo(String id) {
        ActorState npc = world.npcs.get(id);
        if (npc == null || "departed".equals(npc.status) || "dead".equals(npc.status)) return null;
        return npc;
    }

    /** Ponto a {@code distancia} atrás do jogador, segundo para onde ele olha. */
    public Point atrasDoJogador(double distancia) {
        return new Point(world.player.x - Math.cos(world.player.facing) * distancia,
                world.player.y - Math.sin(world.player.facing) * distancia);
    }

    /** Ponto livre mais perto de (x,y), em anéis crescentes e direções em ordem fixa; null se não houver. */
    public Point pontoLivrePerto(double x, double y) {
        if (!nav.isBlockedAt(x, y)) return new Point(x, y);
        for (double r : ANEIS_RAIO) {
            for (int k = 0; k < ANEIS_DIRECOES; k++) {
                double a = 2 * Math.PI * k / ANEIS_DIRECOES;
                double px = x + Math.cos(a) * r, py = y + Math.sin(a) * r;
                if (!nav.isBlockedAt(px, py)) return new Point(px, py);
            }
        }
        return null;
    }

    /** Põe o companheiro no ponto livre mais perto, atrás do jogador, na área do jogador. */
    public void reaparecer(ActorState npc) {
        double dist = 1.0;
        etrava.sim.content.NpcDef def = content.npcs().get(npc.id);
        if (def != null && def.companion() != null && def.companion().follows() != null)
            dist = def.companion().follows().distance();
        Point atras = atrasDoJogador(dist);
        Point p = pontoLivrePerto(atras.x(), atras.y());
        if (p == null) p = new Point(world.player.x, world.player.y);
        npc.areaId = world.areaId;
        npc.x = p.x();
        npc.y = p.y();
        npc.path.clear();
        npc.moving = false;
        npc.leaving = false;
        npc.hidden = false;
        npc.target = null;
        npc.activity = SEGUINDO;
    }

    /** Todo o grupo reaparece junto do jogador (troca de área, viagem, sono, derrota). */
    public void reaparecerGrupo() {
        for (String id : world.party) {
            ActorState npc = membroDoGrupo(id);
            if (npc != null) reaparecer(npc);
        }
    }

    /** Troca de área: quem estava a caminho termina o trajeto fora de cena; inimigos ficam para trás. */
    public boolean enterArea(String areaId, String spawn, List<SimEvent> events) {
        if (content.area(areaId) == null || areaId.equals(world.areaId)) return false;
        String from = world.areaId;
        combat.deixarBrigaParaTras(events); // D-259: antes de tudo, com a sala ainda no lugar
        for (ActorState npc : world.npcs.values()) if (!npc.path.isEmpty() && !world.noGrupo(npc.id)) apoio.arriveAtTarget(npc);
        combat.leaveArea();
        loadArea(areaId);
        // fora da comarca do Cap. I, o jogador passa ao Cap. II, antes ou depois do dia 30 (C5)
        String comarca = world.lugares.comarca(world.lugares.daArea(areaId));
        String comarcaInicial = content.origin(world.origin).comarcaOuPadrao();
        if (comarca != null && !comarcaInicial.equals(comarca) && ChapterDef.CAP1.equals(world.playerChapter))
            world.playerChapter = ChapterDef.CAP2;
        // R7-01: a primeira vez fora da comarca do Cap. I é estado do mundo ("esteve fora"), pelos efeitos de sempre
        if (comarca != null && !comarcaInicial.equals(comarca) && !world.flag(ESTEVE_FORA))
            story.applyAll(List.of(new etrava.sim.rules.Effect.SetFlag(ESTEVE_FORA, true),
                    new etrava.sim.rules.Effect.SetVarDay(SAIU_DA_COMARCA, 0)), null, "saiu_da_comarca", events);
        placePlayer(spawn == null ? AreaDef.PLAYER_SPAWN : spawn);
        reaparecerGrupo(); // R4-03: o grupo atravessa a porta junto
        apoio.chronicle("jogador.area", areaId, "Foi para " + areaId);
        events.add(new SimEvent.AreaChanged(from, areaId));
        combat.checkEncounters(events); // quem chega pode dar de cara com alguém
        return true;
    }

    /** Saídas da área (areas.yaml): andar até o ponto leva à outra área. */
    public void takeExit(List<SimEvent> events) {
        ContentDb.AreaEntry entry = content.areaEntry(area.id());
        if (entry == null || !world.player.moving) return;
        for (ContentDb.Exit exit : saidas(entry)) {
            Point p = area.spots().get(exit.spot());
            if (p == null || Math.hypot(p.x() - world.player.x, p.y() - world.player.y) > Simulation.EXIT_RANGE) continue;
            // seguindo um clique, só entra se o destino era a porta; quem só passa por ela não entra
            if (!world.player.path.isEmpty() && (!world.hasDestination
                    || Math.hypot(p.x() - world.destinationX, p.y() - world.destinationY) > Simulation.EXIT_RANGE * 2)) continue;
            if (!story.test(exit.condition(), null)) continue; // fechada por enquanto
            if (casas != null && casas.barra(exit, events)) return; // D-239: bateu e não abriram
            if (exit.travel()) { // saída de viagem: oferece os destinos e não troca de área (M6)
                apoio.stopPlayer();
                events.add(new SimEvent.TravelOffered(exit.spot(),
                        Viagem.destinos(content, world, story, area.id(), exit.spot())));
                return;
            }
            List<etrava.sim.rules.Effect> efeitos = exit.effectList();
            if (!efeitos.isEmpty()) story.applyAll(efeitos, null, "saida:" + area.id() + "/" + exit.spot(), events);
            if (enterArea(exit.to(), exit.spawn(), events)) {
                if (casas != null) casas.entrou(events);
                return;
            }
        }
    }

    /** As saídas de areas.yaml mais as portas das casas sem interior, que só respondem ({@code to} nulo; D-239). */
    private List<ContentDb.Exit> saidas(ContentDb.AreaEntry entry) {
        List<ContentDb.Exit> todas = new ArrayList<>(entry.exitList());
        for (etrava.sim.content.CasaDef c : content.casas().values())
            if (c.area() == null && c.areaDaPorta().equals(area.id()))
                todas.add(new ContentDb.Exit(c.pontoDaPorta(), null, null, null, false, null));
        return todas;
    }

    /**
     * Saídas da área carregada que levam a algum lugar agora (a condição passa), com o ponto do
     * mapa de cada uma — para a apresentação mostrar portas e passagens sob o cursor.
     */
    public List<ContentDb.Exit> openExits() {
        ContentDb.AreaEntry entry = content.areaEntry(area.id());
        if (entry == null) return List.of();
        List<ContentDb.Exit> open = new ArrayList<>();
        for (ContentDb.Exit exit : saidas(entry)) {
            if (area.spots().containsKey(exit.spot()) && story.test(exit.condition(), null)) open.add(exit);
        }
        return open;
    }

    /**
     * Por onde se passa, na área carregada, para ir à (ou vir da) área dada: o ponto da saída
     * que leva até ela; senão, o ponto de entrada geral do mapa; senão, nenhum (null).
     */
    public Point doorway(String otherArea) {
        ContentDb.AreaEntry entry = content.areaEntry(area.id());
        if (entry != null && otherArea != null) {
            for (ContentDb.Exit exit : entry.exitList()) {
                if (otherArea.equals(exit.to()) && exit.when() == null) {
                    Point p = area.spots().get(exit.spot());
                    if (p != null) return p;
                }
            }
        }
        return area.spots().get(Simulation.ENTRY_SPOT);
    }

    public void refreshVisible() {
        world.visible.clear();
        for (ActorState npc : world.npcs.values()) {
            if (!npc.hidden && npc.present() && area.id().equals(npc.areaId)) world.visible.add(npc);
        }
    }
}
