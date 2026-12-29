"""Pone o cambia la portada de un partido (necesita Pillow):

    python3 herramientas/portada.py <id del partido> <imagen> [carpeta donde guardar una copia]

El id es el número de la dirección del partido en la web (/partido/<id>). Reduce la imagen, la deja en public/portadas/ y la
apunta en indice.json. Cada cambio lleva un nombre nuevo (-v1, -v2...) para que el navegador no enseñe la anterior.
Además crea la miniatura (-mini.jpg) que enseña WhatsApp al compartir el enlace del partido.
Después hay que publicar la web.
"""
import json, re, shutil, sys
from pathlib import Path
from PIL import Image, ImageEnhance, ImageFilter, ImageOps

if len(sys.argv) not in (3, 4) or not re.fullmatch(r"\d{13}", sys.argv[1]):
    sys.exit(__doc__)
match, image = sys.argv[1], sys.argv[2]
folder = Path(__file__).resolve().parent.parent / "public" / "portadas"
index_file = folder / "indice.json"
index = json.loads(index_file.read_text("utf-8"))

old = re.search(r"-v(\d+)\.jpg$", index.get(match, ""))
name = f"{match}-v{int(old[1]) + 1 if old else 1}.jpg"

img = ImageOps.exif_transpose(Image.open(image)).convert("RGB")
img.thumbnail((1440, 4000), Image.LANCZOS)    # manda el ancho: vale cualquier proporción
img.save(folder / name, quality=85, optimize=True, progressive=True)   # sin los metadatos de la foto

# Miniatura de 1200x630: la portada en el centro (se ve también si la app recorta un cuadrado) sobre ella misma desenfocada.
# Si es más alargada que 4:5, solo la parte de arriba: así la cabecera y el titular se leen.
top = img.crop((0, 0, img.width, min(img.height, img.width * 5 // 4)))
card = ImageOps.fit(top, (1200, 630)).filter(ImageFilter.GaussianBlur(30))
card = ImageEnhance.Brightness(card).enhance(0.45)
small = ImageOps.contain(top, (630, 630), Image.LANCZOS)
card.paste(small, ((1200 - small.width) // 2, (630 - small.height) // 2))
mini = name.replace(".jpg", "-mini.jpg")
card.save(folder / mini, quality=82, optimize=True)

index[match] = name
index_file.write_text(json.dumps(index, indent=2, sort_keys=True) + "\n", "utf-8")
if len(sys.argv) == 4:
    for f in (name, mini):
        shutil.copy(folder / f, sys.argv[3])
print(f"{name}: {(folder / name).stat().st_size // 1024} KB. Falta publicar la web.")
