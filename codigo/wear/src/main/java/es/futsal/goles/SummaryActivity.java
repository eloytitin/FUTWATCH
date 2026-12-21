package es.futsal.goles;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONObject;

/** Marcador, lista de goles y estadísticas por jugador. */
public class SummaryActivity extends Activity {
    @Override protected void onResume() {
        super.onResume();
        Store store = new Store(this);
        LinearLayout col = Ui.screen(this);
        JSONArray g = store.goals();
        Ui.scoreboard(col, Stats.score(g));

        if (g.length() == 0) { Ui.text(col, "Sin goles todavía", 14, Ui.TEXT_DIM, false); return; }

        Ui.section(col, "Goles");
        int b = 0, c = 0;
        for (int i = 0; i < g.length(); i++) {
            JSONObject o = g.optJSONObject(i);
            String t = o.optString("t");
            if (Store.BLANCO.equals(t)) b++; else c++;
            String a = o.optString("a");
            String line = o.optInt("m") + "'  " + b + "-" + c + "  " + o.optString("s")
                    + (a.isEmpty() ? "" : "\n(asist. " + a + ")");
            Ui.text(col, line, 14, Ui.textColor(t), false)
                    .setContentDescription("Minuto " + o.optInt("m") + ", gol de " + o.optString("s")
                            + " para " + Ui.name(t) + (a.isEmpty() ? "" : ", asistencia de " + a) + ". " + b + " a " + c);
        }

        for (String t : new String[]{Store.BLANCO, Store.COLOR}) {
            java.util.List<Stats.Row> rows = Stats.table(g, t);
            if (rows.isEmpty()) continue;
            Ui.section(col, Ui.name(t) + " · goles / asist.");
            for (Stats.Row r : rows)
                Ui.text(col, r.name + "  " + r.goals + " / " + r.assists, 14, Ui.textColor(t), false)
                        .setContentDescription(r.name + ": " + r.goals + (r.goals == 1 ? " gol, " : " goles, ")
                                + r.assists + (r.assists == 1 ? " asistencia" : " asistencias"));
        }
    }
}
