package etrava.sim.jogo;

import etrava.sim.api.DialogueView;
import etrava.sim.api.GameView;
import etrava.sim.api.SimEvent;
import etrava.sim.content.ContentDb;
import etrava.sim.content.CurrencyDef;
import etrava.sim.content.GameDef;
import etrava.sim.economy.Economy;
import etrava.sim.jogo.Mentira.Aposta;
import etrava.sim.rng.SplitMix64;
import etrava.sim.rules.Condition;
import etrava.sim.story.Story;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.DialogueSession;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Uma partida de {@link Mentira} dentro de uma conversa (D-226): escreve a fala e as escolhas na sessão e acerta o
 * dinheiro no fim. O mundo fica parado, como em qualquer conversa, e não se salva no meio.
 */
public final class Mesa implements GameView {
    /** Variáveis do mundo, por NPC: dia da última partida, quanto o jogador levou nele e gestos já desmascarados. */
    public static final String DIA = "jogo.dia.", LEVOU = "jogo.levou.", SALDO = "jogo.saldo.", SINAL = "jogo.sinal.";
    private static final String FLUXO = "jogo";
    private static final String[] QUANTOS = {"Nenhum", "Um", "Dois", "Três", "Quatro", "Cinco", "Seis"};
    private static final String[] FACES = {"", "um", "dois", "três", "quatro", "cinco", "seis"};
    private static final int CUSTO_DA_TRAPACA = -12;

    private enum Fase { VALOR, VEZ, MOSTRADA, FIM }

    private final World world;
    private final ContentDb content;
    private final Economy economy;
    private final Story story;
    private final DialogueSession s;
    private final GameDef def;
    private final SplitMix64 sorte;
    private Fase fase;
    private Mentira jogo;
    private int valor;
    private boolean trapaceou, comecaEle, perdiEu;
    private String gesto;
    /** O gesto da aposta na mesa é o que ele faz quando blefa? */
    private boolean gestoDeBlefe;
    /** O que cada escolha visível faz. */
    private final List<Runnable> acoes = new ArrayList<>();
    private final List<int[]> apostas = new ArrayList<>();
    private boolean fechar;
    private List<SimEvent> events;

    public Mesa(World world, ContentDb content, Economy economy, Story story, DialogueSession s, GameDef def) {
        this.world = world;
        this.content = content;
        this.economy = economy;
        this.story = story;
        this.s = s;
        this.def = def;
        this.sorte = world.fluxos.de(FLUXO);
    }

    // ---------------------------------------------------------------- o que a tela lê

    @Override public List<Integer> mine() { return jogo == null ? List.of() : lista(jogo.meus, false); }
    @Override public List<Integer> theirs() { return jogo == null ? List.of() : lista(jogo.dele, fase == Fase.VEZ); }
    @Override public int bidCount() { return jogo == null || jogo.aposta == null ? 0 : jogo.aposta.quantos(); }
    @Override public int bidFace() { return jogo == null || jogo.aposta == null ? 0 : jogo.aposta.face(); }
    @Override public boolean bidMine() { return jogo != null && jogo.apostaMinha; }
    @Override public int stake() { return valor; }
    @Override public List<int[]> bids() { return apostas; }
    @Override public String gesture() { return gesto; }

    private static List<Integer> lista(int[] dados, boolean cobertos) {
        List<Integer> l = new ArrayList<>();
        for (int d : dados) l.add(cobertos ? 0 : d);
        return l;
    }

    // ---------------------------------------------------------------- partida

    /** Senta à mesa: escolher quanto vale. */
    public void abrir(List<SimEvent> events) {
        this.events = events;
        escolherValor(fala("abre"));
    }

    /** O jogador escolheu a opção {@code i}. Devolve true se a conversa acabou. */
    public boolean escolher(int i, List<SimEvent> events) {
        if (i < 0 || i >= acoes.size()) return false;
        this.events = events;
        s.history.add(new DialogueView.Line(content.text("dialogo.voce", "Você"), s.choices.get(i).text()));
        Runnable acao = acoes.get(i);
        acao.run();
        return fechar;
    }

    /** O jogador virou as costas: no meio da partida, a aposta fica na mesa; com o último dado dele já perdido, é do jogador. */
    public void abandonar(List<SimEvent> events) {
        this.events = events;
        if (fase == Fase.MOSTRADA) {
            jogo.tirarDado(perdiEu);
            acertar(jogo.dele.length == 0, jogo.meus.length > 0 && jogo.dele.length > 0);
        } else if (fase == Fase.VEZ) acertar(false, true);
    }

