package es.futsal.goles;

import static org.junit.Assert.*;

import android.content.ContextWrapper;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

/** Pruebas del partido (equipos, goles, asistencias, finalizar) en el ordenador, sin reloj. */
public class StoreTest {
    private Store s;

    @Before public void setUp() {
        s = new Store(new FakeContext(), false);
        PhoneListener.apply(s, new ArrayList<>(Arrays.asList("Juan", "Pedro", "Luis")),
                new ArrayList<>(Arrays.asList("Ana", "Marta")));
    }

    @Test public void samePersonWithSeveralNames() {
        PhoneListener.apply(s, new ArrayList<>(Arrays.asList("Dany", "Juan")), new ArrayList<>(Arrays.asList("Ivan")));
        assertEquals(Arrays.asList("Danny", "Juan"), s.team(Store.BLANCO));   // también lo que ya estaba guardado
        s.addGoal(Store.BLANCO, "Danny", null);
        s.setLastAssist("Danny", "Juan");
        assertEquals("Juan", s.lastGoal().optString("a"));
        s.setTeam("Danny", null);
        assertEquals(Arrays.asList("Juan"), s.team(Store.BLANCO));
        // dictar cualquiera de sus nombres encuentra al jugador
        assertEquals("Danny|Juan|B", Voice.parse("gol de Fugi asistencia de Juan",
                Arrays.asList("Danny", "Juan"), Arrays.asList("Iván"), null).toString());
    }

    @Test public void goalThenAssist() {
        s.addGoal(Store.BLANCO, "Juan", null);          // 1.er toque: goleador (ya guardado)
        assertEquals(1, s.score(Store.BLANCO));
        assertEquals("", s.lastGoal().optString("a"));
        s.setLastAssist("Juan", "Pedro");               // 2.º toque: asistente
        assertEquals("Pedro", s.lastGoal().optString("a"));
        s.setLastAssist("Luis", "Ana");                 // no es el goleador del último gol: no cambia
        assertEquals("Pedro", s.lastGoal().optString("a"));
        assertTrue(s.start() != 0);
    }

    @Test public void firstGoalIsMinuteOneNotZero() {
        assertEquals(0, s.start());
        s.addGoal(Store.BLANCO, "Juan", null);            // el partido empieza con el primer gol
        assertEquals(1, s.lastGoal().optInt("m"));        // en la 1.5 salía 0'
        assertArrayEquals(new int[]{1, 0}, s.score());
    }

    @Test public void finishClearsTeamsButKeepsMatch() throws Exception {
        s.addGoal(Store.COLOR, "Ana", "Marta");
        JSONObject m = s.finish();
        assertEquals(3, m.getJSONArray("b").length());
        assertTrue(s.finished());
        assertFalse(s.hasTeams());                       // el próximo partido empieza sin estos jugadores
        assertEquals(3, s.matchJson().getJSONArray("b").length());   // resumen e historial siguen completos
        assertEquals(1, s.score(Store.COLOR));
        assertEquals(Arrays.asList("Juan", "Pedro", "Luis", "Ana", "Marta"), s.roster());  // sugerencias
    }

    @Test public void newListAfterFinishStartsNewMatch() {
        s.addGoal(Store.BLANCO, "Juan", null);
        s.finish();
        PhoneListener.apply(s, new ArrayList<>(Arrays.asList("Nacho")), new ArrayList<>(Arrays.asList("Iker")));
        assertFalse(s.finished());
        assertEquals(0, s.goals().length());
        assertEquals(0, s.start());
        assertEquals(Arrays.asList("Nacho"), s.team(Store.BLANCO));
        assertEquals(Arrays.asList("Iker"), s.team(Store.COLOR));
    }

    @Test public void newListMidMatchKeepsGoals() {
        s.addGoal(Store.BLANCO, "Juan", null);
        PhoneListener.apply(s, new ArrayList<>(Arrays.asList("Juan", "Nacho")), new ArrayList<>(Arrays.asList("Ana")));
        assertEquals(1, s.goals().length());
    }

    @Test public void resumeRestoresTeams() {
        s.addGoal(Store.COLOR, "Ana", null);
        s.finish();
        s.resume();
        assertFalse(s.finished());
        assertEquals(Arrays.asList("Ana", "Marta"), s.team(Store.COLOR));
        assertEquals(1, s.score(Store.COLOR));
        assertTrue(s.inProgress());
    }

