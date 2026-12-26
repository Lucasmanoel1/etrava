package etrava.tools.maps;

import static etrava.tools.maps.MapBuilder.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Gera o mapa da fatia de Brasa-Velha (R2-06): um quarteirão de 44 x 32 m, ruas estreitas de escória com calçadas
 * de tijolo, seis construções, a Velha com o forno morto ao pé, a casca da fundição (paredes) ao norte e a oeste e a paliçada de trilho ao sul.
 * {@code gradlew :tools:generateBrasaVelha} sobrescreve {@code content/areas/brasa_velha.tmj}.
 *
 * <p>O {@link MapBuilder} só conhece os terrenos do MVP: o gerador desenha com {@code terra} (a rua)
 * e {@code lajota} (os pátios) e, ao gravar, renomeia no tileset para {@code escoria} e {@code tijolo}
 * (os terrenos novos do R2-04). Mesma convenção da vila: a construção fica centrada em (cx, cy) e a
 * porta está na face sul (y maior); o ponto "_porta" fica a ~0,7 m à frente dela.
 */
public final class GenerateBrasaVelha {
    private record Caixa(double x0, double y0, double x1, double y1) {
        boolean contem(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }

    private final List<Caixa> ocupado = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        Path saida = Path.of(args.length > 0 ? args[0] : "content/areas/brasa_velha.tmj");
        MapBuilder m = new GenerateBrasaVelha().cidade();
        m.write(saida);
        renomearTerrenos(saida);
    }

    private void predio(MapBuilder m, String id, double cx, double cy, double w, double d) {
        m.prop(id, cx, cy);
        ocupado.add(new Caixa(cx - w / 2, cy - d / 2, cx + w / 2, cy + d / 2));
    }

    private void coisa(MapBuilder m, String id, double x, double y) {
        m.prop(id, x, y);
        ocupado.add(new Caixa(x - 0.6, y - 0.6, x + 0.6, y + 0.6));
    }

    /** Uma barraca do pátio da escória: a banca, caixotes e barris em volta. */
    private void barraca(MapBuilder m, double x, double y) {
        coisa(m, "banca", x, y);
        coisa(m, "caixote", x - 1.9, y + 0.3);
        coisa(m, "barril", x + 1.8, y + 0.2);
        coisa(m, "caixote", x + 0.4, y + 1.5);
    }

    /** Monte de pedra e entulho que está virando jardim. */
    private void jardim(MapBuilder m, double x, double y, String planta) {
        coisa(m, "entulho", x, y);
        coisa(m, "pedras", x + 1.1, y + 0.5);
        coisa(m, planta, x - 0.4, y + 1.2);
    }

