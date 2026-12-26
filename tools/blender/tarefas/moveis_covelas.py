"""Móveis das casas de Covelas (D-243): como tarefas/moveis.py, com as formas de interiores/moveis_covelas.py e
sem fogo. Tarefa à parte para não refazer os móveis prontos (o cache é por script importado)."""
import bpy

from interiores import moveis_covelas
from nucleo import camera, materiais, render


def _limpar():
    for ob in [o for o in bpy.data.objects
               if o.type in ("MESH", "CURVE") and not o.name.startswith("chao_sombra")]:
        bpy.data.objects.remove(ob, do_unlink=True)


def executar(t):
    materiais.pasta_texturas(t["texturas"])
    L, A = t["quadro"]
    ancora = t["ancora"]
    ss = t.get("ss", 4)
    camera.montar(L, A, ancora, ss)
    render.montar_luz()
    render.chao_de_sombra(20.0)
    bpy.context.scene.cycles.samples = t.get("amostras", 4)
    folhas = []
    for el in t["elementos"]:
        _limpar()
        moveis_covelas.FORMAS[el["forma"]](el, 0.0)
        arq = "%s_0" % el["nome"]
        render.quadro(t["saida"], arq, L, A, distancia_oa=t.get("distancia_oa", 0.4), pontos=[],
                      amostras_oa=t.get("amostras", 4))
        folhas.append({"nome": el["nome"], "animacoes": [{"nome": "parado", "direcoes": 1, "quadros": 1, "fps": 8}],
                       "quadros": [{"anim": "parado", "dir": 0, "f": 0, "arquivo": arq, "pontos": {}}]})
    render.escrever_json(t["saida"], {"largura": L, "altura": A, "ancora": ancora, "ss": ss, "folhas": folhas,
                                      "mundo": {}})
