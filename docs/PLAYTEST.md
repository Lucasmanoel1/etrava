# Playtest da 0.2 — roteiro (L2)

Duas partes: a primeira é para o diretor (como montar o teste); a segunda vai junto do zip para quem joga.

## Parte 1 — para o diretor

**Quem:** 3 a 5 pessoas (DD-67). Ao menos uma que não joga RPG com frequência, e ao menos uma que já jogou a 0.1.

**O que mandar:** `Etrava-0.2.0-win.zip` (pasta `game-client/build/package/`) e a Parte 2 deste arquivo. Nada mais: sem explicar a história, sem dizer o que existe fora da vila.

**O que pedir de volta:**
1. As respostas da Parte 2 (texto livre basta).
2. A pasta `%APPDATA%\Etrava\logs` inteira, zipada (tem o `etrava.log` e, se o jogo caiu, um `crash-*.txt`).
3. A pasta `%APPDATA%\Etrava\saves` (para abrir o mundo de cada pessoa e ver onde ela estava).
4. As capturas que a pessoa tirou com **F12** (`%APPDATA%\Etrava\screenshots`).

**Testes que ficam com o playtest** (ninguém mais pode fazer):
- **Sessão humana de 3 h** (ET-13, definição de pronto do PRD): pelo menos uma pessoa joga 3 h seguidas. Checklist em `docs/TESTES_MANUAIS.md`, "Sessão de 3 horas".
- **L3 / AT-18, máquina sem Java:** quem tiver um Windows sem Java instalado diz se o jogo abriu em até 15 s.
- **AT-17, placa fraca:** quem tiver GTX 1050, RX 560 ou só vídeo integrado (Intel Iris Xe) diz se o jogo ficou fluido. Se puder, abre o console com a medição: no atalho do `Etrava.exe`, acrescentar `--bench=10` e mandar o `etrava.log`.

**Depois:** cada problema relatado vira um cartão da 0.2.x ou da 0.3 (`QUADRO.md`). Relatos de "fiquei perdido" contam tanto quanto quedas.

---

## Parte 2 — para quem vai jogar

Obrigado por testar. ETRAVA é um RPG de mundo que anda sozinho: as pessoas da vila têm a vida delas, trabalham, brigam, vão embora, com ou sem você. Não há setas nem lista de tarefas. Você decide o que fazer.

### Como abrir
1. Extraia o zip numa pasta qualquer (Área de Trabalho serve).
2. Abra `Etrava.exe`. Não precisa instalar nada. Se o Windows avisar sobre o arquivo, clique em "Mais informações" → "Executar assim mesmo".

### O que fazer
- Jogue **pelo menos 1 hora**, sem pedir ajuda e sem procurar nada na internet. Se puder, 3 horas.
- Faça o que der vontade. Em algum momento, **tente sair da vila** e ver o que existe além dela.
- Salve quando quiser (**F5** salva rápido, **F9** carrega; ou pelo menu com **Esc**).
- Se algo parecer estranho, bonito ou quebrado, aperte **F12**: o jogo tira uma foto da tela.

### O que anotar
Pode ser no bloco de notas, enquanto joga. Frases curtas bastam.

1. **Onde você ficou perdido** sem saber o que fazer ou como fazer. Quanto tempo ficou assim?
2. **O que você achou que ia acontecer e não aconteceu.** (Ex.: "achei que ela ia lembrar de mim", "achei que dava para entrar ali".)
3. **Alguma pessoa do jogo ficou na sua cabeça?** Quem e por quê.
4. **Travou, caiu ou ficou preso** em algum lugar? O que você estava fazendo na hora?
5. **Texto:** alguma fala soou falsa, confusa ou com erro?
6. **Se você parou de jogar, por quê** (cansou, ficou sem saber o que fazer, acabou o tempo, outra coisa)?
7. **As três coisas que mais incomodaram**, em ordem.
8. **Uma coisa de que você gostou.**

### Se jogou 3 horas seguidas
Responda também:
- Salvou e carregou em pelo menos 5 momentos diferentes (depois de dormir, depois de trocar de lugar)? Deu certo?
- A música e os sons ajudaram, atrapalharam ou passaram despercebidos?
- Houve um trecho longo em que nada acontecia?

### Sobre o seu computador
- Placa de vídeo (se souber) e se o jogo ficou fluido.
- O computador tem Java instalado? (Se não souber, tudo bem.)
- Quanto tempo o jogo levou para abrir.

### Para mandar de volta
Suas anotações, e estas três pastas zipadas (cole o caminho na barra do Explorador de Arquivos):
- `%APPDATA%\Etrava\logs`
- `%APPDATA%\Etrava\saves`
- `%APPDATA%\Etrava\screenshots`
