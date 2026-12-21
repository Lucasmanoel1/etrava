package etrava.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.utils.viewport.ScreenViewport;
import etrava.client.Headless;
import etrava.client.assets.Assets;
import etrava.sim.api.Command;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import etrava.sim.content.PracticeDef;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** S3: a aba de práticas mostra o custo e pede confirmação antes de fazer; aflição tem sinal, frase e ícone. */
class PraticasNaTelaTest {
    private static final Path CONTEUDO = Path.of(System.getProperty("etrava.content")), ARTE = Path.of(System.getProperty("etrava.assets"));
    private static ContentDb content;
    private static Texts texts;

    @BeforeAll
    static void load() {
        Headless.start();
        content = ContentDb.load(CONTEUDO);
        texts = new Texts(CONTEUDO);
    }

    private static List<Command> apertar(Simulation sim, int botao, int vezes) {
        Headless.screen(1280, 720);
        Assets assets = new Assets(ARTE);
        GameUi ui = new GameUi(new Fonts(ARTE, assets.manifest()).text(1f), assets, content, texts,
                new UiStage(new ScreenViewport(), Headless.batch()));
        ui.resize(1280, 720);
        List<Command> pedidos = new ArrayList<>();
        ui.onCommand(pedidos::add);
        ui.toggleNotebook();
        ui.notebookTabTo(6);
        ui.render(sim.view(), null, null, 0);
        for (int i = 0; i < vezes; i++) ui.notebookAction(botao);
        assertEquals(vezes < 2, ui.notebookOpen(), "o caderno só fecha quando a prática começa");
        return pedidos;
    }

    @Test
    void oPrimeiroApertoAvisaEOSegundoFaz() {
        Simulation sim = Simulation.newGame(content, 7, null);
        sim.stateWorld().practices.add("fechar_corte");
        sim.stateWorld().inventory.put("no_de_cobre", 1);
        assertTrue(apertar(sim, 1, 1).isEmpty());
        assertEquals(List.of(new Command.Practice("fechar_corte", null, false)), apertar(sim, 1, 2));
        assertEquals(List.of(new Command.Practice("fechar_corte", null, true)), apertar(sim, 2, 2));
    }

    @Test
    void sinalMostraAAflicaoMaisAdiantada() {
        Simulation sim = Simulation.newGame(content, 7, null);
        assertNull(Sinal.de(content, sim.view(), "belmiro"));
        sim.stateWorld().afflictions.put("belmiro", new java.util.TreeMap<>(Map.of("insonia", 6.0, "febre", 2.0)));
        assertEquals(new Sinal("exausto", "sono", 2), Sinal.de(content, sim.view(), "belmiro"));
    }

    @Test
    void todaAflicaoECustoTemFraseEIcone() {
        List<String> chaves = new ArrayList<>(List.of("pratica.passou", "aflicao.voce.passou"));
        for (var a : content.afflictions().values())
            for (var s : a.stageList()) chaves.addAll(List.of("aflicao." + s.tag(), "aflicao.voce." + s.tag()));
        for (String b : PracticeDef.BEARERS) if (!b.equals("redirected")) chaves.add("pratica.fica." + b);
        for (String k : PracticeDef.KINDS) {
            chaves.add("custo." + k);
            assertTrue(Files.exists(ARTE.resolve("ui/ornado/custo_" + k + ".png")), k);
        }
        for (String c : chaves) {
            assertNotEquals(c, texts.get(c));
            assertFalse(texts.get(c).isBlank(), c);
        }
    }
}
