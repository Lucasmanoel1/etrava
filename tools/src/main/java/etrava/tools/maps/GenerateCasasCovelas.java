package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.sim.content.AreaDef;
import etrava.sim.nav.Pathfinder.Point;
import etrava.sim.content.PropDef;
import etrava.sim.content.PropPlacement;
import etrava.sim.content.TiledMapLoader;
import etrava.sim.nav.Pathfinder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * D-243: os interiores das nove casas de Covelas (docs/expansao/demo/COVELAS-CASAS.md). Cada casa conta quem mora
 * nela: do que vive, o que falta e o que esconde de visita. {@code gradlew :tools:generateCasasCovelas} sobrescreve
 * {@code vila_casa_*.tmj} e falha se algum ponto não tiver folga ou não se alcançar a pé.
 * Porta na parede norte; o quarto (parte reservada de casas.yaml) fica ao sul, mais perto da câmera.
 */
public final class GenerateCasasCovelas {
    /** Meio lado do quadrado livre em volta de cada ponto: um tile. */
    private static final double FOLGA = 0.5;

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args.length > 0 ? args[0] : "content/areas");
        Map<String, PropDef> moveis = lerProps(dir.toAbsolutePath().getParent());
        Map<String, MapBuilder> casas = new java.util.LinkedHashMap<>();
        casas.put("doran", doran());
        casas.put("anselmo", anselmo());
        casas.put("lauro", lauro());
        casas.put("ciro", ciro());
        casas.put("firmino", firmino());
        casas.put("gil", gil());
        casas.put("celi", celi());
        casas.put("bento", bento());
        casas.put("vazia", vazia());
        List<String> problemas = new ArrayList<>();
        for (var casa : casas.entrySet()) {
            String id = "vila_casa_" + casa.getKey();
            Path arquivo = dir.resolve(id + ".tmj");
            casa.getValue().write(arquivo);
            conferirCasa(TiledMapLoader.load(id, arquivo), moveis, problemas);
        }
        conferirVila(TiledMapLoader.load("vila", dir.resolve("vila.tmj")), moveis, casas.keySet(), problemas);
        if (!problemas.isEmpty()) throw new IllegalStateException("pontos ruins:\n  " + String.join("\n  ", problemas));
        System.out.println("Todos os pontos das casas e da vila têm folga e se alcançam a pé.");
    }

    // ---------------------------------------------------------------- conferência

    private static Map<String, PropDef> lerProps(Path conteudo) throws IOException {
        ObjectMapper yaml = new ObjectMapper(new YAMLFactory())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        List<Path> arquivos = new ArrayList<>();
        arquivos.add(conteudo.resolve("props.yaml"));
        try (Stream<Path> extra = Files.list(conteudo.resolve("props"))) {
            extra.filter(p -> p.toString().endsWith(".yaml")).sorted().forEach(arquivos::add);
        }
        Map<String, PropDef> moveis = new HashMap<>();
        for (Path arquivo : arquivos) {
            if (!Files.exists(arquivo)) continue;
            for (PropDef def : yaml.readValue(arquivo.toFile(), new TypeReference<List<PropDef>>() {}))
                moveis.put(def.id(), def);
        }
        return moveis;
    }

    /** Todo ponto com um tile livre em volta e ligado, a pé, ao ponto de chegada {@code porta}. */
    private static void conferirCasa(AreaDef area, Map<String, PropDef> moveis, List<String> problemas) {
        for (PropPlacement p : area.props())
            if (!moveis.containsKey(p.propId())) problemas.add(area.id() + ": móvel sem pegada: " + p.propId());
        Point de = area.spawns().get("porta");
        Map<String, Point> pontos = new java.util.LinkedHashMap<>(area.spots());
        area.spawns().forEach((nome, p) -> pontos.put("chegada " + nome, p));
        pontos.forEach((nome, p) -> {
            if (!folga(area, moveis, p, FOLGA)) problemas.add(area.id() + ": sem folga em " + nome);
            if (!alcanca(area, moveis, de, p)) problemas.add(area.id() + ": não se chega a " + nome);
        });
    }

    /** Na vila, a chegada e o lugar do dono do lado de fora: chão livre, alcançável a partir da porta. */
    private static void conferirVila(AreaDef vila, Map<String, PropDef> moveis, Iterable<String> casas,
            List<String> problemas) {
        for (String casa : casas) {
            Point porta = vila.spots().get("casa_" + casa);
            Point chegada = vila.spawns().get("casa_" + casa);
            Point fora = vila.spots().get("casa_" + casa + "_fora");
            if (porta == null || chegada == null || fora == null) {
                problemas.add("vila: faltam pontos de casa_" + casa + " (rodar generateRegion)");
                continue;
            }
            if (Math.hypot(fora.x() - porta.x(), fora.y() - porta.y()) < 1.8) problemas.add("vila: casa_" + casa + "_fora perto demais da porta");
            for (Point p : new Point[] {chegada, fora}) {
                if (!folga(vila, moveis, p, 0.45)) problemas.add("vila: casa_" + casa + " sem folga em " + p);
                if (!alcanca(vila, moveis, porta, p)) problemas.add("vila: casa_" + casa + " não se chega a " + p);
            }
        }
    }

    private static boolean folga(AreaDef area, Map<String, PropDef> moveis, Point p, double meio) {
        for (int y = (int) Math.floor(p.y() - meio + 1e-9); y <= (int) Math.floor(p.y() + meio - 1e-9); y++)
            for (int x = (int) Math.floor(p.x() - meio + 1e-9); x <= (int) Math.floor(p.x() + meio - 1e-9); x++)
                if (x < 0 || y < 0 || x >= area.width() || y >= area.height() || area.collision()[y * area.width() + x])
                    return false;
        for (PropPlacement q : area.props()) {
            PropDef def = moveis.get(q.propId());
            if (def == null || !def.bloqueiaEm(null)) continue;
            if (Math.abs(q.x() - p.x()) < def.width() / 2 + meio - 1e-9
                    && Math.abs(q.y() - p.y()) < def.depth() / 2 + meio - 1e-9) return false;
        }
        return true;
    }

    private static boolean alcanca(AreaDef area, Map<String, PropDef> moveis, Point de, Point ate) {
        var nav = area.buildNavGrid(moveis);
        var caminho = Pathfinder.findPath(nav, de.x(), de.y(), ate.x(), ate.y());
        return !caminho.isEmpty() && Math.hypot(caminho.getLast().x() - ate.x(), caminho.getLast().y() - ate.y()) < 0.3;
    }

    // ---------------------------------------------------------------- as casas

    /** Parede de {@code n} metros: lisa, com a porta (-1: sem), janelas e prateleiras nos metros dados. */
    private static String[] parede(int n, int porta, int[] janelas, int... prateleiras) {
        String[] p = new String[n];
        java.util.Arrays.fill(p, "lisa");
        for (int j : janelas) p[j] = "janela";
        for (int j : prateleiras) p[j] = "prateleira";
        if (porta >= 0) p[porta] = "porta";
        return p;
    }

    private static int[] em(int... i) { return i; }

    /** Cômodo de {@code largura} x {@code fundo} metros; o ponto e a chegada saem da porta. */
    private static MapBuilder casa(int largura, int fundo, int porta, String[] norte, String[] oeste) {
        MapBuilder m = new MapBuilder(largura + 2, fundo + 2, NONE);
        m.room(1, 1, largura + 1, fundo + 1, TABUAS, norte, oeste);
        double x = porta + 1.5;
        m.spot("porta", x, 1.5);
        m.spawn("porta", x, 2.9);
        m.spawn("jogador", x, 2.9);
        return m;
    }

    private static MapBuilder casaDePedra(int largura, int fundo, int porta, String[] norte, String[] oeste) {
        MapBuilder m = casa(largura, fundo, porta, norte, oeste);
        m.rect(1, 1, largura + 1, fundo + 1, LAJOTA);
        return m;
    }

    /**
     * Doran, 9 x 8: ferreiro sem ferro em casa. Fogo, bancada de madeira, a mesa com dois bancos (o outro é do
     * Avel) e o baú no quarto, onde ficam os brinquedos. Reservado [1, 6.4, 10, 9].
     */
    static MapBuilder doran() {
        MapBuilder m = casa(9, 8, 5, parede(9, 5, em(3)), parede(8, -1, em(4), 1));
        m.prop("lareira", 2.1, 1.55);
        m.prop("barril", 4.0, 1.5);
        m.prop("bancada", 8.6, 1.6);
        m.prop("mesa", 3.6, 4.6);
        m.prop("banco", 3.6, 5.7);
        m.prop("caixote", 9.4, 4.4);
        m.prop("caixote", 9.4, 5.5);
        m.prop("cama", 2.2, 8.3);
        m.prop("bau", 9.4, 8.4);
        m.spot("fogo", 2.1, 2.9);
        m.spot("bancada", 8.4, 2.9);
        m.spot("mesa", 5.0, 4.6);
        m.spot("cama", 4.0, 8.2);
        m.spot("bau", 8.2, 8.3);
        return m;
    }

    /**
     * Anselmo, 7 x 7: entulhada. Parede de potes etiquetados, a cadeira de balanço ao pé do fogo, sacos e caixotes
     * encostados em tudo. Reservado [1, 6, 8, 8].
     */
    static MapBuilder anselmo() {
        MapBuilder m = casa(7, 7, 2, parede(7, 2, em(), 4, 6), parede(7, -1, em(3), 1, 4, 5));
        m.prop("lareira", 1.9, 1.55);
        m.prop("vl_potes", 5.3, 1.3);
        m.prop("vl_potes", 7.2, 1.3);
        m.prop("vl_cadeira_balanco", 1.8, 3.6);
        m.prop("sacos", 7.4, 3.4);
        m.prop("caixote", 7.4, 4.5);
        m.prop("barril", 7.5, 5.5);
        m.prop("mesa", 4.8, 4.6);
        m.prop("sacos", 1.6, 5.2);
        m.prop("cama", 6.4, 7.3);
        m.prop("caixote", 1.6, 7.4);
        m.prop("barril", 2.6, 7.5);
        m.spot("potes", 5.8, 2.6);
        m.spot("cadeira", 3.0, 3.6);
        m.spot("mesa", 4.8, 3.4);
        m.spot("cama", 4.6, 7.2);
        return m;
    }

    /**
     * Lauro, 8 x 7: tudo em par, dos dois lados do mesmo eixo, e o armário com o que era dos outros.
     * Reservado [1, 5.6, 9, 8].
     */
    static MapBuilder lauro() {
        MapBuilder m = casa(8, 7, 3, parede(8, 3, em(1, 6)), parede(7, -1, em(3)));
        m.prop("lareira", 2.2, 1.55);
        m.prop("vl_armario", 7.8, 1.4);
        m.prop("banco", 2.2, 4.3);
        m.prop("mesa", 5.0, 4.3);
        m.prop("banco", 7.8, 4.3);
        m.prop("bau", 1.6, 7.4);
        m.prop("cama", 5.0, 7.3);
        m.prop("bau", 8.4, 7.4);
        m.spot("armario", 7.8, 2.7);
        m.spot("mesa", 6.3, 3.4);
        m.spot("cama", 5.0, 6.2);
        m.spot("bau", 2.7, 6.9);
        return m;
    }

    /**
     * Ciro, 7 x 6: o que sobrou depois das apostas. Fogo, bancada, um barril aparando a goteira no meio de um chão
     * vazio, mesa e cama. Reservado [1, 5, 8, 7].
     */
    static MapBuilder ciro() {
        MapBuilder m = casaDePedra(7, 6, 4, parede(7, 4, em(2)), parede(6, -1, em()));
        m.prop("lareira", 2.0, 1.55);
        m.prop("bancada", 7.0, 1.6);
        m.prop("barril", 1.5, 3.9);
        m.prop("mesa", 6.2, 4.2);
        m.prop("cama", 2.2, 6.4);
        m.spot("goteira", 2.5, 3.9);
        m.spot("bancada", 6.8, 2.9);
        m.spot("mesa", 4.9, 4.2);
        m.spot("cama", 4.0, 6.2);
        return m;
    }

    /**
     * Firmino, 7 x 8: a casa do coveiro é a mais viva. Flores penduradas, mesa posta e comprida, as pás limpas e em
     * ordem; no quarto, o caixote comprido e os sacos que cobrem a lápide. Reservado [1, 6.4, 8, 9].
     */
    static MapBuilder firmino() {
        MapBuilder m = casaDePedra(7, 8, 1, parede(7, 1, em(3, 6)), parede(8, -1, em(2, 4), 6));
        m.prop("lareira", 4.6, 1.55);
        m.prop("vl_ferramentas", 6.9, 1.3);
        m.prop("ervas", 1.7, 4.0);
        m.prop("ervas", 7.3, 4.0);
        m.prop("mesa_longa", 4.5, 4.7);
        m.prop("banco", 4.5, 5.8);
        m.prop("cama", 2.2, 8.3);
        m.prop("sacos", 7.4, 7.2);
        m.prop("caixote", 7.4, 8.4);
        m.spot("pas", 6.8, 2.5);
        m.spot("mesa", 4.5, 3.4);
        m.spot("cama", 4.0, 8.2);
        m.spot("caixote", 6.2, 8.0);
        return m;
    }

    /**
     * Gil, 8 x 8: superstição em cada canto. A soleira livre para o sal, um maço pendurado de cada lado da porta,
     * os sacos empilhados e o baú do papel no quarto. Reservado [1, 6.6, 9, 9].
     */
    static MapBuilder gil() {
        MapBuilder m = casa(8, 8, 5, parede(8, 5, em(2)), parede(8, -1, em(5), 2));
        m.prop("lareira", 2.0, 1.55);
        m.prop("ervas", 3.8, 1.35);
        m.prop("ervas", 8.2, 1.35);
        m.prop("barril", 1.5, 3.3);
        m.prop("sacos", 8.3, 3.4);
        m.prop("sacos", 8.3, 4.3);
        m.prop("mesa", 3.2, 4.8);
        m.prop("banco", 3.2, 5.9);
        m.prop("bau", 1.6, 8.4);
        m.prop("cama", 7.6, 8.3);
        m.spot("soleira", 5.3, 1.8);
        m.spot("sacos", 7.1, 3.8);
        m.spot("mesa", 4.6, 4.8);
        m.spot("cama", 5.6, 8.2);
        return m;
    }

    /**
     * Celi, 8 x 8: a roca junto da janela, os cestos de maçã, a cama encostada na parede da conta e a cadeira de
     * balanço que ninguém usa. Reservado [1, 6.4, 9, 9].
     */
    static MapBuilder celi() {
        MapBuilder m = casa(8, 8, 2, parede(8, 2, em(5)), parede(8, -1, em(2), 4));
        m.prop("lareira", 7.6, 1.55);
        m.prop("vl_roca", 1.8, 3.8);
        m.prop("caixote", 8.4, 3.6);
        m.prop("caixote", 8.4, 4.7);
        m.prop("sacos", 8.4, 5.7);
        m.prop("mesa", 5.0, 5.0);
        m.prop("banco", 5.0, 6.1);
        m.prop("cama", 2.2, 7.4);
        m.prop("bau", 1.6, 8.5);
        m.prop("vl_cadeira_balanco", 7.6, 7.8);
        m.spot("roca", 3.1, 3.8);
        m.spot("cestos", 7.2, 4.1);
        m.spot("mesa", 5.0, 3.7);
        m.spot("cama", 4.0, 7.4);
        return m;
    }

    /**
     * Bento e Pipo, 10 x 8: casa grande demais para dois. Ferramentas de um lado e do outro da porta, mesa de
     * família inteira, duas camas grandes e o vão sob a do menino. Reservado [1, 6.2, 11, 9].
     */
    static MapBuilder bento() {
        MapBuilder m = casa(10, 8, 6, parede(10, 6, em(2, 8)), parede(8, -1, em(3), 5));
        m.prop("lareira", 2.0, 1.55);
        m.prop("vl_ferramentas", 4.4, 1.3);
        m.prop("vl_ferramentas", 9.9, 1.3);
        m.prop("mesa_longa", 4.0, 4.3);
        m.prop("banco", 4.0, 5.4);
        m.prop("feno", 10.0, 4.4);
        m.prop("cama", 2.2, 8.3);
        m.prop("bau", 6.0, 8.4);
        m.prop("cama", 9.8, 8.3);
        m.spot("ferramentas", 4.4, 2.6);
        m.spot("mesa", 5.8, 4.3);
        m.spot("cama", 3.9, 8.2);
        m.spot("cama_pipo", 8.0, 8.2);
        m.spot("esconderijo", 9.8, 7.2);
        return m;
    }

    /** A casa vazia, 8 x 7: o berço, a lareira sem cinza e um banco. O resto é chão varrido. Sem reservado. */
    static MapBuilder vazia() {
        MapBuilder m = casa(8, 7, 1, parede(8, 1, em(5)), parede(7, -1, em(3)));
        m.prop("vl_lareira_fria", 4.2, 1.55);
        m.prop("vl_berco", 7.6, 4.6);
        m.prop("banco", 2.4, 6.4);
        m.spot("lareira", 4.2, 2.9);
        m.spot("janela", 6.5, 1.9);
        m.spot("berco", 6.4, 4.6);
        m.spot("centro", 4.5, 4.5);
        return m;
    }
}
