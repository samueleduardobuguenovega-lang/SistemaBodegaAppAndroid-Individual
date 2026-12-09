"""Genera fotos de producto para el catalogo de demostracion.

Cada imagen es una foto de estudio estilizada: fondo neutro claro, sombra de
contacto, cuerpo con volumen (banda de luz y banda de sombra) y un contorno
oscuro. El contorno no es decorativo: en la lista la foto se ve a 56 dp, y ahi
lo que distingue un producto de otro es la silueta, no la etiqueta.

Salida: assets/fotos_producto/<sku>.jpg (800x800, JPEG calidad 88).
"""
from PIL import Image, ImageDraw, ImageFilter
import os

ANCHO = ALTO = 800
SALIDA = "/opt/data/repos/SistemaBodegaAppAndroid/app/src/main/assets/fotos_producto"

FONDO_ARRIBA = (247, 246, 243)
FONDO_ABAJO = (228, 226, 221)


def oscurecer(color, factor=0.55):
    return tuple(max(0, int(c * factor)) for c in color)


def aclarar(color, factor=0.35):
    return tuple(min(255, int(c + (255 - c) * factor)) for c in color)


def fondo():
    img = Image.new("RGB", (ANCHO, ALTO))
    d = ImageDraw.Draw(img)
    for y in range(ALTO):
        t = (y / ALTO) ** 0.85
        d.line([(0, y), (ANCHO, y)], fill=tuple(
            int(FONDO_ARRIBA[i] + (FONDO_ABAJO[i] - FONDO_ARRIBA[i]) * t) for i in range(3)))
    return img


def sombra_contacto(img, caja, fuerza=105):
    capa = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(capa)
    d.ellipse(caja, fill=(48, 40, 32, fuerza))
    capa = capa.filter(ImageFilter.GaussianBlur(16))
    img.paste(capa, (0, 0), capa)


def cuerpo(img, forma, color, contorno=None):
    """Pinta la silueta con banda de luz y banda de sombra, mas contorno."""
    capa = Image.new("RGBA", img.size, (0, 0, 0, 0))
    forma(ImageDraw.Draw(capa), color)
    mascara = capa.split()[3]

    # Volumen: banda clara a la izquierda y banda oscura a la derecha.
    volumen = Image.new("RGB", img.size, color)
    dv = ImageDraw.Draw(volumen)
    bbox = mascara.getbbox() or (0, 0, ANCHO, ALTO)
    ancho = bbox[2] - bbox[0]
    dv.rectangle([bbox[0], bbox[1], bbox[0] + int(ancho * 0.22), bbox[3]],
                 fill=aclarar(color, 0.45))
    dv.rectangle([bbox[2] - int(ancho * 0.18), bbox[1], bbox[2], bbox[3]],
                 fill=oscurecer(color, 0.82))
    img.paste(volumen, (0, 0), mascara)

    if contorno:
        forma(ImageDraw.Draw(img), None, contorno)


def etiqueta(d, caja, texto, color_fondo, color_texto=(255, 255, 255), tam=54, radio=14):
    from PIL import ImageFont
    d.rounded_rectangle(caja, radius=radio, fill=color_fondo)
    fuente = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", tam)
    x0, y0, x1, y1 = caja
    while True:
        b = d.textbbox((0, 0), texto, font=fuente)
        if b[2] - b[0] <= (x1 - x0) - 20 or tam <= 16:
            break
        tam -= 3
        fuente = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", tam)
    b = d.textbbox((0, 0), texto, font=fuente)
    d.text(((x0 + x1) / 2 - (b[2] - b[0]) / 2 - b[0], (y0 + y1) / 2 - (b[3] - b[1]) / 2 - b[1]),
           texto, font=fuente, fill=color_texto)


def tapa(d, caja, color, radio=8):
    d.rounded_rectangle(caja, radius=radio, fill=color, outline=oscurecer(color, 0.5), width=4)


# --- envases ---------------------------------------------------------------

