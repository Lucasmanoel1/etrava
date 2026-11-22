package etrava.client.ui.telas;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import etrava.client.ui.Foco;
import etrava.client.ui.Tema;
import etrava.client.ui.Texts;
import etrava.client.ui.Ui;
import etrava.sim.api.Command;
import etrava.sim.api.SimEvent;
import etrava.sim.content.CaravanDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.DangerDef;
import etrava.sim.content.RouteDef;
import etrava.sim.time.GameClock;
import etrava.sim.world.CaravanState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A tela de viagem (R1-07, ARQUITETURA §2.7). Duas partes:
 * <ul>
 *   <li><b>o painel</b>, aberto por {@code TravelOffered}: os lugares de destino pelo nome, as horas a pé e o
 *   risco em palavras (nunca número), com "Ir a pé" e "Ficar". Esc fecha sem viajar; tudo anda pelo teclado
 *   ({@link Foco});</li>
 *   <li><b>a estrada</b>, durante a viagem: a tela escurece, o relógio fica no canto e cada
 *   {@code TravelProgress} com linha vira uma linha de texto. {@code TravelEnded} clareia e fecha.</li>
 * </ul>
 * A viagem inteira pode chegar num lote só (a simulação anda hora a hora dentro de um passo): as linhas
 * entram numa fila e aparecem uma a uma, no ritmo da leitura, e o relógio acompanha a hora de cada uma.
 */
public final class TelaViagem {
    /** Um destino do painel: o lugar, o nome, as horas a pé ({@code NaN} = sem rota conhecida) e a chave do risco. */
    public record Destino(String id, String nome, double horas, String chaveRisco) {}

    /**
     * Uma caravana que sai do lugar do jogador (R3-07). O jogador nunca vê a hora exata: só {@code chaveQuando}
     * ({@code viagem.caravana.*}) e, quando cabe, {@code dias}.
     *
     * @param destino     o outro extremo da caravana
     * @param destinoNome o nome dele
     * @param trabalho    trabalho que paga a passagem, ou null
     */
    public record CaravanaSaindo(String id, String nome, String destino, String destinoNome, long ticksAteSair,
            long ticksPorHora, String chaveQuando, int dias, int tarifa, String trabalho) {
        /** Falta no máximo uma hora: dá para ir com ela. */
        public boolean podeIr() { return ticksAteSair <= ticksPorHora; }

        /** Horas de espera para chegar a menos de uma hora da partida (0 = já está). */
        public int horasParaEsperar() {
            return podeIr() ? 0 : (int) ((ticksAteSair + ticksPorHora - 1) / ticksPorHora) - 1;
        }
    }

    /** Um trecho, para o risco: horas, chance de encontro por hora e o fator da noite. */
    public record Perna(double horas, double porHora, double fatorNoite) {}

    /** Chance de encontro na viagem inteira (de noite) abaixo disto: estrada vazia. */
    static final double LIMIAR_VAZIA = 0.10;
    /** Chance de dia abaixo disto (e de noite acima da vazia): perigosa só à noite. */
    static final double LIMIAR_PERIGOSA = 0.25;
    /** Chance de dia acima disto: poucos fazem sozinhos. */
    static final double LIMIAR_MUITO = 0.60;

    /** Segundos entre uma linha da estrada e a seguinte; hora sem linha anda mais depressa. */
    private static final float PASSO_LINHA = 0.9f, PASSO_HORA = 0.2f, SEGURA_FIM = 1.4f, FADE = 0.6f;
    private static final int LINHAS_VISIVEIS = 8;
    private static final float ESCURO = 0.96f;

    private final Ui ui;
    private final Tema tema;
    private final Texts texts;
    private final Stage stage;
    private final Consumer<Command> comando;

    private final Table painelRaiz = new Table();
    private final Table estradaRaiz;
    private final Label.LabelStyle claro, claroSuave, tituloClaro;

    private List<Destino> destinos = List.of();
    private List<CaravanaSaindo> caravanas = List.of();
    private Runnable aoEsperar = () -> {};
    private int escolhido;
    private boolean painelAberto;

