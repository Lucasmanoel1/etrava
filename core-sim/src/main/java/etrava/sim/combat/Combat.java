package etrava.sim.combat;

import etrava.sim.api.SimEvent;
import etrava.sim.content.AreaDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.EncounterDef;
import etrava.sim.content.EnemyDef;
import etrava.sim.content.ItemDef;
import etrava.sim.economy.Economy;
import etrava.sim.nav.NavGrid;
import etrava.sim.nav.Pathfinder;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.story.Story;
import etrava.sim.time.GameClock;
import etrava.sim.world.ActorState;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.EnemyState;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Combate e perigo (SPEC 4.8, PRD 7.3): em tempo real, só na área carregada.
 * Vida e fôlego; golpe, esquiva e duas habilidades com recarga; inimigos que
 * perseguem, golpeiam com aviso, desistem, fogem ou se rendem; encontros por
 * área e hora; a luz que o personagem leva no escuro.
 *
 * <p>A derrota em si (acordar horas depois, ou morrer) mexe no tempo e na área,
 * e por isso fica com a {@code Simulation}; aqui só se decide se houve e quem venceu.
 * Trabalha sobre o {@link World}; não guarda estado próprio.
 */
public final class Combat {
    public static final String PLAYER = "jogador";
    public static final String HEAVY = "golpe_pesado", PUSH = "empurrao";
    public static final List<String> ABILITIES = List.of(HEAVY, PUSH);
    public static final String SPARE = "poupar", ROB = "saquear", EXECUTE = "executar";
    /** Atos (deeds.yaml) que o combate dispara. */
    public static final String EXECUTION_DEED = "execucao", AGGRESSION_DEED = "agressao";
    /** D-250: puxar arma numa briga de mão; e a categoria dos itens que se agarram no chão dela. */
    public static final String BLADE_DEED = "puxou_arma", IMPROVISED = "improviso";
    /** D-253: a ferida que fica (afflictions.yaml); quem apanha até menos desta fração da vida sai com ela. */
    public static final String WOUND = "mao_machucada";
    public static final double WOUND_AT = 1.0 / 3, WOUND_DAYS = 3;
    /** Variável com quantos de cada inimigo o jogador abateu: {@code abatidos.<tipo>}. */
    public static final String KILLS_VAR = "abatidos.";
    public static final String FIGHTING = "luta";
    /** Duração de um tick em segundos reais (o mesmo da Simulation). */
    private static final double DT = 1.0 / GameClock.TICKS_PER_SECOND;

    /** Vida e fôlego: base + por ponto de Vigor. */
    public static final double BASE_HEALTH = 100, BASE_STAMINA = 100, PER_VIGOR = 0.5;
    /** Custo de fôlego. */
    public static final double ATTACK_COST = 10, HEAVY_COST = 30, PUSH_COST = 20, DODGE_COST = 22;
    /** Fôlego que volta por segundo, depois de um respiro sem esforço. */
    public static final double STAMINA_REGEN = 24, REGEN_DELAY = 0.7;
    /** Vida que volta a cada 10 minutos de jogo fora de combate (sem estar faminto). */
    public static final double HEAL_PER_10_MIN = 3;
    public static final double FIST_DAMAGE = 2, PLAYER_REACH = 1.6;
    public static final double HEAVY_MULT = 2.2, HEAVY_COOLDOWN = 6, PUSH_COOLDOWN = 8;
    public static final double PUSH_DISTANCE = 2.5, PUSH_STAGGER = 1.4;
    /**
     * D-249: o golpe pesado joga o inimigo para trás (m), deixa-o sem reagir (s) e corta o golpe que ele anunciava.
     * O golpe comum só sacode o corpo na tela: empurrar a cada golpe tirava o alvo do alcance e punia quem ataca.
     */
    public static final double HEAVY_RECOIL = 0.9, HEAVY_STAGGER = 0.6;
    /**
     * D-251: a guarda do inimigo: quanto dura (s), a fração do golpe comum que passa por ela, e quanto fica aberto (s)
     * quem a perde para um golpe pesado, um empurrão, um improviso ou uma arma com {@code quebra}.
     */
    public static final double GUARD_TIME = 1.5, GUARD_LEAK = 0.25, GUARD_BROKEN = 1.2;
    /** D-251: arma com {@code afasta} não tem ponta a menos desta distância (m), e o golpe perde esta fração. */
    public static final double TOO_CLOSE = 1.15, TOO_CLOSE_MULT = 0.5, HOLD_STAGGER = 0.3;
    public static final double DODGE_DISTANCE = 2.6, DODGE_TIME = 0.3;
    /** Distância para resolver o destino de um rendido, render-se, ou empurrar um NPC. */
    public static final double RESOLVE_RANGE = 4, SURRENDER_RANGE = 9, STRIKE_RANGE = 2.2;
    /** D-250: segundos de combate que quem caiu fica desacordado antes de se levantar e ir embora. */
    public static final double DOWN_TIME = 45;
    /** D-252: quanto para (s) quem vê um companheiro cair e ainda não desistiu. */
    public static final double HESITATE_TIME = 0.8;
    /** D-250: alcance para agarrar um objeto de briga; e o {@code flee} de quem viu a arma sair: multiplicado, até o teto. */
    public static final double GRAB_RANGE = 2.2, BLADE_FLEE = 2, BLADE_FLEE_MAX = 0.9;
    /** Fugitivos e quem vai embora somem depois disto, ou quando ficam longe. */
    public static final double FLEE_TIME = 6, GONE_DISTANCE = 16;
    /** Distância mínima entre dois inimigos, em metros. */
    public static final double ENEMY_SPACING = 0.75;
    /** Raio de luz (m): no escuro de uma ruína, numa noite aberta, e o que cada ponto de "luz" do equipamento soma. */
    public static final double DARK_LIGHT = 1.5, NIGHT_LIGHT = 4.5, LIGHT_PER_POINT = 0.75;
    public static final int NIGHT_FROM = 20, NIGHT_TO = 5;
    /** O que os saqueadores levam: esta fração do dinheiro e até tantos itens da mochila. */
    public static final double ROB_FRACTION = 0.6;
    public static final int ROB_ITEMS = 2;

    private final ContentDb content;
    private final World world;
    private final Story story;
    private final Economy economy;
    private final etrava.sim.economy.Desgaste desgaste;
    private final Supplier<NavGrid> nav;
    private final Supplier<AreaDef> area;
    private final Aliados aliados;

    public Combat(ContentDb content, World world, Story story, Economy economy, Supplier<NavGrid> nav,
            Supplier<AreaDef> area) {
        this.content = content;
        this.world = world;
        this.story = story;
        this.economy = economy;
        this.desgaste = economy.desgaste();
        this.nav = nav;
        this.area = area;
        this.aliados = new Aliados(content, world, nav, this, story);
    }

    // ---------------------------------------------------------------- números do personagem

    public double maxHealth() { return BASE_HEALTH + PER_VIGOR * economy.skill(Economy.VIGOR); }
    /** Fôlego máximo; exausto da estrada (R1-05), cai {@code exhaustedStaminaCut} até dormir. */
    public double maxStamina() {
        double max = BASE_STAMINA + PER_VIGOR * economy.skill(Economy.VIGOR);
        return world.flag(etrava.sim.travel.Viagem.EXAUSTO) ? max * (1 - content.travel().exhaustedStaminaCut()) : max;
    }

