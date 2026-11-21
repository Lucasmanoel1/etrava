package etrava.client.render;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import etrava.client.assets.Assets;
import org.junit.jupiter.api.Test;

/** P2-07: o quadro de prop é partido em corpo e sombra na montagem do atlas. */
class SombraDePropTest {
    private static final int S = 0x0000005A;   // sombra assada: preto com alfa 0x5A
    private static final int A = 0x336633FF;   // um pixel de corpo
    private static final int B = 0x000000FF;   // preto opaco: é corpo, não sombra

    @Test
    void quadroComSombraEDeCorpoEPartidoCerto() {
        int[] quadro = {0, A, S, S, B, S, 0, A};
        int[][] partes = Assets.partirSombra(quadro);
        assertArrayEquals(new int[] {0, A, 0, 0, B, 0, 0, A}, partes[0]);
        assertArrayEquals(new int[] {0, 0, S, S, 0, S, 0, 0}, partes[1]);
    }

    @Test
    void quadroSemSombraFicaComoEstaESemRegiaoDeSombra() {
        int[] quadro = {0, A, B, 0};
        int[][] partes = Assets.partirSombra(quadro);
        assertSame(quadro, partes[0]);
        assertNull(partes[1]);
    }

    @Test
    void sombraRecortadaNaCaixaDosSeusPixels() {
        // quadro 4x3: a sombra ocupa as colunas 1 a 2 das linhas 1 a 2
        int[] sombra = {0, 0, 0, 0,  0, S, 0, 0,  0, 0, S, 0};
        assertArrayEquals(new int[] {1, 1, 2, 2}, Assets.caixa(sombra, 4, 3));
    }
}
