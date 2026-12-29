package es.futsal.goles;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;

/** Anécdotas que se cuentan al reloj al finalizar un partido. En el móvil se leen tal cual; a la web van cifradas. */
final class Anecdotes {
    static final String PATH = "/anecdotas/";

    private Anecdotes() { }

    private static SharedPreferences p(Context c) { return c.getSharedPreferences("anecdotas", Context.MODE_PRIVATE); }

    /** Guarda las del partido id si son más nuevas que las que hay. */
    static void save(Context c, String id, long t, String json) {
        if (History.deleted(c, id) || p(c).getLong("t_" + id, -1) >= t) return;
        p(c).edit().putString("a_" + id, json).putLong("t_" + id, t).apply();
    }

    static List<String> list(Context c, String id) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p(c).getString("a_" + id, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        } catch (Exception ignored) { }
        return out;
    }

    static boolean pending(Context c, String id) {
        return p(c).getLong("t_" + id, -1) > p(c).getLong("up_" + id, -1);
    }

    static void delete(Context c, String id) {
        p(c).edit().remove("a_" + id).remove("t_" + id).remove("up_" + id).apply();
    }

    /** Sube cifradas las de un partido que ya esté en la web. Si no hay nada pendiente no hace nada. */
    static void upload(Context c, Cloud cloud, String id) throws Exception {
        if (!pending(c, id)) return;
        long t = p(c).getLong("t_" + id, -1);
        List<String> l = list(c, id);
        cloud.uploadAnecdotes(id, l.isEmpty() ? null : Sealed.seal(new JSONArray(l).toString(), id));
        p(c).edit().putLong("up_" + id, t).apply();
    }
}
