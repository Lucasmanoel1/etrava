package etrava.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** O lado do cursor precisa ser potência de 2 em qualquer escala da interface (D-224). */
class CursorTest {
    @Test
    void ladoViraPotenciaDe2() {
        assertEquals(32, Tema.potenciaDe2(32));
        assertEquals(64, Tema.potenciaDe2(64));
        assertEquals(128, Tema.potenciaDe2(96));
        assertEquals(1, Tema.potenciaDe2(0));
    }
}
