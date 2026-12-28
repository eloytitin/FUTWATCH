package es.futsal.goles;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Interpreta frases como "gol de Juan, asistencia de Pedro", "Juan asiste Pedro",
 * "Juan Pedro" o "Juan sin asistencia" contra los jugadores de los equipos.
 */
final class Voice {
    static final class Result {
        String scorer, assist, team;   // assist null = sin asistencia
        @Override public String toString() { return scorer + "|" + assist + "|" + team; }
    }

    private static final String[] ASSIST_WORDS = {"asistencia", "asistencias", "asiste", "asistio", "asistido", "asist", "pase", "pasa", "paso"};

    static String norm(String s) {
        String n = Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replaceAll("[^a-z0-9ñ ]", " ").replaceAll("\\s+", " ").trim();
    }

    private static int lev(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++)
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    private static double sim(String a, String b) {
        int m = Math.max(a.length(), b.length());
        return m == 0 ? 0 : 1.0 - (double) lev(a, b) / m;
    }

    private static final class Hit { String name; String team; int pos; double score; }

    /** Busca jugadores mencionados en las palabras [from, to). */
    private static List<Hit> find(String[] w, int from, int to, List<String> names, List<String> teams) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < names.size(); k++) {
            Hit best = null;
            for (String variant : Names.variants(names.get(k))) {   // "gol de Fugi" también encuentra a Danny
                String[] nt = norm(variant).split(" ");
                // nombre completo, o solo el primer nombre
                for (int len : new int[]{nt.length, 1}) {
                    String target = String.join(" ", java.util.Arrays.copyOf(nt, len));
                    for (int i = from; i + len <= to; i++) {
                        String win = String.join(" ", java.util.Arrays.copyOfRange(w, i, i + len));
                        double s = sim(win, target) - (len < nt.length ? 0.05 : 0);
                        double need = target.length() <= 3 ? 0.99 : target.length() <= 5 ? 0.79 : 0.74;
                        if (s + (len < nt.length ? 0.05 : 0) >= need && (best == null || s > best.score)) {
                            best = new Hit(); best.name = names.get(k); best.team = teams.get(k); best.pos = i; best.score = s;
                        }
                    }
                }
            }
            if (best != null) hits.add(best);
        }
        // por posición en la frase; a igual posición, mejor parecido
        hits.sort((x, y) -> x.pos != y.pos ? x.pos - y.pos : Double.compare(y.score, x.score));
        return hits;
    }

    /** team puede ser null (se deduce por el goleador). Devuelve null si no encuentra goleador. */
    static Result parse(String phrase, List<String> blanco, List<String> color, String team) {
        String[] w = norm(phrase).split(" ");
        List<String> names = new ArrayList<>(), teams = new ArrayList<>();
        if (team == null || Store.BLANCO.equals(team)) for (String n : blanco) { names.add(n); teams.add(Store.BLANCO); }
        if (team == null || Store.COLOR.equals(team)) for (String n : color) { names.add(n); teams.add(Store.COLOR); }

        boolean noAssist = norm(phrase).matches(".*\\b(sin|no hay|ninguna?)\\s+(asistencia|asistente|pase)?.*")
                && norm(phrase).matches(".*\\b(sin|no hay|ninguna?)\\b.*");
        int split = -1;
        for (int i = 0; i < w.length && split < 0; i++)
            for (String a : ASSIST_WORDS) if (w[i].equals(a)) { split = i; break; }

        Result r = new Result();
        if (split >= 0) {
            List<Hit> before = find(w, 0, split, names, teams);
            List<Hit> after = find(w, split + 1, w.length, names, teams);
            if (before.isEmpty()) return null;
            Hit s = before.get(0);
            r.scorer = s.name; r.team = s.team;
            if (!noAssist) for (Hit h : after) if (h.team.equals(s.team) && !h.name.equals(s.name)) { r.assist = h.name; break; }
        } else {
            List<Hit> all = find(w, 0, w.length, names, teams);
            if (all.isEmpty()) return null;
            Hit s = all.get(0);
            r.scorer = s.name; r.team = s.team;
            if (!noAssist) for (Hit h : all) if (h.pos > s.pos && h.team.equals(s.team) && !h.name.equals(s.name)) { r.assist = h.name; break; }
        }
        return r;
    }
}
