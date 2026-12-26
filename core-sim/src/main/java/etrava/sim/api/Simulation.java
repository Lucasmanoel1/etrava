package etrava.sim.api;

import etrava.sim.combat.Combat;
import etrava.sim.content.AreaDef;
import etrava.sim.content.EnemyDef;
import etrava.sim.content.ItemDef;
import etrava.sim.content.ContainerDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.EpilogueDef;
import etrava.sim.content.JobDef;
import etrava.sim.economy.Economy;
import etrava.sim.content.NpcDef;
import etrava.sim.content.AmbientDef;
import etrava.sim.content.OriginDef;
import etrava.sim.nav.NavGrid;
import etrava.sim.npc.Agendas;
import etrava.sim.nav.Pathfinder;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.rules.Effect;
import etrava.sim.save.SaveGame;
import etrava.sim.story.Arcs;
import etrava.sim.knowledge.Rumores;
import etrava.sim.story.Story;
import etrava.sim.time.Avanco;
import etrava.sim.time.GameClock;
import etrava.sim.travel.Viagem;
import etrava.sim.world.ActorState;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.EnemyState;
import etrava.sim.world.Scheduled;
import etrava.sim.world.TrocaDeArea;
import etrava.sim.world.World;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Fachada da simulação. A apresentação envia {@link Command}s, chama
 * {@link #step()} em passo fixo e lê o estado por {@link #view()}.
 * Não depende de tela, som nem do relógio do sistema.
 *
 * <p>Duas escalas (SPEC 3.2): a cada tick, movimento na área carregada; a cada
 * 10 minutos de jogo, as agendas de todos os NPCs do mundo; a cada hora, os
 * rumores e os arcos de mundo. Esperar, dormir e a simulação headless pulam de
 * fronteira em fronteira, disparando os eventos agendados na ordem certa.
 */
public final class Simulation {
    /** Duração de um tick em segundos reais. */
    public static final double DT = 1.0 / GameClock.TICKS_PER_SECOND;
    /** Velocidade de caminhada do jogador, em metros por segundo. */
    public static final double WALK_SPEED = 3.5;
    /** NPCs andam sem pressa. */
    public static final double STROLL_SPEED = 1.5;
    /** Ponto por onde NPCs entram e saem de uma área, se o mapa tiver um. */
    public static final String ENTRY_SPOT = "entrada";
    public static final String WALKING = "andando";
    /** Ritmo de eventos (RF-145): multiplicador dos prazos dos arcos. */
    public static final double PACE_NORMAL = 1.0, PACE_CONTEMPLATIVE = 2.0;
    /**
     * Ritmo Explorador (R1-10, PS §26.1): não é multiplicador. Os prazos correm como no Normal, mas o
     * de um arco pessoal só corre depois que o jogador ouviu falar dele; o Cap. I fecha no dia 30 × 1.
     */
    public static final double PACE_EXPLORADOR = -1.0;
    /** Flag que marca o fim do Capítulo I (o epílogo já foi montado). */
    public static final String CHAPTER_ENDED = "capitulo1_encerrado";
    /** Derrota não letal: acorda entre tantas horas depois, com esta fração da vida. */
    public static final int DEFEAT_MIN_HOURS = 4, DEFEAT_MAX_HOURS = 8;
    public static final double DEFEAT_HEALTH = 0.3;
    /** D-250: quem perde uma briga acorda ali mesmo, tantas horas depois. */
    public static final int BRAWL_HOURS = 1;
    /** Fato que quem acha o jogador desacordado passa a saber (facts.yaml). */
    public static final String FOUND_FACT = "jogador_achado_desacordado";
    /** Distância de um ponto de saída que leva a outra área. */
    public static final double EXIT_RANGE = 0.9;
    /** Flags que marcam as áreas e os lugares nomeados por onde o personagem já passou (RF-007). */
    public static final String VISITED = "visitou.";

    private final ContentDb content;
    private final World world;
    private final TrocaDeArea troca;
    private final Agendas agendas;
    private final etrava.sim.casa.Casas casas;
    private final etrava.sim.multidao.Multidao multidao;

    private final List<Command> pending = new ArrayList<>();
    private final List<Command.Timed> commandLog = new ArrayList<>();
    private final Story story;
    private final Arcs arcs;
    private final Economy economy;
    private final Combat combat;
    private final AcoesDoJogador acoes;
    private final Avanco avanco;
    private final Viagem viagem;
    /** Eventos gerados fora de um comando (efeitos agendados); saem no fim do próximo passo. */
    private final List<SimEvent> buffered = new ArrayList<>();

    private Simulation(ContentDb content, World world) {
        this.content = content;
        this.world = world;
        for (etrava.sim.content.GroupDef g : content.groups().values()) { world.gruposInicio.put(g.id(), g.start()); world.grupos.putIfAbsent(g.id(), g.start()); } // F4-01: save sem o campo = o start
        etrava.sim.economy.Aluguel.iniciar(content, world); // F4-03: só os aluguéis da origem
        this.story = new Story(content, world, this::schedule);
        this.arcs = new Arcs(content, world, story);
        this.economy = new Economy(content, world, story);
        this.combat = new Combat(content, world, story, economy, this::navDaTroca, this::areaDaTroca);
        this.avanco = new Avanco(content, world, story, new Rumores(content, world, story), arcs, economy, combat, buffered, new ApoioDoAvanco());
        this.troca = new TrocaDeArea(content, world, story, combat, buffered, new ApoioDaTroca());
        this.casas = new etrava.sim.casa.Casas(content, world, story, troca);
        troca.setCasas(casas);
        this.agendas = new Agendas(content, world, story, troca);
        this.multidao = new etrava.sim.multidao.Multidao(content, world);
        world.figurantes = multidao.lista();
        this.viagem = new Viagem(content, world, story, avanco, troca, combat, economy);
        this.acoes = new AcoesDoJogador(world, content, story, economy, combat, new Motor());
        story.setArcs(arcs);
        story.setEconomy(economy);
        story.setCombat(combat);
        story.setViagem(viagem);
        story.setAgendas(agendas);
    }

    public static Simulation newGame(ContentDb content, long seed, String areaId) {
        return newGame(content, seed, areaId, PACE_NORMAL);
    }

    /**
     * @param areaId área inicial; null = a da origem (content/origins), que também diz o ponto de chegada
     * @param pace   ritmo de eventos: {@link #PACE_NORMAL}, {@link #PACE_CONTEMPLATIVE} ou {@link #PACE_EXPLORADOR} (RF-145)
     */
    public static Simulation newGame(ContentDb content, long seed, String areaId, double pace) {
        return newGame(content, seed, areaId, pace, World.ORIGEM_PADRAO);
    }

    /** @param originId origem da partida (content/origins); id desconhecido cai na padrão */
    public static Simulation newGame(ContentDb content, long seed, String areaId, double pace, String originId) {
        World world = new World(seed, GameClock.DEFAULT_TICKS_PER_DAY);
        world.pace = pace > 0 || pace == PACE_EXPLORADOR ? pace : PACE_NORMAL;
        OriginDef origin = content.origin(originId);
        world.origin = content.origins().containsKey(originId) ? originId : World.ORIGEM_PADRAO;
        for (NpcDef def : content.npcs().values())
            if (!def.ausenteNaOrigem(world.origin)) world.npcs.put(def.id(), new ActorState(def.id(), def.sprite()));
        Simulation sim = new Simulation(content, world);
        for (NpcDef def : content.npcs().values()) if (!def.ausenteNaOrigem(world.origin)) sim.story.initNpc(def);
        world.player.sprite = origin.spriteOuPadrao();
        world.playerChapter = origin.chapterOuPadrao();
        // F1-04: a moeda do dinheiro inicial é a da região da área em que a partida começa
        String inicial = areaId != null ? areaId : origin.startArea() != null && content.area(origin.startArea()) != null
                ? origin.startArea() : content.areas().keySet().iterator().next();
        sim.economy.newGame(origin, inicial);
        for (Map.Entry<String, Integer> o : origin.opinionMap().entrySet())
            world.opinions.merge(o.getKey(), o.getValue(), (a, b) -> Math.max(-100, Math.min(100, a + b)));
        for (String f : origin.flagList()) world.flags.put(f, true);
        for (String ref : origin.knowList()) sim.story.learn(Story.PLAYER, AmbientDef.factId(ref),
                AmbientDef.factVersion(ref), "witnessed", "inicio", null);
        world.health = sim.combat.maxHealth();
        world.stamina = sim.combat.maxStamina();
        String spawn = AreaDef.PLAYER_SPAWN;
        if (areaId == null) {
            areaId = origin.startArea() != null && content.area(origin.startArea()) != null
                    ? origin.startArea() : content.areas().keySet().iterator().next();
            if (origin.startSpawn() != null) spawn = origin.startSpawn();
        }
        sim.troca.loadArea(areaId);
        sim.troca.placePlayer(spawn);
        sim.arcs.init(sim.buffered);
        sim.story.takeDirty();
        sim.story.takeAgendaDirty();
        sim.agendas.atualizar(true);
        sim.multidao.atualizar(sim.troca.area(), sim.troca.nav(), world.clock.hour(), 0);
        sim.troca.refreshVisible();
        return sim;
    }

    /** Retoma uma simulação a partir de um estado já montado (carregado de um save). */
    public static Simulation fromWorld(ContentDb content, World world) {
        Simulation sim = new Simulation(content, world);
        world.player.sprite = content.origin(world.origin).spriteOuPadrao();
        sim.troca.loadArea(world.areaId);
        // NPCs que entraram no conteúdo depois do save começam onde a agenda manda
        for (NpcDef def : content.npcs().values()) {
            if (!world.npcs.containsKey(def.id()) && !def.ausenteNaOrigem(world.origin)) {
                world.npcs.put(def.id(), new ActorState(def.id(), def.sprite()));
                sim.story.initNpc(def);
            }
        }
        // arcos, comerciantes e contêineres que entraram no conteúdo depois do save começam do início
        sim.arcs.init(sim.buffered);
        sim.economy.ensureState();
        if (world.health < 0) world.health = sim.combat.maxHealth(); // save migrado da versão 4
        if (world.stamina < 0) world.stamina = sim.combat.maxStamina();
        sim.story.takeDirty();
        sim.story.takeAgendaDirty();
        // save de uma versão com outro mapa: quem ficou dentro de uma parede volta ao ponto de chegada
        if (sim.troca.nav().isBlockedAt(world.player.x, world.player.y)) sim.troca.placePlayer(AreaDef.PLAYER_SPAWN);
        // só os recém-chegados são posicionados: mexer nos demais mudaria o estado carregado
        for (ActorState npc : world.npcs.values()) {
            NpcDef.Block block = sim.agendas.bloco(npc);
            if (npc.areaId == null && npc.present() && block != null) {
                npc.target = block.at();
                sim.agendas.chegarAoAlvo(npc);
            }
        }
        sim.multidao.atualizar(sim.troca.area(), sim.troca.nav(), world.clock.hour(), 0); // renasce distribuída
        sim.troca.refreshVisible();
        return sim;
    }

    public static Simulation load(ContentDb content, Path file) throws SaveGame.SaveException {
        return fromWorld(content, SaveGame.read(file).world());
    }

    /** Grava o jogo. {@code savedAt} é a data real, informada pela apresentação. */
    public void save(Path file, String savedAt) throws SaveGame.SaveException {
        save(file, savedAt, 0);
    }

    /** {@code playedSeconds}: tempo real de jogo até aqui; fica só no cabeçalho do save, fora do estado (RNF-013). */
    public void save(Path file, String savedAt, long playedSeconds) throws SaveGame.SaveException {
        if (world.dialogue != null)
            throw new SaveGame.SaveException("Não dá para salvar no meio de uma conversa.");
        if (world.trabalhoParado != null)
            throw new SaveGame.SaveException("Não dá para salvar no meio do serviço.");
        if (world.trade != null)
            throw new SaveGame.SaveException("Não dá para salvar com o comércio aberto.");
        if (world.dead)
            throw new SaveGame.SaveException("O personagem morreu. Carregue um jogo salvo.");
        if (combat.inCombat())
            throw new SaveGame.SaveException("Não dá para salvar no meio de uma luta.");
        SaveGame.write(file, world, savedAt, playedSeconds);
    }

    /** Impressão digital do estado inteiro, para comparar duas simulações. */
    public String stateHash() {
        return SaveGame.hash(world);
    }

    public WorldView view() { return world; }
    /** A condição vale agora? Só consulta: quem chama não usa condição com sorteio ou teste (o validador cobra). */
    public boolean vale(etrava.sim.rules.Condition c) { return story.test(c, null); }
    /** O estado mutável em si — só para o save, ferramentas e testes; a apresentação usa {@link #view()}. */
    public World stateWorld() { return world; }
    public AreaDef area() { return troca.area(); }
    public NavGrid nav() { return troca.nav(); }
    private NavGrid navDaTroca() { return troca.nav(); }
    private AreaDef areaDaTroca() { return troca.area(); }
    public ContentDb content() { return content; }
    public List<Command.Timed> commandLog() { return Collections.unmodifiableList(commandLog); }
    /** Mochila, preços, habilidades e trabalhos — consultas para a apresentação e as ferramentas. */
    public Economy economy() { return economy; }
    /** O comércio ou contêiner aberto, com os preços de agora; null se nada está aberto. */
    public TradeView tradeView() { return economy.tradeView(); }
    /** Vida, fôlego, recargas, luz e inimigos — consultas para a apresentação e os testes. */
    public Combat combat() { return combat; }

    /** Enfileira um comando; ele é aplicado no início do próximo tick. */
    public void submit(Command command) {
        pending.add(command);
    }

    /** Avança um tick e devolve o que a apresentação precisa saber. */
    public List<SimEvent> step() {
        List<SimEvent> events = new ArrayList<>();
        if (world.dead) { // morto não age; o mundo espera um save ser carregado (RF-341)
            for (Command c : pending) commandLog.add(new Command.Timed(world.clock.tick(), c));
            pending.clear();
            return events;
        }
        boolean skipped = false;
        for (Command c : pending) {
            commandLog.add(new Command.Timed(world.clock.tick(), c));
            skipped |= apply(c, events);
        }
        pending.clear();
        avanco.react(events, false);
        skipped |= acoes.startPending(events);
        skipped |= viagem.iniciarPendente(events);
        // durante uma conversa com o jogador, ou com o comércio aberto, o mundo fica parado (RF-105, RF-324)
        // a cena de grupo (F4-06) não para o mundo: o tempo corre e quem manda é o relógio da cena
        if (!skipped && !world.conversaParaMundo() && world.trade == null) { // um salto de tempo já consumiu este passo
            if (!combat.playerTick(events)) movePlayer(events); // esquivando, o combate já moveu o personagem
            for (ActorState npc : world.npcs.values()) {
                if (!npc.path.isEmpty() && troca.area().id().equals(npc.areaId)) {
                    if (world.noGrupo(npc.id)) { // o grupo anda na velocidade do jogador (R4-03)
                        Agendas.seguirCaminho(npc, WALK_SPEED * DT);
                    } else if (Agendas.seguirCaminho(npc, STROLL_SPEED * DT)) {
                        agendas.chegou(npc);
                    }
                }
            }
            agendas.seguirGrupo();
            agendas.separar(); // ninguém fica em cima de ninguém (dois blocos no mesmo ponto)
            multidao.atualizar(troca.area(), troca.nav(), world.clock.hour(), DT); // F3-03: fora do save e do hash
            EnemyState winner = combat.enemiesTick(events);
            if (world.health <= 0) {
                defeat(winner, events);
                events.addAll(buffered);
                buffered.clear();
                troca.refreshVisible();
                return events;
            }
            acoes.approachTalk(events);
            acoes.approachContainer(events);
            acoes.approachDetail(events);
            acoes.approachStrike(events);
            troca.takeExit(events);
            if (world.dialogue == null && world.trade == null && !combat.inCombat()) casas.passo(events); // D-239
            if (!world.conversaParaMundo() && world.trade == null) {
                avanco.advanceTo(world.clock.tick() + 1, false);
                if (world.dialogue == null) story.tickAmbient(events);
                else story.tickCena(events);
            }
        }
        events.addAll(buffered);
        buffered.clear();
        troca.refreshVisible();
        return events;
    }

    /**
     * Aplica os comandos pendentes sem avançar o relógio — para a apresentação com o
     * jogo parado (mochila, ficha do personagem, pausa): comer ou trocar de roupa não gasta tempo.
     */
    public List<SimEvent> stepPaused() {
        List<SimEvent> events = new ArrayList<>();
        for (Command c : pending) {
            commandLog.add(new Command.Timed(world.clock.tick(), c));
            apply(c, events);
        }
        pending.clear();
        avanco.react(events, false);
        events.addAll(buffered);
        buffered.clear();
        troca.refreshVisible();
        return events;
    }

    /**
     * Avanço rápido, sem interrupção (depuração e simulação headless): pula de
     * fronteira em fronteira, sem rodar os ticks detalhados.
     */
    public void fastForward(long ticks) {
        if (ticks < 0) throw new IllegalArgumentException("ticks negativo");
        avanco.skipTime(ticks, false);
        troca.refreshVisible();
    }

    /**
     * Aplica efeitos agora, fora de qualquer conversa. Para o console de
     * depuração, ferramentas e testes — não é entrada do jogador nem fica no registro de comandos.
     */
    public void applyNow(List<Effect> effects) {
        for (Effect e : effects) applyEffect(e);
        avanco.react(buffered, false);
        acoes.startPending(buffered);
        viagem.iniciarPendente(buffered);
        troca.refreshVisible();
    }

    /** Depuração (F4-07): falta ao(s) turno(s) de hoje, como o passo de dia faria. Devolve quantos turnos faltaram. */
    public int faltarAoTurnoHoje() {
        return new etrava.sim.economy.Turno(content, world, story).faltarHoje(buffered);
    }

    /** Depuração (D-226): abre um imprevisto agora, como se o serviço {@code job} tivesse parado nele. */
    public boolean abrirImprevisto(String id, String job, List<SimEvent> events) {
        etrava.sim.content.JobDef def = content.jobs().get(job);
        if (def == null || !story.abrirImprevisto(id, def, events)) return false;
        if (world.trabalhoParado == null)
            world.trabalhoParado = new World.TrabalhoParado(job, world.clock.tick(), Math.round(def.hours() * world.clock.ticksPerHour() / 2), false);
        return true;
    }

    /** O epílogo como sairia agora, sem encerrar o capítulo (depuração). */
    public List<String> previewEpilogue() {
        return story.composeEpilogue();
    }

    /** Etapa 7 da demo: o fim da demo que saiu, ou a prévia montada com o mundo de agora; vazio se não houver. */
    public List<String> previewFimDaDemo() {
        List<String> saiu = world.epilogues.get(etrava.sim.story.Balanco.FIM_DA_DEMO);
        if (saiu != null) return saiu;
        for (etrava.sim.content.ChapterDef cap : content.chapters().values())
            if (content.fimDaDemo(cap.id()) != null) return story.compor(content.fimDaDemo(cap.id()), false);
        return List.of();
    }

    /** Desfecho de um arco encerrado, ou null se ele ainda corre. */
    public String arcOutcome(String arcId) {
        return arcs.outcome(arcId);
    }

    /** Agenda efeitos para um tick futuro (RF-162). */
    public void schedule(long atTick, boolean interrupts, List<Effect> effects) {
        long tick = Math.max(atTick, world.clock.tick() + 1);
        Scheduled item = new Scheduled(tick, world.nextSeq++, interrupts, List.copyOf(effects));
        int i = 0;
        while (i < world.scheduled.size() && world.scheduled.get(i).tick() <= tick) i++;
        world.scheduled.add(i, item);
    }

    // ---------------------------------------------------------------- tempo

    private void applyEffect(Effect effect) {
        story.apply(effect, null, "mundo", buffered);
    }

    private void chronicle(String type, String ref, String text) {
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), type, ref, text));
    }

    // ---------------------------------------------------------------- comandos

    /** Aplica um comando. Devolve true se ele fez o tempo saltar. */
    private boolean apply(Command c, List<SimEvent> events) {
        if (c instanceof Command.ForcarMultidao f) { // depuração (F3-04): só a apresentação muda
            multidao.forcar(f.quantos());
            return false;
        }
        return acoes.apply(c, events);
    }

    /**
     * Saídas da área carregada que levam a algum lugar agora (a condição passa), com o ponto do
     * mapa de cada uma — para a apresentação mostrar portas e passagens sob o cursor.
     */
    public List<ContentDb.Exit> openExits() {
        return troca.openExits();
    }

    // ---------------------------------------------------------------- derrota e morte

    /**
     * Vida zero (RF-340/341). Numa área ou contra um inimigo letal, é a morte: o mundo
     * para e a apresentação mostra o que aconteceu com ele. Senão, derrota não letal:
     * saqueadores levam dinheiro e coisas, o personagem acorda horas depois num lugar
     * plausível, ferido, e o mundo andou sem ele. Perder uma briga (D-250) custa menos: na mesma
     * área, uma hora depois, sem itens perdidos.
     */
    private void defeat(EnemyState winner, List<SimEvent> events) {
        EnemyDef by = winner == null ? null : content.enemies().get(winner.type);
        ContentDb.AreaEntry entry = content.areaEntry(troca.area().id());
        String byId = by == null ? "" : by.id();
        stopPlayer();
        if ((entry != null && entry.lethal()) || (by != null && by.lethal())) {
            world.dead = true;
            world.attackTarget = null;
            chronicle("jogador.morreu", byId, "O personagem morreu" + (by == null ? "" : " (" + by.displayName() + ")"));
            events.add(new SimEvent.PlayerDied(byId, story.composeEpilogue()));
            return;
        }
        boolean briga = combat.emBriga();
        java.util.Set<String> encontros = combat.encontrosEmLuta();
        if (aliadoDePe()) { // o grupo arrasta o jogador: sem roubo, no mesmo lugar, 1 a 2 h
            int hours = briga ? BRAWL_HOURS : 1 + world.fluxos.de("derrota").nextInt(2);
            levantarNoLugar(byId, hours, 0, content.text("cronica.arrastado", "Derrotado; o grupo o arrastou para longe"),
                    encontros, events);
            return;
        }
        boolean robbers = false;
        for (EnemyState e : world.enemies) {
            EnemyDef d = content.enemies().get(e.type);
            robbers |= d != null && d.robs() && e.hostile();
        }
        int lost = robbers ? combat.robMoney() : 0;
        if (briga) {
            levantarNoLugar(byId, BRAWL_HOURS, lost, content.text("cronica.perdeu_briga", "Perdeu a briga")
                    + (lost > 0 ? ", e " + lost + " moedas" : ""), encontros, events);
            return;
        }
        List<String> items = robbers ? combat.robItems() : List.of();
        long from = world.clock.tick();
        combat.leaveArea();
        combat.perdeu(encontros, events);
        // acorda num lugar plausível (areas.yaml: wakeAt), horas depois
        String wakeArea = troca.area().id(), wakeSpot = null;
        if (entry != null && entry.wakeAt() != null && entry.wakeAt().indexOf('/') > 0) {
            wakeArea = entry.wakeAt().substring(0, entry.wakeAt().indexOf('/'));
            wakeSpot = entry.wakeAt().substring(entry.wakeAt().indexOf('/') + 1);
        }
        if (!wakeArea.equals(troca.area().id()) && content.area(wakeArea) != null) {
            String fromArea = world.areaId;
            for (ActorState npc : world.npcs.values()) if (!npc.path.isEmpty() && !world.noGrupo(npc.id)) agendas.chegarAoAlvo(npc);
            troca.loadArea(wakeArea);
            events.add(new SimEvent.AreaChanged(fromArea, wakeArea));
        }
        Point p = wakeSpot == null ? null : troca.area().spots().get(wakeSpot);
        if (p != null && !troca.nav().isBlockedAt(p.x(), p.y())) {
            world.player.x = p.x();
            world.player.y = p.y();
        } else {
            troca.placePlayer(AreaDef.PLAYER_SPAWN);
        }
        troca.reaparecerGrupo(); // o grupo acorda junto do jogador
        int hours = DEFEAT_MIN_HOURS + world.fluxos.de("derrota").nextInt(DEFEAT_MAX_HOURS - DEFEAT_MIN_HOURS + 1);
        avanco.skipTime(hours * world.clock.ticksPerHour(), false);
        combat.leaveArea(); // ninguém ataca quem acabou de acordar
        world.health = Math.max(1, Math.round(combat.maxHealth() * DEFEAT_HEALTH));
        world.stamina = combat.maxStamina();
        String finder = entry == null ? null : entry.finder();
        ActorState f = finder == null ? null : world.npcs.get(finder);
        if (f == null || !f.present()) {
            finder = null;
        } else {
            story.learn(finder, FOUND_FACT, null, "witnessed", "viu", null);
            story.remember(finder, "socorreu", "player");
        }
        chronicle("jogador.derrotado", byId, "Derrotado" + (by == null ? "" : " por " + by.displayName())
                + "; acordou " + hours + " h depois" + (lost > 0 ? ", sem " + lost + " moedas" : "")
                + (items.isEmpty() ? "" : ", sem " + String.join(", ", items)));
        events.add(new SimEvent.PlayerDefeated(from, world.clock.tick(), lost, items, world.areaId, finder, byId));
    }

    /** Há companheiro de pé no grupo (o jogador derrotado não fica largado). */
    private boolean aliadoDePe() {
        for (String id : world.party) {
            World.AllyState a = world.allies.get(id);
            if (a != null && World.DE_PE.equals(a.estado)) return true;
        }
        return false;
    }

    /** Derrota sem sair do lugar: arrastado pelo grupo, ou no fim de uma briga. {@code lost} já foi descontado. */
    private void levantarNoLugar(String byId, int hours, int lost, String cronica, java.util.Set<String> encontros,
            List<SimEvent> events) {
        long from = world.clock.tick();
        combat.leaveArea();
        combat.perdeu(encontros, events);
        avanco.skipTime(hours * world.clock.ticksPerHour(), false);
        combat.leaveArea(); // ninguém ataca quem acabou de se levantar
        world.health = Math.max(1, Math.round(combat.maxHealth() * DEFEAT_HEALTH));
        world.stamina = combat.maxStamina();
        chronicle("jogador.derrotado", byId, cronica + " (" + hours + " h)");
        events.add(new SimEvent.PlayerDefeated(from, world.clock.tick(), lost, List.of(), world.areaId, null, byId));
    }

    // ---------------------------------------------------------------- trabalho e comércio

    // ---------------------------------------------------------------- conversa

    // ---------------------------------------------------------------- jogador

    private void stopPlayer() {
        world.player.path.clear();
        world.dirX = world.dirY = 0;
        world.hasDestination = false;
        world.player.moving = false;
    }

    private void movePlayer(List<SimEvent> events) {
        ActorState player = world.player;
        double speed = WALK_SPEED * (economy.overloaded() ? Economy.OVERLOAD_SPEED : 1); // carga demais pesa (RF-200)
        double step = speed * DT, dirX = world.dirX, dirY = world.dirY;
        if (dirX != 0 || dirY != 0) {
            double nx = player.x + dirX * step, ny = player.y + dirY * step;
            boolean moved = false;
            // desliza ao longo de paredes: tenta o movimento inteiro, depois cada eixo
            if (!troca.nav().isBlockedAt(nx, ny)) {
                player.x = nx;
                player.y = ny;
                moved = true;
            } else if (dirX != 0 && !troca.nav().isBlockedAt(nx, player.y)) {
                player.x = nx;
                moved = true;
            } else if (dirY != 0 && !troca.nav().isBlockedAt(player.x, ny)) {
                player.y = ny;
                moved = true;
            }
            player.facing = Math.atan2(dirY, dirX);
            player.moving = moved;
            return;
        }
        boolean wasWalking = !player.path.isEmpty();
        boolean arrived = Agendas.seguirCaminho(player, step);
        if (wasWalking && arrived) {
            world.hasDestination = false;
            events.add(new SimEvent.PlayerArrived(player.x, player.y));
        }
    }

    /** O que o tratamento de comandos pede à simulação (não é API pública). */
    private final class Motor implements MotorDaSimulacao {
        @Override public AreaDef area() { return troca.area(); }
        @Override public NavGrid nav() { return troca.nav(); }
        @Override public void stopPlayer() { Simulation.this.stopPlayer(); }
        @Override public boolean skipTime(long ticks, boolean interruptible) {
            return avanco.skipTime(ticks, interruptible);
        }
        @Override public boolean enterArea(String areaId, String spawn, List<SimEvent> events) {
            return troca.enterArea(areaId, spawn, events);
        }
        @Override public void chronicle(String type, String ref, String text) {
            Simulation.this.chronicle(type, ref, text);
        }
        @Override public void react(List<SimEvent> events, boolean snap) { avanco.react(events, snap); }
        @Override public boolean travel(String destino, String mode, List<SimEvent> events) {
            return viagem.viajar(destino, mode, events);
        }
        @Override public Point spot(String areaId, String name) { return agendas.ponto(areaId, name); }
    }

    /** O que a troca de área pede à simulação (não é API pública). */
    private final class ApoioDaTroca implements TrocaDeArea.Apoio {
        @Override public void stopPlayer() { Simulation.this.stopPlayer(); }
        @Override public void arriveAtTarget(ActorState npc) { agendas.chegarAoAlvo(npc); }
        @Override public void chronicle(String type, String ref, String text) {
            Simulation.this.chronicle(type, ref, text);
        }
    }

    /** O que o avanço do tempo pede à simulação (não é API pública). */
    private final class ApoioDoAvanco implements Avanco.Apoio {
        @Override public void stopPlayer() { Simulation.this.stopPlayer(); }
        @Override public void arriveAtTarget(ActorState npc) { agendas.chegarAoAlvo(npc); }
        @Override public void updateAgendas(boolean snap) { agendas.atualizar(snap); }
        @Override public void applyEffect(Effect effect) { Simulation.this.applyEffect(effect); }
        @Override public void chronicle(String type, String ref, String text) {
            Simulation.this.chronicle(type, ref, text);
        }
    }
}
