package es.futsal.goles;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Un partido entero: día, marcador, goles y equipos. Con extra "match" (JSON) enseña ese partido
 * (desde el Calendario); sin él, el partido actual.
 */
public class SummaryActivity extends Activity {
    @Override protected void onResume() {
        super.onResume();
        JSONObject m;
        try {
            String json = getIntent().getStringExtra("match");
            m = json != null ? new JSONObject(json) : new Store(this, false).matchJson();
        } catch (Exception e) { finish(); return; }
        LinearLayout col = Ui.screen(this);
        long start = m.optLong("start"), end = m.optLong("end");
        if (start > 0) {
            Ui.text(col, CalendarActivity.cap(new SimpleDateFormat("EEE d MMM · HH:mm", CalendarActivity.ES)
                    .format(new Date(start))), 14, Ui.TEXT_DIM, false);
            if (end > start) Ui.text(col, "Duración: " + ((end - start) / 60000) + " min", 13, Ui.TEXT_DIM, false);
        }
        JSONArray g = m.optJSONArray("goals");
        if (g == null) g = new JSONArray();
        Ui.scoreboard(col, Stats.score(g));

        Ui.section(col, "Goles");
        if (g.length() == 0) Ui.text(col, "Sin goles", 14, Ui.TEXT_DIM, false);
        int b = 0, c = 0;
        for (int i = 0; i < g.length(); i++) {
            JSONObject o = g.optJSONObject(i);
            String t = o.optString("t");
            if (Store.BLANCO.equals(t)) b++; else c++;
            Ui.text(col, o.optInt("m") + "' " + Stats.goalText(o) + " · " + b + "-" + c, 14, Ui.textColor(t), false)
                    .setContentDescription("Minuto " + o.optInt("m") + ", " + Stats.spokenGoal(o)
                            + ", para " + Ui.name(t) + ". " + b + " a " + c);
        }

        Ui.section(col, "Equipos");
        for (String[] k : new String[][]{{"b", Store.BLANCO}, {"c", Store.COLOR}}) {
            JSONArray a = m.optJSONArray(k[0]);
            StringBuilder s = new StringBuilder();
            if (a != null) for (int i = 0; i < a.length(); i++) s.append(i == 0 ? "" : ", ").append(a.optString(i));
            Ui.text(col, s.length() == 0 ? "—" : s.toString(), 14, Ui.textColor(k[1]), false)
                    .setContentDescription(Ui.name(k[1]) + ": " + s);
        }
    }
}
