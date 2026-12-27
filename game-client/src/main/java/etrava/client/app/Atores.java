package etrava.client.app;

import com.badlogic.gdx.Gdx;
import etrava.client.render.SceneRenderer.ActorDraw;
import etrava.sim.api.ActorView;
import etrava.sim.api.Simulation;
import etrava.sim.api.WorldView;
import etrava.sim.combat.Combat;
import etrava.sim.world.EnemyState;
import java.util.ArrayList;
import java.util.List;

/**
 * Os atores na tela: guarda a posição do tick anterior, interpola e monta a lista de desenhos
 * (jogador, personagens, inimigos e corpos no chão).
 */
public final class Atores {
    private final Contexto ctx;
    private final Apresentador apres;
    /** Roupa e chapéu do jogador → folha e camada (V2, assets/config/jogador.yaml). */
    public etrava.client.render.Vestimenta vestimenta;
    /** V3: o golpe pela arma (assets/config/animacoes.yaml). */
    public etrava.client.render.Animacoes animacoesCfg;
    public final List<ActorDraw> draws = new ArrayList<>();
    /** D-250: os objetos de briga no chão. */
    public final Briga briga;
    private float levantarT = -1f;
    /** Por personagem: última posição desenhada, metros andados e velocidade suavizada. */
    private final java.util.Map<String, double[]> motion = new java.util.HashMap<>();

    public Atores(Contexto ctx, Apresentador apres) {
        this.ctx = ctx;
        this.apres = apres;
        this.briga = new Briga(ctx);
    }

    public void capturePrevious(WorldView v) {
        store(v.player());
        for (ActorView a : v.actors()) store(a);
        for (ActorView a : v.enemies()) store(a);
        var figs = v.figurantes();
        for (int i = 0; i < figs.size(); i++) {
            var f = figs.get(i);
            double[] slot = ctx.previous.computeIfAbsent(f.id(), id -> new double[2]);
            slot[0] = f.x();
            slot[1] = f.y();
        }
        if (ctx.previous.size() > 400) { // F3-04: quem já saiu da área não fica na memória
            java.util.Set<String> vivos = new java.util.HashSet<>();
            for (int i = 0; i < figs.size(); i++) vivos.add(figs.get(i).id());
            ctx.previous.keySet().removeIf(k -> k.startsWith(PREFIXO_FIGURANTE) && !vivos.contains(k));
            motion.keySet().removeIf(k -> k.startsWith(PREFIXO_FIGURANTE) && !vivos.contains(k));
        }
    }

    /** Id dos figurantes de fluxo (F3-03): {@code fig_N}; não existem em content/npcs. */
    public static final String PREFIXO_FIGURANTE = "fig_";
    private final List<ActorDraw> poolFigurantes = new ArrayList<>();

    public static boolean ehFigurante(String id) {
        return id != null && id.startsWith(PREFIXO_FIGURANTE);
    }

    /** F3-04: um figurante como ator comum (folha da aparência, andar/parado), mas sem nome nem conversa. */
    private void figurantes(WorldView v, float alpha) {
        var figs = v.figurantes();
        while (poolFigurantes.size() < figs.size()) poolFigurantes.add(new ActorDraw());
        for (int i = 0; i < figs.size(); i++) {
            var f = figs.get(i);
            ActorDraw d = poolFigurantes.get(i);
            d.id = f.id();
            d.sprite = f.aparencia();
            movimento(d, f.id(), f.x(), f.y(), alpha);
            d.facing = f.direcao();
            d.moving = f.andando();
            d.activity = d.moving ? "" : f.atividade();
            d.speed = d.moving ? d.speed : 0;
            d.flash = 0;
            d.tom = null;
            d.dano = 0;
            d.unica = null;
            d.golpe = null;
            d.attack = -1f;
            draws.add(d);
        }
    }

    /**
     * Os desenhos do jogador, dos NPCs e dos inimigos, reaproveitados pela posição. Ficam fora de {@link #draws} para
     * nunca pegar o desenho de outro dono (figura, figurante, bicho, corpo), que entra na lista depois deles (D-215).
     */
    private final java.util.List<ActorDraw> gente = new java.util.ArrayList<>();

    /** O desenho deste id no quadro atual, ou null. */
    ActorDraw desenho(String id) {
        for (ActorDraw d : draws) if (id.equals(d.id)) return d;
        return null;
    }

