// Lo ejecuta "firebase deploy" antes de publicar.
// 1. Las portadas no se guardan en GitHub (salen caras de personas reales) y Firebase borra de la web lo que no se sube: aquí
//    se recuperan de la web publicada las que falten en esta carpeta. Si alguna no se consigue, no se publica nada.
// 2. Crea la página de cada partido con portada (public/partido/<id>.html): es index.html con la portada en los datos que lee
//    WhatsApp al compartir el enlace. Los partidos sin portada usan index.html tal cual (rewrites de firebase.json).
const fs = require("fs"), path = require("path");
const WEB = "https://futwatch-b53a8.web.app";
const PUBLIC = path.join(__dirname, "..", "public"), COVERS = path.join(PUBLIC, "portadas"), PAGES = path.join(PUBLIC, "partido");
const PREVIEW = /<!-- vista previa[\s\S]*<!-- fin de la vista previa -->/;

async function recover(file) {
  const dest = path.join(COVERS, file);
  if (fs.existsSync(dest)) return;
  const r = await fetch(WEB + "/portadas/" + file);
  if (!r.ok || !(r.headers.get("content-type") || "").startsWith("image/"))
    throw new Error("Falta la portada " + file + " y no está en la web (" + r.status + "). Cópiala en public/portadas/.");
  fs.writeFileSync(dest, Buffer.from(await r.arrayBuffer()));
  console.log("Recuperada de la web: " + file);
}

(async () => {
  const index = Object.entries(JSON.parse(fs.readFileSync(path.join(COVERS, "indice.json"), "utf8")));
  const html = fs.readFileSync(path.join(PUBLIC, "index.html"), "utf8");
  if (!PREVIEW.test(html)) throw new Error("No encuentro la vista previa en index.html");
  fs.rmSync(PAGES, { recursive: true, force: true });
  fs.mkdirSync(PAGES);
  for (const [id, file] of index) {
    if (!/^\d+$/.test(id) || !/^[\w-]+\.jpg$/.test(file)) throw new Error("Dato no válido en indice.json: " + id + " " + file);
    const mini = file.replace(/\.jpg$/, "-mini.jpg");
    await recover(file); await recover(mini);
    const day = new Date(Number(id)).toLocaleDateString("es-ES",
      { weekday: "long", day: "numeric", month: "long", year: "numeric", timeZone: "Europe/Madrid" });
    const title = "Partido del " + day.replace(",", ""), url = WEB + "/partido/" + id;
    const tags = { "og:type": "article", "og:site_name": "FUTWATCH NEWS", "og:title": title,
      "og:description": "La portada, el resultado, los goles y las estadísticas", "og:url": url,
      "og:image": WEB + "/portadas/" + mini, "og:image:type": "image/jpeg", "og:image:width": 1200, "og:image:height": 630,
      "og:image:alt": "Portada del partido" };
    const head = "<title>" + title + " · FUTWATCH NEWS</title>\n"
      + Object.entries(tags).map(([k, v]) => `<meta property="${k}" content="${v}">`).join("\n")
      + '\n<meta name="twitter:card" content="summary_large_image">';
    fs.writeFileSync(path.join(PAGES, id + ".html"), html.replace(PREVIEW, () => head));
  }
  console.log("Portadas y enlaces listos: " + index.length);
})().catch(e => { console.error("ERROR: " + e.message); process.exit(1); });
