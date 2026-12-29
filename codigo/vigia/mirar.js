const MIN = 60000, ESPERA = 10 * MIN, DIA = 24 * 60 * MIN;
const DURACION_MINIMA = 15 * MIN;   // más corto: una prueba, no un partido
const FIRESTORE = "https://firestore.googleapis.com/v1/projects/futwatch-b53a8/databases/(default)/documents:runQuery";

/** Partidos que acabaron en las últimas 24 horas. Los que llegan tarde a la web (móvil sin internet) también entran. */
async function acabados(ahora, pedir) {
  const r = await pedir(FIRESTORE, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ structuredQuery: {
      from: [{ collectionId: "partidos" }],
      select: { fields: ["start", "end", "blanco", "color"].map((fieldPath) => ({ fieldPath })) },
      where: { fieldFilter: { field: { fieldPath: "end" }, op: "GREATER_THAN", value: { integerValue: String(ahora - DIA) } } },
    } }),
  });
  if (!r.ok) throw new Error("Firestore " + r.status);
  return (await r.json()).filter((x) => x.document).map(({ document: d }) => ({
    id: d.name.split("/").pop(),
    start: Number(d.fields.start?.integerValue ?? 0),
    end: Number(d.fields.end?.integerValue ?? 0),
    marcador: `Blanco ${d.fields.blanco?.integerValue} - Color ${d.fields.color?.integerValue}`,
  }));
}

export async function mirar(env, memoria, ahora, pedir) {
  const estado = { mirado: new Date(ahora).toISOString(), configurado: Boolean(env.FIRE_URL && env.FIRE_TOKEN), partidos: [] };
  try {
    for (const p of await acabados(ahora, pedir)) {
      const nota = (que) => estado.partidos.push({ id: p.id, que });
      if (p.end < Number(env.DESDE ?? 0)) { nota("anterior al vigía"); continue; }
      if (p.end - p.start < DURACION_MINIMA) { nota("demasiado corto"); continue; }
      if (ahora - p.end < ESPERA) { nota("esperando 10 minutos"); continue; }
      const a = (await memoria.get("aviso:" + p.id)) ?? { intentos: 0, proximo: 0 };
      if (a.hecho) { nota("avisado " + a.hecho); continue; }
      if (!estado.configurado) { nota("falta la clave"); continue; }
      if (ahora < a.proximo) { nota("reintento pendiente: " + a.error); continue; }

      const dia = new Intl.DateTimeFormat("en-CA", { timeZone: "Europe/Madrid" }).format(p.start);
      let error;
      try {
        const r = await pedir(env.FIRE_URL, {
          method: "POST",
          headers: { Authorization: "Bearer " + env.FIRE_TOKEN, "anthropic-version": "2026-10-21", "Content-Type": "application/json" },
          body: JSON.stringify({ text: `Partido terminado. Día: ${dia}. Id: ${p.id}. Resultado: ${p.marcador}.` }),
        });
        if (!r.ok) error = "HTTP " + r.status;
      } catch { error = "sin conexión"; }
      if (error) {
        const intentos = a.intentos + 1;
        await memoria.put("aviso:" + p.id, { intentos, error, proximo: ahora + Math.min(60, 2 ** intentos) * MIN });
        nota("fallo al avisar: " + error);
      } else {
        await memoria.put("aviso:" + p.id, { hecho: new Date(ahora).toISOString() });
        nota("avisado ahora");
      }
    }
  } catch (e) { estado.error = String(e.message ?? e); }
  await memoria.put("estado", estado);
  return estado;
}
