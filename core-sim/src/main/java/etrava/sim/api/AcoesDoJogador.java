package etrava.sim.api;

import etrava.sim.combat.Combat;
import etrava.sim.content.ContainerDef;
import etrava.sim.content.DetailDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.ItemDef;
import etrava.sim.content.JobDef;
import etrava.sim.economy.Economy;
import etrava.sim.nav.Pathfinder;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.story.Story;
import etrava.sim.world.ActorState;
import etrava.sim.world.World;
import java.util.List;

/**
 * Tratamento dos comandos do jogador e das ações que eles deixam pendentes (ir falar,
 * agredir, abrir contêiner, trabalhar). O que só a {@link Simulation} faz (trocar de
 * área, pular tempo) vem pelo {@link MotorDaSimulacao}.
 */
final class AcoesDoJogador {
    private static final int SLEEP_UNTIL_HOUR = 6;

    private final World world;
    private final ContentDb content;
    private final Story story;
    private final Economy economy;
    private final Combat combat;
    private final MotorDaSimulacao motor;

    AcoesDoJogador(World world, ContentDb content, Story story, Economy economy, Combat combat,
            MotorDaSimulacao motor) {
        this.world = world;
        this.content = content;
        this.story = story;
        this.economy = economy;
        this.combat = combat;
        this.motor = motor;
    }

