package es.futsal.goles;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Guarda plantilla, equipos y goles en el reloj (sobrevive a cerrar la app). */
final class Store {
    static final String BLANCO = Stats.BLANCO;
    static final String COLOR = Stats.COLOR;

    private final SharedPreferences p;
    private final Context ctx;
    private final boolean sync;

    Store(Context c) { this(c, true); }
    /** sync=false: no avisar al móvil de los cambios (lo usa el propio Sync para leer). */
    Store(Context c, boolean sync) {
        ctx = c;
        this.sync = sync;
        p = c.getSharedPreferences("goles", Context.MODE_PRIVATE);
    }
    private void changed() { if (sync) Sync.push(ctx); }

    /** Avisa cuando cambian los datos (p. ej. llegan equipos del móvil con la pantalla abierta). */
    void listen(SharedPreferences.OnSharedPreferenceChangeListener l) { p.registerOnSharedPreferenceChangeListener(l); }
    void unlisten(SharedPreferences.OnSharedPreferenceChangeListener l) { p.unregisterOnSharedPreferenceChangeListener(l); }

    // ---------- listas de nombres ----------
    private List<String> list(String key) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString(key, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
        } catch (JSONException ignored) { }
        return out;
    }
    private void putList(String key, List<String> l) {
        p.edit().putString(key, new JSONArray(l).toString()).apply();
        changed();
    }

    // al leer se juntan los nombres de una misma persona, también en lo que ya estaba guardado en el reloj
    List<String> roster() { return Names.canonical(list("roster")); }
    List<String> team(String t) { return Names.canonical(list(BLANCO.equals(t) ? "blanco" : "color")); }

    /** null = sin equipo */
    String teamOf(String name) {
        if (team(BLANCO).contains(name)) return BLANCO;
        if (team(COLOR).contains(name)) return COLOR;
        return null;
    }

    void setTeam(String name, String t) {
        List<String> b = team(BLANCO), c = team(COLOR);
        b.remove(name); c.remove(name);
        if (BLANCO.equals(t)) b.add(name);
        if (COLOR.equals(t)) c.add(name);
        p.edit().putString("blanco", new JSONArray(b).toString()).putString("color", new JSONArray(c).toString()).apply();
        changed();
    }

    void addPlayer(String name, String t) {
        List<String> r = roster();
        if (!r.contains(name)) { r.add(name); putList("roster", r); }
        if (t != null) setTeam(name, t);
    }

    void removePlayer(String name) {
        setTeam(name, null);
        List<String> r = roster(); r.remove(name); putList("roster", r);
    }

    void clearTeams() { p.edit().putString("blanco", "[]").putString("color", "[]").apply(); changed(); }

    // ---------- partido ----------
    long start() { return p.getLong("start", 0); }

    void newMatch() { newMatch(true); }

    /** startNow=false: partido preparado; el minuto empieza con el primer gol o el cronómetro del portero. */
    void newMatch(boolean startNow) {
        p.edit().putString("goals", "[]").putLong("start", startNow ? System.currentTimeMillis() : 0)
                .putBoolean("finished", false).putLong("end", 0).apply();
        changed();
    }

    /** Marca el inicio del partido si aún no tenía hora (p. ej. al arrancar el cronómetro del portero). */
    void markStarted() {
        if (start() == 0 && !finished()) { p.edit().putLong("start", System.currentTimeMillis()).apply(); changed(); }
    }

    /** Hay partido en juego (se pulsó "Iniciar partido") y no se ha finalizado. */
    boolean inProgress() { return !finished() && start() != 0; }

    /** Botón "Iniciar partido": el minuto y la hora de inicio cuentan desde aquí. */
    void startMatch() {
        p.edit().putString("goals", "[]").putLong("start", System.currentTimeMillis())
                .putBoolean("finished", false).putLong("end", 0).apply();
        changed();
    }

    /** Hay jugadores en los dos equipos (hace falta para iniciar el partido). */
    boolean teamsReady() { return !team(BLANCO).isEmpty() && !team(COLOR).isEmpty(); }

    boolean hasTeams() { return !team(BLANCO).isEmpty() || !team(COLOR).isEmpty(); }

    JSONArray goals() {
        try { return Names.canonicalGoals(new JSONArray(p.getString("goals", "[]"))); }
        catch (JSONException e) { return new JSONArray(); }
    }

    int minuteNow() {
        long s = start();
        if (s == 0) return 0;
        return (int) ((System.currentTimeMillis() - s) / 60000L) + 1;
    }

    void addGoal(String t, String scorer, String assist) { addGoal(t, scorer, assist, false); }

    /**
     * Apunta un gol para el equipo t. ownGoal=true: autogol, scorer es el jugador del equipo rival que lo
     * metió en propia puerta (suma a t, sin asistencia y no cuenta como gol de nadie).
     */
    void addGoal(String t, String scorer, String assist, boolean ownGoal) {
        // si el partido aún no tenía hora de inicio, empieza con este gol (minuto 1, no 0)
        SharedPreferences.Editor e = p.edit();
        if (start() == 0) e.putLong("start", System.currentTimeMillis()).commit();
        JSONArray g = goals();
        try {
            JSONObject o = new JSONObject();
            o.put("t", t);
            o.put("s", scorer);
            o.put("a", ownGoal || assist == null ? "" : assist);
            o.put("m", minuteNow());
            if (ownGoal) o.put("og", true);
            g.put(o);
        } catch (JSONException ignored) { }
        p.edit().putString("goals", g.toString()).apply();
        changed();
    }

    /** Pone (o quita, con null) la asistencia del último gol si es de ese goleador. */
    void setLastAssist(String scorer, String assist) {
        JSONArray g = goals();
        if (g.length() == 0) return;
        JSONObject last = g.optJSONObject(g.length() - 1);
        if (!scorer.equals(last.optString("s"))) return;
        setAssist(last, assist);
        p.edit().putString("goals", g.toString()).apply();
        changed();
    }

    /** Pone (o quita, con null) la asistencia del gol número i (desde la cronología). */
    void setAssistAt(int i, String assist) {
        JSONArray g = goals();
        JSONObject o = g.optJSONObject(i);
        if (o == null || o.optBoolean("og")) return;
        setAssist(o, assist);
        p.edit().putString("goals", g.toString()).apply();
        changed();
    }

    /** Un gol con asistencia (o marcado "Sin asistencia") deja de ser de penalti. */
    private static void setAssist(JSONObject o, String assist) {
        try { o.put("a", assist == null ? "" : assist); } catch (JSONException ignored) { }
        o.remove("p");
    }

    /** Marca como penalti el último gol si es de ese goleador. */
    void setLastPenalty(String scorer) {
        JSONObject last = lastGoal();
        if (last != null && scorer.equals(last.optString("s"))) setPenaltyAt(goals().length() - 1);
    }

    /** Marca como penalti el gol número i (desde la cronología): se queda sin asistencia. */
    void setPenaltyAt(int i) {
        JSONArray g = goals();
        JSONObject o = g.optJSONObject(i);
        if (o == null || o.optBoolean("og")) return;
        try { o.put("a", "").put("p", true); } catch (JSONException ignored) { }
        p.edit().putString("goals", g.toString()).apply();
        changed();
    }

    /** Borra el gol número i (desde la cronología) y lo devuelve. */
    JSONObject removeAt(int i) {
        JSONArray g = goals();
        JSONObject o = g.optJSONObject(i);
        if (o == null) return null;
        g.remove(i);
        p.edit().putString("goals", g.toString()).apply();
        changed();
        return o;
    }

    /** Borra el último gol y lo devuelve (o null si no hay). */
    JSONObject undo() {
        JSONArray g = goals();
        if (g.length() == 0) return null;
        JSONObject last = g.optJSONObject(g.length() - 1);
        g.remove(g.length() - 1);
        p.edit().putString("goals", g.toString()).apply();
        changed();
        return last;
    }

    JSONObject lastGoal() {
        JSONArray g = goals();
        return g.length() == 0 ? null : g.optJSONObject(g.length() - 1);
    }

    boolean finished() { return p.getBoolean("finished", false); }

    /** Día, equipos y goles del partido actual (si está finalizado, tal y como se cerró). */
    JSONObject matchJson() {
        if (finished()) {
            try { return Names.canonicalMatch(new JSONObject(p.getString("last", ""))); } catch (JSONException ignored) { }
        }
        return liveJson();
    }

    private JSONObject liveJson() {
        JSONObject o = new JSONObject();
        try {
            long st = start();
            o.put("start", st);
            o.put("end", p.getLong("end", 0));
            o.put("b", new JSONArray(team(BLANCO)));
            o.put("c", new JSONArray(team(COLOR)));
            o.put("goals", goals());
        } catch (JSONException ignored) { }
        return o;
    }

    /**
     * Marca el partido como terminado y devuelve sus datos para el historial. Guarda una copia del partido
     * y vacía los equipos, para que el siguiente partido empiece sin los jugadores de este.
     */
    JSONObject finish() {
        long now = System.currentTimeMillis();
        SharedPreferences.Editor e = p.edit().putLong("end", now);
        if (start() == 0) e.putLong("start", now);
        e.commit();
        JSONObject match = liveJson();
        p.edit().putString("last", match.toString()).putBoolean("finished", true)
                .putString("blanco", "[]").putString("color", "[]").apply();
        changed();
        return match;
    }

    /** Deshace "Finalizar": vuelve a poner los equipos del partido y sigue sumando goles. */
    void resume() {
        JSONObject last;
        try { last = new JSONObject(p.getString("last", "")); } catch (JSONException ex) { return; }
        JSONArray b = last.optJSONArray("b"), c = last.optJSONArray("c");
        p.edit().putString("blanco", b == null ? "[]" : b.toString()).putString("color", c == null ? "[]" : c.toString())
                .putBoolean("finished", false).putLong("end", 0).apply();
        changed();
    }

    int score(String t) { return score()[BLANCO.equals(t) ? 0 : 1]; }

    /** {Blanco, Color}, leyendo los goles una sola vez. */
    int[] score() { return Stats.score(goals()); }
}