    /** O quarteirão do R2 (44 x 32 m, canto noroeste da cidade): as coordenadas não mudam. */
    private void fatia(MapBuilder m) {
        // Brasa-Velha cresceu dentro da casca de uma fundição morta: tudo apertado, vielas de 1,5 a 2,5 m,
        // frentes coladas numa rua estreita e torta. Portas ao sul (o sprite não gira): a fileira A dá para
        // a rua; a B, colada nas costas da fileira A, dá para o pátio da escória (o mercado), ao sul.
        // ---- chão: calçadas de tijolo pequenas diante das portas (LAJOTA vira tile.tijolo)
        m.rect(4, 14, 10, 17, LAJOTA);   // cadinho
        m.rect(13, 15, 23, 18, LAJOTA);  // forno de todos: o largo do meio
        m.rect(26, 14, 32, 17, LAJOTA);  // entreposto
        m.rect(13, 24, 32, 26, LAJOTA);  // calçada das casas da fileira B
        // ---- a rua: estreita e torta; o resto é escória batida
        m.road(2, 17.2, 12, 16.8, 2.4, TERRA);
        m.road(12, 16.8, 22, 17.8, 2.6, TERRA);
        m.road(22, 17.8, 32, 16.5, 2.4, TERRA);
        m.road(32, 16.5, 42, 17.0, 2.4, TERRA);

        // ---- construções (pegadas = content/props/ferrugem_cidade.yaml e tabela do R2)
        predio(m, "bv_cadinho", 7.0, 11.0, 8, 6);
        predio(m, "bv_forno_de_todos", 18.5, 11.0, 10, 8);
        predio(m, "bv_entreposto", 29.5, 11.0, 7, 6);
        predio(m, "bv_forno_morto", 38.5, 12.0, 6, 5);
        predio(m, "bv_velha", 39.5, 5.5, 4, 4);   // no canto: a chaminé sobe para fora da rua
        predio(m, "bv_casa_tijolo", 15.5, 21.5, 5, 6);   // fileira B, viela de 1,5 m entre as três
        predio(m, "bv_casa_tijolo", 22.0, 21.5, 5, 6);
        predio(m, "bv_casa_pratico", 28.5, 21.0, 5, 5);

        // entulho onde a casca da fundição velha caiu (a casca e a paliçada, agora, são de casca(): R5-13)
        for (double[] e : new double[][] {{5.0, 3.2}, {12.0, 3.4}, {22.0, 3.2}, {31.0, 3.6}, {3.2, 9.0},
                {3.2, 15.5}, {3.2, 23.5}})
            coisa(m, "entulho", e[0], e[1]);

        // ---- o pátio da escória (o mercado): barracas agrupadas e montes virando jardim
        barraca(m, 5.5, 20.8); barraca(m, 9.5, 20.4);
        barraca(m, 5.5, 25.6); barraca(m, 9.5, 25.8);
        barraca(m, 35.5, 20.6); barraca(m, 39.5, 21.2);
        barraca(m, 35.5, 25.8); barraca(m, 39.3, 26.2);
        coisa(m, "carroca", 14.5, 27.8); coisa(m, "caixote", 13.0, 28.4); coisa(m, "barril", 16.6, 28.4);
        coisa(m, "carroca", 28.5, 27.6); coisa(m, "barril", 30.7, 27.4); coisa(m, "caixote", 31.2, 28.5);
        coisa(m, "bancada", 17.8, 26.6); coisa(m, "tenda", 25.8, 26.9);
        jardim(m, 3.6, 28.0, "feno");
        jardim(m, 40.6, 29.0, "arvore_morta");
        jardim(m, 11.6, 23.0, "feno");
        jardim(m, 33.2, 23.4, "arvore_morta");
        coisa(m, "barril", 32.4, 19.4); coisa(m, "caixote", 33.4, 19.4);
        // ao redor do forno e do entreposto
        coisa(m, "bigorna", 24.4, 15.2); coisa(m, "bancada", 25.4, 19.6); coisa(m, "barril", 12.8, 15.2);
        coisa(m, "barril", 12.6, 19.0); coisa(m, "caixote", 12.6, 20.1);
        coisa(m, "estaca", 33.4, 8.2); coisa(m, "pedras", 34.0, 9.6);
        coisa(m, "barril", 42.0, 14.6); coisa(m, "caixote", 42.0, 15.8); coisa(m, "caixote", 42.0, 18.8);
        coisa(m, "banco", 21.0, 29.0);
        // atrás da fileira A: lenha, entulho e sucata da fundição velha (nada de chão limpo)
        coisa(m, "caixote", 6.6, 3.4); coisa(m, "barril", 7.6, 4.0); coisa(m, "entulho", 3.8, 5.0);
        coisa(m, "pedras", 9.4, 3.8); coisa(m, "feno", 10.5, 5.2);
        coisa(m, "barril", 14.0, 3.4); coisa(m, "caixote", 15.2, 3.6); coisa(m, "entulho", 17.0, 4.6);
        coisa(m, "pedras", 13.2, 5.0); coisa(m, "estaca", 20.4, 4.4);
        coisa(m, "caixote", 24.0, 4.0); coisa(m, "barril", 25.4, 3.4); coisa(m, "pedras", 26.6, 5.2);
        coisa(m, "entulho", 28.6, 4.0); coisa(m, "caixote", 32.4, 3.6); coisa(m, "barril", 33.4, 4.8);
        coisa(m, "caixote", 2.4, 12.5); coisa(m, "barril", 2.4, 13.6);
        coisa(m, "barril", 26.4, 14.8); coisa(m, "caixote", 33.2, 15.4); coisa(m, "pedras", 3.6, 16.2);
        for (double[] l : new double[][] {{12.0, 17.8}, {23.8, 18.6}, {32.5, 18.0}, {7.0, 17.6}, {19.0, 24.9},
                {31.8, 25.0}, {12.6, 25.0}, {23.0, 29.4}, {40.0, 17.6}})
            coisa(m, "lampiao", l[0], l[1]);

        // ---- pontos
        m.spot("forno", 18.5, 15.9);
        m.spot("velha", 35.0, 6.5);
        m.spot("rua", 36.0, 17.0);
        m.spawn("chegada", 22.0, 28.0);

    }

