package es.futsal.goles;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.google.android.gms.wearable.PutDataMapRequest;
import com.google.android.gms.wearable.Wearable;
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
            JSONObject o = s.matchJson();
            o.put("finished", s.finished());
            PutDataMapRequest req = PutDataMapRequest.create(PATH);
            req.getDataMap().putString("json", o.toString());
            req.getDataMap().putLong("t", System.currentTimeMillis());
            Wearable.getDataClient(c).putDataItem(req.asPutDataRequest().setUrgent());
        } catch (Exception ignored) { }
        ScoreComplication.refresh(c);
        ScoreTile.refresh(c);
        MatchStatus.update(c);
    }

    /** Guarda el partido terminado en el historial del móvil (se entrega aunque el móvil esté lejos ahora). */
    static void saveMatch(Context c, JSONObject match) {
        PutDataMapRequest req = PutDataMapRequest.create("/historial/" + match.optLong("start"));
        req.getDataMap().putString("json", match.toString());
        req.getDataMap().putLong("t", System.currentTimeMillis());
        Wearable.getDataClient(c.getApplicationContext()).putDataItem(req.asPutDataRequest().setUrgent());
    }
}
