package etrava.client.app;

import etrava.client.render.SceneRenderer.ActorDraw;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Quem está parado à toa vira o corpo para o jogador que chega perto, acompanha um pouco, perde o interesse e volta ao
 * que olhava (D-220). Só o desenho: a direção na simulação não muda.
 */
public final class Olhares {
    static final double PERTO = 2.3, LONGE = 3.4;
    /** Segundos até reparar (mais um tanto por pessoa) e até perder o interesse. */
    private static final double REPARA = 0.25, CANSA = 5;
    /** Segundos por oitavo de volta: gira passando pelas direções, sem pular. */
    private static final double GIRO = 0.09;
    private static final double OITAVO = Math.PI / 4;
    private static final Set<String> SEM_OLHAR = Set.of("dormir", "de_cama", "esconder", "emburrar");

    private static final class Estado {
        double perto, giro;
        /** Oitavos já girados a partir da direção da simulação. */
        int desvio;
        boolean cansou;
    }

    private final Map<String, Estado> estados = new HashMap<>();

    /** Ajusta {@code facing} de cada um; {@code dt} em segundos reais. */
    void passo(List<ActorDraw> quem, double jx, double jy, float dt) {
        for (ActorDraw a : quem) {
            if (a.id == null) continue;
            double dist = Math.hypot(a.x - jx, a.y - jy);
            Estado e = estados.get(a.id);
            if (e == null) {
                if (dist > PERTO) continue;
                estados.put(a.id, e = new Estado());
            }
            // andando, lutando ou trabalhando, a direção é a da simulação
            if (a.moving || a.attack >= 0 || a.unica != null || !"parado".equals(a.animAgora) || SEM_OLHAR.contains(a.activity)) {
                e.desvio = 0;
                e.perto = 0;
                continue;
            }
            if (dist > LONGE) e.cansou = false;
            e.perto = dist < (e.perto > 0 ? LONGE : PERTO) ? e.perto + dt : 0;
            if (e.perto > CANSA + tanto(a.id) * 4) e.cansou = true;
            int alvo = 0;
            if (!e.cansou && e.perto > REPARA + tanto(a.id) * 0.5 && dist > 0.2)
                alvo = curto((int) Math.round((Math.atan2(jy - a.y, jx - a.x) - a.facing) / OITAVO));
            e.giro += dt;
            if (alvo == e.desvio) e.giro = 0;
            else if (e.giro >= GIRO) {
                e.giro = 0;
                e.desvio = curto(e.desvio + Integer.signum(curto(alvo - e.desvio)));
            }
            a.facing += e.desvio * OITAVO;
            if (e.desvio == 0 && dist > LONGE) estados.remove(a.id);
        }
        if (estados.size() > 300) estados.clear();
    }

    /** O mesmo ângulo em oitavos, de -3 a 4 (o caminho mais curto). */
    static int curto(int oitavos) {
        int o = Math.floorMod(oitavos, 8);
        return o > 4 ? o - 8 : o;
    }

    private static double tanto(String id) {
        return Math.floorMod(id.hashCode() * 31, 100) / 100.0;
    }
}
