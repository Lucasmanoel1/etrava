"""Objetos de rua de Caldris (F2-03): igual a tarefas/objetos_ferrugem.py, com as formas de caldris/objetos.py,
e com a imagem de brilho (a lanterna do poste é vidro aceso) e os pontos do mundo em `mundo`."""
import bpy

from caldris import interior, moveis, objetos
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
    folhas, mundo = [], {}
    for el in t["elementos"]:
        _limpar()
        pts = {**objetos.FORMAS, **interior.FORMAS, **moveis.FORMAS}[el["forma"]](el, 0.0)
        if pts:
            mundo[el["nome"]] = pts
        arq = "%s_0" % el["nome"]
        render.quadro(t["saida"], arq, L, A, distancia_oa=t.get("distancia_oa", 0.4), pontos=[],
                      amostras_oa=t.get("amostras", 4))
        folhas.append({"nome": el["nome"], "animacoes": [{"nome": "parado", "direcoes": 1, "quadros": 1, "fps": 8}],
                       "quadros": [{"anim": "parado", "dir": 0, "f": 0, "arquivo": arq, "pontos": {}}]})
    render.escrever_json(t["saida"], {"largura": L, "altura": A, "ancora": ancora, "ss": ss, "folhas": folhas,
                                      "mundo": mundo})
