package es.futsal.goles;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat;
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant;
import androidx.wear.watchface.complications.data.ComplicationData;
import androidx.wear.watchface.complications.data.ComplicationText;
import androidx.wear.watchface.complications.data.ComplicationType;
import androidx.wear.watchface.complications.data.CountDownTimeReference;
import androidx.wear.watchface.complications.data.CountUpTimeReference;
import androidx.wear.watchface.complications.data.MonochromaticImage;
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData;
import androidx.wear.watchface.complications.data.PlainComplicationText;
import androidx.wear.watchface.complications.data.RangedValueComplicationData;
import androidx.wear.watchface.complications.data.ShortTextComplicationData;
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText;
import androidx.wear.watchface.complications.data.TimeDifferenceStyle;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService;
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester;
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline;
import androidx.wear.watchface.complications.datasource.ComplicationRequest;
import androidx.wear.watchface.complications.datasource.TimeInterval;
import androidx.wear.watchface.complications.datasource.TimelineEntry;
import java.time.Instant;
import java.util.Collections;

/**
 * Complicaciones de FUTWATCH para la esfera del partido (y para cualquier esfera con huecos).
 *
 * Cada una es un servicio y sale por separado al elegir complicación:
 *  - Marcador ({@link ScoreComplication}), Tiempo de partido, Portero, Gol Blanco, Gol Color y Dictar gol.
 *
 * Doble toque (Gol Blanco, Gol Color y Portero): el primer toque "arma" el botón durante {@link #ARM_MS}
 * (la esfera lo pinta en verde con "TOCA OTRA VEZ") y solo el segundo toque hace la acción. Lo gestiona
 * {@link TapActivity}. El estado armado se manda como una línea de tiempo: la esfera vuelve sola al estado normal
 * al pasar los segundos, sin que la app tenga que despertarse.
 *
 * Cómo lee la esfera el estado (RANGED_VALUE, porque la esfera solo puede comparar números):
 *  - Gol: valor 0 = normal, 1 = armado.
 *  - Portero: valor = segundos que faltan (0..300). 0 = toca cambiar (rojo). Máximo 301 en vez de 300 = armado.
 */
final class Complications {
    static final long ARM_MS = 3_000L;
    static final String GOL_BLANCO = "gol_blanco", GOL_COLOR = "gol_color", PORTERO = "portero";
    static final float KEEPER_MAX = GoalkeeperTimer.DURATION / 1000f;   // 300 s

    private Complications() { }

    // ---------------- estado armado (primer toque) ----------------
    private static SharedPreferences taps(Context c) { return c.getSharedPreferences("toques", Context.MODE_PRIVATE); }
    static long armedUntil(Context c, String key) { return taps(c).getLong(key, 0); }
    static void arm(Context c, String key, long until) { taps(c).edit().putLong(key, until).apply(); }
    static void disarm(Context c, String key) { taps(c).edit().remove(key).apply(); }

    // ---------------- refrescar ----------------
    static void refreshAll(Context c) {
        for (Class<?> k : new Class<?>[]{ScoreComplication.class, TimeComplication.class, KeeperComplication.class,
                GoalWhiteComplication.class, GoalColorComplication.class}) {
            update(c, k);
        }
    }
    static void refreshKeeper(Context c) { update(c, KeeperComplication.class); }
    static void refreshGoal(Context c, String key) {
        update(c, GOL_BLANCO.equals(key) ? GoalWhiteComplication.class : GoalColorComplication.class);
    }
    private static void update(Context c, Class<?> k) {
        ComplicationDataSourceUpdateRequester.create(c, new ComponentName(c, k)).requestUpdateAll();
    }

    // ---------------- piezas comunes ----------------
    static PlainComplicationText text(String s) { return new PlainComplicationText.Builder(s).build(); }