def botella_agua(img):
    cuerpo_col = (150, 208, 240)
    base, tope = 690, 250
    x0, x1 = 330, 470

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.rounded_rectangle([x0, tope, x1, base], radius=26, fill=col,
                            outline=borde, width=w)
        d.polygon([(x0, tope), (x0 + 26, tope - 60), (x1 - 26, tope - 60), (x1, tope)],
                  fill=col, outline=borde, width=w)
        d.rectangle([x0 + 52, tope - 78, x1 - 52, tope - 40], fill=col,
                    outline=borde, width=w)

    sombra_contacto(img, (x0 - 30, base - 26, x1 + 30, base + 40))
    cuerpo(img, forma, cuerpo_col, oscurecer(cuerpo_col, 0.45))
    d = ImageDraw.Draw(img)
    tapa(d, [x0 + 46, tope - 112, x1 - 46, tope - 74], (28, 110, 176), 10)
    etiqueta(d, (x0 + 8, 430, x1 - 8, 500), "AGUA", (28, 110, 176), tam=44)
    for y in (560, 596, 632):
        d.line([x0 + 18, y, x1 - 30, y], fill=(255, 255, 255, 120), width=6)


def botella_cola(img):
    color = (122, 34, 32)
    base = 690

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.polygon([(345, 300), (455, 300), (470, 420), (430, 480), (470, 540),
                   (470, base - 30), (330, base - 30), (330, 540), (370, 480),
                   (330, 420)], fill=col, outline=borde, width=w)
        d.rounded_rectangle([365, 240, 435, 310], radius=10, fill=col,
                            outline=borde, width=w)

    sombra_contacto(img, (310, base - 40, 490, base + 40))
    cuerpo(img, forma, color, oscurecer(color, 0.4))
    d = ImageDraw.Draw(img)
    tapa(d, [362, 208, 438, 248], (32, 24, 24), 10)
    d.polygon([(338, 520), (462, 520), (456, 600), (344, 600)], fill=(242, 236, 228))
    etiqueta(d, (350, 526, 450, 594), "COLA", (196, 40, 36), tam=38)


def caja_jugo(img):
    color = (240, 152, 52)
    x0, x1, tope, base = 300, 500, 330, 680
    sombra_contacto(img, (270, base - 26, 530, base + 40))
    cuerpo(img, lambda d, c, b=None: d.rectangle([x0, tope, x1, base], fill=c,
                                                 outline=b, width=4 if c is None else 0),
           color, oscurecer(color, 0.45))
    d = ImageDraw.Draw(img)
    d.polygon([(x0, tope), (x0 + 100, tope - 78), (x1, tope - 78), (x1, tope)],
              fill=aclarar(color, 0.25), outline=oscurecer(color, 0.45), width=4)
    # Pajita: lo que hace inconfundible un jugo de caja a 56 dp.
    d.line([(470, 300), (510, 186)], fill=(250, 250, 250), width=16)
    d.line([(470, 300), (510, 186)], fill=(206, 66, 52), width=6)
    d.rounded_rectangle([x0 + 14, 400, x1 - 14, 500], radius=12, fill=(255, 244, 228))
    etiqueta(d, (x0 + 22, 414, x1 - 22, 486), "JUGO", (226, 105, 26), tam=44)
    d.ellipse([x0 + 40, 540, x0 + 160, 640], fill=(255, 190, 60))


def caja_leche(img):
    color = (250, 249, 246)
    x0, x1, tope, base = 300, 500, 330, 680
    sombra_contacto(img, (270, base - 26, 530, base + 40))
    cuerpo(img, lambda d, c, b=None: d.rectangle([x0, tope, x1, base], fill=c,
                                                 outline=b, width=4 if c is None else 0),
           color, oscurecer(color, 0.68))
    d = ImageDraw.Draw(img)
    d.polygon([(x0, tope), (x0 + 100, tope - 80), (x1, tope - 80), (x1, tope)],
              fill=(52, 118, 186), outline=(30, 74, 122), width=4)
    d.rounded_rectangle([x0 + 10, 390, x1 - 10, 640], radius=10, fill=(40, 102, 170))
    etiqueta(d, (x0 + 20, 470, x1 - 20, 560), "LECHE", (255, 255, 255), (40, 102, 170), 42)
    d.ellipse([x0 + 60, 400, x0 + 140, 460], fill=(245, 245, 240))


