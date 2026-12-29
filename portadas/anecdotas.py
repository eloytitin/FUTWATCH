"""Anécdotas que Titín cuenta al reloj al finalizar un partido, para la portada.

Uso: python3 anecdotas.py [AAAA-MM-DD]

En la web van cifradas (colección «partidos», campo «anecdotas») porque esa colección la puede leer cualquiera.
Hace falta la clave privada, que está en los archivos del proyecto y NO se sube al repositorio. Otra ruta: variable
ANECDOTAS_CLAVE. Son texto dictado: puede haber nombres mal entendidos.
Titín suele contarlo todo seguido: un mismo texto puede traer varias anécdotas, y hay que separarlas al leerlo.
Necesita: pip install cryptography
"""
import base64, json, os, subprocess, sys
from datetime import datetime
from zoneinfo import ZoneInfo

CLAVE = os.environ.get("ANECDOTAS_CLAVE", "/mnt/project-files/goles-futsal/keystore/anecdotas-privada.pem")
URL = os.environ.get("ANECDOTAS_URL", "https://firestore.googleapis.com/v1/projects/futwatch-b53a8/databases/(default)/documents") \
    + "/partidos?pageSize=300&mask.fieldPaths=start&mask.fieldPaths=anecdotas"


def abrir(cifrado, id_partido):
    """Descifra el campo «anecdotas» del partido (id = nombre del documento). Devuelve la lista de textos."""
    from cryptography.hazmat.primitives import hashes, serialization
    from cryptography.hazmat.primitives.asymmetric import padding
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
    version, clave, iv, texto = cifrado.split(".")
    if version != "1":
        raise ValueError("formato de anécdotas desconocido: " + version)
    with open(CLAVE, "rb") as f:
        privada = serialization.load_pem_private_key(f.read(), None)
    d = base64.b64decode
    aes = privada.decrypt(d(clave), padding.OAEP(padding.MGF1(hashes.SHA256()), hashes.SHA256(), None))
    return json.loads(AESGCM(aes).decrypt(d(iv), d(texto), id_partido.encode()))


def leer():
    """{id del partido: [anécdotas]}, solo los partidos que tienen."""
    out, pagina = {}, ""
    while True:
        r = json.loads(subprocess.check_output(["curl", "-sS", "-m", "40", "-g", URL + pagina]))
        if "error" in r:
            sys.exit(r["error"])
        for d in r.get("documents", []):
            campo = d.get("fields", {}).get("anecdotas")
            if campo:
                id_partido = d["name"].rsplit("/", 1)[1]
                out[id_partido] = abrir(campo["stringValue"], id_partido)
        if not r.get("nextPageToken"):
            return out
        pagina = "&pageToken=" + r["nextPageToken"]


if __name__ == "__main__":
    hay = False
    for id_partido, textos in sorted(leer().items()):
        f = datetime.fromtimestamp(int(id_partido) / 1000, ZoneInfo("Europe/Madrid"))
        if len(sys.argv) > 1 and f.strftime("%Y-%m-%d") != sys.argv[1]:
            continue
        hay = True
        print(f"\nPartido del {f:%d/%m/%Y %H:%M}")
        for t in textos:
            print("  -", t)
    if not hay:
        print("Sin anécdotas")
