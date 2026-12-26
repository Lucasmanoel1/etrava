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
 * Figurantes de fluxo (ARQUITETURA §8): gente sem arquivo, memória nem conhecimento. Uns passam: nascem numa ponta
 * de uma rota (uma porta, a escada), andam pelo {@link Pathfinder}, às vezes param no caminho e somem ao chegar.
 * Outros ficam (D-211): rodas de conversa, filas, trabalho; ficam um tempo, vão embora e outro toma o lugar.
 * Só existem na área carregada, não entram no save nem no hash e, ao carregar um save, renascem já distribuídos.
 *
 * <p>Sorteia só pelo fluxo {@code multidao}, tirado de {@code Fluxos.efemero}: o fluxo não é registrado,
 * então não aparece no save nem muda o estado dos outros fluxos.
 */
public final class Multidao {
    public static final String FLUXO = "multidao";
    private static final double CHANCE_DE_NASCER = 0.5;
    /** Velocidade de base, em m/s (igual à dos NPCs passeando); cada figurante varia de 0,8 a 1,2 disso. */
    private static final double VELOCIDADE_BASE = 1.5;
    /** Até onde alguém anda para o lado do caminho central, em metros: a rua cheia não vira uma fila. */
    private static final double DESVIO_MAXIMO = 1.6;
    private static final double CHANCE_DE_PARAR = 0.6;

    /** Um lugar de quem fica. {@code vago}: segundos até alguém tomar o lugar depois que o dono saiu. */
    private static final class Posto {
        final double x, y, direcao;
        final CrowdDef.Parada grupo;
        boolean ocupado;
        double vago;

        Posto(double x, double y, double direcao, CrowdDef.Parada grupo) {
            this.x = x;
            this.y = y;
            this.direcao = direcao;
            this.grupo = grupo;
        }
    }

    /** Um ponto do caminho; {@code pausa} é quanto ele para ali, em segundos. */
    private record Passo(double x, double y, double pausa) {}

    /** Um figurante: posição, caminho que falta e aparência. */
    static final class Figurante implements FiguranteView {
        final String id, aparencia;
        double x, y, direcao, velocidade, pausa, fica;
        final Deque<Passo> caminho = new ArrayDeque<>();
        /** O lugar para onde vai ou onde está; null = só passa. */
        Posto posto;
        boolean noPosto;

        Figurante(String id, String aparencia) {
            this.id = id;
            this.aparencia = aparencia;
        }

        @Override public String id() { return id; }
        @Override public String aparencia() { return aparencia; }
        @Override public double x() { return x; }
        @Override public double y() { return y; }
        @Override public boolean andando() { return pausa <= 0 && !caminho.isEmpty(); }
        @Override public double direcao() { return direcao; }
        @Override public String atividade() { return noPosto ? posto.grupo.atividade() : ""; }
    }

    /** Salto do relógio, em ticks, a partir do qual a rua é outra: esperar, dormir, trabalhar. */
    private static final long SALTO = 300;

    private final ContentDb content;
    private final World world;
    private long ultimoTick;
    private final SplitMix64 rng;
    private final List<Figurante> lista = new ArrayList<>();
    private final Map<String, List<Point>> trajetos = new LinkedHashMap<>();
    private final List<Posto> postos = new ArrayList<>();
    private NavGrid navAtual;
    private String areaAtual;
    private CrowdDef faixaAtual;
    private int proximoId;
    /** Depuração (F3-04): quantos figurantes forçar na área atual; -1 = a faixa da hora manda. */
    private int forcado = -1;
    private boolean semearForcado;

    public Multidao(ContentDb content, World world) {
        this.content = content;
        this.world = world;
        this.rng = world.fluxos.efemero(FLUXO);
    }

    /** Os figurantes de agora, em ordem de nascimento. */
    public List<? extends FiguranteView> lista() { return lista; }

    /**
     * Depuração (F3-04, console {@code multidao N}): força N figurantes de passagem (e ninguém parado) na área atual
     * até trocar de área; N < 0 desliga.
     */
    public void forcar(int quantos) {
        forcado = quantos < 0 ? -1 : Math.min(quantos, 200);
        semearForcado = true;
    }

    /** A faixa que vale nesta hora para a área, ou null. */
    public CrowdDef faixa(String areaId, int hora) {
        CrowdDef comum = null;
        for (CrowdDef c : content.crowds().values()) {
            if (!areaId.equals(c.area()) || !c.cobre(hora)) continue;
            if (!c.especial()) comum = comum == null ? c : comum;
            else if (c.serve(world.clock.day(), tempoDeHoje(areaId))) return c;
        }
        return comum;
    }

    private String tempoArea, tempoValor;
    private int tempoDia = -1;

