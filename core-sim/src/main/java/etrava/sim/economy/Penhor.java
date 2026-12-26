package etrava.sim.economy;

import etrava.sim.api.DialogueView;
import etrava.sim.api.SimEvent;
import etrava.sim.content.ContentDb;
import etrava.sim.content.CurrencyDef;
import etrava.sim.content.ItemDef;
import etrava.sim.world.ChronicleEntry;
import etrava.sim.world.DialogueSession;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

/**
 * O balcão de penhores (D-242): deixa-se uma peça, leva-se dinheiro, e ela volta a quem pagar dentro do prazo. Passado o
 * prazo, vai para a vitrine mais cara; depois some, vendida a outro. A situação sai do dia de hoje, então nada precisa
 * correr à meia-noite, e o estado mora em variáveis do mundo ({@code penhor.*}): vai no save sem campo novo.
 */
public final class Penhor {
    /** Por item: quanto custa resgatar, até que dia, e o desgaste que a peça tinha. */
    public static final String DEVE = "penhor.deve.", ATE = "penhor.ate.", USO = "penhor.uso.";
    /** Dias de prazo e, depois dele, dias na vitrine. */
    public static final int PRAZO = 7, VITRINE = 10;
    /** Adianta o mesmo que um comerciante pagaria sem conversa; a casa ganha no resgate. */
    static final double ADIANTA = Economy.SELL_RATIO, JURO = 0.25;
    /** Na vitrine, a peça custa este tanto do resgate. */
    static final int REVENDA = 2;
    private static final int POR_PAGINA = 6;

    private final World world;
    private final ContentDb content;
    private final Economy economy;
    private final DialogueSession s;
    private final List<Runnable> acoes = new ArrayList<>();
    private boolean fechar;
    private List<SimEvent> events;

    public Penhor(World world, ContentDb content, Economy economy, DialogueSession s) {
        this.world = world;
        this.content = content;
        this.economy = economy;
        this.s = s;
    }

    public void abrir() { menu(t("penhor.abre", "O que você perdeu hoje?")); }

    /** O jogador escolheu a opção {@code i}. Devolve true se a conversa acabou. */
    public boolean escolher(int i, List<SimEvent> events) {
        if (i < 0 || i >= acoes.size()) return false;
        this.events = events;
        s.history.add(new DialogueView.Line(t("dialogo.voce", "Você"), s.choices.get(i).text()));
        acoes.get(i).run();
        return fechar;
    }

    /** Quanto ele adianta pela peça; 0 = não aceita. */
    public int adianta(ItemDef item) {
        if (List.of("consumivel", "documento", "especial").contains(item.category())) return 0;
        return (int) Math.floor(item.value() * economy.regional(item) * ADIANTA * economy.desgaste().fatorVenda(item.id()));
    }

    static int resgate(int adiantado) { return adiantado + Math.max(1, (int) Math.ceil(adiantado * JURO)); }

    // ---------------------------------------------------------------- telas

    private void menu(String texto) {
        limpar();
        int hoje = world.clock.day();
        for (String id : guardados()) {
            ItemDef item = content.items().get(id);
            int deve = (int) world.var(DEVE + id), ate = (int) world.var(ATE + id);
            boolean noPrazo = hoje <= ate;
            int preco = noPrazo ? deve : deve * REVENDA;
            String linha = noPrazo ? t("penhor.resgatar", "Vim buscar: {item}. {preco}, {prazo}.")
                    : t("penhor.vitrine", "Aquilo na vitrine é meu: {item}. {preco}.");
            opcao(linha.replace("{item}", item.displayName()).replace("{preco}", dinheiro(preco)).replace("{prazo}", prazo(ate - hoje)),
                    () -> resgatar(item, preco, noPrazo));
        }
        opcao(t("penhor.empenhar", "Quero deixar uma coisa."), () -> pecas(0));
        opcao(t("penhor.sair", "Por hoje é só."), () -> fechar = true);
        dizer(texto);
    }

    private void pecas(int inicio) {
        List<ItemDef> aceita = aceitas();
        if (aceita.isEmpty()) {
            menu(t("penhor.nada", "Você não tem nada que eu queira, e olha que eu quero pouco."));
            return;
        }
        limpar();
        for (ItemDef item : aceita.subList(inicio, Math.min(aceita.size(), inicio + POR_PAGINA)))
            opcao(item.displayName() + ": " + dinheiro(adianta(item)) + ".", () -> empenhar(item));
        if (aceita.size() > POR_PAGINA) {
            int seguinte = inicio + POR_PAGINA < aceita.size() ? inicio + POR_PAGINA : 0;
            opcao(t("penhor.mais", "(mostrar outras coisas)"), () -> pecas(seguinte));
        }
        opcao(t("penhor.voltar", "Deixa para lá."), () -> menu(t("penhor.desistiu", "Todo mundo volta.")));
        dizer(t("penhor.regra", "Sete dias. Quem volta paga um pouco mais. Quem não volta, eu ponho na vitrine."));
    }

