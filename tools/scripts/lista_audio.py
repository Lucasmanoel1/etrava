"""D-262: escreve docs/expansao/demo/OUVIR.md, a lista de músicas e sons para o diretor ouvir e aprovar.

Uso: python tools/scripts/lista_audio.py
Vale o que o jogo toca: a entrada de audio_livre.yaml passa na frente da de audio.yaml (a síntese provisória).
"""
import collections
import os

import yaml

RAIZ = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))


def ler(nome):
    with open(os.path.join(RAIZ, nome), encoding="utf-8") as f:
        return yaml.safe_load(f) or []


def main():
    sintese = {e["id"]: e for e in ler("assets/manifest/audio.yaml")}
    livre = {e["id"]: e for e in ler("assets/manifest/audio_livre.yaml")}
    onde = collections.defaultdict(list)
    for a in ler("content/areas/areas.yaml"):
        for campo in ("music", "ambience"):
            if a.get(campo):
                onde[a[campo]].append(a.get("name") or a["id"])
    linhas = ["# O que ouvir e aprovar", "",
              "Gerado por `python tools/scripts/lista_audio.py`. Os arquivos ficam em `assets/`; abra e ouça.",
              "Marque ao lado: **fica**, **troca** ou **tira** (e o porquê em duas palavras).",
              "**Provisório** quer dizer som feito por código, que ainda não tem gravação no lugar.", ""]
    for titulo, prefixo in (("Músicas", "musica."), ("Ambientes", "amb."), ("Efeitos", "sfx.")):
        ids = sorted(i for i in set(sintese) | set(livre) if i.startswith(prefixo))
        linhas += ["## " + titulo, ""]
        for i in ids:
            e = livre.get(i) or sintese[i]
            arquivos = e.get("files") or [e["file"]]
            lugares = sorted(set(onde.get(i, [])))
            resto = ""
            if lugares:
                resto = " Toca em: " + ", ".join(lugares[:4]) + (" e mais %d." % (len(lugares) - 4) if len(lugares) > 4 else ".")
            linhas.append("- [ ] `%s`%s%s" % (i, "" if i in livre else " (**provisório**)", resto))
            linhas += ["  - `assets/%s`" % a for a in arquivos]
        linhas.append("")
    with open(os.path.join(RAIZ, "docs/expansao/demo/OUVIR.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(linhas))
    print("OUVIR.md: %d sons, %d ainda provisórios" % (len(set(sintese) | set(livre)), len(set(sintese) - set(livre))))


if __name__ == "__main__":
    main()
