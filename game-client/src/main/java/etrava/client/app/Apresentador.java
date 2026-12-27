package etrava.client.app;

import etrava.client.render.SceneRenderer.ActorDraw;
import etrava.client.ui.telas.TelaViagem;
import etrava.sim.api.SimEvent;
import etrava.sim.combat.Combat;
import etrava.sim.save.SaveGame;
import etrava.sim.world.EnemyState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Traduz os eventos da simulação em apresentação (avisos, números de dano, lampejos, balões,
 * golpes, corpos no chão). O estado só de apresentação mora aqui; o {@code EtravaGame} lê e desenha.
 */
public final class Apresentador {
    private static final Logger LOG = LoggerFactory.getLogger(Apresentador.class);
    public static final float STRIKE_TIME = 0.32f;
    public static final float CORPO_DURA = 25f, QUEDA = 0.6f;

    private final Contexto ctx;
    private final AcoesDoJogo acoes;

    /** Quem está no meio de um golpe → segundos que faltam da animação. */
    public final Map<String, Float> strikes = new HashMap<>();
    /** Números de dano subindo da cabeça de quem apanhou: {id, texto, segundos, cor (0 = jogador)}. */
    public final List<Object[]> floaters = new ArrayList<>();
    /** Personagem → segundos de lampejo depois de um golpe. */
    public final Map<String, Float> flashes = new HashMap<>();
    /** V3: o som do golpe pela arma (assets/config/animacoes.yaml). */
    public etrava.client.render.Animacoes animacoesCfg;
    /** D-249: quem levou um golpe: {dx, dy do desenho em relação ao lugar de verdade, segundos que faltam do deslize}. Só desenho. */
    public final Map<String, double[]> recuos = new HashMap<>();
    public static final float RECUO_TEMPO = 0.18f;
    /** D-249: segundos que o mundo ainda fica parado pelo impacto, e quanto falta para outro golpe comum poder parar. */
    public float pausaImpacto, respiroImpacto;

    /** D-250: quem caiu desacordado → segundos desde a queda; quem não está aqui e está caído já estava antes. */
    public final Map<String, Float> quedas = new HashMap<>();
    /** D-250: quem levou um golpe há pouco → segundos que faltam para a placa dele voltar a ser só a barra. */
    public final Map<String, Float> apanharam = new HashMap<>();
    /** D-250: com o que o jogador deu o último golpe (item, ou null = punho). */
    public String maoDoGolpe;
    /** D-250: a luta em curso é uma briga: vem do BrawlStarted e vale enquanto a simulação disser. */
    private boolean briga;

    /** V3: o último golpe de cada um foi o pesado (escolhe a animação do golpe). */
    public final Map<String, Boolean> pesados = new HashMap<>();
    /** V3: o último desenho de cada inimigo, para deixar o corpo no chão quando ele é abatido. */
    public final Map<String, ActorDraw> ultimoInimigo = new HashMap<>();
    /** V3: corpos no chão (só apresentação): o desenho, o tempo desde a queda e quanto dura. */
    public final List<Object[]> corpos = new ArrayList<>();
    /** Depuração (R2-07, capturas): figuras paradas sem NPC no conteúdo, postas pelo comando {@code figura}. */
    public final List<ActorDraw> figuras = new ArrayList<>();
    /** V3: inimigos que estão armando o golpe (o brilho do aviso sai uma vez, no começo). */
    public final java.util.Set<String> armandoAntes = new java.util.HashSet<>();
    /** V3: o jogador acabou de perder e vai se levantar quando a página da derrota fechar. */
    public boolean levantarPendente;

    public Apresentador(Contexto ctx, AcoesDoJogo acoes) {
        this.ctx = ctx;
        this.acoes = acoes;
        ctx.apres = this;
    }

    /** R1-07: a tela de viagem, criada na primeira vez e refeita se a interface do jogo for refeita. */
    private TelaViagem viagem;

    /** R3-07: a última oferta de viagem, para reabrir o painel depois de esperar a caravana. */
    private SimEvent.TravelOffered ultimaOferta;
    private boolean reabrirOferta;

    /** Abre o painel de viagem: destinos a pé e as caravanas que saem do lugar do jogador. */
    public void ofertarViagem(SimEvent.TravelOffered o) {
        var v = ctx.sim.view();
        viagem().oferecer(TelaViagem.destinos(ctx.content, v.areaId(), o.exitSpot(), o.destinos()),
                TelaViagem.caravanasDaqui(ctx.content, ctx.sim.stateWorld().caravans, v.clock(), lugarDoJogador()));
    }