    /** Aplica um comando. Devolve true se ele fez o tempo saltar. */
    boolean apply(Command c, List<SimEvent> events) {
        ActorState player = world.player;
        boolean cenaAberta = world.dialogue != null && world.dialogue.cena; // F4-06: a cena não prende o jogador
        boolean talking = world.dialogue != null && !cenaAberta, trading = world.trade != null;
        boolean talkCommand = c instanceof Command.Choose || c instanceof Command.Advance
                || c instanceof Command.LeaveDialogue || c instanceof Command.AskAbout;
        boolean tradeCommand = c instanceof Command.Buy || c instanceof Command.Sell || c instanceof Command.Cambiar || c instanceof Command.TakeItem
                || c instanceof Command.CloseTrade;
        // valem a qualquer hora, até com o jogo parado: caderno e mochila
        boolean anytime = c instanceof Command.MarkFact || c instanceof Command.UseItem || c instanceof Command.Equip
                || c instanceof Command.Unequip;
        if (!anytime && ((talkCommand ? !(talking || cenaAberta) : talking) || trading != tradeCommand)) return false; // comando fora de hora
        if (!anytime && !talkCommand && !tradeCommand) {
            if (!(c instanceof Command.Talk)) world.pendingTalk = null;
            if (!(c instanceof Command.OpenContainer)) world.pendingContainer = null;
            if (!(c instanceof Command.Examine)) world.pendingDetail = null;
        }
        boolean needsPeace = c instanceof Command.Talk || c instanceof Command.Wait || c instanceof Command.Sleep
                || c instanceof Command.Work || c instanceof Command.Repair || c instanceof Command.Craft || c instanceof Command.Practice || c instanceof Command.OpenTrade || c instanceof Command.OpenContainer || c instanceof Command.Examine;
        if (cenaAberta && (needsPeace || c instanceof Command.Travel)) return false; // durante a cena, nada de espera, trabalho ou comércio
        if (needsPeace && combat.inCombat()) {
            events.add(new SimEvent.Refused("combate.agora_nao"));
            return false;
        }
        if (c instanceof Command.MoveTo || (c instanceof Command.MoveDir && !isStop(c)) || c instanceof Command.Talk
                || c instanceof Command.OpenContainer || c instanceof Command.Examine || c instanceof Command.Teleport) {
            world.attackTarget = null; // andar para outro lugar é parar de atacar
        }
        if (!(c instanceof Command.Strike)) world.pendingStrike = null;
        switch (c) {
            case Command.Talk t -> {
                ActorState npc = world.npcs.get(t.npcId());
                if (npc == null || npc.hidden || !npc.present() || !motor.area().id().equals(npc.areaId)) return false;
                if (Math.hypot(npc.x - player.x, npc.y - player.y) <= etrava.sim.party.Grupo.alcanceDaConversa(world, npc.id)) {
                    beginTalk(npc, events);
                } else {
                    world.dirX = world.dirY = 0;
                    world.hasDestination = false;
                    player.path.clear();
                    player.path.addAll(Pathfinder.findPath(motor.nav(), player.x, player.y, npc.x, npc.y));
                    world.pendingTalk = player.path.isEmpty() ? null : npc.id;
                }
            }
            case Command.Choose ch -> story.choose(ch.index(), events);
            case Command.Advance a -> story.advance(events);
            case Command.LeaveDialogue l -> story.leave(events);
            case Command.AskAbout a -> story.askAbout(a.factId(), events);
            case Command.MarkFact m -> {
                if (m.marked() && world.knows(m.factId())) world.marked.add(m.factId());
                else world.marked.remove(m.factId());
            }
            case Command.MoveTo m -> {
                world.dirX = world.dirY = 0;
                player.path.clear();
                player.path.addAll(Pathfinder.findPath(motor.nav(), player.x, player.y, m.x(), m.y()));
                if (player.path.isEmpty()) {
                    world.hasDestination = false;
                } else {
                    Point end = player.path.peekLast();
                    world.hasDestination = true;
                    world.destinationX = end.x();
                    world.destinationY = end.y();
                    if (Math.abs(end.x() - m.x()) > 1e-9 || Math.abs(end.y() - m.y()) > 1e-9)
                        events.add(new SimEvent.DestinationAdjusted(end.x(), end.y()));
                }
            }
            case Command.MoveDir m -> {
                double len = Math.sqrt(m.dx() * m.dx() + m.dy() * m.dy());
                if (len < 1e-9) {
                    world.dirX = world.dirY = 0;
                } else {
                    world.dirX = m.dx() / len;
                    world.dirY = m.dy() / len;
                    player.path.clear();
                    world.hasDestination = false;
                }
            }
            case Command.ForcarMultidao f -> { } // tratado em Simulation.apply (depuração, F3-04)
            case Command.Teleport t -> {
                motor.stopPlayer();
                if (!motor.nav().isBlockedAt(t.x(), t.y())) {
                    player.x = t.x();
                    player.y = t.y();
                }
            }
            case Command.Wait w -> {
                long from = world.clock.tick();
                int hours = Math.max(1, Math.min(12, w.hours()));
                boolean interrupted = motor.skipTime(hours * world.clock.ticksPerHour(), true);
                events.add(new SimEvent.TimeSkipped(from, world.clock.tick(), false, interrupted));
                return true;
            }
            case Command.PayRent p -> {
                String motivo = new etrava.sim.economy.Aluguel(content, world, story).pagar(p.rentId());
                if (motivo != null) events.add(new SimEvent.Refused(motivo));
            }
            case Command.Sleep s -> {
                return dormir(events);
            }
            case Command.UseItem u -> {
                ItemDef item = content.items().get(u.itemId());
                if (economy.use(u.itemId(), events) && item != null && item.stat("cura") > 0) combat.heal(item.stat("cura"));
            }
            case Command.Attack a -> combat.attack(a.enemyId(), a.hold(), events);
            case Command.ReleaseAttack r -> combat.release();
            case Command.Ability a -> combat.ability(a.ability(), events);
            case Command.Dodge d -> combat.dodge(d.dx(), d.dy(), events);
            case Command.Resolve r -> combat.resolve(r.enemyId(), r.action(), events);
            case Command.Surrender x -> combat.surrender(events);
            case Command.DrawWeapon x -> combat.sacar(events);
            case Command.Grab g -> combat.agarrar(g.improvisoId(), events);
            case Command.Strike st -> {
                ActorState npc = world.npcs.get(st.npcId());
                if (npc == null || npc.hidden || !npc.present() || !motor.area().id().equals(npc.areaId)) return false;
                if (Math.hypot(npc.x - player.x, npc.y - player.y) <= Combat.STRIKE_RANGE) {
                    motor.stopPlayer();
                    combat.strikeNpc(npc.id, events);
                } else {
                    world.dirX = world.dirY = 0;
                    world.hasDestination = false;
                    player.path.clear();
                    player.path.addAll(Pathfinder.findPath(motor.nav(), player.x, player.y, npc.x, npc.y));
                    world.pendingStrike = player.path.isEmpty() ? null : npc.id;
                }
            }
            case Command.Equip e -> economy.equip(e.itemId());
            case Command.Unequip u -> economy.unequip(u.slot());
            case Command.Work w -> world.pendingJob = w.jobId();
            case Command.Repair r -> { return repair(r.itemId(), events); }
            case Command.Craft k -> { return craft(k.recipeId(), events); }
            case Command.Practice p -> { return practice(p.practiceId(), p.target(), p.redirect(), events); }
            case Command.OpenTrade o -> economy.openTrade(o.merchantId(), events);
            case Command.Buy b -> economy.buy(b.itemId());
            case Command.Sell s -> economy.sell(s.itemId());
            case Command.Cambiar c2 -> economy.cambiar(c2.de(), c2.quantia());
            case Command.TakeItem t -> economy.takeFromContainer(t.itemId(), events);
            case Command.CloseTrade x -> economy.closeTrade(events);
            case Command.Examine x -> {
                DetailDef def = content.details().get(x.detailId());
                double[] p = def == null || !def.examinavel() || !def.area().equals(motor.area().id()) ? null : def.ponto(motor.area());
                if (p == null) return false;
                world.pendingDetail = def.id();
                if (Math.hypot(p[0] - player.x, p[1] - player.y) > def.alcance()) {
                    world.dirX = world.dirY = 0;
                    world.hasDestination = false;
                    player.path.clear();
                    player.path.addAll(Pathfinder.findPath(motor.nav(), player.x, player.y, p[0], p[1]));
                    if (player.path.isEmpty()) world.pendingDetail = null;
                } else {
                    approachDetail(events);
                }
            }
            case Command.OpenContainer o -> {
                ContainerDef def = content.containers().get(o.containerId());
                double[] p = def == null ? null : economy.containerPoint(def);
                if (p == null) return false;
                if (economy.nearContainer(def)) {
                    motor.stopPlayer();
                    economy.openContainer(def.id(), events);
                } else {
                    world.dirX = world.dirY = 0;
                    world.hasDestination = false;
                    player.path.clear();
                    player.path.addAll(Pathfinder.findPath(motor.nav(), player.x, player.y, p[0], p[1]));
                    world.pendingContainer = player.path.isEmpty() ? null : def.id();
                }
            }
            case Command.EnterArea e -> motor.enterArea(e.areaId(), e.spawn(), events);
            case Command.DismissCompanion d -> story.grupo(d.npc(), false, events);
            case Command.Travel tr -> {
                return motor.travel(tr.destino(), tr.mode(), events);
            }
        }
        return false;
    }

