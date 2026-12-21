package es.futsal.goles;

import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

/** Complicación "Dictar gol": abre FUTWATCH directamente en el dictado (un toque: dictar no apunta nada solo). */
public class DictateComplication extends ComplicationDataSourceService {
    @Override public void onComplicationRequest(ComplicationRequest req, ComplicationRequestListener l) {
        Complications.send(l, Complications.dictate(this, req.getComplicationType()), null, 0);
    }
    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return Complications.dictate(this, type);
    }
}
