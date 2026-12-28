package es.futsal.goles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TeamTextTest {
    /** Como el mensaje del 21/12/2026 (con nombres inventados): el equipo de color venía como "Rojo🔴" y se perdía. */
    @Test public void rojoEsElEquipoDeColor() {
        TeamText t = TeamText.parse("Rojo🔴\nAdrián\nHugo\nMarcos\nIker\nNicó\n\nBlanco⚪\nÓscar\nLucas\nDani R.\nMario\nPablo");
        assertTrue(t.foundHeader);
        assertEquals("Óscar\nLucas\nDani R.\nMario\nPablo", t.blanco);
        assertEquals("Adrián\nHugo\nMarcos\nIker\nNicó", t.color);
    }

    @Test public void blancoYColorComoAntes() {
        TeamText t = TeamText.parse("⚪ Blancos: Ana, Marta\n🟠 Color: Luis, Juan");
        assertEquals("Ana, Marta", t.blanco);
        assertEquals("Luis, Juan", t.color);
    }

    @Test public void otrosColores() {
        TeamText t = TeamText.parse("Equipo azul\nAna\nBlanco\nLuis");
        assertEquals("Luis", t.blanco);
        assertEquals("Ana", t.color);
    }

    @Test public void unJugadorLlamadoRosaNoEsUnEquipo() {
        TeamText t = TeamText.parse("Blanco\nRosa\nLuis\nColor\nAna");
        assertEquals("Rosa\nLuis", t.blanco);
        assertEquals("Ana", t.color);
    }

    /** Un mensaje a medias (28/12/2026) se envió solo al reloj y salió en la web como próximo partido. */
    @Test public void alineacionAMediasNoSeEnviaSola() {
        assertNotNull(TeamText.parse("Blanco: Óscar\nNegro: Ana, Hugo, Iker\nRosa: Luis\nMario\nPablo\nLucas").problem());
        assertNotNull(TeamText.parse("Blanco: Ana, Hugo, Iker\nNegro: Luis, Mario, Rosa: Pablo").problem());
        assertNotNull(TeamText.parse("Blanco: Ana\nColor: Luis").problem());
        assertNull(TeamText.parse("Blanco: Ana, Hugo, Iker, Leo, Juan\nRojo: Luis, Mario, Pablo, Óscar").problem());
    }
}
