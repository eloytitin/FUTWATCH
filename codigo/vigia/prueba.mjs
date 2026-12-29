// node prueba.mjs — usa los partidos reales de la web (solo lectura) y un aviso simulado.
import assert from "node:assert/strict";
import { mirar } from "./mirar.js";
const MIN = 60000, FIN = 1798480769391, ID = "1798477398994";   // partido del 28/12/2026
const memoria = () => { const m = new Map(); return { get: async (k) => m.get(k), put: async (k, v) => void m.set(k, v) }; };
const env = { FIRE_URL: "https://aviso.test/fire", FIRE_TOKEN: "x", DESDE: "0" };
let avisos, respuesta;
let pruebas = 0;
const pedir = async (u, o) => {
  if (u !== env.FIRE_URL) return fetch(u, o);
  const { text } = JSON.parse(o.body);
  if (text.length > 65536) { pruebas++; return new Response("", { status: o.headers.Authorization === "Bearer x" ? 400 : 401 }); }
  avisos.push(text);
  return respuesta();
};
const bien = () => new Response("{}"), mal = () => new Response("", { status: 503 });
const que = (e) => e.partidos.find((p) => p.id === ID)?.que;

avisos = []; respuesta = bien; let m = memoria();
assert.equal(que(await mirar(env, m, FIN + 9 * MIN, pedir)), "esperando 10 minutos");
assert.equal(que(await mirar(env, m, FIN + 10 * MIN, pedir)), "avisado ahora");
assert.match(que(await mirar(env, m, FIN + 12 * MIN, pedir)), /^avisado /);
assert.deepEqual(avisos, [`Partido terminado. Día: 2026-12-28. Id: ${ID}. Resultado: Blanco 6 - Color 10.`]);

avisos = []; respuesta = mal; m = memoria();
assert.equal(que(await mirar(env, m, FIN + 10 * MIN, pedir)), "fallo al avisar: HTTP 503");
assert.match(que(await mirar(env, m, FIN + 11 * MIN, pedir)), /^reintento/);
respuesta = bien;
assert.equal(que(await mirar(env, m, FIN + 12 * MIN, pedir)), "avisado ahora");
assert.equal(avisos.length, 2);

avisos = []; m = memoria();
assert.equal(que(await mirar({ ...env, DESDE: String(FIN + 1) }, m, FIN + 20 * MIN, pedir)), "anterior al vigía");
assert.equal(que(await mirar({ DESDE: "0" }, m, FIN + 20 * MIN, pedir)), "falta la clave");
assert.equal(que(await mirar(env, m, FIN + 25 * 60 * MIN, pedir)), undefined);
assert.equal(avisos.length, 0);

pruebas = 0; m = memoria();
assert.equal((await mirar(env, m, FIN, pedir)).clave, "correcta");
assert.equal((await mirar(env, m, FIN + 90 * MIN, pedir)).clave, "correcta");
assert.equal(pruebas, 1);
assert.equal((await mirar({ ...env, FIRE_TOKEN: "mala" }, memoria(), FIN, pedir)).clave, "HTTP 401");
console.log("Todo bien");
