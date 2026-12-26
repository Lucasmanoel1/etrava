package etrava.client.app;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.GL20;
import etrava.client.LaunchOptions;
import etrava.client.camera.IsoCameraRig;
import etrava.client.ui.MenuUi;
import etrava.sim.api.Command;
import etrava.sim.api.DialogueView;
import etrava.sim.api.WorldView;
import etrava.sim.combat.Combat;
import etrava.sim.world.EnemyState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Medição e teste de resistência: {@code --bench}, {@code --bot} e {@code --paineis}. */
public final class Automatico {
    private static final Logger LOG = LoggerFactory.getLogger(etrava.client.EtravaGame.class);

    private final Contexto ctx;
    private final AcoesDoJogo acoes;
    private final LaunchOptions options;
    private Bench bench;
    private Bot bot;
    /** Visita em andamento ({@code visitar} do console); enquanto dura, o jogador automático fica quieto. */
    static ComandosDeConsole.Rotina visitaAtiva;

    public Automatico(Contexto ctx, AcoesDoJogo acoes) {
        this.ctx = ctx;
        this.acoes = acoes;
        this.options = ctx.options;
        if (options.bench() > 0) bench = new Bench();
    }

    /** Liga o jogador automático ({@code --bot}), depois que o resto do jogo está montado. */
    public void iniciarBot() {
        if (options.bot() > 0) bot = new Bot();
    }

    /** Começo de cada quadro: o jogador automático age. */
    public void update(float dt) {
        if (visitaAtiva != null) {
            if (visitaAtiva.atualizar(dt)) visitaAtiva = visitaAtiva.seguinte();
            return;
        }
        if (bot != null) bot.update(dt);
    }

    /** Está medindo desempenho ({@code --bench})? */
    public boolean medindo() {
        return bench != null;
    }

    /** Fim de cada quadro: a medição do {@code --bench}. */
    public void frame() {
        if (bench != null) bench.frame();
    }

    // ---------------------------------------------------------------- medição e teste de resistência

    /**
     * Medição de desempenho (AT-17, {@code --bench=SEGUNDOS}): sem V-Sync nem limite, descarta os
     * três primeiros segundos, mede os seguintes e grava no log a média, o 1% pior e a memória.
     */
    private final class Bench {
        private static final float WARMUP = 3f;
        private final float[] times = new float[1 << 20];
        private int count, calls0;
        private float elapsed;

        void frame() {
            float raw = Gdx.graphics.getDeltaTime();
            elapsed += raw;
            if (elapsed < WARMUP) return;
            if (count == 0) calls0 = ctx.scene.totalRenderCalls();
            if (count < times.length) times[count++] = raw;
            if (elapsed < WARMUP + options.bench()) return;
            float[] sorted = java.util.Arrays.copyOf(times, count);
            java.util.Arrays.sort(sorted);
            double sum = 0;
            for (float t : sorted) sum += t;
            int worst = Math.max(1, count / 100);
            double low = 0;
            for (int i = count - worst; i < count; i++) low += sorted[i];
            Runtime rt = Runtime.getRuntime();
            String result = String.format(Locale.ROOT,
                    "BENCH área=%s %s NPCs=%d inimigos=%d %dx%d luz=%s pós=%s | média %.0f FPS | 1%% pior %.0f FPS | "
                            + "pior quadro %.1f ms | %d chamadas/quadro | heap %d MB | %s",
                    ctx.sim.view().areaId(), ctx.sim.view().clock().format(), ctx.sim.view().actors().size(),
                    ctx.sim.view().enemies().size(), Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight(),
                    ctx.scene.lightingEnabled, ctx.scene.postEnabled, count / sum, worst / low, sorted[count - 1] * 1000,
                    (ctx.scene.totalRenderCalls() - calls0) / Math.max(1, count),
                    (rt.totalMemory() - rt.freeMemory()) >> 20, Gdx.gl.glGetString(GL20.GL_RENDERER));
            if (Gdx.graphics.getBackBufferWidth() == 0) result += " | INVÁLIDO: janela minimizada";
            LOG.info(result);
            System.out.println(result);
            Gdx.app.exit();
        }
    }

