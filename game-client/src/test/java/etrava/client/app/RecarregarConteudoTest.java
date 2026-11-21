package etrava.client.app;

import static org.junit.jupiter.api.Assertions.*;

import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** R1-11: o comando {@code recarregar} troca conteúdo e simulação só quando o conteúdo novo não tem problema. */
class RecarregarConteudoTest {
    private static final Path CONTENT = Path.of(System.getProperty("etrava.content"));

    private static Contexto partida() {
        Contexto ctx = new Contexto();
        ctx.content = ContentDb.load(CONTENT);
        assertTrue(ctx.content.problems().isEmpty(), "content/ deveria carregar sem problema: " + ctx.content.problems());
        ctx.sim = Simulation.newGame(ctx.content, 42L, null);
        ctx.sim.fastForward(ctx.sim.view().clock().ticksPerHour());
        return ctx;
    }

    @Test
    void conteudoComProblemaNaoTrocaNada(@TempDir Path tmp) throws IOException {
        Path copia = tmp.resolve("content");
        copiar(CONTENT, copia);
        Files.writeString(copia.resolve("areas/areas.yaml"), "isto: [nao fecha");
        Contexto ctx = partida();
        ContentDb conteudo = ctx.content;
        Simulation sim = ctx.sim;
        AtomicInteger cenas = new AtomicInteger();

        String saida = Sessao.recarregarConteudo(ctx, copia, cenas::incrementAndGet);

        assertSame(conteudo, ctx.content, "o conteúdo antigo continua");
        assertSame(sim, ctx.sim, "a simulação antiga continua");
        assertEquals(0, cenas.get(), "a cena não é reconstruída");
        assertTrue(saida.contains("nada foi trocado"), saida);
        assertTrue(saida.contains("areas/areas.yaml"), "lista o problema: " + saida);
    }

    @Test
    void conteudoBomTrocaEMantemAPartida() {
        Contexto ctx = partida();
        ContentDb conteudo = ctx.content;
        Simulation sim = ctx.sim;
        var antes = sim.view();
        String area = antes.areaId(), hora = antes.clock().format();
        double x = antes.playerX(), y = antes.playerY();
        AtomicInteger cenas = new AtomicInteger();

        String saida = Sessao.recarregarConteudo(ctx, CONTENT, cenas::incrementAndGet);

        assertTrue(saida.startsWith("conteúdo recarregado"), saida);
        assertNotSame(conteudo, ctx.content);
        assertNotSame(sim, ctx.sim);
        assertEquals(1, cenas.get());
        assertEquals(area, ctx.sim.view().areaId());
        assertEquals(hora, ctx.sim.view().clock().format());
        assertEquals(x, ctx.sim.view().playerX(), 1e-9);
        assertEquals(y, ctx.sim.view().playerY(), 1e-9);
    }

    private static void copiar(Path de, Path para) throws IOException {
        try (Stream<Path> todos = Files.walk(de)) {
            for (Path p : (Iterable<Path>) todos::iterator) {
                Path alvo = para.resolve(de.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(alvo);
                else Files.copy(p, alvo);
            }
        }
    }
}
