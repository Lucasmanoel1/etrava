package etrava.tools.maps;

import java.util.Random;

/**
 * D-257: o que enche Fornal. Só peças que já existem, sorteadas com semente fixa. O que encosta nas fachadas não
 * bloqueia; o que bloqueia fica em quintal (já fechado) ou longe de qualquer ponto marcado.
 */
final class Enchimento {
    private static final String[] MIUDOS = {"vest_vasos", "vest_balde", "vest_garrafas", "vest_lenha", "vest_vasos", "vest_lenha"};

    private Enchimento() {}

    private static boolean livre(MapBuilder m, double x, double y, double raio) {
        for (double[] p : m.marked)
            if (Math.hypot(p[0] - x, p[1] - y) < raio) return false;
        return true;
    }

    /** Ao pé das fachadas de porta em {@code frente}, de x0 a x1: vasos, baldes, lenha; aqui e ali um barril. */
    static void soleiras(MapBuilder m, double x0, double x1, double frente, long semente) {
        Random r = new Random(semente);
        for (double x = x0 + 0.6 + r.nextDouble(); x < x1 - 0.5; x += 1.8 + r.nextDouble() * 2.4) {
            double y = frente + 0.3 + r.nextDouble() * 0.2;
            if (livre(m, x, y, 1.4)) m.prop(MIUDOS[r.nextInt(MIUDOS.length)], x, y);
        }
    }

    /** Quintal fechado [x0, x1) x [y0, y1): varais, carvão, sacaria, tanques e tralha, um por quadra de 4 m. */
    static void quintal(MapBuilder m, int x0, int y0, int x1, int y1, long semente) {
        Random r = new Random(semente);
        String[] coisas = {"fn_varal", "fn_varal", "fn_carvao", "fn_sacaria", "fn_tanque", "caixote", "barril", "vest_lenha", "carroca"};
        for (double y = y0 + 1.5; y < y1 - 1; y += 4)
            for (double x = x0 + 2; x < x1 - 2; x += 4.5) {
                double px = x + r.nextDouble() * 1.4 - 0.7, py = y + r.nextDouble() * 1.4 - 0.7;
                if (r.nextInt(6) > 0 && livre(m, px, py, 1.5)) m.prop(coisas[r.nextInt(coisas.length)], px, py);
            }
    }

    /** Monte de carga na beira da rua (bloqueia): caixote, barril e o resto ao lado. Não entra perto de ponto. */
    static void monte(MapBuilder m, double x, double y) {
        if (!livre(m, x, y, 2.6)) throw new IllegalStateException("monte em cima de um ponto: " + x + "," + y);
        m.prop("caixote", x, y);
        m.block((int) x, (int) y);
        m.prop("barril", x + 1.0, y + 0.1);
        m.block((int) (x + 1.0), (int) (y + 0.1));
        m.prop("vest_garrafas", x - 0.7, y + 0.4);
    }
}
