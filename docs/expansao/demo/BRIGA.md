# Briga não é guerra (combate, etapa 2 — D-250)

Regra da etapa: numa briga ninguém quer morrer nem matar. Matar gente passa a ser sempre um ato separado, escolhido.

## Contrato
**Gente cai, não morre.** Inimigo `human` com vida ≤ 0 (golpe do jogador ou de aliado, em qualquer luta) fica `DOWN` ("caido"), vida 1, desacordado. Bicho e vulto morrem como antes.
- Cair conta como parar de lutar (`onWin`) e treina como o abate. `abatidos.<tipo>` só sobe se morrer.
- Diante do caído: `saquear` (revistar uma vez; ele continua caído, `revistado`) e `executar` (ato `execucao`, morre). `poupar` não faz nada. Sem escolha, ele levanta depois de 45 s de combate (`DOWN_TIME`) e vai embora (`LEAVING`, evento `levantou`).
- Eventos `EnemyChanged`: `caiu` (fala `cai`), `levantou`. O saque deixa de ser automático na queda.

**Encontro `brawl: true`.** Começa com `BrawlStarted`. Enquanto dura (`Combat.emBriga()`):
- O jogador luta de punho, mesmo com arma equipada; `DrawWeapon` (tecla X) saca ou guarda. `Combat.naMao()` diz o que está na mão.
- O primeiro golpe que acerta com a arma sacada comete o ato `puxou_arma`; quem briga diz a fala `arma` e passa a fugir ou se render com o dobro de `flee` (teto 0,9).
- `grab`: objetos no chão, só durante a briga. `Grab` pega a até 2,2 m. Item de categoria `improviso`, com `stats: {dano, golpes, atordoa}`: vale `golpes` acertos e quebra (`HandChanged quebrou`); cada acerto atordoa por `atordoa` segundos e corta o golpe anunciado. Não vai para a mochila.
- Render-se (R) vale contra qualquer gente da briga: param. Só leva dinheiro quem tem `robs`.
- Perder: sem perder itens (dinheiro só com `robs`), acorda na mesma área, 1 h depois. Área ou inimigo letal continua letal. `onLose` roda ao cair e ao pedir para parar.

**Largar no meio (D-259).** Sair da área ou escapar do alcance de todos, com a briga já começada, roda `onFlee`: ato `fugiu_briga`, fato próprio do encontro, `briga_fugiu_dia` por 7 dias.

## Espinha
| Encontro | Onde e quando | Quem | O que se agarra |
|---|---|---|---|
| `briga_bar` | `fornal_bar`, sexta e sábado, 20–23 h | `brigao` + `bebado`, que entram pela porta | garrafa no `balcao`, banquinho em `mesa_2` |
| `briga_coreto` | `fornal_coreto`, 20–23 h | `brigao` + `bebado` | garrafa em `mesa`, banquinho em `plateia_2` |
| `cobrador_lanternas` | já existe; vira briga | `cobrador` | garrafa em `roda_2` |

- **Brigão:** estivador grande, vaidoso, perde o emprego se faltar amanhã. Bate forte, avisa muito, não corre atrás.
- **Bêbado:** ri, erra, cai fácil, pede desculpa a quem não ofendeu. Foge cedo.
- **Cobrador:** funcionário. Bater é serviço; apanhar não está no contrato.
- **Depois:** quem estava na sala comenta uma vez, com opinião própria. Ninguém elogia o jogador como herói. Puxar arma pesa mais que perder.
- **Medida:** de punho e com Luta 5, o jogador vence a `briga_bar` em 40 a 65 % das vezes; com garrafa ou banco, mais. (Medido em 400 lutas do robô, que esquiva bem: 49,5 % e 99,3 %.)
