package es.futsal.goles;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Nombres de los jugadores: separar listas pegadas y juntar los distintos nombres de una misma persona. */
public final class Names {
    /**
     * Misma persona con varios nombres: primero el nombre que se enseña y luego los demás.
     * Da igual cómo estén los acentos y las mayúsculas. La web tiene la misma lista (ALIASES en web/public/index.html):
     * al cambiar una hay que cambiar la otra.
     */
    private static final String[][] ALIASES = {
            {"Rober", "Robert"},
            {"Iván"},
            {"Tià"},
            {"Danny", "Dani", "Dany", "Fugi", "Fugy"},
    };

    private Names() { }

    private static String key(String s) {
        return Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    private static String[] group(String name) {
        String k = key(name);
        for (String[] g : ALIASES) for (String a : g) if (key(a).equals(k)) return g;
        return null;
    }

    /** Nombre con el que se guarda y se enseña a esa persona: "Fugi" -> "Danny". Solo con el nombre completo. */
    public static String canonical(String name) {
        String[] g = name == null ? null : group(name);
        return g == null ? name : g[0];
    }

    /** Todas las formas de llamar a esa persona, empezando por la que se enseña (para el dictado por voz). */
    public static String[] variants(String name) {
        String[] g = group(name);
        return g == null ? new String[]{name} : g.clone();
    }

    /** La lista con cada persona una sola vez y con su nombre bueno. */
    public static List<String> canonical(List<String> names) {
        List<String> out = new ArrayList<>();
        for (String n : names) { String c = canonical(n); if (!out.contains(c)) out.add(c); }
        return out;
    }

    /** Cambia goleador y asistente de cada gol por su nombre bueno. Modifica y devuelve la misma lista. */
    public static JSONArray canonicalGoals(JSONArray goals) {
        if (goals == null) return null;
        for (int i = 0; i < goals.length(); i++) {
            JSONObject g = goals.optJSONObject(i);
            if (g == null) continue;
            try {
                for (String k : new String[]{"s", "a"}) if (g.has(k)) g.put(k, canonical(g.optString(k)));
            } catch (JSONException ignored) { }
        }
        return goals;
    }

    /** Lo mismo con un partido entero ({b, c, goals}): sirve para los guardados antes de juntar los nombres. */
    public static JSONObject canonicalMatch(JSONObject match) {
        if (match == null) return null;
        try {
            for (String k : new String[]{"b", "c"}) {
                JSONArray a = match.optJSONArray(k);
                if (a == null) continue;
                List<String> l = new ArrayList<>();
                for (int i = 0; i < a.length(); i++) l.add(a.optString(i));
                match.put(k, new JSONArray(canonical(l)));
            }
        } catch (JSONException ignored) { }
        canonicalGoals(match.optJSONArray("goals"));
        return match;
    }

    /**
     * Cambia a un jugador por otro en un solo partido: en su equipo, en sus goles (también en propia puerta) y en
     * sus asistencias. No toca el partido y devuelve false si oldName no juega o si newName está vacío o ya juega.
     */
    public static boolean replacePlayer(JSONObject match, String oldName, String newName) {
        if (match == null || oldName == null || newName == null || newName.trim().isEmpty()) return false;
        String to = canonical(newName.trim());
        boolean found = false;
        for (String k : new String[]{"b", "c"}) {
            JSONArray a = match.optJSONArray(k);
            for (int i = 0; a != null && i < a.length(); i++) {
                if (key(a.optString(i)).equals(key(to))) return false;
                if (a.optString(i).equals(oldName)) found = true;
            }
        }
        if (!found) return false;
        try {
            for (String k : new String[]{"b", "c"}) {
                JSONArray a = match.optJSONArray(k);
                for (int i = 0; a != null && i < a.length(); i++) if (a.optString(i).equals(oldName)) a.put(i, to);
            }
            JSONArray goals = match.optJSONArray("goals");
            for (int i = 0; goals != null && i < goals.length(); i++) {
                JSONObject g = goals.optJSONObject(i);
                if (g == null) continue;
                for (String k : new String[]{"s", "a"}) if (oldName.equals(g.optString(k))) g.put(k, to);
            }
        } catch (JSONException e) { return false; }
        return true;
    }

    /** Convierte "juan, pedro y luis" (o una lista, una persona por línea) en [Juan, Pedro, Luis]. */
    public static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String part : s.split("\\s*(?:[,;\\n]|\\s+y\\s+)\\s*")) {
            // quita numeración o viñetas de listas pegadas: "1. Juan", "2) Pedro", "- Luis", "• Ana"
            // y emojis o símbolos sueltos: "Juan ⚽", "⚪ Pedro"
            String n = part.replaceAll("[\\p{So}\\p{Sk}\\uFE0F\\u200D]", " ")
                    .replaceFirst("^[\\s\\d.)\\-*•·]+", "").trim().replaceAll("\\s+", " ");
            if (n.isEmpty()) continue;
            n = n.substring(0, 1).toUpperCase(Locale.forLanguageTag("es")) + n.substring(1);
            n = canonical(n);
            if (!out.contains(n)) out.add(n);
        }
        return out;
    }
}