    /** O tempo da região hoje, sorteado uma vez por dia e área. */
    private String tempoDeHoje(String areaId) {
        int dia = world.clock.day();
        if (dia != tempoDia || !areaId.equals(tempoArea)) {
            tempoDia = dia;
            tempoArea = areaId;
            tempoValor = etrava.sim.world.Clima.tempo(etrava.sim.world.Clima.regiaoDaArea(content, areaId), world.seed, dia);
        }
        return tempoValor;
    }

    /**
     * Um passo: muda de área = esvazia e renasce distribuído; anda, remove quem chegou e repõe até a
     * quantidade da faixa da hora. {@code passo} é a distância de um tick a 1 m/s, ou seja, a duração do tick.
     */
    public void atualizar(AreaDef area, NavGrid nav, int hora, double passo) {
        boolean nova = !area.id().equals(areaAtual);
        if (nova) {
            areaAtual = area.id();
            lista.clear();
            trajetos.clear();
            postos.clear();
            faixaAtual = null;
            forcado = -1;
            semearForcado = false;
        }
        if (nav != navAtual) {
            navAtual = nav;
            trajetos.clear(); // uma ponte fechou ou abriu
        }
        CrowdDef faixa = faixa(area.id(), hora);
        if (forcado >= 0 && faixa == null) {
            for (CrowdDef c : content.crowds().values()) if (area.id().equals(c.area())) { faixa = c; break; }
        }
        long agora = world.clock.tick();
        boolean salto = Math.abs(agora - ultimoTick) > SALTO;
        ultimoTick = agora;
        boolean semear = nova || salto || semearForcado;
        if (semear) lista.clear();
        if (semear || faixa != faixaAtual) trocarPostos(area, nav, faixa);
        int quantos = forcado >= 0 ? forcado : faixa != null ? faixa.quantos() : 0;
        if (faixa != null && semear) {
            for (int i = 0; i < quantos; i++) nascer(area, nav, faixa, rng.nextDouble());
            for (Posto p : postos) ocupar(area, nav, faixa, p, true);
        }
        semearForcado = false;
        andar(area, nav, faixa, passo);
        if (faixa == null) return;
        int passando = 0;
        for (Figurante f : lista) if (f.posto == null) passando++;
        if (passando < quantos && rng.chance(CHANCE_DE_NASCER)) nascer(area, nav, faixa, -1);
        for (Posto p : postos) {
            if (p.ocupado) continue;
            p.vago -= passo;
            if (p.vago <= 0) ocupar(area, nav, faixa, p, false);
        }
    }

    // ---------------------------------------------------------------- quem fica

    /** Mudou a faixa da hora: quem estava parado vai embora e os lugares passam a ser os da faixa nova. */
    private void trocarPostos(AreaDef area, NavGrid nav, CrowdDef faixa) {
        CrowdDef antes = faixaAtual;
        faixaAtual = faixa;
        for (int i = lista.size() - 1; i >= 0; i--)
            if (lista.get(i).posto != null) irEmbora(area, nav, faixa != null ? faixa : antes, lista.get(i));
        postos.clear();
        if (faixa == null || forcado >= 0) return;
        for (CrowdDef.Parada g : faixa.paradaList()) {
            Point c = area.spots().get(g.ponto()), alvo = g.olhar() == null ? null : area.spots().get(g.olhar());
            if (c == null) continue;
            double frente = alvo == null ? 0 : Math.atan2(alvo.y() - c.y(), alvo.x() - c.x());
            for (int i = 0; i < g.quantos(); i++) {
                double x = c.x(), y = c.y(), dir = frente, d = g.distancia();
                switch (g.modo()) {
                    case "fila" -> {
                        x -= Math.cos(frente) * d * i;
                        y -= Math.sin(frente) * d * i;
                    }
                    case "fileira" -> {
                        double lado = (i - (g.quantos() - 1) / 2.0) * d;
                        x += -Math.sin(frente) * lado;
                        y += Math.cos(frente) * lado;
                    }
                    default -> {
                        if (g.quantos() > 1) {
                            double a = 0.6 + Math.PI * 2 * i / g.quantos();
                            x += Math.cos(a) * d;
                            y += Math.sin(a) * d;
                            dir = a + Math.PI;
                        } else if (alvo == null) dir = Double.NaN;
                    }
                }
                Point p = livre(nav, new Point(x, y));
                if (Double.isNaN(dir)) dir = paraOObjeto(nav, p.x(), p.y(), Math.PI / 2);
                Posto posto = new Posto(p.x(), p.y(), dir, g);
                posto.vago = 20 * rng.nextDouble();
                postos.add(posto);
            }
        }
    }

