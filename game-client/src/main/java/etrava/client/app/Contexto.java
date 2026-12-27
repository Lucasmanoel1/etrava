package etrava.client.app;

import com.badlogic.gdx.InputMultiplexer;
import etrava.client.LaunchOptions;
import etrava.client.camera.CameraRig;
import etrava.client.debug.DebugConsole;
import etrava.client.debug.MassaVt08;
import etrava.client.render.SceneRenderer;
import etrava.client.ui.GameUi;
import etrava.client.ui.Hud;
import etrava.client.ui.MenuUi;
import etrava.client.ui.Texts;
import etrava.sim.api.Simulation;
import etrava.sim.content.ContentDb;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Estado compartilhado do cliente: o que as classes extraídas de {@code EtravaGame} leem e trocam.
 * Os campos mutáveis (a {@link Simulation} troca a cada novo jogo) ficam aqui, nunca copiados.
 */
public final class Contexto {
    /** Depuração e capturas: como se Alt estivesse apertado (D-227). */
    public boolean mostrarNomes;
    public LaunchOptions options;
    public ContentDb content;
    public Simulation sim;
    public SceneRenderer scene;
    /** F8-02: o clima na tela e o tempo forçado pelo console (comando {@code clima}); null = o sorteio do motor. */
    public etrava.client.render.ClimaTela clima = new etrava.client.render.ClimaTela();
    public String climaForcado;
    /** F8-02: a área atual é de fora (a mesma regra do ciclo dia/noite). */
    public boolean areaDeFora = true;
    public CameraRig camera;
    public MassaVt08 massa;
    public DebugConsole console;
    /** Fator do tempo de simulação (comando {@code vel}). */
    public float timeScale = 1f;
    public boolean showCollision;
    public boolean showHud = true;
    /** O jogo está pausado pelo jogador (Espaço). */
    public boolean paused;
    /** Posições do tick anterior, por personagem, para interpolar o desenho. */
    public final Map<String, double[]> previous = new HashMap<>();
    public GameUi ui;
    public MenuUi menu;
    public final InputMultiplexer menuInput = new InputMultiplexer();
    public Texts texts;
    /** D-215 (console `carinho`): quadros que ainda valem para achar um bicho manso por perto. */
    public int procurarBicho;
    /** Segundos que ainda faltam do escurecer de chegada, e o nome do lugar. */
    public float chegadaT;
    public String chegadaNome;
    public static final float CHEGADA = 1.1f;
    /** Legendas sobre quem fala: {NPC, texto, segundos restantes}. */
    public final List<Object[]> balloons = new ArrayList<>();
    /** Fala com o passante mais perto (vezes, aparência ou null), para console e capturas (D-240); posta pela Entrada. */
    public java.util.function.BiFunction<Integer, String, String> cutucar;
    /** V7: o HUD no tema novo e o cursor do mouse. */
    public Hud hud;
    public etrava.client.assets.Assets assets;
    public etrava.client.Settings settings;
    public etrava.client.audio.AudioPlayer audio;
    /** R1-07: quem apresenta os eventos (o console de capturas abre a tela de viagem por ele). */
    public Apresentador apres;
}
