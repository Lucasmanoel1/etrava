package etrava.sim.content;

/**
 * Ficha de combate de um aliado (content/allies.yaml; R4-02). É o mesmo formato de {@link EnemyDef} nos campos
 * que o combate usa, sem fórmula nova (A1): o aliado luta pelas mesmas contas do inimigo, com {@code skill}.
 * Campo ausente vale 0 e o combate aplica o mesmo padrão que aplica ao inimigo ({@code reachOr()} etc.).
 *
 * @param id         o valor de {@code companion.combat} do NPC
 * @param health     vida máxima
 * @param damage     dano-base de um golpe
 * @param protection quanto tira de cada golpe recebido
 * @param skill      "Luta", 0–100
 * @param speed      velocidade correndo, m/s
 * @param reach      alcance do golpe
 * @param attackTime intervalo entre golpes
 * @param windup     quanto o golpe demora a sair depois de anunciado
 * @param flee       fração da vida em que foge (0 = luta até o fim)
 * @param downs      true: ao zerar a vida cai (e levanta depois) em vez de morrer (A1)
 */
public record AllyDef(String id, double health, double damage, double protection, double skill, double speed,
        double reach, double attackTime, double windup, double flee, boolean downs) {

    public double reachOr() { return reach > 0 ? reach : 1.4; }
    public double attackTimeOr() { return attackTime > 0 ? attackTime : 1.5; }
    public double windupOr() { return windup > 0 ? windup : 0.45; }
    public double speedOr() { return speed > 0 ? speed : 3.0; }
}
