package etrava.client.app;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import etrava.client.render.IsoProjection;
import etrava.client.render.SceneRenderer.ActorDraw;
import etrava.sim.api.Command;
import etrava.sim.api.WorldView;
import etrava.sim.combat.Combat;
import etrava.sim.world.EnemyState;

/**
 * A entrada de jogo: teclas, mouse e roda (o processador que o multiplexador chama por último), e dona do que
 * está sob o cursor (NPC, contêiner, porta, inimigo), do ataque em curso e da ampulheta do cursor.
 */
public final class Entrada extends InputAdapter {
    private final Contexto ctx;
    private final AcoesDoJogo acoes;
    private final Atores atores;

    public double lastDirX, lastDirY;
    private long lastDragTick = -1;
    private final double[] worldPoint = new double[2];
    private final float[] px = new float[2];
    public String hoverNpc;
    /** Figurante de fluxo sob o cursor (F3-04), ou null; clique = fala genérica, nunca conversa. */
    public String hoverFigurante;
    private int falaDeFigurante;
    /** Contêiner sob o cursor (quando não há NPC), ou null. */
    public String hoverContainer;
    /** Coisa do mapa que se examina sob o cursor (D-227). */
    public etrava.sim.content.DetailDef hoverDetalhe;
    /** O clique em curso foi para examinar: arrastar não muda o rumo. */
    private boolean foiExaminar;
    /** F4-07: a caixa de aluguel sob o cursor (id do aluguel desta área), ou null; clique = pagar. */
    public String hoverCaixa;
    private double caixaX, caixaY;
    /** F4-08: a bancada sob o cursor (id do prop e posição), ou null. */
    public String hoverBancada;
    private double[] bancadaPos;
    /** F4-08: a bancada para onde se anda; abre a tela ao chegar perto. */
    private double[] bancadaPendente;
    private int semDestino;
    /** Alcance, em metros, para usar a bancada (o mesmo do core-sim). */
    private static final double ALCANCE_BANCADA = 2.3;
    /** Porta ou passagem sob o cursor (saída de área, D-064). */
    public etrava.sim.content.ContentDb.Exit hoverExit;
    /** Inimigo sob o cursor, ou null. */
    public String hoverEnemy;
    /** D-250: objeto de briga sob o cursor (id do improviso), ou null; e o que se vai agarrar ao chegar perto. */
    public String hoverObjeto;
    private String objetoPendente;
    private int objetoSemDestino;
    /** O botão está apertado sobre um inimigo: continua atacando até soltar (RF-220). */
    public boolean attacking;
    /** Segundos de ampulheta no cursor depois de salvar, carregar ou deixar o tempo passar. */
    public float esperaT;
    private final com.badlogic.gdx.math.Vector2 mouseTmp = new com.badlogic.gdx.math.Vector2();

    public Entrada(Contexto ctx, AcoesDoJogo acoes, Atores atores) {
        this.ctx = ctx;
        this.acoes = acoes;
        this.atores = atores;
        ctx.cutucar = this::cutucar;
    }

    /**
     * O cursor do mouse pelo que o clique faria (V7): atacar, falar, pegar, entrar; ampulheta logo depois de
     * salvar, carregar ou deixar o tempo passar; apontar sobre a interface e em todo o resto.
     */
    public void updateCursor(float dt) {
        var tipo = etrava.client.ui.Ui.Tipo.APONTAR;
        if (esperaT > 0) {
            esperaT -= dt;
            tipo = etrava.client.ui.Ui.Tipo.ESPERAR;
        } else if (!overInterface()) {
            if (caido(hoverEnemy) || hoverObjeto != null) tipo = etrava.client.ui.Ui.Tipo.PEGAR;
            else if (hoverEnemy != null) tipo = etrava.client.ui.Ui.Tipo.ATACAR;
            else if (hoverNpc != null) tipo = etrava.client.ui.Ui.Tipo.FALAR;
            else if (hoverContainer != null || hoverCaixa != null || hoverBancada != null || hoverDetalhe != null) tipo = etrava.client.ui.Ui.Tipo.PEGAR;
            else if (hoverExit != null) {
                var saida = passagem(hoverExit.spot());
                tipo = saida == null ? etrava.client.ui.Ui.Tipo.ENTRAR
                        : etrava.client.ui.Ui.Tipo.valueOf("CAMINHO_" + saida.canto().toUpperCase(java.util.Locale.ROOT));
            }
        }
        ctx.hud.ui().cursor(tipo);
    }

