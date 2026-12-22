package etrava.sim.api;

import etrava.sim.content.ContentDb;
import etrava.sim.content.NpcDef;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Política de jogador headless {@code curioso} (etapa 9 da demo): vive como o {@link WorkerPolicy}, mas de dia
 * procura gente para conversar, escolhe respostas ao acaso e, de tempos em tempos, viaja a pé para um lugar que
 * conhece. É o jeito barato de passar por muitas conversas e escolhas em 60 dias. Tudo por {@link Command}s.
 */
public final class CuriousPolicy {
    /** Conversas por dia, no máximo. */
    private static final int CONVERSAS_POR_DIA = 6;
    /** De quantos em quantos dias pensa em viajar. */
    private static final int DIAS_ENTRE_VIAGENS = 9;
    /** Escolhas numa conversa só; passar disto é conversa sem saída. */
    private static final int LIMITE_DE_ESCOLHAS = 150;
    /** Ticks até desistir de alcançar alguém (90 s de jogo na tela). */
    private static final int LIMITE_DA_CAMINHADA = 2700;

    private final Simulation sim;
    private final ContentDb content;
    private final WorkerPolicy trabalhador;
    private final Random sorte;
    private int dia = -1, conversasHoje, ultimaViagem = 1;
    private int conversas, viagens;
    private final List<String> problemas = new ArrayList<>();
    private final Map<String, Integer> naoAlcancou = new LinkedHashMap<>();
    private final Map<String, String> exemplos = new LinkedHashMap<>();
    private final Map<String, Integer> falouCom = new LinkedHashMap<>();

    public CuriousPolicy(Simulation sim, String loja, long semente) {
        this.sim = sim;
        this.content = sim.content();
        this.trabalhador = new WorkerPolicy(sim, loja);
        this.sorte = new Random(semente * 7919);
    }

    public int conversas() { return conversas; }
    public int viagens() { return viagens; }
    public double maxHunger() { return trabalhador.maxHunger(); }
    /** Conversas que não terminaram. */
    public List<String> problemas() { return problemas; }
    /** "npc@área" → quantas vezes estava na mesma área e a conversa não abriu. */
    public Map<String, Integer> naoAlcancou() { return naoAlcancou; }
    /** "npc@área" → hora e posições da primeira vez que não alcançou. */
    public Map<String, String> exemplos() { return exemplos; }
    public Map<String, Integer> falouCom() { return falouCom; }

    /** Joga {@code days} dias de jogo, ou até morrer. */
    public void run(int days) {
        long end = sim.view().clock().tick() + days * sim.view().clock().ticksPerDay();
        while (sim.view().clock().tick() < end && !sim.view().dead()) decide();
    }

    private void decide() {
        WorldView v = sim.view();
        if (v.dialogue() != null) {
            conversar();
            return;
        }
        if (v.trade() != null) {
            trabalhador.decide(); // fecha o comércio
            return;
        }
        if (sim.combat().inCombat()) {
            sim.submit(new Command.Surrender());
            for (int i = 0; i < 30; i++) sim.step();
            return;
        }
        if (v.clock().day() != dia) {
            dia = v.clock().day();
            conversasHoje = 0;
        }
        int hora = v.clock().hour();
        if (hora >= 8 && hora < 11 && dia - ultimaViagem >= DIAS_ENTRE_VIAGENS && viajar()) return;
        if (hora >= 7 && hora < 21 && conversasHoje < CONVERSAS_POR_DIA && sorte.nextInt(3) > 0) {
            conversasHoje++;
            if (procurarAlguem()) return;
        }
        trabalhador.decide();
    }