    public TelaViagem viagem() {
        var stage = ctx.ui.stage();
        if (viagem == null || viagem.stage() != stage) {
            viagem = new TelaViagem(ctx.hud.ui(), ctx.texts, stage, c -> ctx.sim.submit(c));
            viagem.aoEsperar(() -> reabrirOferta = true);
            for (var raiz : viagem.raizes()) stage.addActor(raiz);
        }
        return viagem;
    }

    /** A viagem está andando (a tela de estrada cobre o jogo)? Não cria a tela. */
    public boolean viagemNaEstrada() {
        return viagem != null && viagem.naEstrada();
    }

    /** Esc com a viagem na tela: fecha o painel sem viajar (ou é engolido na estrada). Devolve se tratou. */
    public boolean escViagem() {
        return viagem != null && viagem.esc();
    }

    /** D-250: a cada quadro, depois dos eventos: acabada a briga, perder outra luta volta a ter o texto de sempre. */
    public void conferirBriga() {
        briga = ctx.sim.combat().emBriga();
    }

    /** D-250: cena nova (outra área, jogo carregado): os ids dos inimigos se repetem, as quedas não passam de uma à outra. */
    public void esquecerQuedas() {
        quedas.clear();
        apanharam.clear();
    }

    public void aplicar(List<SimEvent> events) {
        boolean comecaBriga = events.stream().anyMatch(SimEvent.BrawlStarted.class::isInstance);
        briga |= comecaBriga;
        java.util.Set<String> roubadas = new java.util.HashSet<>(); // R3-07: caravanas roubadas neste lote (o assalto vem antes da chegada)
        for (SimEvent e : events) {
            switch (e) {
                case SimEvent.AreaChanged a -> {
                    acoes.rebuildScene();
                    corpos.clear();
                    ultimoInimigo.clear();
                    // pela beira não há porta: escurece um instante e diz onde se chegou
                    var de = etrava.client.render.Passagens.carregar(ctx.assets.root(), a.fromArea());
                    boolean pelaBeira = de.saidas().keySet().stream().anyMatch(spot -> {
                        var area = ctx.content.areaEntry(a.fromArea());
                        return area != null && area.exitList().stream()
                                .anyMatch(x -> x.spot().equals(spot) && a.toArea().equals(x.to()));
                    });
                    var chegou = ctx.content.areaEntry(a.toArea());
                    if (pelaBeira && chegou != null) {
                        ctx.chegadaT = Contexto.CHEGADA;
                        ctx.chegadaNome = chegou.place() != null ? chegou.place() : chegou.displayName();
                    } else ctx.audio.sfx("sfx.porta", 0.7f, 1f);
                    acoes.autosave();
                }
                case SimEvent.PlaceDiscovered p -> {
                    var lugar = p.location() == null ? null : ctx.content.locations().get(p.location());
                    if (lugar != null) showNotice(ctx.texts.get("lugar.novo", lugar.displayName()));
                }
                case SimEvent.PropChanged p -> {
                    if ("arvore_nalia".equals(p.key()) && "viva".equals(p.state())) ctx.audio.sfx("sfx.fenomeno.arvore");
                }
                case SimEvent.ItemUsed u -> {
                    var item = ctx.content.items().get(u.itemId());
                    if (item != null && item.document()) {
                        ctx.audio.ui("sfx.ui.pagina");
                        ctx.ui.showDocument(item.displayName(), textoDoDocumento(ctx, item));
                    } else if (item != null && item.food() > 0) {
                        ctx.audio.sfx("sfx.comer");
                    } else {
                        ctx.audio.sfx("sfx.item");
                    }
                }
                case SimEvent.TimeSkipped t -> {
                    acoes.comecarEspera();
                    ctx.previous.clear(); // todo mundo mudou de lugar: nada de deslizar pela tela
                    acoes.capturePrevious(ctx.sim.view());
                    if (t.interrupted()) showNotice("Algo interrompeu " + (t.slept() ? "o sono." : "a espera."));
                    if (t.slept()) acoes.autosave();
                    if (reabrirOferta && ultimaOferta != null && !t.interrupted()) ofertarViagem(ultimaOferta); // R3-07: esperou a caravana
                    reabrirOferta = false;
                }
                case SimEvent.AmbientLine l -> {
                    boolean resposta = l.ambientId() == null; // ao jogador: conversa de fundo não passa por cima (D-240)
                    if (!resposta && ctx.sim.combat().inCombat()) break; // D-250: ninguém joga conversa fora no meio da pancadaria
                    if (!resposta && ctx.balloons.stream().anyMatch(b -> b.length > 3 && b[0].equals(l.npcId()))) break;
                    ctx.balloons.removeIf(b -> b[0].equals(l.npcId()));
                    float tempo = (2.2f + l.text().length() * 0.045f) * ctx.settings.velocidadeTexto;
                    ctx.balloons.add(resposta ? new Object[] {l.npcId(), l.text(), tempo, true} : new Object[] {l.npcId(), l.text(), tempo});
                }
                case SimEvent.PortaRespondeu p -> { // D-239: bateu; ou a voz sai pela porta, ou se conta o que se percebe
                    ctx.audio.sfx("sfx.porta", 0.45f, 0.7f);
                    if (p.npcId() == null && ctx.content.casas().get(p.casaId()).area() != null) showNotice(p.text());
                    else vozNaPorta(p.casaId(), p.text());
                }
                case SimEvent.PostoParaFora p -> {
                    ctx.balloons.clear();
                    vozNaPorta(p.casaId(), p.text());
                    showNotice(ctx.texts.get(p.semRancor() ? "casa.saiu" : "casa.expulso", nomeDoNpc(p.npcId())));
                }
                case SimEvent.FactLearned f -> {
                    showNotice(ctx.texts.get("caderno.atualizado"));
                    ctx.audio.ui("sfx.ui.anotado");
                }
                case SimEvent.JobFinished j -> {
                    var job = ctx.content.jobs().get(j.jobId());
                    String hours = String.format(Locale.ROOT, "%.1f", j.hours()).replace('.', ',');
                    showNotice(ctx.texts.get(j.interrupted() ? "trabalho.interrompido" : "trabalho.feito",
                            job != null ? job.displayName() : j.jobId(), hours, ctx.ui.coins(j.pay())));
                    if (j.pay() > 0) ctx.audio.sfx("sfx.moedas");
                    if (ctx.sim.view().afflictions("player").containsKey(etrava.sim.combat.Combat.WOUND))
                        showNotice(ctx.texts.get("trabalho.mao")); // D-253: diz por que veio menos
                    if (j.heard() != null) {
                        var giver = ctx.content.npcs().get(j.giver());
                        ctx.balloons.add(new Object[] {"jogador", ctx.texts.get("trabalho.ouviu",
                                giver != null ? giver.displayName() : j.giver(), j.heard()), 7f});
                    }
                    ctx.previous.clear();
                    acoes.capturePrevious(ctx.sim.view());
                }
                case SimEvent.DiceRolled d -> ctx.audio.sfx("sfx.dados");
                case SimEvent.DiceShown d -> ctx.audio.sfx("sfx.copo");
                case SimEvent.GameSettled g -> {
                    if (g.money() != 0) ctx.audio.sfx("sfx.moedas", 0.8f, 1f);
                }
                case SimEvent.ShiftMissed s -> showNotice(ctx.texts.get("turno.faltou", ctx.ui.coins(s.multa())));
                case SimEvent.DebtPaid d -> showNotice(ctx.texts.get("turno.descontou", ctx.ui.coins(d.valor())));
                case SimEvent.QuotaMissed q -> showNotice(ctx.texts.get("turno.cota", ctx.ui.coins(q.multa())));
                case SimEvent.JobRefused r -> showNotice(ctx.texts.get("trabalho.recusado"));
                case SimEvent.DeedSeen d -> showNotice(ctx.texts.get("ato.visto"));
                case SimEvent.Hit h -> {
                    String who = h.target();
                    boolean aparou = mudou(events, who, "aparou"), abriu = mudou(events, who, "guarda_quebrada");
                    String numero = String.valueOf(Math.max(1, Math.round(h.damage())));
                    floaters.add(new Object[] {who, h.damage() <= 0 ? ctx.texts.get("combate.errou")
                            : aparou ? ctx.texts.get("combate.aparou") : abriu ? numero + ", " + ctx.texts.get("combate.abriu") : numero,
                            1.1f, Combat.PLAYER.equals(who) ? 0 : 1, h.damage() > 0 && !aparou && (h.heavy() || abriu || mudou(events, who, "brecha"))});
                    if (h.damage() > 0) {
                        flashes.put(who, 0.25f);
                        if (h.heavy() && !Combat.PLAYER.equals(who)) deslizar(who);
                        else sacudir(who, h.attacker());
                        pararNoImpacto(h.heavy() ? 0.11f : Combat.PLAYER.equals(who) ? 0.08f : 0.05f, h.heavy());
                    }
                    strikes.put(h.attacker(), STRIKE_TIME);
                    pesados.put(h.attacker(), h.heavy());
                    if (Combat.PLAYER.equals(h.attacker())) maoDoGolpe = Briga.maoDoGolpe(events, ctx.sim.combat().naMao());
                    apanharam.put(who, Briga.GOLPE_RECENTE);
                    if (h.damage() > 0 && ctx.scene != null) {
                        double[] pos = acoes.posicao(who);
                        if (pos != null) {
                            String tipo = tipoInimigo(who);
                            ctx.scene.particulas.impacto(pos[0], pos[1], !"vulto".equals(tipo), "vulto".equals(tipo), h.heavy());
                        }
                    }
                    if (h.damage() <= 0) ctx.audio.sfx("sfx.combate.golpe");
                    else if (aparou) ctx.audio.sfx("sfx.combate.impacto.pancada", 0.6f, 1.5f); // seco: não entrou
                    else { // D-249: o som é da arma; por cima, o corpo do vulto ou a voz do jogador
                        ctx.audio.sfx(Combat.PLAYER.equals(h.attacker())
                                ? animacoesCfg.somDaArma(maoDoGolpe)
                                : animacoesCfg.somDoInimigo(tipoInimigo(h.attacker())), h.heavy() ? 1f : 0.8f, h.heavy() ? 0.8f : 1f);
                        if (Combat.PLAYER.equals(who)) ctx.audio.sfx("sfx.combate.dano", 0.7f, 1f);
                        else if ("vulto".equals(tipoInimigo(who))) ctx.audio.sfx("sfx.combate.impacto.terra", 0.7f, 1f);
                    }
                }
                case SimEvent.EnemiesAppeared a -> {
                    if (!comecaBriga) showNotice(ctx.texts.get("combate.apareceram"));   // a briga tem o aviso dela
                    if (a.encounterId().startsWith("lobos")) ctx.audio.sfx("sfx.combate.uivo");
                    if (a.encounterId().startsWith("vulto")) ctx.audio.sfx("sfx.fenomeno.eco");
                }
                case SimEvent.BrawlStarted b -> {
                    ctx.balloons.removeIf(x -> ctx.sim.stateWorld().npcs.containsKey((String) x[0])); // a sala se cala
                    showNotice(ctx.texts.get(
                        ctx.sim.view().equipment().get("mainHand") != null ? "briga.comecou" : "briga.comecou_sem_arma"));
                }
                case SimEvent.BrawlFled f -> showNotice(ctx.texts.get("briga.fugiu"));
                case SimEvent.HandChanged h -> {
                    var item = h.itemId() == null ? null : ctx.content.items().get(h.itemId());
                    String nome = item != null ? item.displayName() : String.valueOf(h.itemId());
                    if ("agarrou".equals(h.what())) {
                        showNotice(ctx.texts.get("briga.agarrou", nome));
                        ctx.audio.sfx("sfx.item", 0.8f, 1f);
                    } else if ("quebrou".equals(h.what())) {
                        showNotice(ctx.texts.get("briga.quebrou", nome));
                        ctx.audio.sfx("sfx.combate.impacto.pancada", 1f, 1.35f);
                    }
                }
                case SimEvent.EnemyChanged c -> {
                    if ("caiu".equals(c.what())) {   // D-250: a queda se vê uma vez; quem desenha é o Atores
                        quedas.put(c.enemyId(), 0f);
                        double[] onde = acoes.posicao(c.enemyId());
                        if (onde != null && ctx.scene != null) ctx.scene.particulas.queda(onde[0], onde[1]);
                    }
                    if ("empurrado".equals(c.what())) {
                        deslizar(c.enemyId());
                        ctx.audio.sfx("sfx.combate.impacto.punho", 1f, 0.8f);
                    }
                    if ("hesitou".equals(c.what()))   // D-252: viu o companheiro cair e parou um instante
                        floaters.add(new Object[] {c.enemyId(), ctx.texts.get("combate.hesitou"), 1.1f, 1, false});
                    if ("guarda_quebrada".equals(c.what())) {
                        ctx.audio.sfx("sfx.combate.impacto.pancada", 1f, 0.7f);
                        if (mudou(events, c.enemyId(), "empurrado")) // sem golpe, o aviso vai sozinho
                            floaters.add(new Object[] {c.enemyId(), ctx.texts.get("combate.abriu"), 1.1f, 1, true});
                    }
                    if ("morreu".equals(c.what()) || "executado".equals(c.what())) deixarCorpo(c.enemyId());
                    if (c.line() != null) {
                        ctx.balloons.removeIf(b -> b[0].equals(c.enemyId()));
                        ctx.balloons.add(new Object[] {c.enemyId(), c.line(), 2.2f + c.line().length() * 0.045f});
                    }
                    if ("desistiu".equals(c.what()) || "fugiu".equals(c.what())) showNotice(ctx.texts.get("combate." + c.what()));
                    if ("rendeu".equals(c.what())) showNotice(ctx.texts.get("combate.rendeu"));
                }
                case SimEvent.Looted l -> {
                    showNotice(ctx.texts.get("combate.pegou", acoes.itemNames(l.items()), ctx.ui.coins(l.money())));
                    ctx.audio.sfx("sfx.moedas");
                }
                case SimEvent.Refused r -> showNotice(ctx.texts.get(r.reason()));
                case SimEvent.CostLanded c -> { // S3: diz que o peso foi embora, nunca para quem
                    if (!etrava.sim.story.Afflictions.PLAYER.equals(c.owner())) showNotice(ctx.texts.get("pratica.passou"));
                }
                case SimEvent.AfflictionChanged a -> {
                    if (etrava.sim.story.Afflictions.PLAYER.equals(a.owner()))
                        showNotice(ctx.texts.get(a.tag() == null ? "aflicao.voce.passou" : "aflicao.voce." + a.tag()));
                }
                case SimEvent.PlayerSurrendered s -> {
                    if (!briga) showNotice(ctx.texts.get("combate.rendicao", ctx.ui.coins(s.moneyLost())));
                    else showNotice(s.moneyLost() > 0 ? ctx.texts.get("briga.pediu_custou", ctx.ui.coins(s.moneyLost())) : ctx.texts.get("briga.pediu"));
                }
                case SimEvent.PlayerDefeated d -> {
                    acoes.pararAtaque();
                    levantarPendente = true;
                    ctx.audio.sfx("sfx.derrota");
                    ctx.previous.clear();
                    acoes.capturePrevious(ctx.sim.view());
                    List<String> lines = new ArrayList<>();
                    long hours = Math.round((d.toTick() - d.fromTick()) / (double) ctx.sim.view().clock().ticksPerHour());
                    lines.add(briga ? ctx.texts.get("briga.acorda") : ctx.texts.get("derrota.acorda", hours));
                    if (d.moneyLost() > 0) lines.add(ctx.texts.get("derrota.dinheiro", ctx.ui.coins(d.moneyLost())));
                    if (!d.itemsLost().isEmpty()) lines.add(ctx.texts.get("derrota.itens", acoes.itemNames(d.itemsLost())));
                    if (d.finder() != null) {
                        var finder = ctx.content.npcs().get(d.finder());
                        lines.add(ctx.texts.get("derrota.achou", finder != null ? finder.displayName() : d.finder()));
                    }
                    ctx.ui.showWake(ctx.texts.get(briga ? "briga.perdeu" : "derrota.titulo"), lines);
                    briga = false;
                }
                case SimEvent.PlayerDied d -> {
                    acoes.pararAtaque();
                    Map<String, String> saves = new java.util.LinkedHashMap<>();
                    for (String name : List.of("rapido", "auto_1", "auto_2", "auto_3")) {
                        SaveGame.Meta meta = SaveGame.readMeta(acoes.savePath(name));
                        if (meta != null) saves.put(name, ctx.texts.get("morte.save." + (name.startsWith("auto") ? "auto" : name),
                                meta.day(), meta.time()));
                    }
                    List<String> lines = new ArrayList<>();
                    lines.add(ctx.texts.get("morte.texto"));
                    lines.addAll(d.summary());
                    ctx.ui.showDeath(lines, saves);
                }
                case SimEvent.TravelOffered o -> {
                    ultimaOferta = o;
                    ofertarViagem(o);
                }
                case SimEvent.TravelProgress p -> viagem().andar(p, ctx.sim.view().clock());
                case SimEvent.TravelEnded f -> viagem().terminar(f.interrupted());
                case SimEvent.CaravanDeparted c -> {
                    if (c.de() != null && c.de().equals(lugarDoJogador())) avisoDeCaravana("caravana.saiu", c.id());
                }
                case SimEvent.CaravanRobbed r -> {
                    // o assalto em si ninguém vê: só vira aviso se a caravana chegar roubada onde o jogador está
                    if ("roubada".equals(r.resultado())) roubadas.add(r.id());
                }
                case SimEvent.CaravanArrived c -> {
                    if (c.em() != null && c.em().equals(lugarDoJogador()))
                        avisoDeCaravana(roubadas.contains(c.id()) ? "caravana.chegou_roubada" : "caravana.chegou", c.id());
                }
                case SimEvent.PartyChanged g -> showNotice(ctx.texts.get(g.entrou() ? "grupo.entrou" : "grupo.saiu", nomeDoNpc(g.npc())));
                case SimEvent.AllyDown g -> showNotice(ctx.texts.get("grupo.caiu", nomeDoNpc(g.npc())));
                case SimEvent.AllyDied g -> showNotice(ctx.texts.get("grupo.morreu", nomeDoNpc(g.npc())));
                case SimEvent.ChapterEnded c -> {
                    if (c.balanco()) ctx.ui.showBalanco(c.epilogue());   // R6-02
                    else ctx.ui.showEpilogue(c.epilogue(), ctx.sim.stateWorld().origin);
                    acoes.autosave();
                }
                case SimEvent.DemoEnded d -> { // etapa 7 da demo
                    ctx.ui.showFimDaDemo(d.epilogue(), ctx.sim.stateWorld().origin);
                    acoes.autosave();
                }
                default -> { /* nada a fazer na apresentação */ }
            }
        }
    }

