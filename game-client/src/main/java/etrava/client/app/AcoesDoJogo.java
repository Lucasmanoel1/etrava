package etrava.client.app;

import etrava.client.ui.MenuUi;
import etrava.sim.api.SimEvent;
import etrava.sim.api.WorldView;
import java.util.List;

/** O que as classes extraídas precisam do jogo e não é estado: abrir tela, salvar, tratar eventos. Implementada pelo {@code EtravaGame}. */
public interface AcoesDoJogo {
    void chooseDialogue(int index);

    void openPause();

    List<MenuUi.Slot> saveSlots(boolean saving);

    String saveGame(String name);

    String loadGame(String name);

    String itemNames(List<String> ids);

    void handleEvents(List<SimEvent> events);

    void capturePrevious(WorldView v);

    boolean overInterface();

    /** As ações do menu (novo jogo, carregar, salvar), as mesmas que os botões chamam. */
    MenuUi.Actions menuActions();

    java.nio.file.Path savePath(String name);

    void captureThumb();

    void writeThumb(String name);

    /** Tira o jogo da pausa. */
    void despausar();

    void rebuildScene();

    void autosave();

    /** Ampulheta no cursor por um instante. */
    void comecarEspera();

    /** Solta o botão de ataque (o jogador deixou de atacar). */
    void pararAtaque();

    /** Onde está alguém agora, pelo desenho do quadro anterior, ou null. */
    double[] posicao(String id);
}
