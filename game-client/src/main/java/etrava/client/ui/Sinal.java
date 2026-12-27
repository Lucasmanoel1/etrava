package etrava.client.ui;

import etrava.sim.api.WorldView;
import etrava.sim.content.AfflictionDef;
import etrava.sim.content.ContentDb;

/**
 * O que se vê de fora em quem carrega uma aflição (S3): a mais adiantada dela. O jogo não diz de onde veio.
 *
 * @param tag  estágio (a frase é o texto {@code aflicao.<tag>})
 * @param tipo tipo de custo que a origina (sono, calor…): escolhe o ícone {@code ui.custo_<tipo>} e a cor
 * @param grau 1 = primeiro estágio
 */
public record Sinal(String tag, String tipo, int grau) {
    /** O sinal mais forte de alguém ("player" ou NPC); null se não há nada à vista. */
    public static Sinal de(ContentDb content, WorldView view, String dono) {
        Sinal pior = null;
        for (var e : view.afflictions(dono).entrySet()) {
            AfflictionDef def = content.afflictions().get(e.getKey());
            AfflictionDef.Stage s = def == null ? null : def.stageFor(e.getValue());
            int grau = s == null ? 0 : def.stageList().indexOf(s) + 1;
            if (s != null && (pior == null || grau > pior.grau)) pior = new Sinal(s.tag(), def.from(), grau);
        }
        return pior;
    }

    public String icone() { return "ui.custo_" + tipo; }

    /** Cor que multiplica o corpo e o retrato: sem sono, apagado e frio; com febre, corado. Mais grau, mais forte. */
    public float[] tom() {
        if ("vigor".equals(tipo)) return new float[] {1f, 1f, 1f}; // D-253: mão machucada não muda a cor do corpo
        float f = Math.min(3, grau) / 3f;
        return "calor".equals(tipo) ? new float[] {1f, 1f - 0.30f * f, 1f - 0.42f * f}
                : new float[] {1f - 0.36f * f, 1f - 0.27f * f, 1f - 0.14f * f};
    }
}
