package es.futsal.goles;

import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

/** Complicación "Tiempo de partido": minutos y segundos desde el inicio del partido. */
public class TimeComplication extends ComplicationDataSourceService {
    @Override public void onComplicationRequest(ComplicationRequest req, ComplicationRequestListener l) {
        Store s = new Store(this, false);
        Complications.send(l, Complications.time(this, req.getComplicationType(), s.inProgress() ? s.start() : 0), null, 0);
    }
    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return Complications.time(this, type, System.currentTimeMillis() - (23 * 60 + 14) * 1000L);
    }
}
