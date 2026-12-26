"""Fachadas da Rua das Lanternas (D-235): a mesma tarefa do prédio de Caldris, com outro construtor
(caldris/casa_noite.py). Tipo próprio para a chave do cache dos prédios prontos não mudar."""
from caldris import casa_noite
from tarefas import predio_caldris as base


def executar(t):
    base.predio_caldris = casa_noite
    base.executar(t)