    // ---- R5-13: a cidade inteira (96 x 72 m) em volta da fatia ----

    /** Pegadas {largura, profundidade, bloqueia} das construções e dos objetos novos (content/props/ferrugem_cidade.yaml). */
    private static final Map<String, double[]> PEGADA = Map.ofEntries(
            Map.entry("bv_casa_tijolo", new double[] {5, 6, 1}), Map.entry("bv_casa_rota", new double[] {6, 5, 1}),
            Map.entry("bv_casa_fornos", new double[] {9, 7, 1}), Map.entry("bv_forno_morto", new double[] {6, 5, 1}),
            Map.entry("bv_forno_morto_sete", new double[] {6, 5, 1}),
            Map.entry("bv_casca_parede", new double[] {4, 0.8, 1}), Map.entry("bv_casca_parede_y", new double[] {0.8, 4, 1}),
            Map.entry("bv_palicada", new double[] {4, 0.6, 1}), Map.entry("bv_palicada_y", new double[] {0.6, 4, 1}),
            Map.entry("bv_palicada_canto", new double[] {1, 1, 1}),
            Map.entry("bv_carrinho_escoria", new double[] {1.4, 0.7, 1}), Map.entry("bv_monte_escoria", new double[] {1.6, 1.4, 1}),
            Map.entry("bv_pilha_carvao", new double[] {1.2, 1.0, 1}), Map.entry("bv_cesto_carvao", new double[] {0.6, 0.6, 0}),
            Map.entry("bv_lingoteira", new double[] {1.0, 0.5, 0}), Map.entry("bv_lingotes", new double[] {1.0, 0.5, 0}),
            Map.entry("bv_bigorna_rua", new double[] {0.8, 0.8, 1}), Map.entry("bv_tina_tempera", new double[] {1, 1, 1}),
            Map.entry("bv_fole", new double[] {1.4, 0.7, 1}), Map.entry("bv_trilho_solto", new double[] {1.6, 0.5, 0}),
            Map.entry("bv_quadro_turnos", new double[] {1.2, 0.3, 1}), Map.entry("bv_banca_escoria", new double[] {2.4, 1.2, 1}),
            Map.entry("feno", new double[] {1.2, 1.2, 1}), Map.entry("arvore_morta", new double[] {1.2, 1.2, 1}),
            Map.entry("entulho", new double[] {1.2, 1.2, 1}), Map.entry("pedras", new double[] {1.2, 1.2, 1}));

    /** Caixas que nada deve cobrir: as portas, as ruas, o vão do portão. */
    private final List<Caixa> reservas = new ArrayList<>();
    private boolean estrito = false;
    private int pulados = 0;

    private static boolean cruza(Caixa a, Caixa b) {
        return a.x0() < b.x1() && a.x1() > b.x0() && a.y0() < b.y1() && a.y1() > b.y0();
    }

    private static Caixa caixa(String id, double x, double y) {
        double[] f = PEGADA.get(id);
        return new Caixa(x - f[0] / 2, y - f[1] / 2, x + f[0] / 2, y + f[1] / 2);
    }

