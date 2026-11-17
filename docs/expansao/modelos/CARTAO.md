# Modelo de cartão

Copie, preencha, não deixe campo vago. Regras em `ORQUESTRACAO.md` §4.

```markdown
### R3-07 — Preço por escassez
- **Agente:** etrava-codigo
- **Tamanho:** P | M | G        (P: até ~150 linhas · M: até ~400 · G: partir em dois)
- **Depende de:** R3-02, R3-05
- **Lê:**
  - `docs/expansao/ARQUITETURA.md` §3.4
  - `core-sim/src/main/java/etrava/sim/economy/Economy.java` (método `price`)
  - `CONTENT.md` seção "Comerciantes"
- **Toca:**
  - `core-sim/src/main/java/etrava/sim/economy/Economy.java`
  - `content/economy.yaml` (novo)
  - `core-sim/src/test/java/etrava/sim/EconomyTest.java`
- **Contrato:**
  - `escassez = clamp(1 + k × (1 − estoque/estoqueNormal), 0.85, 2.5)`; `k` por marca em `economy.yaml`, padrão 0.
  - `Economy.price(itemId, merchantId)` continua com a mesma assinatura.
  - Com `k = 0` todos os preços ficam idênticos aos de hoje.
- **Passos:**
  1. Ler `economy.yaml` no `ContentDb` (campo `scarcity: {marca: k}`).
  2. Aplicar o fator em `price`.
  3. Testes: `k = 0` não muda nada; `k = 1,2` com estoque em 25% dá 1,9×.
- **Aceitação:**
  - `gradlew :core-sim:test --tests "*EconomyTest*"` → verde, com os 2 testes novos.
  - `gradlew verificar` → verde; as crônicas de referência não mudam.
- **Não fazer:**
  - Não mexer em `merchants.yaml` (é do cartão R3-08).
  - Não mudar a fórmula de opinião nem de Comércio.
- **Devolve:** o diff resumido, a saída dos dois comandos, e qualquer preço do Capítulo I que tenha mudado (não deve haver).
```

## Tamanho e modelo

| Tipo de cartão | Agente | Observação |
|---|---|---|
| Sistema novo no `core-sim` | etrava-codigo | o orquestrador lê o diff inteiro |
| Tela, HUD, desenho | etrava-codigo | aceitação inclui captura; o orquestrador abre a imagem |
| Fala de NPC de camada A | etrava-conteudo | um NPC por cartão; revisão pela lista de `ORQUESTRACAO.md` §7 |
| Fala de camada B, conversas ambientes, documentos | etrava-conteudo | 3 a 4 NPCs por cartão |
| Arco (`arcs/*.yaml`) | etrava-conteudo | a tabela de estágios vem pronta de `NARRATIVA.md` |
| Fichas e scripts do Blender | etrava-arte | um cartão por família de objetos |
| Gerador de mapa, pontos, saídas | etrava-mapa | a pegada das construções vem do cartão de arte |
| Registrar, renomear, mover, contar | etrava-mecanico | zero decisão |
| Rodar aceitação | etrava-verificador | não edita nada |

## Aceitação: o que vale como prova

| Vale | Não vale |
|---|---|
| saída literal de um comando | "os testes passam" |
| captura que o orquestrador abriu | "gerei as capturas" |
| hash igual ao de referência | "não mudei o comportamento" |
| contagem do `gradlew relatorio` | "escrevi os 12 fatos" |
