# Lutas do R4 — calibragem da companheira (R4-08)

Ficha final em `content/allies.yaml`:

```yaml
- {id: aliada_lanca, health: 62, damage: 6.5, protection: 0, skill: 24, speed: 3.2, reach: 2.2, attackTime: 1.4, windup: 0.55, flee: 0.3, downs: true}
```

## Meta (D-158 §5)
Com aliada, Luta 30: a **média de vitória** contra 3 saqueadores e 4 desertores entre 60 e 75 %, com 4 desertores ≥ 40 % ("perigoso, mas sobrevivido"); 2 lobos ≥ 95 %. Sozinho: idêntico à linha de base do MVP (`lutas_mvp.md`).

Por que a média: o salto de 3 para 4 inimigos é estrutural. Em toda ficha testada, quando 3 saqueadores fica em 60–75 %, 4 desertores cai perto de zero (rodada 2: 90,5 % e 12,5 %). Nenhuma ficha põe as duas lutas na faixa ao mesmo tempo.

## Rodadas (Luta 30, com aliada, vitória)

| Rodada | vida | dano | perícia | foge | 2 lobos | 3 saqueadores | 4 desertores | média gente |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| teste (R4-04b) | 90 | 8,5 | 30 | 25 % | 100 % | 100 % | 92,5 % | 96,3 % |
| 1 | 65 | 6,5 | 25 | 30 % | 100 % | 98,0 % | 51,0 % | 74,5 % |
| 2 | 50 | 5 | 20 | 30 % | 100 % | 90,5 % | 12,5 % | 51,5 % |
| 3 | 60 | 6 | 22 | 30 % | 100 % | 95,0 % | 35,5 % | 65,3 % |
| **4** | **62** | **6,5** | **24** | **30 %** | **100 %** | **96,5 %** | **45,0 %** | **70,8 %** |

4 rodadas (teto do cartão: 6).

## Tabela final (200 lutas por linha, sementes 1..200)

| Luta | inimigos | vitória | fuga | derrota | empate | vida média no fim | duração média | com aliada |
|---:|---|---:|---:|---:|---:|---:|---:|---|
| 5 | 2 lobos | 93.5 % | 5.5 % | 0.5 % | 0.5 % | 59.1 | 15.8 s | vit. 100.0 % · fuga 0.0 % · der. 0.0 % · emp. 0.0 % · vida 105.1 · 6.7 s |
| 5 | 3 saqueadores | 0.0 % | 84.5 % | 8.0 % | 7.5 % | 21.9 | 65.1 s | vit. 62.0 % · fuga 33.0 % · der. 2.0 % · emp. 3.0 % · vida 45.5 · 38.6 s |
| 5 | 4 desertores (saqueador) | 0.0 % | 75.0 % | 17.0 % | 8.0 % | 20.1 | 94.4 s | vit. 1.0 % · fuga 83.5 % · der. 6.0 % · emp. 9.5 % · vida 23.6 · 73.6 s |
| 30 | 2 lobos | 100.0 % | 0.0 % | 0.0 % | 0.0 % | 84.2 | 9.3 s | vit. 100.0 % · fuga 0.0 % · der. 0.0 % · emp. 0.0 % · vida 106.4 · 5.5 s |
| 30 | 3 saqueadores | 15.5 % | 68.0 % | 8.0 % | 8.5 % | 26.1 | 76.4 s | vit. 96.5 % · fuga 2.0 % · der. 0.5 % · emp. 1.0 % · vida 85.3 · 20.9 s |
| 30 | 4 desertores (saqueador) | 0.0 % | 78.0 % | 12.0 % | 10.0 % | 23.1 | 87.6 s | vit. 45.0 % · fuga 45.0 % · der. 2.0 % · emp. 8.0 % · vida 39.2 · 53.2 s |
| 60 | 2 lobos | 100.0 % | 0.0 % | 0.0 % | 0.0 % | 101.0 | 6.7 s | vit. 100.0 % · fuga 0.0 % · der. 0.0 % · emp. 0.0 % · vida 107.3 · 4.4 s |
| 60 | 3 saqueadores | 97.5 % | 2.0 % | 0.5 % | 0.0 % | 57.2 | 16.1 s | vit. 100.0 % · fuga 0.0 % · der. 0.0 % · emp. 0.0 % · vida 101.5 · 10.4 s |
| 60 | 4 desertores (saqueador) | 35.5 % | 56.5 % | 3.5 % | 4.5 % | 28.0 | 48.0 s | vit. 96.5 % · fuga 2.0 % · der. 0.0 % · emp. 1.5 % · vida 76.9 · 20.4 s |