    /** Construção ou trecho de muro: não pode ficar sobre nada; se ficar, o gerador para e diz onde. */
    private void estrutura(MapBuilder m, String id, double x, double y) {
        Caixa c = caixa(id, x, y);
        for (Caixa o : ocupado)
            if (cruza(c, o)) throw new IllegalStateException(id + " em " + x + "," + y + " cruza uma pegada " + o);
        for (Caixa r : reservas)
            if (cruza(c, r)) throw new IllegalStateException(id + " em " + x + "," + y + " tapa uma reserva " + r);
        m.prop(id, x, y);
        ocupado.add(c);
    }

    /** Objeto de enfeite: se não couber (porta, rua ou outra pegada), é pulado e contado. */
    private boolean objeto(MapBuilder m, String id, double x, double y) {
        Caixa c = caixa(id, x, y);
        for (Caixa o : ocupado) if (cruza(c, o)) { pulados++; return false; }
        for (Caixa r : reservas) if (cruza(c, r)) { pulados++; return false; }
        m.prop(id, x, y);
        if (PEGADA.get(id)[2] > 0) ocupado.add(c);
        return true;
    }

    /** A porta de uma construção de face sul: o ponto "_porta" a 0,7 m, a faixa livre diante dela e, se leva a um interior, o spawn. */
    private void porta(MapBuilder m, String nome, double cx, double faceY, boolean interior) {
        m.spot(nome + "_porta", cx, faceY + 0.7);
        reservas.add(new Caixa(cx - 1.5, faceY, cx + 1.5, faceY + 2.8));
        if (interior) m.spawn(nome + "_porta", cx, faceY + 1.9);
    }

    private void casca(MapBuilder m) {
        for (double x = 4; x <= 92; x += 4) estrutura(m, "bv_casca_parede", x, 1.4);       // norte
        for (double y = 4; y <= 68; y += 4) estrutura(m, "bv_casca_parede_y", 94.6, y);    // leste
        for (double y = 4; y <= 68; y += 4) estrutura(m, "bv_palicada_y", 1.3, y);         // oeste
        // sul: a paliçada com o vão do portão em x 7..13
        estrutura(m, "bv_palicada", 3.0, 70.4);
        for (double x : new double[] {5.5, 6.5, 13.5, 14.5, 91.5, 92.5, 93.5}) estrutura(m, "bv_palicada_canto", x, 70.4);
        for (double x = 17; x <= 89; x += 4) estrutura(m, "bv_palicada", x, 70.4);
        estrutura(m, "bv_palicada_canto", 94.6, 70.55);
        // o portão: bloqueia só os dois pilares (0,9 x 1,2 m, centros a +-2,55 m do centro do prop)
        m.prop("bv_portao", 10.0, 70.4);
        for (double dx : new double[] {-2.55, 2.55}) {
            ocupado.add(new Caixa(10 + dx - 0.45, 70.4 - 0.6, 10 + dx + 0.45, 70.4 + 0.6));
            for (int tx = (int) Math.floor(10 + dx - 0.45); tx <= (int) Math.floor(10 + dx + 0.449); tx++)
                for (int ty = (int) Math.floor(70.4 - 0.6); ty <= (int) Math.floor(70.4 + 0.599); ty++) m.block(tx, ty);
        }
        reservas.add(new Caixa(7.9, 66.0, 12.1, 70.0));   // o vão e a boca da rua
    }

    /** As ruas que nada pode tapar (o chão delas é só escória batida). */
    private void ruas() {
        reservas.add(new Caixa(44, 15.6, 93, 18.6));      // a rua leste, continuação da rua da fatia
        reservas.add(new Caixa(44, 27.6, 93, 30.6));      // a rua do meio
        reservas.add(new Caixa(44.4, 18.6, 46.8, 38));    // a travessa que liga as duas e desce ao pátio
        reservas.add(new Caixa(40, 36.2, 46.8, 39));      // a boca do pátio, a leste
        reservas.add(new Caixa(8.2, 36, 11.8, 69));       // a rua do portão, que sobe ao pátio
    }

