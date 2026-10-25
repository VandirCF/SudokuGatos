# -*- coding: utf-8 -*-
"""
Gera as 24 figurinhas da Coleção 1 (12 meses x normal e brilhante) como VectorDrawables do Android.

Arte original e vetorial, no mesmo estilo do gato do jogo (CatIllustration): cabeça grande, olhos
expressivos, paleta quente. Cada mês tem uma cena própria; a versão brilhante repete a cena e acrescenta
borda dourada, reflexo holográfico, faíscas e o detalhe especial descrito em FIGURINHAS_BRIEFING.md.

Uso:  python tools/gerar_figurinhas.py
Saída: app/src/main/res/drawable/sticker_c1_AAAA_MM_{normal,brilhante}.xml
"""
import math
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res", "drawable")


# ---------------------------------------------------------------- primitivas
def f(v):
    s = ("%.1f" % v).rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def ellipse(cx, cy, rx, ry):
    return f"M{f(cx - rx)},{f(cy)}a{f(rx)},{f(ry)} 0,1 0,{f(2 * rx)},0a{f(rx)},{f(ry)} 0,1 0,{f(-2 * rx)},0z"


def rrect(x, y, w, h, r):
    r = min(r, w / 2, h / 2)
    return (f"M{f(x + r)},{f(y)}h{f(w - 2 * r)}a{f(r)},{f(r)} 0,0 1 {f(r)},{f(r)}v{f(h - 2 * r)}"
            f"a{f(r)},{f(r)} 0,0 1 {f(-r)},{f(r)}h{f(-(w - 2 * r))}a{f(r)},{f(r)} 0,0 1 {f(-r)},{f(-r)}"
            f"v{f(-(h - 2 * r))}a{f(r)},{f(r)} 0,0 1 {f(r)},{f(-r)}z")


def poly(*pts):
    pts = [pts[i:i + 2] for i in range(0, len(pts), 2)]
    return "M" + "L".join(f"{f(x)},{f(y)}" for x, y in pts) + "z"


def heart(cx, cy, s):
    return (f"M{f(cx)},{f(cy + s * 0.9)}C{f(cx - s * 1.6)},{f(cy - s * 0.1)} {f(cx - s * 0.9)},{f(cy - s * 1.2)} {f(cx)},{f(cy - s * 0.4)}"
            f"C{f(cx + s * 0.9)},{f(cy - s * 1.2)} {f(cx + s * 1.6)},{f(cy - s * 0.1)} {f(cx)},{f(cy + s * 0.9)}z")


def star(cx, cy, r, inner=0.28):
    return (f"M{f(cx)},{f(cy - r)}L{f(cx + r * inner)},{f(cy - r * inner)}L{f(cx + r)},{f(cy)}"
            f"L{f(cx + r * inner)},{f(cy + r * inner)}L{f(cx)},{f(cy + r)}L{f(cx - r * inner)},{f(cy + r * inner)}"
            f"L{f(cx - r)},{f(cy)}L{f(cx - r * inner)},{f(cy - r * inner)}z")


def norm(color):
    """Neste arquivo as cores com transparência são escritas como #RRGGBBAA; o Android usa #AARRGGBB."""
    if len(color) == 9:
        return "#" + color[7:9] + color[1:7]
    return color


def fill(color, d):
    return f'    <path android:fillColor="{norm(color)}" android:pathData="{d}" />'


def stroke(color, d, w, cap="round", fill_color="#00000000"):
    return (f'    <path android:fillColor="{norm(fill_color)}" android:strokeColor="{norm(color)}" android:strokeWidth="{f(w)}" '
            f'android:strokeLineCap="{cap}" android:strokeLineJoin="round" android:pathData="{d}" />')


def grad(d, kind, colors, **attrs):
    """Preenchimento com gradiente; kind = linear ou radial. Nos gradientes as cores com transparência já são #AARRGGBB."""
    a = " ".join(f'android:{k}="{v}"' for k, v in attrs.items())
    items = "\n".join(f'                <item android:offset="{o}" android:color="{c}" />' for o, c in colors)
    return (f'    <path android:pathData="{d}">\n        <aapt:attr name="android:fillColor">\n'
            f'            <gradient android:type="{kind}" {a}>\n{items}\n            </gradient>\n        </aapt:attr>\n    </path>')


def vgrad(d, top, bottom, y0, y1):
    return grad(d, "linear", [(0, top), (1, bottom)], startX=256, startY=y0, endX=256, endY=y1)


def rotated(deg, px, py, *children):
    inner = "\n".join(children)
    return f'    <group android:rotation="{f(deg)}" android:pivotX="{f(px)}" android:pivotY="{f(py)}">\n{inner}\n    </group>'


# ---------------------------------------------------------------- o gato
FUR = {
    "orange": dict(fur="#E8832A", shade="#B8560B", inner="#F8C9A0", eye="#9BD14B", stripe="#C25E0E"),
    "gray": dict(fur="#9AA5B1", shade="#6B7885", inner="#E4B8C4", eye="#F2C14E", stripe="#76838F"),
    "white": dict(fur="#FBF7F4", shade="#CFC3BD", inner="#F4C2D0", eye="#5BB5F0", stripe="#E6DCD6"),
    "black": dict(fur="#2B2B2D", shade="#0E0E10", inner="#5A4646", eye="#FFB300", stripe="#1A1A1C"),
    "cream": dict(fur="#F1D5A0", shade="#C9A56A", inner="#F6C4B4", eye="#7FC8A0", stripe="#D9B67A"),
}