    static PendingIntent openApp(Context c, String accion, int req) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (accion != null) i.putExtra("accion", accion);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static PendingIntent tap(Context c, String key, int req) {
        Intent i = new Intent(c, TapActivity.class).putExtra(TapActivity.KEY, key)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static MonochromaticImage icon(Context c, int res) {
        return new MonochromaticImage.Builder(Icon.createWithResource(c, res)).build();
    }

    /** Manda el dato; si el botón está armado, como línea de tiempo (armado hasta "until", luego normal). */
    static void send(ComplicationDataSourceService.ComplicationRequestListener l, ComplicationData normal,
                     ComplicationData armed, long until) {
        try {
            long now = System.currentTimeMillis();
            if (armed != null && until > now) {
                l.onComplicationDataTimeline(new ComplicationDataTimeline(normal, Collections.singletonList(
                        new TimelineEntry(new TimeInterval(Instant.ofEpochMilli(now), Instant.ofEpochMilli(until)), armed))));
            } else {
                l.onComplicationData(normal);
            }
        } catch (android.os.RemoteException ignored) { }
    }

    // ---------------- Tiempo de partido ----------------
    /** Cronómetro desde el inicio del partido: la esfera lo mueve sola cada segundo. */
    static ComplicationData time(Context c, ComplicationType type, long start) {
        ComplicationText t = start != 0
                ? new TimeDifferenceComplicationText.Builder(TimeDifferenceStyle.STOPWATCH,
                        new CountUpTimeReference(Instant.ofEpochMilli(start))).build()
                : text("--:--");
        PlainComplicationText desc = text("Tiempo de partido");
        if (type != ComplicationType.SHORT_TEXT) return null;
        return new ShortTextComplicationData.Builder(t, desc).setTitle(text("PARTIDO"))
                .setMonochromaticImage(icon(c, R.drawable.ic_stopwatch))
                .setTapAction(matchControl(c)).build();
    }

    /** Tocar el tiempo de partido abre Iniciar / Finalizar partido (y luego vuelve a la esfera). */
    static PendingIntent matchControl(Context c) {
        Intent i = Ui.faceTask(new Intent(c, MatchControlActivity.class));
        return PendingIntent.getActivity(c, 10, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    // ---------------- Portero ----------------
    /**
     * end = 0: parado (5:00). end > ahora: cuenta atrás. end <= ahora: toca cambiar.
     * armed: primer toque hecho (máximo 301 para que la esfera lo pinte en verde).
     */
    static ComplicationData keeper(Context c, ComplicationType type, long end, boolean armed) {
        long now = System.currentTimeMillis();
        boolean running = end > now, ringing = end != 0 && end <= now;
        ComplicationText txt;
        String title;
        float value;
        if (ringing) {
            txt = text("¡CAMBIO!");
            title = armed ? "TOCA OTRA VEZ" : "TOCA 2 VECES";
            value = 0;
        } else if (running) {
            txt = new TimeDifferenceComplicationText.Builder(TimeDifferenceStyle.STOPWATCH,
                    new CountDownTimeReference(Instant.ofEpochMilli(end))).build();
            title = armed ? "TOCA OTRA VEZ" : "PORTERO";
            value = (end - now) / 1000f;
        } else {
            txt = text("5:00");
            title = armed ? "TOCA OTRA VEZ" : "PORTERO";
            value = KEEPER_MAX;
        }
        PlainComplicationText desc = text(ringing ? "Cambio de portero. Toca dos veces para reiniciar"
                : "Portero. Toca dos veces para empezar 5 minutos");
        PendingIntent tap = tap(c, PORTERO, armed ? 21 : 20);
        switch (type) {
            case RANGED_VALUE: {
                float max = armed ? KEEPER_MAX + 1 : KEEPER_MAX;
                RangedValueComplicationData.Builder b;
                if (running) {
                    // los segundos que faltan, calculados por el reloj cada segundo (si la esfera lo admite)
                    DynamicFloat left = DynamicInstant.platformTimeWithSecondsPrecision()
                            .durationUntil(DynamicInstant.withSecondsPrecision(Instant.ofEpochMilli(end)))
                            .toIntSeconds().asFloat();
                    b = new RangedValueComplicationData.Builder(left, value, 0f, max, desc);
                } else {
                    b = new RangedValueComplicationData.Builder(value, 0f, max, desc);
                }
                return b.setText(txt).setTitle(text(title)).setMonochromaticImage(icon(c, R.drawable.ic_glove))
                        .setTapAction(tap).build();
            }
            case SHORT_TEXT:
                return new ShortTextComplicationData.Builder(txt, desc).setTitle(text(title))
                        .setMonochromaticImage(icon(c, R.drawable.ic_glove)).setTapAction(tap).build();
            default:
                return null;
        }
    }

    // ---------------- Gol Blanco / Gol Color ----------------
    static ComplicationData goal(Context c, ComplicationType type, String key, boolean armed) {
        boolean white = GOL_BLANCO.equals(key);
        String team = white ? "BLANCO" : "COLOR";
        PlainComplicationText desc = text("Gol " + (white ? "Blanco" : "Color") + ". Toca dos veces");
        PendingIntent tap = tap(c, key, (white ? 30 : 40) + (armed ? 1 : 0));
        ComplicationText txt = text(armed ? "¿GOL " + team + "?" : "GOL");
        ComplicationText title = text(armed ? "TOCA OTRA VEZ" : team);
        switch (type) {
            case RANGED_VALUE:
                return new RangedValueComplicationData.Builder(armed ? 1f : 0f, 0f, 1f, desc)
                        .setText(txt).setTitle(title).setMonochromaticImage(icon(c, R.drawable.ic_ball))
                        .setTapAction(tap).build();
            case SHORT_TEXT:
                return new ShortTextComplicationData.Builder(txt, desc).setTitle(title)
                        .setMonochromaticImage(icon(c, R.drawable.ic_ball)).setTapAction(tap).build();
            default:
                return null;
        }
    }

    // ---------------- Dictar gol ----------------
    static ComplicationData dictate(Context c, ComplicationType type) {
        PlainComplicationText desc = text("Dictar gol");
        switch (type) {
            case SHORT_TEXT:
                return new ShortTextComplicationData.Builder(text("DICTAR"), desc)
                        .setMonochromaticImage(icon(c, R.drawable.ic_mic)).setTapAction(openApp(c, "dictar", 50)).build();
            case MONOCHROMATIC_IMAGE:
                return new MonochromaticImageComplicationData.Builder(icon(c, R.drawable.ic_mic), desc)
                        .setTapAction(openApp(c, "dictar", 50)).build();
            default:
                return null;
        }
    }
}
