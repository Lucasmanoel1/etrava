"""Áudio gravado de licença livre (D-139): baixa as fontes, nivela, monta os ambientes em laço e
escreve assets/audio/livre/ e assets/manifest/audio_livre.yaml.

Uso:  python tools/scripts/audio_livre.py [--baixar] [--so=musica|efeitos|ambiente] [--id=sfx.bicho]
Pede: pip install soundfile numpy py7zr   (a libsndfile lê MP3 e escreve Vorbis; não precisa de ffmpeg)

As fontes ficam em arte-bruta/audio/ (fora do git, como o resto de arte-bruta). --baixar busca o que
faltar. O manifesto gerado tem prioridade sobre audio.yaml (o som sintetizado do M8, que continua
como reserva para o que não tem gravação: os sons de fenômeno e o da derrota).

Para trocar uma faixa: mude a lista em MUSICAS (ou EFEITOS/AMBIENTES) e rode de novo.
Quem escreveu este roteiro não escuta: as escolhas foram por título, gênero e medida (duração,
volume, ataques por segundo, brilho). Vale conferir de ouvido.
"""
import os
import sys
import urllib.parse
import urllib.request
import zipfile

import numpy as np
import soundfile as sf

RAIZ = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
BRUTO = os.path.join(RAIZ, "arte-bruta", "audio")
FONTES = os.path.join(BRUTO, "fontes")
MUSICA_BRUTA = os.path.join(BRUTO, "musica_bruta")
SAIDA = os.path.join(RAIZ, "assets", "audio", "livre")
MANIFESTO = os.path.join(RAIZ, "assets", "manifest", "audio_livre.yaml")
SR = 44100
RNG = np.random.default_rng(1905)   # ambientes montados sempre iguais

# ------------------------------------------------------------------ fontes
OGA = "https://opengameart.org/sites/default/files/"
INCOMPETECH = "https://incompetech.com/music/royalty-free/mp3-royaltyfree/"
# pasta em fontes/ -> (arquivo, URL, autor, licença, página)
PACOTES = {
    "kenney_rpg": ("RPGsounds_Kenney.zip", OGA + "RPGsounds_Kenney.zip", "Kenney", "CC0",
                   "opengameart.org/content/50-rpg-sound-effects"),
    "artisticdude_rpg": ("rpg_sound_pack.zip", OGA + "rpg_sound_pack.zip", "artisticdude", "CC0",
                         "opengameart.org/content/rpg-sound-pack"),
    "tinysized": ("tinysized.zip", OGA + "tinysized.zip", "Vehicle (TinySized SFX)", "CC0",
                  "opengameart.org/content/fantasy-sound-effects-tinysized-sfx"),
    "commons_birds": ("Birds_singing_in_garden.mp3",
                      "https://upload.wikimedia.org/wikipedia/commons/transcoded/8/80/Birds_singing_in_garden.ogg/Birds_singing_in_garden.ogg.mp3",
                      "ezwa (PDSounds)", "Domínio público", "commons.wikimedia.org/wiki/File:Birds_singing_in_garden.ogg"),
    "jaggedstone_dungeon": ("dungeon_ambient_1.ogg", OGA + "dungeon_ambient_1_0.ogg", "JaggedStone", "CC0",
                            "opengameart.org/content/loopable-dungeon-ambience"),
    "wolfgang_crickets": ("crickets.mp3", OGA + "crickets_1.mp3", "Wolfgang_", "CC0",
                          "opengameart.org/content/crickets-ambient-noise-loopable"),
    "caveboytup_wolf": ("wolf_monster.mp3", OGA + "wolf_monster_6.mp3", "CaveboyTup", "CC0",
                        "opengameart.org/content/wolf-monster-sound"),
    "pagdev_fire": ("fire.wav", OGA + "fire.wav", "PagDev", "CC0", "opengameart.org/content/fireplace-sound-loop"),
    "oga_hurt": ("hurt_01.mp3", OGA + "hurt_01.mp3", "EZduzziteh", "CC0", "opengameart.org/content/hurt-sound-effects"),
    "commons_wolf": ("Wolf_howls.ogg", "https://upload.wikimedia.org/wikipedia/commons/8/87/Wolf_howls.ogg",
                     "U.S. National Park Service", "Domínio público", "commons.wikimedia.org/wiki/File:Wolf_howls.ogg"),
    "commons_wind": ("Howling_wind.ogg", "https://upload.wikimedia.org/wikipedia/commons/2/2d/Howling_wind.ogg",
                     "Wikimedia Commons", "CC0", "commons.wikimedia.org/wiki/File:Howling_wind.ogg"),
    "commons_restaurant": ("Restaurant_ambience.mp3",
                           "https://upload.wikimedia.org/wikipedia/commons/transcoded/b/b5/Restaurant_ambience.ogg/Restaurant_ambience.ogg.mp3",
                           "stephan (PDSounds)", "Domínio público",
                           "commons.wikimedia.org/wiki/File:Restaurant_ambience.ogg"),
    # D-215: bichos
    "alys_hens": ("Hens_leaving_coop.mp3", "https://upload.wikimedia.org/wikipedia/commons/transcoded/0/00/Hens_leaving_coop.ogg/Hens_leaving_coop.ogg.mp3", "alys (PDSounds)", "Domínio público",
                  "commons.wikimedia.org/wiki/File:Hens_leaving_coop.ogg"),
    "alys_hen": ("Hen_announcing_shes_lain_an_egg.mp3", "https://upload.wikimedia.org/wikipedia/commons/transcoded/4/44/Hen_announcing_shes_lain_an_egg.ogg/Hen_announcing_shes_lain_an_egg.ogg.mp3", "alys (PDSounds)",
                 "Domínio público", "commons.wikimedia.org/wiki/File:Hen_announcing_shes_lain_an_egg.ogg"),
    "alys_rooster": ("Medium_rooster_crowing.mp3", "https://upload.wikimedia.org/wikipedia/commons/transcoded/0/0d/Medium_rooster_crowing.ogg/Medium_rooster_crowing.ogg.mp3", "alys (PDSounds)", "Domínio público",
                     "commons.wikimedia.org/wiki/File:Medium_rooster_crowing.ogg"),
    "alys_rooster2": ("Small_rooster_crowing.mp3", "https://upload.wikimedia.org/wikipedia/commons/transcoded/c/c5/Small_rooster_crowing.ogg/Small_rooster_crowing.ogg.mp3", "alys (PDSounds)", "Domínio público",
                      "commons.wikimedia.org/wiki/File:Small_rooster_crowing.ogg"),
    "oga_sheep": ("sheep_baa.flac", OGA + "sheep_baa.flac", "AntumDeluge / mikewest", "CC0", "opengameart.org/content/sheep-baa"),
    "oga_cat": ("cat_softmew.wav", OGA + "cat_softmew.wav", "Kerzoven", "CC0", "opengameart.org/content/cat-purr-meow"),
    "oga_dog": ("dog.7z", OGA + "dog.7z", "pauliuw", "CC0", "opengameart.org/content/dog-sounds"),
    "oga_crow": ("crow_caw.wav", OGA + "crow_caw.wav", "zeroisnotnull", "CC0", "opengameart.org/content/crow-caw"),
    "ylmir_rain": ("rain_ogg.zip", OGA + "Rain%20OGG.zip", "Ylmir", "CC0", "opengameart.org/content/rain-loopable"),   # D-221
    "oga_crows": ("Crows.ogg", OGA + "Crows.ogg", "IgnasD", "CC0", "opengameart.org/content/crows-singing"),
    "oga_wings": ("wings_flap_large.zip", OGA + "wings_flap_large.zip", "AntumDeluge / michaelvanham", "CC0",
                  "opengameart.org/content/large-wings-flap"),
}
EXTRAS = {"oga_hurt": [("hurt_0%d.mp3" % i, OGA + "hurt_0%d.mp3" % i) for i in range(2, 7)],
          "oga_cat": [(n, OGA + n) for n in ("cat_mewfood.wav", "cat_purractive_loop.wav")]}