    // ---- estrada
    private boolean naEstrada, terminou;
    private String destinoNome;
    private final Deque<SimEvent.TravelProgress> fila = new ArrayDeque<>();
    private final List<String> linhas = new ArrayList<>();
    private float espera, segura;
    private double horasMostradas, horasTotal, horasDoLote;
    private long tickDoLote, ticksPorHora, ticksPorDia = GameClock.DEFAULT_TICKS_PER_DAY;
    private Label relogio, titulo, progresso;
    private Table listaLinhas;
    private static Texture escuro;

    public TelaViagem(Ui ui, Texts texts, Stage stage, Consumer<Command> comando) {
        this.ui = ui;
        this.tema = ui.tema();
        this.texts = texts;
        this.stage = stage;
        this.comando = comando;
        claro = new Label.LabelStyle(tema.fonte, tema.cor("tinta_clara"));
        Color suave = tema.cor("tinta_clara");
        suave.a = 0.7f;
        claroSuave = new Label.LabelStyle(tema.fonte, suave);
        tituloClaro = new Label.LabelStyle(tema.titulo.font, tema.cor("tinta_clara"));
        painelRaiz.setFillParent(true);
        painelRaiz.center();
        Ui.esconder(painelRaiz);
        estradaRaiz = new Table() {
            @Override
            public void act(float delta) {
                super.act(delta);
                andarEstrada(delta);
            }
        };
        estradaRaiz.setFillParent(true);
        estradaRaiz.setTouchable(Touchable.enabled); // o clique não atravessa para o cenário
        Ui.esconder(estradaRaiz);
    }

    /** As duas raízes, para pôr no Stage (a estrada por cima do painel). */
    public List<Actor> raizes() { return List.of(painelRaiz, estradaRaiz); }

    public Stage stage() { return stage; }

    public boolean painelAberto() { return painelAberto; }

    public boolean naEstrada() { return naEstrada; }

    // ---------------------------------------------------------------- dados (sem tela: testável)

    /** O risco em palavras: a chave de texto ({@code viagem.risco.*}) pela chance de encontro na viagem inteira. */
    public static String chaveDeRisco(List<Perna> pernas) {
        double semDia = 1, semNoite = 1;
        for (Perna p : pernas) {
            double h = Math.max(0, p.horas());
            double dia = Math.min(1, Math.max(0, p.porHora()));
            double noite = Math.min(1, dia * Math.max(1, p.fatorNoite()));
            semDia *= Math.pow(1 - dia, h);
            semNoite *= Math.pow(1 - noite, h);
        }
        double pDia = 1 - semDia, pNoite = 1 - semNoite;
        if (pNoite < LIMIAR_VAZIA) return "viagem.risco.vazia";
        if (pDia < LIMIAR_PERIGOSA) return "viagem.risco.noite";
        if (pDia < LIMIAR_MUITO) return "viagem.risco.perigosa";
        return "viagem.risco.muito";
    }

    /** Os trechos de uma rota que levam da saída ({@code area/ponto}) ao lugar {@code destino}; null se nenhum. */
    public static List<RouteDef.Leg> trajeto(ContentDb content, String saida, String destino) {
        for (RouteDef rota : content.routes().values()) {
            List<RouteDef.Leg> ida = rota.legList();
            List<RouteDef.Leg> achou = trajeto(content, ida, saida, destino);
            if (achou != null) return achou;
            if (rota.backwards()) {
                List<RouteDef.Leg> volta = new ArrayList<>();
                for (int i = ida.size() - 1; i >= 0; i--) {
                    RouteDef.Leg l = ida.get(i);
                    volta.add(new RouteDef.Leg(l.to(), l.from(), l.hours(), l.danger()));
                }
                achou = trajeto(content, volta, saida, destino);
                if (achou != null) return achou;
            }
        }
        return null;
    }

    private static List<RouteDef.Leg> trajeto(ContentDb content, List<RouteDef.Leg> legs, String saida, String destino) {
        for (int i = 0; i < legs.size(); i++) {
            if (!saida.equals(legs.get(i).from())) continue;
            List<RouteDef.Leg> acc = new ArrayList<>();
            for (int j = i; j < legs.size(); j++) {
                RouteDef.Leg l = legs.get(j);
                acc.add(l);
                if (destino.equals(lugarDe(content, l.to()))) return acc;
                if (j + 1 < legs.size() && !area(legs.get(j + 1).from()).equals(area(l.to()))) break;
            }
        }
        return null;
    }