    /** D-246: Mina, Silvana, Teodoro, Quirino, e a dos dois cobradores. As outras só respondem pela porta. */
    private static final java.util.Set<Integer> CASAS_QUE_ABREM = java.util.Set.of(2, 5, 6, 7, 10);

    /** Casa de morador: a porta ao sul, o ponto casa_N_porta diante dela. */
    private void casa(MapBuilder m, int n, double cx, double cy) {
        if (n > 2) estrutura(m, "bv_casa_tijolo", cx, cy);
        porta(m, "casa_" + n, cx, cy + 3.0, CASAS_QUE_ABREM.contains(n));
    }

    /** A trilha de escória batida do pátio ao bairro abandonado do sul: nada pode ficar nela. */
    private static final double[][] TRILHA = {{36, 44.5}, {42, 49}, {50, 53.5}, {58, 56}, {66, 58.5}, {74, 59}};

    /** Ruína de galpão em L: duas paredes no eixo x e uma no eixo y, sem teto (a variante a/b/c vem do pipeline). */
    private void ruina(MapBuilder m, double x, double y) {
        estrutura(m, "bv_casca_parede", x + 2, y);
        estrutura(m, "bv_casca_parede_y", x, y + 2.5);
        estrutura(m, "bv_casca_parede", x + 2.2, y + 5);
    }

    private void construcoes(MapBuilder m) {
        for (int i = 0; i + 1 < TRILHA.length; i++)
            for (double t = 0; t < 1; t += 0.25)
                reservas.add(new Caixa(TRILHA[i][0] + (TRILHA[i + 1][0] - TRILHA[i][0]) * t - 1.2, TRILHA[i][1] + (TRILHA[i + 1][1] - TRILHA[i][1]) * t - 1.2,
                        TRILHA[i][0] + (TRILHA[i + 1][0] - TRILHA[i][0]) * t + 1.2, TRILHA[i][1] + (TRILHA[i + 1][1] - TRILHA[i][1]) * t + 1.2));
        // o pátio da escória: tijolo entre a fatia e a rua do portão, com a borda comida pela escória e manchas dentro
        m.rect(8, 33, 40, 44, LAJOTA);
        Random rp = new Random(33);
        for (int y = 33; y < 44; y++)
            for (int x = 8; x < 40; x++) {
                int d = Math.min(Math.min(x - 8, 39 - x), Math.min(y - 33, 43 - y));
                if (rp.nextDouble() < new double[] {0.85, 0.55, 0.25, 0.1}[Math.min(d, 3)] * (d < 4 ? 1 : 0)) m.set(x, y, TERRA);
            }
        for (double[] c : new double[][] {{14.5, 38.7, 2.0}, {22.0, 41.2, 2.4}, {33.5, 35.4, 1.8}, {29, 40.2, 1.5}})
            for (int y = 33; y < 44; y++)
                for (int x = 8; x < 40; x++)
                    if (Math.hypot(x + 0.5 - c[0], y + 0.5 - c[1]) < c[2] + rp.nextDouble() * 0.6) m.set(x, y, TERRA);
        // a casa dos fornos, as casas e os fornos mortos da faixa norte (leste da fatia), sem alinhamento
        estrutura(m, "bv_casa_fornos", 55.5, 10.5);
        porta(m, "casa_fornos", 55.5, 14.0, true);
        m.rect(52, 14, 60, 17, LAJOTA);
        estrutura(m, "bv_forno_morto", 47.5, 9.2);
        estrutura(m, "bv_forno_morto", 67.2, 10.6);
        estrutura(m, "bv_forno_morto", 84.8, 9.4);
        casa(m, 9, 76.4, 11.2);
        casa(m, 10, 90.6, 10.2);
        // casas ao sul da rua leste: espaços desiguais e um vão onde caiu uma casa (monte de escória com mato)
        double[][] fileira = {{50.2, 22.3}, {57.0, 21.9}, {64.8, 22.6}, {71.0, 22.0}, {79.6, 22.8}};
        for (int i = 0; i < fileira.length; i++) casa(m, 3 + i, fileira[i][0], fileira[i][1]);
        jardimDeEscoria(m, 75.2, 21.8);
        // os fornos mortos ao sul da rua do meio, soltos; o sete é um deles, sem destaque
        estrutura(m, "bv_forno_morto", 51.5, 35.8);
        estrutura(m, "bv_forno_morto", 61.2, 33.4);
        estrutura(m, "bv_forno_morto_sete", 67.8, 35.9);
        estrutura(m, "bv_forno_morto", 77.5, 33.9);
        // a cidade morta ao sul: dois fornos em grupo, um sozinho, três ruínas de galpão e uma casa que sobrou
        estrutura(m, "bv_forno_morto", 60.0, 46.0);
        estrutura(m, "bv_forno_morto", 66.0, 50.0);
        estrutura(m, "bv_forno_morto", 72.2, 53.6);
        ruina(m, 30, 50); ruina(m, 48, 60); ruina(m, 84, 56);
        casa(m, 8, 78.0, 64.0);
        // o sudoeste: a rua do portão, a casa da Rota e mais casas
        estrutura(m, "bv_casa_rota", 16.2, 62.0);
        porta(m, "rota", 16.2, 64.5, true);
        m.rect(13, 64, 20, 69, LAJOTA);
        casa(m, 11, 5.2, 47.0); casa(m, 12, 5.2, 56.0); casa(m, 13, 16.5, 51.0); casa(m, 14, 23.5, 52.0);
    }

