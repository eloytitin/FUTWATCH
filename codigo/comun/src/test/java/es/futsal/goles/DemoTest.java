package es.futsal.goles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class DemoTest {
    private static final TimeZone MADRID = TimeZone.getTimeZone("Europe/Madrid");

    private static long day(int y, int m, int d, int h) {
        Calendar c = Calendar.getInstance(MADRID);
        c.clear();
        c.set(y, m - 1, d, h, 0);
        return c.getTimeInMillis();
    }

    @Test public void lunesViernesYSabadosSinHoy() throws Exception {
        // lunes 21/12/2026 a las 15:00: hasta el domingo 20 (no el lunes 21)
        List<JSONObject> ms = Demo.matches(2026, 11, 1, day(2026, 12, 21, 15), MADRID);
        // noviembre 2026: lunes 2, 9, 16, 23, 30; viernes 6, 13, 20, 27; sábados 7, 14, 21, 28 = 13.
        // diciembre hasta el 20: lunes 7, 14; viernes 4, 11, 18; sábados 5, 12, 19 = 8
        assertEquals(21, ms.size());
        Calendar c = Calendar.getInstance(MADRID);
        for (JSONObject m : ms) {
            c.setTimeInMillis(m.getLong("start"));
            int dow = c.get(Calendar.DAY_OF_WEEK);
            assertTrue(dow == Calendar.MONDAY || dow == Calendar.FRIDAY || dow == Calendar.SATURDAY);
            assertTrue(m.getLong("start") < day(2026, 12, 21, 0));
            assertTrue(m.getLong("end") > m.getLong("start"));
        }
        c.setTimeInMillis(ms.get(ms.size() - 1).getLong("start"));
        assertEquals(19, c.get(Calendar.DAY_OF_MONTH));   // el último es el sábado 19
    }

    @Test public void soloNombresInventadosYMismoResultado() throws Exception {
        List<String> names = Arrays.asList(Demo.NAMES);
        List<JSONObject> a = Demo.matches(2026, 11, 1, day(2026, 12, 21, 15), MADRID);
        List<JSONObject> b = Demo.matches(2026, 11, 1, day(2026, 12, 21, 15), MADRID);
        for (int i = 0; i < a.size(); i++) {
            assertEquals(a.get(i).toString(), b.get(i).toString());
            JSONArray g = a.get(i).getJSONArray("goals");
            for (int j = 0; j < g.length(); j++) {
                JSONObject o = g.getJSONObject(j);
                assertTrue(names.contains(o.getString("s")));
                assertTrue(o.getString("a").isEmpty() || names.contains(o.getString("a")));
                assertTrue(!o.getString("s").equals(o.getString("a")));
            }
        }
    }
}
