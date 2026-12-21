// Convierte un SVG en PNG de 480x480 (fondo de la esfera). Uso: node render_png.js entrada.svg salida.png
const {chromium} = require('playwright');
const path = require('path');
(async () => {
  const b = await chromium.launch();
  const p = await b.newPage({viewport: {width: 480, height: 480}, deviceScaleFactor: 1});
  await p.goto('file://' + path.resolve(process.argv[2]));
  await p.screenshot({path: process.argv[3], omitBackground: true});
  await b.close();
})();
