package etrava.client.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.client.render.SceneRenderer.ActorDraw;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiPredicate;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bichos de terreiro, de rua e de pasto (D-215, {@code assets/config/fauna.yaml}): ciscam, passeiam, correm de quem
 * chega, levantam voo, dormem à noite. Pura apresentação, como a {@code Ambiente}: nada entra no save nem mexe na
 * simulação, e a semente é fixa por área. Um grupo pode depender do estágio de um arco (o cachorro que Celi adota).
 */
public final class Fauna {
    private static final Logger LOG = LoggerFactory.getLogger(Fauna.class);
    /** Ids na lista de desenhos; não são gente: o mouse passa por eles. */
    public static final String PREFIXO = "bicho_";

    public static boolean ehBicho(String id) {
        return id != null && id.startsWith(PREFIXO);
    }

    /** Uma linha do arquivo. {@code estagios} vazio = sempre; {@code parado}: o que faz entre um passeio e outro. */
    record Grupo(String area, List<String> especies, int quantos, String ponto, double[] em, double raio, double de,
            double ate, boolean dorme, double foge, boolean voa, boolean manso, boolean ninhada, List<String> parado,
            double passo, float sombra, double alto, String arco, List<String> estagios) {
        boolean ativo(double hora) {
            return de <= ate ? hora >= de && hora < ate : hora >= de || hora < ate;
        }
    }

    private enum Estado { PARADO, ANDANDO, FUGINDO, VOANDO, LONGE }

    static final class Bicho {
        final Grupo g;
        final ActorDraw d = new ActorDraw();
        final Bicho lider;
        double x, y, casaX, casaY, alvoX, alvoY, dir, andou, alt;
        float espera;
        Estado estado = Estado.PARADO;
        String anim = "parado";

        Bicho(Grupo g, Bicho lider) {
            this.g = g;
            this.lider = lider;
        }

        boolean visivel() { return estado != Estado.LONGE; }
        boolean voando() { return estado == Estado.VOANDO; }
        boolean fugindo() { return estado == Estado.FUGINDO; }
    }

    private static final double CORRIDA = 3.0, VOO = 4.2, TETO_DO_VOO = 7.0;
    private final List<Grupo> grupos;
    private final List<Bicho> bichos = new ArrayList<>();
    private Random rnd = new Random(1);
    private String area;

    Fauna(List<Grupo> grupos) {
        this.grupos = grupos;
    }

    public static Fauna carregar(Path assetsDir) {
        List<Grupo> l = new ArrayList<>();
        Path f = assetsDir.resolve("config/fauna.yaml");
        if (Files.exists(f)) {
            try {
                for (JsonNode n : new ObjectMapper(new YAMLFactory()).readTree(f.toFile()).path("grupos")) l.add(ler(n));
            } catch (Exception e) {
                LOG.warn("fauna.yaml ilegível ({}): sem bichos", e.getMessage());
                l.clear();
            }
        }
        return new Fauna(l);
    }

    private static Grupo ler(JsonNode n) {
        JsonNode em = n.path("em"), q = n.path("quando");
        List<String> parado = textos(n.path("parado"));
        return new Grupo(n.path("area").asText(), textos(n.path("especies")), n.path("quantos").asInt(1),
                n.path("ponto").asText(null), em.isArray() ? new double[] {em.get(0).asDouble(), em.get(1).asDouble()} : null,
                n.path("raio").asDouble(3), n.path("de").asDouble(0), n.path("ate").asDouble(24),
                n.path("dorme").asBoolean(false), n.path("foge").asDouble(0), n.path("voa").asBoolean(false),
                n.path("manso").asBoolean(false), n.path("ninhada").asBoolean(false),
                parado.isEmpty() ? List.of("parado") : parado, n.path("passo").asDouble(0.6),
                (float) n.path("sombra").asDouble(0.5), n.path("alto").asDouble(0), q.path("arco").asText(null), textos(q.path("estagio")));
    }

    private static List<String> textos(JsonNode n) {
        List<String> l = new ArrayList<>();
        n.forEach(e -> l.add(e.asText()));
        return l;
    }

    List<Grupo> grupos() { return grupos; }
    List<Bicho> bichos() { return bichos; }