def pote_yogur(img):
    color = (252, 251, 248)
    base = 660

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.polygon([(300, 388), (500, 388), (468, base), (332, base)], fill=col,
                  outline=borde, width=w)

    sombra_contacto(img, (310, base - 24, 490, base + 36))
    cuerpo(img, forma, color, oscurecer(color, 0.7))
    d = ImageDraw.Draw(img)
    tapa(d, [292, 350, 508, 398], (124, 86, 176), 14)
    d.polygon([(318, 430), (482, 430), (470, 560), (330, 560)], fill=(124, 86, 176))
    etiqueta(d, (332, 444, 468, 546), "YOGUR", (255, 255, 255), (124, 86, 176), 34)


def cuña_queso(img):
    color = (244, 198, 62)
    sombra_contacto(img, (250, 620, 570, 690))

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.polygon([(268, 640), (268, 430), (540, 320), (540, 640)], fill=col,
                  outline=borde, width=w)

    cuerpo(img, forma, color, oscurecer(color, 0.5))
    d = ImageDraw.Draw(img)
    d.polygon([(268, 430), (540, 320), (556, 352), (292, 462)],
              fill=aclarar(color, 0.3), outline=oscurecer(color, 0.5), width=4)
    d.rectangle([268, 600, 540, 640], fill=(226, 168, 44))
    for cx, cy, r in [(370, 520, 20), (452, 470, 15), (486, 570, 17)]:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(214, 158, 34),
                  outline=(196, 142, 26), width=3)


def saco_arroz(img):
    color = (243, 233, 212)
    base, arriba = 690, 260

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.polygon([(300, arriba), (500, arriba), (528, base), (272, base)], fill=col,
                  outline=borde, width=w)

    sombra_contacto(img, (250, base - 26, 550, base + 40))
    cuerpo(img, forma, color, oscurecer(color, 0.6))
    d = ImageDraw.Draw(img)
    d.rectangle([300, arriba - 30, 500, arriba + 4], fill=(190, 60, 40),
                outline=(150, 44, 30), width=3)
    d.rounded_rectangle([300, 380, 500, 470], radius=10, fill=(190, 60, 40))
    etiqueta(d, (310, 392, 490, 458), "ARROZ", (255, 255, 255), (190, 60, 40), 44)
    # Granos visibles en una ventana: distingue el saco de un costal cualquiera.
    d.rounded_rectangle([320, 520, 480, 640], radius=10, fill=(255, 252, 244),
                        outline=(214, 200, 176), width=3)
    for i in range(28):
        gx = 330 + (i % 7) * 21
        gy = 534 + (i // 7) * 26
        d.ellipse([gx, gy, gx + 13, gy + 8], fill=(236, 226, 200),
                  outline=(212, 198, 170))


def caja_fideos(img):
    color = (46, 106, 178)
    x0, x1, tope, base = 292, 508, 320, 680
    sombra_contacto(img, (262, base - 26, 538, base + 40))
    cuerpo(img, lambda d, c, b=None: d.rectangle([x0, tope, x1, base], fill=c,
                                                 outline=b, width=4 if c is None else 0),
           color, oscurecer(color, 0.45))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([x0 + 18, 390, x1 - 18, 630], radius=10, fill=(252, 246, 228),
                        outline=(226, 210, 170), width=3)
    for i in range(12):
        x = x0 + 34 + i * 12
        d.line([(x, 404), (x + 18, 616)], fill=(238, 202, 108), width=7)
    etiqueta(d, (x0 + 16, 336, x1 - 16, 382), "FIDEOS", (242, 194, 48), (58, 40, 12), 34)


def botella_aceite(img):
    color = (206, 190, 76)

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.rounded_rectangle([322, 380, 478, 690], radius=22, fill=col,
                            outline=borde, width=w)
        d.rectangle([362, 250, 438, 392], fill=col, outline=borde, width=w)

    sombra_contacto(img, (296, 664, 504, 724))
    cuerpo(img, forma, color, oscurecer(color, 0.5))
    d = ImageDraw.Draw(img)
    tapa(d, [358, 206, 442, 252], (46, 122, 62), 8)
    d.rounded_rectangle([330, 430, 470, 610], radius=12, fill=(250, 249, 232),
                        outline=(210, 202, 160), width=3)
    etiqueta(d, (338, 470, 462, 570), "ACEITE", (46, 122, 62), (255, 255, 255), 36)


def caja_galletas(img):
    color = (42, 104, 74)
    x0, x1, tope, base = 268, 532, 320, 670
    sombra_contacto(img, (238, base - 26, 562, base + 40))
    cuerpo(img, lambda d, c, b=None: d.rectangle([x0, tope, x1, base], fill=c,
                                                 outline=b, width=4 if c is None else 0),
           color, oscurecer(color, 0.45))
    d = ImageDraw.Draw(img)
    d.rectangle([x0, tope, x1, tope + 56], fill=(232, 185, 59))
    # Tres galletas grandes: la silueta redonda se lee a cualquier tamano.
    for cx, cy, r in [(330, 500, 46), (430, 456, 40), (452, 566, 36)]:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(214, 158, 58),
                  outline=(160, 112, 36), width=4)
        for dx, dy, rr in [(-14, -6, 7), (10, 4, 8), (2, 20, 6)]:
            d.ellipse([cx + dx - rr, cy + dy - rr, cx + dx + rr, cy + dy + rr],
                      fill=(122, 78, 30))
    etiqueta(d, (x0 + 14, 596, x1 - 14, 650), "GALLETAS", (255, 255, 255),
             (42, 104, 74), 30)


