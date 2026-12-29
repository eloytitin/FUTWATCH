# Vigía de partidos

Hace que la portada empiece sola unos 10 minutos después de acabar un partido, sin ningún ordenador encendido.

1. `futwatch-vigia`, un programa en Cloudflare (plan gratis), mira cada 2 minutos si ha terminado algún partido. Lee los
   partidos públicos de la web; no gasta uso de Claude.
2. Cuando han pasado 10 minutos desde el final, llama una sola vez a la tarea programada «Portada del partido» de Claude.
   Si falla, lo reintenta durante un día. Si el móvil sube el partido más tarde, avisa en cuanto aparece.
3. La tarea abre un hilo en el proyecto y hace la portada con `GUIA-PORTADAS.md`.

No avisa de los partidos de menos de 15 minutos (pruebas) ni de los que acabaron antes de instalarlo.

- Ajustes del programa en Cloudflare: `FIRE_URL` (dirección de la tarea), `FIRE_TOKEN` (su clave, como secreto; nunca en
  este repositorio) y `DESDE`. Usa un Durable Object, `Vigia`, para recordar qué partidos ya se han avisado.
- Estado: la dirección pública del programa enseña cuándo miró por última vez, si la clave es `correcta` y qué partidos ha
  avisado.
- Prueba: `node prueba.mjs`, desde esta carpeta. Lee los partidos reales y simula el aviso.
- Para pararlo: quitar el horario del programa en Cloudflare o pausar la tarea en Claude.
