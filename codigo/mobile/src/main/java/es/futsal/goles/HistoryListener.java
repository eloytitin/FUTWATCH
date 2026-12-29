package es.futsal.goles;

import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.wearable.DataEvent;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.DataItem;
import com.google.android.gms.wearable.DataItemBuffer;
import com.google.android.gms.wearable.DataMap;
import com.google.android.gms.wearable.DataMapItem;
import com.google.android.gms.wearable.Wearable;
import com.google.android.gms.wearable.WearableListenerService;
import android.content.Context;
import android.net.Uri;
import org.json.JSONObject;

/**
 * Cuando el reloj finaliza un partido, llega aquí (aunque la app del móvil esté cerrada)
 * y se sube a Firebase (salvo que se haya borrado en el móvil). También el partido en curso (/partido), para el "En directo" de la web. Lo que no se pueda subir (sin internet) se reintenta al abrir la app.
 */
public class HistoryListener extends WearableListenerService {
    @Override public void onDataChanged(DataEventBuffer events) {
        Cloud cloud = new Cloud(this);
        for (DataEvent e : events) {
            if (e.getType() != DataEvent.TYPE_CHANGED) continue;
            DataItem it = e.getDataItem();
            if ("/partido".equals(it.getUri().getPath())) uploadLive(cloud, it);
            else if (it.getUri().getPath() != null && it.getUri().getPath().startsWith("/historial/")) {
                uploadItem(this, cloud, it);
                History.publish(this);
            } else if (it.getUri().getPath() != null && it.getUri().getPath().startsWith(Anecdotes.PATH)) {
                saveAnecdotes(this, it);
                uploadAnecdotes(this, cloud, it.getUri().getPath().substring(Anecdotes.PATH.length()));
            }
        }
    }

    /** Marcador en directo para la web. Si falla (sin internet), el siguiente cambio lo vuelve a intentar. */
    static void uploadLive(Cloud cloud, DataItem it) {
        if (!Cloud.configured() || !cloud.signedIn()) return;
        DataMap m = DataMapItem.fromDataItem(it).getDataMap();
        try { cloud.uploadLive(new JSONObject(m.getString("json", "{}")), m.getLong("t")); }
        catch (Exception ignored) { }
    }

    private static void saveAnecdotes(Context c, DataItem it) {
        DataMap m = DataMapItem.fromDataItem(it).getDataMap();
        Anecdotes.save(c, it.getUri().getPath().substring(Anecdotes.PATH.length()), m.getLong("t"), m.getString("json", "[]"));
    }

    /** Sube las anécdotas pendientes de un partido. Devuelve un error legible o null. */
    private static String uploadAnecdotes(Context c, Cloud cloud, String id) {
        if (!Cloud.configured() || !cloud.signedIn()) return null;
        try { Anecdotes.upload(c, cloud, id); return null; }
        catch (Exception ex) { return Cloud.friendly(ex.getMessage()); }   // quedan pendientes: se reintenta al abrir la app
    }

    /** Sube un partido si no estaba ya subido. Devuelve un error legible o null. */
    static String uploadItem(Context c, Cloud cloud, DataItem it) {
        String path = it.getUri().getPath();
        if (path == null || !path.startsWith("/historial/")) return null;
        DataMap m = DataMapItem.fromDataItem(it).getDataMap();
        String id = path.substring("/historial/".length());
        long version = m.getLong("t");
        if (History.deleted(c, id)) return null;                   // borrado en el móvil: no se vuelve a subir
        if (version < History.version(c, id)) return null;         // ya hay una versión más nueva (corregida en el móvil)
        History.save(c, id, version, m.getString("json", "{}"));   // pestaña Historial del móvil
        if (!Cloud.configured() || !cloud.signedIn()) return "Falta conectar la cuenta de Firebase";
        if (cloud.uploaded(id, version)) return null;
        try {
            cloud.upload(id, version, new JSONObject(m.getString("json", "{}")));
            uploadAnecdotes(c, cloud, id);   // si llegaron antes que el partido, estaban esperando
            return null;
        } catch (Exception ex) {
            return Cloud.friendly(ex.getMessage());
        }
    }

    /** Reintenta todos los partidos pendientes. Llamar fuera del hilo principal. Devuelve {subidos, errores}. */
    static int[] uploadPending(Context c, StringBuilder lastError) {
        Cloud cloud = new Cloud(c);
        int ok = 0, err = 0;
        try {
            DataItemBuffer buf = Tasks.await(Wearable.getDataClient(c).getDataItems(Uri.parse("wear://*/historial/"),
                    com.google.android.gms.wearable.DataClient.FILTER_PREFIX));
            for (DataItem it : buf) {
                String id = it.getUri().getPath().substring("/historial/".length());
                DataMap dm = DataMapItem.fromDataItem(it).getDataMap();
                long v = dm.getLong("t");
                if (History.deleted(c, id) || v < History.version(c, id)) continue;
                History.save(c, id, v, dm.getString("json", "{}"));
                if (!Cloud.configured() || !cloud.signedIn()) continue;
                if (cloud.uploaded(id, v)) continue;
                String e = uploadItem(c, cloud, it);
                if (e == null) ok++; else { err++; lastError.setLength(0); lastError.append(e); }
            }
            buf.release();
            if (Cloud.configured() && cloud.signedIn())
                for (String id : cloud.pendingDeletes()) {
                    try { cloud.delete(id); }
                    catch (Exception e) { err++; lastError.setLength(0); lastError.append(Cloud.friendly(e.getMessage())); }
                }
            // partidos que están en la web pero no en el móvil (los que no llegaron desde el reloj)
            if (Cloud.configured()) {
                boolean restored = false;
                try {
                    for (java.util.Map.Entry<String, JSONObject> e : Cloud.fetchAll().entrySet()) {
                        String id = e.getKey();
                        if (cloud.pendingDeletes().contains(id)) continue;              // borrado en el móvil, aún sin borrar de la web
                        // borrado en el móvil y ya quitado de la web, pero alguien lo ha vuelto a guardar en la web:
                        // vuelve también al móvil y al reloj
                        if (History.deleted(c, id)) { History.restore(c, id); restored = true; }
                        else if (History.version(c, id) >= 0) continue;
                        History.save(c, id, 0, e.getValue().toString());
                        cloud.markUploaded(id, 0);
                    }
                } catch (Exception ignored) { }   // sin internet: se intenta la próxima vez
                if (restored) History.publishDeleted(c);
            }
            // anécdotas que no llegaron o no se pudieron subir
            DataItemBuffer an = Tasks.await(Wearable.getDataClient(c).getDataItems(Uri.parse("wear://*" + Anecdotes.PATH),
                    com.google.android.gms.wearable.DataClient.FILTER_PREFIX));
            for (DataItem it : an) saveAnecdotes(c, it);
            an.release();
            for (JSONObject m : History.list(c)) {
                String e = uploadAnecdotes(c, cloud, m.optString("id"));
                if (e != null) { err++; lastError.setLength(0); lastError.append(e); }
            }
            History.publish(c);
        } catch (Exception e) {
            err++; lastError.setLength(0); lastError.append(Cloud.friendly(e.getMessage()));
        }
        return new int[]{ok, err};
    }
}
