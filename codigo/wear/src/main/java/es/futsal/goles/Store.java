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
    static final String BLANCO = "B";
    static final String COLOR = "C";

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

    List<String> roster() { return list("roster"); }
    List<String> team(String t) { return list(BLANCO.equals(t) ? "blanco" : "color"); }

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
        putList("blanco", b); putList("color", c);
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

    void clearTeams() { putList("blanco", new ArrayList<>()); putList("color", new ArrayList<>()); }

    // ---------- partido ----------
    long start() { return p.getLong("start", 0); }

    void newMatch() {
        p.edit().putString("goals", "[]").putLong("start", System.currentTimeMillis())
                .putBoolean("finished", false).putLong("end", 0).apply();
        changed();
    }

    JSONArray goals() {
        try { return new JSONArray(p.getString("goals", "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }

    int minuteNow() {
        long s = start();
        if (s == 0) return 0;
        return (int) ((System.currentTimeMillis() - s) / 60000L) + 1;
    }

    void addGoal(String t, String scorer, String assist) {
        JSONArray g = goals();
        try {
            JSONObject o = new JSONObject();
            o.put("t", t);
            o.put("s", scorer);
            o.put("a", assist == null ? "" : assist);
            o.put("m", minuteNow());
            g.put(o);
        } catch (JSONException ignored) { }
        if (start() == 0) p.edit().putLong("start", System.currentTimeMillis()).apply();
        p.edit().putString("goals", g.toString()).apply();
        changed();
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

    /** Día, equipos y goles del partido actual. */
    JSONObject matchJson() {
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

    /** Marca el partido como terminado y devuelve sus datos para el historial. */
    JSONObject finish() {
        long now = System.currentTimeMillis();
        SharedPreferences.Editor e = p.edit().putBoolean("finished", true).putLong("end", now);
        if (start() == 0) e.putLong("start", now);
        e.apply();
        changed();
        return matchJson();
    }

    int score(String t) {
        JSONArray g = goals();
        int n = 0;
        for (int i = 0; i < g.length(); i++) if (t.equals(g.optJSONObject(i).optString("t"))) n++;
        return n;
    }
}
