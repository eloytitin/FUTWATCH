package es.futsal.goles;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

/** Copia en el móvil de los partidos finalizados en el reloj (para la pestaña Historial, sin internet). */
final class History {
    static final Locale ES = Locale.forLanguageTag("es-ES");

    private History() { }

    private static SharedPreferences p(Context c) { return c.getSharedPreferences("historial", Context.MODE_PRIVATE); }

    /** Guarda o sustituye un partido (id = hora de inicio, como en el reloj y en la web). */
    static void save(Context c, String id, long version, String json) {
        SharedPreferences p = p(c);
        if (deleted(c, id)) return;                       // borrado en el móvil: no vuelve aunque el reloj lo mande
        if (p.getLong("v_" + id, -1) > version) return;
        p.edit().putString("m_" + id, json).putLong("v_" + id, version).apply();
    }

    static long version(Context c, String id) { return p(c).getLong("v_" + id, -1); }

    /** Borra un partido del móvil y lo recuerda, para que no vuelva a entrar desde el reloj. */
    static void delete(Context c, String id) {
        p(c).edit().remove("m_" + id).remove("v_" + id).putBoolean("x_" + id, true).apply();
        Anecdotes.delete(c, id);
    }

    /** Quita la marca de borrado (el partido se ha vuelto a guardar en la web). */
    static void restore(Context c, String id) { p(c).edit().remove("x_" + id).apply(); }

    /** Manda al reloj la lista de borrados, para que su calendario no los enseñe. */
    static void publishDeleted(Context c) {
        try {
            com.google.android.gms.wearable.PutDataMapRequest req =
                    com.google.android.gms.wearable.PutDataMapRequest.create("/borrados");
            req.getDataMap().putString("ids", new org.json.JSONArray(deletedIds(c)).toString());
            com.google.android.gms.wearable.Wearable.getDataClient(c.getApplicationContext())
                    .putDataItem(req.asPutDataRequest().setUrgent());
        } catch (Exception ignored) { }
    }

    static boolean deleted(Context c, String id) { return p(c).getBoolean("x_" + id, false); }

    /** Ids borrados (se mandan al reloj para que tampoco salgan en su calendario). */
    static List<String> deletedIds(Context c) {
        List<String> out = new ArrayList<>();
        for (String k : p(c).getAll().keySet()) if (k.startsWith("x_")) out.add(k.substring(2));
        return out;
    }

    /** Partidos guardados, del más reciente al más antiguo. Cada uno lleva su "id" y "version". */
    static List<JSONObject> list(Context c) {
        List<JSONObject> out = new ArrayList<>();
        SharedPreferences p = p(c);
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            if (!e.getKey().startsWith("m_")) continue;
            try {
                String id = e.getKey().substring(2);
                JSONObject o = Names.canonicalMatch(new JSONObject((String) e.getValue()));
                o.put("id", id);
                o.put("version", p.getLong("v_" + id, 0));
                out.add(o);
            } catch (Exception ignored) { }
        }
        out.sort((a, b) -> Long.compare(b.optLong("start"), a.optLong("start")));
        return out;
    }

    /**
     * Manda al reloj la lista de partidos del móvil (/calendario), para su Calendario. Así el reloj ve también los
     * partidos que no tenga él (por ejemplo, si se reinstaló la app del reloj). Un dato del Data Layer admite
     * unos 100 KB: si no caben todos, van los más recientes.
     */
    static void publish(Context c) {
        try {
            org.json.JSONArray all = new org.json.JSONArray();
            int size = 0;
            for (JSONObject m : list(c)) {
                String js = m.toString();
                if (size + js.length() > 90_000) break;
                size += js.length();
                all.put(m);
            }
            com.google.android.gms.wearable.PutDataMapRequest req =
                    com.google.android.gms.wearable.PutDataMapRequest.create("/calendario");
            req.getDataMap().putString("json", all.toString());
            com.google.android.gms.wearable.Wearable.getDataClient(c.getApplicationContext())
                    .putDataItem(req.asPutDataRequest().setUrgent());
        } catch (Exception ignored) { }
    }

    /** "Domingo 20 de diciembre de 2026" */
    static String day(long ms) {
        String s = new SimpleDateFormat("EEEE d 'de' MMMM 'de' yyyy", ES).format(new Date(ms));
        return s.substring(0, 1).toUpperCase(ES) + s.substring(1);
    }

    static String time(long ms) { return new SimpleDateFormat("HH:mm", ES).format(new Date(ms)); }
}
