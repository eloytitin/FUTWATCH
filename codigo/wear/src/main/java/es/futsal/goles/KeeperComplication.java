package es.futsal.goles;

import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

/** Complicación "Portero": cuenta atrás de 5' con barra. Toca dos veces para (re)empezar los 5'. */
public class KeeperComplication extends ComplicationDataSourceService {
    @Override public void onComplicationRequest(ComplicationRequest req, ComplicationRequestListener l) {
        ComplicationType t = req.getComplicationType();
        long end = GoalkeeperTimer.end(this);
        long until = Complications.armedUntil(this, Complications.PORTERO);
        Complications.send(l, Complications.keeper(this, t, end, false),
                Complications.keeper(this, t, end, true), until);
    }
    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return Complications.keeper(this, type, System.currentTimeMillis() + (4 * 60 + 12) * 1000L, false);
    }
}