    private void ocupar(AreaDef area, NavGrid nav, CrowdDef faixa, Posto p, boolean jaLa) {
        List<String> looks = p.grupo.aparencias() != null && !p.grupo.aparencias().isEmpty() ? p.grupo.aparencias()
                : faixa.aparenciaList();
        if (looks.isEmpty()) return;
        Figurante f = new Figurante("fig_" + proximoId++, looks.get(rng.nextInt(looks.size())));
        f.velocidade = (0.8 + 0.4 * rng.nextDouble()) * VELOCIDADE_BASE;
        f.posto = p;
        p.ocupado = true;
        if (jaLa) {
            f.x = p.x;
            f.y = p.y;
            assumir(f);
            f.fica *= rng.nextDouble();
        } else {
            Point de = saida(area, nav, faixa);
            if (de == null) return;
            f.x = de.x();
            f.y = de.y();
            caminhar(nav, f, new Point(p.x, p.y));
            if (f.caminho.isEmpty()) assumir(f);
        }
        lista.add(f);
    }

    private void assumir(Figurante f) {
        f.noPosto = true;
        f.direcao = f.posto.direcao;
        f.fica = 60 + 120 * rng.nextDouble();
    }

    private void irEmbora(AreaDef area, NavGrid nav, CrowdDef faixa, Figurante f) {
        f.posto.ocupado = false;
        f.posto.vago = 6 + 30 * rng.nextDouble();
        f.posto = null;
        f.noPosto = false;
        f.pausa = 0;
        f.caminho.clear();
        Point para = faixa == null ? null : saida(area, nav, faixa);
        if (para != null) caminhar(nav, f, para);
        if (f.caminho.isEmpty()) lista.remove(f);
    }

    private Point saida(AreaDef area, NavGrid nav, CrowdDef faixa) {
        List<String> s = faixa.saidaList();
        Point p = s.isEmpty() ? null : area.spots().get(s.get(rng.nextInt(s.size())));
        return p == null ? null : livre(nav, p);
    }

    private void caminhar(NavGrid nav, Figurante f, Point para) {
        List<Point> base = new ArrayList<>();
        base.add(new Point(f.x, f.y));
        base.addAll(Pathfinder.findPath(nav, f.x, f.y, para.x(), para.y()));
        if (base.size() < 2) return;
        List<Point> t = aoLado(nav, base, desvio());
        for (int i = 1; i < t.size(); i++) f.caminho.addLast(new Passo(t.get(i).x(), t.get(i).y(), 0));
        virar(f);
    }

    // ---------------------------------------------------------------- quem passa

