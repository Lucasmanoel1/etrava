package etrava.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.ContentDb;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RelatorioTest {
    private static final Path CONTENT = Path.of(System.getProperty("etrava.content", "../content"));

    @Test
    void relatorioTemAsCincoSecoesNaOrdem() {
        String md = Relatorio.gerar(CONTENT);
        int[] pos = {md.indexOf("## 1. Contagens"), md.indexOf("## 2. Fatos"), md.indexOf("## 3. Arcos"),
                md.indexOf("## 4. Agendas"), md.indexOf("## 5. Nomes fora do glossário")};
        for (int i = 0; i < pos.length; i++) assertTrue(pos[i] >= 0, "falta a seção " + (i + 1));
        for (int i = 1; i < pos.length; i++) assertTrue(pos[i] > pos[i - 1], "seção " + (i + 1) + " fora de ordem");
    }

    @Test
    void contagensBatemComOConteudo() {
        ContentDb db = ContentDb.load(CONTENT);
        String md = Relatorio.gerar(CONTENT);
        assertTrue(md.contains("| `npcs` | " + db.npcs().size() + " |"));
        assertTrue(md.contains("| `fatos` | " + db.facts().size() + " |"));
        assertTrue(md.contains("| `arcos` | " + db.arcs().size() + " |"));
        assertTrue(md.contains("| `itens` | " + db.items().size() + " |"));
    }

    @Test
    void todoFatoETodoArcoAparecem() {
        ContentDb db = ContentDb.load(CONTENT);
        String md = Relatorio.gerar(CONTENT);
        for (String id : db.facts().keySet()) assertTrue(md.contains("`" + id + "`"), "fato ausente: " + id);
        assertEquals(db.arcs().size(), md.split("```mermaid", -1).length - 1);
        assertFalse(md.contains("Não foi possível"));
    }

    @Test
    void nomesIgnoramInicioDeFraseSiglasEIniciais() {
        List<String> r = Relatorio.palavrasNoMeio("Ele foi. Vera chegou com Tobiel e o Mir ao A. — Iria disse: NÃO.");
        assertEquals(List.of("Tobiel", "Mir"), r);
    }
}