K = "kenney_rpg/OGG/"
A = "artisticdude_rpg/RPG Sound Pack/"
T = "tinysized/sfx-cc0/"

# id da música -> faixas de Kevin MacLeod (incompetech.com), CC BY 4.0. Várias por lugar: o jogo
# sorteia uma, deixa um respiro de silêncio e toca outra (AudioPlayer).
MUSICAS = {
    "musica.vila": ["Angevin B", "Suonatore di Liuto", "Teller of the Tales", "Pippin the Hunchback"],
    "musica.noite": ["Evening Fall - Harp", "Midnight Tale", "Decline"],
    "musica.casa": ["Lord of the Land", "Village Consort"],
    "musica.taverna": ["Master of the Feast", "Folk Round", "Achaidh Cheide", "Thatched Villagers"],
    "musica.estrada": ["Moorland", "Skye Cuillin", "Dark Times"],
    "musica.ruina": ["Ossuary 5 - Rest", "Ossuary 6 - Air", "Gathering Darkness", "Rites"],
    "musica.combate": ["Crossing the Chasm", "Five Armies", "Prelude and Action"],
    "musica.menu": ["Heavy Heart"],
    # F5-08: Fornal (Caldris) — metal e drone, sem a gaita da vila
    "musica.fornal": ["Industrial Revolution", "Long Note Four", "Dark Walk"],
}
VOLUME_MUSICA = {"musica.combate": -18.0}   # dB RMS; o resto em -20

