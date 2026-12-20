# Versão 0.4 — Sobrenatural (Fase S)

Escrito em 2026-12-20 pelo orquestrador, a partir de `ROTEIRO.md` §5, `ARQUITETURA.md` §9, `NARRATIVA.md` §4, `GANCHOS.md`, `DECISOES-DO-DIRETOR.md` §4 e do formato de `v0.3/PLANO.md`. Plano **enxuto de propósito** (D-172): cada marco confere o seu pedaço contra o código ao abrir. Cartões de cada marco só ao abrir o marco.

**A frase:** "Você pode fazer o impossível. Alguém paga."
**O que o jogador vê:** aprende, com gente que faz, um jeito de fazer uma coisa — fechar um corte, achar o que se perdeu, não se queimar. Cada prática tem custo (sono, calor, lembrança, vigor, anos). O custo cai em quem faz, em quem pede, ou, com um objeto de transferência, **em gente que o jogador conhece e que não sabe**. Dias depois, essa gente adoece, e a vila comenta.

## 1. Decisões do diretor (DD-40 a DD-43)
Respondidas pelos padrões de `DECISOES-DO-DIRETOR.md` §4, por delegação (memória: decisões delegadas). Registradas na D-198.

| # | Resposta |
|---|---|
| DD-40 | cinco práticas de `NARRATIVA.md` §4 (a quinta, "ouvir embaixo", só indício); **nenhuma de combate**; regra de projeto: nenhuma prática resolve luta melhor que fugir |
| DD-41 | o jogador pode jogar o custo em gente que conhece (centro da lore) |
| DD-42 | custos: sono, calor, lembrança, vigor, anos |
| DD-43 | Cap. II revela V2 só como indício; "o custo vai para outro lugar" vira **verificado** (visto acontecer) |

## 2. Escopo

| Entra | Não entra |
|---|---|
| `content/practices.yaml`, `content/afflictions.yaml`; aflições em NPC e jogador (`afflictions{id: qtd}`); práticas conhecidas no save | árvore de feitiços, mana, combate mágico |
| 5 práticas (4 usáveis + 1 indício); aprender com alguém, por conversa e prova | mais de 8 práticas |
| objeto de transferência (`no_de_cobre`) e `redirect` (nearest, chosen, location) com `leak` | transferência em escala, instalações (0.6+) |
| aflição mexe em agenda, fala (`afflicted`), trabalho e preço | cura geral de aflição por item |
| fato gerado `gente_adoecendo_em_<lugar>` com versões por facção; ato `pratica_vista` | investigação resolvida |
| A1 reescrito sobre aflições sem mudar desfecho (teste de generalidade) | mudar os desfechos de A1 |
| arco D1 "O nó de cobre"; ganchos 09, 18, 29 e as duas histórias menores | V2 confirmado |
| tela/aba de práticas no caderno; aviso de custo antes de usar; ícones e efeitos (brasa, olheira) pelo tema da Fase U | cinemática de magia |
| save 10 | — |

## 3. Marcos

| Marco | Nome | Pronto quando | Paradas |
|---|---|---|---|
| **S0** | Abertura | DD-40..43 registradas; confere `ARQUITETURA.md` §9 contra o código (Rules, Condition, Effect, SaveGame); espinhas de D1 e das práticas fechadas; saves de exemplo do esquema 9 | fim do marco |
| **S1** | Motor das práticas | `Practice`, `Cost`, `Affliction` no `core-sim`; efeitos `afflict`/`practice`/`heal`, condições `afflicted`/`knowsPractice`; eventos `CostLanded`, `AfflictionChanged`; save 10 (9 carrega); aflição mexe na agenda; teste com dados mínimos | fim do marco |
| **S2** | Rumor e consequência | fato gerado `gente_adoecendo_em_<lugar>` com versões por facção; `pratica_vista`; recuperação por dia; A1 reescrito sobre aflições, **crônicas de referência iguais** | fim do marco |
| **S3** | Cliente | aba de práticas; aviso de custo e de para quem cai; sinais visíveis (cansaço, febre) no sprite/retrato e no HUD; console (`praticar`, `aflicao`) | **portão visual (diretor)** do sinal de aflição e da aba |
| **S4** | Conteúdo | as 5 práticas; mestres (Belmiro, Odila, Nalia, andarilho de Orra, vendedor de Berta); D1; ganchos 09, 18, 29; falas de NPC afligido; documentos | fim do marco |
| **S5** | Integração e desfechos | 60 dias em 20 sementes; D1 chega a desfecho sem o jogador; jogador que usa o nó de cobre vê o custo cair em alguém nomeado; origem Fornal também | fim do marco |
| **S6** | Polimento e 0.4.0 | capturas `s6`, `PLAYTEST` atualizado, `version = "0.4.0"`, `distWin` | **fim de versão** |

