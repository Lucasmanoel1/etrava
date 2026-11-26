# F0-03 — Prancha de estilo de Caldris (Fornal)

Versão enxuta da prancha do R0-03 (D-172, D-173): referências da Dreamina, rampas propostas e o lado a lado com Brasa-Velha. A prova de forma (silhueta na escala do jogo, kit do Blender) é o portão do F2.

- `prancha.png` — Brasa-Velha × Fornal (cidade e rua) e as rampas. Gerada por `scripts/prancha.py`.
- `referencias/` — `cidade_iso`, `rua`, `quarto`, `gente` (`scripts/referencias.sh`; 4 × 30 = **120 créditos**). Só referência, nunca sprite.

## 1. O que separa Fornal de Brasa-Velha

| | Brasa-Velha (0.2) | Fornal (0.3) |
|---|---|---|
| Vida | ruína reocupada, baixa, espalhada | cidade viva, densa, **vertical** (Fundo, Meio, Alto) |
| Parede | tijolo queimado **vermelho-marrom quente** | tijolo **frio, fuligento, quase roxo**, de 3 a 4 andares |
| Metal | chapa e ferro **enferrujados** | ferro **pintado de preto-esverdeado**, rebite, cano, **latão** |
| Luz | o fogo laranja de um forno | **gás amarelo-esverdeado** em poste e parede |
| Ar | fumaça parada, uma chaminé morta | **vapor branco** de muitas chaminés vivas |
| Topo | nada acima da Velha | o Alto de **pedra clara** com **cúpulas de cobre verde** |
| Chão | escória preta, terra | paralelepípedo com poça |

## 2. Rampas propostas (gravadas no F2, não agora)

**14 cores novas, teto 22** (8 de folga para o F2 e o F5).

| Rampa | Tons (escuro → claro) | Por quê |
|---|---|---|
| `tijolo_caldris` | 14101A, **241C22, 342630, 463440, 5A4652** | o material de maior área; menos saturado que a referência (a Dreamina exagera o roxo). Fica perto da `lousa` de Brasa-Velha, mas puxa para o vermelho e as duas não dividem região |
| `ferro_pintado` | 14101A, **1A2220, 26302C, 38443E, 50605A** | grade, porta, cano, escada; o `ferro` da v3 é cinza-azulado e igualaria tudo à chapa |
| `luz_gas` | 6A7440, **A6B070, D0D898, EEF0C8** | a assinatura da cidade à noite: nenhum fogo laranja na rua |
| `vapor` | 857D70, **A4AAAC, C4CACA, E2E6E4** | branco frio, para não confundir com o reboco e o linho quentes |

**Reaproveitadas, sem cor nova:** `cantaria` = `pedra_clara` (o Alto), `latao` (medalha de turno, corrimão), cúpula = `agua` (cobre com azinhavre), telhado de folha = `chapa`, `madeira`, `tecido_*`, peles e cabelos.

## 3. Gente
O operário e a operária da referência `gente`: paletó curto de lã escura, camisa sem gola, calça de lona, boné ou lenço, **ficha de turno de latão no pescoço** (o traço que identifica um operário de Fornal de longe), bota pesada. Nada de avental de couro nem luva de forja (isso é Brasa-Velha).

## 4. O que está mais fraco
- A referência dá cidade bonita demais e limpa demais no Alto; no jogo o Alto é só fundo (DD-34) e pode ficar assim.
- Densidade: as referências mostram 30 prédios num quadro; no jogo a rua cheia vem da multidão (F3), não de mais prédio.
- Sem prova de silhueta na escala de 32 px: fica para o F2.

## Veredito do orquestrador (2026-11-26, por delegação — D-174)
Aprovada. Condições para o F2: tijolo menos roxo que a referência (as rampas acima mandam); a luz de gás nunca laranja; cada construção do Fundo com pelo menos 3 andares ou chaminé viva, para não ler como Brasa-Velha; a ficha de latão no kit humano.