def cat_head(cx, cy, r, kind="orange", look="wide", stripes=True, blush=True, eye_override=None):
    """Cabeça do gato: orelhas, rosto, olhos, focinho e bigodes. r = raio horizontal da cabeça."""
    c = FUR[kind]
    eye = eye_override or c["eye"]
    out = []
    ry = r * 0.86
    # contorno por baixo das formas (mesma ideia do CatIllustration)
    for s in (-1, 1):
        out.append(fill(c["shade"], poly(cx + s * r * 0.97, cy - r * 0.1, cx + s * r * 0.80, cy - r * 1.18, cx + s * r * 0.15, cy - r * 0.70)))
    out.append(fill(c["shade"], ellipse(cx, cy, r + 3, ry + 3)))
    for s in (-1, 1):
        out.append(fill(c["fur"], poly(cx + s * r * 0.93, cy - r * 0.14, cx + s * r * 0.78, cy - r * 1.12, cx + s * r * 0.2, cy - r * 0.70)))
        out.append(fill(c["inner"], poly(cx + s * r * 0.80, cy - r * 0.28, cx + s * r * 0.72, cy - r * 0.90, cx + s * r * 0.36, cy - r * 0.62)))
    out.append(fill(c["fur"], ellipse(cx, cy, r, ry)))
    if stripes:
        for dx in (-0.16, 0, 0.16):
            out.append(stroke(c["stripe"], f"M{f(cx + dx * r)},{f(cy - ry * 0.98)}l0,{f(r * 0.24)}", r * 0.055))
        for s in (-1, 1):
            out.append(stroke(c["stripe"], f"M{f(cx + s * r * 0.98)},{f(cy + ry * 0.02)}l{f(-s * r * 0.20)},{f(r * 0.03)}", r * 0.05))
            out.append(stroke(c["stripe"], f"M{f(cx + s * r * 0.93)},{f(cy + ry * 0.26)}l{f(-s * r * 0.18)},{f(r * 0.0)}", r * 0.05))
    # olhos
    ex, ey = r * 0.38, cy - ry * 0.06
    for s in (-1, 1):
        x = cx + s * ex
        if look in ("happy", "sleepy"):
            if look == "happy":
                out.append(stroke("#3B2A20", f"M{f(x - r * 0.15)},{f(ey + r * 0.04)}q{f(r * 0.15)},{f(-r * 0.24)} {f(r * 0.30)},0", r * 0.06))
            else:
                out.append(stroke("#3B2A20", f"M{f(x - r * 0.15)},{f(ey)}l{f(r * 0.30)},0", r * 0.06))
            continue
        out.append(fill(eye, ellipse(x, ey, r * 0.16, r * 0.19)))
        out.append(fill("#2A1C14", ellipse(x, ey, r * 0.06, r * 0.16)))
        out.append(fill("#FFFFFF", ellipse(x - r * 0.05, ey - r * 0.08, r * 0.035, r * 0.035)))
        if look == "smug":  # pálpebra pela metade, olhar travesso
            out.append(fill(c["fur"], f"M{f(x - r * 0.18)},{f(ey - r * 0.21)}h{f(r * 0.36)}v{f(r * 0.21)}h{f(-r * 0.36)}z"))
            out.append(stroke(c["shade"], f"M{f(x - r * 0.18)},{f(ey)}l{f(r * 0.36)},0", r * 0.04))
        if look == "peek":
            out.append(stroke(c["shade"], f"M{f(x - r * 0.18)},{f(ey - r * 0.22)}q{f(r * 0.18)},{f(-r * 0.10)} {f(r * 0.36)},0", r * 0.035))
    if blush:
        for s in (-1, 1):
            out.append(fill("#F48FB188" if kind != "black" else "#7A3A4A88", ellipse(cx + s * r * 0.62, cy + ry * 0.30, r * 0.13, r * 0.07)))
    # nariz, boca e bigodes
    out.append(fill("#E58FA0", poly(cx - r * 0.07, cy + ry * 0.20, cx + r * 0.07, cy + ry * 0.20, cx, cy + ry * 0.30)))
    out.append(stroke("#3B2A20", f"M{f(cx)},{f(cy + ry * 0.30)}v{f(r * 0.06)}m{f(-r * 0.12)},{f(r * 0.02)}q{f(r * 0.06)},{f(r * 0.09)} {f(r * 0.12)},{f(-r * 0.02)}q{f(r * 0.06)},{f(r * 0.09)} {f(r * 0.12)},{f(r * 0.02)}", r * 0.035))
    for s in (-1, 1):
        for dy in (-0.05, 0.08):
            out.append(stroke("#FFFFFF" if kind != "white" else "#CFC3BD", f"M{f(cx + s * r * 0.40)},{f(cy + ry * (0.32 + dy))}l{f(s * r * 0.50)},{f(r * dy * 2.4 - r * 0.02)}", r * 0.025))
    return out


def cat_body(cx, y, w, h, kind="orange"):
    c = FUR[kind]
    return [fill(c["shade"], ellipse(cx, y + h / 2, w / 2 + 3, h / 2 + 3)), fill(c["fur"], ellipse(cx, y + h / 2, w / 2, h / 2))]


def paw(cx, cy, r, kind="orange"):
    c = FUR[kind]
    return [fill(c["shade"], ellipse(cx, cy, r + 2, r * 0.8 + 2)), fill(c["fur"], ellipse(cx, cy, r, r * 0.8)),
            stroke(c["shade"], f"M{f(cx - r * 0.3)},{f(cy - r * 0.05)}l0,{f(r * 0.45)}M{f(cx + r * 0.3)},{f(cy - r * 0.05)}l0,{f(r * 0.45)}", r * 0.07)]


