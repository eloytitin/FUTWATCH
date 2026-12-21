# Capturas 1.8: maquetas de la esfera, del reloj y del móvil

Maquetas de la esfera "FUTWATCH Partido" en el orden en que se fueron revisando (480×480, Galaxy Watch de 44 mm,
datos de ejemplo). Son dibujos de diseño, no capturas del reloj: la esfera real no se ha podido probar en un reloj.

| Archivo | Qué es |
|---|---|
| `1_cuatro_huecos.png` | Primera propuesta: hora con segundos y 4 recuadros (como la esfera de Samsung que había), accesos directos, lista de complicaciones y pantalla siempre encendida |
| `2_cinco_huecos.png` | Se añade un quinto hueco para el portero (abajo); portero en rojo al llegar a 0 |
| `3_portero_arriba.png` | El portero pasa arriba del todo |
| `4_tres_estilos.png` | Tres estilos más vistosos con hueco lateral para la FC: Pista de parqué, Marcador de estadio y Deportivo |
| `5_pista_parque_v2.png` | Estilo elegido (Pista de parqué) con fondos mates, barra del portero en 5 tramos y letra gruesa sin cursiva |
| `6_final_flat_y_propuestas.png` | **Diseño final** (1, todo plano, segundos en verde, confirmar gol en verde) y dos propuestas descartadas (2 y 3: botones muy grandes, se pueden pulsar sin querer o tapar el circulito de las apps en curso) |
| `esfera_vista_previa.png` | Vista previa que sale en el reloj al elegir la esfera (`esfera/src/main/res/drawable-nodpi/preview.png`) |

## Pantallas de las apps (1.8)

Maquetas recreadas en HTML a partir del código de la 1.8 (mismos textos, colores, tamaños y orden que
`wear/Ui.java`, las pantallas del reloj y `mobile/PhoneActivity.java`), con datos de ejemplo. No son capturas de un
reloj o un móvil reales. Se generan con `codigo/esfera/herramientas/maquetas_pantallas.py` (necesita la letra Roboto).

| Archivo | Qué es |
|---|---|
| `reloj_pantallas.png` | App del reloj: inicio, Configurar partido (jugadores, vibración del portero e Iniciar), partido en marcha, portero en "¡CAMBIO!", cronología, elegir goleador y asistencia, confirmación del gol, corregir un gol y Calendario |
| `movil_pantallas.png` | App del móvil: pestaña Partido para pegar los equipos, partido en marcha (marcador, pista con la alineación y resumen) e Historial con el detalle de un partido. La parte "Historial en la web" no sale porque depende de la cuenta de Firebase |