    private static String area(String ponto) {
        int barra = ponto == null ? -1 : ponto.indexOf('/');
        return ponto == null ? "" : barra < 0 ? ponto : ponto.substring(0, barra);
    }

    /** O lugar de um {@code area/ponto}: o {@code location} da área (ou a própria área, se ela for um lugar). */
    private static String lugarDe(ContentDb content, String ponto) {
        String a = area(ponto);
        var entrada = content.areaEntry(a);
        if (entrada != null && entrada.location() != null) return entrada.location();
        return content.locations().containsKey(a) ? a : null;
    }

    /** Os destinos do painel para um {@code TravelOffered}: nome, horas somadas da rota e risco dos perigos dela. */
    public static List<Destino> destinos(ContentDb content, String areaAtual, String saida, List<String> ids) {
        String ponto = saida == null ? "" : saida.indexOf('/') < 0 && areaAtual != null ? areaAtual + "/" + saida : saida;
        List<Destino> out = new ArrayList<>();
        for (String id : ids) {
            var lugar = content.locations().get(id);
            String nome = lugar != null ? lugar.displayName() : id;
            List<RouteDef.Leg> legs = trajeto(content, ponto, id);
            if (legs == null) {
                out.add(new Destino(id, nome, Double.NaN, null));
                continue;
            }
            double horas = 0;
            List<Perna> pernas = new ArrayList<>();
            for (RouteDef.Leg l : legs) {
                horas += l.hours();
                DangerDef d = l.danger() == null ? null : content.dangers().get(l.danger());
                pernas.add(new Perna(l.hours(), d == null ? 0 : d.perHour(), d == null ? 1 : d.nightFactor()));
            }
            out.add(new Destino(id, nome, horas, chaveDeRisco(pernas)));
        }
        return out;
    }

    /**
     * As caravanas que saem de {@code lugar} (R3-07): as paradas ali esperando a partida, ou a primeira partida
     * de quem nunca saiu. Sem hora exata: {@code chaveQuando} em palavras.
     */
    public static List<CaravanaSaindo> caravanasDaqui(ContentDb content, Map<String, CaravanState> estados,
            GameClock agora, String lugar) {
        List<CaravanaSaindo> out = new ArrayList<>();
        if (lugar == null) return out;
        long dia = agora.ticksPerDay(), porHora = agora.ticksPerHour();
        for (CaravanDef def : content.caravans().values()) {
            if (def.endList().size() != 2 || !def.endList().contains(lugar) || def.cycle() == null) continue;
            CaravanState s = estados.get(def.id());
            long sai;
            if (s == null) {
                if (!def.endList().get(0).equals(lugar)) continue;
                sai = (def.cycle().firstDay() - 1L) * dia + def.cycle().departHour() * porHora;
            } else if (s.emFase(CaravanState.ESPERANDO) && lugar.equals(s.lugar)) {
                sai = s.saiNoTick; // -1 (não calculado): já pode sair
            } else if ((s.emFase(CaravanState.PARADA) || s.emFase(CaravanState.PERDIDA)) && lugar.equals(s.lugar)) {
                sai = s.saiNoTick;
            } else {
                continue; // viajando, ou parada no outro extremo
            }
            long falta = Math.max(0, sai - agora.tick());
            long tickDaSaida = agora.tick() + falta;
            int dias = (int) (tickDaSaida / dia - agora.tick() / dia);
            int horaDaSaida = (int) (tickDaSaida % dia / porHora);
            String chave;
            if (falta <= porHora) chave = "viagem.caravana.ja";
            else if (dias == 0) chave = "viagem.caravana.hoje";
            else if (dias == 1) chave = horaDaSaida < 12 ? "viagem.caravana.amanha_cedo" : "viagem.caravana.amanha";
            else chave = "viagem.caravana.dias";
            String outro = def.endList().get(0).equals(lugar) ? def.endList().get(1) : def.endList().get(0);
            var lugarOutro = content.locations().get(outro);
            out.add(new CaravanaSaindo(def.id(), def.displayName(), outro, lugarOutro != null ? lugarOutro.displayName() : outro,
                    falta, porHora, chave, dias, def.join() == null ? 0 : def.join().fare(),
                    def.join() == null ? null : def.join().job()));
        }
        return out;
    }