    private static boolean isStop(Command c) {
        return c instanceof Command.MoveDir m && Math.abs(m.dx()) < 1e-9 && Math.abs(m.dy()) < 1e-9;
    }

    /** O jogador ia agredir alguém: chegando perto, agride. */
    void approachStrike(List<SimEvent> events) {
        if (world.pendingStrike == null) return;
        ActorState npc = world.npcs.get(world.pendingStrike);
        if (npc == null || npc.hidden || !motor.area().id().equals(npc.areaId)) {
            world.pendingStrike = null;
        } else if (Math.hypot(npc.x - world.player.x, npc.y - world.player.y) <= Combat.STRIKE_RANGE) {
            world.pendingStrike = null;
            motor.stopPlayer();
            combat.strikeNpc(npc.id, events);
        } else if (world.player.path.isEmpty()) {
            world.pendingStrike = null;
        }
    }

    /** Dormir até de manhã, onde o jogador estiver. Devolve true se o tempo saltou. */
    private boolean dormir(List<SimEvent> events) {
        motor.stopPlayer();
        String recusa = new etrava.sim.economy.Aluguel(content, world, story).recusaDeSono(); // F4-03
        if (recusa != null) {
            events.add(new SimEvent.Refused(recusa));
            return false;
        }
        long from = world.clock.tick(), day = world.clock.ticksPerDay();
        long wake = day * SLEEP_UNTIL_HOUR / 24;
        long delta = Math.floorMod(wake - from % day, day);
        boolean interrupted = motor.skipTime(delta == 0 ? day : delta, true);
        if (!interrupted) world.flags.remove(etrava.sim.travel.Viagem.EXAUSTO); // dormir tira o cansaço da estrada
        motor.chronicle("jogador.dormiu", "", interrupted ? "Sono interrompido" : "Dormiu até de manhã");
        events.add(new SimEvent.TimeSkipped(from, world.clock.tick(), true, interrupted));
        return true;
    }