def confetti(seed, n, colors, x0=40, x1=472, y0=40, y1=300):
    out = []
    v = seed
    for i in range(n):
        v = (v * 1103515245 + 12345) & 0x7FFFFFFF
        x = x0 + (v % 1000) / 1000 * (x1 - x0)
        v = (v * 1103515245 + 12345) & 0x7FFFFFFF
        y = y0 + (v % 1000) / 1000 * (y1 - y0)
        col = colors[i % len(colors)]
        if i % 3 == 0:
            out.append(fill(col, ellipse(x, y, 5, 5)))
        elif i % 3 == 1:
            out.append(rotated((i * 37) % 90, x, y, fill(col, rrect(x - 7, y - 3, 14, 6, 2))))
        else:
            out.append(fill(col, star(x, y, 7, 0.4)))
    return out


# ---------------------------------------------------------------- as 12 cenas
def sc_nov():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#EBD3AB", "#D2A872", 8, 504),
          fill("#C99A62", rrect(8, 400, 496, 104, 40)[:0] or "M8,400h496v64a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z"),
          fill("#00000022", ellipse(256, 438, 190, 20))]
    cat = cat_head(256, 232, 96, "orange", "peek")
    box = [fill("#B07C46", poly(112, 286, 62, 232, 160, 218, 176, 286)),
           fill("#B07C46", poly(400, 286, 450, 232, 352, 218, 336, 286)),
           fill("#D1A064", rrect(112, 276, 288, 160, 8)),
           fill("#C18E55", rrect(112, 276, 288, 28, 8)),
           fill("#EAD39B", rrect(236, 276, 40, 160, 0)),
           fill("#00000018", rrect(112, 410, 288, 26, 8)),
           stroke("#9C6A38", "M112,330h124M276,330h124M112,380h124M276,380h124", 3)]
    paws = paw(190, 282, 30) + paw(322, 282, 30)
    return bg + cat + box + paws


def sc_nov_shiny():
    return [fill("#FFC107", rrect(236, 276, 40, 160, 0)),
            fill("#FFD54F", poly(256, 300, 216, 262, 224, 326)), fill("#FFD54F", poly(256, 300, 296, 262, 288, 326)),
            fill("#FFB300", ellipse(256, 300, 16, 16))] + confetti(3, 26, ["#FFD54F", "#FFFFFF", "#F48FB1", "#81D4FA"], 40, 472, 40, 250)


def sc_dez():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#9CD8BC", "#5FAE88", 8, 504)]
    tree = [fill("#2E7D5B", poly(110, 220, 40, 330, 180, 330)), fill("#2A7552", poly(110, 160, 55, 255, 165, 255)),
            fill("#256B4B", poly(110, 105, 70, 190, 150, 190)), fill("#6D4C41", rrect(100, 330, 20, 40, 0)),
            fill("#FFD54F", star(110, 98, 16, 0.4)),
            fill("#E53935", ellipse(85, 300, 8, 8)), fill("#FFD54F", ellipse(140, 280, 8, 8)), fill("#42A5F5", ellipse(110, 235, 7, 7)),
            fill("#E53935", ellipse(125, 190, 7, 7))]
    snow = [fill("#FFFFFFCC", ellipse(x, y, r, r)) for x, y, r in
            [(60, 60, 6), (180, 40, 5), (300, 70, 7), (420, 50, 5), (470, 140, 6), (390, 130, 4), (240, 120, 4), (35, 160, 4)]]
    snowfloor = [fill("#F3F8FB", "M8,420q120,-34 248,-10t248,10v54a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z")]
    cat = cat_head(290, 258, 88, "orange", "wide")
    hat = [fill("#C62828", "M205,198q54,-110 168,-98q-40,30 -34,100z"), fill("#FFFFFF", rrect(204, 188, 176, 34, 17)),
           fill("#FFFFFF", ellipse(374, 106, 20, 20))]
    box = [fill("#D32F2F", rrect(168, 330, 244, 130, 8)), fill("#B71C1C", rrect(168, 330, 244, 26, 8)),
           fill("#FFD54F", rrect(274, 330, 32, 130, 0)), fill("#FFD54F", rrect(168, 382, 244, 26, 0)),
           fill("#C62828", poly(150, 330, 430, 330, 410, 300, 170, 300))]
    return bg + tree + snow + snowfloor + cat + hat + box + paw(228, 336, 28) + paw(352, 336, 28)


def sc_dez_shiny():
    lights = [fill("#FFF59D", ellipse(x, y, 10, 10)) for x, y in [(85, 300), (140, 280), (110, 235), (125, 190), (90, 215), (130, 320)]]
    glow = [grad(ellipse(110, 240, 90, 120), "radial", [(0, "#66FFF59D"), (1, "#00FFF59D")], centerX=110, centerY=240, gradientRadius=110)]
    return glow + lights + [fill("#FFFFFFEE", star(x, y, 9, 0.35)) for x, y in [(40, 60), (200, 90), (330, 40), (440, 110), (460, 210), (70, 130)]]