    private boolean viajar() {
        ultimaViagem = dia;
        String daqui = lugar(sim.view().areaId());
        List<String> destinos = new ArrayList<>(sim.view().knownLocations());
        destinos.removeIf(l -> vizinhos(l, daqui)); // a vila e o Posto: vai-se a pé, sem viagem
        if (destinos.isEmpty()) return false;
        trabalhador.eat();
        String destino = destinos.get(sorte.nextInt(destinos.size())), agora = daqui;
        for (String area : content.areas().keySet()) { // tenta cada saída de viagem do lugar (atalho headless)
            ContentDb.AreaEntry e = content.areaEntry(area);
            if (e == null || !vizinhos(e.location(), daqui)
                    || e.exitList().stream().noneMatch(ContentDb.Exit::travel)) continue;
            if (!area.equals(sim.view().areaId())) {
                sim.submit(new Command.EnterArea(area, null));
                sim.step();
            }
            sim.submit(new Command.Travel(destino, etrava.sim.travel.Viagem.A_PE));
            sim.step();
            agora = lugar(sim.view().areaId());
            if (agora != null && !vizinhos(agora, daqui)) break;
        }
        if (agora == null || vizinhos(agora, daqui)) return false;
        viagens++;
        for (var m : content.merchants().values()) // compra onde estiver
            if (agora.equals(lugar(sim.view().npcArea(m.npc())))) {
                trabalhador.shop(m.id());
                trabalhador.rotina(8, 35); // longe de casa come mais cedo
                break;
            }
        return true;
    }

    /** Vai até alguém deste lugar e abre conversa. Devolve true se gastou tempo com isso. */
    private boolean procurarAlguem() {
        WorldView v = sim.view();
        String daqui = lugar(v.areaId());
        if (daqui == null) return false;
        List<String> perto = new ArrayList<>();
        for (NpcDef n : content.npcs().values())
            if ("present".equals(v.npcStatus(n.id())) && vizinhos(daqui, lugar(v.npcArea(n.id())))) perto.add(n.id());
        if (perto.isEmpty()) return false;
        String npc = perto.get(sorte.nextInt(perto.size())), area = v.npcArea(npc);
        if (!area.equals(v.areaId())) {
            sim.submit(new Command.EnterArea(area, null));
            sim.step();
        }
        sim.submit(new Command.Talk(npc));
        for (int i = 0; i < LIMITE_DA_CAMINHADA; i++) {
            sim.step();
            if (sim.view().dialogue() != null) return true;
            if (sim.combat().inCombat() || sim.view().dead()) return true;
            if (sim.view().actors().stream().noneMatch(a -> npc.equals(a.id()))) return true; // recolheu-se
            if (!area.equals(sim.view().npcArea(npc)) || !area.equals(sim.view().areaId())) return true; // um dos dois saiu
            if (i % 150 == 149) sim.submit(new Command.Talk(npc)); // a pessoa anda: chega perto de novo
        }
        ActorView alvo = sim.view().npc(npc);
        exemplos.putIfAbsent(npc + "@" + area, String.format(java.util.Locale.ROOT, "dia %s, %s em (%.1f, %.1f), jogador em (%.1f, %.1f)",
                sim.view().clock().format(), alvo.activity(), alvo.x(), alvo.y(), sim.view().playerX(), sim.view().playerY()));
        naoAlcancou.merge(npc + "@" + area, 1, Integer::sum);
        return true;
    }

    private void conversar() {
        String npc = sim.view().dialogue().npcId();
        conversas++;
        falouCom.merge(npc, 1, Integer::sum);
        StringBuilder fim = new StringBuilder();
        for (int i = 0; i < LIMITE_DE_ESCOLHAS; i++) {
            DialogueView d = sim.view().dialogue();
            if (d == null) return;
            if (!d.cena() && d.text() != null && d.text().isBlank()) problemas.add("fala vazia: " + npc);
            if (d.text() != null && (d.text().contains("{") || d.text().contains("null")))
                problemas.add("marca sem trocar em " + npc + ": " + d.text());
            int n = d.choices().size();
            if (i > LIMITE_DE_ESCOLHAS - 4) fim.append(" | ").append(d.text());
            sim.submit(n == 0 ? new Command.Advance() : new Command.Choose(sorte.nextInt(n)));
            sim.step();
        }
        sim.submit(new Command.LeaveDialogue());
        for (int i = 0; i < 30; i++) sim.step();
        if (sim.view().dialogue() != null && !sim.view().dialogue().cena()) problemas.add("conversa sem saída: " + npc + fim);
    }

    /** Mesmo lugar ou lugares da mesma comarca (a vila e o Posto). */
    private boolean vizinhos(String a, String b) {
        if (a == null || b == null) return false;
        if (a.equals(b)) return true;
        var x = content.locations().get(a);
        var y = content.locations().get(b);
        return x != null && y != null && x.comarca() != null && x.comarca().equals(y.comarca());
    }

    private String lugar(String area) {
        ContentDb.AreaEntry e = area == null ? null : content.areaEntry(area);
        return e == null ? null : e.location();
    }
}
