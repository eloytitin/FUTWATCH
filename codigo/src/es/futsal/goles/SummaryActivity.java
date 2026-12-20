package es.futsal.goles;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Marcador, lista de goles y estadísticas por jugador. */
public class SummaryActivity extends Activity {
    @Override protected void onResume() {
        super.onResume();
        Store store = new Store(this);
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Blanco  " + store.score(Store.BLANCO) + " - " + store.score(Store.COLOR) + "  Color",
                18, 0xFFFFFFFF, true);

        JSONArray g = store.goals();
        if (g.length() == 0) { Ui.text(col, "Sin goles todavía", 14, 0xFFAAAAAA, false); return; }

        Ui.text(col, "Goles", 15, 0xFF81C784, true);
        int b = 0, c = 0;
        for (int i = 0; i < g.length(); i++) {
            JSONObject o = g.optJSONObject(i);
            String t = o.optString("t");
            if (Store.BLANCO.equals(t)) b++; else c++;
            String a = o.optString("a");
            String line = o.optInt("m") + "'  " + b + "-" + c + "  " + o.optString("s")
                    + (a.isEmpty() ? "" : "\n(asist. " + a + ")");
            Ui.text(col, line, 13, Store.BLANCO.equals(t) ? 0xFFFFFFFF : 0xFFFFA040, false);
        }

        for (String t : new String[]{Store.BLANCO, Store.COLOR}) {
            Map<String, int[]> st = new LinkedHashMap<>();
            for (int i = 0; i < g.length(); i++) {
                JSONObject o = g.optJSONObject(i);
                if (!t.equals(o.optString("t"))) continue;
                st.computeIfAbsent(o.optString("s"), k -> new int[2])[0]++;
                String a = o.optString("a");
                if (!a.isEmpty()) st.computeIfAbsent(a, k -> new int[2])[1]++;
            }
            if (st.isEmpty()) continue;
            List<Map.Entry<String, int[]>> rows = new ArrayList<>(st.entrySet());
            rows.sort((x, y) -> x.getValue()[0] != y.getValue()[0]
                    ? y.getValue()[0] - x.getValue()[0] : y.getValue()[1] - x.getValue()[1]);
            Ui.text(col, "Equipo " + Ui.name(t) + "\n(goles / asist.)", 15,
                    Store.BLANCO.equals(t) ? 0xFFFFFFFF : 0xFFFFA040, true);
            for (Map.Entry<String, int[]> e : rows)
                Ui.text(col, e.getKey() + "  " + e.getValue()[0] + " / " + e.getValue()[1], 13, 0xFFDDDDDD, false);
        }
    }
}
