package es.futsal.goles;

import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

/** Complicación "Gol Color": botón de gol del equipo Color. Toca dos veces para apuntar el gol. */
public class GoalColorComplication extends ComplicationDataSourceService {
    @Override public void onComplicationRequest(ComplicationRequest req, ComplicationRequestListener l) {
        ComplicationType t = req.getComplicationType();
        long until = Complications.armedUntil(this, Complications.GOL_COLOR);
        Complications.send(l, Complications.goal(this, t, Complications.GOL_COLOR, false),
                Complications.goal(this, t, Complications.GOL_COLOR, true), until);
    }
    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return Complications.goal(this, type, Complications.GOL_COLOR, false);
    }
}
