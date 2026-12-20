package es.futsal.goles;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.google.android.gms.wearable.PutDataMapRequest;
import com.google.android.gms.wearable.Wearable;
import org.json.JSONArray;
import org.json.JSONObject;

/** Publica el estado del partido (equipos y goles) para que la app del móvil haga el resumen. */
final class Sync {
    static final String PATH = "/partido";
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Runnable pending;

    /** Agrupa cambios seguidos (p. ej. al cargar un equipo entero) en un solo envío. */
    static void push(Context c) {
        Context app = c.getApplicationContext();
        if (pending != null) H.removeCallbacks(pending);
        pending = () -> send(app);
        H.postDelayed(pending, 500);
    }

    private static void send(Context c) {
        try {
            Store s = new Store(c, false);
            JSONObject o = new JSONObject();
            o.put("start", s.start());
            o.put("b", new JSONArray(s.team(Store.BLANCO)));
            o.put("c", new JSONArray(s.team(Store.COLOR)));
            o.put("goals", s.goals());
            PutDataMapRequest req = PutDataMapRequest.create(PATH);
            req.getDataMap().putString("json", o.toString());
            req.getDataMap().putLong("t", System.currentTimeMillis());
            Wearable.getDataClient(c).putDataItem(req.asPutDataRequest().setUrgent());
        } catch (Exception ignored) { }
    }
}
