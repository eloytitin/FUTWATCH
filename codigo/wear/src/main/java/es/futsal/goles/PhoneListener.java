package es.futsal.goles;

import android.os.VibrationEffect;
import android.os.Vibrator;
import com.google.android.gms.wearable.MessageEvent;
import com.google.android.gms.wearable.WearableListenerService;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Recibe los equipos que manda la app del móvil por Bluetooth (Data Layer de Wear OS). */
public class PhoneListener extends WearableListenerService {
    static final String PATH = "/equipos";

    @Override public void onMessageReceived(MessageEvent ev) {
        if (!PATH.equals(ev.getPath())) return;
        try {
            JSONObject o = new JSONObject(new String(ev.getData(), StandardCharsets.UTF_8));
            apply(new Store(this), list(o.optJSONArray("b")), list(o.optJSONArray("c")));
            Vibrator vib = getSystemService(Vibrator.class);
            if (vib != null) vib.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception ignored) { }
    }

    private static List<String> list(JSONArray a) {
        List<String> out = new ArrayList<>();
        if (a != null) for (int i = 0; i < a.length(); i++) out.addAll(Names.split(a.optString(i)));
        return out;
    }

    /**
     * Sustituye los equipos actuales (mismo comportamiento que la web por Wi-Fi). Si el partido anterior
     * ya estaba finalizado, deja preparado uno nuevo a 0-0 con estos equipos.
     */
    static void apply(Store store, List<String> blanco, List<String> color) {
        color.removeAll(blanco);
        if (store.finished()) store.newMatch(false);
        store.clearTeams();
        for (String p : blanco) store.addPlayer(p, Store.BLANCO);
        for (String p : color) store.addPlayer(p, Store.COLOR);
    }
}