    private final Olhares olhares = new Olhares();

    /** D-215: bichos (assets/config/fauna.yaml). */
    public Fauna fauna;
    private double relogioBichos;
    private final java.util.Map<String, String> estagios = new java.util.HashMap<>();

    /** Os bichos andam pelo relógio do jogo: param na pausa, e um salto de horas conta como um décimo de segundo. */
    private void bichos(WorldView v, float alpha, ActorDraw jogador) {
        if (fauna == null || ctx.scene == null || !ctx.scene.ambienteLigado) return;
        double agora = (v.clock().tick() + alpha) * Simulation.DT, dt = Math.max(0, Math.min(0.1, agora - relogioBichos));
        relogioBichos = agora;
        estagios.clear();
        v.arcs().forEach((id, a) -> estagios.put(id, a.stage()));
        var nav = ctx.sim.nav();
        var pontos = ctx.sim.area().spots();
        fauna.chove = ctx.scene.chuva > 0.5f;
        fauna.atualizar(v.areaId(), dt, v.clock().minuteOfDay() / 60.0, jogador.x, jogador.y, estagios, nome -> {
            var p = nome == null ? null : pontos.get(nome);
            return p == null ? null : new double[] {p.x(), p.y()};
        }, (x, y) -> !nav.isBlockedAt(x, y));
        for (var s : fauna.colherSons()) ctx.audio.sfx(s.id(), s.volume(), s.tom());
        float[] b = ctx.camera.visibleBounds();
        for (var bicho : fauna.bichos()) {
            ActorDraw d = bicho.d;
            if (d.oculto) continue;
            float sx = etrava.client.render.IsoProjection.sx(d.x, d.y), sy = etrava.client.render.IsoProjection.sy(d.x, d.y, d.altura);
            if (sx > b[0] - 120 && sx < b[2] + 120 && sy > b[1] - 120 && sy < b[3] + 120) draws.add(d);   // só o que se vê
        }
    }

    private void store(ActorView a) {
        double[] slot = ctx.previous.computeIfAbsent(a.id(), id -> new double[2]);
        slot[0] = a.x();
        slot[1] = a.y();
    }

    public void buildDraws(WorldView v, float alpha) {
        int n = 1 + v.actors().size() + v.enemies().size();
        while (gente.size() < n) gente.add(new ActorDraw());
        draws.clear();
        for (int i = 0; i < n; i++) draws.add(gente.get(i));
        fill(draws.get(0), v.player(), alpha);
        ActorDraw jogador = draws.get(0);
        // F2-07: as folhas de roupa e as camadas de mão (config/jogador.yaml) são do aprendiz; outra origem
        // (o operário de Fornal) usa a própria folha, sem camadas, até ter as suas.
        if (etrava.sim.content.OriginDef.SPRITE_PADRAO.equals(jogador.sprite)) {
            jogador.sprite = vestimenta.corpo(v.equipment(), jogador.sprite, ctx.assets::temEntrada);
            jogador.camadas = vestimenta.camadas(Briga.aVista(v.equipment(), ctx.sim.combat().naMao()), ctx.assets::temEntrada);
        } else {
            jogador.camadas = java.util.List.of();
        }
        // V3: o golpe pelo que havia na mão quando ele saiu (D-250); o pesado quando foi o golpe forte
        jogador.golpe = jogador.attack >= 0 ? animacoesCfg.golpe(apres.maoDoGolpe, apres.pesados.getOrDefault(Combat.PLAYER, false)) : null;
        // V3: depois da derrota, quando a página fecha, ele se levanta do chão
        if (apres.levantarPendente && !ctx.ui.pageOpen()) {
            apres.levantarPendente = false;
            levantarT = 0f;
        }
        jogador.unica = null;
        if (levantarT >= 0) {
            levantarT += Gdx.graphics.getDeltaTime();
            if (levantarT > 0.9f || jogador.moving) levantarT = -1f;
            else {
                jogador.unica = "levantar";
                jogador.unicaT = levantarT / 0.8f;
                jogador.fim = null;
            }
        }
        for (int i = 0; i < v.actors().size(); i++) {
            ActorDraw d = draws.get(i + 1);
            fill(d, v.actors().get(i), alpha);
            if (v.party().contains(d.id)) aliadoEmLuta(d, v.allyState(d.id));
            else caidoDesde.remove(d.id);
        }
        int base = 1 + v.actors().size();
        for (int i = 0; i < v.enemies().size(); i++) {
            ActorDraw d = draws.get(base + i);
            fill(d, v.enemies().get(i), alpha);
            d.sprite = animacoesCfg.variante(d.sprite, d.id, ctx.assets::temEntrada);
            ActorDraw copia = apres.ultimoInimigo.computeIfAbsent(d.id, k -> new ActorDraw());
            copia.id = d.id;
            copia.sprite = d.sprite;
            copia.x = d.x;
            copia.y = d.y;
            copia.facing = d.facing;
            if (EnemyState.DOWN.equals(v.enemies().get(i).state)) caido(d);
            else apres.quedas.remove(d.id);
        }
        draws.addAll(apres.figuras);
        briga.desenhar(v, draws);
        int antes = draws.size();
        figurantes(v, alpha);
        olhares.passo(draws.subList(1, base), jogador.x, jogador.y, Gdx.graphics.getDeltaTime());          // D-220: NPCs
        olhares.passo(draws.subList(antes, draws.size()), jogador.x, jogador.y, Gdx.graphics.getDeltaTime());   // e figurantes
        bichos(v, alpha, jogador);
        // os apres.corpos no chão vão no fim da lista, ordenados com o resto pela profundidade
        float dt = Gdx.graphics.getDeltaTime();
        apres.corpos.removeIf(c -> (float) c[1] > (float) c[2]);
        for (Object[] c : apres.corpos) {
            c[1] = (float) c[1] + dt;
            ActorDraw d = (ActorDraw) c[0];
            d.unicaT = (float) c[1] / etrava.client.app.Apresentador.QUEDA;
            draws.add(d);
        }
    }