def sc_jan():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#7CCBF0", "#BFE8FA", 8, 300),
          fill("#4FC3F7", "M8,300h496v70h-496z"), fill("#FFFFFF99", "M30,318q22,-14 44,0t44,0t44,0t44,0t44,0t44,0t44,0t44,0t44,0"),
          fill("#F4D79A", "M8,370h496v94a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z"),
          fill("#FFD54F", ellipse(420, 90, 44, 44))]
    rays = [stroke("#FFD54F", f"M{f(420 + math.cos(a) * 58)},{f(90 + math.sin(a) * 58)}l{f(math.cos(a) * 20)},{f(math.sin(a) * 20)}", 6)
            for a in [i * math.pi / 4 for i in range(8)]]
    towel = [fill("#EF5350", poly(100, 395, 420, 395, 450, 470, 70, 470))] + \
            [fill("#FFFFFF", poly(100 + i * 54, 395, 128 + i * 54, 395, 120 + i * 62, 470) + "") for i in range(0)]
    for i in range(6):
        x0 = 100 + i * 53 + (0 if i % 2 == 0 else 0)
        if i % 2 == 1:
            towel.append(fill("#FFFFFF", poly(x0, 395, x0 + 53, 395, x0 + 53 + (i - 3) * 5 + 8, 470, x0 + (i - 3) * 5 - 2, 470)))
    cat = cat_head(236, 322, 86, "orange", "smug")
    glasses = [fill("#1A1A1A", rrect(160, 303, 66, 40, 16)), fill("#1A1A1A", rrect(248, 303, 66, 40, 16)),
               stroke("#1A1A1A", "M226,318h22", 6), fill("#FFFFFF66", poly(172, 310, 190, 310, 180, 330, 168, 330))]
    ball = [fill("#FF7043", ellipse(392, 408, 38, 38)), fill("#FFFFFF", "M392,370a38,38 0,0 1 33,19l-33,19z"),
            fill("#FFEE58", "M392,446a38,38 0,0 1 -33,-19l33,-19z"), fill("#00000015", ellipse(392, 448, 38, 8))]
    return bg + rays + towel + cat + glasses + paw(190, 410, 30) + paw(290, 410, 30) + ball


def sc_jan_shiny():
    return [grad(ellipse(420, 90, 90, 90), "radial", [(0, "#99FFD54F"), (1, "#00FFD54F")], centerX=420, centerY=90, gradientRadius=90)] + \
           [fill("#FFFFFFDD", star(x, y, 9, 0.35)) for x, y in [(60, 330), (150, 345), (330, 335), (470, 340), (40, 80), (300, 60)]] + \
           [stroke("#FFE082", "M30,334q20,-8 40,0M120,350q20,-8 40,0M410,340q20,-8 40,0", 4)]


def sc_fev():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#D2B0E0", "#9D6FB8", 8, 504)]
    streamers = [stroke("#FFD54F", "M60,8q30,70 -10,110t30,100", 9), stroke("#F06292", "M450,8q-40,60 10,110t-40,90", 9),
                 stroke("#4DD0E1", "M180,8q-30,50 20,70t-20,70", 7), stroke("#81C784", "M340,8q30,50 -20,70t20,70", 7)]
    conf = confetti(11, 34, ["#FFD54F", "#F06292", "#4DD0E1", "#81C784", "#FFFFFF"], 30, 482, 90, 400)
    cat = cat_head(256, 280, 98, "gray", "wide")
    mask = [fill("#FFC107", "M166,262q90,-46 180,0q18,34 -26,52q-26,-26 -48,-8q-22,-18 -48,8q-44,-18 -58,-52z"),
            fill("#6A1B9A", "M178,266q78,-36 156,0q10,22 -16,32q-22,-20 -42,-6q-22,-14 -42,6q-26,-10 -56,-32z"),
            fill("#1A1A1A", ellipse(210, 280, 18, 14)), fill("#1A1A1A", ellipse(302, 280, 18, 14)),
            fill("#FFF59D", ellipse(210, 280, 8, 8)), fill("#FFF59D", ellipse(302, 280, 8, 8)),
            fill("#F06292", ellipse(364, 232, 12, 40)), fill("#4DD0E1", rotated_ellipse(380, 244, 10, 36, 25)),
            fill("#FFEE58", rotated_ellipse(396, 262, 9, 30, 50))]
    body = cat_body(256, 360, 230, 150, "gray")
    streamer = [stroke("#FFD54F", "M300,430q40,30 80,-10t60,30", 9), stroke("#F06292", "M300,448q40,30 80,-10t60,30", 6)]
    return bg + streamers + conf + body + cat + mask + paw(200, 420, 30, "gray") + paw(312, 420, 30, "gray") + streamer


def rotated_ellipse(cx, cy, rx, ry, deg):
    return ellipse(cx, cy, rx, ry)  # a rotação é aplicada nos grupos (aproximação simples)


def sc_fev_shiny():
    return [grad("M166,262q90,-46 180,0q18,34 -26,52q-26,-26 -48,-8q-22,-18 -48,8q-44,-18 -58,-52z", "linear",
                 [(0, "#FFE082"), (0.5, "#FFC107"), (1, "#FF8F00")], startX=166, startY=240, endX=346, endY=310)] + \
           confetti(29, 24, ["#FFFFFF", "#FFE082", "#80DEEA", "#F8BBD0"], 30, 482, 60, 200) + \
           [fill("#FFFFFFEE", star(x, y, 10, 0.35)) for x, y in [(80, 250), (440, 300), (120, 120), (400, 90)]]


