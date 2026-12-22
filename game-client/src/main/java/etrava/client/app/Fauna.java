package etrava.client.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.client.render.SceneRenderer.ActorDraw;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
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
            double passo, float sombra, double alto, String carinho, boolean manca,
            String arco, List<String> estagios, boolean chuvaSome) {
        boolean ativo(double hora) {
            return de <= ate ? hora >= de && hora < ate : hora >= de || hora < ate;
        }
    }

    /** A voz de uma espécie: o som e de quanto em quanto tempo (s, em média) cada bicho a solta; de manhã cedo pode ser mais. */
    record Voz(String som, double cada, double manha) {}

    /** Um som pedido neste quadro, já com o volume da distância. */
    public record Som(String id, float volume, float tom) {}

    private enum Estado { PARADO, ANDANDO, FUGINDO, VOANDO, LONGE }

    static final class Bicho {
        final Grupo g;
        final ActorDraw d = new ActorDraw();
        final Bicho lider;
        double x, y, casaX, casaY, alvoX, alvoY, dir, andou, alt;
        float espera;
        Estado estado = Estado.PARADO;
        String anim = "parado";
        double voz;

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
    /** Os sons têm sorteio próprio: não mudam por onde o bicho anda. */
    private final Random rndSom = new Random();
    final Map<String, Voz> vozes = new HashMap<>();
    private final List<Som> sons = new ArrayList<>();
    private final Map<String, Double> descanso = new HashMap<>();
    private double agora;
    private String area;

    Fauna(List<Grupo> grupos) {
        this.grupos = grupos;
    }

    public static Fauna carregar(Path assetsDir) {
        List<Grupo> l = new ArrayList<>();
        Map<String, Voz> vozes = new HashMap<>();
        Path f = assetsDir.resolve("config/fauna.yaml");
        if (Files.exists(f)) {
            try {
                JsonNode raiz = new ObjectMapper(new YAMLFactory()).readTree(f.toFile());
                for (JsonNode n : raiz.path("grupos")) l.add(ler(n));
                raiz.path("vozes").properties().forEach(e -> vozes.put(e.getKey(), new Voz(e.getValue().path("som").asText(),
                        e.getValue().path("cada").asDouble(60), e.getValue().path("manha").asDouble(e.getValue().path("cada").asDouble(60)))));
            } catch (Exception e) {
                LOG.warn("fauna.yaml ilegível ({}): sem bichos", e.getMessage());
                l.clear();
            }
        }
        Fauna fauna = new Fauna(l);
        fauna.vozes.putAll(vozes);
        return fauna;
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
                (float) n.path("sombra").asDouble(0.5), n.path("alto").asDouble(0), n.path("carinho").asText(null),
                n.path("manca").asBoolean(false), q.path("arco").asText(null), textos(q.path("estagio")), "some".equals(n.path("chuva").asText()));
    }

    private static List<String> textos(JsonNode n) {
        List<String> l = new ArrayList<>();
        n.forEach(e -> l.add(e.asText()));
        return l;
    }

    /** D-222: chove forte na área: quem voa vai para o poleiro, quem tem onde se deitar se encolhe. */
    boolean chove;

    private boolean acordado(Grupo g, double hora) {
        return g.ativo(hora) && !(chove && (g.voa() || g.dorme()));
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
                if (g.voa() && !acordado(g, hora)) b.estado = Estado.LONGE;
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
        agora += dt;
        for (Bicho b : bichos) {
            boolean dia = acordado(b.g, hora);
            if (dt > 0) {
                boolean voava = b.voando(), corria = b.fugindo();
                passo(b, dt, hora, jx, jy, livre);
                if (dia && b.visivel() && naHistoria(b.g, estagios)) falar(b, dt, hora, jx, jy, voava, corria);
            }
            ActorDraw d = b.d;
            d.oculto = chove && b.g.chuvaSome() || !b.visivel() || !naHistoria(b.g, estagios) || !dia && !b.g.dorme() && !b.g.voa();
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
                if (b.espera > 0 || !acordado(g, hora) || Math.hypot(b.casaX - jx, b.casaY - jy) < g.foge() + g.raio() + 2) return;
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
                if (!acordado(g, hora) && g.voa()) {   // anoiteceu: vai embora para o poleiro
                    fugir(b, b.x + rnd.nextDouble() - 0.5, b.y + rnd.nextDouble() - 0.5, livre);
                    return;
                }
                if (g.alto() > 0) {          // no telhado: fica lá, só muda de pose
                    if (b.espera <= 0) parar(b);
                    return;
                }
                if (!acordado(g, hora)) {        // dormindo: só acorda de dia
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
                if (g.manca()) v *= 0.45 + 0.55 * Math.abs(Math.sin(b.andou * Math.PI / 0.42));   // uma pata não firma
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

    /** Voz de tempos em tempos, susto ao correr, asas ao levantar voo. */
    private void falar(Bicho b, double dt, double hora, double jx, double jy, boolean voava, boolean corria) {
        double dist = Math.hypot(b.x - jx, b.y - jy);
        Voz v = vozes.get(b.d.sprite);
        if (b.voando() && !voava) pedir("sfx.bicho.asas", dist, 1.7f);
        if (v == null) return;
        if (b.fugindo() && !corria && rndSom.nextInt(3) > 0) pedir(v.som(), dist, 1.1f);
        double cada = hora >= 5 && hora < 8 ? v.manha() : v.cada();
        if (b.voz <= 0) b.voz = cada * (0.3 + 1.2 * rndSom.nextDouble());   // a primeira vez também espera
        b.voz -= dt;
        if (b.voz <= 0) pedir(v.som(), dist, 1f);
    }

    /** Ouve-se até 14 m; o mesmo som não se empilha (um bando que levanta voo são duas ou três batidas, não sete). */
    private void pedir(String som, double dist, float tom) {
        float vol = 0.5f * (float) Math.pow(Math.max(0, 1 - dist / 14), 1.4);
        if (vol < 0.02f || agora - descanso.getOrDefault(som, -9.0) < 0.22) return;
        descanso.put(som, agora);
        sons.add(new Som(som, vol, tom));
    }

    /** Os sons pedidos desde a última chamada. */
    public List<Som> colherSons() {
        List<Som> l = List.copyOf(sons);
        sons.clear();
        return l;
    }

    private Bicho achar(String id) {
        for (Bicho b : bichos) if (b.d.id.equals(id)) return b;
        return null;
    }

    /** O tipo de carinho que este bicho aceita ({@code gato}, {@code cao}), ou null. */
    public String carinho(String id) {
        Bicho b = achar(id);
        return b == null || b.d.oculto ? null : b.g.carinho();
    }

    /** Alguém vem vindo por causa dele: senta e espera olhando. */
    public void esperar(String id, double jx, double jy) {
        Bicho b = achar(id);
        if (b == null) return;
        parar(b);
        b.espera = 6;
        b.anim = "sentado";
        b.dir = Math.atan2(jy - b.y, jx - b.x);
    }

    /** Recebe o carinho: senta e responde no jeito dele. */
    public void acariciar(String id, double jx, double jy) {
        Bicho b = achar(id);
        if (b == null) return;
        esperar(id, jx, jy);
        sons.add(new Som("gato".equals(b.g.carinho()) ? "sfx.bicho.ronrom" : "sfx.bicho.cao", 0.5f, 1f));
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