    /**
     * Jogador automático ({@code --bot=SEGUNDOS}): a cada instante faz alguma coisa ao acaso — anda,
     * conversa e escolhe falas, abre telas, compra, trabalha, dorme, luta, troca de área, salva e
     * carrega. Não testa se o jogo é bom; testa se ele aguenta horas de uso sem cair nem travar.
     */
    private final class Bot {
        private final java.util.Random rnd = new java.util.Random(options.seed() != null ? options.seed() : 7);
        private final MenuUi.Actions actions = acoes.menuActions();
        private float wait = 1f, elapsed;
        private int count;
        /** VT-01: quantas vezes a roda foi conferida depois de fechar um painel, e quantas não deu zoom. */
        private int zoomChecks, zoomFails;
        private boolean closedSomething;
        /** R8-04: a viagem em curso (lugar de destino) e quantos comandos dela ainda faltam julgar. */
        private String viagemDestino;
        private long viagemTick;
        private int viagemEspera;
        private int viagensTerminadas, viagensRecusadas;
        private final java.util.Set<String> areasVistas = new java.util.TreeSet<>(), lugaresVistos = new java.util.TreeSet<>();

        void update(float dt) {
            elapsed += dt;
            if (elapsed >= options.bot()) {
                Runtime rt = Runtime.getRuntime();
                String result = String.format(Locale.ROOT, "BOT terminou: %d ações em %.0f s, %s, heap %d MB; %d viagens terminadas (%d recusadas), %d áreas, %d lugares (%s)",
                        count, elapsed, ctx.sim != null ? etrava.client.EtravaGame.crashContext() : "no menu",
                        (rt.totalMemory() - rt.freeMemory()) >> 20, viagensTerminadas, viagensRecusadas, areasVistas.size(),
                        lugaresVistos.size(), String.join(",", lugaresVistos))
                        + (options.panels() ? String.format(Locale.ROOT, "; VT-01 zoom: %d verificações, %d falhas", zoomChecks,
                                zoomFails) : "");
                LOG.info(result);
                System.out.println(result);
                Gdx.app.exit();
                return;
            }
            wait -= dt;
            if (wait > 0) return;
            wait = options.panels() ? 0.06f : 0.25f + rnd.nextFloat() * 1.4f;
            count++;
            if (count % 400 == 0) {
                System.gc(); // o heap medido é o que sobra depois da coleta: o que sobe sem parar é vazamento
                Runtime rt = Runtime.getRuntime();
                LOG.info("Bot: {} ações, {} s, {}, heap {} MB, área {}", count, Math.round(elapsed),
                        etrava.client.EtravaGame.crashContext(), (rt.totalMemory() - rt.freeMemory()) >> 20,
                        ctx.sim != null ? ctx.sim.view().areaId() : "-");
            }
            act();
        }

        /** R8-04: anota a área e o lugar em que o robô está e julga a viagem que ele mandou, se houve. */
        private void acompanhar() {
            var w = ctx.sim.stateWorld();
            areasVistas.add(w.areaId);
            String aqui = w.lugares.doJogador();
            if (aqui != null) lugaresVistos.add(aqui);
            if (viagemDestino == null || w.journey != null) return; // parada no caminho: o robô decide se segue
            boolean andou = ctx.sim.view().clock().tick() > viagemTick;
            if (!andou && ++viagemEspera < 4) return; // o comando ainda não foi processado
            if (viagemDestino.equals(aqui)) viagensTerminadas++;
            else {
                viagensRecusadas++;
                LOG.info("Bot: a viagem a {} não aconteceu (estava em {}, hora andou: {})", viagemDestino, aqui, andou);
            }
            viagemDestino = null;
        }