def sc_mar():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#F9CCDC", "#EFA0BE", 8, 504),
          fill("#A5D6A7", "M8,400q120,-60 248,-20t248,-10v110a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z"),
          fill("#81C784", "M8,440q140,-40 260,-4t236,-16v50a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z")]
    flowers = []
    for x, y, col in [(70, 410, "#FFFFFF"), (440, 420, "#FFF59D"), (380, 450, "#FFFFFF"), (130, 450, "#FFF59D")]:
        for a in range(5):
            ang = a * 2 * math.pi / 5
            flowers.append(fill(col, ellipse(x + math.cos(ang) * 9, y + math.sin(ang) * 9, 6, 6)))
        flowers.append(fill("#FFB300", ellipse(x, y, 5, 5)))
    ears = [fill("#FBF7F4", ellipse(200, 100, 28, 90)), fill("#F4A9C0", ellipse(200, 104, 14, 70)),
            fill("#FBF7F4", ellipse(312, 100, 28, 90)), fill("#F4A9C0", ellipse(312, 104, 14, 70))]
    cat = cat_head(256, 255, 92, "cream", "happy", stripes=False)
    egg = [fill("#00000020", ellipse(256, 468, 80, 12)), fill("#FFE082", ellipse(256, 396, 70, 86)),
           stroke("#EC7063", "M196,372q15,-10 30,0t30,0t30,0t30,0", 11), stroke("#5DADE2", "M190,404q16,-10 32,0t32,0t32,0t32,0", 11),
           stroke("#EC7063", "M200,436q14,-9 28,0t28,0t28,0t28,0", 9),
           fill("#FFFFFF88", ellipse(228, 350, 12, 20))]
    return bg + flowers + ears + cat + egg + paw(178, 395, 36, "cream") + paw(334, 395, 36, "cream")


def sc_mar_shiny():
    return [grad(ellipse(256, 396, 70, 86), "linear", [(0, "#FFE082"), (0.5, "#FFC107"), (1, "#FF8F00")], startX=190, startY=320, endX=330, endY=470),
            stroke("#FFFFFF", "M196,372q15,-10 30,0t30,0t30,0t30,0M190,404q16,-10 32,0t32,0t32,0t32,0M200,436q14,-9 28,0t28,0t28,0t28,0", 7),
            fill("#FFFFFFEE", ellipse(236, 360, 9, 14))] + [fill("#FFFFFFEE", star(x, y, 10, 0.35)) for x, y in [(150, 330), (370, 350), (120, 200), (410, 170)]]


def sc_abr():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#A5D4F2", "#6FAED9", 8, 504),
          fill("#8D6E63", "M8,372h372v20h-372z"), fill("#6D4C41", "M8,392h372v70h-372z"),
          fill("#00000020", "M8,462h372v10h-372z")]
    cat = cat_head(180, 246, 90, "gray", "smug")
    body = cat_body(180, 318, 210, 80, "gray")
    arm = [fill("#6B7885", rrect(190, 330, 150, 36, 18)), fill("#9AA5B1", rrect(190, 326, 150, 36, 18))] + paw(346, 346, 26, "gray")
    glass = [rotated(18, 388, 330,
                     fill("#B3E5FC99", poly(360, 270, 416, 270, 408, 372, 368, 372)),
                     fill("#4FC3F7BB", poly(362, 296, 414, 296, 408, 372, 368, 372)),
                     stroke("#E1F5FE", "M360,270l8,102h40l8,-102", 4, fill_color="#00000000"))]
    drops = [fill("#4FC3F7", ellipse(x, y, 6, 9)) for x, y in [(430, 420), (452, 392), (410, 450), (470, 430)]]
    motion = [stroke("#FFFFFF99", "M348,300q30,-20 60,-12M350,330q30,-10 60,-2", 5)]
    return bg + body + cat + arm + glass + drops + motion


def sc_abr_shiny():
    return [fill("#FFFFFFEE", ellipse(x, y, r, r)) for x, y, r in [(436, 408, 5), (460, 372, 4), (414, 436, 4), (474, 448, 5), (452, 424, 3)]] + \
           [fill("#FFFFFFEE", star(x, y, 10, 0.35)) for x, y in [(430, 300), (330, 250), (90, 110), (300, 120)]] + \
           [stroke("#FFFFFF", "M388,286q10,30 6,60", 5)]


def sc_mai():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#F6C0B8", "#E8928A", 8, 504)]
    hearts = [fill("#E91E63AA", heart(x, y, s)) for x, y, s in [(84, 90, 16), (440, 110, 12), (400, 60, 9), (130, 150, 8)]]
    mother = cat_head(256, 232, 84, "orange", "happy")
    mbody = cat_body(256, 290, 220, 110, "orange")
    k1 = cat_head(138, 360, 42, "white", "sleepy", stripes=False)
    k2 = cat_head(256, 376, 40, "gray", "sleepy")
    k3 = cat_head(374, 360, 42, "black", "peek", stripes=False, eye_override="#FFB300")
    basket = [fill("#B8803C", "M62,382q194,-34 388,0l-34,90q-160,30 -320,0z"),
              stroke("#8F5F24", "M96,400l-6,66M146,408l-4,70M196,412l-2,70M256,414l0,70M316,412l2,70M366,408l4,70M416,400l6,66", 7),
              stroke("#D9A25B", "M70,420q186,-30 372,0M80,446q176,-26 352,0", 6),
              fill("#FFF3E0", "M70,376q186,-34 372,0l-6,22q-180,-30 -360,0z"),
              stroke("#F8BBD0", "M96,382q160,-26 320,0", 5)]
    return bg + hearts + mbody + mother + k1 + k2 + k3 + basket


def sc_mai_shiny():
    return [grad(heart(256, 96, 52), "linear", [(0, "#FFE082"), (1, "#FFB300")], startX=210, startY=50, endX=300, endY=150),
            fill("#FFFFFF88", heart(244, 84, 18))] + [fill("#FFFFFFEE", star(x, y, 9, 0.35)) for x, y in [(90, 220), (430, 240), (150, 100), (380, 130)]]