    @Test public void startButtonStartsTheMatch() {
        assertFalse(s.inProgress());                      // equipos cargados: aún no hay partido en marcha
        assertTrue(s.teamsReady());
        s.startMatch();
        assertTrue(s.inProgress());
        assertTrue(s.start() != 0);
        s.finish();
        assertFalse(s.inProgress());
    }

    @Test public void ownGoalCountsForTheOtherTeam() {
        s.startMatch();
        s.addGoal(Store.BLANCO, "Ana", "Pedro", true);    // Ana (Color) mete en propia puerta: suma Blanco
        assertArrayEquals(new int[]{1, 0}, s.score());
        assertTrue(s.lastGoal().optBoolean("og"));
        assertEquals("", s.lastGoal().optString("a"));    // un autogol no tiene asistencia
        assertTrue(Stats.table(s.goals(), Store.COLOR).isEmpty());
    }

    @Test public void penalty() {
        s.startMatch();
        s.addGoal(Store.BLANCO, "Juan", null);
        s.setLastPenalty("Luis");                         // no es el goleador del último gol: no cambia
        assertEquals("Juan", Stats.goalText(s.lastGoal()));
        s.setLastPenalty("Juan");
        assertEquals("Juan (P)", Stats.goalText(s.lastGoal()));
        s.setAssistAt(0, "Pedro");                        // corregido: ya no es de penalti
        assertEquals("Juan (asist. Pedro)", Stats.goalText(s.lastGoal()));
        s.setPenaltyAt(0);                                // y al revés: pierde la asistencia
        assertEquals("Juan (P)", Stats.goalText(s.lastGoal()));
        assertEquals("", s.lastGoal().optString("a"));
        s.setLastAssist("Juan", null);
        assertEquals("Juan", Stats.goalText(s.lastGoal()));
        s.addGoal(Store.BLANCO, "Ana", null, true);
        s.setPenaltyAt(1);                                // un autogol no puede ser de penalti
        assertEquals("Autogol de Ana", Stats.goalText(s.lastGoal()));
        assertArrayEquals(new int[]{2, 0}, s.score());
    }

    @Test public void correctAnyGoalFromTimeline() {
        s.startMatch();
        s.addGoal(Store.BLANCO, "Juan", null);
        s.addGoal(Store.COLOR, "Ana", null);
        s.setAssistAt(0, "Pedro");
        assertEquals("Pedro", s.goals().optJSONObject(0).optString("a"));
        assertEquals("Juan", s.removeAt(0).optString("s"));
        assertArrayEquals(new int[]{0, 1}, s.score());
    }

    // ---------- contexto y preferencias en memoria ----------
    static final class FakeContext extends ContextWrapper {
        private final Map<String, FakePrefs> files = new HashMap<>();
        FakeContext() { super(null); }
        @Override public SharedPreferences getSharedPreferences(String name, int mode) {
            return files.computeIfAbsent(name, k -> new FakePrefs());
        }
    }

    static final class FakePrefs implements SharedPreferences {
        final Map<String, Object> m = new HashMap<>();
        @Override public Map<String, ?> getAll() { return m; }
        @Override public String getString(String k, String d) { return m.containsKey(k) ? (String) m.get(k) : d; }
        @Override public Set<String> getStringSet(String k, Set<String> d) { return d; }
        @Override public int getInt(String k, int d) { return m.containsKey(k) ? (Integer) m.get(k) : d; }
        @Override public long getLong(String k, long d) { return m.containsKey(k) ? (Long) m.get(k) : d; }
        @Override public float getFloat(String k, float d) { return d; }
        @Override public boolean getBoolean(String k, boolean d) { return m.containsKey(k) ? (Boolean) m.get(k) : d; }
        @Override public boolean contains(String k) { return m.containsKey(k); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }
        @Override public Editor edit() {
            Map<String, Object> pending = new HashMap<>();
            return new Editor() {
                public Editor putString(String k, String v) { pending.put(k, v); return this; }
                public Editor putStringSet(String k, Set<String> v) { return this; }
                public Editor putInt(String k, int v) { pending.put(k, v); return this; }
                public Editor putLong(String k, long v) { pending.put(k, v); return this; }
                public Editor putFloat(String k, float v) { return this; }
                public Editor putBoolean(String k, boolean v) { pending.put(k, v); return this; }
                public Editor remove(String k) { m.remove(k); return this; }
                public Editor clear() { m.clear(); return this; }
                public boolean commit() { m.putAll(pending); return true; }
                public void apply() { m.putAll(pending); }
            };
        }
    }
}