    /** A saída pela beira naquele ponto da área atual, ou null se é porta, escada ou buraco. */
    public etrava.client.render.Passagens.Saida passagem(String spot) {
        String area = ctx.sim.view().areaId();
        if (!area.equals(passagensDe)) {
            passagensDe = area;
            passagens = etrava.client.render.Passagens.carregar(ctx.assets.root(), area);
        }
        return passagens.saidas().get(spot);
    }

    private String passagensDe;
    private etrava.client.render.Passagens passagens;

    /** O mouse está sobre algum ator tocável da interface (painel, botão, console)? */
    public boolean overInterface() {
        int mx = Gdx.input.getX(), my = Gdx.input.getY();
        return hits(ctx.ui.stage(), mx, my) || ctx.menu.isOpen() && hits(ctx.menu.stage(), mx, my)
                || ctx.console != null && ctx.console.isOpen() && hits(ctx.console.stage(), mx, my);
    }

    private boolean hits(com.badlogic.gdx.scenes.scene2d.Stage stage, int mx, int my) {
        stage.screenToStageCoordinates(mouseTmp.set(mx, my));
        return stage.hit(mouseTmp.x, mouseTmp.y, true) != null;
    }

    /** Qual NPC está sob o cursor (RF-004). Compara em pixels de mundo com o retângulo do sprite. */
    public void updateHover(WorldView v) {
        hoverNpc = null;
        hoverFigurante = null;
        hoverBicho = null;
        hoverContainer = null;
        hoverDetalhe = null;
        hoverCaixa = null;
        hoverEnemy = null;
        hoverExit = null;
        hoverBancada = null;
        hoverObjeto = null;
        atores.briga.apontado = null;
        seguirBancada(v);
        seguirBicho(v);
        seguirObjeto(v);
        comentarAoPassar(v);
        if (v.dead() || ctx.ui.epilogueOpen()) return;
        if (conversaModal(v) || v.trade() != null || ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.bancadaOpen()
                || (ctx.console != null && ctx.console.isOpen())) return;
        ctx.camera.screenToWorldPx(Gdx.input.getX(), Gdx.input.getY(), px);
        double best = Double.MAX_VALUE, bestFig = -Double.MAX_VALUE;
        double light = ctx.sim.combat().lightRadius();
        for (ActorDraw d : atores.draws) {
            if (d == atores.draws.get(0)) continue; // o próprio jogador
            if (Briga.ehObjeto(d.id)) { // D-250: pequeno, mas com folga para o clique no meio da briga
                float ox = IsoProjection.sx(d.x, d.y), oy = IsoProjection.sy(d.x, d.y, 0);
                if (Math.abs(px[0] - ox) <= 26 && px[1] >= oy - 14 && px[1] <= oy + 40) hoverObjeto = d.id.substring(Briga.PREFIXO_OBJETO.length());
                continue;
            }
            if (Fauna.ehBicho(d.id)) { // D-215: bicho não conversa; os mansos aceitam carinho
                float bx = IsoProjection.sx(d.x, d.y), by = IsoProjection.sy(d.x, d.y, 0);
                if (Math.abs(px[0] - bx) <= 34 && px[1] >= by - 12 && px[1] <= by + 52 && atores.fauna.carinho(d.id) != null) hoverBicho = d.id;
                continue;
            }
            if (Atores.ehFigurante(d.id)) { // figurante: só fala genérica; o da frente
                float gx = IsoProjection.sx(d.x, d.y), gy = IsoProjection.sy(d.x, d.y, 0);
                if (px[0] >= gx - 24 && px[0] <= gx + 24 && px[1] >= gy - 8 && px[1] <= gy + 100
                        && (hoverFigurante == null || d.x + d.y > bestFig)) {
                    bestFig = d.x + d.y;
                    hoverFigurante = d.id;
                }
                continue;
            }
            boolean enemy = ctx.sim.combat().enemy(d.id) != null;
            // no escuro, só se mira em quem está no raio de luz (RF-008)
            if (enemy && Math.hypot(d.x - atores.draws.get(0).x, d.y - atores.draws.get(0).y) > light) continue;
            float fx = IsoProjection.sx(d.x, d.y), fy = IsoProjection.sy(d.x, d.y, 0);
            boolean noChao = enemy && caido(d.id); // D-250: deitado, é baixo e largo
            if (noChao ? Math.abs(px[0] - fx) > 50 || px[1] < fy - 24 || px[1] > fy + 44
                    : px[0] < fx - 40 || px[0] > fx + 40 || px[1] < fy - 8 || px[1] > fy + 116) continue;
            if (enemy) { // inimigo tem prioridade sobre NPC: no meio da luta, o clique é golpe
                boolean antesNoChao = caido(hoverEnemy); // e quem está de pé, sobre quem caiu
                if (hoverEnemy == null || antesNoChao && !noChao || antesNoChao == noChao && d.x + d.y > best) {
                    best = d.x + d.y;
                    hoverEnemy = d.id;
                }
            } else if ((hoverEnemy == null || caido(hoverEnemy)) && (hoverNpc == null || d.x + d.y > best)) { // se houver dois, o da frente
                best = d.x + d.y;
                hoverNpc = d.id;
            }
        }
        if (hoverNpc != null && caido(hoverEnemy)) hoverEnemy = null; // quem caiu não rouba o clique de gente
        if (hoverObjeto != null) { // o objeto só perde para quem ainda luta
            EnemyState e = hoverEnemy == null ? null : ctx.sim.combat().enemy(hoverEnemy);
            if (e != null && e.hostile()) hoverObjeto = null;
            else {
                hoverEnemy = hoverNpc = hoverFigurante = hoverBicho = null;
                atores.briga.apontado = hoverObjeto;
                return;
            }
        }
        if (hoverEnemy != null) hoverNpc = null;
        if (hoverNpc != null || hoverEnemy != null) hoverFigurante = null;
        if (hoverNpc != null || hoverEnemy != null || hoverFigurante != null) hoverBicho = null;
        if (hoverNpc != null || hoverEnemy != null) return;
        // portas: o ponto fica no chão, diante da porta; vale apontar para a porta desenhada, logo acima.
        // Ganham do bicho deitado na soleira e do detalhe pendurado ao lado (D-230)
        for (var exit : ctx.sim.openExits()) {
            var p = ctx.sim.area().spots().get(exit.spot());
            float fx = IsoProjection.sx(p.x(), p.y()), fy = IsoProjection.sy(p.x(), p.y(), 0);
            if (passagem(exit.spot()) == null && px[0] > fx - 34 && px[0] < fx + 34 && px[1] > fy - 14 && px[1] < fy + 120)
                hoverExit = exit;
        }
        if (hoverExit == null) { // saída pela beira: vale o vão inteiro, do ponto para fora
            ctx.camera.screenToWorld(Gdx.input.getX(), Gdx.input.getY(), worldPoint);
            for (var exit : ctx.sim.openExits()) {
                var saida = passagem(exit.spot());
                if (saida == null) continue;
                var p = ctx.sim.area().spots().get(exit.spot());
                double dx = worldPoint[0] - p.x(), dy = worldPoint[1] - p.y();
                double ao = dx * saida.rumoX() + dy * saida.rumoY(), lado = Math.abs(dx * saida.rumoY() - dy * saida.rumoX());
                // D-258: do ponto para fora, e estreito: antes, um passo ali perto já trocava de área
                if (ao > -0.5 && ao < 8 && lado < 2) hoverExit = exit;
            }
        }
        if (hoverExit != null) hoverBicho = null;
        if (hoverBicho != null) return;
        // sem NPC sob o cursor: algum contêiner perto do ponto do chão apontado?
        ctx.camera.screenToWorld(Gdx.input.getX(), Gdx.input.getY(), worldPoint);
        for (var c : ctx.content.containers().values()) {
            double[] p = ctx.sim.economy().containerPoint(c);
            if (p != null && Math.hypot(p[0] - worldPoint[0], p[1] - worldPoint[1]) <= 0.9) hoverContainer = c.id();
        }
        achaCaixaDeAluguel();
        if (hoverContainer != null) hoverCaixa = null;
        for (var pr : ctx.sim.area().props()) { // F4-08: a bancada (o id contém "bancada", como no core-sim)
            if (pr.propId().contains("bancada") && Math.hypot(pr.x() - worldPoint[0], pr.y() - worldPoint[1]) <= 1.3) {
                hoverBancada = pr.propId();
                bancadaPos = new double[] {pr.x(), pr.y()};
            }
        }
        if (hoverContainer != null || hoverCaixa != null || hoverBancada != null) { // o que está na mão vence a porta ao fundo
            if (hoverContainer != null || hoverCaixa != null) hoverBancada = null;
            hoverExit = null;
            return;
        }
        if (hoverExit != null) return;
        double perto = Double.MAX_VALUE; // D-227: vale apontar para o chão ou para a coisa desenhada, logo acima
        for (var d : ctx.content.details(v.areaId())) {
            double[] p = d.ponto(ctx.sim.area());
            float dx = px[0] - IsoProjection.sx(p[0], p[1]), dy = px[1] - IsoProjection.sy(p[0], p[1], 0);
            boolean emCima = d.wide() != null && Math.hypot(p[0] - worldPoint[0], p[1] - worldPoint[1]) <= d.wide();
            if (!emCima && (Math.abs(dx) > 40 || dy < -20 || dy > 56)) continue;
            double longe = Math.abs(dx) + Math.abs(dy - 14);
            if (longe < perto) {
                perto = longe;
                hoverDetalhe = d;
            }
        }
    }

