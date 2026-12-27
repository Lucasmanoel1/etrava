package etrava.client.app;

import static org.junit.jupiter.api.Assertions.*;

import etrava.client.ui.Texts;
import etrava.sim.api.SimEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A briga na tela (D-250): placas, mão e textos. */
class BrigaTest {
    @Test
    void comPoucosTodasAsPlacasSaoInteiras() {
        for (int n = 0; n <= 3; n++) assertTrue(Briga.placaInteira(n, false, false, false), n + " hostis");
    }

    @Test
    void comMuitosSoAlvoApontadoEQuemApanhou() {
        assertFalse(Briga.placaInteira(4, false, false, false));
        assertFalse(Briga.placaInteira(9, false, false, false));
        assertTrue(Briga.placaInteira(4, true, false, false));
        assertTrue(Briga.placaInteira(4, false, true, false));
        assertTrue(Briga.placaInteira(4, false, false, true));
    }

    @Test
    void oGolpeQueQuebraOObjetoAindaEDoObjeto() {
        SimEvent golpe = new SimEvent.Hit("jogador", "brigao#1", 5, false);
        assertNull(Briga.maoDoGolpe(List.of(golpe), null), "sem nada é o punho");
        assertEquals("faca", Briga.maoDoGolpe(List.of(golpe), "faca"));
        assertEquals("garrafa", Briga.maoDoGolpe(List.of(golpe, new SimEvent.HandChanged("quebrou", "garrafa")), null));
        assertEquals("garrafa", Briga.maoDoGolpe(List.of(new SimEvent.HandChanged("agarrou", "garrafa"), golpe), "garrafa"));
    }

    @Test
    void aArmaGuardadaNaoApareceNaMao() {
        Map<String, String> corpo = Map.of("mainHand", "faca", "offHand", "lamparina");
        assertSame(corpo, Briga.aVista(corpo, "faca"));
        assertEquals(Map.of("offHand", "lamparina"), Briga.aVista(corpo, null));
        assertEquals("garrafa", Briga.aVista(corpo, "garrafa").get("mainHand"));
        assertEquals("faca", corpo.get("mainHand"), "o equipamento de verdade não muda");
    }

    @Test
    void osTextosDaBrigaExistem() {
        Path raiz = Path.of("").toAbsolutePath();
        while (!Files.isDirectory(raiz.resolve("content"))) raiz = raiz.getParent();
        Texts t = new Texts(raiz.resolve("content"));
        for (String chave : List.of("combate.caido", "combate.caido_rotulo", "combate.sem_arma", "briga.comecou", "briga.comecou_sem_arma",
                "briga.sacar", "briga.guardar", "briga.agarrou", "briga.quebrou", "briga.pediu", "briga.pediu_custou", "briga.perdeu", "briga.fugiu",
                "briga.acorda", "caido.titulo", "caido.texto", "caido.texto_revistado", "caido.saquear", "caido.executar", "caido.dica",
                "caido.confirma.titulo", "caido.confirma.texto", "caido.confirma.nao", "caido.confirma.sim"))
            assertNotEquals(chave, t.get(chave), chave);
    }
}
