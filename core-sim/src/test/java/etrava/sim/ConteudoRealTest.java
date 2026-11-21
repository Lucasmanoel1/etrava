package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import etrava.sim.content.ContentDb;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Fumaça do conteúdo real (PLANO v0.2, G2): o Jackson recusa campo desconhecido, e um campo no YAML
 * sem o campo no record apaga o arquivo inteiro, que só vira "problema". Aqui problema nenhum passa.
 */
class ConteudoRealTest {
    static ContentDb content;

    @BeforeAll
    static void carrega() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    @Test
    void conteudoRealCarregaSemProblemas() {
        assertEquals(List.of(), content.problems());
    }
}
