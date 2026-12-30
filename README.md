# FUTWATCH

Ecosistema para apuntar los goles de los partidos de fútbol sala con un Galaxy Watch: **app del reloj**, **esfera
del partido**, **app del móvil** y **web** con el historial. Paquete `es.futsal.goles`. Hasta la 1.6 se llamaba
"Goles Futsal".

<p align="center">
  <img src="capturas/v1.9/esfera_vista_previa.png" width="260" alt="Esfera FUTWATCH Partido">
</p>

## Instalar (versión 1.9.9)

| Qué | Enlace |
|---|---|
| Reloj | [FUTWATCH-reloj-v1.9.9.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-reloj-v1.9.9.apk) |
| Esfera del partido (reloj) | [FUTWATCH-esfera-v1.9.1.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-esfera-v1.9.1.apk) |
| Móvil | [FUTWATCH-movil-v1.9.9.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-movil-v1.9.9.apk) |
| Web (no se instala) | https://futwatch-b53a8.web.app |

Los pasos, en [INSTALAR.md](INSTALAR.md). **Apple Watch** (Ultra 2, watchOS 26.6): versión en
[`codigo/applewatch`](codigo/applewatch), sin probar en un reloj de verdad; cómo instalarla y qué cambia en
[INSTALAR-APPLE-WATCH.md](INSTALAR-APPLE-WATCH.md). Lo nuevo de cada versión, en [`notas/`](notas/) y en **Releases**.

## Cómo encaja todo

1. **Móvil**: pegas los equipos del mensaje de WhatsApp y los manda al reloj.
2. **Reloj**: en Configurar partido ajustas los equipos y le das a **Iniciar partido**. Durante el partido apuntas
   los goles con botones o por voz, y llevas la cuenta atrás del portero.
3. **Esfera**: muestra el partido sin abrir la app y tiene botones de gol y portero. Tocando el tiempo de partido
   se inicia o se finaliza el partido.
4. **Móvil**: recibe cada gol del reloj, sube el partido a la web y guarda el historial.
5. **Web**: cualquiera con el enlace ve el partido en directo, el calendario y las estadísticas de cada jugador.

## Reloj

- **Sin partido en marcha**: **Configurar partido** (jugadores por equipo, pasar jugadores de un equipo a otro,
  borrar, vibración del portero e **Iniciar partido**) y **Calendario** de partidos por mes.
- **Partido en marcha**: marcador, minuto, **DICTAR GOL**, **GOL** Blanco | **GOL** Color, Portero,
  **Finalizar partido** (toca otra vez para confirmar) y la **Cronología**: tocar un gol permite cambiar la
  asistencia, marcarlo como penalti o borrarlo.
- **Anécdotas**: al finalizar pregunta "¿Alguna anécdota?". Se cuentan por voz, las que quieras o ninguna, y sirven
  para la portada. En el móvil se leen en el Historial; a la web suben cifradas (las lee `portadas/anecdotas.py`).
- **Gol**: "GOL de:" con los jugadores, **Autogol** y Dictar. Después, "Asistencia de:", "Sin asistencia" o
  "Penalti (P)".
- **Portero**: cuenta atrás de 5 minutos que **empieza sola al iniciar el partido** y sigue con la pantalla apagada
  (el aviso es una alarma del sistema, salta aunque el reloj esté en reposo). Si Android cierra la app o se reinicia el
  reloj, la cuenta atrás sigue donde iba. Al llegar a 0 **vibra sin parar** hasta que
  se pulsa Reiniciar o Parar. La fuerza (**Suave, Media o Fuerte**) se elige en Configurar partido.
- **Tile** con el marcador y "Dictar gol".
- **Complicaciones** para cualquier esfera con huecos: Marcador, Tiempo de partido, Portero, Gol Blanco, Gol Color y
  Dictar gol.

Pantallas del reloj en la **1.9** (maqueta recreada a partir del código actual, con datos de ejemplo):

<img src="capturas/v1.9/reloj_pantallas.png" width="100%" alt="Pantallas del reloj en la 1.9">

## Esfera del partido (desde la 1.8)

Esfera "FUTWATCH Partido" para jugar, en Watch Face Format (Wear OS 5 o superior). Diseño "Pista de parqué" en plano.

| Hueco | Qué muestra |
|---|---|
| Arriba | **Portero**: barra de 5 tramos de 1 minuto que se va llenando. Verde, amarilla en el último minuto y "¡CAMBIO!" en rojo |
| Arriba izquierda / derecha | **Marcador** y **Tiempo de partido** (al tocarlo: Iniciar / Finalizar partido) |
| Centro | Hora, con los segundos en verde |
| Derecha | Libre: por defecto la frecuencia cardiaca |
| Abajo | **GOL BLANCO** y **GOL COLOR** |

**Doble toque** en los botones de gol y en el portero: el primer toque pone el botón en verde con "TOCA OTRA VEZ" y el
segundo hace la acción. Así no se apunta nada sin querer mientras juegas. Después de apuntar un gol se vuelve sola a
la esfera.

<img src="capturas/v1.9/esfera.png" width="100%" alt="Esfera FUTWATCH Partido">

Con la pantalla siempre encendida se ve todo salvo los segundos. Es una maqueta con datos de ejemplo, no una captura
del reloj.

## Móvil

- **Equipos**: pegar el mensaje de WhatsApp (también con equipos como "Rojo🔴") o escribirlos, y mandarlos al reloj.
- **Partido en marcha**: marcador y los equipos dibujados en una pista de parqué. **Resumen**, **WhatsApp**, copiar y
  ver en la web.
