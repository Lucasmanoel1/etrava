package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.rng.Fluxos;
import org.junit.jupiter.api.Test;

class FluxosTest {
    @Test
    void mesmoNomeMesmaSequencia() {
        Fluxos a = new Fluxos(42), b = new Fluxos(42);
        for (int i = 0; i < 50; i++) assertEquals(a.de("combate").nextLong(), b.de("combate").nextLong());
    }

    @Test
    void nomesDiferentesSequenciasDiferentes() {
        Fluxos f = new Fluxos(42);
        assertNotEquals(f.de("combate").nextLong(), f.de("rumores").nextLong());
        assertNotEquals(new Fluxos(1).de("x").nextLong(), new Fluxos(2).de("x").nextLong());
    }

    @Test
    void usarUmFluxoNaoMudaOutro() {
        Fluxos a = new Fluxos(7), b = new Fluxos(7);
        for (int i = 0; i < 100; i++) a.de("arco:teste").nextLong();
        assertEquals(a.de("arco:real").nextLong(), b.de("arco:real").nextLong());
    }

    @Test
    void restaurarContinuaDeOndeParou() {
        Fluxos a = new Fluxos(9);
        for (int i = 0; i < 5; i++) a.de("trabalho").nextLong();
        long estado = a.estados().get("trabalho");
        long proximo = a.de("trabalho").nextLong();
        Fluxos b = new Fluxos(9);
        b.restaurar("trabalho", estado);
        assertEquals(proximo, b.de("trabalho").nextLong());
    }

    @Test
    void modoLegadoDevolveOMesmoGeradorParaNomesAusentes() {
        Fluxos f = new Fluxos(9);
        f.restaurar(Fluxos.LEGADO, 123L);
        f.restaurar("rumores", 55L);
        assertSame(f.de(Fluxos.LEGADO), f.de("combate"));
        assertSame(f.de("combate"), f.de("dialogo"));
        assertNotSame(f.de("rumores"), f.de(Fluxos.LEGADO));
        assertEquals(55L, f.estados().get("rumores"));
        assertFalse(f.estados().containsKey("combate"));
    }

    @Test
    void semLegadoCadaNomeTemSeuFluxo() {
        Fluxos f = new Fluxos(9);
        assertNotSame(f.de("a"), f.de("b"));
        assertFalse(f.estados().containsKey(Fluxos.LEGADO));
    }
}
