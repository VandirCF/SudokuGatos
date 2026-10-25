# -*- coding: utf-8 -*-
"""
Gera a mídia da página do app no Google Play (ícone 512x512 e imagem de destaque 1024x500).

Os gatos usam as mesmas formas e cores de ui/theme/cats/CatIllustration.kt e ThemeCatalog.kt.
Uso:  python tools/gerar_midia_loja.py
Saída: dist/loja/icone-512.png e dist/loja/imagem-destaque-1024x500.png
"""
import os

from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "dist", "loja")
SS = 4  # supersampling para bordas suaves

INK = (59, 42, 32)
NOSE = (229, 143, 160)


def rgb(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


# (pelo, sombra, orelha interna, olhos, padrão, cor do padrão)
LOOKS = {
    "laranja": (rgb(0xE8832A), rgb(0xB8560B), rgb(0xF8C9A0), rgb(0x9BD14B), "stripes", None),
    "cinza": (rgb(0x9AA5B1), rgb(0x6B7885), rgb(0xE4B8C4), rgb(0xF2C14E), "stripes", None),
    "branco": (rgb(0xFBF7F4), rgb(0xD9CFCB), rgb(0xF4C2D0), rgb(0x5BB5F0), None, None),
    "siames": (rgb(0xEFDCC0), rgb(0x6B4632), rgb(0xC9A187), rgb(0x4A8FD8), "points", rgb(0x6B4632)),
    "nala": (rgb(0xFAF7F4), rgb(0xB9AEA6), rgb(0xF4C2D0), rgb(0x9DA84B), "cap", rgb(0x75675C)),
    "frajola": (rgb(0x1E1E1E), rgb(0x000000), rgb(0xE8B4BC), rgb(0xF2D14E), "tuxedo", rgb(0xFFFFFF)),
}


def draw_cat(img, look, cx_px, cy_px, width_px):
    """Desenha o gato (cabeça) centrado em (cx_px, cy_px); width_px = largura do canvas de 120 unidades."""
    fur, shade, inner, eyes, pattern, pcolor = look
    k = width_px / 120.0
    s = 1.9
    d = ImageDraw.Draw(img, "RGBA")
    ox = cx_px - 60 * k
    oy = cy_px - 62 * k

    def o(x, y):
        return (ox + x * k, oy + y * k)

    cx, cy = 60, 62

    def tri(a, b, c, color, outline=None):
        d.polygon([o(*a), o(*b), o(*c)], fill=color, outline=outline)

    def oval(x, y, rx, ry, color):
        a, b = o(x - rx, y - ry), o(x + rx, y + ry)
        d.ellipse([a, b], fill=color)

    outline = shade + (153,)
    for sx in (-1, 1):
        ear = [(cx + sx * 22 * s, cy - 6 * s), (cx + sx * 20 * s, cy - 32 * s), (cx + sx * 5 * s, cy - 17 * s)]
        d.line([o(*p) for p in ear] + [o(*ear[0])], fill=outline, width=max(1, int(2.4 * k)), joint="curve")
    oval(cx, cy, 24 * s + 1.2, 20 * s + 1.2, outline)

    for sx in (-1, 1):
        ear_color = pcolor if pattern in ("points", "cap") else fur
        tri((cx + sx * 22 * s, cy - 6 * s), (cx + sx * 20 * s, cy - 32 * s), (cx + sx * 5 * s, cy - 17 * s), ear_color)
        tri((cx + sx * 19 * s, cy - 10 * s), (cx + sx * 18 * s, cy - 25 * s), (cx + sx * 9 * s, cy - 16 * s), inner)
    oval(cx, cy, 24 * s, 20 * s, fur)

    if pattern == "stripes":
        for dx in (-5, 0, 5):
            d.line([o(cx + dx * s, cy - 19 * s), o(cx + dx * s, cy - 11 * s)], fill=shade, width=max(1, int(1.6 * s * k)))
        for sx in (-1, 1):
            d.line([o(cx + sx * 23 * s, cy + 1 * s), o(cx + sx * 17 * s, cy + 2 * s)], fill=shade, width=max(1, int(1.4 * s * k)))
            d.line([o(cx + sx * 22 * s, cy + 6 * s), o(cx + sx * 16 * s, cy + 6 * s)], fill=shade, width=max(1, int(1.4 * s * k)))
    elif pattern == "points":
        oval(cx, cy + 5 * s, 13 * s, 11 * s, pcolor + (217,))
    elif pattern == "tuxedo":
        oval(cx, cy + 7 * s, 11 * s, 9 * s, pcolor)
        d.line([o(cx, cy - 19 * s), o(cx, cy - 3 * s)], fill=pcolor, width=max(1, int(5 * s * k)))
    elif pattern == "cap":
        oval(cx, cy - 9 * s, 21 * s, 11.5 * s, pcolor)
        for sx in (-1, 1):
            oval(cx + sx * 18 * s, cy + 0.5 * s, 5.5 * s, 6 * s, pcolor)
            for dx in (9, 14):
                d.line([o(cx + sx * dx * s, cy - 19 * s), o(cx + sx * (dx - 1) * s, cy - 12 * s)],
                       fill=INK + (128,), width=max(1, int(1.5 * s * k)))
        tri((cx, cy - 11 * s), (cx - 7 * s, cy + 3 * s), (cx + 7 * s, cy + 3 * s), fur)
        oval(cx, cy + 8 * s, 12 * s, 9 * s, fur)

    for sx in (-1, 1):
        ex, ey = cx + sx * 10 * s, cy - 1 * s
        oval(ex, ey, 4.2 * s, 4.8 * s, eyes)
        oval(ex, ey, 1.5 * s, 3.8 * s, INK)
        oval(ex - 1.1 * s, ey - 1.6 * s, 0.9 * s, 0.9 * s, (255, 255, 255))

    tri((cx - 3 * s, cy + 6 * s), (cx + 3 * s, cy + 6 * s), (cx, cy + 9.5 * s), NOSE)
    w = max(1, int(0.9 * s * k))
    d.line([o(cx, cy + 9.5 * s), o(cx, cy + 11.5 * s)], fill=INK, width=w)
    d.line([o(cx - 4 * s, cy + 13 * s), o(cx - 1.5 * s, cy + 13.5 * s), o(cx, cy + 11.5 * s),
            o(cx + 1.5 * s, cy + 13.5 * s), o(cx + 4 * s, cy + 13 * s)], fill=INK, width=w, joint="curve")
    wcol = (255, 255, 255, 190) if fur != rgb(0xFBF7F4) and fur != rgb(0xFAF7F4) else (160, 150, 145, 200)
    for sx in (-1, 1):
        for dy in (-1.5, 1.5):
            d.line([o(cx + sx * 13 * s, cy + (5 + dy) * s), o(cx + sx * 23 * s, cy + (4 + dy * 2.6) * s)],
                   fill=wcol, width=max(1, int(0.8 * s * k)))


def gradient(size, top, bottom):
    w, h = size
    img = Image.new("RGB", size)
    px = img.load()
    for y in range(h):
        t = y / max(1, h - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        for x in range(w):
            px[x, y] = c
    return img


def grid(img, x0, y0, size, color, thick):
    d = ImageDraw.Draw(img, "RGBA")
    step = size / 3
    for i in range(1, 3):
        d.line([(x0 + i * step, y0), (x0 + i * step, y0 + size)], fill=color, width=thick)
        d.line([(x0, y0 + i * step), (x0 + size, y0 + i * step)], fill=color, width=thick)
    d.rectangle([x0, y0, x0 + size, y0 + size], outline=color, width=thick)


def icon():
    n = 512 * SS
    img = gradient((n, n), (0xFF, 0xEE, 0xD6), (0xF6, 0xB9, 0x6F))
    grid(img, int(n * 0.06), int(n * 0.06), int(n * 0.88), (184, 86, 11, 46), 5 * SS)
    draw_cat(img, LOOKS["laranja"], n / 2, n * 0.545, n * 0.92)
    return img.resize((512, 512), Image.LANCZOS)


def feature():
    w, h = 1024 * SS, 500 * SS
    img = gradient((w, h), (0xFF, 0xF1, 0xDC), (0xF7, 0xC2, 0x82))
    grid(img, int(w * 0.52), int(h * 0.06), int(h * 0.88), (184, 86, 11, 40), 4 * SS)
    d = ImageDraw.Draw(img, "RGBA")
    # gatos na parte direita
    cats = [("laranja", 0.665, 0.60, 0.25), ("nala", 0.855, 0.35, 0.22), ("cinza", 0.875, 0.78, 0.19)]
    for name, fx, fy, fw in cats:
        draw_cat(img, LOOKS[name], w * fx, h * fy, w * fw)
    title = ImageFont.truetype(r"C:\Windows\Fonts\segoeuib.ttf", 80 * SS)
    sub = ImageFont.truetype(r"C:\Windows\Fonts\segoeui.ttf", 32 * SS)
    brown, accent = (74, 44, 20), (184, 86, 11)
    d.text((60 * SS, 128 * SS), "Sudoku", font=title, fill=brown)
    d.text((60 * SS, 212 * SS), "para Gatos", font=title, fill=accent)
    d.text((64 * SS, 345 * SS), "Temas de gatos, desafio diário", font=sub, fill=brown)
    d.text((64 * SS, 390 * SS), "e figurinhas para colecionar", font=sub, fill=brown)
    return img.resize((1024, 500), Image.LANCZOS)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    icone = icon()
    icone.save(os.path.join(OUT, "icone-512.png"), "PNG")
    destaque = feature()
    destaque.save(os.path.join(OUT, "imagem-destaque-1024x500.png"), "PNG")
    print("ok", icone.size, destaque.size)
