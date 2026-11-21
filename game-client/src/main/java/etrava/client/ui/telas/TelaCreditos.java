package etrava.client.ui.telas;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import etrava.client.ui.Foco;
import etrava.client.ui.Tema;
import etrava.client.ui.Texts;
import etrava.client.ui.Ui;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Créditos (P0-03): um painel de pergaminho com as seções de {@code content/creditos.yaml}, rolagem e "Voltar"
 * (Esc ou Enter). Quem usa (o menu principal, a página do epílogo) coloca o painel na própria tela e diz o que
 * "Voltar" faz. Arquivo ausente ou ilegível: uma linha de "indisponível" e aviso no log, nunca exceção.
 */
public final class TelaCreditos {
    private static final Logger LOG = LoggerFactory.getLogger(TelaCreditos.class);

    private record Secao(String titulo, String autor, String licenca, List<String> linhas) {}

    private final Ui ui;
    private final Tema tema;
    private final Texts texts;
    private final Path arquivo;

    /** @param arquivo o {@code creditos.yaml} (na pasta de conteúdo) */
    public TelaCreditos(Ui ui, Texts texts, Path arquivo) {
        this.ui = ui;
        this.tema = ui.tema();
        this.texts = texts;
        this.arquivo = arquivo;
    }

    /** O arquivo de créditos de quem tem a pasta de assets: {@code content/} é vizinha de {@code assets/}. */
    public static Path arquivoDe(Path assetsDir) {
        return assetsDir.toAbsolutePath().resolveSibling("content").resolve("creditos.yaml");
    }

    /** Monta o painel, com o foco de teclado (Esc e o botão "Voltar" chamam {@code voltar}). */
    public Table montar(Runnable voltar) {
        Table painel = ui.painel(texts.get("creditos.titulo"));
        Foco foco = ui.foco().aoFechar(voltar);
        Table lista = new Table();
        lista.top().left();
        lista.defaults().left().growX();
        List<Secao> secoes = ler();
        if (secoes.isEmpty()) {
            lista.add(ui.paragrafo(texts.get("creditos.indisponivel"))).padBottom(6).row();
        }
        for (int i = 0; i < secoes.size(); i++) {
            Secao s = secoes.get(i);
            if (i > 0) lista.add(ui.divisoria()).padTop(6).padBottom(6).row();
            Label titulo = new Label(s.titulo(), tema.titulo);
            titulo.setWrap(true);
            lista.add(titulo).padBottom(4).row();
            String quem = juntar(s.autor(), s.licenca());
            if (!quem.isEmpty()) {
                Label l = new Label(quem, tema.tintaSuave);
                l.setWrap(true);
                lista.add(l).padBottom(4).row();
            }
            for (String linha : s.linhas()) lista.add(ui.paragrafo(linha)).padBottom(4).row();
        }
        painel.add(ui.rolagem(lista)).grow().padRight(2).row();
        TextButton b = ui.botao(texts.get("menu.voltar"), voltar);
        foco.adicionar(b);
        painel.add(b).left().padTop(6);
        painel.addActor(foco);
        return painel;
    }

    private static String juntar(String a, String b) {
        if (a.isEmpty()) return b;
        return b.isEmpty() ? a : a + " · " + b;
    }

    private List<Secao> ler() {
        List<Secao> out = new ArrayList<>();
        if (!Files.isRegularFile(arquivo)) {
            LOG.warn("Créditos: {} não existe; a tela mostrará o aviso", arquivo);
            return out;
        }
        try {
            JsonNode raiz = new ObjectMapper(new YAMLFactory()).readTree(arquivo.toFile());
            for (JsonNode n : raiz) {
                List<String> linhas = new ArrayList<>();
                for (JsonNode l : n.path("linhas")) linhas.add(l.asText());
                out.add(new Secao(n.path("secao").asText(""), n.path("autor").asText(""), n.path("licenca").asText(""), linhas));
            }
        } catch (Exception e) {
            LOG.warn("Créditos: não foi possível ler {} ({})", arquivo, e.getMessage());
            out.clear();
        }
        return out;
    }
}