    /** O que o jogador tem e ele aceita, do mais caro ao mais barato; uma peça de cada tipo por vez. */
    private List<ItemDef> aceitas() {
        TreeSet<String> ids = new TreeSet<>(world.inventory.keySet());
        ids.addAll(world.equipment.values());
        ids.removeAll(guardados());
        List<ItemDef> l = new ArrayList<>();
        for (String id : ids) {
            ItemDef item = content.items().get(id);
            if (item != null && economy.count(id) > 0 && adianta(item) > 0) l.add(item);
        }
        l.sort(Comparator.comparingInt((ItemDef i) -> -adianta(i)).thenComparing(ItemDef::id));
        return l;
    }

    /** As peças do jogador que ainda estão na casa; as que já foram vendidas são esquecidas aqui. */
    private List<String> guardados() {
        List<String> l = new ArrayList<>();
        for (String v : new TreeSet<>(world.vars.keySet())) {
            if (!v.startsWith(ATE)) continue;
            String id = v.substring(ATE.length());
            if (world.clock.day() > world.var(v) + VITRINE || !content.items().containsKey(id)) esquecer(id);
            else l.add(id);
        }
        return l;
    }

    // ---------------------------------------------------------------- negócio

    private void empenhar(ItemDef item) {
        int valor = adianta(item);
        double uso = economy.desgaste().de(item.id());
        if (valor <= 0 || economy.take(item.id(), 1) < 1) {
            pecas(0);
            return;
        }
        world.vars.put(DEVE + item.id(), (double) resgate(valor));
        world.vars.put(ATE + item.id(), (double) world.clock.day() + PRAZO);
        if (uso > 0) world.vars.put(USO + item.id(), uso);
        pagar(valor, "Empenhou: " + item.displayName());
        menu(t("penhor.feito", "Etiqueta feita. São {preco} para levar de volta, e {prazo}.")
                .replace("{preco}", dinheiro(resgate(valor))).replace("{prazo}", prazo(PRAZO)));
    }

    private void resgatar(ItemDef item, int preco, boolean noPrazo) {
        if (world.dinheiro() < preco) {
            menu(t("penhor.falta", "Falta dinheiro. Olhar é de graça."));
            return;
        }
        boolean outra = economy.count(item.id()) > 0;
        double uso = world.var(USO + item.id());
        economy.give(item.id(), 1);
        if (uso > 0 && !outra) world.desgaste.put(item.id(), uso); // volta como saiu: penhor não é conserto
        esquecer(item.id());
        pagar(-preco, (noPrazo ? "Resgatou: " : "Comprou de volta: ") + item.displayName());
        menu(noPrazo ? t("penhor.devolve", "Inteiro, como veio. Confere na luz.")
                : t("penhor.recompra", "Atrasou, e a vitrine cobra a luz. Agora é seu outra vez."));
    }

    private void pagar(int muda, String cronica) {
        world.somar(muda);
        world.chronicle.add(new ChronicleEntry(world.clock.tick(), "penhor", s.npcId, cronica + " (" + dinheiro(Math.abs(muda)) + ")"));
        events.add(new SimEvent.GameSettled(s.npcId, muda)); // o som das moedas
    }

    private void esquecer(String id) {
        for (String v : List.of(DEVE, ATE, USO)) world.vars.remove(v + id);
    }

    // ---------------------------------------------------------------- escrita

    private void limpar() {
        s.choices.clear();
        s.choiceIndex.clear();
        acoes.clear();
        s.canContinue = false;
    }

    private void opcao(String texto, Runnable acao) {
        s.choices.add(new DialogueView.Choice(texto, null));
        s.choiceIndex.add(acoes.size());
        acoes.add(acao);
    }

    private void dizer(String texto) {
        s.text = texto;
        s.history.add(new DialogueView.Line(s.speakerName, texto));
    }

    /** Conta em dias que faltam: a data do calendário recomeça a cada mês. */
    private String prazo(int faltam) {
        return faltam <= 0 ? t("penhor.hoje", "só até hoje") : faltam == 1 ? t("penhor.falta_um", "falta 1 dia")
                : t("penhor.faltam", "faltam {n} dias").replace("{n}", String.valueOf(faltam));
    }

    private String t(String chave, String padrao) { return content.text(chave, padrao); }

    private String dinheiro(int n) {
        CurrencyDef c = content.currencies().get(world.moedaLocal());
        return n + " " + (c == null ? n == 1 ? "moeda" : "moedas" : n == 1 ? c.name() : c.plural());
    }
}
