package etrava.sim.multidao;

import etrava.sim.api.FiguranteView;
import etrava.sim.content.AreaDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.CrowdDef;
import etrava.sim.nav.NavGrid;
import etrava.sim.nav.Pathfinder;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.rng.SplitMix64;
import etrava.sim.world.World;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Figurantes de fluxo (ARQUITETURA §8): gente sem arquivo, memória nem conhecimento que nasce numa ponta
 * de uma rota, anda pelo {@link Pathfinder} e some ao chegar. Só existem na área carregada, não entram no
 * save nem no hash e, ao carregar um save, renascem já distribuídos pelas rotas.
 *
 * <p>Sorteia só pelo fluxo {@code multidao}, tirado de {@code Fluxos.efemero}: o fluxo não é registrado,
 * então não aparece no save nem muda o estado dos outros fluxos.
 */
public final class Multidao {
    public static final String FLUXO = "multidao";
    private static final double CHANCE_DE_NASCER = 0.5;
    /** Velocidade de base, em m/s (igual à dos NPCs passeando); cada figurante varia de 0,8 a 1,2 disso. */
    private static final double VELOCIDADE_BASE = 1.5;

    /** Um figurante: posição, caminho que falta e aparência. */
    static final class Figurante implements FiguranteView {
        final String id, aparencia;
        double x, y, direcao, velocidade;
        final Deque<Point> caminho = new ArrayDeque<>();

        Figurante(String id, String aparencia) {
            this.id = id;
            this.aparencia = aparencia;
        }

        @Override public String id() { return id; }
        @Override public String aparencia() { return aparencia; }
        @Override public double x() { return x; }
        @Override public double y() { return y; }
        @Override public boolean andando() { return !caminho.isEmpty(); }
        @Override public double direcao() { return direcao; }
    }

    private final ContentDb content;
    private final SplitMix64 rng;
    private final List<Figurante> lista = new ArrayList<>();
    private final Map<String, List<Point>> trajetos = new LinkedHashMap<>();
    private String areaAtual;
    private int proximoId;
    /** Depuração (F3-04): quantos figurantes forçar na área atual; -1 = a faixa da hora manda. */
    private int forcado = -1;
    private boolean semearForcado;

    public Multidao(ContentDb content, World world) {
        this.content = content;
        this.rng = world.fluxos.efemero(FLUXO);
    }

    /** Os figurantes de agora, em ordem de nascimento. */
    public List<? extends FiguranteView> lista() { return lista; }

    /** Depuração (F3-04, console {@code multidao N}): força N figurantes na área atual até trocar de área; N < 0 desliga. */
    public void forcar(int quantos) {
        forcado = quantos < 0 ? -1 : Math.min(quantos, 200);
        semearForcado = true;
    }

    /** A faixa que vale nesta hora para a área, ou null. */
    public CrowdDef faixa(String areaId, int hora) {
        for (CrowdDef c : content.crowds().values()) if (areaId.equals(c.area()) && c.cobre(hora)) return c;
        return null;
    }

    /**
     * Um passo: muda de área = esvazia e renasce distribuído; anda, remove quem chegou e repõe até a
     * quantidade da faixa da hora. {@code passo} é a distância de um tick a 1 m/s.
     */
    public void atualizar(AreaDef area, NavGrid nav, int hora, double passo) {
        boolean nova = !area.id().equals(areaAtual);
        if (nova) {
            areaAtual = area.id();
            lista.clear();
            trajetos.clear();
            forcado = -1;
            semearForcado = false;
        }
        CrowdDef faixa = faixa(area.id(), hora);
        if (forcado >= 0 && faixa == null) {
            for (CrowdDef c : content.crowds().values()) if (area.id().equals(c.area())) { faixa = c; break; }
        }
        int quantos = forcado >= 0 ? forcado : faixa != null ? faixa.quantos() : 0;
        if (faixa != null && (nova || semearForcado)) {
            if (semearForcado) lista.clear();
            for (int i = 0; i < quantos; i++) nascer(area, nav, faixa, rng.nextDouble());
        }
        semearForcado = false;
        andar(passo);
        if (faixa != null && lista.size() < quantos && rng.chance(CHANCE_DE_NASCER)) {
            nascer(area, nav, faixa, -1);
        }
    }