    private void escolherValor(String texto) {
        fase = Fase.VALOR;
        jogo = null;
        valor = 0;
        gesto = null;
        limpar();
        int resta = def.purse() - levouHoje();
        for (int v : def.stakeList()) {
            if (v > resta || v > world.dinheiro()) continue;
            opcao(dinheiro(v) + ".", null, null, () -> comecar(v));
        }
        boolean joga = !acoes.isEmpty();
        if (joga) opcao(content.text("jogo.como", "Como é que se joga?"), null, null, () -> escolherValor(content.text("jogo.regras", "Copo, dados, mentira.")));
        opcao(joga ? content.text("jogo.nao", "Hoje não.") : content.text("jogo.sair", "Fica para outro dia."), null, null, () -> fechar = true);
        String porque = joga ? texto : resta < menor() ? fala("quebrado") : content.text("jogo.sem_dinheiro", "Sem moeda não tem mesa.");
        dizer(porque);
    }

    private int menor() { return def.stakeList().stream().mapToInt(Integer::intValue).min().orElse(1); }

    private int levouHoje() {
        return (int) world.var(DIA + def.npc()) == world.clock.day() ? (int) world.var(LEVOU + def.npc()) : 0;
    }

    private void comecar(int quanto) {
        valor = quanto;
        trapaceou = false;
        jogo = new Mentira(sorte, def.bluff(), def.doubt(), def.loaded());
        comecaEle = sorte.chance(0.5);
        rodada("");
    }

    private void rodada(String antes) {
        events.add(new SimEvent.DiceRolled());
        gesto = null;
        if (comecaEle) vezDele(antes);
        else vezMinha(antes + content.text("jogo.comeca", "Os copos batem na mesa. Você começa."));
    }

    private void vezDele(String antes) {
        Aposta a = jogo.jogadaDele();
        if (a == null) {
            mostrar(false, fala("duvida"));
            return;
        }
        boolean blefe = jogo.blefando(a);
        jogo.apostar(a, false);
        gestoDeBlefe = sorte.chance(blefe ? def.clarity() : 0.10);
        List<String> h = def.habitList();
        gesto = gestoDeBlefe ? def.tell() : h.isEmpty() || sorte.chance(0.35) ? null : h.get(sorte.nextInt(h.size()));
        if (gestoDeBlefe && world.var(SINAL + def.npc()) >= vezesParaNotar())
            gesto = gesto + " " + content.text("jogo.ja_viu", "Você já viu isso, e da outra vez não havia nada embaixo.");
        String extra = sorte.chance(0.5) ? " " + fala("aposta") : "";
        vezMinha(antes + voz(a) + extra);
    }

    /** Quem observa bem reconhece o gesto mais cedo. */
    private int vezesParaNotar() {
        double obs = economy.skill(Economy.OBSERVATION);
        return obs >= 35 ? 1 : obs >= 15 ? 2 : 3;
    }

    private void vezMinha(String texto) {
        fase = Fase.VEZ;
        limpar();
        for (Aposta a : jogo.possiveis()) {
            opcao(voz(a), null, a, () -> {
                jogo.apostar(a, true);
                vezDele("");
            });
        }
        if (jogo.aposta != null) opcao(content.text("jogo.mentira", "Mentira."), null, null, () -> mostrar(true, ""));
        int[] virada = virada();
        if (!trapaceou && virada != null) {
            Condition.Roll teste = new Condition.Roll("oficio", 0.45);
            opcao(content.text("jogo.virar", "(virar um dado para o") + " " + FACES[virada[1]] + ")", story.risco(teste), null,
                    () -> virar(virada, teste));
        }
        opcao(content.text("jogo.largar", "(largar a mesa)"), null, null, () -> {
            acertar(false, true);
            fechar = true;
        });
        dizer(texto);
    }

    /** O dado que vale a pena virar e a face: a da aposta na mesa ou a que o jogador mais tem. */
    private int[] virada() {
        int face = jogo.aposta != null ? jogo.aposta.face() : 0;
        if (face == 0)
            for (int f = 1; f <= 6; f++)
                if (face == 0 || Mentira.contar(jogo.meus, f) >= Mentira.contar(jogo.meus, face)) face = f;
        for (int i = 0; i < jogo.meus.length; i++) if (jogo.meus[i] != face) return new int[] {i, face};
        return null;
    }

    private void virar(int[] qual, Condition.Roll teste) {
        trapaceou = true;
        if (story.test(teste, def.npc())) {
            jogo.meus[qual[0]] = qual[1];
            vezMinha(content.text("jogo.virou", "O dedo passa, o dado muda, ninguém olhou."));
            return;
        }
        world.somar(-Math.min(valor, world.dinheiro()));
        story.addOpinion(def.npc(), CUSTO_DA_TRAPACA);
        world.vars.put(DIA + def.npc(), (double) world.clock.day());
        world.vars.put(LEVOU + def.npc(), (double) def.purse()); // hoje não joga mais com você
        registrar("Pego virando um dado contra " + s.npcName);
        fim(fala("flagrou"), false);
    }