    /** Monta os bichos da área; o centro de cada grupo é um ponto do mapa ou uma coordenada. */
    void entrar(String areaId, double hora, Function<String, double[]> pontos, BiPredicate<Double, Double> livre) {
        area = areaId;
        rnd = new Random(areaId.hashCode());
        bichos.clear();
        for (Grupo g : grupos) {
            if (!g.area().equals(areaId)) continue;
            double[] c = g.em() != null ? g.em() : pontos.apply(g.ponto());
            if (c == null) {
                LOG.warn("fauna.yaml: ponto '{}' não existe em {}", g.ponto(), areaId);
                continue;
            }
            Bicho primeiro = null;
            for (int i = 0; i < g.quantos(); i++) {
                Bicho b = new Bicho(g, g.ninhada() ? primeiro : null);
                double[] p = g.alto() > 0 ? c : sortear(c[0], c[1], g.raio(), livre);
                if (p == null) continue;     // sem chão livre ali
                if (primeiro == null) primeiro = b;
                b.x = p[0];
                b.y = p[1];
                b.casaX = c[0];
                b.casaY = c[1];
                b.dir = rnd.nextInt(8) * Math.PI / 4;
                b.espera = rnd.nextFloat() * 5;
                b.anim = g.parado().get(rnd.nextInt(g.parado().size()));
                b.alt = g.alto();
                if (g.voa() && !g.ativo(hora)) b.estado = Estado.LONGE;
                b.d.id = PREFIXO + bichos.size();
                b.d.sprite = g.especies().get(i % g.especies().size());
                b.d.sombra = g.sombra();
                bichos.add(b);
            }
        }
    }

    private double[] sortear(double cx, double cy, double raio, BiPredicate<Double, Double> livre) {
        for (int t = 0; t < 24; t++) {
            double a = rnd.nextDouble() * 2 * Math.PI, r = raio * Math.sqrt(rnd.nextDouble());
            double x = cx + r * Math.cos(a), y = cy + r * Math.sin(a);
            if (livre.test(x, y)) return new double[] {x, y};
        }
        return null;
    }

    /** O arco do grupo está num dos estágios pedidos? Sem arco, sempre. */
    private static boolean naHistoria(Grupo g, Map<String, String> estagios) {
        return g.arco() == null || g.estagios().contains(estagios.get(g.arco()));
    }

    /**
     * Um quadro. {@code dt} em segundos de jogo (0 com o mundo parado).
     *
     * @param estagios arco → estágio atual
     */
    void atualizar(String areaId, double dt, double hora, double jx, double jy, Map<String, String> estagios,
            Function<String, double[]> pontos, BiPredicate<Double, Double> livre) {
        if (!areaId.equals(area)) entrar(areaId, hora, pontos, livre);
        for (Bicho b : bichos) {
            if (dt > 0) passo(b, dt, hora, jx, jy, livre);
            boolean dia = b.g.ativo(hora);
            ActorDraw d = b.d;
            d.oculto = !b.visivel() || !naHistoria(b.g, estagios) || !dia && !b.g.dorme() && !b.g.voa();
            d.x = b.x;
            d.y = b.y;
            d.facing = b.dir;
            d.travel = b.andou;
            d.altura = b.alt;
            d.moving = b.estado == Estado.ANDANDO || b.estado == Estado.FUGINDO;
            d.speed = b.estado == Estado.FUGINDO ? CORRIDA : d.moving ? b.g.passo() : 0;
            d.animFixa = b.voando() ? "voar" : !dia && b.g.dorme() ? "deitado" : b.anim;
        }
    }

