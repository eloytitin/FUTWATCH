package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import com.google.android.gms.wearable.DataItem;
import com.google.android.gms.wearable.DataMapItem;
import com.google.android.gms.wearable.Wearable;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/**
 * Calendario de partidos, mes a mes: un botón por partido (día, hora y resultado). Al tocarlo se ve el
 * partido entero. Los datos son los partidos finalizados en el reloj (/historial) y la lista que manda el móvil
 * (/calendario: todos los del móvil, también los que se bajó de la web). Se ve sin internet con lo último que
 * llegó. Si se borra o corrige un partido en el móvil, aquí también cambia.
 */
public class CalendarActivity extends Activity {
    static final Locale ES = Locale.forLanguageTag("es-ES");
    private final List<JSONObject> matches = new ArrayList<>();
    private final Calendar month = Calendar.getInstance();
    private boolean loaded = false;

    @Override protected void onResume() {
        super.onResume();
        // todos los datos del Data Layer: /historial/<id> (del reloj, o corregidos en el móvil) y /borrados (móvil)
        Wearable.getDataClient(this).getDataItems()
                .addOnSuccessListener(buf -> {
                    matches.clear();
                    java.util.Map<String, JSONObject> byId = new java.util.HashMap<>();
                    java.util.Map<String, Long> version = new java.util.HashMap<>();
                    java.util.Set<String> deleted = new java.util.HashSet<>();
                    for (DataItem it : buf) {
                        String path = it.getUri().getPath();
                        if (path == null) continue;
                        try {
                            com.google.android.gms.wearable.DataMap dm = DataMapItem.fromDataItem(it).getDataMap();
                            if ("/borrados".equals(path)) {
                                org.json.JSONArray ids = new org.json.JSONArray(dm.getString("ids", "[]"));
                                for (int i = 0; i < ids.length(); i++) deleted.add(ids.optString(i));
                            } else if ("/calendario".equals(path)) {
                                // lista que manda el móvil con todos sus partidos (incluidos los que vienen de la web)
                                org.json.JSONArray all = new org.json.JSONArray(dm.getString("json", "[]"));
                                for (int i = 0; i < all.length(); i++) {
                                    JSONObject m = all.getJSONObject(i);
                                    String id = m.optString("id", String.valueOf(m.optLong("start")));
                                    long t = m.optLong("version", 0);
                                    if (t < version.getOrDefault(id, -1L)) continue;
                                    version.put(id, t);
                                    byId.put(id, m);
                                }
                            } else if (path.startsWith("/historial/")) {
                                String id = path.substring("/historial/".length());
                                long t = dm.getLong("t");
                                if (t < version.getOrDefault(id, -1L)) continue;   // nos quedamos con la más nueva (de aquí o del móvil)
                                version.put(id, t);
                                byId.put(id, new JSONObject(dm.getString("json", "{}")));
                            }
                        } catch (Exception ignored) { }
                    }
                    buf.release();
                    for (java.util.Map.Entry<String, JSONObject> e : byId.entrySet())
                        if (!deleted.contains(e.getKey())) matches.add(Names.canonicalMatch(e.getValue()));
                    matches.sort((a, b) -> Long.compare(b.optLong("start"), a.optLong("start")));
                    if (!loaded && !matches.isEmpty()) month.setTimeInMillis(matches.get(0).optLong("start"));
                    loaded = true;
                    render();
                })
                .addOnFailureListener(e -> { loaded = true; render(); });
        render();
    }

    private void render() {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Calendario", 16, Ui.TEXT, true);
        if (!loaded) { Ui.text(col, "Cargando…", 14, Ui.TEXT_DIM, false); return; }
        if (matches.isEmpty()) {
            Ui.text(col, "Todavía no hay partidos. Salen aquí al finalizar un partido.", 14, Ui.TEXT_DIM, false);
            return;
        }
        String title = new SimpleDateFormat("MMMM yyyy", ES).format(month.getTime());
        Ui.section(col, title);
        int shown = 0;
        for (JSONObject m : matches) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(m.optLong("start"));
            if (c.get(Calendar.YEAR) != month.get(Calendar.YEAR) || c.get(Calendar.MONTH) != month.get(Calendar.MONTH)) continue;
            int[] sc = Stats.score(m.optJSONArray("goals"));
            Date d = new Date(m.optLong("start"));
            String day = new SimpleDateFormat("EEE d · HH:mm", ES).format(d);
            Button b = Ui.button(col, cap(day) + "\nBlanco " + sc[0] + " – " + sc[1] + " Color", Ui.GREEN_BG, Ui.TEXT, 60);
            b.setTextSize(14);
            b.setContentDescription(new SimpleDateFormat("EEEE d 'de' MMMM, HH:mm", ES).format(d) + ". " + Stats.spoken(sc));
            String json = m.toString();
            b.setOnClickListener(v -> startActivity(new Intent(this, SummaryActivity.class).putExtra("match", json)));
            shown++;
        }
        if (shown == 0) Ui.text(col, "Sin partidos este mes", 14, Ui.TEXT_DIM, false);
        LinearLayout row = Ui.row(col);
        Button prev = Ui.button(Ui.cell(row, 0), "◀", Ui.GREY_BG, Ui.TEXT, 48);
        prev.setContentDescription("Mes anterior");
        prev.setOnClickListener(v -> { month.add(Calendar.MONTH, -1); render(); });
        Button next = Ui.button(Ui.cell(row, 1), "▶", Ui.GREY_BG, Ui.TEXT, 48);
        next.setContentDescription("Mes siguiente");
        next.setOnClickListener(v -> { month.add(Calendar.MONTH, 1); render(); });
    }

    static String cap(String s) { return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(ES) + s.substring(1); }
}
