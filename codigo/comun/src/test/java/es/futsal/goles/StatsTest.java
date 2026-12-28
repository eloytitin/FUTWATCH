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

    @Test public void penalty() throws Exception {
        JSONArray goals = new JSONArray().put(g("B", "Marcos", "").put("p", true));
        assertEquals("Marcos (P)", Stats.goalText(goals.getJSONObject(0)));
        assertEquals("Marcos, de penalti", Stats.spokenGoal(goals.getJSONObject(0)));
        assertEquals(1, Stats.table(goals, Stats.BLANCO).get(0).goals);     // cuenta como gol normal
        assertEquals("Marcos (P)", Stats.goalText(Names.canonicalGoals(goals).getJSONObject(0)));
    }

    @Test public void emptyAndNull() {
        assertArrayEquals(new int[]{0, 0}, Stats.score(null));
        assertTrue(Stats.table(new JSONArray(), Stats.COLOR).isEmpty());
    }

    @Test public void names() {
        assertEquals(Arrays.asList("Juan", "Pedro", "Luis"), Names.split("1. juan, ⚪ Pedro y luis"));
        assertEquals(Arrays.asList("Ana"), Names.split("Ana\nAna"));
    }

    @Test public void samePersonWithSeveralNames() throws Exception {
        assertEquals(Arrays.asList("Rober", "Iván", "Tià", "Danny"), Names.split("Robert, ivan, Tiá, Dany, Fugi y Rober"));
        for (String n : new String[]{"Danny", "Dani", "Dany", "Fugi", "Fugy"}) assertEquals("Danny", Names.canonical(n));
        assertEquals("Dani G.", Names.canonical("Dani G."));                // otra persona: no se toca
        assertEquals("Roberto", Names.canonical("Roberto"));
        assertEquals("", Names.canonical(""));

        JSONObject m = Names.canonicalMatch(new JSONObject().put("b", new JSONArray().put("Robert").put("Kike"))
                .put("c", new JSONArray().put("Fugy").put("Ivan"))
                .put("goals", new JSONArray().put(g("C", "Ivan", "Fugy")).put(g("C", "Iván", "")).put(g("B", "Robert", "Kike"))));
        assertEquals("[\"Rober\",\"Kike\"]", m.getJSONArray("b").toString());
        List<Stats.Row> color = Stats.table(m.getJSONArray("goals"), Stats.COLOR);
        assertEquals(2, color.size());                                      // Ivan e Iván suman juntos
        assertEquals("Iván", color.get(0).name);
        assertEquals(2, color.get(0).goals);
        assertEquals("Danny", color.get(1).name);
        assertEquals(1, color.get(1).assists);
    }

    @Test public void replacePlayerInOneMatch() throws Exception {
        JSONObject m = new JSONObject().put("b", new JSONArray().put("Rul")).put("c", new JSONArray().put("Tià").put("Sergi"))
                .put("goals", new JSONArray().put(g("C", "Tià", "Sergi")).put(g("C", "Sergi", "Tià"))
                        .put(new JSONObject().put("t", "B").put("s", "Sergi").put("a", "").put("m", 5).put("og", true)));
        String before = m.toString();
        assertFalse(Names.replacePlayer(m, "Sergi", "tia"));                // ya juega
        assertFalse(Names.replacePlayer(m, "Sergi", " "));
        assertFalse(Names.replacePlayer(m, "Kike", "Perdy"));               // no juega
        assertEquals(before, m.toString());
        assertTrue(Names.replacePlayer(m, "Sergi", "Perdy"));
        assertEquals(before.replace("Sergi", "Perdy"), m.toString());
    }
}
