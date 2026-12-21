package es.futsal.goles;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TeamTextTest {
    /** El mensaje real del 21/12/2026: el equipo de color venía como "Rojo🔴" y se perdía. */
    @Test public void rojoEsElEquipoDeColor() {
        TeamText t = TeamText.parse("Rojo🔴\nGommy\nEloy\nRul\nIvan\nTiá\n\nBlanco⚪\nRobert\nKike\nDavid V.\nSergi\nÁlvaro");
        assertTrue(t.foundHeader);
        assertEquals("Robert\nKike\nDavid V.\nSergi\nÁlvaro", t.blanco);
        assertEquals("Gommy\nEloy\nRul\nIvan\nTiá", t.color);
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
}
