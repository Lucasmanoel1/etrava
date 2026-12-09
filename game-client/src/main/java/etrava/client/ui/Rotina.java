package etrava.client.ui;

import etrava.sim.content.ContentDb;
import etrava.sim.content.GroupDef;
import etrava.sim.content.RentDef;
import etrava.sim.content.ShiftDef;
import etrava.sim.world.World;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * F4-07: o que o cliente diz da rotina de Caldris sem número de reputação nem marcador: as linhas discretas do HUD
 * (turno do dia, aluguel, despejo) e a palavra de cada grupo no caderno. Funções puras sobre o estado, testáveis sem tela.
 */
public final class Rotina {
    /** Aluguel: a linha aparece a partir de tantos dias antes do vencimento. */
    public static final int AVISO_DIAS = 2;

    private Rotina() {}

    /** A palavra (chave {@code grupo.palavra.<x>}) para o valor de reputação do grupo; nunca o número. */
    public static String palavraDoGrupo(int valor) {
        if (valor <= -50) return "hostil";
        if (valor <= -15) return "desconfiado";
        if (valor < 15) return "neutro";
        if (valor < 50) return "confia";
        return "dos_seus";
    }

    /** A região (id) do começo da origem: origem → área inicial → lugar → região; null se não achar. */
    public static String regiaoDaOrigem(ContentDb content, String origemId) {
        var o = content.origins().get(origemId);
        var area = o == null ? null : content.areaEntry(o.startArea());
        var lugar = area == null || area.location() == null ? null : content.locations().get(area.location());
        return lugar == null ? null : lugar.region();
    }

    /**
     * Os grupos que o caderno mostra: os da região da origem do jogador e, de qualquer região, os que já saíram do
     * valor inicial (o jogador mexeu com eles). Na ordem do conteúdo. Quem joga Pedra-Mansa não vê nenhum.
     */
    public static List<GroupDef> gruposVisiveis(Map<String, GroupDef> defs, Map<String, Integer> valores, String regiaoDaOrigem) {
        List<GroupDef> r = new ArrayList<>();
        for (GroupDef g : defs.values()) {
            int valor = valores.getOrDefault(g.id(), g.start());
            if (g.region() != null && g.region().equals(regiaoDaOrigem) || valor != g.start()) r.add(g);
        }
        return r;
    }

    /**
     * As linhas do HUD (já com texto): "Turno 06:00" num dia de turno da origem, até a hora do turno passar (início
     * mais a tolerância) e enquanto o turno de hoje não foi feito; do aluguel, "vence em N dias" a partir de
     * {@value #AVISO_DIAS} dias antes, "atrasado" depois do vencimento e o aviso de despejo.
     */
    public static List<String> linhasDoHud(ContentDb content, World w, Texts texts) {
        List<String> r = new ArrayList<>();
        int dia = w.clock.day(), minuto = w.clock.minuteOfDay();
        for (ShiftDef s : content.shifts().values()) {
            if (!s.valeParaOrigem(w.origin) || !s.diaDeTurno(dia) || w.jobDay.getOrDefault(s.job(), 0) == dia) continue;
            int inicio = minutoDe(s.start());
            if (inicio >= 0 && minuto < inicio + Math.round(s.tolerance() * 60)) r.add(texts.get("hud.turno", s.start()));
        }
        for (RentDef rent : content.rents().values()) {
            var e = w.aluguel.get(rent.id());
            if (e == null) continue;
            int resto = e.pagoAte - dia;
            if (w.flag(rent.flagDespejo())) r.add(texts.get("hud.aluguel.despejado"));
            else if (resto < 0) r.add(texts.get("hud.aluguel.atrasado"));
            else if (resto == 0) r.add(texts.get("hud.aluguel.hoje"));
            else if (resto == 1) r.add(texts.get("hud.aluguel.amanha"));
            else if (resto <= AVISO_DIAS) r.add(texts.get("hud.aluguel.vence", resto));
        }
        return r;
    }

    private static int minutoDe(String hhmm) {
        if (hhmm == null || !hhmm.matches("\\d{1,2}:\\d{2}")) return -1;
        String[] p = hhmm.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }
}
