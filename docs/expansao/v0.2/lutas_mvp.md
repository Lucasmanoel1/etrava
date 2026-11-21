<!-- Linha de base do combate do MVP (R4-01). Cópia de build/relatorio/lutas.md gerado por
     `gradlew :tools:lutas` (config padrao, 200 lutas) no commit a87e111 (base do main: 81f4a91).
     Toda mudança de combate compara com esta tabela (folga de 5 pontos percentuais).
     Empates: o jogador fugiu até a borda do mapa da estrada e parou a menos de leash + 5 m (25 m)
     dos inimigos, que já tinham desistido e estavam parados em casa. -->

# Lutas — configuração padrao, 200 lutas por linha (sementes 1..200)

Área `estrada`, bando a 12 m, teto de 300 s de combate (empate). Política: esquiva o golpe anunciado ao alcance, cura abaixo de 35 % da vida (se tiver item), foge abaixo de 20 %, senão ataca o hostil mais perto. Equipamento inicial da origem; vida máxima inicial 107.5.

| Luta | inimigos | vitória | fuga | derrota | empate | vida média no fim | duração média | com aliada |
|---:|---|---:|---:|---:|---:|---:|---:|---|
| 5 | 2 lobos | 93.5 % | 5.5 % | 0.5 % | 0.5 % | 59.1 | 15.8 s | — |
| 5 | 3 saqueadores | 0.0 % | 84.5 % | 8.0 % | 7.5 % | 21.9 | 65.1 s | — |
| 5 | 4 desertores (saqueador) | 0.0 % | 75.0 % | 17.0 % | 8.0 % | 20.1 | 94.4 s | — |
| 30 | 2 lobos | 100.0 % | 0.0 % | 0.0 % | 0.0 % | 84.2 | 9.3 s | — |
| 30 | 3 saqueadores | 15.5 % | 68.0 % | 8.0 % | 8.5 % | 26.1 | 76.4 s | — |
| 30 | 4 desertores (saqueador) | 0.0 % | 78.0 % | 12.0 % | 10.0 % | 23.1 | 87.6 s | — |
| 60 | 2 lobos | 100.0 % | 0.0 % | 0.0 % | 0.0 % | 101.0 | 6.7 s | — |
| 60 | 3 saqueadores | 97.5 % | 2.0 % | 0.5 % | 0.0 % | 57.2 | 16.1 s | — |
| 60 | 4 desertores (saqueador) | 35.5 % | 56.5 % | 3.5 % | 4.5 % | 28.0 | 48.0 s | — |

"4 desertores" usa o inimigo `saqueador` até o R6 criar o desertor. A coluna "com aliada" fica vazia até o R4-04. Vida no fim: 0 na derrota.
