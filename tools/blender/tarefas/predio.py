"""Prédio de Brasa-Velha (R2-02): uma folha por variante, com sombra no chão e a imagem de brilho
das janelas. Mesmo contrato da tarefa `casa` (tarefas/casa.py), com o construtor da cidade
(ferrugem_cidade/predio.py). Os pontos em metros do jogo (luz das janelas, fumaça) vão em
`mundo`, por folha.
"""
import bpy

from ferrugem_cidade import predio
from nucleo import camera, materiais, render


def _limpar():
    for ob in [o for o in bpy.data.objects
               if (o.type == "MESH" and not o.name.startswith("chao_sombra")) or o.name.startswith("ponto.")]:
        bpy.data.objects.remove(ob, do_unlink=True)


def executar(t):
    materiais.pasta_texturas(t["texturas"])
    L, A = t["quadro"]
    ancora = t["ancora"]
    ss = t.get("ss", 4)
    camera.montar(L, A, ancora, ss)
    if A > L:   # quadro mais alto que largo (a Velha): o deslocamento da câmera é em frações da LARGURA (sensor horizontal)
        cam = bpy.context.scene.camera.data
        cam.shift_x = (L / 2.0 - ancora[0]) / L
        cam.shift_y = (ancora[1] - A / 2.0) / L
    render.montar_luz()
    render.chao_de_sombra(t.get("sombra_tamanho", 60.0))
    bpy.context.scene.cycles.samples = t.get("amostras", 4)
    variantes = t.get("variantes") or [{}]
    folhas, mundo = [], {}
    for v in variantes:
        p = dict(t)
        p.update(v)
        nome = t["id"] + ("_" + v["nome"] if v.get("nome") else "")
        _limpar()
        mundo[nome] = predio.construir(p)
        arq = "%s_0" % nome
        pts = render.quadro(t["saida"], arq, L, A, distancia_oa=t.get("distancia_oa", 1.0),
                            amostras_oa=t.get("amostras", 4))
        folhas.append({"nome": nome, "animacoes": [{"nome": "parado", "direcoes": 1, "quadros": 1, "fps": 1}],
                       "quadros": [{"anim": "parado", "dir": 0, "f": 0, "arquivo": arq, "pontos": pts}]})
    render.escrever_json(t["saida"], {"largura": L, "altura": A, "ancora": ancora, "ss": ss, "folhas": folhas,
                                      "mundo": mundo})