def bolsa_papas(img):
    color = (214, 58, 44)

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.polygon([(272, 300), (528, 300), (556, 640), (244, 640)], fill=col,
                  outline=borde, width=w)

    sombra_contacto(img, (244, 616, 556, 684))
    cuerpo(img, forma, color, oscurecer(color, 0.45))
    d = ImageDraw.Draw(img)
    for i in range(12):
        x = 252 + i * 25
        d.polygon([(x, 300), (x + 13, 300), (x + 3, 272)], fill=(214, 58, 44),
                  outline=oscurecer(color, 0.45))
        d.polygon([(x, 640), (x + 13, 640), (x + 3, 668)], fill=(214, 58, 44),
                  outline=oscurecer(color, 0.45))
    d.ellipse([318, 396, 482, 500], fill=(247, 201, 72), outline=(196, 148, 30), width=4)
    etiqueta(d, (330, 412, 470, 484), "PAPAS", (247, 201, 72), (122, 44, 30), 38)


def detergente(img):
    color = (38, 118, 176)

    def forma(d, col, borde=None):
        w = 4 if col is None else 0
        d.rounded_rectangle([300, 340, 500, 690], radius=34, fill=col,
                            outline=borde, width=w)
        # Asa: el hueco es lo que lo separa de una botella de agua.
        d.rounded_rectangle([352, 300, 448, 366], radius=24, fill=col,
                            outline=borde, width=w)

    sombra_contacto(img, (274, 664, 526, 724))
    cuerpo(img, forma, color, oscurecer(color, 0.45))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([360, 328, 440, 372], radius=18, fill=aclarar(color, 0.55))
    tapa(d, [352, 268, 448, 306], (226, 118, 40), 10)
    d.rounded_rectangle([318, 420, 482, 610], radius=14, fill=(246, 250, 252),
                        outline=(200, 214, 224), width=3)
    etiqueta(d, (326, 460, 474, 570), "DETERGENTE", (38, 118, 176), (255, 255, 255), 26)


ESPEC = [
    ("BEB-001", botella_agua),
    ("BEB-002", botella_cola),
    ("BEB-003", caja_jugo),
    ("LAC-001", caja_leche),
    ("LAC-002", pote_yogur),
    ("LAC-003", cuña_queso),
    ("ABA-001", saco_arroz),
    ("ABA-002", caja_fideos),
    ("ABA-003", botella_aceite),
    ("SNK-001", caja_galletas),
    ("SNK-002", bolsa_papas),
    ("LIM-001", detergente),
]


def main():
    os.makedirs(SALIDA, exist_ok=True)
    for sku, dibujar in ESPEC:
        img = fondo()
        dibujar(img)
        destino = os.path.join(SALIDA, sku + ".jpg")
        img.save(destino, "JPEG", quality=88, optimize=True)
        print(sku, os.path.getsize(destino), "bytes")


if __name__ == "__main__":
    main()