- **Historial**: partidos guardados en el móvil. Se puede **editar** cada gol (gol, penalti o autogol, equipo, goleador,
  asistencia y minuto), **añadir** goles, **cambiar un jugador** por otro o **eliminar** el partido. Los cambios llegan al reloj y a la web.
- **Datos de prueba** (al final del Historial): borra todos los partidos del móvil, del reloj y de la web y crea
  partidos inventados los lunes, viernes y sábados desde noviembre hasta ayer, para enseñar la app.
- Con la cuenta de Firebase conectada, sube cada partido a la web y, si no hay internet, lo reintenta.

Pantallas del móvil en la **1.9** (maqueta recreada a partir del código actual, con datos de ejemplo):

<img src="capturas/v1.9/movil_pantallas.png" width="100%" alt="Pantallas del móvil en la 1.9">

## Web — https://futwatch-b53a8.web.app

Con el aspecto de un diario deportivo (FUTWATCH NEWS). Cada sección tiene su dirección: `/`, `/directo`, `/calendario` y `/jugadores`.

- **Inicio**: las portadas de los partidos, seguidas, de la más reciente a la más antigua y en desplegables por mes. Al tocar una se
  abre su partido. También salen los últimos resultados y los máximos goleadores.
- **Ver partido en directo**: aviso debajo del menú mientras hay un partido en juego; lleva a Directo.
- **Directo**: fecha, hora de inicio, alineaciones en la pista, marcador y cronología de goles y asistencias.
  Al terminar: hora de fin y duración.
- **Calendario**: días con partido, con el color del equipo que ganó (mitad y mitad si hubo empate). Debajo, el
  histórico en secciones desplegables por mes (DICIEMBRE 2026, ENERO 2027…), con la del último partido abierta.
- **Página del partido**: se abre al tocar un partido y tiene su propio enlace. Salen el marcador,
  los datos destacados, los goles y asistencias de cada jugador, la cronología, los botones para enviar o copiar el resumen para
  WhatsApp y, al final, la **portada**.
- **Jugadores**: tabla de todos los partidos y **ficha de jugador** con 16 datos (partidos, victorias, rachas,
  minutos, goles, asistencias…), cada uno con su gráfica por partido.
- **Publicidad de fondo**: anuncios de broma de marcas que no existen. En cada visita sale el siguiente de la lista `ADS` de
  `index.html`; sus fotos están en `codigo/web/public/publi/`. En pantallas de 1240 px o más va fijo detrás de la página, que se
  centra. En las más estrechas salen una franja
  arriba y un recuadro con las dos fotos: tras la primera portada en Inicio y al final en las demás secciones.
- **Visitas** (`/visitas`, no está en el menú): cuántas veces se ha entrado en cada sección, por día y media hora (de Madrid, últimos 30 días),
  en cada partido, en las estadísticas de cada jugador y por mes. Cada sección, partido y jugador se abre para ver sus propias horas. Un filtro deja ver solo un día, una semana, un mes o un año. También
  cuenta el tipo de dispositivo (Android, iPhone, tablet u ordenador) y el tramo de ancho de su ventana, una vez por apertura. Son contadores en
  Firestore (colección `visitas`), sin cookies ni datos que identifiquen a quien entra. Necesitan las reglas de `firestore.rules`, que se publican
  aparte de la web; antes de publicarlas hay que cambiar `PON_AQUI_TU_EMAIL` por el correo del dueño.
- Cualquiera con el enlace puede verla. Solo la cuenta del dueño puede guardar partidos.

**Publicar la web**: se hace desde GitHub, sin ordenador, en el repositorio privado `futwatch-portadas`, que junta el código de la
rama `main` de este con las imágenes de las portadas. Para publicar un cambio de código, allí: Actions, «Publicar la web», Run
workflow. Las imágenes no se suben aquí, porque llevan caras de personas reales. Los pasos para poner o cambiar una portada
están en [`GUIA-PORTADAS.md`](GUIA-PORTADAS.md), apartado 8.

Al compartir por WhatsApp el enlace de un partido con portada (`/partido/<id>`), sale la portada en miniatura.

Capturas de la web en la 1.9, antes del diseño de diario, con partidos de prueba (nombres inventados):

<p>
  <img src="capturas/v1.9/web_1_calendario.png" width="24%" alt="Web: calendario">
  <img src="capturas/v1.9/web_2_partido.png" width="24%" alt="Web: un partido">
  <img src="capturas/v1.9/web_3_jugadores.png" width="24%" alt="Web: jugadores">
  <img src="capturas/v1.9/web_4_ficha_jugador.png" width="24%" alt="Web: ficha de jugador">
</p>

## Carpetas

- `codigo/`: código de la última versión. Proyecto Gradle con `wear` (reloj), `esfera` (esfera del partido),
  `mobile` (móvil) y `comun` (lo que comparten), más la web (`codigo/web`). `codigo/vigia` es el aviso automático de fin
  de partido para hacer la portada.
- `apk/`: los APK de cada versión, con la versión en el nombre.
- `capturas/`: maquetas y capturas de la última versión, con su `LEEME.md`.
- `diagramas/`: diagramas de flujo de la 1.5.
- `notas/`: notas de cada versión.
- [`GUIA-PORTADAS.md`](GUIA-PORTADAS.md): cómo hacer la portada de cada partido. `portadas/partidos.py` saca los datos.
- `INSTALAR.md`: cómo instalar los APK en el reloj y en el móvil.

Cada versión tiene su etiqueta y su página en **Releases**. La clave de firma (`keystore/`, `*.jks`) no se sube al
repositorio. GitHub Actions compila y pasa las pruebas en cada subida.
