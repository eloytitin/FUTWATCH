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
                .put(g("B", "Pablo", "Hugo")).put(g("C", "Mario", "Javi")).put(g("B", "Toni", "Hugo"))
                .put(g("B", "Pablo", ""));
        assertArrayEquals(new int[]{3, 1}, Stats.score(goals));
        List<Stats.Row> b = Stats.table(goals, Stats.BLANCO);
        assertEquals("Pablo", b.get(0).name);
        assertEquals(2, b.get(0).goals);
        assertEquals(0, b.get(0).assists);
        assertEquals("Toni", b.get(1).name);      // más goles va antes, aunque Hugo tenga 2 asistencias
        assertEquals("Hugo", b.get(2).name);
        assertEquals(2, b.get(2).assists);
        assertEquals(1, Stats.table(goals, Stats.COLOR).get(0).goals);
        assertEquals("Blanco 3, Color 1", Stats.spoken(Stats.score(goals)));
    }

    @Test public void ownGoal() throws Exception {
        JSONArray goals = new JSONArray().put(g("B", "Marcos", "Lucas"))
                .put(new JSONObject().put("t", "C").put("s", "Lucas").put("a", "").put("m", 3).put("og", true));
        assertArrayEquals(new int[]{1, 1}, Stats.score(goals));             // el autogol suma a Color
        assertTrue(Stats.table(goals, Stats.COLOR).isEmpty());              // y no es gol de nadie
        assertEquals(1, Stats.table(goals, Stats.BLANCO).get(0).goals);
        assertEquals("Autogol de Lucas", Stats.goalText(goals.getJSONObject(1)));
        assertEquals("Marcos (asist. Lucas)", Stats.goalText(goals.getJSONObject(0)));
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
