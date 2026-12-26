package etrava.sim.story;

import etrava.sim.api.DialogueView;
import etrava.sim.api.SimEvent;
import etrava.sim.content.AmbientDef;
import etrava.sim.content.ArcDef;
import etrava.sim.content.CaravanDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.DeedDef;
import etrava.sim.content.DialogueDef;
import etrava.sim.content.EpilogueDef;
import etrava.sim.content.FactDef;
import etrava.sim.content.NpcDef;
import etrava.sim.content.PropDef;
import etrava.sim.economy.Economy;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.world.ActorState;
import etrava.sim.world.ArcState;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.MemoryEntry;
import etrava.sim.world.DialogueSession;
import etrava.sim.world.KnowledgeEntry;
import etrava.sim.time.GameClock;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * A parte narrativa da simulação: condições e efeitos, quem sabe o quê, rumores
 * entre NPCs, memória e opinião, atos do jogador, diálogos, conversas ambientes
 * e o epílogo. Trabalha sempre sobre o {@link World}; não guarda estado próprio
 * além de dois avisos para a {@code Simulation} ("algo mudou", "reveja as agendas").
 */
public final class Story {
    /** Distância, em metros, para conversar com alguém. */
    public static final double TALK_RANGE = 2.2;
    /** Até onde o jogador escuta uma conversa alheia. */
    public static final double HEAR_RANGE = 9.0, HEAR_PER_OBSERVATION = 0.06;
    /** Ganho-base de habilidade ao usá-la numa conversa, e ao escutar uma conversa alheia até o fim. */
    public static final double SKILL_CHOICE_GAIN = 1.0, OBSERVATION_GAIN = 0.5;
    /** NPCs a esta distância uns dos outros estão "juntos": conversam e trocam rumores. */
    public static final double GROUP_RANGE = 6.0;
    /** Marca de fato que quem sabe conta antes de qualquer outra novidade (S2). */
    public static final String ASSUNTO = "assunto";
    /** Até onde alguém vê o que o jogador faz (RF-089). */
    public static final double WITNESS_RANGE = 10.0;
    /** Quantas lembranças um NPC guarda; as mais antigas somem (RF-084). */
    public static final int MEMORY_LIMIT = 20;
    /** Com opinião daqui para baixo, o NPC se recusa a conversar (RF-089). */
    public static final int REFUSE_OPINION = -40;
    /** Fonte do conhecimento que vem de arcos e eventos, não de uma pessoa. */
    public static final String WORLD = "mundo";
    /** Flag de quem o jogador já conversou: {@code conheceu.<npc>} (aba Pessoas do caderno). */
    public static final String MET = "conheceu.";
    private static final int LINE_TICKS = 80, AMBIENT_CHECK_TICKS = 25;
    public static final String PLAYER = "player";
    private static final String THIS_NPC = "npc";
    public static final String SLEEPING = "dormir";

    /** Como o {@link Story} pede à simulação para agendar efeitos. */
    public interface Scheduler {
        void schedule(long atTick, boolean interrupts, List<Effect> effects);
    }

    private final ContentDb content;
    private final World world;
    private final Scheduler scheduler;
    private Arcs arcs;
    private Economy economy;
    private etrava.sim.combat.Combat combat;
    private etrava.sim.travel.Viagem viagem;
    /** Um efeito mexeu no mundo desde a última vez que os arcos foram conferidos. */
    private boolean dirty;
    /** Algo de que as agendas dependem mudou (estágio de arco, situação de NPC). */
    private boolean agendaDirty;

    public Story(ContentDb content, World world, Scheduler scheduler) {
        this.content = content;
        this.world = world;
        this.scheduler = scheduler;
        this.grupo = new etrava.sim.party.Grupo(content, world, this);
        this.afflictions = new Afflictions(content, world, this);
        this.practices = new Practices(content, world, this, afflictions);
        this.aberturas = new Aberturas(content, world, this);
    }

    private final Afflictions afflictions;
    private final Practices practices;
    private final Aberturas aberturas;

    public Afflictions afflictions() { return afflictions; }
    public Practices practices() { return practices; }

    /** Salário, saídas e comentários de quem anda com o jogador (R4-06); sem estado próprio. */
    private final etrava.sim.party.Grupo grupo;

    public void setArcs(Arcs arcs) { this.arcs = arcs; }
    public void setEconomy(Economy economy) { this.economy = economy; }
    public void setCombat(etrava.sim.combat.Combat combat) { this.combat = combat; }
    public void setViagem(etrava.sim.travel.Viagem viagem) { this.viagem = viagem; }
    public void setAgendas(etrava.sim.npc.Agendas agendas) { this.agendas = agendas; }
    private etrava.sim.npc.Agendas agendas;

    /** Devolve true (uma vez) se algum efeito foi aplicado desde a última consulta. */
    public boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public boolean takeAgendaDirty() {
        boolean was = agendaDirty;
        agendaDirty = false;
        return was;
    }

    void arcChanged() { agendaDirty = true; }

    /** Gancho de {@link Afflictions}: o mundo mudou / a agenda precisa ser revista. */
    void marcarMudou() { dirty = true; }
    void agendaMudou() { agendaDirty = true; }

    // ---------------------------------------------------------------- condições

