package es.futsal.goles;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.data.MonochromaticImage;
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData;
import androidx.wear.watchface.complications.data.PlainComplicationText;
import androidx.wear.watchface.complications.data.ShortTextComplicationData;
import androidx.wear.watchface.complications.data.SmallImage;
import androidx.wear.watchface.complications.data.SmallImageComplicationData;
import androidx.wear.watchface.complications.data.SmallImageType;
import androidx.wear.watchface.complications.data.CountDownTimeReference;
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText;
import androidx.wear.watchface.complications.data.TimeDifferenceStyle;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import java.time.Instant;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;

/**
 * "Complicación" para las esferas: un hueco de la esfera que muestra el balón (o la cuenta atrás del portero) y el marcador
 * y, al tocarlo, abre Goles Futsal.
 */
public class ScoreComplication extends ComplicationDataSourceService {

    @Override public void onComplicationRequest(ComplicationRequest req, ComplicationRequestListener l) {
        Store s = new Store(this, false);
        String score = s.score(Store.BLANCO) + "-" + s.score(Store.COLOR);
        try {
            l.onComplicationData(build(this, req.getComplicationType(), score, GoalkeeperTimer.end(this)));
        } catch (android.os.RemoteException ignored) { }
    }

    @Override public ComplicationData getPreviewData(ComplicationType type) {
        return build(this, type, "2-1", 0);
    }

    /** keeperEnd != 0: junto al marcador, la cuenta atrás del portero (la esfera la mueve sola cada segundo). */
    private static ComplicationData build(Context c, ComplicationType type, String score, long keeperEnd) {
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE);
        PlainComplicationText desc = new PlainComplicationText.Builder("Goles Futsal " + score).build();
        MonochromaticImage mono = new MonochromaticImage.Builder(Icon.createWithResource(c, R.drawable.ic_ball)).build();
        switch (type) {
            case SHORT_TEXT:
                ShortTextComplicationData.Builder b = new ShortTextComplicationData.Builder(
                        new PlainComplicationText.Builder(score).build(), desc).setTapAction(open);
                if (keeperEnd > System.currentTimeMillis()) {
                    b.setTitle(new TimeDifferenceComplicationText.Builder(TimeDifferenceStyle.STOPWATCH,
                            new CountDownTimeReference(Instant.ofEpochMilli(keeperEnd))).build());
                } else {
                    b.setMonochromaticImage(mono);
                }
                return b.build();
            case MONOCHROMATIC_IMAGE:
                return new MonochromaticImageComplicationData.Builder(mono, desc).setTapAction(open).build();
            case SMALL_IMAGE:
                return new SmallImageComplicationData.Builder(new SmallImage.Builder(
                        Icon.createWithResource(c, R.drawable.ic_launcher), SmallImageType.ICON).build(), desc)
                        .setTapAction(open).build();
            default:
                return null;
        }
    }

    /** Pide a la esfera que vuelva a pintar el marcador. */
    static void refresh(Context c) {
        ComplicationDataSourceUpdateRequester.create(c, new ComponentName(c, ScoreComplication.class)).requestUpdateAll();
    }
}