    /** D-251: neste tick, algo aconteceu com ele no golpe (aparou, guarda_quebrada, brecha, empurrado). */
    private static boolean mudou(List<SimEvent> events, String id, String what) {
        for (SimEvent e : events) if (e instanceof SimEvent.EnemyChanged c && c.enemyId().equals(id) && c.what().equals(what)) return true;
        return false;
    }

    /** D-249: a posição já mudou na simulação; na tela, o corpo desliza de onde estava até lá. */
    private void deslizar(String id) {
        double[] antes = ctx.previous.get(id);
        if (antes == null) return;
        etrava.sim.api.ActorView a = Combat.PLAYER.equals(id) ? ctx.sim.view().player() : null;
        for (var e : ctx.sim.view().enemies()) if (e.id().equals(id)) a = e;
        if (a == null) return;
        double[] r = recuos.get(id);
        double k = r == null ? 0 : Math.pow(Math.max(0, r[2]) / RECUO_TEMPO, 2); // um golpe em cima do outro: segue de onde está
        recuos.put(id, new double[] {antes[0] - a.x() + (r == null ? 0 : r[0] * k), antes[1] - a.y() + (r == null ? 0 : r[1] * k), RECUO_TEMPO});
        antes[0] = a.x();
        antes[1] = a.y();
    }