    /** @param npc o NPC da conversa atual (para "npc" em who/npc), ou null */
    public boolean test(Condition c, String npc) {
        return switch (c) {
            case Condition.All a -> a.of().stream().allMatch(x -> test(x, npc));
            case Condition.Any a -> a.of().stream().anyMatch(x -> test(x, npc));
            case Condition.Not n -> !test(n.of(), npc);
            case Condition.Flag f -> world.flag(f.name()) == f.value();
            case Condition.Var v -> (v.min() == null || world.var(v.name()) >= v.min())
                    && (v.max() == null || world.var(v.name()) <= v.max());
            case Condition.VarDay v -> world.var(v.name()) >= world.clock.day() + v.offset();
            case Condition.Knows k -> knows(resolve(k.who(), npc), k.fact());
            case Condition.Opinion o -> {
                String quem = resolve(o.npc(), npc);
                // S1-05: quem está mal atende pior; só pesa na conversa com ele, não nos arcos nem na opinião guardada
                int value = world.opinion(quem) + (quem.equals(npc) ? afflictions.mood(npc) : 0);
                yield (o.min() == null || value >= o.min()) && (o.max() == null || value <= o.max());
            }
            case Condition.Time t -> {
                int day = world.clock.day();
                double hour = world.clock.minuteOfDay() / 60.0;
                boolean dayOk = (t.dayMin() == null || day >= t.dayMin()) && (t.dayMax() == null || day <= t.dayMax());
                boolean hourOk = true;
                if (t.hourFrom() != null && t.hourTo() != null) {
                    hourOk = t.hourFrom() <= t.hourTo() ? hour >= t.hourFrom() && hour < t.hourTo()
                            : hour >= t.hourFrom() || hour < t.hourTo();
                }
                yield dayOk && hourOk;
            }
            case Condition.Weather w -> {
                String hoje = etrava.sim.world.Clima.tempo(
                        etrava.sim.world.Clima.regiaoDaArea(content, world.areaId), world.seed, world.clock.day());
                yield hoje != null && w.kinds().contains(hoje);
            }
            case Condition.Weekday w -> w.days().contains(etrava.sim.content.ShiftDef.nomeDoDia(world.clock.day()));
            case Condition.NpcIn n -> {
                ActorState actor = world.npcs.get(resolve(n.npc(), npc));
                yield actor != null && n.area().equals(actor.areaId);
            }
            case Condition.NpcStatus n -> {
                ActorState actor = world.npcs.get(resolve(n.npc(), npc));
                yield actor != null && n.status().equals(actor.status);
            }
            case Condition.Arc a -> {
                ArcDef def = content.arcs().get(a.id());
                ArcState state = world.arcs.get(a.id());
                ArcDef.Stage stage = def == null || state == null ? null : def.stage(state.stage());
                if (stage == null) yield false;
                boolean stageOk = a.stages().isEmpty() || a.stages().contains(stage.id());
                yield stageOk && (a.outcome() == null || (stage.terminal() && a.outcome().equals(stage.outcome())));
            }
            case Condition.Prop p -> p.state().equals(propState(p.key()));
            case Condition.Remembers r -> {
                boolean found = false;
                for (MemoryEntry m : world.memories(resolve(r.npc(), npc))) {
                    found |= m.type().equals(r.type()) && (r.subject() == null || r.subject().equals(m.subject()));
                }
                yield found;
            }
            case Condition.Chance ch -> world.fluxos.de("dialogo").chance(ch.probability());
            case Condition.Roll r -> {
                boolean passou = world.fluxos.de("teste").chance(r.chance(economy.skill(r.skill())));
                economy.train(r.skill(), passou ? SKILL_CHOICE_GAIN * 0.5 : SKILL_CHOICE_GAIN); // errar ensina mais
                yield passou;
            }
            case Condition.Has h -> (h.item() == null || economy.count(h.item()) >= h.qty())
                    && (h.money() == null || world.dinheiro() >= h.money());
            case Condition.Skill sk -> {
                double value = economy.skill(sk.name());
                yield (sk.min() == null || value >= sk.min()) && (sk.max() == null || value <= sk.max());
            }
            case Condition.Reputation r -> {
                int value = economy.reputation(r.faction());
                yield (r.min() == null || value >= r.min()) && (r.max() == null || value <= r.max());
            }
            case Condition.Group g -> {
                int value = world.grupos.getOrDefault(g.id(), 0);
                yield (g.min() == null || value >= g.min()) && (g.max() == null || value <= g.max());
            }
            case Condition.Job j -> economy.canWork(content.jobs().get(j.id()));
            case Condition.Selling s -> {
                var m = content.merchants().get(s.id());
                yield m != null && economy.noPonto(m);
            }
            case Condition.Here h -> h.area().equals(world.areaId);
            case Condition.Location l -> {
                etrava.sim.world.Lugares lugares = new etrava.sim.world.Lugares(content, world);
                String aqui = lugares.doJogador();
                yield aqui != null && (l.id() != null ? l.id().equals(aqui) : l.comarca().equals(lugares.comarca(aqui)));
            }
            case Condition.Caravan car -> {
                etrava.sim.world.CaravanState cs = world.caravans.get(car.id());
                CaravanDef def = content.caravans().get(car.id());
                // sem estado salvo = ainda esperando no primeiro extremo
                String fase = cs != null ? cs.fase : etrava.sim.world.CaravanState.ESPERANDO;
                String lugar = cs != null ? cs.lugar : def != null && !def.endList().isEmpty() ? def.endList().get(0) : null;
                yield (cs != null || def != null) && (car.phase() == null || car.phase().equals(fase))
                        && (car.at() == null || car.at().equals(lugar));
            }
            case Condition.KnowsPlace k -> new etrava.sim.world.Lugares(content, world).conhecido(k.id());
            case Condition.Companion comp -> world.noGrupo(resolve(comp.npc(), npc));
            case Condition.Afflicted a -> afflictions.afflicted(resolve(a.owner(), npc), a.tag(), a.id(), a.min());
            case Condition.KnowsPractice k -> world.practices.contains(k.id());
        };
    }

    /** Variante atual de um prop com chave: a que o mundo guarda, ou a inicial do conteúdo. */
    public String propState(String key) {
        String state = world.props.get(key);
        if (state != null) return state;
        PropDef def = content.keyedProp(key);
        return def == null ? null : def.initialState();
    }

    private static String resolve(String who, String npc) {
        return THIS_NPC.equals(who) && npc != null ? npc : who;
    }

    public boolean knows(String who, String fact) {
        return PLAYER.equals(who) ? world.knows(fact) : world.npcKnowledge(who).containsKey(fact);
    }

    // ---------------------------------------------------------------- efeitos

    /**
     * @param npc    o NPC da conversa atual, ou null
     * @param source de onde vem o conhecimento que este efeito der ("npc:id", "conversa:id", "mundo")
     */
    public void apply(Effect effect, String npc, String source, List<SimEvent> events) {
        dirty = true;
        switch (effect) {
            case Effect.SetFlag f -> world.flags.put(f.name(), f.value());
            case Effect.SetVar v -> world.vars.put(v.name(), v.value());
            case Effect.AddVar v -> world.vars.merge(v.name(), v.value(), Double::sum);
            case Effect.SetVarDay v -> world.vars.put(v.name(), (double) (world.clock.day() + v.plusDays()));
            case Effect.Learn l -> learn(resolve(l.who(), npc), l.fact(), l.version(), l.certainty(), source, events);
            case Effect.Opinion o -> addOpinion(resolve(o.npc(), npc), o.add());
            case Effect.SetProp p -> {
                if (!p.state().equals(propState(p.key()))) {
                    world.props.put(p.key(), p.state());
                    world.chronicle.add(new ChronicleEntry(world.clock.tick(), "prop", p.key(),
                            p.key() + " agora está: " + p.state()));
                    if (events != null) events.add(new SimEvent.PropChanged(p.key(), p.state()));
                }
            }
            case Effect.Arc a -> {
                if (arcs != null) arcs.force(a.id(), a.to(), events);
            }
            case Effect.NpcStatus n -> setStatus(resolve(n.npc(), npc), n.status());
            case Effect.Remember r -> remember(resolve(r.npc(), npc), r.type(), r.subject());
            case Effect.Deed d -> deed(d.id());
            case Effect.Chronicle c ->
                    world.chronicle.add(new ChronicleEntry(world.clock.tick(), c.type(), c.ref(), c.text()));
            case Effect.Schedule s -> scheduler.schedule(
                    world.clock.tick() + Math.round(s.hours() * world.clock.ticksPerHour()), s.interrupts(), s.effects());
            case Effect.Give g -> {
                if (g.item() != null) economy.give(g.item(), g.qty());
                world.somar(Math.max(0, g.money()));
            }
            case Effect.Take t -> {
                if (t.item() != null) economy.take(t.item(), t.qty());
                world.somar(-Math.min(world.dinheiro(), Math.max(0, t.money())));
            }
            case Effect.PriceMod p -> economy.priceMod(p.tag(), p.factor());
            case Effect.Train t -> economy.train(t.skill(), t.amount());
            case Effect.Sleep sl -> world.pendingSleep = true;
            case Effect.Pass p -> world.pendingHours += p.hours();
            case Effect.Pawn p -> {
                DialogueSession s = world.dialogue;
                if (s != null && !s.cena && s.npcId != null) s.penhor = new etrava.sim.economy.Penhor(world, content, economy, this, s);
            }
            case Effect.StartJob j -> world.pendingJob = j.id();
            case Effect.StartTrade t -> world.pendingTrade = t.id();
            case Effect.Encounter en -> {
                if (combat != null) combat.forceEncounter(en.id(), events);
            }
            case Effect.NpcSchedule ns -> {
                // troca o conjunto de agenda do NPC; conjunto que ele não tem é aviso e não muda nada
                String alvo = resolve(ns.npc(), npc);
                NpcDef def = alvo != null ? content.npcs().get(alvo) : null;
                if (def == null || ns.set() == null || !def.scheduleSets().containsKey(ns.set())) {
                    org.slf4j.LoggerFactory.getLogger(Story.class).warn(
                            "npcSchedule: '{}' não tem o conjunto de agenda '{}'; efeito ignorado", alvo, ns.set());
                } else {
                    String atual = world.npcScheduleSet.getOrDefault(alvo, def.initialScheduleSet());
                    if (world.afflictionPrevSet.containsKey(alvo)) {
                        world.afflictionPrevSet.put(alvo, ns.set()); // de cama: a agenda nova vale quando sarar (S1-05)
                    } else if (!atual.equals(ns.set())) {
                        world.npcScheduleSet.put(alvo, ns.set());
                        agendaDirty = true;
                    }
                }
            }
            case Effect.Travel tr -> {
                if (viagem != null) viagem.pedir(tr.route(), tr.to());
            }
            case Effect.Group g -> reputacaoDeGrupo(g.id(), g.add(), events);
            case Effect.Party p -> grupo(resolve(p.npc(), npc), p.add(), events);
            case Effect.IrPara x -> irPara(resolve(x.npc(), npc), x.ponto());
            case Effect.Olhar x -> {
                ActorState quem = world.npcs.get(resolve(x.npc(), npc));
                if (quem != null && agendas != null && world.dialogue != null && world.dialogue.cena)
                    agendas.encenarOlhar(quem, resolve(x.alvo(), npc));
            }
            case Effect.Esperar x -> {
                if (world.dialogue != null && world.dialogue.cena)
                    world.dialogue.extraTicks += Math.round(Math.max(0, x.segundos()) * GameClock.TICKS_PER_SECOND);
            }
            case Effect.Scene x -> abrirCena(x.id(), x.at(), events != null ? events : new ArrayList<>());
            case Effect.Afflict a -> afflictions.add(resolve(a.owner(), npc), a.id(), a.qty(), events);
            case Effect.Sustain a -> {
                String dono = resolve(a.owner(), npc);
                afflictions.add(dono, a.id(), Math.max(0, a.qty() - afflictions.qty(dono, a.id())), events);
            }
            case Effect.Heal h -> {
                String alvo = h.target();
                boolean jogador = Afflictions.PLAYER.equals(alvo) || (npc == null && ("chosen".equals(alvo) || THIS_NPC.equals(alvo)));
                if (jogador && combat != null) combat.heal(h.amount()); // NPC não tem vida na simulação: cura de NPC não tem o que mudar
            }
            case Effect.Practice p -> { // como o trabalho: começa quando a conversa fechar (gasta tempo)
                String alvo = "chosen".equals(p.target()) ? THIS_NPC : p.target();
                world.pendingPractice = p.id();
                world.pendingPracticeTarget = THIS_NPC.equals(alvo) ? npc : alvo;
            }
            case Effect.LearnPractice l -> world.practices.add(l.id());
        }
    }

