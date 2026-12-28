package es.futsal.goles;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Partidos de prueba para enseñar la app (historial del móvil, Calendario del reloj y web).
 * Lunes, viernes y sábados desde el día "from" hasta el día anterior a "today" (el de hoy no se genera).
 * Los nombres son inventados. Siempre salen los mismos partidos para las mismas fechas.
 */
public final class Demo {
    /** Nombres inventados (no son los del grupo de verdad). */
    public static final String[] NAMES = {"Pablo", "Hugo", "Mario", "Lucas", "Diego", "Adrián", "Javi", "Marcos",
            "Nico", "Óscar", "Toni", "Luis"};

    private Demo() { }

    /** Partidos de prueba en formato del reloj ({start, end, b, c, goals}), del más antiguo al más reciente. */
    public static List<JSONObject> matches(int fromYear, int fromMonth, int fromDay, long today, TimeZone tz) {
        List<JSONObject> out = new ArrayList<>();
        Calendar day = Calendar.getInstance(tz);
        day.clear();
        day.set(fromYear, fromMonth - 1, fromDay);
        Calendar end = Calendar.getInstance(tz);
        end.setTimeInMillis(today);
        end.set(Calendar.HOUR_OF_DAY, 0);
        end.set(Calendar.MINUTE, 0);
        end.set(Calendar.SECOND, 0);
        end.set(Calendar.MILLISECOND, 0);
        while (day.before(end)) {
            int dow = day.get(Calendar.DAY_OF_WEEK);
            if (dow == Calendar.MONDAY || dow == Calendar.FRIDAY || dow == Calendar.SATURDAY) {
                Calendar start = (Calendar) day.clone();
                if (dow == Calendar.SATURDAY) { start.set(Calendar.HOUR_OF_DAY, 10); start.set(Calendar.MINUTE, 30); }
                else { start.set(Calendar.HOUR_OF_DAY, 21); start.set(Calendar.MINUTE, 0); }
                out.add(match(start.getTimeInMillis()));
            }
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
        return out;
    }

    static JSONObject match(long start) {
        Random r = new Random(start);
        List<String> all = new ArrayList<>();
        Collections.addAll(all, NAMES);
        Collections.shuffle(all, r);
        int n = r.nextInt(4) < 3 ? 5 : 6;                  // casi siempre 5 contra 5
        List<String> b = new ArrayList<>(all.subList(0, n)), c = new ArrayList<>(all.subList(n, 2 * n));
        int minutes = 52 + r.nextInt(9);
        int total = 5 + r.nextInt(11);
        List<Integer> mins = new ArrayList<>();
        for (int i = 0; i < total; i++) mins.add(1 + r.nextInt(minutes - 1));
        Collections.sort(mins);
        JSONArray goals = new JSONArray();
        try {
            for (int m : mins) {
                boolean white = r.nextBoolean();
                List<String> team = white ? b : c, rival = white ? c : b;
                JSONObject g = new JSONObject().put("t", white ? Stats.BLANCO : Stats.COLOR).put("m", m);
                if (r.nextInt(25) == 0) {                     // autogol (lo mete un rival)
                    g.put("s", rival.get(r.nextInt(rival.size()))).put("a", "").put("og", true);
                } else {
                    String s = team.get(r.nextInt(team.size()));
                    String a = "";
                    if (r.nextInt(10) < 6) {
                        do { a = team.get(r.nextInt(team.size())); } while (a.equals(s));
                    }
                    g.put("s", s).put("a", a);
                }
                goals.put(g);
            }
            return new JSONObject().put("start", start).put("end", start + minutes * 60_000L)
                    .put("b", new JSONArray(b)).put("c", new JSONArray(c)).put("goals", goals);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
