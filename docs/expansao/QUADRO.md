# QUADRO — estado do plano e do trabalho

Atualizado em 2026-11-16. Nada da Fase E foi implementado.

## O que está escrito

| Documento | Estado |
|---|---|
| `README.md`, `ROTEIRO.md`, `ORQUESTRACAO.md` | prontos |
| `ARQUITETURA.md` (fundação, regiões, viagem, caravanas, capítulos, companheira, origens, multidão, sobrenatural, política, atlas, paleta, save) | pronto |
| `NARRATIVA.md` (0.2 inteira; 0.3 a 0.5 em esboço; calendário; glossário) | pronto, **a aprovar** |
| `DECISOES-DO-DIRETOR.md` | pronto |
| `modelos/CARTAO.md`, `modelos/CONFERENCIA.md` | prontos |

## O que faltou escrever (a sessão acabou antes)

O orquestrador escreve, nesta ordem, seguindo `modelos/CARTAO.md`:

1. **`fase-p/PLANO.md` e os cartões de P0 a P3.** A lista do que cada marco entrega está em `ROTEIRO.md` §3; o contrato técnico, em `ARQUITETURA.md` §1.1 a §1.7 (uma seção por cartão, quase direto).
2. **`v0.2/PLANO.md`** (escopo, testes ET-01 a ET-16, orçamentos, ordem de corte) e os cartões de R0 a R8. Marcos em `ROTEIRO.md` §4; contratos em `ARQUITETURA.md` §2 a §6 e §11; conteúdo em `NARRATIVA.md` §2.
3. **Os agentes** em `.claude/agents/etrava-*.md` (sete papéis, modelo e limites em `ORQUESTRACAO.md` §1).
4. `v0.3/PLANO.md`, `v0.4/PLANO.md`, `v0.5/PLANO.md`, `v0.6-a-v1.0.md`: só ao abrir cada versão.

### Testes de aceitação da 0.2 (resumo, para o `v0.2/PLANO.md`)
| ID | Critério |
|---|---|
| ET-01 | viajar processa tudo o que aconteceria no intervalo; o mundo anda durante a viagem |
| ET-02 | só se viaja para lugar conhecido; aprender o fato revela o lugar |
| ET-03 | 60 dias sem o jogador, 20 sementes: todo arco novo chega a um desfecho; as crônicas de referência do Cap. I não mudam |
| ET-04 | caravana roubada → estoque baixo → preço sobe; rota protegida reduz o assalto |
| ET-05 | companheira entra, segue por áreas e viagem, luta, vai embora; salvar e carregar dá o mesmo hash |
| ET-06 | save do esquema 6 carrega e continua |
| ET-07 | validador: camadas por capítulo, duas fontes por lugar, rotas conexas |
| ET-08 | notícia não chega antes de quem a leva |
| ET-09 | **portão visual de Brasa-Velha (diretor)** |
| ET-10 | sair no dia ~12, viver 20 dias fora, voltar: a vila mudou e comenta a ausência |
| ET-11 | tom: ≥ 2 desfechos padrão leves; no máximo metade trágica |
| ET-12 | ≥ 60 FPS; troca de região ≤ 3 s; textura medida |
| ET-13 | sessão de 3 h sem queda |
| ET-14 | contagens de `NARRATIVA.md` §2.9 |
| ET-15 | nenhum arco exige vencer luta |
| ET-16 | 200 lutas simuladas por configuração dentro das metas de `ARQUITETURA.md` §5.3 |

## Cartões

| Cartão | Estado | Agente | Observação |
|---|---|---|---|
| (nenhum cartão escrito ainda) | | | |

Estados: `livre` · `em andamento` · `em conferência` · `feito` · `voltou`.
