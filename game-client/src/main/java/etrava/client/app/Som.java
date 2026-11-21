package etrava.client.app;

import etrava.sim.api.WorldView;

/** Som de fundo e de passos, tirado do {@code EtravaGame}. Toca pelo {@code ctx.audio}. */
public final class Som {
    private final Contexto ctx;
    /** Metros andados desde o último passo (som de passos por superfície, RF-402). */
    private double stepMeters;
    private double ultimoJogadorX = Double.NaN, ultimoJogadorY = Double.NaN;

    public Som(Contexto ctx) {
        this.ctx = ctx;
    }

    /**
     * Som de fundo e passos (RF-400–402). Música: combate &gt; festa &gt; a da área (à noite, lá fora,
     * a da noite). Ambiente: o da área, na versão de dia ou de noite.
     */
    public void updateAudio(WorldView v, double hour, float dt) {
        var entry = ctx.content.areaEntry(v.areaId());
        boolean night = hour >= 20 || hour < 5;
        String music;
        if (v.dead()) music = null;
        else if (ctx.sim.combat().inCombat()) music = "musica.combate";
        else if (v.flag("festa") && "vila".equals(v.areaId())) music = "musica.taverna";
        else if (entry != null && entry.music() != null)
            music = !entry.interior() && night && "musica.vila".equals(entry.music()) ? "musica.noite" : entry.music();
        else music = "musica.vila";
        ctx.audio.music(music);
        ctx.audio.ambience(entry == null ? null : entry.ambience(), night);
        ctx.audio.update(dt);
        // passos: um a cada pouco mais de um metro, pelo chão em que se pisa
        double x = v.playerX(), y = v.playerY();
        if (!Double.isNaN(ultimoJogadorX) && v.playerMoving()) {
            double d = Math.hypot(x - ultimoJogadorX, y - ultimoJogadorY);
            if (d < 2) stepMeters += d; // um salto (troca de área, teleporte) não conta
            if (stepMeters > 1.15) {
                stepMeters = 0;
                String t = ctx.sim.area().terrainAt((int) Math.floor(x), (int) Math.floor(y));
                String id = switch (t) {
                    case "pedra", "lajota" -> "sfx.passo.pedra";
                    case "tabuas" -> "sfx.passo.madeira";
                    default -> "sfx.passo.terra";
                };
                ctx.audio.sfx(id, 0.35f, 1f);
            }
        }
        ultimoJogadorX = x;
        ultimoJogadorY = y;
    }
}