    /**
     * Trabalho ou comércio pedido por uma conversa (efeitos {@code startJob}/{@code startTrade})
     * ou por comando: começa assim que não houver conversa aberta. Devolve true se o tempo saltou.
     */
    boolean startPending(List<SimEvent> events) {
        if (world.dialogue != null) return false;
        if (world.trabalhoParado != null) return seguirTrabalho(events);
        if (world.pendingScene != null) {
            story.abrirCenaPendente(events);
            if (world.dialogue != null) return false;
        }
        if (world.pendingSleep) {
            world.pendingSleep = false;
            if (combat.inCombat()) events.add(new SimEvent.Refused("combate.agora_nao"));
            else if (world.trade == null) return dormir(events);
        }
        if (world.pendingHours > 0) {
            double horas = world.pendingHours;
            world.pendingHours = 0;
            if (combat.inCombat()) events.add(new SimEvent.Refused("combate.agora_nao"));
            else if (world.trade == null) {
                motor.stopPlayer();
                long from = world.clock.tick();
                boolean interrupted = motor.skipTime(Math.round(horas * world.clock.ticksPerHour()), true);
                events.add(new SimEvent.TimeSkipped(from, world.clock.tick(), false, interrupted));
                return true;
            }
        }
        if (world.pendingTrade != null) {
            String id = world.pendingTrade;
            world.pendingTrade = null;
            if (world.trade == null) economy.openTrade(id, events);
        }
        if (world.pendingPractice != null) {
            String id = world.pendingPractice, alvo = world.pendingPracticeTarget;
            world.pendingPractice = world.pendingPracticeTarget = null;
            // vinda de uma conversa, usa o nó se o jogador o tiver
            if (world.trade == null && practice(id, alvo, true, events)) return true;
        }
        if (world.pendingJob == null) return false;
        String id = world.pendingJob;
        world.pendingJob = null;
        return world.trade == null && runJob(id, events);
    }

    /**
     * Trabalhar (RF-264): uma ação temporizada. O tempo salta como numa espera — o mundo
     * segue — e pode ser interrompido por um evento, ou parar no meio num imprevisto (D-226).
     */
    private boolean runJob(String jobId, List<SimEvent> events) {
        JobDef job = content.jobs().get(jobId);
        if (!economy.canWork(job)) {
            events.add(new SimEvent.JobRefused(jobId));
            return false;
        }
        motor.stopPlayer();
        if (job.area().equals(motor.area().id())) { // o personagem vai para o posto de trabalho
            Point p = motor.spot(job.area(), job.spot());
            if (!motor.nav().isBlockedAt(p.x(), p.y())) {
                world.player.x = p.x();
                world.player.y = p.y();
            }
        }
        long from = world.clock.tick();
        boolean hungry = economy.starving();
        long total = Math.round(job.hours() * world.clock.ticksPerHour());
        String imprevisto = economy.imprevisto(job);
        if (imprevisto != null) {
            boolean parou = motor.skipTime(total / 2, true);
            motor.react(events, false);
            if (!parou && !combat.inCombat() && story.abrirImprevisto(imprevisto, job, events)) {
                economy.viveuImprevisto(imprevisto);
                world.trabalhoParado = new World.TrabalhoParado(jobId, from, total - total / 2, hungry);
                events.add(new SimEvent.TimeSkipped(from, world.clock.tick(), false, false));
                return true;
            }
            terminarTrabalho(job, from, hungry, parou || motor.skipTime(total - total / 2, true), from, events);
            return true;
        }
        terminarTrabalho(job, from, hungry, motor.skipTime(total, true), from, events);
        return true;
    }