# id do efeito -> lista de (arquivo em fontes/, opções). Cada item vira uma variação.
EFEITOS = {
    "sfx.passo.terra": [(T + "soil-steps-01.wav", {"partes": 3, "grave": 3500}), (K + "footstep02.ogg", {"grave": 3000}),
                        (K + "footstep04.ogg", {"grave": 3000}), (K + "footstep09.ogg", {"grave": 3000})],
    "sfx.passo.pedra": [(K + "footstep03.ogg", {}), (K + "footstep07.ogg", {}), (K + "footstep08.ogg", {}),
                        (K + "footstep05.ogg", {})],
    "sfx.passo.madeira": [(K + "footstep00.ogg", {}), (K + "footstep01.ogg", {}), (K + "footstep06.ogg", {}),
                          (T + "boots-leather-step-01.wav", {})],
    "sfx.ui.clique": [(K + "bookPlace1.ogg", {"pico": 0.45}), (K + "bookPlace2.ogg", {"pico": 0.45}),
                      (K + "bookPlace3.ogg", {"pico": 0.45})],
    "sfx.ui.pagina": [(K + "bookFlip1.ogg", {"pico": 0.5}), (K + "bookFlip2.ogg", {"pico": 0.5}),
                      (K + "bookFlip3.ogg", {"pico": 0.5}), (T + "book-page-02.wav", {"pico": 0.5})],
    "sfx.ui.anotado": [(K + "bookOpen.ogg", {"pico": 0.5, "depois": K + "bookFlip2.ogg"})],
    "sfx.porta": [(K + "doorOpen_1.ogg", {}), (K + "doorOpen_2.ogg", {}), (A + "world/door.wav", {})],
    "sfx.moedas": [(K + "handleCoins.ogg", {}), (K + "handleCoins2.ogg", {}), (A + "inventory/coin.wav", {}),
                   (A + "inventory/coin2.wav", {}), (T + "coins-shake-01.wav", {})],
    "sfx.comer": [(T + "wood-bowl-spoon-01.wav", {}), (T + "wood-bowl-spoon-02.wav", {}),
                  (T + "wood-bowl-spoon-03.wav", {}), (T + "wood-bowl-spoon-04.wav", {})],
    # D-226: três dados de osso sacudidos num copo e o copo batendo na mesa ("chocalho": tantas batidinhas curtas)
    "sfx.dados": [(T + "wood-bowl-spoon-0%d.wav" % i, {"chocalho": 9, "pico": 0.45, "agudo": 300}) for i in (1, 2, 3)],
    "sfx.copo": [(K + "chop.ogg", {"max": 0.3, "pico": 0.5, "sumir": 0.1})],
    "sfx.item": [(K + "cloth1.ogg", {}), (K + "cloth3.ogg", {}), (K + "handleSmallLeather.ogg", {}),
                 (K + "handleSmallLeather2.ogg", {}), (K + "dropLeather.ogg", {})],
    "sfx.trabalho": [(T + "metal-hammer-hit-01.wav", {"max": 1.2}), (T + "metal-hammer-hit-02.wav", {"max": 1.2}),
                     (K + "chop.ogg", {})],
    "sfx.combate.golpe": [(A + "battle/swing.wav", {}), (A + "battle/swing2.wav", {}), (A + "battle/swing3.wav", {})],
    "sfx.combate.esquiva": [(A + "inventory/cloth-heavy.wav", {}), (A + "inventory/cloth.wav", {}),
                            (T + "boots-leather-jump-01.wav", {})],
    "sfx.combate.acerto": [(K + "knifeSlice.ogg", {}), (K + "knifeSlice2.ogg", {}), (K + "chop.ogg", {})],
    # D-249: o que se ouve quando o golpe acerta: a mão, o fio, o peso e o corpo de terra do vulto
    "sfx.combate.impacto.punho": [(K + "dropLeather.ogg", {"grave": 1600, "max": 0.3}), (K + "bookPlace1.ogg", {"grave": 1300, "max": 0.3}),
                                  (K + "bookPlace3.ogg", {"grave": 1300, "max": 0.3})],
    "sfx.combate.impacto.corte": [(K + "knifeSlice.ogg", {}), (K + "knifeSlice2.ogg", {})],
    "sfx.combate.impacto.pancada": [(K + "chop.ogg", {"grave": 2200, "max": 0.4, "pico": 0.8}), (K + "doorClose_2.ogg", {"grave": 900, "max": 0.35, "pico": 0.8}),
                                    (K + "doorClose_4.ogg", {"grave": 900, "max": 0.35, "pico": 0.8})],
    "sfx.combate.impacto.terra": [(T + "mud-steps-01.wav", {"inicio": 0.08, "max": 0.35, "grave": 2500}), (T + "mud-steps-03.wav", {"inicio": 0.18, "max": 0.35, "grave": 2500})],
    "sfx.combate.dano": [("oga_hurt/hurt_0%d.mp3" % i, {}) for i in range(1, 7)],
    "sfx.combate.lobo": [("caveboytup_wolf/wolf_monster.mp3", {}), (A + "NPC/gutteral beast/mnstr2.wav", {}),
                         (A + "NPC/gutteral beast/mnstr4.wav", {}), (A + "NPC/gutteral beast/mnstr7.wav", {})],
    "sfx.combate.vulto": [(A + "NPC/shade/shade%d.wav" % i, {"pico": 0.6}) for i in (2, 6, 8, 11, 13)],
    "sfx.combate.uivo": [("commons_wolf/Wolf_howls.ogg", {"inicio": 0.0, "max": 7.5, "sumir": 2.0, "pico": 0.6})],
    # D-218: o trabalho que se ouve na rua (o quadro da pancada e a distância são do jogo, app/Oficios.java)
    "sfx.oficio.martelo": [(T + "metal-hammer-hit-01.wav", {"max": 1.1, "pico": 0.6, "sumir": 0.3}),
                           (T + "metal-hammer-hit-02.wav", {"max": 1.1, "pico": 0.6, "sumir": 0.3})],
    "sfx.oficio.terra": [(T + "mud-steps-01.wav", {"inicio": 0.08, "max": 0.4, "pico": 0.5, "grave": 3500}),
                         (T + "mud-steps-03.wav", {"inicio": 0.18, "max": 0.35, "pico": 0.5, "grave": 3500}),
                         (T + "soil-steps-01.wav", {"max": 0.4, "pico": 0.5, "grave": 3000})],
    "sfx.oficio.fardo": [(K + "dropLeather.ogg", {"pico": 0.5}), (T + "cloth-pouch-shake-01.wav", {"pico": 0.5}),
                         (K + "cloth2.ogg", {"pico": 0.45})],
    "sfx.oficio.madeira": [(K + "chop.ogg", {"pico": 0.5}), (K + "creak3.ogg", {"pico": 0.35}),
                           (T + "handsaw-sawing-wood-01.wav", {"inicio": 4.55, "max": 1.3, "pico": 0.35, "sumir": 0.2})],
    "sfx.oficio.agua": [(T + "water-pour-01.wav", {"inicio": 0.2, "max": 1.2, "pico": 0.4, "sumir": 0.2}),
                        (T + "water-drop-01.wav", {"pico": 0.35}), (T + "water-drop-02.wav", {"pico": 0.35})],
    "sfx.oficio.louca": [(K + "metalPot1.ogg", {"pico": 0.35}), (K + "metalPot2.ogg", {"pico": 0.35}),
                         (T + "wood-bowl-spoon-01.wav", {"pico": 0.4}), (T + "wood-bowl-spoon-03.wav", {"pico": 0.4})],
    "sfx.oficio.papel": [(K + "bookFlip2.ogg", {"pico": 0.35}), (K + "bookFlip3.ogg", {"pico": 0.35})],
    # D-215: bichos (o volume por distância é do jogo, app/Fauna.java)
    "sfx.bicho.galinha": [("alys_hens/Hens_leaving_coop.mp3", {"inicio": 1.0, "max": 1.3, "pico": 0.5, "sumir": 0.2}),
                          ("alys_hens/Hens_leaving_coop.mp3", {"inicio": 4.0, "max": 1.0, "pico": 0.5, "sumir": 0.2}),
                          ("alys_hen/Hen_announcing_shes_lain_an_egg.mp3", {"inicio": 2.0, "max": 0.75, "pico": 0.45, "sumir": 0.15}),
                          ("alys_hen/Hen_announcing_shes_lain_an_egg.mp3", {"inicio": 4.0, "max": 1.15, "pico": 0.45, "sumir": 0.15})],
    "sfx.bicho.galo": [("alys_rooster/Medium_rooster_crowing.mp3", {"inicio": 2.9, "max": 2.6, "pico": 0.55, "sumir": 0.3}),
                       ("alys_rooster2/Small_rooster_crowing.mp3", {"inicio": 2.6, "max": 2.6, "pico": 0.55, "sumir": 0.3})],
    "sfx.bicho.ovelha": [("oga_sheep/sheep_baa.flac", {"pico": 0.5, "sumir": 0.12})],
    "sfx.bicho.gato": [("oga_cat/cat_softmew.wav", {"inicio": 0.3, "max": 0.9, "pico": 0.45}),
                       ("oga_cat/cat_mewfood.wav", {"inicio": 0.3, "max": 0.7, "pico": 0.45})],
    "sfx.bicho.ronrom": [("oga_cat/cat_purractive_loop.wav", {"inicio": 0.3, "max": 3.2, "pico": 0.5, "sumir": 0.9})],
    "sfx.bicho.cao": [("oga_dog/Dog/Dog Bark 1.wav", {"pico": 0.5}), ("oga_dog/Dog/Dog Bark 2.wav", {"pico": 0.5}),
                      ("oga_dog/Dog/Dog Bark.wav", {"pico": 0.5})],
    "sfx.bicho.corvo": [("oga_crow/crow_caw.wav", {"pico": 0.5, "sumir": 0.12}),
                        ("oga_crows/Crows.ogg", {"inicio": 5.2, "max": 1.0, "pico": 0.45, "sumir": 0.2})],
    "sfx.bicho.asas": [("oga_wings/wings_flap_large.flac", {"max": 0.7, "pico": 0.5, "agudo": 300}),
                       ("oga_wings/wings_flap_large.flac", {"inicio": 0.95, "max": 0.7, "pico": 0.5, "agudo": 300})],
}
FONTE_DO_PACOTE = {k: v for k, v in PACOTES.items()}