def sc_jun():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#F7C58E", "#E58A45", 8, 504),
          fill("#8D5A2B", "M8,430h496v34a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z")]
    colors = ["#E53935", "#FDD835", "#43A047", "#1E88E5", "#8E24AA", "#FB8C00"]
    flags = [stroke("#5D4037", "M20,58q236,60 472,0", 4)]
    for i in range(9):
        t = (i + 0.5) / 9
        x = 20 + 472 * t
        y = 58 + 60 * math.sin(math.pi * t) * 1.0
        flags.append(fill(colors[i % len(colors)], poly(x - 20, y, x + 20, y, x, y + 42)))
    fire = [rotated(20, 410, 440, fill("#4E342E", rrect(350, 428, 120, 20, 8))), rotated(-20, 410, 440, fill("#6D4C41", rrect(350, 428, 120, 20, 8))),
            fill("#FF7043", "M410,440q-46,-36 -14,-92q12,24 22,16q-8,-30 18,-54q4,34 34,52q16,40 -20,78z"),
            fill("#FFB300", "M410,440q-26,-20 -6,-56q10,16 18,8q-2,-18 12,-30q4,24 16,32q6,24 -12,46z"),
            fill("#FFF59D", "M410,440q-10,-10 0,-26q6,8 12,4q4,12 -2,22z")]
    cat = cat_head(210, 292, 88, "orange", "happy")
    body = cat_body(210, 360, 200, 110, "orange")
    hat = [fill("#C9A04A", ellipse(210, 214, 132, 28)), fill("#E6C27A", "M146,214q4,-66 64,-66t64,66z"), fill("#C62828", rrect(146, 196, 128, 18, 4)),
           stroke("#B8892F", "M130,214q80,18 160,0", 3)]
    sparks = [fill("#FFE082", ellipse(x, y, 4, 4)) for x, y in [(380, 330), (440, 320), (470, 360), (350, 360)]]
    return bg + flags + body + cat + hat + fire + sparks + paw(160, 440, 30) + paw(260, 440, 30)


def sc_jun_shiny():
    return [stroke("#FFD54F", "M20,58q236,60 472,0", 5)] + [fill("#FFD54F", poly(20 + 472 * (i + 0.5) / 9 - 6, 58 + 60 * math.sin(math.pi * (i + 0.5) / 9) + 4,
                                                                           20 + 472 * (i + 0.5) / 9 + 6, 58 + 60 * math.sin(math.pi * (i + 0.5) / 9) + 4,
                                                                           20 + 472 * (i + 0.5) / 9, 58 + 60 * math.sin(math.pi * (i + 0.5) / 9) + 20)) for i in range(9)] + \
           [fill("#FFFFFFEE", ellipse(x, y, r, r)) for x, y, r in [(372, 300, 5), (452, 290, 4), (480, 340, 5), (340, 330, 4), (430, 250, 4)]] + \
           [fill("#FFFFFFEE", star(x, y, 10, 0.35)) for x, y in [(90, 400), (60, 180), (470, 170)]]


def sc_jul():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#C9B6A6", "#A4887A", 8, 504),
          fill("#5C6B7A", rrect(300, 40, 170, 140, 8)), fill("#8AA2B8", rrect(310, 50, 70, 120, 4)), fill("#8AA2B8", rrect(390, 50, 70, 120, 4)),
          fill("#FFFFFFDD", ellipse(335, 84, 4, 4)), fill("#FFFFFFDD", ellipse(420, 120, 4, 4)), fill("#FFFFFFDD", ellipse(350, 140, 3, 3)),
          fill("#FFFFFFDD", ellipse(440, 70, 3, 3)), fill("#FFFFFFDD", ellipse(405, 160, 4, 4)),
          grad(ellipse(90, 90, 100, 100), "radial", [(0, "#66FFE0A0"), (1, "#00FFE0A0")], centerX=90, centerY=90, gradientRadius=100),
          fill("#6D4C41", "M8,420h496v44a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z")]
    cat = cat_head(210, 280, 88, "gray", "sleepy")
    blanket = [fill("#C62828", "M80,360q130,-40 260,0l30,120h-320z"), fill("#E57373", "M80,360q130,-40 260,0l6,24q-136,-40 -272,0z"),
               stroke("#FFFFFFAA", "M100,408l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16", 6),
               stroke("#FFFFFFAA", "M104,444l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16", 6)]
    cup = [fill("#F5F5F5", rrect(384, 366, 70, 70, 14)), stroke("#F5F5F5", "M452,386q30,6 0,40", 9), fill("#8D6E63", ellipse(419, 372, 30, 8)),
           fill("#00000015", ellipse(420, 440, 40, 8))]
    steam = [stroke("#FFFFFFCC", "M404,350q-14,-20 0,-36t0,-34M434,350q-14,-20 0,-36t0,-34", 6)]
    return bg + [fill("#00000000", "M0,0z")] + cat + blanket + cup + steam + paw(170, 372, 28, "gray") + paw(256, 372, 28, "gray")


def sc_jul_shiny():
    return [stroke("#FFD54F", "M100,408l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16", 4),
            stroke("#FFD54F", "M104,444l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16l26,16l26,-16", 4),
            stroke("#FFE082", "M404,350q-14,-20 0,-36t0,-34M434,350q-14,-20 0,-36t0,-34", 7)] + \
           [fill("#FFFFFFEE", star(x, y, 9, 0.35)) for x, y in [(420, 270), (400, 220), (70, 220), (480, 330)]]