        /**
         * R8-04: ação rara. De um lugar de onde se viaja (ou com a viagem parada no caminho), manda
         * {@code Command.Travel} a pé para um lugar conhecido ao acaso, como o jogador faz pelo mapa.
         */
        private boolean viajar() {
            var w = ctx.sim.stateWorld();
            if (w.journey != null) { // a viagem parou no caminho: segue, às vezes
                if (viagemDestino == null || rnd.nextInt(3) > 0) return false;
                ctx.sim.submit(new Command.Travel(viagemDestino, etrava.sim.travel.Viagem.A_PE));
                return true;
            }
            var entrada = ctx.content.areaEntry(w.areaId);
            if (viagemDestino != null || entrada == null || entrada.exitList().stream().noneMatch(e -> e.travel())) return false;
            String aqui = w.lugares.doJogador();
            List<String> outros = new ArrayList<>();
            for (String l : ctx.sim.view().knownLocations()) if (!l.equals(aqui)) outros.add(l);
            if (outros.isEmpty()) return false;
            viagemDestino = outros.get(rnd.nextInt(outros.size()));
            viagemTick = ctx.sim.view().clock().tick();
            viagemEspera = 0;
            ctx.sim.submit(new Command.Travel(viagemDestino, etrava.sim.travel.Viagem.A_PE));
            return true;
        }

        /**
         * Modo painéis (VT-01): abre um painel, rola com ele aberto, fecha com Esc — tudo pelo
         * processador de entrada de verdade, o mesmo do teclado e do mouse — e, com a tela
         * livre, confere que a roda muda o zoom.
         */
        private void panels() {
            WorldView v = ctx.sim.view();
            InputProcessor input = Gdx.input.getInputProcessor();
            boolean open = ctx.menu.isOpen() || (ctx.console != null && ctx.console.isOpen()) || ctx.ui.epilogueOpen() || v.dialogue() != null
                    || v.trade() != null || ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen();
            if (open) {
                if (rnd.nextInt(3) > 0) input.scrolled(0, rnd.nextBoolean() ? 1 : -1); // rola com o painel aberto
                else {
                    input.keyDown(Input.Keys.ESCAPE);
                    input.keyUp(Input.Keys.ESCAPE);
                    closedSomething = true;
                }
                return;
            }
            if (closedSomething) {
                closedSomething = false;
                int before = ctx.camera.pixelScale();
                float dir = before >= IsoCameraRig.MAX_PIXEL_SCALE ? 1 : before <= IsoCameraRig.MIN_PIXEL_SCALE ? -1
                        : rnd.nextBoolean() ? 1 : -1;
                input.scrolled(0, dir);
                zoomChecks++;
                if (ctx.camera.pixelScale() == before) {
                    zoomFails++;
                    LOG.warn("VT-01: a roda não mudou o zoom (escala {}, {})", before, etrava.client.EtravaGame.crashContext());
                }
                return;
            }
            switch (rnd.nextInt(ctx.console != null ? 10 : 9)) {
                case 0 -> ctx.ui.toggleNotebook();
                case 1 -> ctx.ui.toggleInventory();
                case 2 -> ctx.ui.toggleCharacter();
                case 3 -> ctx.ui.toggleMap();
                case 4 -> acoes.openPause();
                case 5 -> {
                    if (!v.actors().isEmpty()) ctx.sim.submit(new Command.Talk(v.actors().get(rnd.nextInt(v.actors().size())).id()));
                }
                case 6 -> {
                    List<String> near = new ArrayList<>();
                    for (var c : ctx.content.containers().values()) if (ctx.sim.economy().containerPoint(c) != null) near.add(c.id());
                    if (!near.isEmpty()) ctx.sim.submit(new Command.OpenContainer(near.get(rnd.nextInt(near.size()))));
                    else ctx.sim.submit(new Command.MoveTo(v.playerX() + rnd.nextInt(21) - 10, v.playerY() + rnd.nextInt(21) - 10));
                }
                case 8 -> examinar(rnd);
                case 7 -> ctx.sim.submit(new Command.MoveTo(v.playerX() + rnd.nextInt(21) - 10, v.playerY() + rnd.nextInt(21) - 10));
                default -> ctx.console.toggle();
            }
        }

