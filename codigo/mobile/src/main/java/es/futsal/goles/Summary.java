package es.futsal.goles;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Resumen del partido en texto con formato de WhatsApp (*negrita*). */
final class Summary {
    static final String W = "⚪", C = "🟠";

    static String text(JSONObject match) {
        JSONArray g = match.optJSONArray("goals");
        if (g == null) g = new JSONArray();
        int sb = 0, sc = 0;
        for (int i = 0; i < g.length(); i++) if ("B".equals(g.optJSONObject(i).optString("t"))) sb++; else sc++;

        StringBuilder out = new StringBuilder();
        out.append("⚽ *Blanco ").append(sb).append(" - ").append(sc).append(" Color*\n");
        long start = match.optLong("start");
        if (start > 0)
            out.append("📅 ").append(new SimpleDateFormat("EEEE d/M/yyyy", Locale.forLanguageTag("es-ES"))
                    .format(new Date(start))).append('\n');

        if (g.length() == 0) return out.append("\nSin goles todavía").toString();

        out.append("\n*Goles*\n");
        int b = 0, c = 0;
        for (int i = 0; i < g.length(); i++) {
            JSONObject o = g.optJSONObject(i);
            boolean white = "B".equals(o.optString("t"));
            if (white) b++; else c++;
            String a = o.optString("a");
            out.append(o.optInt("m")).append("' ").append(white ? W : C).append(' ').append(o.optString("s"));
            if (!a.isEmpty()) out.append(" (asist. ").append(a).append(')');
            out.append(" · ").append(b).append('-').append(c).append('\n');
        }

        for (String t : new String[]{"B", "C"}) {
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
            out.append("\n*").append("B".equals(t) ? W + " Blanco" : C + " Color").append("* (goles / asist.)\n");
            for (Map.Entry<String, int[]> e : rows)
                out.append(e.getKey()).append(": ").append(e.getValue()[0]).append(" / ").append(e.getValue()[1]).append('\n');
        }
        return out.toString().trim();
    }
}