def sc_ago():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#FBE79A", "#F2C94C", 8, 504)]
    balloons = []
    for x, col in [(90, "#E53935"), (170, "#1E88E5"), (440, "#EC407A")]:
        balloons += [stroke("#8D6E63", f"M{x},{110}q{-12 if x < 200 else 12},50 {2},120", 3), fill(col, ellipse(x, 80, 32, 40)),
                     fill("#FFFFFF66", ellipse(x - 10, 66, 8, 12)), fill(col, poly(x - 6, 120, x + 6, 120, x, 130))]
    cake = [fill("#00000020", ellipse(130, 470, 100, 12)), fill("#F8BBD0", rrect(40, 400, 180, 70, 10)), fill("#FFFFFF", "M40,400q22,22 45,0t45,0t45,0t45,0v14q-22,22 -45,0t-45,0t-45,0t-45,0z"),
            fill("#FFF3E0", rrect(70, 350, 120, 56, 10)), fill("#FFFFFF", "M70,350q15,16 30,0t30,0t30,0t30,0v12q-15,16 -30,0t-30,0t-30,0t-30,0z"),
            fill("#E53935", ellipse(80, 440, 6, 6)), fill("#FFD54F", ellipse(130, 446, 6, 6)), fill("#42A5F5", ellipse(180, 440, 6, 6)),
            fill("#FFF59D", rrect(124, 322, 12, 30, 3)), fill("#FF9800", "M130,296q-12,16 0,26q12,-10 0,-26z")]
    cat = [rotated(-16, 340, 300, *(cat_head(340, 290, 88, "orange", "wide") + cat_body(360, 360, 200, 110, "orange")))]
    wand = [stroke("#8D6E63", "M470,120l-110,90", 8), fill("#26C6DA", "M360,210q-50,-30 -60,-90q50,10 70,58z"), fill("#80DEEA", "M360,210q-30,-40 -34,-80q36,16 50,56z"),
            stroke("#00838F", "M360,210l-50,-80", 3)]
    return bg + balloons + cake + wand + cat + paw(290, 250, 30)


def sc_ago_shiny():
    return [fill("#FFFFFF77", ellipse(x - 10, 66, 6, 10)) for x in (90, 170, 440)] + \
           [fill("#FFD54F", "M360,210q-50,-30 -60,-90q50,10 70,58z"), stroke("#FFF8E1", "M360,210l-50,-80", 3),
            fill("#FFD54F", "M130,296q-12,16 0,26q12,-10 0,-26z")] + \
           [fill("#FFFFFFEE", star(x, y, 10, 0.35)) for x, y in [(60, 140), (230, 70), (480, 220), (300, 400), (400, 80)]]


def sc_set():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#BFE6CD", "#8FCDA8", 8, 504),
          fill("#FFFFFF", rrect(36, 36, 150, 160, 10)), fill("#B3E5FC", rrect(44, 44, 134, 144, 6)), fill("#FFFFFF", "M110,44h4v144h-4z"),
          fill("#FFFFFF", "M44,114h134v4h-134z"), fill("#C8E6C9", ellipse(70, 160, 40, 18))]
    flower = [stroke("#2E7D32", "M150,180q-4,-30 6,-50", 5), fill("#43A047", ellipse(140, 160, 14, 6))]
    for a in range(6):
        ang = a * math.pi / 3
        flower.append(fill("#F48FB1", ellipse(156 + math.cos(ang) * 12, 120 + math.sin(ang) * 12, 9, 9)))
    flower.append(fill("#FFD54F", ellipse(156, 120, 7, 7)))
    laptop = [fill("#455A64", rrect(130, 150, 280, 160, 12)), fill("#263238", rrect(140, 160, 260, 140, 6)),
              fill("#80DEEA", rrect(148, 168, 244, 124, 4)),
              stroke("#006064", "M160,188h120M160,206h90M160,224h140M160,242h70", 6),
              fill("#FFFFFF99", rrect(300, 184, 80, 60, 4))]
    cat = cat_head(262, 300, 82, "gray", "sleepy")
    body = cat_body(262, 360, 260, 70, "gray")
    base = [fill("#90A4AE", "M70,410h372l24,52q4,14 -10,14h-400q-14,0 -10,-14z"),
            fill("#B0BEC5", rrect(80, 400, 352, 40, 8)),
            stroke("#78909C", "M100,416h312M100,430h312M150,402l0,36M200,402l0,36M250,402l0,36M300,402l0,36M350,402l0,36", 3)]
    return bg + flower + laptop + body + cat + base[:0] + paw(200, 400, 30, "gray") + paw(330, 400, 30, "gray") + base


def sc_set_shiny():
    return [grad(rrect(148, 168, 244, 124, 4), "linear", [(0, "#B2EBF2"), (1, "#FFFFFF")], startX=148, startY=168, endX=392, endY=292)] + \
           [stroke("#00838F", "M160,188h120M160,206h90M160,224h140M160,242h70", 6)] + \
           [fill("#FFD54F", ellipse(x, y, 7, 7)) for x, y in [(60, 260), (460, 380), (420, 120)]] + \
           [fill("#FFFFFFEE", star(x, y, 10, 0.35)) for x, y in [(200, 130), (430, 170), (60, 330), (450, 300)]] + \
           [grad(ellipse(270, 230, 160, 90), "radial", [(0, "#55FFFFFF"), (1, "#00FFFFFF")], centerX=270, centerY=230, gradientRadius=160)]