    /** Monte de escória virando jardim: o monte, mato e uma árvore morta. */
    private void jardimDeEscoria(MapBuilder m, double x, double y) {
        if (!objeto(m, "bv_monte_escoria", x, y)) return;
        objeto(m, "feno", x + 1.3, y + 0.5);
        objeto(m, "arvore_morta", x - 1.5, y + 0.9);
    }

    /** Espalha objetos da cidade numa zona, sem tapar porta nem rua (o que não cabe é pulado). */
    private void espalhar(MapBuilder m, Random r, double x0, double y0, double x1, double y1, int n, String... pool) {
        for (int i = 0; i < n; i++)
            objeto(m, pool[r.nextInt(pool.length)], x0 + r.nextDouble() * (x1 - x0), y0 + r.nextDouble() * (y1 - y0));
    }

    private void objetos(MapBuilder m) {
        Random r = new Random(9672);
        // o forno de todos e o largo: fole, tina, lingotes, carvão, o quadro dos turnos
        objeto(m, "bv_fole", 15.0, 15.9); objeto(m, "bv_tina_tempera", 17.0, 15.8);
        objeto(m, "bv_lingoteira", 20.6, 15.8); objeto(m, "bv_lingotes", 21.9, 15.9);
        objeto(m, "bv_pilha_carvao", 22.8, 14.3); objeto(m, "bv_cesto_carvao", 13.9, 16.5);
        objeto(m, "bv_quadro_turnos", 12.7, 13.6); objeto(m, "bv_bigorna_rua", 13.2, 18.4);
        // o pátio da escória: quatro bancas em fileira, cada uma com seu carrinho e seu monte
        for (double x : new double[] {19, 25, 31, 37}) {
            objeto(m, "bv_banca_escoria", x, 37.0);
            objeto(m, "bv_carrinho_escoria", x + 2.4, 36.4); objeto(m, "bv_cesto_carvao", x - 2.0, 37.6);
        }
        objeto(m, "bv_carrinho_escoria", 14.0, 41.5); objeto(m, "bv_monte_escoria", 36.0, 41.8);
        objeto(m, "bv_pilha_carvao", 20.0, 42.0); objeto(m, "bv_trilho_solto", 27.0, 41.5);
        // casa dos fornos, Rota e portão: o que há onde se espera
        objeto(m, "bv_cesto_carvao", 50.5, 15.0); objeto(m, "bv_pilha_carvao", 60.8, 13.4);
        objeto(m, "bv_quadro_turnos", 53.2, 14.4); objeto(m, "bv_carrinho_escoria", 20.8, 66.0);
        objeto(m, "bv_cesto_carvao", 12.7, 65.0); objeto(m, "bv_trilho_solto", 11.0, 60.0);
        // em volta de cada forno morto: o que sobrou do ofício
        for (double[] f : new double[][] {{47.5, 9.2}, {67.2, 10.6}, {84.8, 9.4}, {51.5, 35.8}, {61.2, 33.4}, {67.8, 35.9}, {77.5, 33.9},
                {60, 46}, {66, 50}, {72.2, 53.6}})
            espalhar(m, r, f[0] - 4.5, f[1] - 4.0, f[0] + 4.5, f[1] + 4.0, 4, "bv_monte_escoria", "bv_pilha_carvao",
                    "bv_carrinho_escoria", "bv_trilho_solto", "bv_lingoteira", "bv_cesto_carvao", "entulho");
        // os jardins de escória: aqui e ali, nos fundos
        double[][] jardins = {{47, 3.8}, {62, 4.4}, {74, 4.2}, {88, 4.4}, {45.5, 25}, {91, 24}, {92, 32}, {46, 41},
                {34, 48}, {50, 52}, {66, 56}, {80, 50}, {88, 62}, {28, 60}, {4.8, 40}, {20, 56}};
        for (double[] j : jardins) jardimDeEscoria(m, j[0], j[1]);
        for (double[] j : new double[][] {{38, 56}, {56, 50}, {42, 66}, {62, 64}, {70, 67}, {88, 66}, {90, 48}, {44, 46}, {80, 44}})
            jardimDeEscoria(m, j[0], j[1]);
        for (int i = 0; i < TRILHA.length; i++) {  // a trilha: trilho solto e carvão abandonados nas beiras
            objeto(m, i % 2 == 0 ? "bv_trilho_solto" : "bv_pilha_carvao", TRILHA[i][0] + 2.2, TRILHA[i][1] - 0.6);
            objeto(m, i % 2 == 0 ? "bv_cesto_carvao" : "bv_carrinho_escoria", TRILHA[i][0] - 2.2, TRILHA[i][1] + 1.2);
        }
        for (double[] g : new double[][] {{36, 53}, {52, 64}, {88, 60}, {82, 52}}) {   // restos dentro das ruínas
            objeto(m, "bv_pilha_carvao", g[0], g[1]); objeto(m, "bv_trilho_solto", g[0] + 1.5, g[1] + 1.2);
        }
        // os fundos: escória, carvão e sucata sem dono
        espalhar(m, r, 46, 2.5, 93, 6.5, 14, "bv_monte_escoria", "bv_pilha_carvao", "bv_trilho_solto", "entulho", "pedras");
        espalhar(m, r, 28, 46, 92, 69, 55, "bv_monte_escoria", "bv_pilha_carvao", "bv_carrinho_escoria", "bv_lingoteira",
                "bv_trilho_solto", "entulho", "pedras", "bv_cesto_carvao", "bv_bigorna_rua");
        espalhar(m, r, 2.5, 33, 8, 69, 8, "bv_monte_escoria", "entulho", "pedras", "bv_cesto_carvao");
        espalhar(m, r, 47, 38, 92, 46, 12, "bv_monte_escoria", "bv_carrinho_escoria", "bv_trilho_solto", "pedras");
        espalhar(m, r, 47, 19, 93, 27, 10, "bv_cesto_carvao", "bv_lingotes", "bv_carrinho_escoria", "pedras");
        // ao longo das ruas: carrinhos e trilhos largados na beira
        for (double x = 50; x < 92; x += 6.5) objeto(m, r.nextBoolean() ? "bv_carrinho_escoria" : "bv_trilho_solto", x, 15.3 + r.nextDouble() * 0.2);
    }

