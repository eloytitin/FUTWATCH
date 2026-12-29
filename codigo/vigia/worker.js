/**
 * Vigía de partidos: avisa a Claude cuando hace 10 minutos que ha acabado un partido, para que haga la portada.
 *
 * Es un programa de Cloudflare (plan gratis) que se despierta cada 2 minutos y lee los partidos de la web, que son
 * públicos. No usa Claude hasta que hay un partido terminado. Cada partido se avisa una sola vez: lo recuerda un
 * Durable Object. Si el aviso falla, lo reintenta cada vez más espaciado durante un día.
 *
 * Ajustes en Cloudflare, nunca aquí: FIRE_URL y FIRE_TOKEN (dirección y clave de la tarea programada de Claude) y
 * DESDE (milisegundos; los partidos acabados antes no se avisan).
 */
import { DurableObject } from "cloudflare:workers";
import { mirar } from "./mirar.js";

export class Vigia extends DurableObject {
  revisar() { return mirar(this.env, this.ctx.storage, Date.now(), fetch); }
  estado() { return this.ctx.storage.get("estado"); }
}

const vigia = (env) => env.VIGIA.get(env.VIGIA.idFromName("unico"));

export default {
  async scheduled(evento, env) {
    const { error } = await vigia(env).revisar();
    if (error) throw new Error(error);   // así sale como fallo en Cloudflare
  },
  // Solo para comprobar que funciona: cuándo miró por última vez y qué pasó. Sin claves ni anécdotas.
  async fetch(peticion, env) { return Response.json(await vigia(env).estado() ?? { nota: "aún no ha mirado" }); },
};