def sc_out():
    bg = [vgrad(rrect(8, 8, 496, 496, 40), "#4A2C5C", "#E08A4A", 8, 504),
          fill("#FFF3C4", ellipse(110, 100, 52, 52)), fill("#F5DE8F", ellipse(94, 88, 12, 12)), fill("#F5DE8F", ellipse(126, 116, 8, 8)),
          fill("#1A0F24", "M8,440q130,-40 248,-8t248,-6v38a40,40 0,0 1 -40,40h-416a40,40 0,0 1 -40,-40z")]
    stars = [fill("#FFFFFFCC", ellipse(x, y, 3, 3)) for x, y in [(240, 50), (320, 90), (420, 60), (200, 150), (460, 160), (280, 40)]]
    bats = [fill("#1A0F24", "M330,120q16,-26 32,-4q16,-22 32,4q-14,-4 -20,10q-10,-10 -24,-2q-6,-12 -20,-8z"),
            fill("#1A0F24", "M410,180q12,-20 24,-3q12,-17 24,3q-10,-3 -15,8q-8,-8 -18,-2q-5,-9 -15,-6z")]
    pumpkin = [fill("#00000030", ellipse(392, 458, 74, 12)), fill("#EF6C00", ellipse(392, 400, 72, 62)), fill("#F57C00", ellipse(360, 400, 40, 62)),
               fill("#F57C00", ellipse(424, 400, 40, 62)), fill("#FB8C00", ellipse(392, 400, 26, 64)),
               fill("#33691E", rrect(384, 330, 16, 26, 4)), fill("#1A0F24", poly(360, 384, 384, 384, 372, 360)), fill("#1A0F24", poly(400, 384, 424, 384, 412, 360)),
               fill("#1A0F24", "M358,420q34,34 68,0l-12,-4l-8,10l-14,-8l-14,8l-8,-10z"),
               fill("#FFF59D", poly(362, 382, 380, 382, 371, 366)), fill("#FFF59D", poly(404, 382, 422, 382, 413, 366))]
    cat = cat_head(196, 280, 92, "black", "wide")
    body = cat_body(196, 350, 210, 110, "black")
    yarn = [fill("#7E57C2", ellipse(110, 440, 34, 34)), stroke("#B39DDB", "M82,430q28,-24 56,0M80,444q30,-20 60,4M90,460q20,-14 40,-2", 4),
            stroke("#7E57C2", "M140,452q40,14 90,-6", 5)]
    return bg + stars + bats + body + cat + pumpkin + yarn + paw(170, 418, 30, "black") + paw(236, 418, 30, "black")


def sc_out_shiny():
    return [grad(ellipse(172, 270, 46, 46), "radial", [(0, "#99FFB300"), (1, "#00FFB300")], centerX=172, centerY=270, gradientRadius=46),
            grad(ellipse(220, 270, 46, 46), "radial", [(0, "#99FFB300"), (1, "#00FFB300")], centerX=220, centerY=270, gradientRadius=46),
            grad(ellipse(392, 400, 110, 90), "radial", [(0, "#66FFE082"), (1, "#00FFE082")], centerX=392, centerY=400, gradientRadius=110)] + \
           [fill("#FFFFFFEE", star(x, y, 9, 0.35)) for x, y in [(60, 230), (470, 120), (250, 100), (300, 330), (80, 400)]]


SCENES = {
    "2026_11": (sc_nov, sc_nov_shiny), "2026_12": (sc_dez, sc_dez_shiny), "2027_01": (sc_jan, sc_jan_shiny),
    "2027_02": (sc_fev, sc_fev_shiny), "2027_03": (sc_mar, sc_mar_shiny), "2027_04": (sc_abr, sc_abr_shiny),
    "2027_05": (sc_mai, sc_mai_shiny), "2027_06": (sc_jun, sc_jun_shiny), "2027_07": (sc_jul, sc_jul_shiny),
    "2027_08": (sc_ago, sc_ago_shiny), "2027_09": (sc_set, sc_set_shiny), "2027_10": (sc_out, sc_out_shiny),
}

HEADER = ('<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
          '    xmlns:aapt="http://schemas.android.com/aapt"\n    android:width="256dp"\n    android:height="256dp"\n'
          '    android:viewportWidth="512"\n    android:viewportHeight="512">\n')


def card_frame(shiny):
    if not shiny:
        return [stroke("#FFFFFFCC", rrect(14, 14, 484, 484, 36), 6), stroke("#00000022", rrect(8, 8, 496, 496, 40), 2)]
    return [stroke("#FFC107", rrect(12, 12, 488, 488, 38), 18), stroke("#FFF8E1", rrect(24, 24, 464, 464, 28), 4),
            stroke("#FFB300", rrect(6, 6, 500, 500, 42), 4)]


def holo(shiny):
    if not shiny:
        return []
    band = "M-40,520L200,-20L260,-20L20,520z"
    return [grad(rrect(8, 8, 496, 496, 40), "linear", [(0, "#00FFFFFF"), (0.45, "#00FFFFFF"), (0.5, "#66FFFFFF"), (0.55, "#00FFFFFF"), (1, "#00FFFFFF")],
                 startX=40, startY=40, endX=470, endY=470),
            grad(rrect(8, 8, 496, 496, 40), "linear", [(0, "#38F48FB1"), (0.5, "#3881D4FA"), (1, "#38FFF176")], startX=20, startY=500, endX=500, endY=20),
            fill("#FFFFFFEE", star(446, 62, 20, 0.3)), fill("#FFFFFFCC", star(70, 440, 14, 0.3)), fill("#FFF59DEE", star(468, 440, 11, 0.3)),
            fill("#FFFFFFAA", star(38, 120, 9, 0.3))]


def write(name, parts):
    path = os.path.join(OUT, name + ".xml")
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(HEADER + "\n".join(parts) + "\n</vector>\n")
    return os.path.getsize(path)


def main():
    total = 0
    for key, (normal, shiny) in SCENES.items():
        base = normal()
        total += write(f"sticker_c1_{key}_normal", base + card_frame(False))
        total += write(f"sticker_c1_{key}_brilhante", base + shiny() + holo(True) + card_frame(True))
    print("24 figurinhas geradas,", total // 1024, "KB no total")


if __name__ == "__main__":
    main()