        private void act() {
            if (ctx.sim == null || (ctx.menu.isOpen() && !ctx.menu.inGame())) {
                actions.newGame("Bot", rnd.nextBoolean());
                return;
            }
            if (options.panels() && !ctx.ui.deathOpen()) {
                panels();
                return;
            }
            acompanhar();
            WorldView v = ctx.sim.view();
            if (ctx.menu.isOpen()) {
                if (rnd.nextInt(4) == 0 && actions.canSave()) actions.save("jogo_3");
                else ctx.menu.escape();
                return;
            }
            if (ctx.ui.deathOpen()) { // morreu: volta ao último save; sem save, começa outra vida
                String latest = null;
                long best = -1;
                for (String n : MenuUi.slotNames(false)) {
                    java.io.File f = acoes.savePath(n).toFile();
                    if (f.exists() && f.lastModified() > best) {
                        best = f.lastModified();
                        latest = n;
                    }
                }
                if (latest != null) acoes.loadGame(latest);
                if (ctx.sim.view().dead()) actions.newGame("Bot", false);
                ctx.ui.closeDeath();
                return;
            }
            if (ctx.ui.epilogueOpen()) {
                ctx.ui.closeEpilogue();
                return;
            }
            if (v.dialogue() != null) {
                DialogueView d = v.dialogue();
                if (rnd.nextInt(12) == 0) ctx.sim.submit(new Command.LeaveDialogue());
                else acoes.chooseDialogue(d.choices().isEmpty() ? 0 : rnd.nextInt(d.choices().size() + ctx.ui.askFacts().size()));
                return;
            }
            if (v.trade() != null) {
                var t = ctx.sim.tradeView();
                int r = rnd.nextInt(10);
                if (t == null || r < 3) ctx.sim.submit(new Command.CloseTrade());
                else if (r < 7 && !t.offers().isEmpty()) {
                    String item = t.offers().get(rnd.nextInt(t.offers().size())).item();
                    ctx.sim.submit(t.container() ? new Command.TakeItem(item) : new Command.Buy(item));
                } else if (!t.container() && !t.wants().isEmpty()) {
                    ctx.sim.submit(new Command.Sell(t.wants().get(rnd.nextInt(t.wants().size())).item()));
                }
                return;
            }
            if (ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen()) {
                int r = rnd.nextInt(10);
                if (ctx.ui.notebookOpen() && r < 5) ctx.ui.notebookTab(rnd.nextBoolean() ? 1 : -1);
                else if (ctx.ui.inventoryOpen() && r < 5 && !v.inventory().isEmpty()) {
                    List<String> items = new ArrayList<>(v.inventory().keySet());
                    String item = items.get(rnd.nextInt(items.size()));
                    ctx.sim.submit(rnd.nextBoolean() ? new Command.UseItem(item) : new Command.Equip(item));
                } else {
                    ctx.ui.closeWindows();
                    ctx.ui.closeNotebook();
                }
                return;
            }
            acoes.despausar();
            if (rnd.nextInt(60) == 0 && viajar()) return; // ET-13: o robô também viaja
            int r = rnd.nextInt(100);
            if (!v.enemies().isEmpty() && r < 45) { // há inimigos: metade do tempo, luta
                EnemyState e = v.enemies().get(rnd.nextInt(v.enemies().size()));
                if (EnemyState.DOWN.equals(e.state)) { // D-250: revista às vezes; nunca executa
                    if (!e.revistado && rnd.nextInt(3) == 0) ctx.sim.submit(new Command.Resolve(e.id, Combat.ROB));
                    return;
                }
                var objeto = Briga.maisPerto(v);
                if (objeto != null && rnd.nextInt(5) == 0) { // agarra o que está perto; longe, vai até lá
                    ctx.sim.submit(Briga.distancia(v, objeto) <= Briga.ALCANCE ? new Command.Grab(objeto.id())
                            : new Command.MoveTo(objeto.x(), objeto.y()));
                    return;
                }
                switch (rnd.nextInt(6)) {
                    case 0 -> ctx.sim.submit(new Command.Ability(Combat.HEAVY));
                    case 1 -> ctx.sim.submit(new Command.Ability(Combat.PUSH));
                    case 2 -> ctx.sim.submit(new Command.Dodge(rnd.nextInt(3) - 1, rnd.nextInt(3) - 1));
                    case 3 -> ctx.sim.submit(new Command.Surrender());
                    case 4 -> ctx.sim.submit(new Command.ReleaseAttack());
                    default -> ctx.sim.submit(new Command.Attack(e.id, true));
                }
            } else if (r < 32) {
                ctx.sim.submit(new Command.MoveTo(v.playerX() + rnd.nextInt(31) - 15, v.playerY() + rnd.nextInt(31) - 15));
            } else if (r < 47 && !v.actors().isEmpty()) {
                String npc = v.actors().get(rnd.nextInt(v.actors().size())).id();
                ctx.sim.submit(rnd.nextInt(40) == 0 ? new Command.Strike(npc) : new Command.Talk(npc));
            } else if (r < 57 && !ctx.sim.openExits().isEmpty()) {
                var exit = ctx.sim.openExits().get(rnd.nextInt(ctx.sim.openExits().size()));
                var spot = ctx.sim.area().spots().get(exit.spot());
                ctx.sim.submit(new Command.MoveTo(spot.x(), spot.y()));
            } else if (r < 62) {
                if (rnd.nextBoolean()) examinar(rnd);
                List<String> near = new ArrayList<>();
                for (var c : ctx.content.containers().values()) if (ctx.sim.economy().containerPoint(c) != null) near.add(c.id());
                if (!near.isEmpty()) ctx.sim.submit(new Command.OpenContainer(near.get(rnd.nextInt(near.size()))));
            } else if (r < 68) {
                switch (rnd.nextInt(4)) {
                    case 0 -> ctx.ui.toggleNotebook();
                    case 1 -> ctx.ui.toggleInventory();
                    case 2 -> ctx.ui.toggleCharacter();
                    default -> ctx.ui.toggleMap();
                }
            } else if (r < 72) {
                ctx.sim.submit(new Command.Wait(1 + rnd.nextInt(3)));
            } else if (r < 74) {
                ctx.sim.submit(new Command.Sleep());
            } else if (r < 79 && !ctx.content.jobs().isEmpty()) {
                List<String> jobs = new ArrayList<>(ctx.content.jobs().keySet());
                ctx.sim.submit(new Command.Work(jobs.get(rnd.nextInt(jobs.size()))));
            } else if (r < 83 && !ctx.content.merchants().isEmpty()) {
                List<String> shops = new ArrayList<>(ctx.content.merchants().keySet());
                ctx.sim.submit(new Command.OpenTrade(shops.get(rnd.nextInt(shops.size()))));
            } else if (r < 85) {
                acoes.captureThumb();
                acoes.saveGame("rapido");
                acoes.writeThumb("rapido");
            } else if (r < 86) {
                acoes.loadGame("rapido");
            } else if (r < 88) {
                acoes.openPause();
            } else if (r < 91) { // atalho de desenvolvimento: exercita a troca de área e o carregamento de cenário
                List<String> areas = new ArrayList<>(ctx.content.areas().keySet());
                ctx.sim.submit(new Command.EnterArea(areas.get(rnd.nextInt(areas.size())), null));
            } else if (r < 93) {
                ctx.camera.zoomBy(rnd.nextBoolean() ? 1 : -1);
            }
        }
    }

    private void examinar(java.util.Random rnd) {
        var ds = ctx.content.details(ctx.sim.view().areaId());
        if (!ds.isEmpty()) ctx.sim.submit(new Command.Examine(ds.get(rnd.nextInt(ds.size())).id()));
    }
}
