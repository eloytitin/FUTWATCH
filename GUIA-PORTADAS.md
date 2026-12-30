# Cómo hacer la portada de FUTWATCH NEWS después de cada partido

Estas son las instrucciones vigentes: hay que leerlas enteras antes de cada portada. Si el dueño del proyecto da una indicación nueva, se cambia aquí.

Este repositorio es público: aquí no van fotos, caras, anécdotas ni datos personales de los jugadores. Todo eso está en la carpeta compartida del proyecto, `/mnt/project-files/goles-futsal/cronicas/` (abajo, **CRONICAS**).

## 1. Sacar los datos del partido
- Ejecutar `python3 portadas/partidos.py AAAA-MM-DD`. Lee la web de FUTWATCH y da el número de jornada, el resultado, los equipos y los goles y asistencias de cada uno, con su minuto.
- En cada gol: `t` es el equipo (B Blanco, C Color), `s` el goleador, `a` el asistente, `m` el minuto, `p` penalti y `og` autogol. Un autogol no cuenta como gol de nadie.
- El número de jornada es el orden del partido. El 21/12/2026 fue la jornada 1 y el 28/12/2026, la 2. Si aparecen partidos de prueba, no contarlos.
- No inventar nunca datos del partido.
- Los goles se pueden corregir después en la aplicación. Volver a ejecutarlo justo antes de entregar y, si algo ha cambiado, corregir los textos y las cifras de la portada.

## 2. Recoger las anécdotas
- **Empezar la portada unos 10 minutos después de acabar el partido**, para dar tiempo a contar las anécdotas. Leerlas entonces, no antes.
- Al parar el partido, el dueño del proyecto las cuenta por voz al reloj (desde la versión 1.9.9). Se leen con `python3 portadas/anecdotas.py AAAA-MM-DD`, o con la copia de `CRONICAS/anecdotas.py`. Necesita el paquete de Python `cryptography`.
- Se guardan cifradas. La clave está en la carpeta compartida del proyecto: no subir nunca al repositorio ni la clave ni el texto de las anécdotas.
- Son opcionales. «Sin anécdotas» puede querer decir que no contó ninguna o que el móvil aún no las ha subido. En ese caso, preguntarle una sola vez si pasó algo: una patada, una bronca, un fallo sonado. Suele dar el mejor titular.
- Lo que se use en la portada pasa a ser público cuando se publique.
- Suele dictarlas todas seguidas, en un solo texto: hay que interpretarlo y separarlo en anécdotas (quién, a quién, qué pasó y en qué orden). Si no queda claro dónde acaba una o de quién habla, preguntar; no rellenar huecos.
- El dictado puede traer nombres mal escritos: cotejarlos con la alineación y preguntar si hay duda.
- Una anécdota que no haya contado él no se presenta como real.
- **Porteros:** preguntar en el mismo mensaje quién fue portero y si lo fue todo el partido. Quien lo fue todo el partido lleva «portero» y los goles encajados en vez de goles y asistencias, y la broma va de su portería, no de que no marcó.
  - No repetir siempre el chiste de los goles encajados. También vale que su defensa es un desastre y lo ha dejado vendido: ahí los que quedan mal son los demás.
  - Preguntar si paró mucho. La aplicación no cuenta las paradas, así que «ha parado un montón» solo se escribe si lo dice el dueño del proyecto.

## 3. Mirar la actualidad, siempre
- Buscar las noticias del día del partido y de los días de alrededor, y abrir cada una para comprobarla. Guardar el enlace.
- Mejor deportivas. Las no deportivas, solo si son muy relevantes (por ejemplo, el ataque a Cuba o la ronda de consultas del Rey).
- **No nombrar a futbolistas ni a otras personas reales.** Se coge el titular y se pone en su lugar al jugador de FUTWATCH: «[Jugador] desconecta jugando con desconocidos mientras su futuro sigue en el aire».
- Con noticias que tienen víctimas, la broma va contra la declaración o la situación, nunca contra las víctimas.

