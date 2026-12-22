package etrava.client.app;

import static org.junit.jupiter.api.Assertions.*;

import etrava.client.render.SceneRenderer.ActorDraw;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Quem está à toa olha para quem chega (D-220). */
class OlharesTest {
    private static ActorDraw ator(String anim) {
        ActorDraw a = new ActorDraw();
        a.id = "nalia";
        a.attack = -1f;
        a.animAgora = anim;
        a.activity = "esperar";
        return a;
    }

    /** Roda {@code s} segundos com o jogador em (jx, 0); a simulação repõe a direção 0 a cada quadro. */
    private static double olha(Olhares o, ActorDraw a, double jx, double s) {
        for (int i = 0; i < s * 60; i++) {
            a.facing = 0;
            o.passo(List.of(a), jx, 0, 1 / 60f);
        }
        return a.facing;
    }

    @Test
    void viraParaQuemChegaEVoltaQuandoVaiEmbora() {
        Olhares o = new Olhares();
        ActorDraw a = ator("parado");
        assertEquals(0, olha(o, a, -8, 1), 1e-6);
        assertEquals(0, olha(o, a, -1.5, 0.1), 1e-6);                                  // ainda não reparou
        assertEquals(Math.PI, Math.abs(olha(o, a, -1.5, 2)), 1e-6);
        assertEquals(0, olha(o, a, -8, 2), 1e-6);
    }

    @Test
    void perdeOInteresseESoOlhaDeNovoSeOJogadorSaiEVolta() {
        Olhares o = new Olhares();
        ActorDraw a = ator("parado");
        assertEquals(0, olha(o, a, -1.5, 15), 1e-6);
        assertEquals(0, olha(o, a, -1.5, 5), 1e-6);
        olha(o, a, -8, 1);
        assertEquals(Math.PI, Math.abs(olha(o, a, -1.5, 2)), 1e-6);
    }

    @Test
    void quemTrabalhaNaoVira() {
        assertEquals(0, olha(new Olhares(), ator("trabalhar_martelo"), -1.5, 3), 1e-6);
    }

    @Test
    void giraPeloLadoMaisCurto() {
        assertEquals(-1, Olhares.curto(7));
        assertEquals(4, Olhares.curto(-4));
        assertEquals(-3, Olhares.curto(5));
    }
}
