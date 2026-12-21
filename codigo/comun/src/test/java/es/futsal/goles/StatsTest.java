package es.futsal.goles;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class StatsTest {
    private static JSONObject g(String t, String s, String a) throws Exception {
        return new JSONObject().put("t", t).put("s", s).put("a", a).put("m", 1);
    }

    @Test public void scoreAndTable() throws Exception {
        JSONArray goals = new JSONArray()
                .put(g("B", "Alvaro", "Eloy")).put(g("C", "Sergi", "Manel")).put(g("B", "Rams", "Eloy"))
                .put(g("B", "Alvaro", ""));
        assertArrayEquals(new int[]{3, 1}, Stats.score(goals));
        List<Stats.Row> b = Stats.table(goals, Stats.BLANCO);
        assertEquals("Alvaro", b.get(0).name);
        assertEquals(2, b.get(0).goals);
        assertEquals(0, b.get(0).assists);
        assertEquals("Rams", b.get(1).name);      // más goles va antes, aunque Eloy tenga 2 asistencias
        assertEquals("Eloy", b.get(2).name);
        assertEquals(2, b.get(2).assists);
        assertEquals(1, Stats.table(goals, Stats.COLOR).get(0).goals);
        assertEquals("Blanco 3, Color 1", Stats.spoken(Stats.score(goals)));
    }

    @Test public void emptyAndNull() {
        assertArrayEquals(new int[]{0, 0}, Stats.score(null));
        assertTrue(Stats.table(new JSONArray(), Stats.COLOR).isEmpty());
    }

    @Test public void names() {
        assertEquals(Arrays.asList("Juan", "Pedro", "Luis"), Names.split("1. juan, ⚪ Pedro y luis"));
        assertEquals(Arrays.asList("Ana"), Names.split("Ana\nAna"));
    }
}