    private void passo(Bicho b, double dt, double hora, double jx, double jy, BiPredicate<Double, Double> livre) {
        Grupo g = b.g;
        double dist = Math.hypot(b.x - jx, b.y - jy);
        b.espera -= (float) dt;
        switch (b.estado) {
            case LONGE -> {      // foi embora voando: volta quando o lugar sossega
                if (b.espera > 0 || !g.ativo(hora) || Math.hypot(b.casaX - jx, b.casaY - jy) < g.foge() + g.raio() + 2) return;
                double[] p = sortear(b.casaX, b.casaY, g.raio(), livre);
                if (p == null) return;
                b.alvoX = p[0];
                b.alvoY = p[1];
                b.dir = rnd.nextInt(8) * Math.PI / 4;
                b.alt = TETO_DO_VOO;
                double volta = b.alt / 2.2 * VOO;
                b.x = p[0] - volta * Math.cos(b.dir);
                b.y = p[1] - volta * Math.sin(b.dir);
                b.estado = Estado.VOANDO;
                b.espera = -1;   // negativo: descendo
            }
            case VOANDO -> {
                if (b.espera >= 0 || b.alvoX == Double.MAX_VALUE) {      // subindo
                    b.x += Math.cos(b.dir) * VOO * dt;
                    b.y += Math.sin(b.dir) * VOO * dt;
                    b.alt += 2.6 * dt;
                    if (b.alt >= TETO_DO_VOO) {
                        b.estado = Estado.LONGE;
                        b.espera = 12 + rnd.nextFloat() * 20;
                    }
                } else {
                    double falta = Math.hypot(b.alvoX - b.x, b.alvoY - b.y), v = VOO * dt;
                    b.alt = Math.max(0, falta / VOO * 2.2);
                    if (falta <= v) {
                        b.x = b.alvoX;
                        b.y = b.alvoY;
                        b.alt = 0;
                        parar(b);
                    } else {
                        b.x += (b.alvoX - b.x) / falta * v;
                        b.y += (b.alvoY - b.y) / falta * v;
                    }
                }
            }
            case PARADO, ANDANDO, FUGINDO -> {
                if (!g.ativo(hora) && g.voa()) {   // anoiteceu: vai embora para o poleiro
                    fugir(b, b.x + rnd.nextDouble() - 0.5, b.y + rnd.nextDouble() - 0.5, livre);
                    return;
                }
                if (g.alto() > 0) {          // no telhado: fica lá, só muda de pose
                    if (b.espera <= 0) parar(b);
                    return;
                }
                if (!g.ativo(hora)) {        // dormindo: só acorda de dia
                    b.estado = Estado.PARADO;
                    return;
                }
                if (g.foge() > 0 && dist < g.foge() && b.estado != Estado.FUGINDO) {
                    fugir(b, jx, jy, livre);
                    return;
                }
                if (b.estado == Estado.PARADO) {
                    if (b.espera <= 0) escolher(b, dist, jx, jy, livre);
                    return;
                }
                if (g.manso() && dist < 1.1 && b.estado == Estado.ANDANDO) {   // chegou perto de quem veio ver
                    b.dir = Math.atan2(jy - b.y, jx - b.x);
                    parar(b);
                    return;
                }
                double v = (b.estado == Estado.FUGINDO ? CORRIDA : g.passo()) * dt;
                double falta = Math.hypot(b.alvoX - b.x, b.alvoY - b.y);
                double nx = falta <= v ? b.alvoX : b.x + (b.alvoX - b.x) / falta * v;
                double ny = falta <= v ? b.alvoY : b.y + (b.alvoY - b.y) / falta * v;
                if (!livre.test(nx, ny)) {
                    parar(b);
                    return;
                }
                b.andou += Math.min(v, falta);
                b.x = nx;
                b.y = ny;
                if (falta <= v) parar(b);
            }
        }
    }

    private void parar(Bicho b) {
        b.estado = Estado.PARADO;
        b.espera = 1.5f + rnd.nextFloat() * (b.lider != null ? 2 : 7);
        b.anim = b.g.parado().get(rnd.nextInt(b.g.parado().size()));
    }

    /** O próximo passeio: perto de casa, atrás do líder da ninhada ou, se é manso, até o jogador. */
    private void escolher(Bicho b, double dist, double jx, double jy, BiPredicate<Double, Double> livre) {
        double cx = b.casaX, cy = b.casaY, raio = b.g.raio();
        if (b.lider != null) {
            cx = b.lider.x;
            cy = b.lider.y;
            raio = 0.9;
        } else if (b.g.manso() && dist < 5 && dist > 1.4 && Math.hypot(jx - cx, jy - cy) < raio + 4 && rnd.nextInt(3) > 0) {
            cx = jx;
            cy = jy;
            raio = 0.9;
        }
        double[] p = sortear(cx, cy, raio, livre);
        if (p == null || !caminho(b, p[0], p[1], livre)) {
            b.espera = 1;
            return;
        }
        b.estado = Estado.ANDANDO;
    }

    private void fugir(Bicho b, double jx, double jy, BiPredicate<Double, Double> livre) {
        double a = Math.atan2(b.y - jy, b.x - jx) + (rnd.nextDouble() - 0.5) * 0.8;
        if (b.g.voa()) {
            b.dir = a;
            b.estado = Estado.VOANDO;
            b.espera = 0;
            b.alvoX = Double.MAX_VALUE;
            return;
        }
        for (double desvio : new double[] {0, 0.6, -0.6, 1.2, -1.2, 1.9, -1.9}) {   // para longe, contornando o que houver
            double r = 2.2 + rnd.nextDouble() * 1.4;
            if (caminho(b, b.x + r * Math.cos(a + desvio), b.y + r * Math.sin(a + desvio), livre)) {
                b.estado = Estado.FUGINDO;
                return;
            }
        }
        parar(b);     // encurralado: fica
        b.espera = 0.5f;
    }

    /** Reta livre até o ponto (passos de 25 cm)? Se for, vira o alvo. */
    private static boolean caminho(Bicho b, double x, double y, BiPredicate<Double, Double> livre) {
        double d = Math.hypot(x - b.x, y - b.y);
        int n = (int) Math.ceil(d / 0.25);
        for (int i = 1; i <= n; i++) if (!livre.test(b.x + (x - b.x) * i / n, b.y + (y - b.y) * i / n)) return false;
        b.alvoX = x;
        b.alvoY = y;
        if (d > 0.01) b.dir = Math.atan2(y - b.y, x - b.x);
        return true;
    }
}