## 4. Testes de aceitação (ST)

| ID | Critério |
|---|---|
| ST-01 | usar uma prática com `bearer: caster` aplica a aflição em quem faz e a agenda muda |
| ST-02 | com o nó de cobre, o custo cai em terceiro (descontado o `leak`); o terceiro não sabe de quem |
| ST-03 | aflição de NPC muda agenda, fala e trabalho nos estágios do dado; recupera por dia |
| ST-04 | gente adoecendo junto gera o fato com versões por facção; ser visto praticando gera `pratica_vista` |
| ST-05 | A1 reescrito tem os mesmos desfechos; crônicas de referência do Cap. I não mudam |
| ST-06 | save 9 carrega no 10 e continua; salvar/carregar dá o mesmo hash |
| ST-07 | validador: camadas por capítulo (V2 só hint), práticas e aflições referenciadas existem, duas fontes por fato de ramificação |
| ST-08 | 60 dias sem o jogador, 20 sementes (`gradlew desfechos`): D1 chega a desfecho; ≥ 2 leves; no máximo metade trágica |
| ST-09 | nenhuma prática dá vantagem em luta; nenhum arco exige vencer luta |
| ST-10 | **portão visual de práticas e aflição (diretor)** |
| ST-11 | ≥ 60 FPS; interface passa nos limites (`LimitesUi`) e no contraste 4,5:1 |

**Fora, por decisão (D-172):** sessão automática de horas, robô novo, rodadas repetidas. Portão de marco: `gradlew verificar` + olhar capturas.

## 5. Orçamento
- **Dreamina:** sem crédito desde 2026-12-09 (memória): tentar uma vez; senão busto do Blender. Retratos novos: andarilho de Orra e vendedor de Berta.
- **Arte:** ícones de prática (5) e de aflição (5) no pipeline de ícones da U5; sinal de aflição por tinta/olheira, sem sprite novo.
- **Paleta:** sem cor nova fora da v3, se possível.
- **Agentes:** cartões pequenos, um por agente; verificador só nos comandos de aceitação.

## 6. Ordem de corte
1. "Ouvir embaixo" fica só como fala; sai da aba.
2. Ganchos 18 e 29 viram um só.
3. Efeito visual de aflição só no HUD e no retrato.
4. Origem Fornal sem práticas próprias (usa as mesmas).
Nunca se corta: custo redirecionável, o rumor da vizinhança adoecendo, A1 sem mudar desfecho, o portão visual.

## 7. Riscos
- **Virar sistema de magia:** poucas, caras, lentas, sociais; ST-09.
- **Aflição não ser notada:** sinal visual e fala no S3/S4 antes do conteúdo em massa.
- **Mexer em A1 e quebrar crônicas:** ST-05 roda ao fim do S2.
- **Tom moralizante:** o jogo não avisa que é errado; só mostra o nome de quem pagou.

## 8. Cartões do S0
- **S0-01** Registrar DD-40..43 (D-198). *Feito.*
- **S0-02** Conferir §9 contra o código; lista de diferenças em `v0.4/S0.md`.
- **S0-03** Espinhas das 5 práticas e de D1 (`NARRATIVA.md` §4 → `v0.4/ESPINHAS.md`).
- **S0-04** Saves de exemplo do esquema 9 (da etiqueta `v0.3.5`).
- **S0-05** Cartões do S1 em `v0.4/S1.md`.
