"""Pone o cambia la portada de un partido (necesita Pillow):

    python3 herramientas/portada.py <id del partido> <imagen> [carpeta donde guardar una copia]

El id es el número de la dirección del partido en la web (#partido/<id>). Reduce la imagen, la deja en public/portadas/ y la
apunta en indice.json. Cada cambio lleva un nombre nuevo (-v1, -v2...) para que el navegador no enseñe la anterior.
Después hay que publicar la web.
"""
import json, re, shutil, sys
from pathlib import Path
from PIL import Image, ImageOps

if len(sys.argv) not in (3, 4) or not re.fullmatch(r"\d{13}", sys.argv[1]):
    sys.exit(__doc__)
match, image = sys.argv[1], sys.argv[2]
folder = Path(__file__).resolve().parent.parent / "public" / "portadas"
index_file = folder / "indice.json"
index = json.loads(index_file.read_text("utf-8"))

old = re.search(r"-v(\d+)\.jpg$", index.get(match, ""))
name = f"{match}-v{int(old[1]) + 1 if old else 1}.jpg"

img = ImageOps.exif_transpose(Image.open(image)).convert("RGB")
img.thumbnail((1440, 2160), Image.LANCZOS)
img.save(folder / name, quality=85, optimize=True, progressive=True)   # sin los metadatos de la foto
index[match] = name
index_file.write_text(json.dumps(index, indent=2, sort_keys=True) + "\n", "utf-8")
if len(sys.argv) == 4:
    shutil.copy(folder / name, sys.argv[3])
print(f"{name}: {(folder / name).stat().st_size // 1024} KB. Falta publicar la web.")