    /** Anda pela grade (0,25 m, pegadas engordadas 0,3 m) a partir do spawn do portão: todo ponto marcado tem de ser alcançável. */
    private void conferirAlcance(MapBuilder m) {
        int r = 4, W = m.w * r, H = m.h * r;
        boolean[] bloq = new boolean[W * H];
        for (int cy = 0; cy < H; cy++)
            for (int cx = 0; cx < W; cx++) {
                double x = (cx + 0.5) / r, y = (cy + 0.5) / r;
                boolean b = m.collision[(int) y * m.w + (int) x] != 0;
                for (int i = 0; i < ocupado.size() && !b; i++) {
                    Caixa c = ocupado.get(i);
                    b = x >= c.x0() - 0.3 && x < c.x1() + 0.3 && y >= c.y0() - 0.3 && y < c.y1() + 0.3;
                }
                bloq[cy * W + cx] = b;
            }
        boolean[] visto = new boolean[W * H];
        java.util.ArrayDeque<Integer> fila = new java.util.ArrayDeque<>();
        int ini = (int) (67.2 * r) * W + (int) (10.0 * r);
        fila.add(ini); visto[ini] = true;
        while (!fila.isEmpty()) {
            int c = fila.poll(), x = c % W, y = c / W;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= W || ny >= H) continue;
                int n = ny * W + nx;
                if (visto[n] || bloq[n]) continue;
                visto[n] = true; fila.add(n);
            }
        }
        StringBuilder ruim = new StringBuilder();
        for (double[] p : m.marked) {
            int c = (int) (p[1] * r) * W + (int) (p[0] * r);
            if (!visto[c]) ruim.append(" (").append(p[0]).append(",").append(p[1]).append(")");
        }
        if (ruim.length() > 0) throw new IllegalStateException("pontos que não se alcança a pé do portão:" + ruim);
    }

    private MapBuilder cidade() {
        MapBuilder m = new MapBuilder(96, 72, TERRA); // TERRA vira tile.escoria na gravação
        m.border();
        fatia(m);
        estrito = true;
        casca(m);
        ruas();
        porta(m, "cadinho", 7.0, 14.0, true);
        porta(m, "entreposto", 29.5, 14.0, true);
        porta(m, "pratico", 28.5, 23.6, true);
        casa(m, 1, 15.5, 21.5); casa(m, 2, 22.0, 21.5);
        construcoes(m);
        objetos(m);
        // pontos das agendas do R6 (R5-13): os três lugares do turno no forno de todos, as quatro bancas do pátio
        m.spot("forno_turno_1", 15.4, 17.0); m.spot("forno_turno_2", 18.5, 17.2); m.spot("forno_turno_3", 21.6, 17.0);
        for (int i = 0; i < 4; i++) m.spot("patio_banca_" + (i + 1), 19 + 6 * i, 38.4);
        m.spot("portao_guarda", 12.8, 67.6);
        m.spot("rota_balcao", 17.5, 65.9);
        m.spot("velha_pe", 39.5, 8.5);
        // pontos do portão (R5-14): a saída de viagem passa pelo vão
        m.spot("portao", 10.0, 70.0);
        m.spawn("portao", 10.0, 67.2);

        // conferência: nenhum ponto dentro de uma pegada nem fora do mapa jogável
        for (double[] p : m.marked) {
            for (Caixa c : ocupado)
                if (c.contem(p[0], p[1])) throw new IllegalStateException("ponto dentro de uma pegada: " + p[0] + "," + p[1]);
            if (p[0] < 1 || p[1] < 1 || p[0] > m.w - 1 || p[1] > m.h - 1)
                throw new IllegalStateException("ponto fora do mapa: " + p[0] + "," + p[1]);
        }
        conferirAlcance(m);
        System.out.println("objetos de enfeite pulados por falta de lugar: " + pulados);
        return m;
    }
    private static void renomearTerrenos(Path arquivo) throws IOException {
        ObjectMapper json = new ObjectMapper();
        JsonNode raiz = json.readTree(arquivo.toFile());
        for (JsonNode tile : raiz.get("tilesets").get(0).get("tiles"))
            for (JsonNode prop : tile.get("properties")) {
                String v = prop.get("value").asText();
                if (v.equals("terra")) ((ObjectNode) prop).put("value", "escoria");
                else if (v.equals("lajota")) ((ObjectNode) prop).put("value", "tijolo");
            }
        json.writeValue(arquivo.toFile(), raiz);
    }
}
