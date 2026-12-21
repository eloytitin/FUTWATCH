# FUTWATCH

Ecosistema para apuntar los goles de los partidos de fútbol sala con un Galaxy Watch: **app del reloj**, **esfera
del partido**, **app del móvil** y **web** con el historial. Paquete `es.futsal.goles`. Hasta la 1.6 se llamaba
"Goles Futsal".

<p align="center">
  <img src="capturas/v1.8/esfera_vista_previa.png" width="260" alt="Esfera FUTWATCH Partido">
</p>

## Instalar (versión 1.8)

| Qué | Enlace |
|---|---|
| Reloj | [FUTWATCH-reloj-v1.8.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-reloj-v1.8.apk) |
| Esfera del partido (reloj) | [FUTWATCH-esfera-v1.8.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-esfera-v1.8.apk) |
| Móvil (no cambia en la 1.8) | [FUTWATCH-movil-v1.7.1.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-movil-v1.7.1.apk) |
| Web (no se instala) | https://futwatch-b53a8.web.app |

Los pasos, en [INSTALAR.md](INSTALAR.md). Lo nuevo de cada versión, en [`notas/`](notas/) y en **Releases**.

## Cómo encaja todo

1. **Móvil**: pegas los equipos del mensaje de WhatsApp y los manda al reloj.
2. **Reloj**: en Configurar partido ajustas los equipos y le das a **Iniciar partido**. Durante el partido apuntas
   los goles con botones o por voz, y llevas la cuenta atrás del portero.
3. **Esfera**: muestra el partido sin abrir la app y tiene botones de gol y portero.
4. **Móvil**: recibe cada gol del reloj, sube el partido a la web y guarda el historial.
5. **Web**: cualquiera con el enlace ve el partido en directo, el calendario y las estadísticas de cada jugador.

## Reloj

- **Sin partido en marcha**: **Configurar partido** (jugadores por equipo, pasar jugadores de un equipo a otro,
  borrar, vibración del portero e **Iniciar partido**) y **Calendario** de partidos por mes.
- **Partido en marcha**: marcador, minuto, **DICTAR GOL**, **GOL** Blanco | **GOL** Color, Portero,
  **Finalizar partido** (toca otra vez para confirmar) y la **Cronología**: tocar un gol permite cambiar la
  asistencia o borrarlo.
- **Gol**: "GOL de:" con los jugadores, **Autogol** y Dictar. Después, "Asistencia de:" o "Sin asistencia".
- **Portero**: cuenta atrás de 5 minutos que sigue con la pantalla apagada. Al llegar a 0 **vibra sin parar** hasta que
  se pulsa Reiniciar o Parar. La fuerza (**Suave, Media o Fuerte**) se elige en Configurar partido.
- **Tile** con el marcador y "Dictar gol".
- **Complicaciones** para cualquier esfera con huecos: Marcador, Tiempo de partido, Portero, Gol Blanco, Gol Color y
  Dictar gol.

Pantallas del reloj (capturas de la **1.5**, recreadas a partir del código; desde la 1.7 la pantalla principal y
Configurar partido han cambiado, ver [notas/v1.7.md](notas/v1.7.md)):

<img src="capturas/v1.5/todas_reloj.png" width="100%" alt="Pantallas del reloj en la 1.5">

## Esfera del partido (desde la 1.8)

Esfera "FUTWATCH Partido" para jugar, en Watch Face Format (Wear OS 5 o superior). Diseño "Pista de parqué" en plano.

| Hueco | Qué muestra |
|---|---|
| Arriba | **Portero**: barra de 5 tramos de 1 minuto. Verde, amarilla en el último minuto y roja con "¡CAMBIO!" |
| Arriba izquierda / derecha | **Marcador** y **Tiempo de partido** |
| Centro | Hora, con los segundos en verde |
| Derecha | Libre: por defecto la frecuencia cardiaca |
| Abajo | **GOL BLANCO** y **GOL COLOR** |

**Doble toque** en los botones de gol y en el portero: el primer toque pone el botón en verde con "TOCA OTRA VEZ" y el
segundo hace la acción. Así no se apunta nada sin querer mientras juegas.

<img src="capturas/v1.8/6_final_flat_y_propuestas.png" width="100%" alt="Diseño final de la esfera y propuestas descartadas">

Todas las maquetas, paso a paso, en [capturas/v1.8](capturas/v1.8/LEEME.md). Son diseños: la esfera aún no se ha
probado en un reloj real.

## Móvil

- **Equipos**: pegar el mensaje de WhatsApp (también con equipos como "Rojo🔴") o escribirlos, y mandarlos al reloj.
- **Partido en marcha**: marcador y los equipos dibujados en una pista de parqué. **Resumen**, **WhatsApp**, copiar y
  ver en la web.
- **Historial**: partidos guardados en el móvil. Se puede **editar** cada gol (gol o autogol, equipo, goleador,
  asistencia y minuto), **añadir** goles o **eliminar** el partido. Los cambios llegan al reloj y a la web.
- Con la cuenta de Firebase conectada, sube cada partido a la web y, si no hay internet, lo reintenta.

Pantallas del móvil (capturas de la **1.5**, recreadas a partir del código; desde la 1.7 han cambiado):

<p>
  <img src="capturas/v1.5/15_movil_partido_alineacion.png" width="30%" alt="Móvil: alineación">
  <img src="capturas/v1.5/16_movil_partido_finalizado.png" width="30%" alt="Móvil: partido finalizado">
  <img src="capturas/v1.5/17_movil_historial.png" width="30%" alt="Móvil: historial">
</p>

## Web — https://futwatch-b53a8.web.app

- **Directo**: fecha, hora de inicio, alineaciones en la pista, marcador y cronología de goles y asistencias.
  Al terminar: hora de fin y duración.
- **Calendario**: días con partido. Al tocar uno salen el resultado, los equipos, los goles y la duración, y se puede
  copiar el resumen para WhatsApp.
- **Jugadores**: tabla de todos los partidos y **ficha de jugador** con 16 datos (partidos, victorias, rachas,
  minutos, goles, asistencias…), cada uno con su gráfica por partido.
- Cualquiera con el enlace puede verla. Solo la cuenta del dueño puede guardar partidos.

Capturas reales de la 1.7 con partidos de verdad:

<p>
  <img src="capturas/v1.7/web_1_directo.png" width="24%" alt="Web: directo">
  <img src="capturas/v1.7/web_2_calendario.png" width="24%" alt="Web: calendario">
  <img src="capturas/v1.7/web_3_jugadores.png" width="24%" alt="Web: jugadores">
  <img src="capturas/v1.7/web_4_ficha_jugador.png" width="24%" alt="Web: ficha de jugador">
</p>

## Carpetas

- `codigo/`: código de la última versión. Proyecto Gradle con `wear` (reloj), `esfera` (esfera del partido),
  `mobile` (móvil) y `comun` (lo que comparten), más la web (`codigo/web`).
- `apk/`: los APK de cada versión, con la versión en el nombre.
- `capturas/`: capturas y maquetas por versión, cada carpeta con su `LEEME.md`.
- `diagramas/`: diagramas de flujo de la 1.5.
- `notas/`: notas de cada versión.
- `INSTALAR.md`: cómo instalar los APK en el reloj y en el móvil.

Cada versión tiene su etiqueta y su página en **Releases**. La clave de firma (`keystore/`, `*.jks`) no se sube al
repositorio. GitHub Actions compila y pasa las pruebas en cada subida.
