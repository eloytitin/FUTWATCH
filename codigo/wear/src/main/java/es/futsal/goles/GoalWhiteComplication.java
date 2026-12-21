package es.futsal.goles;

import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

/** Complicación "Gol Blanco": botón de gol del equipo Blanco. Toca dos veces para apuntar el gol. */
public class GoalWhiteComplication extends ComplicationDataSourceService {
    @Override public void onComplicationRequest(ComplicationRequest req, ComplicationRequestListener l) {
        ComplicationType t = req.getComplicationType();
        long until = Complications.armedUntil(this, Complications.GOL_BLANCO);
        Complications.send(l, Complications.goal(this, t, Complications.GOL_BLANCO, false),
                Complications.goal(this, t, Complications.GOL_BLANCO, true), until);
    }
    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return Complications.goal(this, type, Complications.GOL_BLANCO, false);
    }
}