# ------------------------------------------------------------------ utilidades de som
def ler(caminho, mono=False):
    """Lê qualquer formato da libsndfile como float32 (n, 2) em 44,1 kHz."""
    x, sr = sf.read(caminho, dtype="float32", always_2d=True)
    if x.shape[1] == 1:
        x = np.repeat(x, 2, axis=1)
    x = x[:, :2]
    if sr != SR:
        n = int(round(len(x) * SR / sr))
        pos = np.linspace(0, len(x) - 1, n)
        x = np.stack([np.interp(pos, np.arange(len(x)), x[:, c]) for c in range(2)], axis=1).astype("float32")
    if mono:
        x = x.mean(axis=1, keepdims=True)
    return x


def rms_db(x):
    return 20 * np.log10(float(np.sqrt((x ** 2).mean())) + 1e-9)


def nivelar(x, alvo_db, teto=0.92):
    """Leva o RMS ao alvo; o que passar do teto é dobrado com suavidade (limitador de joelho)."""
    x = x * (10 ** ((alvo_db - rms_db(x)) / 20))
    pico = float(np.abs(x).max())
    if pico > teto:
        joelho = teto * 0.8
        a = np.abs(x)
        acima = a > joelho
        x = np.where(acima, np.sign(x) * (joelho + (teto - joelho) * np.tanh((a - joelho) / (teto - joelho))), x)
    return x.astype("float32")


def pico(x, alvo):
    p = float(np.abs(x).max())
    return (x * (alvo / p)).astype("float32") if p > 0 else x