    /** R4-07: a folha de luta do papel do aliado (golpe, dano, cair, caído): o papel saqueador do V3. */
    private static final String FOLHA_DE_LUTA = "personagem.saqueador";
    /** Por aliado caído: segundos desde que caiu (para a animação de queda). */
    private final java.util.Map<String, Float> caidoDesde = new java.util.HashMap<>();

    /**
     * R4-07: o aliado luta como um ator qualquer. Golpe, dano e queda vêm da folha do papel dele
     * (saqueador) quando a folha do próprio NPC não tem a animação; escolhido pelo papel, nunca pelo id.
     */
    private void aliadoEmLuta(ActorDraw d, String estado) {
        var propria = ctx.assets.sheet(d.sprite);
        boolean caido = "caido".equals(estado) || "morto".equals(estado);
        if (caido) {
            float t = caidoDesde.merge(d.id, Gdx.graphics.getDeltaTime(), Float::sum);
            d.unica = "cair";
            d.fim = "caido";
            d.unicaT = t / Apresentador.QUEDA;
            d.attack = -1f;
            d.moving = false;
            if (propria == null || !propria.has("cair")) d.sprite = FOLHA_DE_LUTA;
            return;
        }
        caidoDesde.remove(d.id);
        if (d.attack >= 0) {
            if (propria == null || etrava.client.render.Animacoes.golpeDaFolha(null, propria::has) == null) d.sprite = FOLHA_DE_LUTA;
        } else if (d.dano > 0 && (propria == null || !propria.has("dano"))) {
            d.sprite = FOLHA_DE_LUTA;
        }
    }

    /** D-250: o caído no chão. A queda só se vê se foi agora ({@code quedas}); num jogo carregado ele já está caído. */
    private void caido(ActorDraw d) {
        Float antes = apres.quedas.get(d.id);
        float t = antes == null ? Apresentador.QUEDA : antes + Gdx.graphics.getDeltaTime();
        apres.quedas.put(d.id, t);
        d.unica = "cair";
        d.fim = "caido";
        d.unicaT = t / Apresentador.QUEDA;
        d.attack = -1f;
        d.moving = false;
        d.dano = 0;
    }

    /** Onde está alguém agora (jogador, NPC ou inimigo), pelo desenho do quadro anterior. */
    public double[] posicao(String id) {
        for (ActorDraw d : draws) if (id.equals(d.id)) return new double[] {d.x, d.y};
        return null;
    }

    private double lastStep;

