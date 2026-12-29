// Lo ejecuta "firebase deploy" antes de publicar. Las portadas no se guardan en GitHub (salen caras de personas reales)
// y Firebase borra de la web lo que no se sube: aquí se recuperan de la web publicada las que falten en esta carpeta.
// Si alguna no se consigue, no se publica nada.
const fs = require("fs"), path = require("path");
const WEB = "https://futwatch-b53a8.web.app/portadas/";
const DIR = path.join(__dirname, "..", "public", "portadas");

(async () => {
  const files = Object.values(JSON.parse(fs.readFileSync(path.join(DIR, "indice.json"), "utf8")));
  for (const f of files) {
    if (!/^[\w-]+\.jpg$/.test(f)) throw new Error("Nombre de portada no válido en indice.json: " + f);
    const dest = path.join(DIR, f);
    if (fs.existsSync(dest)) continue;
    const r = await fetch(WEB + f);
    if (!r.ok || !(r.headers.get("content-type") || "").startsWith("image/"))
      throw new Error("Falta la portada " + f + " y no está en la web (" + r.status + "). Cópiala en public/portadas/.");
    fs.writeFileSync(dest, Buffer.from(await r.arrayBuffer()));
    console.log("Recuperada de la web: " + f);
  }
  console.log("Portadas listas: " + files.length);
})().catch(e => { console.error("ERROR: " + e.message); process.exit(1); });
