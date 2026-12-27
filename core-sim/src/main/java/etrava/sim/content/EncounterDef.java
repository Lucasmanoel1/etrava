package etrava.sim.content;

import com.fasterxml.jackson.databind.JsonNode;
import etrava.sim.rules.Condition;
import etrava.sim.rules.Effect;
import etrava.sim.rules.Rules;
import java.util.List;

/**
 * Um encontro (content/encounters.yaml, PRD 7.3): inimigos que podem aparecer
 * numa área. É sorteado quando o jogador chega à área e a cada hora em que fica
 * nela — inclusive dormindo ou esperando, o que interrompe o descanso (RF-323).
 * O efeito {@code encounter} força um encontro (RF-102: "iniciar combate").
 *
 * @param area     onde acontece
 * @param at       pontos do mapa onde os inimigos podem surgir (um é sorteado)
 * @param enemies  quem aparece e quantos
 * @param when     condição (hora, estado do mundo); ausente = sempre
 * @param chance   chance a cada sorteio
 * @param cooldown horas de jogo até poder acontecer de novo
 * @param once     acontece no máximo uma vez por partida
 * @param onWin    efeitos quando o último deles é abatido, foge ou se rende (não vale se foi o jogador quem se rendeu; D-230)
 * @param brawl    é briga e não guerra (D-250): o jogador luta de mão limpa até sacar a arma, e perder custa pouco
 * @param onLose   efeitos quando o jogador cai ou pede para parar
 * @param onFlee   efeitos quando o jogador larga a briga no meio (D-259); só vale com {@code brawl}
 * @param grab     o que dá para agarrar no chão enquanto a briga dura
 */
public record EncounterDef(String id, String area, List<String> at, List<Group> enemies, JsonNode when,
        double chance, double cooldown, boolean once, JsonNode onWin,
        boolean brawl, JsonNode onLose, List<Grab> grab, JsonNode onFlee) {

    /** Um objeto de briga (item de categoria {@code improviso}) num ponto do mapa. */
    public record Grab(String item, String at) {}

    /** Um tipo de inimigo e quantos. */
    public record Group(String enemy, int qty) {
        public int amount() { return qty > 0 ? qty : 1; }
    }

    public List<String> spots() { return at != null ? at : List.of(); }
    public List<Group> groups() { return enemies != null ? enemies : List.of(); }
    public List<Effect> winEffects() { return Rules.effects(onWin); }
    public List<Effect> loseEffects() { return Rules.effects(onLose); }
    public List<Effect> fleeEffects() { return Rules.effects(onFlee); }
    public List<Grab> grabs() { return grab != null ? grab : List.of(); }
    public Condition condition() { return Rules.condition(when); }
}
