package es.futsal.goles;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.android.gms.wearable.PutDataMapRequest;
import com.google.android.gms.wearable.Wearable;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

/**
 * Anécdotas de cada partido, ya en texto (id = hora de inicio, como en el historial). Van aparte de los datos del
 * partido a propósito: esos se publican en la web y las anécdotas no deben leerse allí. El móvil las cifra al subirlas.
 */
final class Anecdotes {
    static final String PATH = "/anecdotas/";
    private final SharedPreferences p;
    private final Context ctx;
    private final String id;

    Anecdotes(Context c, long matchStart) {
        ctx = c.getApplicationContext();
        id = String.valueOf(matchStart);
        p = c.getSharedPreferences("anecdotas", Context.MODE_PRIVATE);
    }

    List<String> list() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString(id, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        } catch (JSONException ignored) { }
        return out;
    }

    void add(String text) {
        List<String> l = list();
        l.add(text.trim());
        put(l);
    }

    /** Sigue contando la última (el dictado se corta al hacer una pausa). */
    void append(String text) {
        List<String> l = list();
        if (l.isEmpty()) { add(text); return; }
        int last = l.size() - 1;
        l.set(last, l.get(last) + " " + text.trim());
        put(l);
    }

    void replaceLast(String text) {
        List<String> l = list();
        if (!l.isEmpty()) l.remove(l.size() - 1);
        l.add(text.trim());
        put(l);
    }

    void remove(int i) {
        List<String> l = list();
        if (i < 0 || i >= l.size()) return;
        l.remove(i);
        put(l);
    }

    private void put(List<String> l) {
        String json = new JSONArray(l).toString();
        p.edit().putString(id, json).apply();
        send(json);
    }

    /** Las manda al móvil (se entregan aunque ahora esté lejos). */
    private void send(String json) {
        try {
            PutDataMapRequest req = PutDataMapRequest.create(PATH + id);
            req.getDataMap().putString("json", json);
            req.getDataMap().putLong("t", System.currentTimeMillis());
            Wearable.getDataClient(ctx).putDataItem(req.asPutDataRequest().setUrgent());
        } catch (Exception ignored) { }
    }
}