    /** WASD relativo à câmera (RF-002): "cima" na tela é noroeste→(-1,-1) no mundo isométrico. */
    public void pollMovementKeys() {
        double dx = 0, dy = 0;
        boolean busy = conversaModal(ctx.sim.view()) || ctx.sim.view().trade() != null || ctx.ui.notebookOpen() || ctx.ui.bancadaOpen()
                || (ctx.console != null && ctx.console.isOpen());
        if (!busy) {
            if (Gdx.input.isKeyPressed(Input.Keys.W)) { dx -= 1; dy -= 1; }
            if (Gdx.input.isKeyPressed(Input.Keys.S)) { dx += 1; dy += 1; }
            if (Gdx.input.isKeyPressed(Input.Keys.A)) { dx -= 1; dy += 1; }
            if (Gdx.input.isKeyPressed(Input.Keys.D)) { dx += 1; dy -= 1; }
        }
        if (dx != lastDirX || dy != lastDirY) {
            ctx.sim.submit(new Command.MoveDir(dx, dy));
            lastDirX = dx;
            lastDirY = dy;
        }
    }

    public void moveToScreenPoint(int screenX, int screenY) {
        ctx.camera.screenToWorld(screenX, screenY, worldPoint);
        ctx.sim.submit(new Command.MoveTo(worldPoint[0], worldPoint[1]));
    }