def bordas(x, entrar=0.01, sair=0.05):
    n1, n2 = min(len(x) // 2, int(entrar * SR)), min(len(x) // 2, int(sair * SR))
    x = x.copy()
    if n1 > 0:
        x[:n1] *= np.linspace(0, 1, n1)[:, None]
    if n2 > 0:
        x[-n2:] *= np.linspace(1, 0, n2)[:, None]
    return x


def aparar(x, limiar=0.012):
    """Tira o silêncio do começo e do fim."""
    a = np.abs(x).max(axis=1)
    idx = np.nonzero(a > limiar * max(1e-6, a.max()) / 0.5 * 0.5)[0]
    if len(idx) == 0:
        return x
    return x[max(0, idx[0] - 64): min(len(x), idx[-1] + int(0.03 * SR))]


def filtro(x, grave=None, agudo=None):
    """Passa-baixas (grave = corte em Hz) e passa-altas (agudo) por FFT, com queda suave de uma oitava."""
    X = np.fft.rfft(x, axis=0)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = np.ones_like(f)
    if grave:
        g *= np.clip(1 - np.log2(np.maximum(f, 1) / grave), 0, 1)
    if agudo:
        g *= np.clip(1 + np.log2(np.maximum(f, 1) / agudo), 0, 1)
    return np.fft.irfft(X * g[:, None], n=len(x), axis=0).astype("float32")


def laco(x, cruzar=3.0):
    """Faz um laço sem emenda: o fim é fundido no começo."""
    n = int(cruzar * SR)
    if len(x) < 3 * n:
        n = len(x) // 3
    corpo, cauda = x[:-n].copy(), x[-n:]
    t = np.linspace(0, 1, n)[:, None]
    corpo[:n] = corpo[:n] * np.sqrt(t) + cauda * np.sqrt(1 - t)
    return corpo


def repetir(x, segundos, cruzar=0.4):
    """Estica um laço curto repetindo-o com fusão."""
    base = laco(x, cruzar)
    vezes = int(np.ceil(segundos * SR / len(base)))
    return np.concatenate([base] * vezes, axis=0)


def trecho(x, segundos, inicio=0.0):
    a = int(inicio * SR)
    return x[a: a + int(segundos * SR)]


def espalhar(leito, eventos, quantos, ganho=(0.3, 0.9)):
    """Soma eventos curtos em posições sorteadas do leito, com volume e lado variados."""
    y = leito.copy()
    for _ in range(quantos):
        e = eventos[RNG.integers(len(eventos))]
        e = pico(bordas(e, 0.02, 0.15), RNG.uniform(*ganho))
        lado = RNG.uniform(0.25, 0.75)
        e = e * np.array([[np.sqrt(1 - lado), np.sqrt(lado)]], dtype="float32") * 1.4
        p = int(RNG.integers(0, max(1, len(y) - len(e))))
        y[p: p + len(e)] += e[: len(y) - p]
    return y


def gravar(caminho, x, qualidade):
    """qualidade: compressão da libsndfile, 0 (melhor, maior) a 1 (menor); 0,7 dá ~110 kbit/s em estéreo."""
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    x = np.clip(x, -0.99, 0.99).astype("float32")
    with sf.SoundFile(caminho, "w", samplerate=SR, channels=x.shape[1], format="OGG", subtype="VORBIS",
                      compression_level=qualidade) as out:
        for i in range(0, len(x), 16384):   # aos pedaços: a libsndfile cai com um bloco só, grande
            out.write(x[i: i + 16384])
    return os.path.getsize(caminho)


def fonte(rel):
    return os.path.join(FONTES, rel.replace("/", os.sep))


# ------------------------------------------------------------------ baixar
def buscar(url, destino):
    if os.path.exists(destino) and os.path.getsize(destino) > 0:
        return
    os.makedirs(os.path.dirname(destino), exist_ok=True)
    print("  baixando", url)
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (audio-fetch)"})
    with urllib.request.urlopen(req, timeout=120) as r, open(destino, "wb") as f:
        f.write(r.read())


def baixar_tudo():
    for pasta, (arq, url, *_resto) in PACOTES.items():
        destino = os.path.join(FONTES, pasta, arq)
        novo = not os.path.exists(destino)
        buscar(url, destino)
        for arq2, url2 in EXTRAS.get(pasta, []):
            buscar(url2, os.path.join(FONTES, pasta, arq2))
        base = os.path.abspath(os.path.join(FONTES, pasta))
        if novo and arq.endswith(".zip"):
            with zipfile.ZipFile(destino) as z:
                for n in z.namelist():   # nada de caminho para fora da pasta
                    assert os.path.abspath(os.path.join(base, n)).startswith(base), n
                z.extractall(base)
        if novo and arq.endswith(".7z"):
            import py7zr
            with py7zr.SevenZipFile(destino) as z:
                assert all(not n.startswith(("/", "..")) and ":" not in n for n in z.getnames())
                z.extractall(base)
    for faixas in MUSICAS.values():
        for t in faixas:
            buscar(INCOMPETECH + urllib.parse.quote(t) + ".mp3", os.path.join(MUSICA_BRUTA, t + ".mp3"))


# ------------------------------------------------------------------ as três famílias
def nome_arquivo(titulo):
    s = titulo.lower().replace(" - ", "_").replace(" ", "_")
    return "".join(c for c in s if c.isalnum() or c == "_")


def fazer_musicas(entradas):
    for mid, faixas in MUSICAS.items():
        arquivos = []
        for t in faixas:
            x = aparar(ler(os.path.join(MUSICA_BRUTA, t + ".mp3")), 0.004)
            x = bordas(nivelar(x, VOLUME_MUSICA.get(mid, -20.0)), 1.2, 2.5)
            rel = "audio/livre/musica/" + nome_arquivo(t) + ".ogg"
            kb = gravar(os.path.join(RAIZ, "assets", rel), x, 0.7) // 1024
            print(f"  {mid:16s} {t:26s} {len(x) / SR:5.0f} s  {kb:5d} KB")
            arquivos.append(rel)
        titulos = ", ".join('"%s"' % t for t in faixas)
        entradas.append((mid, "music", arquivos,
                         "Kevin MacLeod (incompetech.com): %s. Convertido para OGG e nivelado" % titulos.replace('"', "'"),
                         "CC-BY-4.0"))


PREFIXO_SFX = "sfx."   # --id=sfx.bicho refaz só esses efeitos


def chocalho(x, batidas, semente):
    """Batidas curtas tiradas do ataque de `x`, em tons e tempos irregulares, e uma última mais cheia (o copo na mesa)."""
    r = np.random.default_rng(226 + semente)
    som = np.zeros((int(1.1 * SR), 1), "float32")
    toque = x[: int(0.05 * SR)]
    t = 0.0
    for i in range(batidas + 1):
        fim = i == batidas
        tom = 0.75 if fim else r.uniform(1.25, 1.9)
        base = x[: int(0.12 * SR)] if fim else toque
        ix = np.arange(0, len(base) - 1, tom)
        p = np.interp(ix, np.arange(len(base)), base[:, 0]) * np.linspace(1, 0, len(ix)) ** 1.5 * (1.0 if fim else r.uniform(0.3, 0.65))
        a = int((t + (0.1 if fim else 0)) * SR)
        p = p[: len(som) - a]
        som[a: a + len(p), 0] += p
        t += r.uniform(0.035, 0.085)
    return aparar(som)


def fazer_efeitos(entradas):
    for sid, itens in EFEITOS.items():
        if not sid.startswith(PREFIXO_SFX):
            continue
        arquivos, autores = [], []
        n = 0
        for rel, op in itens:
            x = ler(fonte(rel), mono=True)
            if "inicio" in op or "max" in op:
                x = trecho(x, op.get("max", 99), op.get("inicio", 0.0))
            pedacos = [x]
            if op.get("partes"):   # vários passos num arquivo: corta nos ataques
                env = np.abs(x[:, 0])
                jan = int(0.02 * SR)
                e = np.array([env[i: i + jan].max() for i in range(0, len(env) - jan, jan)])
                ataques = [i for i in range(1, len(e)) if e[i] > 0.35 * e.max() and e[i - 1] < 0.35 * e.max()]
                cortes = [max(0, a * jan - jan) for a in ataques][: op["partes"]] + [len(x)]
                pedacos = [x[cortes[i]: min(cortes[i + 1], cortes[i] + int(0.35 * SR))] for i in range(len(cortes) - 1)]
            for p in pedacos:
                p = aparar(p)
                if op.get("chocalho"):
                    p = chocalho(p, op["chocalho"], n)
                if op.get("grave"):
                    p = filtro(p, grave=op["grave"])
                if op.get("agudo"):
                    p = filtro(p, agudo=op["agudo"])
                if op.get("depois"):
                    p = np.concatenate([p, np.zeros((int(0.06 * SR), 1), "float32"), aparar(ler(fonte(op["depois"]), mono=True))])
                p = bordas(pico(p, op.get("pico", 0.7)), 0.003, op.get("sumir", 0.04))
                n += 1
                relsaida = "audio/livre/efeitos/%s_%d.ogg" % (sid.replace("sfx.", "").replace(".", "_"), n)
                gravar(os.path.join(RAIZ, "assets", relsaida), p, 0.5)
                arquivos.append(relsaida)
            pac = PACOTES[rel.split("/")[0]]
            credito = "%s (%s, %s)" % (pac[2], pac[4], pac[3])
            if credito not in autores:
                autores.append(credito)
        lic = "dominio-publico" if all("Domínio público" in a for a in autores) else "CC0"
        print(f"  {sid:22s} {len(arquivos)} variação(ões)")
        entradas.append((sid, "sound", arquivos, "; ".join(autores) + ". Recortado e nivelado", lic))


def credito(*pastas):
    return "; ".join("%s (%s, %s)" % (PACOTES[p][2], PACOTES[p][4], PACOTES[p][3]) for p in pastas)


def fazer_ambientes(entradas):
    vento = ler(fonte("commons_wind/Howling_wind.ogg"))
    grilos = ler(fonte("wolfgang_crickets/crickets.mp3"))
    fogo = ler(fonte("pagdev_fire/fire.wav"))
    murmurio = ler(fonte("commons_restaurant/Restaurant_ambience.mp3"))
    caverna = ler(fonte("jaggedstone_dungeon/dungeon_ambient_1.ogg"))
    # pássaros num jardim (gravação de campo); sem os graves, que trazem o ronco de fundo
    passaros = filtro(ler(fonte("commons_birds/Birds_singing_in_garden.mp3")), agudo=700)
    rangidos = [aparar(ler(fonte(K + "creak%d.ogg" % i))) for i in (1, 2, 3)] + [aparar(ler(fonte(T + "floor-creak-01.wav")))]
    louca = [aparar(ler(fonte(T + "wood-bowl-spoon-0%d.wav" % i))) for i in (1, 2, 3, 4)] + \
            [aparar(ler(fonte(K + "metalPot%d.ogg" % i))) for i in (2, 3)]

    def brisa(seg, inicio, corte, db):   # o vento gravado, só o corpo grave: uma brisa ao longe
        return nivelar(filtro(trecho(vento, seg + 6, inicio), grave=corte, agudo=90), db)

    feitos = {}
    # vila de dia: brisa leve e pássaros
    aves = trecho(passaros, 46, 1.5)
    x = brisa(40, 4, 900, -37)[: len(aves)] + nivelar(aves, -30)
    feitos["amb.vila.dia"] = (laco(x, 4), credito("commons_wind", "commons_birds"))
    # vila à noite: grilos e uma brisa mais fria
    x = brisa(52, 40, 700, -35)
    g = nivelar(repetir(grilos, 60), -31)[: len(x)]
    feitos["amb.vila.noite"] = (laco(x + g, 5), credito("commons_wind", "wolfgang_crickets"))
    # estrada de dia: mais vento, menos pássaros
    x = brisa(40, 56, 1400, -30)[: len(aves)] + nivelar(trecho(passaros, 46, 3.0), -37)
    feitos["amb.estrada.dia"] = (laco(x, 4), credito("commons_wind", "commons_birds"))
    # estrada à noite: vento e grilos ao longe
    x = brisa(58, 62, 1200, -29)
    g = nivelar(filtro(repetir(grilos, 66), agudo=2500), -37)[: len(x)]
    feitos["amb.estrada.noite"] = (laco(x + g, 5), credito("commons_wind", "wolfgang_crickets"))
    # dentro de casa: o vento abafado pelas paredes e a madeira que range de vez em quando
    x = espalhar(brisa(58, 20, 320, -33), rangidos, 5, (0.05, 0.14))
    feitos["amb.interior"] = (laco(x, 5), credito("commons_wind", "kenney_rpg", "tinysized"))
    # taverna: burburinho abafado, lareira e louça
    seg = 68
    b = nivelar(filtro(trecho(murmurio, seg + 6, 2), grave=3200, agudo=120), -27)
    f = nivelar(repetir(fogo, seg + 8), -31)[: len(b)]
    feitos["amb.taverna"] = (laco(espalhar(b + f, louca, 9, (0.05, 0.16)), 5),
                             credito("commons_restaurant", "pagdev_fire", "tinysized", "kenney_rpg"))
    # estrutura enterrada: o laço de masmorra como veio (vento baixo e gotas)
    feitos["amb.ruina"] = (laco(nivelar(caverna, -28), 4), credito("jaggedstone_dungeon"))

    # F5-08: Fornal. Ronco de máquina (o vento só no grave), vapor (ruído agudo que sobe e desce),
    # gente ao longe e marteladas de ferro espalhadas; a fábrica é o mesmo mais perto e com fogo.
    martelo = [aparar(ler(fonte(T + "metal-hammer-hit-0%d.wav" % i))) for i in (1, 2)]
    ferro = martelo + [aparar(ler(fonte(K + "metalPot%d.ogg" % i))) for i in (1, 2, 3)] + \
            [aparar(ler(fonte(K + "metalLatch.ogg")))]

    def vapor(seg, db):
        n = int(seg * SR)
        ruido = RNG.standard_normal((n, 2)).astype("float32")
        env = np.zeros(n, dtype="float32")
        for _ in range(int(seg / 7)):   # um jato a cada ~7 s: sobe rápido, some devagar
            a = int(RNG.integers(0, n)); d = int(RNG.uniform(1.5, 4.0) * SR)
            curva = np.concatenate([np.linspace(0, 1, d // 5), np.linspace(1, 0, d - d // 5)])
            env[a: a + d] += curva[: n - a] * RNG.uniform(0.4, 1.0)
        return nivelar(filtro(ruido * env[:, None], agudo=2500, grave=9000), db)

    seg = 64
    ronco = nivelar(filtro(trecho(vento, seg + 6, 10), grave=160, agudo=30), -30)
    gente = nivelar(filtro(repetir(murmurio, seg + 6), grave=1400, agudo=200), -36)[: len(ronco)]
    x = espalhar(ronco + gente + vapor(len(ronco) / SR, -40), ferro, 14, (0.04, 0.12))
    feitos["amb.fornal_rua"] = (laco(x, 5), credito("commons_wind", "commons_restaurant", "tinysized", "kenney_rpg"))
    ronco = nivelar(filtro(trecho(vento, seg + 6, 30), grave=220, agudo=30), -25)
    f = nivelar(repetir(fogo, seg + 8), -31)[: len(ronco)]
    x = espalhar(ronco + f + vapor(len(ronco) / SR, -34), martelo, 30, (0.10, 0.30))
    feitos["amb.fabrica"] = (laco(x, 5), credito("commons_wind", "pagdev_fire", "tinysized"))

    gravar_ambientes(feitos, entradas)
    fazer_chuva(entradas)
    fazer_lugares(entradas)


def fazer_lugares(entradas):
    """D-223: laços presos a um objeto do mapa (oficios.yaml, `lugares`); o jogo dá o volume pela distância."""
    fogo = laco(nivelar(repetir(ler(fonte("pagdev_fire/fire.wav")), 24), -26), 2)
    # o eixo do moinho: madeira que range devagar e grave, a cada passagem de pá
    rangidos = [aparar(ler(fonte(K + "creak%d.ogg" % i))) for i in (1, 2, 3)]
    n = 24 * SR
    x = np.zeros((n, 2), dtype="float32")
    for k in range(10):
        r = rangidos[RNG.integers(3)]
        passo = RNG.uniform(0.50, 0.66)                       # mais lento = mais grave
        i = np.arange(0, len(r) - 1, passo)
        r = np.stack([np.interp(i, np.arange(len(r)), r[:, c]) for c in range(r.shape[1])], axis=1).astype("float32")
        if r.shape[1] == 1:
            r = np.repeat(r, 2, axis=1)
        r = pico(bordas(filtro(r, grave=1800), 0.05, 0.2), RNG.uniform(0.18, 0.45))
        a = int((k * 2.4 + RNG.uniform(0, 0.5)) * SR)
        x[a: a + len(r)] += r[: n - a]
    gravar_ambientes({"amb.lugar.fogo": (fogo, credito("pagdev_fire")), "amb.lugar.moinho": (x, credito("kenney_rpg"))}, entradas)


def fazer_chuva(entradas):
    """D-221: a chuva, por cima do ambiente do lugar; `dentro` é a mesma, abafada pelo telhado."""
    fora = [ler(fonte("ylmir_rain/%d.ogg" % i)) for i in (3, 4)]
    n = min(map(len, fora))
    x = nivelar(fora[0][:n], -27) * 0.75 + nivelar(fora[1][:n], -27) * 0.75
    gravar_ambientes({"amb.chuva": (laco(x, 3), credito("ylmir_rain")),
                      "amb.chuva.dentro": (laco(nivelar(filtro(x, grave=650), -33), 3), credito("ylmir_rain"))}, entradas)


def gravar_ambientes(feitos, entradas):
    for aid, (x, cred) in feitos.items():
        rel = "audio/livre/ambiente/" + aid.replace("amb.", "").replace(".", "_") + ".ogg"
        kb = gravar(os.path.join(RAIZ, "assets", rel), np.clip(x, -0.9, 0.9), 0.7) // 1024
        print(f"  {aid:20s} {len(x) / SR:5.1f} s  rms {rms_db(x):6.1f} dB  {kb:5d} KB")
        lic = "dominio-publico" if "CC0" not in cred else "CC0"
        entradas.append((aid, "music", [rel], cred + ". Montado em laço", lic))


def escrever_manifesto(entradas, manter):
    """Reescreve as famílias feitas nesta rodada e mantém as outras como estavam no arquivo."""
    linhas = ["# GERADO por `python tools/scripts/audio_livre.py` — não edite à mão (D-139).",
              "# Áudio gravado, de licença livre: música de Kevin MacLeod (CC BY 4.0, pede o crédito),",
              "# efeitos e ambientes CC0 ou em domínio público. Tem prioridade sobre audio.yaml (a síntese",
              "# do M8). Em música, `files` é uma lista de faixas: o jogo sorteia, respira e toca outra.", ""]
    for eid, tipo, arquivos, origem, lic in manter + entradas:
        linhas.append("- id: " + eid)
        linhas.append("  type: " + tipo)
        if len(arquivos) == 1:
            linhas.append("  file: " + arquivos[0])
        else:
            linhas.append("  files: [" + ", ".join(arquivos) + "]")
        linhas.append('  source: "%s"' % origem.replace('"', "'"))
        linhas.append("  license: " + lic)
        linhas.append("")
    with open(MANIFESTO, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(linhas))


def ler_manifesto():
    if not os.path.exists(MANIFESTO):
        return []
    import re
    entradas, atual = [], None
    for linha in open(MANIFESTO, encoding="utf-8"):
        linha = linha.rstrip("\n")
        if linha.startswith("- id: "):
            atual = [linha[6:], "", [], "", ""]
            entradas.append(atual)
        elif atual is None:
            continue
        elif linha.startswith("  type: "):
            atual[1] = linha[8:]
        elif linha.startswith("  file: "):
            atual[2] = [linha[8:]]
        elif linha.startswith("  files: "):
            atual[2] = [s.strip() for s in linha[linha.index("[") + 1: linha.rindex("]")].split(",")]
        elif linha.startswith("  source: "):
            atual[3] = re.sub(r'^"|"$', "", linha[10:])
        elif linha.startswith("  license: "):
            atual[4] = linha[11:]
    return [tuple(e) for e in entradas]


def main():
    so = next((a[5:] for a in sys.argv[1:] if a.startswith("--so=")), None)
    global PREFIXO_SFX
    PREFIXO_SFX = next((a[5:] for a in sys.argv[1:] if a.startswith("--id=")), "sfx.")
    if PREFIXO_SFX != "sfx.":
        so = {"amb.chuva": "chuva", "amb.lugar": "lugares"}.get(PREFIXO_SFX, "efeitos")
    if "--baixar" in sys.argv:
        baixar_tudo()
    familias = {"musica": ("musica.", fazer_musicas), "efeitos": (PREFIXO_SFX, fazer_efeitos), "ambiente": ("amb.", fazer_ambientes),
                "chuva": ("amb.chuva", fazer_chuva), "lugares": ("amb.lugar", fazer_lugares)}
    entradas = []
    prefixos = []
    for nome, (prefixo, fazer) in familias.items():
        if so and so != nome or not so and nome in ("chuva", "lugares"):   # já saem com os ambientes
            continue
        print(nome + ":")
        fazer(entradas)
        prefixos.append(prefixo)
    manter = [e for e in ler_manifesto() if not e[0].startswith(tuple(prefixos))]
    escrever_manifesto(entradas, manter)
    total = sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(SAIDA) for f in fs)
    print("Manifesto: %s (%d entradas); assets/audio/livre: %.1f MB" % (MANIFESTO, len(manter) + len(entradas), total / 1e6))


if __name__ == "__main__":
    main()