    private double luta() { return economy.skill(FIGHTING); }

    /** Soma de um número dos itens equipados (dano, protecao, luz). */
    public double equipped(String stat) {
        double total = 0;
        for (String item : world.equipment.values()) {
            ItemDef def = content.items().get(item);
            if (def != null) total += def.stat(stat) * ("dano".equals(stat) || "protecao".equals(stat) ? desgaste.fator(item) : 1.0);
        }
        return total;
    }

    /** Dano da arma na mão (ou do punho). */
    public double weaponDamage() {
        String item = naMao();
        ItemDef def = item == null ? null : content.items().get(item);
        return def != null && def.stat("dano") > 0 ? def.stat("dano") * desgaste.fator(item) : FIST_DAMAGE;
    }

    /** Um número (stats) do que está na mão agora, ou {@code padrao} se ele não o tem (D-251). */
    private double daArma(String stat, double padrao) {
        String item = naMao();
        ItemDef def = item == null ? null : content.items().get(item);
        return def != null && def.stat(stat) > 0 ? def.stat(stat) : padrao;
    }

    /** Até onde chega o golpe do jogador, com o que ele tem na mão. */
    public double playerReach() { return daArma("alcance", PLAYER_REACH); }

    /** Fôlego de um golpe comum, com o que ele tem na mão. */
    public double attackCost() { return daArma("folego", ATTACK_COST); }

    /** Segundos entre golpes: o {@code ritmo} da arma; sem ele, armas mais pesadas são mais lentas. */
    public double attackInterval() {
        String item = naMao();
        ItemDef def = item == null ? null : content.items().get(item);
        if (def != null && def.stat("ritmo") > 0) return def.stat("ritmo");
        return 0.5 + (def != null ? def.weight() * 0.12 : 0);
    }

    public long cooldownLeft(String ability) {
        return Math.max(0, world.cooldowns.getOrDefault(ability, 0L) - world.clock.tick());
    }

    // ---------------------------------------------------------------- luz e escuridão (RF-008)

    public boolean darkArea() {
        ContentDb.AreaEntry e = content.areaEntry(world.areaId);
        return e != null && e.dark();
    }

    public boolean night() {
        int h = world.clock.hour();
        return h >= NIGHT_FROM || h < NIGHT_TO;
    }

    /** Raio que o personagem enxerga, em metros; infinito com luz do dia. A lamparina aumenta. */
    public double lightRadius() {
        if (!darkArea() && !night()) return Double.POSITIVE_INFINITY;
        return (darkArea() ? DARK_LIGHT : NIGHT_LIGHT) + equipped("luz") * LIGHT_PER_POINT;
    }

    private boolean carriesLight() { return equipped("luz") > 0; }

    // ---------------------------------------------------------------- estado geral

    EnemyDef def(EnemyState e) { return content.enemies().get(e.type); }

    /** Quem o inimigo quer atingir: posição e identidade ({@link #PLAYER} ou id de aliado). */
    private record Alvo(String id, double x, double y) {
        boolean jogador() { return PLAYER.equals(id); }
    }

    /** O alvo do inimigo: {@code EnemyState.alvo} (nulo = jogador); aliado ausente ou fora de pé cai para o jogador. */
    private Alvo alvo(EnemyState e) {
        if (e.alvo != null && !PLAYER.equals(e.alvo)) {
            ActorState npc = world.npcs.get(e.alvo);
            if (aliados.valido(e.alvo)) return new Alvo(e.alvo, npc.x, npc.y);
        }
        return new Alvo(PLAYER, world.player.x, world.player.y);
    }

    private double dist(EnemyState e, Alvo a) { return Math.hypot(e.x - a.x(), e.y - a.y()); }

    private double distJogador(EnemyState e) { return Math.hypot(e.x - world.player.x, e.y - world.player.y); }

    /** Há alguém lutando contra o jogador: não dá para esperar, dormir, trabalhar, conversar nem salvar. */
    public boolean inCombat() {
        for (EnemyState e : world.enemies) {
            EnemyDef d = def(e);
            if (d == null || !e.hostile()) continue;
            if (EnemyState.CHASE.equals(e.state) || EnemyState.WINDUP.equals(e.state)
                    || EnemyState.GUARD.equals(e.state) || distJogador(e) <= d.aggroOr())
                return true;
        }
        return false;
    }

    /** D-250: a luta em curso é uma briga (algum inimigo hostil veio de um encontro {@code brawl}, e nenhum de outro tipo). */
    public boolean emBriga() {
        boolean briga = false;
        for (EnemyState e : world.enemies) {
            if (!e.hostile()) continue;
            if (!deBriga(e)) return false;
            briga = true;
        }
        return briga;
    }

    private EncounterDef encontro(EnemyState e) { return e.encounter == null ? null : content.encounters().get(e.encounter); }

    private boolean deBriga(EnemyState e) {
        EncounterDef enc = encontro(e);
        return enc != null && enc.brawl();
    }

    /** D-250: o item com que o jogador golpeia agora: improviso, arma equipada, ou null = punho. O cliente usa no gesto e no som. */
    public String naMao() {
        if (!emBriga()) return world.equipment.get("mainHand");
        if (world.improvisoNaMao != null) return world.improvisoNaMao;
        return world.armaSacada ? armaEquipada() : null;
    }

    /** O item da mão principal, se servir de arma; null = nada equipado que machuque. */
    private String armaEquipada() {
        String item = world.equipment.get("mainHand");
        ItemDef def = item == null ? null : content.items().get(item);
        return def != null && def.stat("dano") > 0 ? item : null;
    }

    /** Numa briga, o golpe de agora é com a arma equipada (e não de punho nem com um improviso). */
    private boolean deArmaNaBriga() {
        return world.improvisoNaMao == null && world.armaSacada && armaEquipada() != null;
    }

    /** Ninguém mais luta por causa de uma briga: some o que estava no chão e na mão, e a arma volta à bainha. */
    private void encerrarBrigaSeAcabou() {
        for (EnemyState e : world.enemies) if (e.hostile() && deBriga(e)) return;
        limparBriga();
    }

    private void limparBriga() {
        world.improvisos.clear();
        world.improvisoNaMao = null;
        world.improvisoGolpes = 0;
        world.armaSacada = false;
        world.puxouArma = false;
    }

    public EnemyState enemy(String id) {
        for (EnemyState e : world.enemies) if (e.id.equals(id)) return e;
        return null;
    }

    /** A cada 10 minutos de jogo: fora de combate, a vida volta devagar e o fôlego todo. */
    public void tenMinutes() {
        if (inCombat()) return;
        world.stamina = maxStamina();
        if (!economy.starving()) world.health = Math.min(maxHealth(), world.health + HEAL_PER_10_MIN);
    }

    /** Cura (unguento): até o máximo. */
    public void heal(double amount) {
        double depois = Math.min(maxHealth(), world.health + amount);
        world.health = amount < 0 ? Math.max(Math.min(1, world.health), depois) : depois; // pancada fora de luta (o ringue) machuca e não mata (D-242)
    }

    /** Ao sair de uma área, quem ficou lá some (fora de cena o mundo não simula lobos). */
    public void leaveArea() {
        aliados.encerrar();
        world.enemies.clear();
        limparBriga();
        world.attackTarget = null;
        world.attackRepeat = false;
        world.dodgeTicks = 0;
    }