    /** "6", "6,5". */
    static String horas(double h) {
        if (Math.abs(h - Math.rint(h)) < 0.05) return Long.toString(Math.round(h));
        return String.format(Locale.ROOT, "%.1f", h).replace('.', ',');
    }

    // ---------------------------------------------------------------- o painel

    /** Abre o painel com os destinos oferecidos (o primeiro já escolhido). */
    public void oferecer(List<Destino> lista) { oferecer(lista, List.of()); }

    /** Abre o painel com os destinos a pé e as caravanas que saem dali (R3-07). */
    public void oferecer(List<Destino> lista, List<CaravanaSaindo> saindo) {
        if (naEstrada) return;
        destinos = List.copyOf(lista);
        caravanas = List.copyOf(saindo);
        escolhido = 0;
        painelAberto = true;
        montarPainel(-1);
        Ui.mostrar(painelRaiz, true);
        painelRaiz.toFront();
    }

    /** Avisado quando o jogador manda esperar uma caravana (para reabrir o painel depois da espera). */
    public void aoEsperar(Runnable r) { aoEsperar = r == null ? () -> {} : r; }

    public void fecharPainel() {
        painelAberto = false;
        Ui.esconder(painelRaiz);
    }

    /** Esc: fecha o painel sem viajar; na estrada a tecla é engolida (a viagem não se desfaz). Devolve se tratou. */
    public boolean esc() {
        if (painelAberto) {
            fecharPainel();
            return true;
        }
        return naEstrada;
    }

    private void escolher(int i, Foco foco) {
        escolhido = i;
        int focoAntes = foco == null ? -1 : foco.indice();
        montarPainel(focoAntes);
    }

    private void irAPe() {
        if (escolhido < 0 || escolhido >= destinos.size()) return;
        Destino d = destinos.get(escolhido);
        destinoNome = d.nome();
        fecharPainel();
        comando.accept(new Command.Travel(d.id(), "a_pe"));
    }

    private void esperarCaravana(CaravanaSaindo c) {
        int horas = c.horasParaEsperar();
        fecharPainel();
        for (int i = 0; i < horas; i += 12) comando.accept(new Command.Wait(Math.min(12, horas - i)));
        aoEsperar.run();
    }

    private void irComCaravana(CaravanaSaindo c) {
        destinoNome = c.destinoNome();
        fecharPainel();
        comando.accept(new Command.Travel(c.destino(), "caravana:" + c.id()));
    }

    private void montarCaravanas(Table painel, Foco foco) {
        painel.add(ui.divisoria()).growX().padTop(4).padBottom(4).row();
        painel.add(new Label(texts.get("viagem.caravanas"), tema.ferrugem)).left().padBottom(2).row();
        for (CaravanaSaindo c : caravanas) {
            Table linha = new Table();
            linha.pad(2, 6, 2, 6);
            linha.add(new Label(texts.get("viagem.caravana.nome", c.nome(), c.destinoNome()), tema.tinta)).left().growX().row();
            linha.add(new Label(texts.get(c.chaveQuando(), c.dias()), tema.tintaSuave)).left().growX().row();
            if (c.podeIr()) {
                String paga = c.tarifa() > 0 ? texts.get("viagem.passagem",
                        c.tarifa() == 1 ? texts.get("moeda.uma") : texts.get("moeda.varias", c.tarifa())) : null;
                String ou = c.trabalho() != null ? texts.get("viagem.trabalhando") : null;
                String detalhe = paga != null && ou != null ? texts.get("viagem.paga_ou", paga, ou) : paga != null ? paga : ou;
                if (detalhe != null) {
                    Label l = new Label(detalhe, tema.tintaSuave);
                    l.setWrap(true);
                    linha.add(l).left().growX().row();
                }
            }
            Table botoes = new Table();
            if (c.horasParaEsperar() > 0) {
                TextButton esperar = ui.botao(texts.get("viagem.esperar_caravana"), () -> esperarCaravana(c));
                foco.adicionar(esperar);
                botoes.add(esperar).padRight(8);
            }
            if (c.podeIr()) {
                TextButton ir = ui.botao(texts.get("viagem.ir_com_caravana"), () -> irComCaravana(c));
                foco.adicionar(ir);
                botoes.add(ir);
            }
            linha.add(botoes).left().padTop(2);
            painel.add(linha).growX().padBottom(4).row();
        }
    }