### Fechas señaladas y temas del momento
- Mirar siempre si el partido cae en una fecha muy señalada o cerca de ella, o si hay un asunto del que habla todo el mundo. Fechas: Navidad, Nochevieja, Reyes, Carnaval, Halloween, 12 de octubre (el Pilar y la Fiesta Nacional). Asuntos: elecciones, una guerra que empieza, una gran final. Son ejemplos, no una lista cerrada.
- Si lo hay, **toda la portada lleva ese enfoque**: titular grande, noticias, escenas, ropa y algún detalle del diseño. «Algo navideño» es un aire común, no diez chistes de turrón: que cada noticia use una parte distinta del tema.
- La cabecera, los colores de los equipos y el resultado no cambian. Los adornos no tapan caras ni textos.
- Un solo tema por portada. Si coinciden dos, el más sonado.
- Elecciones: bromas con la campaña, los pactos, los sondeos y el recuento, sin tomar partido ni nombrar a políticos o partidos.
- Guerras: bromas con los comunicados, las treguas y las cumbres, nunca con las víctimas. Sin armas ni banderas en las imágenes.

## 4. Escribir los textos
- Humor de [Memedeportes](https://www.memedeportes.com/): titular seco y remate.
- **Más faltón que hasta el 30/12/2026.** Es un grupo de colegas con mucho cachondeo: el chiste tiene que picar, como en el vestuario. Señalar al culpable por su nombre, exagerar el fallo y no suavizarlo al final con un elogio.
  - Flojo: «[Jugador] desconecta jugando con desconocidos». Bien: «[Jugador], cierre de profesión, deja la puerta abierta y encima cobra entrada».
  - Flojo: «[Portero] recibe cinco goles». Bien: «[Portero] denuncia a su defensa por abandono del puesto de trabajo».
  - Se pica con el juego, la actitud, las excusas y los piques entre ellos. No con el físico, la familia, la salud ni la vida privada: la web la puede ver cualquiera. Si él cuenta algo así como anécdota, preguntarle antes de usarlo.
  - Que reciban todos, también los que ganan y el dueño del proyecto.
- Un titular grande para toda la portada, una faja con el resultado y, **para cada jugador**, un titular de noticia y un comentario corto con chiste sobre sus goles y asistencias.
- El titular grande sale de lo más sonado: una anécdota contada por él o, si no hay, cómo fue el partido (remontada, gol al final, empate tirado).
- Consultar `CRONICAS/banco-caras/perfiles-jugadores.md` (privado, no subirlo) y enfocar el chiste a cómo juega cada uno. Mandan los datos del partido; a quien no tiene perfil no se le inventa ninguno, y no se repite el mismo rasgo en todas las portadas.
- Reconstruir el marcador gol a gol antes de escribir: de ahí salen los mejores remates (quién adelantó, quién empató, cuántos minutos duró la ventaja).
- Todo mezclado con noticias de actualidad: el titular de la noticia, con el jugador en el lugar del protagonista.
- Nada de parodias de novelas: «literario» quería decir comentarios más desarrollados.
- Ejemplo: **«[Jugador] atiende en menos de tres minutos y con trato humano».** Un gol, una asistencia y un cliente que no piensa volver a llamar.

## 5. Pensar una escena para cada jugador
- Salen **todos** los que jugaron.
- La escena, la ropa y el gesto cuentan lo que hizo. No hizo nada: de vacaciones con una caipiriña. Bombardeó la portería: uniforme militar y cara solemne, tipo meme del dictador. Se llevó una patada: pierna escayolada, y quien se la dio, con pinta de asesino a sueldo.
- Escenas distintas entre sí y distintas de las de portadas anteriores.
- Sin armas, banderas, insignias reales ni marcas. Nada sexual ni humillante.

## 6. Generar las imágenes con IA
- **Siempre fotorrealista, nunca dibujo.** Cuerpo, ropa, fondo y expresión nuevos. No pegar recortes de sus fotos: solo sirven de referencia de la cara.
- Caras en `CRONICAS/banco-caras/`. La mejor de cada jugador es la primera de su lista en `indice.json`, no siempre la `_01`. Leer antes `LEEME.md`: avisa de las fotos que no sirven de referencia y de los jugadores que se llaman igual y se distinguen por el día del partido. Solo adultos. Hay una copia de respaldo privada en el Google Drive del dueño del proyecto; la que manda es la de la carpeta compartida.
- De cada jugador, elegir varias fotos (`_foto.jpg`): de cara, sin gafas de sol y con buena luz. Recortarlas a la cabeza y los hombros, con una sola persona. No poner nombres en los archivos que se suben ni en los prompts.
- Escribir antes las escenas en `CRONICAS/AAAA-MM-DD/ia-individual/escenas.md`, una por jugador, con sus fotos por orden de importancia.
- **El parecido lo juzga el dueño del proyecto**, no quien genera: enseñarle cada resultado al lado de las fotos reales.
- Mirar también manos, piernas y letras raras en el fondo. Si algo ha salido mal, recortarlo o repetir.
- Los pasos exactos de cada servicio, los cupos y los errores están en `CRONICAS/GENERAR-IMAGENES.md` (privado, no subirlo). Leerlo antes de generar.
- **Tiene que ser gratis.** No comprar saldo ni gastar unidades compradas sin su permiso. Un solo hilo gasta los cupos.

**Mejor parecido: Krea con Muse Image 2** (`meta/muse-image-2-edit`)
- En la jornada 2 el dueño del proyecto dio por buenas las diez caras. Hasta tres fotos por jugador, de unos 800 px. Cada imagen gasta unas 7,4 unidades.
- Krea anuncia 100 unidades gratis al día, pero **el 30/12/2026 no se habían renovado** (0 a las 09:15). No contar con ellas: mirar el saldo gratis antes de empezar.
- Prompt: *Create a new photorealistic editorial press photograph of the same man shown in all the reference images. [escena, ropa, gesto], looking at the camera. Keep his exact face from the reference photos: [pelo, barba, forma de la cara]. Clearly recognizable, same age, natural skin, no beautifying. Vertical 2:3 portrait, medium shot, head large and centred with some space above the hair, face well lit, realistic hands. No text, no letters, no logos, no flags.*
- La foto del protagonista, de cuerpo entero o casi, porque va grande.

**Gratis: Hugging Face con FLUX.1 Kontext** (conector de Hugging Face, `mcp-tools/FLUX.1-Kontext-Dev`)
- Unas 6 imágenes al día. Con ella se hicieron tres de las cuatro fotos de dos personas del 21/12/2026; la principal salió mejor con Cloudflare.
- Para dos personas se sube una sola imagen con las dos caras de frente, una al lado de la otra, y se pide *Place both men together in one single photo… keep both men's exact faces*.
- La cara y el gesto salen casi iguales que en la foto: elegirla con el gesto que se quiera.
- Dar después otra pasada para quitar logotipos. Mirar los balones, que pueden salir ovalados, y las letras de los papeles.

**Reserva gratis: Cloudflare** (FLUX.2 Klein 9B)
- Se parece menos, pero es gratis: unas 13 imágenes al día. Al agotarse sale el error 4006 y no cobra. Su documentación dice que se renueva a la 01:00, pero el 30/12/2026 seguía agotado a las 09:15 y ya funcionaba a las 12:22: contar unas 24 horas desde el último uso.
- Hasta cuatro fotos, de menos de 512 px por lado. Crear antes `/tmp/cf` y generar de una en una con `CRONICAS/pruebas-ia/comparativa-servicios/cloudflare/generar.sh <salida.jpg> <semilla> "<prompt>" <fotos>`. Da imágenes de 896 × 1120.
- Dos personas en una foto: dos fotos de cada una, decir qué imágenes son de quién, describir los rasgos de los dos y pedir sonrisa con la boca cerrada; con la sonrisa abierta se pierde el parecido.
- Lo que más mejora el parecido es tener una foto de frente con la cara grande.
- La dirección del programa es secreta y está al lado del script. **No escribirla nunca en este repositorio.**
- Error 3030: el filtro ha bloqueado esa combinación. Cambiar de escena, no insistir con la misma.

Descartado: el primer modelo que se probó en Krea (FLUX.2 Klein; las caras no se parecían).

## 7. Montar la portada
- Tiene que parecer **la portada de un diario deportivo de quiosco**, no un cartel: papel blanco, texto negro, foto principal grande y noticias de distinto tamaño en columnas.
- **La distribución cambia en cada portada**, como en los diarios deportivos de verdad: nunca igual que la anterior. Antes de montar, mirar las últimas portadas y elegir otra. Se mantienen la cabecera, las letras, los colores y el pie; cambian el sitio y el tamaño de la foto principal, del titular, del marcador y de las demás noticias.
  - **A, columna** (28/12/2026): titular en una línea sobre papel blanco, foto principal a dos tercios, columna a la derecha y faldón con cinco columnas. `CRONICAS/2026-12-28/plantilla-diario-deportivo-v3/`.
  - **B, póster** (21/12/2026): avances encima de la cabecera, foto principal de borde a borde con el marcador y el titular encima, dos noticias medianas y cuatro con el texto sobre la foto. `CRONICAS/2026-12-21/plantilla-poster/`.
  - **C, dúos** (21/12/2026): foto principal con dos protagonistas, con el marcador arriba en el centro y el titular encima; debajo, tres noticias de dos con titular compartido y dos noticias sueltas. `CRONICAS/2026-12-21/plantilla-duos-juntos/`, con los dos en la misma escena, o `plantilla-duos/`, con dos fotos partidas en diagonal.
  - Las seis siguientes las aprobó el dueño del proyecto en maqueta el 30/12/2026. Están en `CRONICAS/maquetas-distribuciones/v2-con-fondos/`, y su código, en `CRONICAS/maquetas-distribuciones/plantilla/gen.py` (cada una en su bloque; se cambian los textos `T`, los encuadres `F`, los goles `G` y el marcador, y después `node render.js`).
  - **D, titular gigante**: titular de tres líneas que ocupa media página, foto debajo y columna de noticias a la izquierda. Para un día con una frase redonda.
  - **E, duelo**: dos jugadores cara a cara con sus números en el centro, y cada equipo en su columna. Para piques.
  - **F, mosaico**: todo fotos con el texto encima, más grandes cuanto más hizo cada uno. Que el texto no tape ninguna cara.
  - **G, minuto a minuto**: columna negra a la izquierda con todos los goles y el marcador de cada momento. Para partidos locos o remontadas.
  - **H, cara y cruz**: media página para cada equipo, con su color de fondo y su titular. Para goleadas.
  - **I, silueta**: el protagonista recortado sobre un fondo de color, tapando un poco el titular sin que deje de leerse. Para una actuación enorme.
  - No es una lista cerrada: lo que cuenta es lo que pide el partido. Anotar aquí cada distribución nueva.
- **Deben verse bien todos los jugadores del partido.** Contarlos antes de entregar. Nadie se queda en una foto diminuta encima de la cabecera: así parece que falta gente.
- **Noticias de dos:** se pueden juntar dos jugadores en un montaje con un titular compartido, y así las fotos son más grandes. Juntar a quienes tengan algo en común en los datos (pase y gol, un gol cada uno, un pique). Mejor los dos en una misma escena; si las caras no salen parecidas, dos fotos partidas en diagonal con una raya blanca. Debajo, el punto, el nombre y los números de cada uno.
- Página larga, más estrecha que un DIN A4: 1080 px de ancho y unos 1800 de alto, a doble resolución. Rojo `#D90429`, amarillo `#FFD400`, negro y los colores de equipo de la aplicación: blanco `#F5F5F5` para Blanco y naranja `#F57C00` para Color. Letras Anton y Barlow Condensed.
- Cabecera roja a todo el ancho con **FUTWATCH NEWS** y el **icono de la aplicación** (`codigo/web/public/icon.svg`), no otro balón. Debajo, `EDICIÓN DD/MM/AAAA`, `JORNADA N` y la duración.
- **Márgenes regulares en la cabecera:** 22 px por arriba, por abajo, a los dos lados y entre las letras y el balón, que mide lo mismo de alto que las letras. Se miden desde el borde de la letra, no desde su caja. Las plantillas `plantilla-diario-deportivo-v3/` y `plantilla-duos-juntos/` ya lo calculan solas; copiar de ahí la cabecera, no de las demás. Comprobarlo en la imagen final.
- **Resultado muy destacado en la parte de arriba**, cada mitad con el color de su equipo y las palabras «Ganadores» y «Perdedores». En un empate, «Sin ganadores» y «Sin perdedores».
- Titular enorme, foto principal con su pie y noticias de tamaños distintos para los demás, según lo que hizo cada uno.
- **Fondo en algunas noticias**, para que la portada tenga ritmo y no parezca un tablón de anuncios. Solo en dos a cuatro, las que se quieran resaltar; si lo llevan todas, no destaca ninguna. El resto va sin fondo.
  - Oscuro: gris `#383838`, nombre y números en amarillo, titular y texto en blanco. Para la más fuerte.
  - Claro: gris `#ECEEF4`, nombre y números en rojo, titular y texto en negro. Si la página ya es gris, blanco.
  - Repartirlos por la página, no juntos. El punto del equipo se mantiene. Ejemplos en `CRONICAS/maquetas-distribuciones/v2-con-fondos/`.
- **El equipo de cada jugador se marca con un punto pequeño junto a su nombre**, blanco o naranja. Nada de cuadros ni etiquetas sobre las fotos: resaltan demasiado.
- Los textos se ponen al montar, no con la IA, para que no salgan con faltas.
- Pie: `PARODIA. Goles, asistencias y minutos de FUTWATCH; las bromas son inventadas. Imágenes generadas con IA.`
- Para partir de una plantilla, copiar su carpeta entera, cambiar las fotos de `f/` y, en `generar_html.py`, los textos, el marcador, los encuadres (`P`) y los jugadores de Color (`COLOR`). Después, `python3 generar_html.py` y `node render.js <ruta completa de portada.html> <salida.jpg>`. Están hechas para diez jugadores: con otro número hay que rehacer las columnas.
- Si la lesión u otro detalle sale en el lado contrario, voltear la foto y decirlo al entregar.

## 8. Revisar y entregar
- Comprobar resultado, minutos, goles, asistencias, nombres, tildes, textos cortados y caras tapadas.
- Guardar en `CRONICAS/AAAA-MM-DD/portada-AAAA-MM-DD.jpg`, con la plantilla al lado, y mandársela al dueño del proyecto. Si ya existe una con ese nombre, no pisarla.
- No publicarla en la web hasta que él la dé por buena.
- Excepción: las portadas automáticas, las que empiezan solas al acabar el partido (`codigo/vigia`), se publican sin esperar. Así lo eligió él el 29/12/2026. Por eso hay que repasarlas con más cuidado, dejar fuera lo dudoso y no publicar una cara que claramente no se parece. Después se le manda el enlace.

### Publicarla en la web, sin ordenador
La web se publica desde GitHub, en el repositorio privado `eloytitin/futwatch-portadas`: con cada cambio en su rama `main` coge el código de la rama `main` de este repositorio y las portadas de allí. No hay ninguna clave que poner. Las imágenes van solo al privado, nunca a este, que es público y llevan caras de personas reales.

Con los dos repositorios clonados uno al lado del otro y al día (si el privado no está en la sesión, se añade con permiso para subir cambios):

```bash
W=futwatch/codigo/web/public/portadas; P=futwatch-portadas/portadas
rm -f $W/*.jpg && cp $P/indice.json $W/                            # el índice bueno es el del privado
python3 futwatch/codigo/web/herramientas/portada.py ID IMAGEN      # necesita Pillow
rm -f $P/ID-v*.jpg && cp $W/ID-v*.jpg $W/indice.json $P/
cd futwatch-portadas && git add -A && git commit -m "Portada del DD de MES" && git push origin main
```

`ID` es el número de la dirección del partido (`/partido/ID`). Si el partido ya tenía portada, se sustituye.

**Comprobar que ha salido**: la ejecución de «Publicar la web» de ese cambio, en la pestaña Actions del privado, tarda un par de minutos y tiene que acabar bien. Ella misma compara cada imagen con la de la web y abre las páginas. Con la API: `gh api 'repos/eloytitin/futwatch-portadas/actions/runs?per_page=1'`, y mirar `conclusion`. Si falla, la web puede seguir como estaba: leer el registro y no decir que está publicada.
