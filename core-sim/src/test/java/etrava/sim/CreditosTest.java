package etrava.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import etrava.sim.content.AssetManifest;
import etrava.sim.validation.ContentValidator;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** VT-17: créditos obrigatórios pela licença CC BY. */
class CreditosTest {
    private final Path contentDir = Path.of(System.getProperty("etrava.content", "../content"));
    private final Path assetsDir = Path.of(System.getProperty("etrava.assets", "../assets"));

    @Test
    void conteudoRealTemTodosOsCreditos() {
        AssetManifest manifest = AssetManifest.load(assetsDir);
        assertEquals(List.of(), ContentValidator.creditosFaltando(contentDir, manifest.entries().values()));
    }

    @Test
    void tituloCcByForaDosCreditosDaErro() {
        AssetManifest.Entry falso = new AssetManifest.Entry("musica.teste", "music", null,
                List.of("x.ogg"), null, null, null, null, null, null,
                "Kevin MacLeod (incompetech.com): 'Moorland', 'Faixa Inexistente'", "CC-BY-4.0");
        List<String> erros = ContentValidator.creditosFaltando(contentDir, List.of(falso));
        assertEquals(1, erros.size(), erros.toString());
        assertTrue(erros.get(0).contains("Faixa Inexistente") && erros.get(0).contains("musica.teste"), erros.get(0));
    }
}