    /** A conversa do imprevisto fechou: o serviço segue até o fim, ou acaba ali. */
    private boolean seguirTrabalho(List<SimEvent> events) {
        World.TrabalhoParado t = world.trabalhoParado;
        world.trabalhoParado = null;
        boolean largou = Boolean.TRUE.equals(world.flags.remove(Economy.LARGOU)) || combat.inCombat();
        long daqui = world.clock.tick();
        terminarTrabalho(content.jobs().get(t.job()), t.inicio(), t.faminto(), largou || motor.skipTime(t.faltam(), true), daqui, events);
        return true;
    }

    private void terminarTrabalho(JobDef job, long from, boolean hungry, boolean interrupted, long salto, List<SimEvent> events) {
        double worked = (world.clock.tick() - from) / (double) world.clock.ticksPerHour();
        events.add(economy.finishJob(job, worked, hungry, interrupted, events));
        economy.desgaste().trabalho(worked, events); // F4-04: a ferramenta na mão gasta por hora
        motor.react(events, false);
        events.add(new SimEvent.TimeSkipped(salto, world.clock.tick(), false, interrupted));
    }

    /**
     * Prática (S1-04): exige, gasta as horas, faz e cobra o custo de alguém. Interrompida no meio, nada
     * acontece: nem efeito, nem custo, nem material gasto. Devolve true se o tempo saltou.
     */
    private boolean practice(String id, String target, boolean redirect, List<SimEvent> events) {
        String recusa = combat.inCombat() ? "combate.agora_nao" : story.practices().recusa(id, target, economy);
        if (recusa != null) {
            events.add(new SimEvent.Refused(recusa));
            return false;
        }
        motor.stopPlayer();
        etrava.sim.content.PracticeDef p = content.practices().get(id);
        long from = world.clock.tick();
        boolean interrupted = motor.skipTime(Math.round(p.hours() * world.clock.ticksPerHour()), true);
        if (!interrupted) {
            story.practices().concluir(id, target, redirect, economy, events);
            motor.chronicle("pratica", id, "Praticou: " + p.displayName());
            motor.react(events, false);
        }
        events.add(new SimEvent.TimeSkipped(from, world.clock.tick(), false, interrupted));
        return true;
    }

    /** Alcance, em metros, para usar uma bancada (F4-04). */
    static final double BANCADA_ALCANCE = 2.5;

    /**
     * Conserto (F4-04): perto de um prop {@code bancada} (o prop não tem tags: vale o id conter "bancada"),
     * 1 material, 1 hora, e o Ofício decide se zera o desgaste ou só metade. Treina Ofício.
     */
    private boolean repair(String itemId, List<SimEvent> events) {
        ItemDef item = content.items().get(itemId);
        boolean temItem = world.inventory.getOrDefault(itemId, 0) > 0 || world.equipment.containsValue(itemId);
        if (item == null || !item.wears() || !temItem || economy.desgaste().de(itemId) <= 0) {
            events.add(new SimEvent.Refused("conserto.nada"));
            return false;
        }
        if (!pertoDeBancada()) {
            events.add(new SimEvent.Refused("conserto.sem_bancada"));
            return false;
        }
        String material = null;
        for (String m : item.repairMaterials())
            if (world.inventory.getOrDefault(m, 0) > 0) { material = m; break; }
        if (material == null) {
            events.add(new SimEvent.Refused("conserto.sem_material"));
            return false;
        }
        economy.take(material, 1);
        motor.stopPlayer();
        long from = world.clock.tick();
        economy.desgaste().consertar(itemId, economy.skill("oficio"));
        economy.train("oficio", 1.0);
        boolean interrupted = motor.skipTime(world.clock.ticksPerHour(), true);
        events.add(new SimEvent.TimeSkipped(from, world.clock.tick(), false, interrupted));
        return true;
    }

    /** Há um prop de bancada ao alcance do jogador (F4-04, F4-05). */
    private boolean pertoDeBancada() {
        for (etrava.sim.content.PropPlacement p : motor.area().props())
            if (p.propId().contains("bancada")
                    && Math.hypot(p.x() - world.player.x, p.y() - world.player.y) <= BANCADA_ALCANCE) return true;
        return false;
    }