    private void montarPainel(int focoAntes) {
        painelRaiz.clearChildren();
        Table painel = ui.painel(texts.get("viagem.titulo"));
        Foco foco = ui.foco().aoFechar(this::fecharPainel);
        float largura = ui.largura(stage, 0.9f, 30);

        if (destinos.isEmpty() && caravanas.isEmpty()) {
            painel.add(ui.paragrafo(texts.get("viagem.nenhum"))).growX().padBottom(6).row();
        }
        for (int i = 0; i < destinos.size(); i++) {
            Destino d = destinos.get(i);
            boolean sel = i == escolhido;
            Table linha = new Table();
            linha.pad(4, 6, 4, 6);
            if (sel) linha.setBackground(tema.peca("ui.pergaminho_escuro"));
            Label nome = new Label(d.nome(), sel ? tema.ferrugem : tema.tinta);
            linha.add(nome).left().growX().row();
            String horasTexto = Double.isNaN(d.horas()) ? texts.get("viagem.sem_rota")
                    : d.horas() <= 1.05 ? texts.get("viagem.uma_hora") : texts.get("viagem.horas", horas(d.horas()));
            Label detalhe = new Label(d.chaveRisco() == null ? horasTexto
                    : texts.get("viagem.detalhe", horasTexto, texts.get(d.chaveRisco())), tema.tintaSuave);
            detalhe.setWrap(true);
            linha.add(detalhe).left().growX();
            final int indice = i;
            final Foco f = foco;
            linha.setTouchable(Touchable.enabled);
            linha.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
                @Override
                public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y) {
                    escolher(indice, f);
                }
            });
            foco.adicionar(linha, () -> escolher(indice, f));
            painel.add(linha).growX().padBottom(2).row();
        }
        if (!caravanas.isEmpty()) montarCaravanas(painel, foco);
        painel.add(ui.divisoria()).growX().padTop(4).padBottom(6).row();
        Table botoes = new Table();
        TextButton ir = ui.botao(texts.get("viagem.ir_a_pe"), this::irAPe);
        ir.setDisabled(destinos.isEmpty());
        TextButton ficar = ui.botao(texts.get("viagem.ficar"), this::fecharPainel);
        if (!destinos.isEmpty()) foco.adicionar(ir);
        foco.adicionar(ficar);
        botoes.add(ir).padRight(8);
        botoes.add(ficar);
        painel.add(botoes).left().row();
        Label dica = new Label(texts.get("viagem.dica"), tema.tintaSuave);
        dica.setWrap(true);
        dica.setAlignment(Align.right);
        painel.add(dica).growX().padTop(6);
        painel.addActor(foco);
        painelRaiz.add(painel).width(largura);
        painelRaiz.validate();
        // Enter num destino escolhe e passa o foco ao "Ir a pé"; as setas seguem de onde estavam
        if (focoAntes >= 0 && focoAntes < destinos.size()) foco.focar(destinos.size());
        else foco.restaurar(focoAntes);
    }

    // ---------------------------------------------------------------- a estrada

    /** Uma hora de estrada. {@code agora} é o relógio da simulação quando o lote chegou. */
    public void andar(SimEvent.TravelProgress p, GameClock agora) {
        if (!naEstrada) comecarEstrada();
        fila.addLast(p);
        tickDoLote = agora.tick();
        ticksPorHora = agora.ticksPerHour();
        ticksPorDia = agora.ticksPerDay();
        horasDoLote = p.hoursDone();
        horasTotal = Math.max(horasTotal, p.hoursTotal());
    }

    /** A viagem acabou (chegou ou parou no caminho): a tela clareia depois que as linhas da fila aparecerem. */
    public void terminar(boolean interrompida) {
        if (!naEstrada) return;
        terminou = true;
    }

    private void comecarEstrada() {
        if (painelAberto) {
            if (destinoNome == null && escolhido >= 0 && escolhido < destinos.size()) destinoNome = destinos.get(escolhido).nome();
            fecharPainel();
        }
        naEstrada = true;
        terminou = false;
        fila.clear();
        linhas.clear();
        espera = 0;
        segura = SEGURA_FIM;
        horasMostradas = 0;
        horasTotal = 0;
        montarEstrada();
        estradaRaiz.clearActions();
        estradaRaiz.getColor().a = 0;
        Ui.mostrar(estradaRaiz, true);
        estradaRaiz.toFront();
        estradaRaiz.addAction(Actions.fadeIn(FADE));
    }

    private static Drawable fundoEscuro() {
        if (escuro == null) {
            Pixmap px = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            px.setColor(Color.WHITE);
            px.fill();
            escuro = new Texture(px);
            px.dispose();
        }
        return new TextureRegionDrawable(new TextureRegion(escuro)).tint(new Color(0.035f, 0.03f, 0.028f, ESCURO));
    }

    private void montarEstrada() {
        estradaRaiz.clearChildren();
        estradaRaiz.setBackground(fundoEscuro());
        float margem = Math.max(12, tema.fonte.getLineHeight());
        relogio = new Label("", claro);
        estradaRaiz.add(relogio).expandX().right().top().pad(margem).row();
        Table meio = new Table();
        titulo = new Label(destinoNome == null ? texts.get("viagem.na_estrada") : texts.get("viagem.a_caminho", destinoNome), tituloClaro);
        titulo.setWrap(true);
        titulo.setAlignment(Align.center);
        float largura = ui.largura(stage, 0.86f, 34);
        meio.add(titulo).width(largura).padBottom(tema.fonte.getLineHeight()).row();
        listaLinhas = new Table();
        listaLinhas.top();
        meio.add(listaLinhas).width(largura).height(LINHAS_VISIVEIS * tema.fonte.getLineHeight() * 1.6f).top().row();
        progresso = new Label("", claroSuave);
        progresso.setAlignment(Align.center);
        meio.add(progresso).width(largura).padTop(tema.fonte.getLineHeight());
        estradaRaiz.add(meio).expand().center().row();
        estradaRaiz.add().height(margem * 2);
        atualizarTextos();
    }

    private void andarEstrada(float dt) {
        if (!naEstrada) return;
        espera -= dt;
        while (espera <= 0 && !fila.isEmpty()) {
            SimEvent.TravelProgress p = fila.pollFirst();
            horasMostradas = p.hoursDone();
            horasTotal = Math.max(horasTotal, p.hoursTotal());
            boolean temLinha = p.line() != null && !p.line().isBlank();
            if (temLinha) linhas.add(p.line());
            espera += temLinha ? PASSO_LINHA : PASSO_HORA;
            atualizarTextos();
        }
        if (fila.isEmpty() && espera < 0) espera = 0;
        if (terminou && fila.isEmpty() && espera <= 0) {
            segura -= dt;
            if (segura <= 0) {
                naEstrada = false;
                terminou = false;
                destinoNome = null;
                estradaRaiz.clearActions();
                estradaRaiz.addAction(Actions.sequence(Actions.fadeOut(FADE), Actions.run(() -> Ui.esconder(estradaRaiz))));
            }
        }
    }

    private void atualizarTextos() {
        if (relogio == null) return;
        GameClock c = new GameClock(ticksPorDia);
        c.setTick(Math.max(0, tickDoLote - Math.round((horasDoLote - horasMostradas) * ticksPorHora)));
        relogio.setText(c.format());
        progresso.setText(horasTotal > 0 ? texts.get("viagem.progresso", horas(horasMostradas), horas(horasTotal)) : "");
        listaLinhas.clearChildren();
        int de = Math.max(0, linhas.size() - LINHAS_VISIVEIS);
        for (int i = de; i < linhas.size(); i++) {
            Label l = new Label(linhas.get(i), claro);
            l.setWrap(true);
            l.setAlignment(Align.center);
            int idade = linhas.size() - 1 - i;
            l.getColor().a = Math.max(0.35f, 1f - idade * 0.14f);
            listaLinhas.add(l).growX().padBottom(tema.fonte.getLineHeight() * 0.45f).row();
        }
    }
}
