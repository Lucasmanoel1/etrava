package etrava.sim;

import static org.junit.jupiter.api.Assertions.fail;

import etrava.sim.content.ContentDb;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** P1-00: crônicas de referência (2 políticas x 5 sementes). Mudou o mundo de propósito? {@code gradlew :core-sim:atualizarReferencia}. */
class ReferenciaTest {
    private static ContentDb content;

    @BeforeAll
    static void load() {
        content = ContentDb.load(Path.of(System.getProperty("etrava.content", "../content")));
    }

    static Stream<String[]> casos() {
        return Stream.of("parado", "trabalhador")
                .flatMap(p -> IntStream.rangeClosed(1, 5).mapToObj(s -> new String[] {p, String.valueOf(s)}));
    }

    @ParameterizedTest(name = "{0} semente {1}")
    @MethodSource("casos")
    void confereComReferencia(String politica, String semente) throws IOException {
        String atual = Cronica.gerar(content, Long.parseLong(semente), politica);
        Path arquivo = Path.of(System.getProperty("etrava.referencia", "src/test/resources/referencia"))
                .resolve(politica + "_" + semente + ".txt");
        if (Boolean.getBoolean("etrava.referencia.gravar")) {
            Files.createDirectories(arquivo.getParent());
            Files.writeString(arquivo, atual, StandardCharsets.UTF_8);
            return;
        }
        if (!Files.exists(arquivo)) fail("Falta a referência " + arquivo + " (rode atualizarReferencia)");
        List<String> a = atual.lines().toList(), r = Files.readAllLines(arquivo, StandardCharsets.UTF_8);
        List<String> difs = new ArrayList<>();
        for (int i = 0; i < Math.max(a.size(), r.size()) && difs.size() < 20; i++) {
            String x = i < a.size() ? a.get(i) : "(fim)", y = i < r.size() ? r.get(i) : "(fim)";
            if (!x.equals(y)) difs.add("linha " + (i + 1) + "\n  esperado: " + y + "\n  obtido:   " + x);
        }
        if (!difs.isEmpty())
            fail(arquivo.getFileName() + " difere (até 20 linhas):\n" + String.join("\n", difs));
    }
}