    /**
     * Receita (F4-05): perto da bancada, com o material e o Ofício mínimo; gasta os materiais, leva as horas,
     * entrega a peça e treina o Ofício. A recusa diz o motivo.
     */
    private boolean craft(String recipeId, List<SimEvent> events) {
        etrava.sim.content.RecipeDef r = content.recipes().get(recipeId);
        if (r == null) {
            events.add(new SimEvent.Refused("receita.desconhecida"));
            return false;
        }
        if (r.needsBench() && !pertoDeBancada()) {
            events.add(new SimEvent.Refused("receita.sem_bancada"));
            return false;
        }
        if (economy.skill(r.skillId()) < r.minSkill()) {
            events.add(new SimEvent.Refused("receita.sem_oficio"));
            return false;
        }
        for (etrava.sim.content.RecipeDef.Stack s : r.inList())
            if (world.inventory.getOrDefault(s.item(), 0) < s.amount()) {
                events.add(new SimEvent.Refused("receita.sem_material"));
                return false;
            }
        for (etrava.sim.content.RecipeDef.Stack s : r.inList()) economy.take(s.item(), s.amount());
        motor.stopPlayer();
        long from = world.clock.tick();
        economy.give(r.out().item(), r.out().amount());
        economy.train(r.skillId(), 1.0);
        events.add(new SimEvent.Crafted(r.id(), r.out().item(), r.out().amount()));
        boolean interrupted = motor.skipTime(Math.round(r.hoursOrDefault() * world.clock.ticksPerHour()), true);
        events.add(new SimEvent.TimeSkipped(from, world.clock.tick(), false, interrupted));
        return true;
    }

    /** O jogador está indo até um contêiner: abre ao chegar perto. */
    void approachContainer(List<SimEvent> events) {
        if (world.pendingContainer == null) return;
        ContainerDef def = content.containers().get(world.pendingContainer);
        if (def == null || economy.containerPoint(def) == null) {
            world.pendingContainer = null;
        } else if (economy.nearContainer(def)) {
            world.pendingContainer = null;
            motor.stopPlayer();
            economy.openContainer(def.id(), events);
        } else if (world.player.path.isEmpty()) {
            world.pendingContainer = null; // chegou o mais perto que dava e não alcançou
        }
    }

    /** O jogador está indo examinar algo: ao chegar perto, olha. */
    void approachDetail(List<SimEvent> events) {
        if (world.pendingDetail == null) return;
        DetailDef def = content.details().get(world.pendingDetail);
        double[] p = def == null || !def.area().equals(motor.area().id()) ? null : def.ponto(motor.area());
        if (p == null) {
            world.pendingDetail = null;
        } else if (Math.hypot(p[0] - world.player.x, p[1] - world.player.y) <= def.alcance()) {
            world.pendingDetail = null;
            motor.stopPlayer();
            story.examinar(def, events);
        } else if (world.player.path.isEmpty()) {
            world.pendingDetail = null;
        }
    }

    /** O jogador está indo falar com alguém: começa a conversa ao chegar perto. */
    void approachTalk(List<SimEvent> events) {
        if (world.pendingTalk == null) return;
        ActorState npc = world.npcs.get(world.pendingTalk), player = world.player;
        if (npc == null || npc.hidden || !motor.area().id().equals(npc.areaId)) {
            world.pendingTalk = null;
            return;
        }
        if (Math.hypot(npc.x - player.x, npc.y - player.y) <= etrava.sim.party.Grupo.alcanceDaConversa(world, npc.id)) {
            beginTalk(npc, events);
        } else if (player.path.isEmpty()) { // o NPC andou: tenta de novo, ou desiste
            player.path.addAll(Pathfinder.findPath(motor.nav(), player.x, player.y, npc.x, npc.y));
            if (player.path.isEmpty()) world.pendingTalk = null;
        }
    }

    private void beginTalk(ActorState npc, List<SimEvent> events) {
        motor.stopPlayer();
        world.pendingTalk = null;
        world.player.facing = Math.atan2(npc.y - world.player.y, npc.x - world.player.x);
        if (npc.path.isEmpty()) npc.facing = Math.atan2(world.player.y - npc.y, world.player.x - npc.x);
        story.startDialogue(npc.id, events);
    }
}