    /**
     * O NPC entra ({@code entrar}) ou sai do grupo (R4-02). Só muda {@code party}/{@code allies}: seguir o jogador e
     * lutar são dos cartões seguintes. Quem não é companheiro (sem {@code companion}) é ignorado com aviso; com o
     * grupo cheio, {@code Refused("grupo.cheio")}.
     */
    public void grupo(String npcId, boolean entrar, List<SimEvent> events) {
        if (entrar) {
            NpcDef def = npcId != null ? content.npcs().get(npcId) : null;
            if (def == null || def.companion() == null) {
                org.slf4j.LoggerFactory.getLogger(Story.class).warn("party: '{}' não é companheiro; efeito ignorado", npcId);
                return;
            }
            if (world.noGrupo(npcId)) return;
            if (world.party.size() >= World.MAX_GRUPO) {
                if (events != null) events.add(new SimEvent.Refused("grupo.cheio"));
                return;
            }
            etrava.sim.content.AllyDef ficha = content.allies().get(def.companion().combat());
            world.party.add(npcId);
            etrava.sim.world.ActorState ator = world.npcs.get(npcId);
            if (ator != null && "away".equals(ator.status)) ator.status = "present"; // quem anda com o jogador está aqui (R4-03, junção)
            world.allies.put(npcId, new World.AllyState(ficha != null ? ficha.health() : 0, World.DE_PE));
            if (events != null) events.add(new SimEvent.PartyChanged(npcId, true));
        } else if (world.party.remove(npcId)) {
            world.allies.remove(npcId);
            world.diasSemPagar.remove(npcId);
            world.vars.remove(npcId + "_dias_sem_pagar");
            if (events != null) events.add(new SimEvent.PartyChanged(npcId, false));
        }
    }

    /** Soma à reputação do grupo (limitada a ±100); só cruzar ±25 / ±50 vira crônica (F4-01). */
    public void reputacaoDeGrupo(String id, int add, List<SimEvent> events) {
        etrava.sim.content.GroupDef def = content.groups().get(id);
        if (def == null) {
            org.slf4j.LoggerFactory.getLogger(Story.class).warn("group: '{}' não existe; efeito ignorado", id);
            return;
        }
        int de = world.grupos.getOrDefault(id, def.start());
        int para = Math.max(-100, Math.min(100, de + add));
        world.grupos.put(id, para);
        if (para == de) return;
        for (int limiar : new int[] {-50, -25, 25, 50}) {
            boolean cruzou = limiar > 0 ? de < limiar && para >= limiar : de > limiar && para <= limiar;
            String texto = def.cronicas().get(String.valueOf(limiar));
            if (cruzou && texto != null)
                world.chronicle.add(new ChronicleEntry(world.clock.tick(), "grupo", id, texto));
        }
        if (events != null) events.add(new SimEvent.GroupChanged(id, de, para));
    }

    public void applyAll(List<Effect> effects, String npc, String source, List<SimEvent> events) {
        for (Effect e : effects) apply(e, npc, source, events);
    }

    /** Alguém passa a saber de um fato. Devolve true se era novidade. */
    public boolean learn(String who, String factId, String version, String certainty, String source,
            List<SimEvent> events) {
        FactDef fact = content.facts().get(factId);
        if (fact == null) return false;
        String v = version != null && fact.hasVersion(version) ? version : fact.defaultVersion();
        KnowledgeEntry entry = new KnowledgeEntry(factId, v, certainty, source, world.clock.day(), world.areaId);
        if (PLAYER.equals(who)) {
            for (KnowledgeEntry k : world.playerKnowledge) {
                if (k.fact().equals(factId) && k.version().equals(v) && k.source().equals(source)) return false;
            }
            // lugares que este fato revela: os que ainda não eram conhecidos antes de saber (PlaceKnown)
            etrava.sim.world.Lugares lugares = new etrava.sim.world.Lugares(content, world);
            List<String> revelados = new ArrayList<>();
            for (etrava.sim.content.LocationDef loc : content.locations().values()) {
                if (loc.knownFacts().contains(factId) && !lugares.conhecido(loc.id())) revelados.add(loc.id());
            }
            world.playerKnowledge.add(entry);
            if (events != null) {
                events.add(new SimEvent.FactLearned(factId, v));
                for (String loc : revelados) events.add(new SimEvent.PlaceKnown(loc, factId));
            }
            return true;
        }
        if (!world.npcs.containsKey(who)) return false;
        // um NPC fica com a primeira versão que ouviu
        boolean fresh = world.npcKnowledge.computeIfAbsent(who, k -> new LinkedHashMap<>())
                .putIfAbsent(factId, entry) == null;
        // quem fica sabendo de um ato do jogador por boca dos outros também muda de ideia, só que menos (RF-281)
        DeedDef deed = fresh && !"witnessed".equals(certainty) ? content.deedByFact(factId) : null;
        if (deed != null) {
            addOpinion(who, deed.hearsay());
            remember(who, "ouviu:" + deed.id(), PLAYER);
        }
        return fresh;
    }

