package etrava.sim.world;

import etrava.sim.api.DialogueView;
import java.util.ArrayList;
import java.util.List;

/**
 * Conversa em andamento entre o jogador e um NPC. Não vai para o save: não se
 * salva no meio de uma conversa (RF-360).
 */
public final class DialogueSession implements DialogueView {
    public final String dialogueId;
    public final String npcId;
    public final String npcName;
    public final String portrait;
    public String nodeId;
    public String speakerName;
    public String text;
    /** Escolhas visíveis agora. */
    public final List<Choice> choices = new ArrayList<>();
    /** Índices, na definição do nó, das escolhas visíveis. */
    public final List<Integer> choiceIndex = new ArrayList<>();
    public boolean canContinue;
    public final List<Line> history = new ArrayList<>();

    /** Em {@link #choiceIndex}: a resposta própria da abertura, que não é escolha do nó. */
    public static final int RESPOSTA = -1;
    /** Em {@link #choiceIndex}: o convite para jogar Mentira (D-226). */
    public static final int CONVITE = -2;
    /** A partida de Mentira em curso nesta conversa, ou null. */
    public etrava.sim.jogo.Mesa jogo;
    /** O balcão de penhores aberto nesta conversa, ou null (D-242). */
    public etrava.sim.economy.Penhor penhor;
    /** Imprevisto do trabalho: sem quem fale, o texto é do narrador. */
    public boolean narrada;
    /** A abertura que espera a resposta do jogador, ou null. */
    public etrava.sim.content.OpeningsDef.Line resposta;

    /** O NPC ainda não disse a fala que recebe o jogador: o nó de início já ouvido troca o texto por uma abertura. */
    public boolean abrindo;
    /** A primeira fala não foi a do nó: as escolhas que respondem só a ela ({@code first}) somem (D-231). */
    public boolean outraFala;

    // ---- cena de grupo (F4-06); nada disto vai para o save
    /** Aberta por um efeito {@code scene}: o mundo corre, o avanço é por tempo e a vez de falar é de quem a fala manda. */
    public boolean cena;
    /** Quem fala agora e onde está; a simulação atualiza a posição a cada tick. */
    public String speakerId;
    public double speakerX;
    public double speakerY;
    /** Tick em que o nó segue sozinho; -1 = espera o jogador. */
    public long autoAt = -1;
    /** Ticks somados pelo efeito {@code esperar} ao nó em curso. */
    public long extraTicks;
    /** NPCs que a encenação mexeu; ao fim da cena voltam à agenda. */
    public final java.util.Set<String> encenados = new java.util.LinkedHashSet<>();
    /** Área da cena (a do efeito {@code scene}). */
    public String areaCena;
    /** Tick atual, atualizado pela simulação, só para calcular {@link #segundosRestantes()}. */
    public long agora;

    public DialogueSession(String dialogueId, String npcId, String npcName, String portrait) {
        this.dialogueId = dialogueId;
        this.npcId = npcId;
        this.npcName = npcName;
        this.portrait = portrait;
    }

    @Override public String npcId() { return npcId; }
    @Override public String npcName() { return npcName; }
    @Override public String portrait() { return portrait; }
    @Override public String speakerName() { return speakerName; }
    @Override public String text() { return text; }
    @Override public List<Choice> choices() { return choices; }
    @Override public boolean canContinue() { return canContinue; }
    @Override public List<Line> history() { return history; }
    @Override public boolean cena() { return cena; }
    @Override public etrava.sim.api.GameView jogo() { return jogo; }
    @Override public boolean balcao() { return penhor != null; }
    @Override public boolean narrada() { return narrada; }
    @Override public String speakerId() { return speakerId; }
    @Override public double speakerX() { return speakerX; }
    @Override public double speakerY() { return speakerY; }
    @Override public double segundosRestantes() {
        return autoAt < 0 ? 0 : Math.max(0, autoAt - agora) / (double) etrava.sim.time.GameClock.TICKS_PER_SECOND;
    }
}
