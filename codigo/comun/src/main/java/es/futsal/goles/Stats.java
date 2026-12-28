package es.futsal.goles;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Cuentas del partido a partir de su lista de goles ({t: "B"|"C", s: goleador, a: asistente, m: minuto,
 * og: true si es autogol, p: true si es de penalti, que va sin asistencia}). En un autogol, t es el equipo al que SUMA y s el jugador rival que lo metió en
 * propia puerta: no cuenta como gol ni asistencia de nadie.
 * Lo usan el reloj (marcador y resumen) y el móvil (resumen para WhatsApp e historial), para que salga lo mismo.
 */
public final class Stats {
    public static final String BLANCO = "B";
    public static final String COLOR = "C";

    private Stats() { }

    /** {goles de Blanco, goles de Color} */
    public static int[] score(JSONArray goals) {
        int b = 0, c = 0;
        if (goals != null)
            for (int i = 0; i < goals.length(); i++) {
                JSONObject g = goals.optJSONObject(i);
                if (g == null) continue;
                if (BLANCO.equals(g.optString("t"))) b++; else c++;
            }
        return new int[]{b, c};
    }

    /** Una fila de la tabla de un equipo: jugador, goles y asistencias. */
    public static final class Row {
        public final String name;
        public int goals, assists;
        Row(String name) { this.name = name; }
    }

    /** Goles y asistencias de cada jugador de un equipo, de más goles a menos (y luego más asistencias). */
    public static List<Row> table(JSONArray goals, String team) {
        Map<String, Row> st = new LinkedHashMap<>();
        if (goals != null)
            for (int i = 0; i < goals.length(); i++) {
                JSONObject g = goals.optJSONObject(i);
                if (g == null || !team.equals(g.optString("t")) || isOwnGoal(g)) continue;
                String s = g.optString("s"), a = g.optString("a");
                if (!s.isEmpty()) st.computeIfAbsent(s, Row::new).goals++;
                if (!a.isEmpty()) st.computeIfAbsent(a, Row::new).assists++;
            }
        List<Row> rows = new ArrayList<>(st.values());
        rows.sort((x, y) -> x.goals != y.goals ? y.goals - x.goals : y.assists - x.assists);
        return rows;
    }

    public static boolean isOwnGoal(JSONObject g) { return g != null && g.optBoolean("og"); }

    public static boolean isPenalty(JSONObject g) { return g != null && g.optBoolean("p"); }

    /** "Marcos (asist. Lucas)", "Toni", "Toni (P)" si fue de penalti o "Autogol de Iker". */
    public static String goalText(JSONObject g) {
        if (isOwnGoal(g)) return "Autogol de " + g.optString("s");
        if (isPenalty(g)) return g.optString("s") + " (P)";
        String a = g.optString("a");
        return g.optString("s") + (a.isEmpty() ? "" : " (asist. " + a + ")");
    }

    /** Como goalText, para lectores de pantalla: "Toni, de penalti" en vez de "Toni (P)". */
    public static String spokenGoal(JSONObject g) {
        return isPenalty(g) && !isOwnGoal(g) ? g.optString("s") + ", de penalti" : goalText(g);
    }

    /** Texto para lectores de pantalla: "Blanco 2, Color 1". */
    public static String spoken(int[] sc) { return "Blanco " + sc[0] + ", Color " + sc[1]; }
}