    // ---------------------------------------------------------------- opinião, memória, atos

    public void addOpinion(String npcId, int delta) {
        world.opinions.put(npcId, Math.max(-100, Math.min(100, world.opinion(npcId) + delta)));
    }

    /** O NPC guarda um acontecimento; passando do limite, esquece o mais antigo (RF-084). */
    public void remember(String npcId, String type, String subject) {
        if (!world.npcs.containsKey(npcId)) return;
        List<MemoryEntry> list = world.memories.computeIfAbsent(npcId, k -> new ArrayList<>());
        list.add(new MemoryEntry(type, subject, world.clock.day(), world.npcs.get(npcId).areaId));
        while (list.size() > MEMORY_LIMIT) list.remove(0);
    }

    /**
     * O jogador comete um ato. Quem está por perto, acordado e à vista, vê: muda de
     * opinião, guarda na memória e passa a poder contar aos outros. Sem testemunha,
     * ninguém fica sabendo (RF-089, RF-281). Devolve quantos viram.
     */
    public int deed(String deedId) {
        DeedDef def = content.deeds().get(deedId);
        if (def == null) return 0;
        List<String> witnesses = new ArrayList<>();
        for (ActorState npc : world.npcs.values()) {
            if (!npc.present() || SLEEPING.equals(npc.activity)) continue;
            if (!etrava.sim.party.Grupo.veSempre(content, world, npc.id) // quem está no grupo vê de qualquer lugar (A4)
                    && (npc.hidden || !world.areaId.equals(npc.areaId)
                    || Math.hypot(npc.x - world.player.x, npc.y - world.player.y) > WITNESS_RANGE)) continue;
            witnesses.add(npc.id);
            addOpinion(npc.id, def.witness());
            remember(npc.id, def.id(), PLAYER);
            if (def.fact() != null) learn(npc.id, def.fact(), null, "witnessed", "viu", null);
        }
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), "ato", def.id(), def.displayName()
                + (witnesses.isEmpty() ? " — ninguém viu" : " — visto por " + String.join(", ", witnesses))));
        return witnesses.size();
    }

    /** Um NPC parte, morre, some por um tempo ou volta (RF-087). */
    private void setStatus(String npcId, String status) {
        ActorState npc = world.npcs.get(npcId);
        if (npc == null || status.equals(npc.status)) return;
        npc.status = status;
        npc.path.clear();
        npc.moving = false;
        npc.leaving = false;
        npc.target = null; // ao voltar, a agenda decide de novo onde ele fica
        npc.hidden = !npc.present();
        npc.activity = "";
        agendaDirty = true;
        NpcDef def = content.npcs().get(npcId);
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), "npc", npcId,
                (def != null ? def.displayName() : npcId) + ": " + status));
    }

    // ---------------------------------------------------------------- epílogo

    /**
     * Monta o epílogo do capítulo (RF-163): em cada espaço, o fragmento de maior
     * prioridade cuja condição passa. Espaço sem fragmento válido fica de fora.
     */
    public List<String> composeEpilogue() { return composeEpilogue(false); }

    /**
     * O epílogo do Capítulo I; com {@code carta}, cada fragmento usa o seu {@code letter:} (a mesma
     * coisa contada por carta, para quem está fora da comarca) e, sem ele, o {@code text}.
     */
    public List<String> composeEpilogue(boolean carta) {
        // F6-06: o epílogo é o do capítulo de quem joga (o operário de Fornal lê o cap1_fornal); sem ele, o do Cap. I
        EpilogueDef proprio = content.epilogue(world.playerChapter);
        return compor(proprio != null ? proprio : content.epilogue(etrava.sim.content.ChapterDef.CAP1), carta);
    }

    /** A mesma regra de espaços e fragmentos para qualquer texto no formato do epílogo (o balanço, R6-02). */
    public List<String> compor(EpilogueDef def, boolean carta) {
        List<String> lines = new ArrayList<>();
        if (def == null) return lines;
        for (EpilogueDef.Slot slot : def.slots()) {
            List<EpilogueDef.Fragment> candidates = new ArrayList<>();
            for (EpilogueDef.Fragment f : def.fragments()) if (f.slot().equals(slot.id())) candidates.add(f);
            candidates.sort((a, b) -> Integer.compare(b.priority(), a.priority())); // estável: empate = ordem do arquivo
            for (EpilogueDef.Fragment f : candidates) {
                if (test(f.when(), null)) {
                    lines.add(carta && f.letter() != null ? f.letter() : f.text());
                    break;
                }
            }
        }
        return lines;
    }

    /** O que um NPC já sabe e pensa ao começar o jogo. */
    public void initNpc(NpcDef def) {
        world.opinions.put(def.id(), def.opinion());
        ActorState actor = world.npcs.get(def.id());
        if (actor != null && NpcDef.STATUSES.contains(def.initialStatus())) {
            actor.status = def.initialStatus();
            actor.hidden = !actor.present();
        }
        for (String ref : def.knowsList()) {
            learn(def.id(), AmbientDef.factId(ref), AmbientDef.factVersion(ref), "witnessed", "inicio", null);
        }
    }

    // ---------------------------------------------------------------- diálogos

    /** Abre a conversa com um NPC. Devolve false se ele não tem o que dizer. */
    public boolean startDialogue(String npcId, List<SimEvent> events) {
        NpcDef def = content.npcs().get(npcId);
        DialogueDef dialogue = def == null || def.dialogue() == null ? null : content.dialogues().get(def.dialogue());
        if (dialogue == null) {
            boolean recusa = def != null && !def.falaList().isEmpty() && world.opinion(npcId) <= REFUSE_OPINION;
            String texto = recusa ? recusa(def) : falaSolta(def);
            events.add(new SimEvent.AmbientLine(null, npcId, texto != null ? texto : content.text("npc.sem_conversa", "…")));
            return false;
        }
        if (world.opinion(npcId) <= REFUSE_OPINION) { // não quer conversa com quem fez o que fez (RF-089)
            events.add(new SimEvent.AmbientLine(null, npcId, recusa(def)));
            return false;
        }
        if (patada(def)) {
            events.add(new SimEvent.AmbientLine(null, npcId, recusa(def)));
            return false;
        }
        DialogueSession session = new DialogueSession(dialogue.id(), npcId, def.displayName(), def.portraitId());
        world.dialogue = session;
        world.flags.put(MET + npcId, true); // aba Pessoas do caderno
        events.add(new SimEvent.DialogueOpened(npcId));
        session.abrindo = true;
        for (DialogueDef.Start s : dialogue.start()) {
            if (test(s.when(), npcId)) {
                enter(session, dialogue, s.target(), events);
                if (soUmaFrase(session, dialogue)) { // nada a perguntar: a frase sai em cima da cabeça, sem abrir a tela
                    world.dialogue = null;
                    events.removeIf(e -> e instanceof SimEvent.DialogueOpened o && npcId.equals(o.npcId()));
                    events.add(new SimEvent.AmbientLine(null, npcId, session.text));
                    return false;
                }
                return true;
            }
        }
        close(events);
        return false;
    }

    /** Daqui para baixo a pessoa responde torto antes de aceitar conversa. */
    static final int ATRAVESSADO = -15;
    private static final int HORAS_DE_PATADA = 2;

    /** Quem está de mal com o jogador responde torto da primeira vez; insistindo dentro de duas horas, a conversa abre (D-240). */
    private boolean patada(NpcDef def) {
        if (def.recusaList().isEmpty() || world.opinion(def.id()) > ATRAVESSADO) return false;
        String quando = "patada." + def.id();
        double antes = world.vars.getOrDefault(quando, -1.0);
        if (antes >= 0 && world.clock.tick() - antes <= HORAS_DE_PATADA * world.clock.ticksPerHour()) return false;
        world.vars.put(quando, (double) world.clock.tick());
        return true;
    }

    /** A próxima recusa desta pessoa, na ordem em que foram escritas; sem nenhuma, a de todo mundo. */
    private String recusa(NpcDef def) {
        List<String> l = def.recusaList();
        if (l.isEmpty()) return content.text("npc.recusa", "Com você eu não falo.");
        String vez = "recusou." + def.id();
        int n = (int) world.var(vez);
        world.vars.put(vez, (double) (n + 1) % l.size());
        return l.get(Math.floorMod(n, l.size()));
    }

    /** Maior fala, em letras, que ainda se lê num balão. */
    private static final int BALAO = 140;

    /** A conversa abriu numa fala que só aceita despedida: não vale a tela com o retrato. */
    private boolean soUmaFrase(DialogueSession s, DialogueDef dialogue) {
        if (world.dialogue != s || s.cena || s.text == null || s.text.isBlank() || !s.npcId.equals(s.speakerId)) return false;
        DialogueDef.Node no = dialogue.nodes().get(s.nodeId);
        if (no == null || no.next() != null || s.history.size() > 1 || s.text.length() > BALAO) return false;
        if (!no.effects().isEmpty() || !no.stage().isEmpty() || no.gossip() != null || no.keep()) return false; // tem consequência ou aviso: não passa voando
        if (s.resposta != null && s.resposta.back() != null) return false;
        for (int i : s.choiceIndex) {
            if (i == DialogueSession.RESPOSTA) continue;
            if (i < 0 || !no.choices().get(i).despedida()) return false;
        }
        return true;
    }

    /** Até onde o costume de cumprimentar leva a estima de um vizinho. */
    private static final int COSTUME = 10;

    /**
     * A próxima frase de quem não abre conversa (D-239): a primeira que vale agora e ainda não foi dita; acabando, recomeça.
     * A primeira do dia conta como cumprimento: quem vê o jogador sempre se acostuma com ele.
     */
    private String falaSolta(NpcDef def) {
        if (def == null || def.falaList().isEmpty()) return null;
        java.util.Set<String> ditas = world.falasDitas.computeIfAbsent(def.id(), k -> new java.util.LinkedHashSet<>());
        List<String> valem = new ArrayList<>();
        for (NpcDef.Fala f : def.falaList()) if (test(f.condition(), def.id())) valem.add(f.text());
        if (valem.isEmpty()) return null;
        if (ditas.containsAll(valem)) ditas.removeAll(valem);
        String texto = valem.stream().filter(t -> !ditas.contains(t)).findFirst().orElseThrow();
        ditas.add(texto);
        world.flags.put(MET + def.id(), true);
        String visto = "cumprimento." + def.id();
        if (world.var(visto) < world.clock.day()) {
            world.vars.put(visto, (double) world.clock.day());
            int estima = world.opinion(def.id());
            if (estima < COSTUME) addOpinion(def.id(), 1);
        }
        return texto;
    }

    /** Abre a conversa direto num nó (saída de companheira, R4-06), sem a recusa por opinião. */
    public boolean abrirNo(String npcId, String nodeId, List<SimEvent> events) {
        NpcDef def = content.npcs().get(npcId);
        DialogueDef dialogue = def == null || def.dialogue() == null ? null : content.dialogues().get(def.dialogue());
        if (dialogue == null || !dialogue.nodes().containsKey(nodeId)) return false;
        DialogueSession session = new DialogueSession(dialogue.id(), npcId, def.displayName(), def.portraitId());
        world.dialogue = session;
        world.flags.put(MET + npcId, true);
        events.add(new SimEvent.DialogueOpened(npcId));
        enter(session, dialogue, nodeId, events);
        return true;
    }

    private void enter(DialogueSession session, DialogueDef dialogue, String nodeId, List<SimEvent> events) {
        DialogueDef.Node node = dialogue.nodes().get(nodeId);
        if (node == null) {
            close(events);
            return;
        }
        String text = node.text();
        session.extraTicks = 0; // F4-06: o efeito esperar do nó soma aqui
        session.autoAt = -1;
        if (!node.branch().isEmpty()) { // desvio: a sorte ou o estado do mundo decidem o próximo nó
            applyAll(node.effects(), session.npcId, fonte(session), events);
            applyAll(node.stage(), session.npcId, fonte(session), events);
            for (DialogueDef.Start b : node.branch()) {
                if (test(b.when(), session.npcId)) {
                    enter(session, dialogue, b.target(), events);
                    return;
                }
            }
            if (text.isBlank()) {
                close(events);
                return;
            }
        }
        if (node.gossip() != null) { // nó de novidades: conta algo que o jogador ainda não sabe (RF-125)
            KnowledgeEntry news = news(session.npcId);
            DialogueDef.Node fallback = dialogue.nodes().get(node.gossip());
            if (news == null) {
                if (fallback != null && fallback.gossip() == null) enter(session, dialogue, node.gossip(), events);
                else close(events);
                return;
            }
            text = (text.isBlank() ? "" : text + " ") + content.facts().get(news.fact()).text(news.version());
            learn(PLAYER, news.fact(), news.version(), "claim", fonte(session), events);
        }
        etrava.sim.content.OpeningsDef.Line abertura = null;
        if (session.abrindo && node.gossip() == null && node.speaker() == null && !node.keep()
                && dialogue.start().stream().anyMatch(s -> s.target().equals(nodeId))
                && aberturas.jaOuviu(session.npcId, nodeId)) { // já ouviu esta: mesma conversa, outra primeira fala
            abertura = aberturas.proxima(session.npcId);
            if (abertura != null) {
                text = abertura.text();
                session.abrindo = false;
                session.outraFala = true;
            }
        }
        session.nodeId = nodeId;
        String speaker = node.speaker() != null ? node.speaker() : session.npcId;
        if (node.branch().isEmpty()) {
            applyAll(node.effects(), session.npcId, speaker == null ? fonte(session) : "npc:" + speaker, events);
            applyAll(node.stage(), session.npcId, speaker == null ? fonte(session) : "npc:" + speaker, events);
        }
        NpcDef speakerDef = speaker == null ? null : content.npcs().get(speaker);
        session.speakerName = speakerDef != null && !(session.narrada && node.speaker() == null) ? speakerDef.displayName() : session.npcName;
        session.speakerId = speaker;
        atualizarFalante(session);
        session.text = text;
        if (!text.isBlank()) session.history.add(new DialogueView.Line(session.speakerName, text));
        session.resposta = abertura != null && abertura.reply() != null ? abertura : null;
        listarEscolhas(session, node);
        session.canContinue = session.choices.isEmpty();
        if (session.cena) { // a cena segue sozinha: no tempo da fala ou no prazo da escolha (sem escolher, o ramo padrão)
            long tick = world.clock.tick();
            session.agora = tick;
            if (!session.choices.isEmpty()) {
                if (node.deadline() != null) session.autoAt = tick + Math.round(node.deadline() * GameClock.TICKS_PER_SECOND);
            } else {
                double segundos = node.segundosAuto() > 0 ? node.segundosAuto() : text.isBlank() ? 0 : FALA_CENA_SEGUNDOS;
                session.autoAt = tick + Math.round(segundos * GameClock.TICKS_PER_SECOND) + session.extraTicks;
            }
        }
    }

    /**
     * As escolhas visíveis do nó. Se a fala foi uma abertura, a resposta própria dela entra no lugar da despedida
     * de sempre; as outras alternam entre as redações ({@code alts}) conforme a conversa.
     */
    private void listarEscolhas(DialogueSession session, DialogueDef.Node node) {
        session.choices.clear();
        session.choiceIndex.clear();
        int vez = session.npcId == null ? 0 : aberturas.conversas(session.npcId);
        for (int i = 0; i < node.choices().size(); i++) {
            DialogueDef.Choice c = node.choices().get(i);
            if (session.resposta != null && c.despedida()) continue;
            if (!test(c.when(), session.npcId) || !vendeAgora(c)) continue;
            if (c.first() && session.outraFala) continue;
            if (jaRespondeu(session, node, c)) continue;
            session.choices.add(new DialogueView.Choice(c.redacao(vez), rotulo(c, session)));
            session.choiceIndex.add(i);
        }
        if (!session.choices.isEmpty() && mesaCom(session, node) != null) { // antes da despedida
            session.choices.add(session.choices.size() - 1, new DialogueView.Choice(content.text("jogo.convite", "Joga uma de Mentira?"), null));
            session.choiceIndex.add(session.choiceIndex.size() - 1, DialogueSession.CONVITE);
        }
        if (session.resposta != null && node.next() == null) {
            session.choices.add(new DialogueView.Choice(session.resposta.reply(), null));
            session.choiceIndex.add(DialogueSession.RESPOSTA);
        }
    }

    /** Por quantos dias uma pergunta já respondida fica fora da conversa (D-231). */
    private static final int DIAS_SEM_REPETIR = 12;

    /**
     * Pergunta de conversa cuja resposta o jogador ouviu há pouco: não volta, mudando ou não de redação. Só vale no nó
     * em que a conversa abre, para escolha sem consequência, e só se ainda sobrar uma despedida.
     */
    private boolean jaRespondeu(DialogueSession s, DialogueDef.Node node, DialogueDef.Choice c) {
        if (!perguntaSimples(s, node, c)) return false;
        Double dia = world.vars.get(ouviu(s, c.target()));
        return dia != null && world.clock.day() - dia < DIAS_SEM_REPETIR
                && node.choices().stream().anyMatch(x -> x.target() == null && x.effects().isEmpty() && test(x.when(), s.npcId));
    }

    private boolean perguntaSimples(DialogueSession s, DialogueDef.Node node, DialogueDef.Choice c) {
        if (s.npcId == null || s.cena || s.narrada || c.target() == null || c.relevant() || !c.effects().isEmpty()) return false;
        DialogueDef d = content.dialogues().get(s.dialogueId);
        DialogueDef.Node destino = d.nodes().get(c.target());
        return destino != null && destino.soResposta() && d.start().stream().anyMatch(x -> x.target().equals(node.id()));
    }

    private static String ouviu(DialogueSession s, String no) { return "ouviu." + s.npcId + "." + no; }

    /** Escolha que abre o comércio só aparece com o comerciante no ponto de venda. */
    private boolean vendeAgora(DialogueDef.Choice c) {
        for (Effect e : c.effects()) {
            if (e instanceof Effect.StartTrade t) {
                var m = content.merchants().get(t.id());
                if (m != null && !economy.noPonto(m)) return false;
            }
        }
        return true;
    }

    /** O jogador respondeu à abertura: o NPC pode retrucar, e a conversa segue; sem réplica, acaba ali. */
    private void responder(DialogueSession s, DialogueDef.Node node, List<SimEvent> events) {
        etrava.sim.content.OpeningsDef.Line fala = s.resposta;
        s.history.add(new DialogueView.Line(content.text("dialogo.voce", "Você"), fala.reply()));
        s.resposta = null;
        if (fala.back() == null) {
            close(events);
            return;
        }
        s.text = fala.back();
        s.history.add(new DialogueView.Line(s.speakerName, s.text));
        listarEscolhas(s, node);
        if (s.choices.size() <= 1) { // só sobrou a despedida: a réplica encerra
            s.choices.clear();
            s.choiceIndex.clear();
        }
        s.canContinue = s.choices.isEmpty();
    }

    // ---------------------------------------------------------------- cenas de grupo (F4-06)

    private static final double FALA_CENA_SEGUNDOS = 3;

    private void atualizarFalante(DialogueSession s) {
        ActorState quem = s.speakerId == null ? null : world.npcs.get(s.speakerId);
        if (quem != null) {
            s.speakerX = quem.x;
            s.speakerY = quem.y;
        }
    }

    private void irPara(String npcId, String ponto) {
        DialogueSession s = world.dialogue;
        ActorState quem = world.npcs.get(npcId);
        if (s == null || !s.cena || agendas == null || quem == null || !quem.present() || ponto == null) return;
        String area = s.areaCena;
        int barra = ponto.indexOf('/');
        if (barra >= 0) {
            area = ponto.substring(0, barra);
            ponto = ponto.substring(barra + 1);
        }
        s.encenados.add(quem.id);
        agendas.encenarIrPara(quem, area, ponto);
    }

    /**
     * Efeito {@code scene}: com o jogador na área, abre a cena (o mundo corre, a conversa avança por tempo); sem
     * ele, ou com outra cena ou comércio aberto (uma conversa comum só a adia), a cena roda inteira agora, só com efeitos e crônica.
     */
    private boolean abrirCena(String id, String areaId, List<SimEvent> events) {
        if (world.dialogue != null && !world.dialogue.cena && areaId != null && areaId.equals(world.areaId)) {
            world.pendingScene = id; // D-231: quem pediu para ver a cena vê, assim que a conversa fechar
            world.pendingSceneArea = areaId;
            return true;
        }
        DialogueDef dialogue = content.dialogues().get(id);
        if (dialogue == null) {
            org.slf4j.LoggerFactory.getLogger(Story.class).warn("scene: diálogo '{}' não existe; efeito ignorado", id);
            return false;
        }
        String inicio = null;
        for (DialogueDef.Start st : dialogue.start()) {
            if (test(st.when(), null)) {
                inicio = st.target();
                break;
            }
        }
        if (inicio == null) return false;
        boolean comJogador = world.dialogue == null && world.trade == null && areaId != null && areaId.equals(world.areaId);
        if (!comJogador) {
            rodarSemJogador(dialogue, inicio, events);
            registrarCena(dialogue.id(), false);
            return true;
        }
        DialogueDef.Node primeiro = dialogue.nodes().get(inicio);
        String falante = primeiro != null && primeiro.speaker() != null ? primeiro.speaker() : null;
        NpcDef def = falante == null ? null : content.npcs().get(falante);
        DialogueSession session = new DialogueSession(dialogue.id(), falante, def != null ? def.displayName() : "",
                def != null ? def.portraitId() : null);
        session.cena = true;
        session.areaCena = areaId;
        world.dialogue = session;
        events.add(new SimEvent.DialogueOpened(falante));
        enter(session, dialogue, inicio, events);
        return true;
    }

    /** Roda os nós a partir de {@code no} pelo ramo padrão (o {@code next}), sem tela e sem encenação. */
    private void rodarSemJogador(DialogueDef dialogue, String no, List<SimEvent> events) {
        String atual = no;
        for (int guarda = 0; atual != null && guarda < MAX_NOS_CENA; guarda++) {
            DialogueDef.Node node = dialogue.nodes().get(atual);
            if (node == null) return;
            String falante = node.speaker();
            applyAll(node.effects(), falante, "npc:" + falante, events);
            String desvio = null;
            for (DialogueDef.Start b : node.branch()) {
                if (test(b.when(), falante)) {
                    desvio = b.target();
                    break;
                }
            }
            atual = desvio != null ? desvio : node.next();
        }
    }

    /** Abre a cena que esperava a conversa fechar. */
    public void abrirCenaPendente(List<SimEvent> events) {
        if (world.pendingScene == null) return;
        String id = world.pendingScene, onde = world.pendingSceneArea;
        world.pendingScene = world.pendingSceneArea = null;
        abrirCena(id, onde, events);
    }

    private static final int MAX_NOS_CENA = 500;

    private void registrarCena(String id, boolean comJogador) {
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), "cena", id,
                content.text(comJogador ? "cena.com_jogador" : "cena.sem_jogador",
                        comJogador ? "A cena aconteceu diante do jogador." : "A cena aconteceu sem o jogador.")));
    }

    /** A cena aberta anda um passo no tempo (todo tick, com o relógio rodando). */
    public void tickCena(List<SimEvent> events) {
        DialogueSession s = world.dialogue;
        if (s == null || !s.cena) return;
        long tick = world.clock.tick();
        s.agora = tick;
        atualizarFalante(s);
        if (s.autoAt < 0 || tick < s.autoAt) return;
        DialogueDef.Node node = currentNode();
        s.autoAt = -1;
        if (node == null || node.next() == null) close(events);
        else enter(s, content.dialogues().get(s.dialogueId), node.next(), events);
    }

    /**
     * A novidade mais recente que o NPC sabe e o jogador não: só o que vira rumor,
     * nada além da camada V1, e nunca os atos do próprio jogador.
     */
    public KnowledgeEntry news(String npcId) {
        KnowledgeEntry newest = null;
        NpcDef def = content.npcs().get(npcId);
        for (KnowledgeEntry k : world.npcKnowledge(npcId).values()) {
            if (def != null && def.cala(k.fact())) continue;
            FactDef fact = content.facts().get(k.fact());
            if (fact != null && fact.spreads() && fact.layerIndex() <= 1 && !world.knows(k.fact())
                    && content.deedByFact(k.fact()) == null) {
                if (fact.tags() != null && fact.tags().contains(ASSUNTO)) return k; // o assunto do momento vem antes (S2)
                newest = k;
            }
        }
        return newest;
    }

    private DialogueDef.Node currentNode() {
        DialogueDef dialogue = content.dialogues().get(world.dialogue.dialogueId);
        return dialogue == null ? null : dialogue.nodes().get(world.dialogue.nodeId);
    }

    public void choose(int index, List<SimEvent> events) {
        DialogueSession s = world.dialogue;
        DialogueDef.Node node = s == null ? null : currentNode();
        if (node == null || index < 0 || index >= s.choiceIndex.size()) return;
        s.abrindo = false;
        if (s.jogo != null) { // D-226: a mesa manda na conversa até alguém levantar
            if (s.jogo.escolher(index, events)) close(events);
            return;
        }
        if (s.penhor != null) {
            if (s.penhor.escolher(index, events)) close(events);
            return;
        }
        if (s.choiceIndex.get(index) == DialogueSession.CONVITE) {
            s.history.add(new DialogueView.Line(content.text("dialogo.voce", "Você"), s.choices.get(index).text()));
            s.resposta = null;
            s.jogo = new etrava.sim.jogo.Mesa(world, content, economy, this, s, content.games().get(s.npcId));
            s.jogo.abrir(events);
            return;
        }
        if (s.choiceIndex.get(index) == DialogueSession.RESPOSTA) {
            responder(s, node, events);
            return;
        }
        DialogueDef.Choice choice = node.choices().get(s.choiceIndex.get(index));
        s.history.add(new DialogueView.Line(content.text("dialogo.voce", "Você"), s.choices.get(index).text()));
        if (perguntaSimples(s, node, choice)) world.vars.put(ouviu(s, choice.target()), (double) world.clock.day());
        applyAll(choice.effects(), s.npcId, fonte(s), events);
        if (s.penhor != null) { // o balcão toma a conversa até o jogador sair
            s.resposta = null;
            s.penhor.abrir();
            return;
        }
        trainBy(choice.when()); // usar a Lábia (ou outra habilidade) numa conversa treina a habilidade (RF-180)
        if (choice.target() == null) close(events);
        else enter(s, content.dialogues().get(s.dialogueId), choice.target(), events);
    }

    /** "Vigor, arriscado": a habilidade testada e o tamanho do risco, em palavras. */
    public String risco(Condition.Roll r) {
        double p = r.chance(economy.skill(r.skill()));
        String grau = p < 0.35 ? "dificil" : p < 0.55 ? "arriscado" : p < 0.75 ? "provavel" : "quase_certo";
        var hab = content.skills().skill(r.skill());
        return (hab == null ? r.skill() : hab.name()) + ", " + content.text("risco." + grau, grau.replace('_', ' '));
    }

    /** O rótulo de uma escolha: o do arquivo ou, se ela leva a um teste, o risco dele (D-226). */
    private String rotulo(DialogueDef.Choice c, DialogueSession s) {
        if (c.tag() != null || c.target() == null) return c.tag();
        DialogueDef.Node destino = content.dialogues().get(s.dialogueId).nodes().get(c.target());
        return destino != null && !destino.branch().isEmpty() && destino.branch().get(0).when() instanceof Condition.Roll r ? risco(r) : null;
    }

    /** Quem joga Mentira, disposto a jogar agora, ou null. */
    private etrava.sim.content.GameDef mesaCom(DialogueSession s, DialogueDef.Node node) {
        etrava.sim.content.GameDef g = s.cena || s.narrada || s.npcId == null ? null : content.games().get(s.npcId);
        if (g == null || !test(g.condition(), s.npcId)) return null;
        DialogueDef d = content.dialogues().get(s.dialogueId);
        return d.start().stream().anyMatch(x -> x.target().equals(node.id())) ? g : null;
    }

    /**
     * Um imprevisto no meio do trabalho (D-226): o diálogo {@code id}, contado pelo narrador, com quem deu o serviço
     * por perto. Devolve false se não há o que abrir.
     */
    public boolean abrirImprevisto(String id, etrava.sim.content.JobDef job, List<SimEvent> events) {
        DialogueDef dialogue = content.dialogues().get(id);
        NpcDef def = content.npcs().get(job.giver());
        if (dialogue == null || def == null || world.dialogue != null) return false;
        return narrar(dialogue, def.id(), job.displayName(), def.portraitId(), events);
    }

    /** Examina uma coisa do mapa (D-227): ninguém fala, só se lê o que está ali. */
    public boolean examinar(etrava.sim.content.DetailDef def, List<SimEvent> events) {
        DialogueDef dialogue = content.dialogues().get(def.dialogo());
        return dialogue != null && world.dialogue == null && narrar(dialogue, null, def.name(), null, events);
    }

    private boolean narrar(DialogueDef dialogue, String npcId, String nome, String retrato, List<SimEvent> events) {
        for (DialogueDef.Start st : dialogue.start()) {
            if (!test(st.when(), npcId)) continue;
            DialogueSession session = new DialogueSession(dialogue.id(), npcId, nome, retrato);
            session.narrada = true;
            world.dialogue = session;
            events.add(new SimEvent.DialogueOpened(npcId));
            enter(session, dialogue, st.target(), events);
            return world.dialogue != null;
        }
        return false;
    }

    /** De onde veio o que se soube nesta conversa: da pessoa ou, examinando, dos próprios olhos. */
    private static String fonte(DialogueSession s) { return s.npcId == null ? "olhos" : "npc:" + s.npcId; }

    /** Treina cada habilidade exigida pela condição de uma escolha. */
    private void trainBy(Condition c) {
        switch (c) {
            case Condition.Skill sk -> economy.train(sk.name(), SKILL_CHOICE_GAIN);
            case Condition.All a -> a.of().forEach(this::trainBy);
            case Condition.Any a -> a.of().forEach(this::trainBy);
            default -> { /* nada a treinar */ }
        }
    }

    public void advance(List<SimEvent> events) {
        DialogueSession s = world.dialogue;
        DialogueDef.Node node = s == null ? null : currentNode();
        if (s == null || !s.canContinue) return;
        if (node == null || node.next() == null) close(events);
        else enter(s, content.dialogues().get(s.dialogueId), node.next(), events);
    }

    /** O jogador vira as costas no meio da conversa; o nó pode reagir a isso (RF-107). */
    public void leave(List<SimEvent> events) {
        DialogueSession s = world.dialogue;
        if (s == null) return;
        if (s.jogo != null) {
            s.jogo.abandonar(events);
            close(events);
            return;
        }
        if (s.penhor != null) {
            close(events);
            return;
        }
        DialogueDef.Node node = currentNode();
        // D-230: no imprevisto do trabalho, virar as costas é a última escolha, a sem risco, e não um jeito de escapar dela
        if (s.narrada && s.npcId != null && !s.choices.isEmpty() && node != null && (node.onLeave() == null || node.onLeave().isEmpty())) {
            choose(s.choices.size() - 1, events);
            return;
        }
        if (node != null) applyAll(node.onLeave(), s.npcId, fonte(s), events);
        if (s.cena && node != null && node.next() != null) { // a cena não espera por ele: o resto roda sem tela
            rodarSemJogador(content.dialogues().get(s.dialogueId), node.next(), events);
        }
        close(events);
    }

    /**
     * Perguntar ao NPC sobre um fato do caderno (RF-126). Ele responde com a
     * versão que conhece — que pode ser outra — ou diz que não sabe.
     */
    public void askAbout(String factId, List<SimEvent> events) {
        DialogueSession s = world.dialogue;
        FactDef fact = content.facts().get(factId);
        if (s == null || fact == null || s.jogo != null || s.penhor != null || s.narrada || !world.knows(factId)) return;
        String mine = world.playerKnowledge.stream().filter(k -> k.fact().equals(factId)).findFirst()
                .map(KnowledgeEntry::version).orElse(fact.defaultVersion());
        s.history.add(new DialogueView.Line(content.text("dialogo.voce", "Você"),
                content.text("dialogo.pergunta", "Ouvi uma coisa:") + " " + fact.text(mine)));
        KnowledgeEntry theirs = world.npcKnowledge(s.npcId).get(factId);
        String answer;
        if (theirs == null) {
            answer = content.text("dialogo.nao_sei", "Disso eu não sei nada.");
        } else if (theirs.version().equals(mine)) {
            answer = content.text("dialogo.ouvi_igual", "Foi o que chegou aqui também.");
            learn(PLAYER, factId, theirs.version(), "claim", fonte(s), events);
        } else {
            answer = fact.text(theirs.version());
            learn(PLAYER, factId, theirs.version(), "claim", fonte(s), events);
        }
        s.speakerName = s.npcName;
        s.text = answer;
        s.history.add(new DialogueView.Line(s.npcName, answer));
    }

    private void close(List<SimEvent> events) {
        if (world.dialogue == null) return;
        DialogueSession fechada = world.dialogue;
        String npcId = fechada.npcId;
        events.add(new SimEvent.DialogueClosed(npcId));
        world.dialogue = null;
        if (fechada.cena) { // F4-06: os encenados voltam à agenda e a crônica registra
            if (agendas != null) {
                for (String id : fechada.encenados) {
                    ActorState a = world.npcs.get(id);
                    if (a != null) agendas.encenarLiberar(a);
                }
            }
            agendaDirty = true;
            registrarCena(fechada.dialogueId, true);
            return;
        }
        if (npcId != null) grupo.aoFecharConversa(npcId, events);
    }

    // ---------------------------------------------------------------- conversas ambientes

    /** Chamado a cada tick, só na simulação detalhada: toca a conversa em curso ou procura uma nova. */
    public void tickAmbient(List<SimEvent> events) {
        long tick = world.clock.tick();
        if (world.ambientId != null) {
            AmbientDef def = content.ambients().get(world.ambientId);
            if (def == null || !gathered(def)) { // alguém foi embora: a conversa morre
                world.ambientId = null;
                return;
            }
            if (tick < world.ambientNextTick) return;
            if (world.ambientLine < def.lines().size()) {
                AmbientDef.Line line = def.lines().get(world.ambientLine++);
                events.add(new SimEvent.AmbientLine(def.id(), line.speaker(), line.text()));
                world.ambientNextTick = tick + LINE_TICKS;
                return;
            }
            finishAmbient(def, events);
            return;
        }
        if (tick % AMBIENT_CHECK_TICKS != 0) return;
        for (AmbientDef def : content.ambients().values()) {
            Long last = world.ambientLast.get(def.id());
            if (grupo.ehComentario(def.id())) continue; // comentário de viagem: quem toca é o Grupo (R4-06)
            if (last != null && (def.cooldownHours() <= 0
                    || tick - last < def.cooldownHours() * world.clock.ticksPerHour())) continue;
            if (!gathered(def) || !playerHears(def) || !test(def.when(), null)) continue;
            world.ambientId = def.id();
            world.ambientLine = 0;
            world.ambientNextTick = tick;
            return;
        }
    }

    private void finishAmbient(AmbientDef def, List<SimEvent> events) {
        String speaker = def.lines().get(0).speaker();
        for (String ref : def.facts()) {
            for (String p : def.participants()) {
                learn(p, AmbientDef.factId(ref), AmbientDef.factVersion(ref), "rumor", "npc:" + speaker, null);
            }
            if (playerHears(def)) {
                learn(PLAYER, AmbientDef.factId(ref), AmbientDef.factVersion(ref), "rumor", "conversa:" + def.id(), events);
            }
        }
        if (playerHears(def)) economy.train(Economy.OBSERVATION, OBSERVATION_GAIN); // escutar treina Observação
        world.ambientLast.put(def.id(), world.clock.tick());
        world.ambientId = null;
    }

    /** Todos os participantes na área carregada, à vista, parados e perto uns dos outros. */
    private boolean gathered(AmbientDef def) {
        ActorState first = null;
        for (String id : def.participants()) {
            ActorState a = world.npcs.get(id);
            if (a == null || a.hidden || !a.path.isEmpty() || !world.areaId.equals(a.areaId)) return false;
            if (first == null) first = a;
            else if (Math.hypot(a.x - first.x, a.y - first.y) > GROUP_RANGE) return false;
        }
        return first != null;
    }

    private boolean playerHears(AmbientDef def) {
        ActorState first = world.npcs.get(def.participants().get(0));
        return first != null && Math.hypot(first.x - world.player.x, first.y - world.player.y) <= hearRange();
    }

    /** Quem tem Observação escuta conversas alheias de mais longe (RF-184): até +6 m com 100. */
    public double hearRange() {
        return HEAR_RANGE + HEAR_PER_OBSERVATION * (economy == null ? 0 : economy.skill(Economy.OBSERVATION));
    }
}