    /** D-249: o golpe comum não tira ninguém do lugar: o corpo cede uns pixels para longe de quem bateu e volta. */
    private void sacudir(String id, String deQuem) {
        double[] a = acoes.posicao(id), b = acoes.posicao(deQuem);
        if (a == null || b == null) return;
        String tipo = tipoInimigo(id);
        double forca = 0.16 * (tipo == null ? 1 : ctx.content.enemies().get(tipo).recoilOr());
        double dx = a[0] - b[0], dy = a[1] - b[1], d = Math.max(1e-6, Math.hypot(dx, dy));
        recuos.put(id, new double[] {dx / d * forca, dy / d * forca, RECUO_TEMPO});
    }

    /** D-249: o mundo para um instante no impacto. Num bando, os golpes comuns não param a tela sem descanso. */
    private void pararNoImpacto(float segundos, boolean pesado) {
        if (ctx.timeScale > 1f || !pesado && respiroImpacto > 0) return;
        pausaImpacto = Math.max(pausaImpacto, segundos);
        respiroImpacto = 0.3f;
    }

    /** A voz de quem arma o golpe, que também avisa: o lobo rosna, o vulto geme, a gente toma impulso (D-139, D-249). */
    void vozDoGolpe(String tipo) {
        switch (tipo) {
            case "lobo", "cao_guarda" -> ctx.audio.sfx("sfx.combate.lobo", 0.6f, 1f);
            case "vulto" -> ctx.audio.sfx("sfx.combate.vulto", 0.6f, 1f);
            default -> ctx.audio.sfx("sfx.combate.esquiva", 0.45f, 0.85f);
        }
    }

