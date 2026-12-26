package etrava.sim.world;

import etrava.sim.content.CalendarDef;
import etrava.sim.content.ContentDb;
import etrava.sim.content.LocationDef;
import etrava.sim.content.RegionDef;
import etrava.sim.rng.Fluxos;
import java.util.Map;

/**
 * Clima e calendário por região (F6-01). O tempo de um dia é função só da semente do mundo, da região e do dia:
 * sem estado, sem consumir fluxo registrado, então não entra no save nem no hash e não muda nenhum outro sorteio.
 */
public final class Clima {
    private Clima() {}

    /** O tempo da região no dia (chave da tabela {@code weather} da região); null se a região não tem clima. */
    public static String tempo(RegionDef regiao, long semente, int dia) {
        if (regiao == null || regiao.weather() == null || regiao.weather().isEmpty()) return null;
        double u = new Fluxos(semente).efemero("clima:" + regiao.id() + ":" + dia).nextDouble();
        double acumulado = 0;
        String ultimo = null;
        for (Map.Entry<String, Double> e : regiao.weatherOn(dia).entrySet()) {
            acumulado += e.getValue();
            ultimo = e.getKey();
            if (u < acumulado) return ultimo;
        }
        return ultimo;
    }

    /** A região de uma área (pelo lugar dela); null se a área não tem lugar ou região. */
    public static RegionDef regiaoDaArea(ContentDb content, String areaId) {
        var entrada = areaId == null ? null : content.areaEntry(areaId);
        LocationDef lugar = entrada == null || entrada.location() == null ? null : content.locations().get(entrada.location());
        return lugar == null || lugar.region() == null ? null : content.regions().get(lugar.region());
    }

    /** O calendário da cultura da região; null se a região não aponta nenhum. */
    public static CalendarDef calendario(ContentDb content, RegionDef regiao) {
        return regiao == null || regiao.calendar() == null ? null : content.calendars().get(regiao.calendar());
    }
}