    private void andar(AreaDef area, NavGrid nav, CrowdDef faixa, double passo) {
        for (int i = lista.size() - 1; i >= 0; i--) {
            Figurante f = lista.get(i);
            if (f.noPosto) {
                f.fica -= passo;
                if (f.fica <= 0) irEmbora(area, nav, faixa, f);
                continue;
            }
            if (f.pausa > 0) {
                f.pausa -= passo;
                if (f.pausa <= 0) virar(f);
                continue;
            }
            double resta = passo * f.velocidade;
            while (resta > 0 && f.pausa <= 0 && !f.caminho.isEmpty()) {
                Passo alvo = f.caminho.peekFirst();
                double dx = alvo.x() - f.x, dy = alvo.y() - f.y;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist > 1e-9) f.direcao = Math.atan2(dy, dx);
                if (dist <= resta) {
                    f.x = alvo.x();
                    f.y = alvo.y();
                    resta -= dist;
                    f.caminho.pollFirst();
                    if (alvo.pausa() > 0 && !f.caminho.isEmpty()) {
                        f.pausa = alvo.pausa();
                        f.direcao = paraOObjeto(nav, f.x, f.y, f.direcao);
                    }
                } else {
                    f.x += dx / dist * resta;
                    f.y += dy / dist * resta;
                    resta = 0;
                }
            }
            if (!f.caminho.isEmpty()) continue;
            if (f.posto != null) assumir(f);
            else lista.remove(i); // chegou: some
        }
    }

    private static void virar(Figurante f) {
        Passo alvo = f.caminho.peekFirst();
        if (alvo != null) f.direcao = Math.atan2(alvo.y() - f.y, alvo.x() - f.x);
    }

    /** @param fracao -1 = na ponta da rota; 0 a 1 = essa fração do caminho já andada */
    private void nascer(AreaDef area, NavGrid nav, CrowdDef faixa, double fracao) {
        List<List<String>> rotas = faixa.rotaList();
        List<String> aparencias = faixa.aparenciaList();
        if (rotas.isEmpty() || aparencias.isEmpty()) return;
        List<String> rota = new ArrayList<>(rotas.get(rng.nextInt(rotas.size())));
        if (rng.chance(0.5)) java.util.Collections.reverse(rota);
        String aparencia = aparencias.get(rng.nextInt(aparencias.size()));
        double velocidade = 0.8 + 0.4 * rng.nextDouble(), desvio = desvio();
        if (rota.size() < 2) return;
        List<Passo> passos = new ArrayList<>();
        for (int k = 1; k < rota.size(); k++) {
            List<Point> trecho = trajeto(area, nav, rota.get(k - 1), rota.get(k));
            if (trecho.size() < 2) return;
            trecho = aoLado(nav, trecho, desvio);
            if (k == 1) passos.add(new Passo(trecho.get(0).x(), trecho.get(0).y(), 0));
            for (int i = 1; i < trecho.size(); i++) {
                boolean parada = i == trecho.size() - 1 && k < rota.size() - 1 && rng.chance(CHANCE_DE_PARAR);
                passos.add(new Passo(trecho.get(i).x(), trecho.get(i).y(), parada ? 4 + 10 * rng.nextDouble() : 0));
            }
        }

        Figurante f = new Figurante("fig_" + proximoId++, aparencia);
        f.velocidade = velocidade * VELOCIDADE_BASE;
        f.x = passos.get(0).x();
        f.y = passos.get(0).y();
        int proximo = 1;
        if (fracao > 0) {
            double total = 0;
            for (int i = 1; i < passos.size(); i++) total += distancia(passos.get(i - 1), passos.get(i));
            double resta = total * fracao;
            while (proximo < passos.size()) {
                Passo a = passos.get(proximo - 1), b = passos.get(proximo);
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
        for (int i = proximo; i < passos.size(); i++) f.caminho.addLast(passos.get(i));
        if (f.caminho.isEmpty()) return;
        virar(f);
        lista.add(f);
    }

    private double desvio() { return (rng.nextDouble() * 2 - 1) * DESVIO_MAXIMO; }

    /** O mesmo caminho andado {@code desvio} metros para o lado, menos nas pontas; onde não cabe, chega mais perto do meio. */
    private static List<Point> aoLado(NavGrid nav, List<Point> base, double desvio) {
        List<Point> denso = new ArrayList<>();
        denso.add(base.get(0));
        for (int i = 1; i < base.size(); i++) {
            Point a = base.get(i - 1), b = base.get(i);
            int n = Math.max(1, (int) Math.ceil(distancia(a, b) / 3));
            for (int k = 1; k <= n; k++)
                denso.add(new Point(a.x() + (b.x() - a.x()) * k / n, a.y() + (b.y() - a.y()) * k / n));
        }
        List<Point> r = new ArrayList<>();
        r.add(denso.get(0));
        for (int i = 1; i < denso.size() - 1; i++) {
            Point a = denso.get(i - 1), p = denso.get(i), b = denso.get(i + 1), antes = r.get(i - 1), escolhido = null;
            double len = Math.max(1e-6, distancia(a, b)), nx = -(b.y() - a.y()) / len, ny = (b.x() - a.x()) / len;
            for (double k = 1; k > 0.2 && escolhido == null; k -= 0.35) {
                Point q = new Point(p.x() + nx * desvio * k, p.y() + ny * desvio * k);
                if (reto(nav, antes, q) && reto(nav, q, b)) escolhido = q;
            }
            if (escolhido == null) {
                if (!reto(nav, antes, p)) return base; // não dá para voltar ao meio daqui: vai pelo caminho central
                escolhido = p;
            }
            r.add(escolhido);
        }
        Point fim = denso.get(denso.size() - 1);
        if (!reto(nav, r.get(r.size() - 1), fim)) return base;
        r.add(fim);
        return r;
    }

    /** Folga do corpo, em metros: sem ela a linha raspa a quina de uma parede. */
    private static final double[][] FOLGA = {{0.12, 0.12}, {0.12, -0.12}, {-0.12, 0.12}, {-0.12, -0.12}};

    /** Dá para ir em linha reta de um ponto a outro sem encostar em célula bloqueada? */
    private static boolean reto(NavGrid nav, Point a, Point b) {
        int n = Math.max(1, (int) Math.ceil(distancia(a, b) / 0.1));
        for (int i = 0; i <= n; i++)
            for (double[] f : FOLGA)
                if (nav.isBlockedAt(a.x() + (b.x() - a.x()) * i / n + f[0], a.y() + (b.y() - a.y()) * i / n + f[1])) return false;
        return true;
    }

    /** De frente para o que houver encostado (uma banca, uma parede); sem nada perto, {@code senao}. */
    private static double paraOObjeto(NavGrid nav, double x, double y, double senao) {
        for (double r = 0.6; r <= 1.4; r += 0.4)
            for (double a : new double[] {-Math.PI / 2, Math.PI, Math.PI / 2, 0})
                if (nav.isBlockedAt(x + Math.cos(a) * r, y + Math.sin(a) * r)) return a;
        return senao;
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

    private static double distancia(Passo a, Passo b) { return Math.hypot(b.x() - a.x(), b.y() - a.y()); }

    private static double distancia(Point a, Point b) {
        return Math.hypot(b.x() - a.x(), b.y() - a.y());
    }
}