    /** O tipo do inimigo pelo id (lobo, saqueador, vulto), ou null se não for inimigo. */
    private String tipoInimigo(String id) {
        if (ctx.sim == null) return null;
        for (var e : ctx.sim.view().enemies()) if (e.id().equals(id) && e instanceof EnemyState s) return s.type;
        return null;
    }

    /** O inimigo abatido fica no chão (V3): cai, morre ou se desfaz, conforme a folha dele. */
    private void deixarCorpo(String id) {
        boolean jaCaido = quedas.remove(id) != null;   // D-250: executado no chão: não cai de novo
        ActorDraw u = ultimoInimigo.remove(id);
        if (u == null || u.sprite == null) return;
        var sheet = ctx.assets.sheet(u.sprite);
        ActorDraw d = new ActorDraw();
        d.id = id + "#corpo";
        d.sprite = u.sprite;
        d.x = u.x;
        d.y = u.y;
        d.facing = u.facing;
        float dura = CORPO_DURA;
        if (jaCaido && sheet != null && sheet.has("cair")) {
            d.unica = "cair";                     // a mesma pose em que estava
            d.fim = "caido";
        } else if (sheet != null && sheet.has("morrer")) {
            d.unica = "morrer";
            d.fim = "morto";
        } else if (sheet != null && sheet.has("cair")) {
            d.unica = "cair";
            d.fim = "caido";
        } else if (sheet != null && sheet.has("desfazer")) {
            d.unica = "desfazer";                 // o vulto não deixa corpo: some ao se desfazer
            dura = QUEDA * 1.05f;
        } else return;
        corpos.add(new Object[] {d, jaCaido ? QUEDA : 0f, dura});
        if (!jaCaido && ctx.scene != null) ctx.scene.particulas.queda(d.x, d.y);
    }