    /** Alguém chamou de mentira: os copos sobem, e quem errou perde um dado. */
    private void mostrar(boolean euChamei, String antes) {
        Aposta a = jogo.aposta;
        boolean mentira = jogo.eraMentira();
        perdiEu = mentira == jogo.apostaMinha;
        int havia = jogo.verdade();
        fase = Fase.MOSTRADA;
        if (euChamei && mentira) {
            economy.train(Economy.OBSERVATION, 0.4);
            if (gestoDeBlefe) world.vars.merge(SINAL + def.npc(), 1.0, Double::sum);
        }
        gesto = null;
        events.add(new SimEvent.DiceShown(!perdiEu));
        limpar();
        String conta = content.text("jogo.mostra", "Copos para cima.") + " " + (havia == 0 ? "Nenhum" : QUANTOS[havia]) + " no "
                + FACES[a.face()] + ", e a aposta era " + QUANTOS[a.quantos()].toLowerCase(Locale.ROOT) + ". "
                + (perdiEu ? content.text("jogo.perdi_dado", "Você perde um dado.") : content.text("jogo.perdeu_dado", "Ele perde um dado.").replace("Ele", s.npcName));
        opcao(content.text("jogo.segue", "(seguir)"), null, null, () -> {
            jogo.tirarDado(perdiEu);
            comecaEle = !perdiEu;
            if (jogo.meus.length == 0) {
                acertar(false, false);
                fim(fala("ganhou"), true);
            } else if (jogo.dele.length == 0) {
                acertar(true, false);
                fim(fala("perdeu"), true);
            } else {
                jogo.rolar();
                rodada("");
            }
        });
        String dele = sorte.chance(0.6) ? " " + fala(perdiEu ? "ganha_dado" : "perde_dado") : "";
        dizer((antes.isEmpty() ? "" : antes + " ") + conta + dele);
    }

    /** Acerta a aposta. A companhia só conta na primeira partida do dia com cada um, e nunca para quem larga a mesa (D-230). */
    private void acertar(boolean ganhei, boolean largou) {
        boolean primeira = (int) world.var(DIA + def.npc()) != world.clock.day();
        int muda = ganhei ? valor : -Math.min(valor, world.dinheiro());
        int antes = levouHoje();
        world.somar(muda);
        world.vars.put(DIA + def.npc(), (double) world.clock.day());
        world.vars.put(LEVOU + def.npc(), (double) (antes + muda));
        world.vars.merge(SALDO + def.npc(), (double) muda, Double::sum);
        if (primeira && !largou) {
            story.addOpinion(def.npc(), ganhei ? -1 : 1);
            economy.train("labia", ganhei ? 0.6 : 0.3);
        }
        registrar((ganhei ? "Ganhou " : "Perdeu ") + Math.abs(muda) + " nos dados com " + s.npcName);
        events.add(new SimEvent.GameSettled(def.npc(), muda));
    }

    private void registrar(String texto) {
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), "jogo", def.npc(), texto));
    }

    private void fim(String texto, boolean outra) {
        fase = Fase.FIM;
        gesto = null;
        limpar();
        if (outra) opcao(content.text("jogo.outra", "Outra."), null, null, () -> escolherValor(content.text("jogo.quanto", "Quanto?")));
        opcao(content.text("jogo.levantar", "(levantar da mesa)"), null, null, () -> fechar = true);
        dizer(texto);
    }

    // ---------------------------------------------------------------- escrita

    private void limpar() {
        s.choices.clear();
        s.choiceIndex.clear();
        acoes.clear();
        apostas.clear();
        s.canContinue = false;
    }

    private void opcao(String texto, String tag, Aposta a, Runnable acao) {
        s.choices.add(new DialogueView.Choice(texto, tag));
        s.choiceIndex.add(acoes.size());
        acoes.add(acao);
        apostas.add(a == null ? null : new int[] {a.quantos(), a.face()});
    }

    private void dizer(String texto) {
        s.text = texto;
        s.history.add(new DialogueView.Line(s.speakerName, texto));
    }

    /** "Três no quatro." */
    private static String voz(Aposta a) { return QUANTOS[a.quantos()] + " no " + FACES[a.face()] + "."; }

    private String fala(String momento) {
        List<String> l = def.lines(momento);
        return l.isEmpty() ? "…" : l.get(sorte.nextInt(l.size()));
    }

    private String dinheiro(int n) {
        CurrencyDef c = content.currencies().get(world.moedaLocal());
        return n + " " + (c == null ? n == 1 ? "moeda" : "moedas" : n == 1 ? c.name() : c.plural());
    }
}
