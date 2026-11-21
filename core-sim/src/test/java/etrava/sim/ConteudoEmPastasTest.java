package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.ContentDb;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Listas únicas em arquivo ou pasta (P2-06): content/items.yaml e content/items/*.yaml são somados. */
class ConteudoEmPastasTest {

    private static final Path RAIZ = Path.of("src/test/resources/pastas");

    @Test
    void somaArquivoEPastaEmOrdemDeNome() {
        ContentDb db = ContentDb.load(RAIZ.resolve("soma"));
        assertEquals(List.of("zeta", "alfa", "b_primeiro", "c_segundo"), List.copyOf(db.items().keySet()));
        assertTrue(db.problems().stream().noneMatch(p -> p.contains("duplicado")), db.problems().toString());
    }

    @Test
    void idRepetidoApontaOsDoisArquivos() {
        ContentDb db = ContentDb.load(RAIZ.resolve("repetido"));
        assertTrue(db.problems().stream().anyMatch(p -> p.startsWith("items/extra.yaml: item duplicado: pao")
                && p.contains("items.yaml")), db.problems().toString());
    }
}
