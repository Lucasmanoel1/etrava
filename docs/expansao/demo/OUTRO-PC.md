# Etapa 10 da demo: o pacote em outro computador

O zip fica em `game-client/build/package/DividaDeSal-0.4.0-win.zip`. Refazer e testar aqui: `gradlew :game-client:testePacote`.

Esse teste extrai o zip numa pasta com espaço e acento, tira o Java do ambiente, usa um perfil vazio e joga 40 s sozinho. Ele não mostra o que depende de outra máquina: placa de vídeo, aviso do Windows, antivírus e som. Para isso, noutro PC:

1. [ ] Copiar o zip (nuvem ou pendrive), extrair e abrir `DividaDeSal.exe`. O aviso do Windows aparece? O antivírus reclamou?
2. [ ] O menu mostra "0.4.0" no canto, e há ícone na barra de tarefas.
3. [ ] Novo jogo: quanto tempo até poder andar? O som saiu?
4. [ ] Andar, conversar, abrir J, I e M, trocar para tela cheia nas opções.
5. [ ] Salvar, fechar, abrir de novo e carregar.
6. [ ] Está fluido? Anotar a placa de vídeo e a memória do PC.

Se algo falhar, mandar a pasta `%APPDATA%\Divida de Sal\logs`.