    private void andar(double passo) {
        for (int i = lista.size() - 1; i >= 0; i--) {
            Figurante f = lista.get(i);
            double resta = passo * f.velocidade;
            while (resta > 0 && !f.caminho.isEmpty()) {
                Point alvo = f.caminho.peekFirst();
                double dx = alvo.x() - f.x, dy = alvo.y() - f.y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist > 1e-9) f.direcao = Math.atan2(dy, dx);
                if (dist <= resta) {
                    f.x = alvo.x();
                    f.y = alvo.y();
                    resta -= dist;
                    f.caminho.pollFirst();
                } else {
                    f.x += dx / dist * resta;
                    f.y += dy / dist * resta;
                    resta = 0;
                }
            }
            if (f.caminho.isEmpty()) lista.remove(i); // chegou: some
        }
    }

    /** @param fracao -1 = na ponta da rota; 0 a 1 = essa fração do caminho já andada */
    private void nascer(AreaDef area, NavGrid nav, CrowdDef faixa, double fracao) {
        List<List<String>> rotas = faixa.rotaList();
        List<String> aparencias = faixa.aparenciaList();
        if (rotas.isEmpty() || aparencias.isEmpty()) return;
        List<String> rota = rotas.get(rng.nextInt(rotas.size()));
        boolean inverso = rng.chance(0.5);
        String aparencia = aparencias.get(rng.nextInt(aparencias.size()));
        double velocidade = 0.8 + 0.4 * rng.nextDouble();
        if (rota.size() < 2) return;
        String de = inverso ? rota.get(1) : rota.get(0), para = inverso ? rota.get(0) : rota.get(1);
        List<Point> trajeto = trajeto(area, nav, de, para);
        if (trajeto.size() < 2) return;

        Figurante f = new Figurante("fig_" + proximoId++, aparencia);
        f.velocidade = velocidade * VELOCIDADE_BASE;
        Point primeiro = trajeto.get(0);
        f.x = primeiro.x();
        f.y = primeiro.y();
        int proximo = 1;
        if (fracao > 0) {
            double total = 0;
            for (int i = 1; i < trajeto.size(); i++) total += distancia(trajeto.get(i - 1), trajeto.get(i));
            double resta = total * fracao;
            while (proximo < trajeto.size()) {
                Point a = trajeto.get(proximo - 1), b = trajeto.get(proximo);
                double d = distancia(a, b);
                if (d >= resta) {
                    double t = d > 1e-9 ? resta / d : 0;
                    f.x = a.x() + (b.x() - a.x()) * t;
                    f.y = a.y() + (b.y() - a.y()) * t;
                    break;
                }
                resta -= d;
                proximo++;
            }
        }
        for (int i = proximo; i < trajeto.size(); i++) f.caminho.addLast(trajeto.get(i));
        if (f.caminho.isEmpty()) return;
        Point alvo = f.caminho.peekFirst();
        f.direcao = Math.atan2(alvo.y() - f.y, alvo.x() - f.x);
        lista.add(f);
    }

    /** Pontos de passagem de um ponto a outro, com o de partida na frente; vazio se não houver caminho. */
    private List<Point> trajeto(AreaDef area, NavGrid nav, String de, String para) {
        String chave = de + ">" + para;
        List<Point> t = trajetos.get(chave);
        if (t != null) return t;
        Point a = area.spots().get(de), b = area.spots().get(para);
        t = List.of();
        if (a != null && b != null) {
            a = livre(nav, a);
            b = livre(nav, b);
            List<Point> caminho = Pathfinder.findPath(nav, a.x(), a.y(), b.x(), b.y());
            if (!caminho.isEmpty()) {
                List<Point> todo = new ArrayList<>();
                todo.add(a);
                todo.addAll(caminho);
                t = List.copyOf(todo);
            }
        }
        trajetos.put(chave, t);
        return t;
    }

    /** O próprio ponto se livre; senão a célula livre mais próxima (varredura em anéis, ordem fixa). */
    static Point livre(NavGrid nav, Point p) {
        if (!nav.isBlockedAt(p.x(), p.y())) return p;
        int cx = NavGrid.cell(p.x()), cy = NavGrid.cell(p.y());
        for (int r = 1; r <= 8; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int x = cx + dx, y = cy + dy;
                    if (nav.inBounds(x, y) && !nav.isBlocked(x, y)) {
                        return new Point(NavGrid.center(x), NavGrid.center(y));
                    }
                }
            }
        }
        return p;
    }

    private static double distancia(Point a, Point b) {
        return Math.hypot(b.x() - a.x(), b.y() - a.y());
    }
}