    private long ticks(double seconds) {
        return Math.max(1, Math.round(seconds * GameClock.TICKS_PER_SECOND));
    }

    // ---------------------------------------------------------------- encontros

    /**
     * Sorteia os encontros da área carregada (ao chegar e a cada hora). Devolve true se
     * algum começou — o que interrompe sono e espera (RF-323).
     */
    public boolean checkEncounters(List<SimEvent> events) {
        boolean started = false;
        for (EncounterDef enc : content.encounters().values()) {
            if (!world.areaId.equals(enc.area()) || !available(enc)) continue;
            if (!story.test(enc.condition(), null)) continue;
            if (!world.fluxos.de("encontros:" + enc.area()).chance(enc.chance())) continue;
            started |= spawn(enc, events) > 0;
        }
        return started;
    }

    private boolean available(EncounterDef enc) {
        Long last = world.encounterLast.get(enc.id());
        if (last == null) return true;
        if (enc.once()) return false;
        return world.clock.tick() - last >= Math.round(enc.cooldown() * world.clock.ticksPerHour());
    }

    /** Efeito {@code encounter} (RF-102, "iniciar combate"): força o encontro, se o jogador estiver na área dele. */
    public int forceEncounter(String id, List<SimEvent> events) {
        EncounterDef enc = content.encounters().get(id);
        if (enc == null || !world.areaId.equals(enc.area())) return 0;
        return spawn(enc, events);
    }

    private int spawn(EncounterDef enc, List<SimEvent> events) {
        Point origin = spawnPoint(enc);
        int count = 0;
        for (EncounterDef.Group g : enc.groups()) {
            EnemyDef d = content.enemies().get(g.enemy());
            if (d == null) continue;
            for (int i = 0; i < g.amount(); i++) {
                EnemyState e = new EnemyState(d.id() + "#" + (++world.nextEnemySeq), d.id(), d.spriteId());
                Point p = near(origin, count == 0 ? 0 : 1.3);
                e.x = e.homeX = p.x();
                e.y = e.homeY = p.y();
                e.health = d.health();
                e.encounter = enc.id();
                e.facing = Math.atan2(world.player.y - e.y, world.player.x - e.x);
                world.enemies.add(e);
                count++;
            }
        }
        if (count == 0) return 0;
        world.encounterLast.put(enc.id(), world.clock.tick());
        chronicle("encontro", enc.id(), "Encontro: " + enc.id() + " (" + count + ")");
        if (events != null) events.add(new SimEvent.EnemiesAppeared(enc.id(), count));
        if (enc.brawl()) {
            espalharImprovisos(enc);
            if (events != null) events.add(new SimEvent.BrawlStarted(enc.id()));
        }
        return count;
    }

    /** D-250: os objetos de briga do encontro surgem nos pontos deles; o id vem do encontro e da ordem na lista. */
    private void espalharImprovisos(EncounterDef enc) {
        for (int i = 0; i < enc.grabs().size(); i++) {
            EncounterDef.Grab g = enc.grabs().get(i);
            String id = enc.id() + ":" + i;
            world.improvisos.removeIf(o -> o.id().equals(id));
            Point p = area.get().spots().get(g.at());
            if (p == null) p = area.get().spawns().get(g.at());
            if (p != null && content.items().containsKey(g.item()))
                world.improvisos.add(aoLado(id, g.item(), p));
        }
    }