    /** Posição interpolada, metros andados e velocidade suavizada (arte da Fase V: o quadro do andar sai da distância). */
    private void movimento(ActorDraw d, String id, double ax, double ay, float alpha) {
        double[] prev = ctx.previous.get(id);
        double px = prev != null ? prev[0] : ax, py = prev != null ? prev[1] : ay;
        d.x = px + (ax - px) * alpha;
        d.y = py + (ay - py) * alpha;
        double[] r = apres.recuos.get(id);
        if (r != null) { // D-249: quem foi jogado para trás desliza até lá, rápido no começo
            double k = Math.pow(Math.max(0, r[2]) / Apresentador.RECUO_TEMPO, 2);
            d.x += r[0] * k;
            d.y += r[1] * k;
        }
        double[] m = motion.computeIfAbsent(id, k -> new double[] {d.x, d.y, 0, 0});
        double step = Math.hypot(d.x - m[0], d.y - m[1]);
        float dt = Math.max(1e-4f, Gdx.graphics.getDeltaTime());
        if (step > 2.0) step = 0; // teleporte, troca de área
        m[2] += step;
        m[3] += (step / dt - m[3]) * Math.min(1.0, dt * 6.0);
        m[0] = d.x;
        m[1] = d.y;
        lastStep = step;
        d.travel = m[2];
        d.speed = m[3];
    }

    private void fill(ActorDraw d, ActorView a, float alpha) {
        d.id = a.id();
        d.sprite = a.sprite();
        movimento(d, a.id(), a.x(), a.y(), alpha);
        d.facing = a.facing();
        d.moving = a.moving();
        d.speed = d.moving ? d.speed : 0;
        d.activity = a.activity() == null ? "" : a.activity();
        // poeira da corrida: um punhado a cada ~0,9 m (V3)
        double[] m = motion.get(a.id());
        if (d.moving && m[3] > 2.4 && ctx.scene != null && Math.floor(m[2] / 0.9) != Math.floor((m[2] - lastStep) / 0.9))
            ctx.scene.particulas.passo(d.x, d.y, d.facing);
        var sinal = a instanceof EnemyState ? null : etrava.client.ui.Sinal.de(ctx.content, ctx.sim.view(), a == ctx.sim.view().player() ? "player" : a.id());
        d.tom = sinal == null ? null : sinal.tom();
        d.flash = Math.min(1f, apres.flashes.getOrDefault(a.id(), 0f) * 4f);
        d.dano = Math.min(1f, apres.flashes.getOrDefault(a.id(), 0f) / 0.25f);   // o recuo dura o lampejo
        d.unica = null;
        d.golpe = null;
        // golpe (D-078): o inimigo ergue o braço enquanto anuncia (primeira metade) e desce quando o golpe sai;
        // o do jogador é imediato, então a animação inteira passa depois do golpe
        Float strike = apres.strikes.get(a.id());
        d.attack = -1f;
        if (a instanceof EnemyState e) {
            boolean armando = EnemyState.WINDUP.equals(e.state);
            if (armando && !apres.armandoAntes.contains(e.id) && ctx.scene != null) {
                ctx.scene.particulas.aviso(d.x, d.y, 1.9);
                apres.vozDoGolpe(e.type);
            }
            if (armando) apres.armandoAntes.add(e.id);
            else apres.armandoAntes.remove(e.id);
            if (EnemyState.WINDUP.equals(e.state)) {
                var def = ctx.content.enemies().get(e.type);
                double total = Math.max(1, (def != null ? def.windupOr() : 0.45) / Simulation.DT);
                double left = e.hitTick - ctx.sim.view().clock().tick() - alpha;
                d.attack = (float) Math.max(0, Math.min(0.499, 0.5 * (1 - left / total)));
                if (ctx.scene != null) ctx.scene.particulas.ameaca(d.x, d.y, e.facing,
                        (def != null ? def.reachOr() : 1.4) * 1.3, Math.max(0, Math.min(1, 1 - left / total)));
            } else if (EnemyState.GUARD.equals(e.state)) {
                d.attack = 0f; // D-251: o primeiro quadro do golpe é a guarda, de braços erguidos
            } else if (strike != null) {
                d.attack = 0.5f + 0.499f * (1f - strike / etrava.client.app.Apresentador.STRIKE_TIME);
            }
        } else if (strike != null) {
            d.attack = 0.25f + 0.749f * (1f - strike / etrava.client.app.Apresentador.STRIKE_TIME);
        }
    }
}
