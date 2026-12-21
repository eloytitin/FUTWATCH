# Maquetas y capturas de la 1.9

Todo con **nombres inventados** (Pablo, Hugo, Mario, Lucas, Dani, Adrián, Javi, Marcos, Nico, Óscar, Toni y Luis).

| Archivo | Qué es |
|---|---|
| `esfera.png` | Esfera "FUTWATCH Partido" (diseño final): partido en marcha, primer toque en GOL con el último minuto del portero, y "¡CAMBIO!". Maqueta con datos de ejemplo |
| `esfera_vista_previa.png` | Vista previa que sale en el reloj al elegir la esfera (`codigo/esfera/src/main/res/drawable-nodpi/preview.png`) |
| `reloj_pantallas.png` | App del reloj, incluida la pantalla nueva que sale al tocar el tiempo de partido en la esfera (Iniciar / Finalizar) |
| `movil_pantallas.png` | App del móvil, con el Historial lleno de partidos de prueba y la sección "Datos de prueba" |
| `web_1`…`web_4` | La web real (`codigo/web/public/index.html`) en un navegador de móvil (390 px, hora de Madrid) con los 21 partidos de prueba que crea la app (`comun/.../Demo.java`) |

Las maquetas del reloj, del móvil y de la esfera están recreadas en HTML a partir del código y no son capturas de un
reloj o un móvil reales. Se generan con `codigo/esfera/herramientas/maquetas_pantallas.py` y `maqueta_esfera.py`
(con `plantilla_maqueta.html`).

Las capturas y maquetas de versiones anteriores se quitaron porque salían nombres reales y diseños de esfera que no se
usaron. Siguen en el historial de git.