    /** D-239: um balão preso à porta da casa (id {@code porta:<casa>}, ver EtravaGame.drawOf). */
    private void vozNaPorta(String casaId, String texto) {
        String id = "porta:" + casaId;
        ctx.balloons.removeIf(b -> b[0].equals(id));
        ctx.balloons.add(new Object[] {id, texto, (2.4f + texto.length() * 0.05f) * ctx.settings.velocidadeTexto});
    }

    /** R4-07: o nome do NPC para os avisos do grupo. */
    private String nomeDoNpc(String id) {
        var def = ctx.content.npcs().get(id);
        return def == null ? id : def.name();
    }

    /** R3-07: o lugar (locations.yaml) onde o jogador está agora, ou null. */
    private String lugarDoJogador() {
        var entrada = ctx.content.areaEntry(ctx.sim.view().areaId());
        return entrada == null ? null : entrada.location();
    }

    /** R3-07: aviso curto de caravana, com o nome dela em minúscula no meio da frase ("A caravana do sal chegou."). */
    private void avisoDeCaravana(String chave, String id) {
        var def = ctx.content.caravans().get(id);
        String nome = def == null ? id : def.displayName();
        showNotice(ctx.texts.get(chave, nome));
    }

    public void showNotice(String message) {
        ctx.hud.aviso(message);
        LOG.info(message);
    }

    /** O texto de um documento: o guardado no mundo (cartas montadas, D-168), senão o do item, senão a descrição. */
    static String textoDoDocumento(Contexto ctx, etrava.sim.content.ItemDef item) {
        java.util.List<String> doMundo = ctx.sim.view().documentText(item.id());
        if (doMundo != null) return String.join("\n\n", doMundo);
        return item.text() != null ? item.text() : item.description();
    }
}
