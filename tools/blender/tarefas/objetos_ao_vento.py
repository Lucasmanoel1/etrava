"""Objetos de rua com movimento em laço (D-219): igual a tarefas/objetos_caldris.py, com `quadros` e `fps` por elemento."""
import bpy

from caldris import varal
from nucleo import camera, materiais, render


def executar(t):
    materiais.pasta_texturas(t["texturas"])
    L, A = t["quadro"]
    camera.montar(L, A, t["ancora"], t.get("ss", 4))
    render.montar_luz()
    render.chao_de_sombra(20.0)
    bpy.context.scene.cycles.samples = t.get("amostras", 4)
    folhas = []
    for el in t["elementos"]:
        nq, quadros = el.get("quadros", 1), []
        for f in range(nq):
            for o in [o for o in bpy.data.objects if o.type == "MESH" and not o.name.startswith("chao_sombra")]:
                bpy.data.objects.remove(o, do_unlink=True)
            varal.FORMAS[el["forma"]](el, f / nq)
            arq = "%s_%d" % (el["nome"], f)
            render.quadro(t["saida"], arq, L, A, distancia_oa=t.get("distancia_oa", 0.4), pontos=[],
                          amostras_oa=t.get("amostras", 4))
            quadros.append({"anim": "parado", "dir": 0, "f": f, "arquivo": arq, "pontos": {}})
        folhas.append({"nome": el["nome"], "quadros": quadros,
                       "animacoes": [{"nome": "parado", "direcoes": 1, "quadros": nq, "fps": el.get("fps", 8)}]})
    render.escrever_json(t["saida"], {"largura": L, "altura": A, "ancora": t["ancora"], "ss": t.get("ss", 4), "folhas": folhas})
