# Cómo hacer la portada de FUTWATCH NEWS después de cada partido

Estas son las instrucciones vigentes: hay que leerlas enteras antes de cada portada. Si el dueño del proyecto da una indicación nueva, se cambia aquí.

Este repositorio es público: aquí no van fotos, caras, anécdotas ni datos personales de los jugadores. Todo eso está en la carpeta compartida del proyecto, `/mnt/project-files/goles-futsal/cronicas/` (abajo, **CRONICAS**).

## 1. Sacar los datos del partido
- Ejecutar `python3 portadas/partidos.py AAAA-MM-DD`. Lee la web de FUTWATCH y da el número de jornada, el resultado, los equipos y los goles y asistencias de cada uno, con su minuto.
- En cada gol: `t` es el equipo (B Blanco, C Color), `s` el goleador, `a` el asistente, `m` el minuto, `p` penalti y `og` autogol. Un autogol no cuenta como gol de nadie.
- El número de jornada es el orden del partido. El 28/12/2026 fue la jornada 2. Si aparecen partidos de prueba, no contarlos.
- No inventar nunca datos del partido.

## 2. Recoger las anécdotas
- Al parar el partido, el dueño del proyecto las cuenta por voz al reloj (desde la versión 1.9.9). Se leen con `python3 portadas/anecdotas.py AAAA-MM-DD`, o con la copia de `CRONICAS/anecdotas.py`. Necesita el paquete de Python `cryptography`.
- Se guardan cifradas. La clave está en la carpeta compartida del proyecto: no subir nunca al repositorio ni la clave ni el texto de las anécdotas.
- Son opcionales. «Sin anécdotas» puede querer decir que no contó ninguna o que el móvil aún no las ha subido. En ese caso, preguntarle una sola vez si pasó algo: una patada, una bronca, un fallo sonado. Suele dar el mejor titular.
- Lo que se use en la portada pasa a ser público cuando se publique.
- Suele dictarlas todas seguidas, en un solo texto: hay que interpretarlo y separarlo en anécdotas (quién, a quién, qué pasó y en qué orden). Si no queda claro dónde acaba una o de quién habla, preguntar; no rellenar huecos.
- El dictado puede traer nombres mal escritos: cotejarlos con la alineación y preguntar si hay duda.
- Una anécdota que no haya contado él no se presenta como real.

## 3. Mirar la actualidad, siempre
- Buscar las noticias del día del partido y de los días de alrededor, y abrir cada una para comprobarla. Guardar el enlace.
- Mejor deportivas. Las no deportivas, solo si son muy relevantes (por ejemplo, el ataque a Cuba o la ronda de consultas del Rey).
- **No nombrar a futbolistas ni a otras personas reales.** Se coge el titular y se pone en su lugar al jugador de FUTWATCH: «[Jugador] desconecta jugando con desconocidos mientras su futuro sigue en el aire».
- Con noticias que tienen víctimas, la broma va contra la declaración o la situación, nunca contra las víctimas.

## 4. Escribir los textos
- Humor de [Memedeportes](https://www.memedeportes.com/): titular seco y remate. Faltón, pero sobre el juego y la actitud.
- Un titular grande para toda la portada, una faja con el resultado y, **para cada jugador**, un titular de noticia y un comentario algo desarrollado con chiste sobre sus goles y asistencias.
- Nada de parodias de novelas: «literario» quería decir comentarios más desarrollados.
- Ejemplo: **«[Jugador] atiende en menos de tres minutos y con trato humano».** Un gol, una asistencia y un cliente que no piensa volver a llamar.

## 5. Pensar una escena para cada jugador
- Salen **todos** los que jugaron.
- La escena, la ropa y el gesto cuentan lo que hizo. No hizo nada: de vacaciones con una caipiriña. Bombardeó la portería: uniforme militar y cara solemne, tipo meme del dictador. Se llevó una patada: pierna escayolada, y quien se la dio, con pinta de asesino a sueldo.
- Escenas distintas entre sí y distintas de las de portadas anteriores.
- Sin armas, banderas, insignias reales ni marcas. Nada sexual ni humillante.

## 6. Generar las imágenes con IA
- **Siempre fotorrealista, nunca dibujo.** Cuerpo, ropa, fondo y expresión nuevos. No pegar recortes de sus fotos: solo sirven de referencia de la cara.
- Caras en `CRONICAS/banco-caras/<nombre>/` (`_01` es la mejor; ver `LEEME.md`). Solo adultos.
- Preparar una imagen 4:5 por jugador, sin fondo y con una sola persona. Ejemplos en `CRONICAS/2026-12-28/ia-individual/entradas/`. No poner nombres en los archivos que se suben ni en los prompts.
- Subir la imagen: `curl -F files=@foto.jpg https://linoyts-qwen-image-edit-2511-fast.hf.space/gradio_api/upload`. La dirección es ese dominio más `/gradio_api/file=` y la ruta que devuelve.
- Generar con la herramienta `dynamic_space` de Hugging Face: `invoke`, espacio `mcp-tools/FLUX.1-Kontext-Dev`, con `input_image`, `prompt`, `seed` 11, `randomize_seed` false, `guidance_scale` 2.5 y `steps` 28. De una en una.
- Tener el visto bueno del dueño del proyecto para subir a esas webs la cara de cada jugador. Ya lo dio para la jornada 2.
- Prompt base: *Photorealistic press photo of the same man, keep his exact facial features, recognizable. Generate a complete natural body, new clothes and a new background. [escena y gesto]. Three-quarter shot, realistic hands and proportions, cinematic light. No text, no logos, no weapons, no real flags or insignia.*
- **Cupo gratis:** en la primera prueba dio unas 4 imágenes al día y tardó unas 24 horas en volver. Diez jugadores son unas tres tandas, así que conviene empezar en cuanto acabe el partido. Tiene que ser gratis. Un solo hilo gasta el cupo.
- Comparar cada cara con el banco. Si no se parece, repetir. Al entregar, decir cuáles no han quedado bien.

## 7. Montar la portada
- Vertical 4:5, 1080 × 1350 a doble resolución. Negro, blanco, amarillo `#FFD400` y rojo `#D90429`. Letras Anton y Barlow Condensed.
- Cabecera **FUTWATCH NEWS** con el balón, `JORNADA N` y `EDICIÓN DD/MM/AAAA`.
- Titular enorme, foto principal, faja amarilla, etiqueta con el nombre de cada jugador y sus comentarios.
- Los textos se ponen encima al montar, no con la IA, para que no salgan con faltas.
- Pie: `PARODIA. Goles, asistencias y minutos de FUTWATCH; las bromas son inventadas. Imágenes con IA.`
- Base editable: `CRONICAS/2026-12-28/plantilla-don-quietote-grupo/portada.html` y `node render.js <ruta de portada.html> <salida.jpg>`. Es provisional: cuando se apruebe la portada de la jornada 2, usar esa.

## 8. Revisar y entregar
- Comprobar resultado, minutos, goles, asistencias, nombres, tildes, textos cortados y caras tapadas.
- Guardar en `CRONICAS/AAAA-MM-DD/portada-AAAA-MM-DD.jpg`, con la plantilla al lado, y mandársela al dueño del proyecto. Si ya existe una con ese nombre, no pisarla.
- No publicarla en la web hasta que él la dé por buena.
