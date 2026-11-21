# Fase E — Expansão do ETRAVA (da 0.1.5 à 1.0)

**Escrito em 2026-11-16**, no fim da Fase V, a pedido do diretor: planejar e arquitetar todas as atualizações depois do MVP, para que um orquestrador (Opus) execute com agentes menores.

O MVP (M0–M8) e a revisão visual (V0–V8) estão entregues e aprovados. Este conjunto de documentos é o plano do que vem depois. **Nada aqui está implementado.**

## Ordem de leitura

| # | Documento | Para quê | Quem lê |
|---|---|---|---|
| 1 | `ROTEIRO.md` | As versões da 0.1.5 à 1.0: objetivo, marcos, dependências, portões | orquestrador, diretor |
| 2 | `ORQUESTRACAO.md` | Como o orquestrador divide, despacha, confere e integra o trabalho | orquestrador |
| 3 | `ARQUITETURA.md` | Os sistemas novos: formatos de dados, API, save, validador, testes | orquestrador; agentes de código (só a seção do cartão) |
| 4 | `NARRATIVA.md` | O que acontece no mundo em cada versão: lugares, gente, arcos, limites de revelação | orquestrador; agentes de conteúdo (só a seção do cartão) |
| 5 | `DECISOES-DO-DIRETOR.md` | O que só o diretor decide, com um padrão recomendado para cada item | diretor |
| 6 | `QUADRO.md` | Onde o trabalho está: uma linha por cartão | orquestrador (atualiza a cada onda) |
| 7 | `fase-p/` | Fase P (preparação, 0.1.5): plano e cartões | quem executa |
| 8 | `v0.2/` | Versão 0.2 "Estrada": plano e cartões, marco a marco | quem executa |
| 9 | `v0.3/`, `v0.4/`, `v0.5/` | Planos das versões seguintes (cartões são escritos ao abrir cada versão) | orquestrador |
| 10 | `v0.6-a-v1.0.md` | O resto do caminho: 0.6 Orra, 0.7 Selvar, 0.8 Cantões, 0.9 Nácre, 1.0 | orquestrador, diretor |
| 10a | `LACUNAS.md` | O que o Ponto Seguro, a lore e o PRD pedem e o plano não tinha, com destino | orquestrador, diretor |
| 10b | `CRONOLOGIA.md` | O ano do mundo sem o jogador, capítulo a capítulo; os personagens-motores como arcos | orquestrador; agentes de conteúdo (só o trecho da versão) |
| 10c | `GANCHOS.md` | Os 30 ganchos, as histórias da lore, as exceções misteriosas e as cenas de tom, por versão | orquestrador |
| 10d | `TRILHAS.md` | Sistemas que atravessam versões (clima, cenas em grupo, casa, ofício, ritmo, acesso, ferramentas, lançamento) | orquestrador |
| 11 | `modelos/` | Modelos de cartão e de relatório | orquestrador, agentes |

Os agentes ficam em `.claude/agents/etrava-*.md`.

## As três regras que não mudam

1. **Hierarquia:** instruções do diretor > este plano > PRD > Ponto Seguro > lore. Onde este plano contradiz o PRD, está escrito e justificado (`ROTEIRO.md` §7).
2. **Portões:** cada cultura nova tem um portão visual antes da arte em massa; cada versão tem um portão narrativo (`DECISOES-DO-DIRETOR.md`) antes do conteúdo em massa; cada marco termina parado, com o que foi feito e como testar.
3. **O teste é o contrato.** Um cartão só está pronto quando os comandos de aceitação dele passam e alguém que não o escreveu conferiu. "Compilou" e "gerou arquivo" não contam.

## Detalhe decrescente

A Fase P e a v0.2 têm cartões prontos para despachar. A v0.3 tem marcos e lista de cartões com contrato resumido. A v0.4 e a v0.5 têm arquitetura e marcos. Da v0.6 em diante há só o esboço. É de propósito: o que se aprende numa versão muda a seguinte, e cartão escrito com dois anos de antecedência nasce errado. **Ao abrir uma versão, o orquestrador escreve os cartões dela** seguindo `modelos/CARTAO.md` e pede o ok do diretor.