    @Override
    public boolean keyDown(int keycode) {
        if (ctx.ui.epilogueOpen()) {
            if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) ctx.ui.closeEpilogue();
            return true;
        }
        if (ctx.sim.view().dead()) return true;
        var cena = ctx.sim.view().dialogue();
        if (cena != null && cena.cena()) { // F4-08: na cena de grupo o mundo segue; só as teclas 1 a 9 escolhem, e só se há escolha
            if (!cena.choices().isEmpty() && keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_9) {
                acoes.chooseDialogue(keycode - Input.Keys.NUM_1);
                return true;
            }
        } else if (ctx.sim.view().dialogue() != null) { // na conversa, o teclado só escolhe falas
            if (keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_9) acoes.chooseDialogue(keycode - Input.Keys.NUM_1);
            else if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) acoes.chooseDialogue(0);
            return true;
        }
        if (ctx.sim.view().trade() != null) return true; // no comércio, só o mouse e o Esc
        if (keycode == Input.Keys.J || keycode == Input.Keys.N) {
            ctx.ui.closeWindows();
            ctx.ui.toggleNotebook();
            return true;
        }
        if (keycode == Input.Keys.I) {
            ctx.ui.closeNotebook();
            ctx.ui.toggleInventory();
            return true;
        }
        if (keycode == Input.Keys.C) {
            ctx.ui.closeNotebook();
            ctx.ui.toggleCharacter();
            return true;
        }
        if (keycode == Input.Keys.M) {
            ctx.ui.closeNotebook();
            ctx.ui.toggleMap();
            return true;
        }
        if (ctx.ui.notebookOpen() && (keycode == Input.Keys.LEFT || keycode == Input.Keys.RIGHT)) {
            ctx.ui.notebookTab(keycode == Input.Keys.LEFT ? -1 : 1);
            return true;
        }
        if (ctx.ui.notebookOpen() || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.mapOpen() || ctx.ui.bancadaOpen()) return true;
        if (keycode == Input.Keys.SPACE) {
            ctx.paused = !ctx.paused;
            return true;
        }
        if (keycode == Input.Keys.T && !ctx.paused) { // esperar uma hora
            ctx.sim.submit(new Command.Wait(1));
            return true;
        }
        if (ctx.paused) return false;
        switch (keycode) { // combate (RF-221, RF-222)
            case Input.Keys.Q -> {
                recusa(etrava.client.ui.Hud.PESADO, Combat.HEAVY, Combat.HEAVY_COST);
                ctx.sim.submit(new Command.Ability(Combat.HEAVY));
            }
            case Input.Keys.E -> {
                recusa(etrava.client.ui.Hud.EMPURRAO, Combat.PUSH, Combat.PUSH_COST);
                ctx.sim.submit(new Command.Ability(Combat.PUSH));
            }
            case Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT -> {
                recusa(etrava.client.ui.Hud.ESQUIVA, null, Combat.DODGE_COST);
                ctx.sim.submit(new Command.Dodge(lastDirX, lastDirY));
            }
            case Input.Keys.R -> ctx.sim.submit(new Command.Surrender());
            case Input.Keys.X -> { // D-250: sacar ou guardar a arma, só numa briga
                if (!ctx.sim.combat().emBriga()) return false;
                ctx.sim.submit(new Command.DrawWeapon());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button != Input.Buttons.LEFT || ctx.paused) return false;
        if (conversaModal(ctx.sim.view()) || ctx.sim.view().trade() != null || ctx.ui.notebookOpen() || ctx.ui.epilogueOpen()
                || ctx.ui.inventoryOpen() || ctx.ui.characterOpen() || ctx.ui.bancadaOpen()) return true;
        foiExaminar = false;
        bichoPendente = null; // outra ordem desfaz a anterior
        objetoPendente = null;
        if (hoverObjeto != null) {
            foiExaminar = true;
            agarrar(hoverObjeto);
        } else if (hoverEnemy != null) {
            EnemyState e = ctx.sim.combat().enemy(hoverEnemy);
            if (e != null && EnemyState.SURRENDERED.equals(e.state)) {
                var def = ctx.content.enemies().get(e.type);
                ctx.ui.showResolve(e.id, def != null ? def.displayName() : e.type, def != null ? def.line("rende") : null);
            } else if (caido(hoverEnemy)) {
                foiExaminar = true;
                var def = ctx.content.enemies().get(e.type);
                ctx.ui.showCaido(e.id, def != null ? def.displayName() : e.type, e.revistado);
            } else {
                ctx.sim.submit(new Command.Attack(hoverEnemy, true));
                attacking = true;
            }
        } else if (hoverNpc != null) {
            boolean ctrl = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
            ctx.sim.submit(ctrl ? new Command.Strike(hoverNpc) : new Command.Talk(hoverNpc));
        } else if (hoverFigurante != null) {
            falarFigurante(hoverFigurante);
        } else if (hoverBicho != null) {
            irAoBicho(hoverBicho);
        } else if (hoverContainer != null) ctx.sim.submit(new Command.OpenContainer(hoverContainer));
        else if (hoverCaixa != null) pagarAluguel();
        else if (hoverBancada != null) usarBancada();
        else if (hoverDetalhe != null) {
            foiExaminar = true;
            ctx.sim.submit(new Command.Examine(hoverDetalhe.id()));
        }
        else if (hoverExit != null) { // anda até a porta; chegando, entra
            var p = ctx.sim.area().spots().get(hoverExit.spot());
            ctx.sim.submit(new Command.MoveTo(p.x(), p.y()));
        } else moveToScreenPoint(screenX, screenY);
        return true;
    }

    /** F4-07: há um prop {@code caixa_aluguel} perto do ponto apontado, numa área com aluguel da partida? */
    private void achaCaixaDeAluguel() {
        String area = ctx.sim.view().areaId();
        String rentId = null;
        for (var r : ctx.content.rents().values())
            if (r.room().equals(area) && ctx.sim.stateWorld().aluguel.containsKey(r.id())) rentId = r.id();
        if (rentId == null) return;
        for (var pr : ctx.sim.area().props()) {
            if (!pr.propId().contains("caixa_aluguel") || Math.hypot(pr.x() - worldPoint[0], pr.y() - worldPoint[1]) > 1.2) continue;
            hoverCaixa = rentId;
            caixaX = pr.x();
            caixaY = pr.y();
        }
    }

    /** F4-07: perto da caixa paga um período; longe, anda até ela (o motivo de recusar vem como aviso, Refused). */
    private void pagarAluguel() {
        var v = ctx.sim.view();
        if (Math.hypot(caixaX - v.playerX(), caixaY - v.playerY()) <= etrava.sim.economy.Economy.CONTAINER_RANGE)
            ctx.sim.submit(new Command.PayRent(hoverCaixa));
        else ctx.sim.submit(new Command.MoveTo(caixaX, caixaY));
    }

    /** Posição da bancada sob o cursor. */
    public double[] posicaoBancada() { return bancadaPos; }

    /** A conversa que ocupa a tela e para o mundo; a cena de grupo (F4-06) não é modal. */
    private static boolean conversaModal(WorldView v) {
        var d = v.dialogue();
        return d != null && !d.cena();
    }

    /** F4-08: perto da bancada abre a tela; longe, anda até ela e abre ao chegar. */
    private void usarBancada() {
        double[] a = bancadaPos;
        var v = ctx.sim.view();
        if (Math.hypot(a[0] - v.playerX(), a[1] - v.playerY()) <= ALCANCE_BANCADA) {
            ctx.ui.abrirBancada();
            return;
        }
        double d = Math.max(0.1, Math.hypot(a[0] - v.playerX(), a[1] - v.playerY()));
        double alvoX = a[0] + (v.playerX() - a[0]) / d * 1.5, alvoY = a[1] + (v.playerY() - a[1]) / d * 1.5;
        bancadaPendente = a;
        semDestino = 0;
        ctx.sim.submit(new Command.MoveTo(alvoX, alvoY));
    }

    /** Anda até a bancada pedida; abre a tela ao chegar, desiste se o personagem parou longe. */
    private void seguirBancada(WorldView v) {
        if (bancadaPendente == null) return;
        if (Math.hypot(bancadaPendente[0] - v.playerX(), bancadaPendente[1] - v.playerY()) <= ALCANCE_BANCADA) {
            bancadaPendente = null;
            ctx.ui.abrirBancada();
        } else if (v.hasDestination()) {
            semDestino = 0;
        } else if (++semDestino > 30) {
            bancadaPendente = null;
        }
    }

    /** D-250: este inimigo está desacordado no chão? */
    private boolean caido(String id) {
        EnemyState e = id == null ? null : ctx.sim.combat().enemy(id);
        return e != null && EnemyState.DOWN.equals(e.state);
    }

    private static WorldView.Improviso objeto(WorldView v, String id) {
        for (var i : v.improvisos()) if (i.id().equals(id)) return i;
        return null;
    }

    /** D-250: perto, agarra; longe, anda até o objeto e agarra ao chegar. */
    private void agarrar(String id) {
        var v = ctx.sim.view();
        var o = objeto(v, id);
        if (o == null) return;
        double d = Briga.distancia(v, o);
        if (d <= Briga.ALCANCE) {
            ctx.sim.submit(new Command.Grab(id));
            return;
        }
        objetoPendente = id;
        objetoSemDestino = 0;
        ctx.sim.submit(new Command.MoveTo(o.x() + (v.playerX() - o.x()) / d * 1.2, o.y() + (v.playerY() - o.y()) / d * 1.2));
    }

    private void seguirObjeto(WorldView v) {
        if (objetoPendente == null) return;
        var o = objeto(v, objetoPendente);
        if (o == null) { // alguém pegou, a briga acabou ou mudou a área
            objetoPendente = null;
        } else if (Briga.distancia(v, o) <= Briga.ALCANCE) {
            ctx.sim.submit(new Command.Grab(objetoPendente));
            objetoPendente = null;
        } else if (v.hasDestination()) {
            objetoSemDestino = 0;
        } else if (++objetoSemDestino > 30) {
            objetoPendente = null;
        }
    }

    /** Bicho manso sob o cursor (D-215). */
    public String hoverBicho;
    private String bichoPendente, areaDoBicho;
    private int bichoSemDestino, falaDeCarinho;
    private static final double ALCANCE_CARINHO = 1.35;

    /** Anda até o bicho, que senta e espera; perto, faz carinho. Só apresentação: nada muda na simulação além do passo. */
    private void irAoBicho(String id) {
        var v = ctx.sim.view();
        ActorDraw d = atores.desenho(id);
        if (d == null) return;
        atores.fauna.esperar(id, v.playerX(), v.playerY());
        double dist = Math.hypot(d.x - v.playerX(), d.y - v.playerY());
        bichoPendente = id;
        areaDoBicho = v.areaId();
        bichoSemDestino = 0;
        if (dist > ALCANCE_CARINHO)
            ctx.sim.submit(new Command.MoveTo(d.x + (v.playerX() - d.x) / dist * 0.9, d.y + (v.playerY() - d.y) / dist * 0.9));
    }

    /** O bicho manso visível mais perto (comando de console); false se não há. */
    private boolean carinhoNoMaisPerto() {
        var v = ctx.sim.view();
        String perto = null;
        double menor = 15;
        for (ActorDraw d : atores.draws) {
            double dist = Math.hypot(d.x - v.playerX(), d.y - v.playerY());
            if (!Fauna.ehBicho(d.id) || dist >= menor || atores.fauna.carinho(d.id) == null) continue;
            menor = dist;
            perto = d.id;
        }
        if (perto != null) irAoBicho(perto);
        return perto != null;
    }

    private void seguirBicho(WorldView v) {
        if (ctx.procurarBicho > 0) ctx.procurarBicho = carinhoNoMaisPerto() ? 0 : ctx.procurarBicho - 1;
        if (bichoPendente != null && !v.areaId().equals(areaDoBicho)) bichoPendente = null; // os ids se repetem entre áreas
        if (bichoPendente == null) return;
        ActorDraw d = atores.desenho(bichoPendente);
        String tipo = atores.fauna.carinho(bichoPendente);
        if (d == null || tipo == null) {
            bichoPendente = null;
        } else if (Math.hypot(d.x - v.playerX(), d.y - v.playerY()) <= ALCANCE_CARINHO) {
            atores.fauna.acariciar(bichoPendente, v.playerX(), v.playerY());
            bichoPendente = null;
            String texto = ctx.texts.get("bicho.carinho." + tipo + "." + (1 + falaDeCarinho++ % 4));
            ctx.balloons.removeIf(b -> b[0].equals("jogador"));
            ctx.balloons.add(new Object[] {"jogador", texto, 2.4f});
        } else if (v.hasDestination()) {
            bichoSemDestino = 0;
            atores.fauna.esperar(bichoPendente, v.playerX(), v.playerY());
        } else if (++bichoSemDestino > 30) {
            bichoPendente = null;
        }
    }

    /** As frases de rua já ditas nesta sessão (D-207, D-240); não entram no save. */
    private etrava.sim.multidao.FalasDeRua falasDeRua;
    /** Quantas vezes o jogador já falou com cada figurante da área. */
    private final java.util.Map<String, Integer> insistencia = new java.util.HashMap<>();
    private String areaDaInsistencia;
    private static final float ALCANCE_DA_PLATEIA = 5f;

    /**
     * O passante responde em cima da cabeça, sem abrir conversa. A frase depende de quem ele é, do lugar, da hora e de
     * quem é o jogador; insistir na mesma pessoa a irrita, e na terceira vez alguém ao lado comenta (D-240).
     */
    private void falarFigurante(String id) {
        var v = ctx.sim.view();
        if (falasDeRua == null) falasDeRua = new etrava.sim.multidao.FalasDeRua(ctx.content, new java.util.Random());
        if (!v.areaId().equals(areaDaInsistencia)) {
            insistencia.clear();
            areaDaInsistencia = v.areaId();
        }
        ActorDraw alvo = null;
        for (ActorDraw d : atores.draws) if (id.equals(d.id)) alvo = d;
        if (alvo == null) return;
        int hora = v.clock().hour(), vez = insistencia.merge(id, 1, Integer::sum);
        String texto = falasDeRua.responde(alvo.sprite, v.areaId(), hora, vez, ctx.sim::vale);
        if (texto == null) texto = ctx.texts.get("figurante.fala." + (1 + falaDeFigurante++ % 3));
        balaoDeRua(id, texto);
        if (vez != 3) return;
        for (ActorDraw d : atores.draws) {
            if (d == alvo || !Atores.ehFigurante(d.id) || Math.hypot(d.x - alvo.x, d.y - alvo.y) > ALCANCE_DA_PLATEIA) continue;
            String comentario = falasDeRua.plateia(d.sprite, v.areaId(), hora, ctx.sim::vale);
            if (comentario == null) continue;
            balaoDeRua(d.id, comentario);
            return;
        }
    }

    private static final float ALCANCE_DO_COMENTARIO = 3.5f;
    private static final long ENTRE_COMENTARIOS_MS = 18_000;
    private long proximoComentario;

    /** D-259: quem tem o que dizer do jogador não espera ser clicado. Um de cada vez, com um bom intervalo. */
    private void comentarAoPassar(WorldView v) {
        long agora = com.badlogic.gdx.utils.TimeUtils.millis();
        if (agora < proximoComentario || v.dead() || conversaModal(v) || v.clock() == null || atores.draws.isEmpty()) return;
        if (falasDeRua == null) falasDeRua = new etrava.sim.multidao.FalasDeRua(ctx.content, new java.util.Random());
        ActorDraw eu = atores.draws.get(0);
        for (ActorDraw d : atores.draws) {
            if (!Atores.ehFigurante(d.id) || Math.hypot(d.x - eu.x, d.y - eu.y) > ALCANCE_DO_COMENTARIO) continue;
            String texto = falasDeRua.solta(d.sprite, v.areaId(), v.clock().hour(), ctx.sim::vale);
            if (texto == null) continue;
            balaoDeRua(d.id, texto);
            proximoComentario = agora + ENTRE_COMENTARIOS_MS;
            return;
        }
        proximoComentario = agora + 400; // ninguém por perto com o que dizer: olha de novo daqui a pouco
    }

    private String cutucar(int vezes, String aparencia) {
        ActorDraw eu = atores.draws.get(0), perto = null;
        for (ActorDraw d : atores.draws)
            if (Atores.ehFigurante(d.id) && (aparencia == null || aparencia.equals(d.sprite))
                    && (perto == null || Math.hypot(d.x - eu.x, d.y - eu.y) < Math.hypot(perto.x - eu.x, perto.y - eu.y))) perto = d;
        if (perto == null) return "ninguém por perto";
        for (int i = 0; i < vezes; i++) falarFigurante(perto.id);
        return "falou com " + perto.sprite;
    }

    private void balaoDeRua(String id, String texto) {
        ctx.balloons.removeIf(b -> b[0].equals(id));
        ctx.balloons.add(new Object[] {id, texto, Math.max(2f, texto.length() / 16f) * ctx.settings.velocidadeTexto}); // frase longa fica mais
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (button != Input.Buttons.LEFT || !attacking) return false;
        attacking = false;
        ctx.sim.submit(new Command.ReleaseAttack()); // soltou: termina o golpe em curso e para
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        if (ctx.paused || !Gdx.input.isButtonPressed(Input.Buttons.LEFT)) return false;
        if (conversaModal(ctx.sim.view()) || ctx.sim.view().trade() != null || ctx.ui.notebookOpen() || ctx.ui.inventoryOpen()
                || ctx.ui.characterOpen() || ctx.ui.bancadaOpen() || hoverNpc != null || hoverContainer != null || hoverBancada != null || hoverCaixa != null || foiExaminar || attacking) return true;
        long tick = ctx.sim.view().clock().tick();
        if (tick - lastDragTick >= 6) { // segurar o botão: recalcula o caminho 5 vezes por segundo
            lastDragTick = tick;
            moveToScreenPoint(screenX, screenY);
        }
        return true;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        // touchpad manda pedacinhos de passo: acumula até um passo inteiro (D-088)
        wheel += amountY;
        float step = Math.abs(amountY) >= 1f ? amountY : wheel; // roda comum: um entalhe, um passo
        if (Math.abs(step) >= 1f) {
            ctx.camera.zoomBy(Math.signum(step));
            wheel = 0;
        }
        return true;
    }

    private float wheel;

    /** U3: a tecla de luta que não vai sair (em recarga ou sem fôlego) faz o encaixe tremer na barra de ação. */
    private void recusa(int encaixe, String habilidade, double custo) {
        if (ctx.sim.view().enemies().isEmpty()) return;
        boolean recarga = habilidade != null && ctx.sim.combat().cooldownLeft(habilidade) > 0;
        if (recarga || ctx.sim.view().stamina() < custo) ctx.hud.recusa(encaixe);
    }
}
