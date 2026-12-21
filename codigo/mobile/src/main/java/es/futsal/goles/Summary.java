package es.futsal.goles;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Resumen del partido en texto con formato de WhatsApp (*negrita*). */
final class Summary {
    static final String W = "⚪", C = "🟠";

    static String text(JSONObject match) {
        JSONArray g = match.optJSONArray("goals");
        if (g == null) g = new JSONArray();
        int[] score = Stats.score(g);
        int sb = score[0], sc = score[1];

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

        for (String t : new String[]{Stats.BLANCO, Stats.COLOR}) {
            List<Stats.Row> rows = Stats.table(g, t);
            if (rows.isEmpty()) continue;
            out.append("\n*").append(Stats.BLANCO.equals(t) ? W + " Blanco" : C + " Color").append("* (goles / asist.)\n");
            for (Stats.Row r : rows) out.append(r.name).append(": ").append(r.goals).append(" / ").append(r.assists).append('\n');
        }
        return out.toString().trim();
    }
}