    /** O ponto do mapa costuma ter alguém em cima: o objeto fica a um passo dele, no primeiro chão livre, a começar pela frente da tela. */
    private World.Improviso aoLado(String id, String item, Point p) {
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * (i + 1), x = p.x() + Math.cos(a) * 0.9, y = p.y() + Math.sin(a) * 0.9;
            if (!nav.get().isBlockedAt(x, y) && nav.get().lineClear(p.x(), p.y(), x, y)) return new World.Improviso(id, item, x, y);
        }
        return new World.Improviso(id, item, p.x(), p.y());
    }

    /** Um dos pontos do encontro; sem nenhum, a uns 12 m do jogador. */
    private Point spawnPoint(EncounterDef enc) {
        List<Point> options = new ArrayList<>();
        for (String s : enc.spots()) {
            Point p = area.get().spots().get(s);
            if (p == null) p = area.get().spawns().get(s);
            if (p != null) options.add(p);
        }
        if (!options.isEmpty()) return options.get(world.fluxos.de("encontros:" + enc.area()).nextInt(options.size()));
        for (int tries = 0; tries < 16; tries++) {
            double a = world.fluxos.de("encontros:" + enc.area()).nextDouble() * Math.PI * 2;
            double x = world.player.x + Math.cos(a) * 12, y = world.player.y + Math.sin(a) * 12;
            if (!nav.get().isBlockedAt(x, y)) return new Point(x, y);
        }
        return new Point(world.player.x, world.player.y);
    }

    private Point near(Point p, double spread) {
        for (int tries = 0; tries < 8 && spread > 0; tries++) {
            double a = world.fluxos.de("encontros:" + world.areaId).nextDouble() * Math.PI * 2;
            double x = p.x() + Math.cos(a) * spread, y = p.y() + Math.sin(a) * spread;
            if (!nav.get().isBlockedAt(x, y)) return new Point(x, y);
        }
        return p;
    }

    // ---------------------------------------------------------------- comandos

    public void attack(String enemyId, boolean hold, List<SimEvent> events) {
        EnemyState e = enemy(enemyId);
        if (e == null) return;
        if (EnemyState.SURRENDERED.equals(e.state)) { // rendido não se ataca: decide-se o destino dele
            events.add(new SimEvent.Refused("combate.rendido"));
            return;
        }
        if (EnemyState.DOWN.equals(e.state)) { // D-250: em quem caiu não se bate
            events.add(new SimEvent.Refused("combate.caido"));
            return;
        }
        world.attackTarget = enemyId;
        world.attackRepeat = hold;
        world.dirX = world.dirY = 0;
        world.hasDestination = false;
    }

    public void release() {
        world.attackRepeat = false;
    }

    /** Golpe pesado ou empurrão (RF-222), contra o alvo atual ou o mais perto ao alcance. */
    public void ability(String ability, List<SimEvent> events) {
        if (!ABILITIES.contains(ability)) return;
        if (cooldownLeft(ability) > 0) {
            events.add(new SimEvent.Refused("combate.recarga"));
            return;
        }
        double cost = HEAVY.equals(ability) ? HEAVY_COST : PUSH_COST;
        if (world.stamina < cost) {
            events.add(new SimEvent.Refused("combate.sem_folego"));
            return;
        }
        EnemyState target = enemy(world.attackTarget);
        if (target == null || EnemyState.DOWN.equals(target.state) || !inReach(target)) target = nearestInReach();
        if (target == null) {
            events.add(new SimEvent.Refused("combate.ninguem_ao_alcance"));
            return;
        }
        spend(cost);
        world.cooldowns.put(ability, world.clock.tick() + ticks(HEAVY.equals(ability) ? HEAVY_COOLDOWN : PUSH_COOLDOWN));
        face(target);
        double intervalo = attackInterval(); // o do que está na mão agora: o golpe pode quebrá-lo ou acabar a briga
        if (HEAVY.equals(ability)) {
            strikeEnemy(target, HEAVY_MULT, true, events);
        } else {
            boolean guardava = EnemyState.GUARD.equals(target.state);
            Point p = afastado(target.x, target.y, world.player.x, world.player.y, PUSH_DISTANCE);
            target.x = p.x();
            target.y = p.y();
            target.staggerUntil = world.clock.tick() + ticks(PUSH_STAGGER);
            interromper(target); // o golpe dele se perde
            target.path.clear();
            economy.train(FIGHTING, 0.3);
            events.add(new SimEvent.EnemyChanged(target.id, "empurrado", null));
            if (guardava) events.add(new SimEvent.EnemyChanged(target.id, "guarda_quebrada", null));
        }
        world.attackReadyTick = Math.max(world.attackReadyTick, world.clock.tick() + ticks(intervalo));
    }

    /** Onde vai parar quem está em (x, y) e é jogado {@code dist} metros para longe de (deX, deY): até onde o chão deixa. */
    private Point afastado(double x, double y, double deX, double deY, double dist) {
        double dx = x - deX, dy = y - deY, d = Math.max(1e-6, Math.hypot(dx, dy));
        for (int i = 10; i > 0; i--) {
            double nx = x + dx / d * dist * i / 10, ny = y + dy / d * dist * i / 10;
            if (nav.get().lineClear(x, y, nx, ny) && !nav.get().isBlockedAt(nx, ny)) return new Point(nx, ny);
        }
        return new Point(x, y);
    }

    /** D-249: o inimigo que levou um golpe pesado do jogador cede para trás, conforme o corpo dele, e perde o golpe que armava. */
    private void recuar(EnemyState e, EnemyDef d) {
        if (e.health <= 0) return;
        Point p = afastado(e.x, e.y, world.player.x, world.player.y, HEAVY_RECOIL * d.recoilOr());
        e.x = p.x();
        e.y = p.y();
        e.path.clear();
        e.staggerUntil = Math.max(e.staggerUntil, world.clock.tick() + ticks(HEAVY_STAGGER));
        interromper(e);
    }

    /** O que ele armava, golpe ou guarda, se perde. */
    private static void interromper(EnemyState e) {
        if (EnemyState.WINDUP.equals(e.state) || EnemyState.GUARD.equals(e.state)) e.state = EnemyState.CHASE;
    }

    public void dodge(double dx, double dy, List<SimEvent> events) {
        if (world.dodgeTicks > 0) return;
        if (world.stamina < DODGE_COST) {
            events.add(new SimEvent.Refused("combate.sem_folego"));
            return;
        }
        double len = Math.hypot(dx, dy);
        if (len < 1e-9) { // para trás
            dx = -Math.cos(world.player.facing);
            dy = -Math.sin(world.player.facing);
            len = 1;
        }
        spend(DODGE_COST);
        economy.train(Economy.VIGOR, 0.05);
        world.dodgeX = dx / len;
        world.dodgeY = dy / len;
        world.dodgeTicks = (int) ticks(DODGE_TIME);
        world.player.path.clear();
        world.hasDestination = false;
    }

    /** O destino de um inimigo rendido (RF-224) ou caído (D-250): o caído só se revista, uma vez, ou se executa. */
    public void resolve(String enemyId, String action, List<SimEvent> events) {
        EnemyState e = enemy(enemyId);
        EnemyDef d = e == null ? null : def(e);
        boolean caido = e != null && EnemyState.DOWN.equals(e.state);
        if (d == null || !caido && !EnemyState.SURRENDERED.equals(e.state)) return;
        if (caido && (SPARE.equals(action) || ROB.equals(action) && e.revistado)) return;
        if (distJogador(e) > RESOLVE_RANGE) {
            events.add(new SimEvent.Refused("combate.longe"));
            return;
        }
        switch (action) {
            case SPARE -> {
                leave(e, "poupado", d.line("poupado"), events);
                chronicle("combate.poupou", d.id(), "Poupou " + d.displayName());
            }
            case ROB -> {
                loot(e, d, events);
                if (caido) { // continua no chão
                    e.revistado = true;
                    chronicle("combate.saqueou", d.id(), "Revistou " + d.displayName() + ", desacordado");
                    return;
                }
                leave(e, "saqueado", d.line("saqueado"), events);
                chronicle("combate.saqueou", d.id(), "Tomou o que " + d.displayName() + " levava");
            }
            case EXECUTE -> {
                int seen = story.deed(EXECUTION_DEED);
                if (seen > 0) events.add(new SimEvent.DeedSeen(EXECUTION_DEED, seen));
                kill(e, d, "executado", events);
            }
            default -> { /* ação desconhecida: nada */ }
        }
    }

    /**
     * O jogador se rende (fuga e rendição valem para os dois lados): os saqueadores
     * levam parte do dinheiro e vão embora. Animais e o que vive no escuro não aceitam.
     * Numa briga (D-250), pedir para parar vale para todos os que brigam; só leva dinheiro quem rouba.
     */
    public void surrender(List<SimEvent> events) {
        boolean briga = emBriga(), perto = false, robs = false;
        List<EnemyState> param = new ArrayList<>();
        for (EnemyState e : world.enemies) {
            EnemyDef d = def(e);
            if (d == null || !e.hostile() || !d.human()) continue;
            boolean aoAlcance = distJogador(e) <= SURRENDER_RANGE;
            if (!briga && !(d.robs() && aoAlcance)) continue;
            param.add(e);
            perto |= aoAlcance;
            robs |= d.robs();
        }
        if (!perto) {
            events.add(new SimEvent.Refused("combate.rendicao_ninguem"));
            return;
        }
        int lost = robs ? robMoney() : 0;
        Set<String> encontros = encontrosDe(param);
        world.attackTarget = null;
        for (EnemyState e : param) leave(e, "foi_embora", def(e).line("vence"), events);
        encerrarBrigaSeAcabou();
        chronicle("combate.rendeu", "", briga && lost == 0 ? "Pediu para parar" : "Rendeu-se; levaram " + lost + " moedas");
        events.add(new SimEvent.PlayerSurrendered(lost));
        perdeu(encontros, events);
    }

    private static Set<String> encontrosDe(List<EnemyState> inimigos) {
        Set<String> ids = new LinkedHashSet<>();
        for (EnemyState e : inimigos) if (e.hostile() && e.encounter != null) ids.add(e.encounter);
        return ids;
    }

    /** Os encontros de quem ainda luta agora: são os que o jogador perde, se cair (D-250). */
    public Set<String> encontrosEmLuta() { return encontrosDe(world.enemies); }

    /** O jogador caiu ou pediu para parar: valem os efeitos de {@code onLose} de cada encontro. */
    public void perdeu(Set<String> encontros, List<SimEvent> events) {
        for (String id : encontros) {
            EncounterDef enc = content.encounters().get(id);
            if (enc != null && enc.onLose() != null) story.applyAll(enc.loseEffects(), null, "olhos", events);
        }
    }

    /**
     * D-259: o jogador vai sair da área. Briga que já tinha começado de verdade (alguém vinha atrás, armava o golpe
     * ou se guardava) conta como fuga; quem só entrou e saiu sem ser notado não fugiu de nada.
     */
    public void deixarBrigaParaTras(List<SimEvent> events) {
        Set<String> ids = new LinkedHashSet<>();
        for (EnemyState e : world.enemies) if (deBriga(e) && atracado(e)) ids.add(e.encounter);
        for (String id : ids) fugiu(id, events);
    }

    /** Ainda está em cima do jogador: persegue, arma o golpe ou se guarda. */
    private static boolean atracado(EnemyState e) {
        return EnemyState.CHASE.equals(e.state) || EnemyState.WINDUP.equals(e.state) || EnemyState.GUARD.equals(e.state);
    }

    /** O jogador se livrou da briga {@code id}: os que sobraram vão embora e valem os efeitos de {@code onFlee}. */
    private void fugiu(String id, List<SimEvent> events) {
        EncounterDef enc = content.encounters().get(id);
        if (enc == null) return;
        for (EnemyState e : world.enemies) if (id.equals(e.encounter) && e.hostile()) leave(e, "foi_embora", null, events);
        events.add(new SimEvent.BrawlFled(id));
        chronicle("combate.fugiu_da_briga", id, "Saiu no meio de uma briga");
        if (enc.onFlee() != null) story.applyAll(enc.fleeEffects(), null, "olhos", events);
    }

    /** D-250: numa briga, saca ou guarda a arma equipada. */
    public void sacar(List<SimEvent> events) {
        if (!emBriga()) return;
        String arma = armaEquipada();
        if (arma == null) {
            world.armaSacada = false;
            events.add(new SimEvent.Refused("combate.sem_arma"));
            return;
        }
        world.armaSacada = !world.armaSacada;
        world.improvisoNaMao = null; // para sacar, larga o que agarrou
        world.improvisoGolpes = 0;
        events.add(world.armaSacada ? new SimEvent.HandChanged("arma", arma) : new SimEvent.HandChanged("punho", null));
    }

    /** D-250: agarra um objeto de briga do chão. */
    public void agarrar(String improvisoId, List<SimEvent> events) {
        if (!emBriga()) return;
        for (World.Improviso o : world.improvisos) {
            if (!o.id().equals(improvisoId)) continue;
            if (Math.hypot(o.x() - world.player.x, o.y() - world.player.y) > GRAB_RANGE) {
                events.add(new SimEvent.Refused("combate.longe"));
                return;
            }
            world.improvisos.remove(o);
            world.improvisoNaMao = o.item();
            world.improvisoGolpes = Math.max(1, (int) content.items().get(o.item()).stat("golpes"));
            world.armaSacada = false; // a mão é uma só
            events.add(new SimEvent.HandChanged("agarrou", o.item()));
            return;
        }
    }

    /** Leva {@link #ROB_FRACTION} do dinheiro (ao menos 1, se houver). Devolve quanto. */
    public int robMoney() {
        int lost = world.dinheiro() <= 0 ? 0 : Math.max(1, (int) Math.round(world.dinheiro() * ROB_FRACTION));
        world.somar(-lost);
        return lost;
    }

    /** Leva até {@link #ROB_ITEMS} unidades da mochila (o que vale mais; nada equipado). Devolve os IDs. */
    public List<String> robItems() {
        List<String> taken = new ArrayList<>();
        for (int i = 0; i < ROB_ITEMS; i++) {
            String best = null;
            int bestValue = 0;
            for (Map.Entry<String, Integer> it : world.inventory.entrySet()) {
                ItemDef def = content.items().get(it.getKey());
                if (def != null && it.getValue() > 0 && def.value() > bestValue) {
                    best = def.id();
                    bestValue = def.value();
                }
            }
            if (best == null || bestValue < 3) break; // ninharia ninguém leva
            economy.take(best, 1);
            taken.add(best);
        }
        return taken;
    }

    /** Agredir um NPC (ato "agressao"): quem viu — e o próprio — muda de ideia. */
    public boolean strikeNpc(String npcId, List<SimEvent> events) {
        ActorState npc = world.npcs.get(npcId);
        if (npc == null || npc.hidden || !npc.present() || !world.areaId.equals(npc.areaId)) return false;
        if (Math.hypot(npc.x - world.player.x, npc.y - world.player.y) > STRIKE_RANGE) {
            events.add(new SimEvent.Refused("combate.longe"));
            return false;
        }
        world.player.facing = Math.atan2(npc.y - world.player.y, npc.x - world.player.x);
        spend(ATTACK_COST);
        int seen = story.deed(AGGRESSION_DEED);
        if (seen > 0) events.add(new SimEvent.DeedSeen(AGGRESSION_DEED, seen));
        events.add(new SimEvent.AmbientLine(null, npcId, content.text("combate.agredido", "Ficou louco?")));
        return true;
    }

    // ---------------------------------------------------------------- a cada tick

    /**
     * O que o jogador faz neste tick por conta do combate: esquivar (substitui o
     * movimento normal) ou ir até o alvo e golpear. Devolve true se a esquiva já moveu o personagem.
     */
    public boolean playerTick(List<SimEvent> events) {
        if (world.dodgeTicks > 0) {
            double step = DODGE_DISTANCE / ticks(DODGE_TIME);
            double nx = world.player.x + world.dodgeX * step, ny = world.player.y + world.dodgeY * step;
            if (!nav.get().isBlockedAt(nx, ny)) {
                world.player.x = nx;
                world.player.y = ny;
            }
            world.player.moving = true;
            world.dodgeTicks--;
            return true;
        }
        EnemyState target = enemy(world.attackTarget);
        if (target == null || !target.hostile() && !EnemyState.SURRENDERED.equals(target.state)) {
            world.attackTarget = null;
            return false;
        }
        if (EnemyState.SURRENDERED.equals(target.state)) {
            world.attackTarget = null;
            world.player.path.clear();
            return false;
        }
        if (!inReach(target)) {
            long now = world.clock.tick();
            Point end = world.player.path.peekLast();
            boolean stale = end == null || Math.hypot(end.x() - target.x, end.y() - target.y) > 1.0;
            if (stale && (world.player.path.isEmpty() || now % 6 == 0)) { // recalcula 5 vezes por segundo
                world.player.path.clear();
                world.player.path.addAll(Pathfinder.findPath(nav.get(), world.player.x, world.player.y, target.x, target.y));
                if (world.player.path.isEmpty()) world.attackTarget = null; // não há como chegar
            }
            return false;
        }
        world.player.path.clear();
        world.player.moving = false;
        face(target);
        if (world.clock.tick() < world.attackReadyTick) return false;
        double custo = attackCost();
        if (world.stamina < custo) return false; // sem fôlego: espera recuperar
        spend(custo);
        world.attackReadyTick = world.clock.tick() + ticks(attackInterval());
        strikeEnemy(target, 1, false, events);
        if (!world.attackRepeat) world.attackTarget = null;
        return false;
    }

    private boolean inReach(EnemyState e) {
        double d = distJogador(e);
        if (d > playerReach()) return false;
        // D-251: arma comprida não espeta através de parede nem de mesa
        return d <= PLAYER_REACH || nav.get().lineClear(world.player.x, world.player.y, e.x, e.y);
    }

    private EnemyState nearestInReach() {
        EnemyState best = null;
        for (EnemyState e : world.enemies) {
            if (!e.hostile() || !inReach(e)) continue;
            if (best == null || distJogador(e) < distJogador(best)) best = e;
        }
        return best;
    }

    private void face(EnemyState e) {
        world.player.facing = Math.atan2(e.y - world.player.y, e.x - world.player.x);
    }

    private void spend(double stamina) {
        world.stamina = Math.max(0, world.stamina - stamina);
        world.exertTick = world.clock.tick();
    }

    /** Um golpe do jogador: chance pela Luta (e pela luz), dano pela arma e pela Luta, menos a proteção do alvo. */
    private void strikeEnemy(EnemyState e, double mult, boolean heavy, List<SimEvent> events) {
        EnemyDef d = def(e);
        if (d == null) return;
        boolean briga = emBriga();
        if (!briga || deArmaNaBriga()) desgaste.golpe(events); // F4-04: o golpe gasta a arma, acerte ou erre
        double chance = 0.72 + (luta() - d.skill()) / 200;
        if (darkArea() && !carriesLight()) chance -= 0.2; // no escuro, sem luz, se erra mais
        chance = clamp(chance, 0.15, 0.95);
        if (!world.fluxos.de("combate").chance(chance)) {
            events.add(new SimEvent.Hit(PLAYER, e.id, 0, heavy));
            return;
        }
        double dmg = weaponDamage() * (0.85 + world.fluxos.de("combate").nextDouble() * 0.3) * (1 + luta() / 100) * mult;
        if (d.fearsLight() && carriesLight() && distJogador(e) <= lightRadius()) dmg *= 1.5;
        boolean guardava = EnemyState.GUARD.equals(e.state);
        boolean quebra = guardava && (heavy || daArma("quebra", 0) > 0 || briga && world.improvisoNaMao != null);
        boolean brecha = daArma("brecha", 0) > 0
                && (EnemyState.WINDUP.equals(e.state) || world.clock.tick() < e.staggerUntil);
        if (brecha) dmg *= daArma("brecha", 1);
        double afasta = daArma("afasta", 0);
        boolean colado = afasta > 0 && !heavy && distJogador(e) < TOO_CLOSE;
        if (colado) dmg *= TOO_CLOSE_MULT;
        if (guardava && !quebra) dmg *= GUARD_LEAK;
        dmg = Math.max(1, dmg - d.protection());
        e.health -= dmg;
        economy.train(FIGHTING, 0.5);
        if (heavy) recuar(e, d);
        if (quebra) {
            interromper(e);
            e.staggerUntil = Math.max(e.staggerUntil, world.clock.tick() + ticks(GUARD_BROKEN));
            events.add(new SimEvent.EnemyChanged(e.id, "guarda_quebrada", null));
        } else if (guardava) events.add(new SimEvent.EnemyChanged(e.id, "aparou", null));
        else if (brecha) events.add(new SimEvent.EnemyChanged(e.id, "brecha", null));
        if (afasta > 0 && !heavy && !colado && !guardava) segurarLonge(e, d, afasta);
        events.add(new SimEvent.Hit(PLAYER, e.id, dmg, heavy));
        if (briga && world.improvisoNaMao != null) acertarComImproviso(e, events);
        else if (briga && deArmaNaBriga() && !world.puxouArma) puxarArma(e, events);
        reagirAoDano(e, d, events);
        if (!heavy && !guardava) levantarGuarda(e, d, events);
    }

    /** D-251: a ponta da lança segura quem avança: ele cede {@code dist} metros (conforme o corpo) e para um instante. */
    private void segurarLonge(EnemyState e, EnemyDef d, double dist) {
        if (e.health <= 0 || !EnemyState.CHASE.equals(e.state)) return; // quem já desce o braço não para na ponta
        Point p = afastado(e.x, e.y, world.player.x, world.player.y, dist * d.recoilOr());
        e.x = p.x();
        e.y = p.y();
        e.path.clear();
        e.staggerUntil = Math.max(e.staggerUntil, world.clock.tick() + ticks(HOLD_STAGGER * d.recoilOr()));
    }

    /** D-251: quem sabe se defender ergue os braços depois de um golpe comum, se não estava golpeando nem tonto. */
    private void levantarGuarda(EnemyState e, EnemyDef d, List<SimEvent> events) {
        long now = world.clock.tick();
        if (d.guard() <= 0 || !EnemyState.CHASE.equals(e.state) || now < e.staggerUntil) return;
        if (!world.fluxos.de("combate").chance(d.guard())) return;
        e.state = EnemyState.GUARD;
        e.hitTick = now + ticks(GUARD_TIME);
        e.path.clear();
        e.moving = false;
        events.add(new SimEvent.EnemyChanged(e.id, "guardou", null));
    }

    /** D-250: o objeto de briga atordoa, corta o golpe anunciado e, no último acerto que aguenta, quebra. */
    private void acertarComImproviso(EnemyState e, List<SimEvent> events) {
        String item = world.improvisoNaMao;
        ItemDef def = content.items().get(item);
        double atordoa = def == null ? 0 : def.stat("atordoa");
        if (atordoa > 0) e.staggerUntil = Math.max(e.staggerUntil, world.clock.tick() + ticks(atordoa));
        interromper(e);
        e.path.clear();
        if (--world.improvisoGolpes > 0) return;
        world.improvisoGolpes = 0;
        world.improvisoNaMao = null;
        events.add(new SimEvent.HandChanged("quebrou", item));
    }

    /** D-250: o primeiro acerto de arma numa briga de mão: o ato, uma fala, e daqui em diante eles largam mais cedo. */
    private void puxarArma(EnemyState atingido, List<SimEvent> events) {
        world.puxouArma = true;
        int seen = story.deed(BLADE_DEED);
        if (seen > 0) events.add(new SimEvent.DeedSeen(BLADE_DEED, seen));
        EnemyState fala = null;
        for (EnemyState e : world.enemies) {
            if (!e.hostile() || def(e) == null || def(e).line("arma") == null) continue;
            if (fala == null || fala == atingido) fala = e; // de preferência quem não acabou de levar o golpe
        }
        if (fala != null) events.add(new SimEvent.EnemyChanged(fala.id, "viu_arma", def(fala).line("arma")));
    }

    /** Fração da vida em que o inimigo larga a luta: a da ficha, ou mais, se nesta briga saiu arma. */
    private double flee(EnemyState e, EnemyDef d) {
        return world.puxouArma && deBriga(e) ? Math.max(d.flee(), Math.min(BLADE_FLEE_MAX, d.flee() * BLADE_FLEE)) : d.flee();
    }

    /** Depois de um golpe que tirou vida do inimigo (do jogador ou de um aliado): morre, rende-se ou foge. */
    void reagirAoDano(EnemyState e, EnemyDef d, List<SimEvent> events) {
        if (e.health <= 0) {
            if (d.human()) cair(e, d, events);
            else kill(e, d, "morreu", events);
            return;
        }
        double flee = flee(e, d);
        if (flee > 0 && e.health <= d.health() * flee && e.hostile()) {
            largar(e, d, null, events);
            venceu(e, events);
        }
    }

    /** O último do encontro acaba de parar de lutar por causa de um golpe: valem os efeitos de {@code onWin}. */
    private void venceu(EnemyState ultimo, List<SimEvent> events) {
        encerrarBrigaSeAcabou();
        EncounterDef enc = encontro(ultimo);
        if (enc == null || enc.onWin() == null) return;
        for (EnemyState e : world.enemies) if (enc.id().equals(e.encounter) && e.hostile()) return;
        story.applyAll(enc.winEffects(), null, "olhos", events);
    }

    /** D-250: gente não morre no golpe: cai desacordada, e isso conta como parar de lutar e treina como o abate. */
    private void cair(EnemyState e, EnemyDef d, List<SimEvent> events) {
        boolean lutava = e.hostile();
        e.state = EnemyState.DOWN;
        e.health = 1;
        e.fleeSince = world.clock.tick();
        e.path.clear();
        e.moving = false;
        if (e.id.equals(world.attackTarget)) world.attackTarget = null;
        economy.train(FIGHTING, 1.0);
        chronicle("combate.derrubou", d.id(), d.displayName() + " caiu desacordado");
        events.add(new SimEvent.EnemyChanged(e.id, "caiu", d.line("cai")));
        if (lutava) {
            abalar(e, d, events);
            venceu(e, events);
        }
    }

    /**
     * D-252: quem vê um companheiro do mesmo encontro cair leva um susto do tamanho de quem caiu. Aguentando,
     * para um instante e perde o golpe que armava; no limite da coragem, rende-se ou foge. Só a queda (ou a
     * execução) assusta: rendição e fuga não, para não virar efeito dominó.
     *
     * @return quantos largaram a luta
     */
    private int abalar(EnemyState caido, EnemyDef quem, List<SimEvent> events) {
        int largaram = 0;
        boolean falou = false;
        for (EnemyState e : world.enemies) {
            EnemyDef d = def(e);
            if (e == caido || d == null || d.courage() <= 0 || quem.dreadOr() <= 0 || !e.hostile()
                    || !java.util.Objects.equals(e.encounter, caido.encounter)) continue;
            e.abalo += quem.dreadOr();
            if (e.abalo < d.courage()) {
                e.staggerUntil = Math.max(e.staggerUntil, world.clock.tick() + ticks(HESITATE_TIME));
                interromper(e);
                e.path.clear();
                events.add(new SimEvent.EnemyChanged(e.id, "hesitou", null));
                continue;
            }
            String fala = falou ? null : d.line("medo"); // num bando, só o primeiro diz por quê
            falou = true;
            largar(e, d, fala, events);
            largaram++;
        }
        return largaram;
    }

    /** O inimigo desiste: rende-se (gente, pela chance dele) ou foge. {@code fala} nula = a fala de sempre. */
    private void largar(EnemyState e, EnemyDef d, String fala, List<SimEvent> events) {
        if (d.human() && world.fluxos.de("combate").chance(d.surrender())) {
            e.state = EnemyState.SURRENDERED;
            e.path.clear();
            e.moving = false;
            if (e.id.equals(world.attackTarget)) {
                world.attackTarget = null;
                world.attackRepeat = false;
            }
            chronicle("combate.rendido", d.id(), d.displayName() + " se rendeu");
            events.add(new SimEvent.EnemyChanged(e.id, "rendeu", fala != null ? fala : d.line("rende")));
        } else {
            e.state = EnemyState.FLEE;
            e.fleeSince = world.clock.tick();
            e.path.clear();
            chronicle("combate.fugiu", d.id(), d.displayName() + " fugiu");
            events.add(new SimEvent.EnemyChanged(e.id, "fugiu", fala != null ? fala : d.line("foge")));
        }
    }

    void kill(EnemyState e, EnemyDef d, String how, List<SimEvent> events) {
        boolean lutava = e.hostile();
        world.enemies.remove(e);
        if (e.id.equals(world.attackTarget)) world.attackTarget = null;
        world.vars.merge(KILLS_VAR + d.id(), 1.0, Double::sum);
        if (!EnemyState.DOWN.equals(e.state)) economy.train(FIGHTING, 1.0); // quem caiu já treinou na queda
        chronicle("combate.abateu", d.id(), d.displayName() + " (" + how + ")");
        events.add(new SimEvent.EnemyChanged(e.id, how, null));
        if (!e.revistado) loot(e, d, events);
        // D-252: ver executar quem já estava no chão também assusta
        boolean assustou = (lutava || "executado".equals(how)) && abalar(e, d, events) > 0;
        if (lutava || assustou) venceu(e, events);
    }

    private void loot(EnemyState e, EnemyDef d, List<SimEvent> events) {
        List<String> items = new ArrayList<>();
        for (ItemDef.Stack s : d.lootList()) {
            if (!content.items().containsKey(s.item())) continue;
            economy.give(s.item(), s.amount());
            for (int i = 0; i < s.amount(); i++) items.add(s.item());
        }
        world.somar(d.money());
        if (!items.isEmpty() || d.money() > 0) events.add(new SimEvent.Looted(e.id, items, d.money()));
    }

    private void leave(EnemyState e, String what, String line, List<SimEvent> events) {
        e.state = EnemyState.LEAVING;
        e.fleeSince = world.clock.tick();
        e.path.clear();
        if (e.id.equals(world.attackTarget)) world.attackTarget = null;
        events.add(new SimEvent.EnemyChanged(e.id, what, line));
    }

    /**
     * Inimigos: perseguem, golpeiam com aviso (dá para esquivar), desistem longe de
     * casa, fogem ou vão embora. Por fim, o fôlego do jogador volta. Devolve o inimigo
     * que derrubou o jogador neste tick, ou null.
     */
    public EnemyState enemiesTick(List<SimEvent> events) {
        long now = world.clock.tick();
        EnemyState winner = null;
        boolean spoke = false;
        aliados.tick(events);
        Set<String> desistiram = new LinkedHashSet<>(); // D-259: brigas de que alguém ficou para trás
        for (Iterator<EnemyState> it = world.enemies.iterator(); it.hasNext(); ) {
            EnemyState e = it.next();
            EnemyDef d = def(e);
            if (d == null) {
                it.remove();
                continue;
            }
            boolean lit = d.fearsLight() && carriesLight() && distJogador(e) <= lightRadius();
            double speed = d.speedOr() * (lit ? 0.5 : 1) * DT;
            e.moving = false;
            switch (e.state) {
                case EnemyState.SURRENDERED -> e.facing = Math.atan2(world.player.y - e.y, world.player.x - e.x);
                case EnemyState.DOWN -> {
                    if (now - e.fleeSince >= ticks(DOWN_TIME)) leave(e, "levantou", null, events);
                }
                case EnemyState.FLEE, EnemyState.LEAVING -> {
                    if (now - e.fleeSince > ticks(FLEE_TIME) || distJogador(e) > GONE_DISTANCE) {
                        it.remove();
                        if (e.id.equals(world.attackTarget)) world.attackTarget = null;
                        continue;
                    }
                    if (e.path.isEmpty() || now - e.pathTick > ticks(1.5)) {
                        double dx = e.x - world.player.x, dy = e.y - world.player.y, len = Math.max(1e-6, Math.hypot(dx, dy));
                        repath(e, e.x + dx / len * 10, e.y + dy / len * 10);
                    }
                    walk(e, speed * (EnemyState.LEAVING.equals(e.state) ? 0.5 : 1));
                }
                case EnemyState.RETURN -> {
                    if (Math.hypot(e.x - e.homeX, e.y - e.homeY) < 0.8 || e.path.isEmpty() && now - e.pathTick > ticks(1)) {
                        e.state = EnemyState.IDLE;
                        e.path.clear();
                    } else {
                        if (e.path.isEmpty()) repath(e, e.homeX, e.homeY);
                        walk(e, speed * 0.6);
                    }
                }
                case EnemyState.IDLE -> {
                    aliados.reavaliarAlvo(e, now, true);
                    if (dist(e, alvo(e)) <= d.aggroOr() && (!alvo(e).jogador() || world.health > 0)) {
                        e.state = EnemyState.CHASE;
                        String line = spoke ? null : d.line("ataque"); // num bando, só o primeiro fala
                        if (line != null) events.add(new SimEvent.EnemyChanged(e.id, "ataca", line));
                        spoke |= line != null;
                    }
                }
                case EnemyState.WINDUP -> {
                    Alvo wa = alvo(e);
                    e.facing = Math.atan2(wa.y() - e.y, wa.x() - e.x);
                    if (now >= e.hitTick) {
                        e.state = EnemyState.CHASE;
                        if (strike(e, wa, d, lit, events)) winner = e;
                    }
                }
                case EnemyState.GUARD -> {
                    Alvo ga = alvo(e);
                    e.facing = Math.atan2(ga.y() - e.y, ga.x() - e.x);
                    if (now >= e.hitTick) e.state = EnemyState.CHASE;
                }
                default -> { // perseguindo
                    if (now < e.staggerUntil) break;
                    aliados.reavaliarAlvo(e, now, false);
                    if (Math.hypot(e.x - e.homeX, e.y - e.homeY) > d.leashOr() || dist(e, alvo(e)) > d.aggroOr() * 2.2) {
                        e.state = EnemyState.RETURN; // desistiu: o jogador fugiu
                        e.path.clear();
                        if (deBriga(e)) desistiram.add(e.encounter);
                        else events.add(new SimEvent.EnemyChanged(e.id, "desistiu", null));
                        break;
                    }
                    double reach = d.reachOr();
                    if (dist(e, alvo(e)) <= reach * 0.9) {
                        e.path.clear();
                        Alvo ca = alvo(e);
                        e.facing = Math.atan2(ca.y() - e.y, ca.x() - e.x);
                        if (now >= e.nextAttackTick && (!ca.jogador() || world.health > 0)) {
                            e.state = EnemyState.WINDUP;
                            e.hitTick = now + ticks(d.windupOr());
                            e.nextAttackTick = now + ticks(d.attackTimeOr() * (lit ? 2.5 : 1));
                        }
                    } else {
                        if (e.path.isEmpty() || now - e.pathTick > ticks(0.5)) {
                            Alvo pa = alvo(e);
                            repath(e, pa.x(), pa.y());
                        }
                        walk(e, speed);
                    }
                }
            }
        }
        separate();
        // um que fica para trás não é fuga: só quando ninguém da mesma briga ainda vem atrás
        desistiram.removeIf(id -> world.enemies.stream().anyMatch(e -> id.equals(e.encounter) && atracado(e)));
        for (String id : desistiram) fugiu(id, events);
        encerrarBrigaSeAcabou();
        // o fôlego volta depois de um respiro; faminto, volta pela metade (D-046)
        if (now - world.exertTick > ticks(REGEN_DELAY)) {
            double regen = STAMINA_REGEN * DT * (economy.starving() ? 0.5 : 1);
            world.stamina = Math.min(maxStamina(), world.stamina + regen);
        }
        return winner;
    }

    /** O golpe anunciado sai: acerta se o jogador ainda estiver ao alcance e não estiver esquivando. */
    private boolean strike(EnemyState e, Alvo alvo, EnemyDef d, boolean lit, List<SimEvent> events) {
        if (!alvo.jogador()) {
            aliados.golpeEmAliado(e, d, alvo.id(), dist(e, alvo), lit, events);
            return false;
        }
        if (world.dodgeTicks > 0 || dist(e, alvo) > d.reachOr() * 1.3) {
            events.add(new SimEvent.Hit(e.id, PLAYER, 0, false));
            return false;
        }
        double chance = clamp(0.75 + (d.skill() - luta()) / 200, 0.2, 0.95);
        if (!world.fluxos.de("combate").chance(chance)) {
            events.add(new SimEvent.Hit(e.id, PLAYER, 0, false));
            return false;
        }
        double dmg = Math.max(1, d.damage() * (0.85 + world.fluxos.de("combate").nextDouble() * 0.3) - equipped("protecao"));
        if (lit) dmg *= 0.7;
        world.health = Math.max(0, world.health - dmg);
        economy.train(Economy.VIGOR, 0.1);
        events.add(new SimEvent.Hit(e.id, PLAYER, dmg, false));
        if (world.health < maxHealth() * WOUND_AT) machucar(events);
        return world.health <= 0;
    }

    /** D-253: a surra deixa a mão machucada por {@link #WOUND_DAYS} dias; apanhar de novo renova, não soma. */
    private void machucar(List<SimEvent> events) {
        if (!content.afflictions().containsKey(WOUND)) return;
        double falta = WOUND_DAYS - story.afflictions().qty(etrava.sim.story.Afflictions.PLAYER, WOUND);
        if (falta > 0) story.afflictions().add(etrava.sim.story.Afflictions.PLAYER, WOUND, falta, events);
    }

    /** Dois inimigos não ocupam o mesmo lugar: quem encosta é afastado, sem entrar em parede. */
    private void separate() {
        List<EnemyState> all = world.enemies;
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                EnemyState a = all.get(i), b = all.get(j);
                if (EnemyState.DOWN.equals(a.state) || EnemyState.DOWN.equals(b.state)) continue; // passa-se por cima
                double dx = b.x - a.x, dy = b.y - a.y, d = Math.hypot(dx, dy);
                if (d >= ENEMY_SPACING) continue;
                if (d < 1e-6) { // exatamente no mesmo ponto: um lado fixo, para continuar determinístico
                    dx = 1;
                    dy = 0;
                    d = 1;
                }
                double push = Math.min(ENEMY_SPACING - d, 0.06) / 2;
                nudge(a, -dx / d * push, -dy / d * push);
                nudge(b, dx / d * push, dy / d * push);
            }
        }
    }

    private void nudge(EnemyState e, double dx, double dy) {
        if (!nav.get().isBlockedAt(e.x + dx, e.y + dy)) {
            e.x += dx;
            e.y += dy;
        }
    }

    private void repath(EnemyState e, double tx, double ty) {
        e.path.clear();
        e.path.addAll(Pathfinder.findPath(nav.get(), e.x, e.y, tx, ty));
        e.pathTick = world.clock.tick();
    }

    private static void walk(EnemyState e, double step) {
        double remaining = step;
        while (remaining > 0 && !e.path.isEmpty()) {
            Point t = e.path.peekFirst();
            double dx = t.x() - e.x, dy = t.y() - e.y, d = Math.hypot(dx, dy);
            if (d > 1e-9) e.facing = Math.atan2(dy, dx);
            if (d <= remaining) {
                e.x = t.x();
                e.y = t.y();
                remaining -= d;
                e.path.pollFirst();
            } else {
                e.x += dx / d * remaining;
                e.y += dy / d * remaining;
                remaining = 0;
            }
            e.moving = true;
        }
    }


    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void chronicle(String type, String ref, String text) {
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), type, ref, text));
    }
}
