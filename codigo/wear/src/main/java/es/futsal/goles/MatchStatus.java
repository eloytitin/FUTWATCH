package es.futsal.goles;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;
import androidx.wear.ongoing.OngoingActivity;
import androidx.wear.ongoing.Status;

/**
 * Aviso fijo del partido ("Ongoing Activity" de Wear OS): pone un icono en la esfera para volver a la app
 * de un toque y aparece en Recientes. Una sola notificación para el partido y el cronómetro del portero.
 */
final class MatchStatus {
    static final int ID = 5;
    static final String CH_MATCH = "partido", CH_KEEPER = "portero";

    private MatchStatus() { }

    private static void channels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CH_KEEPER) == null) {
            NotificationChannel ch = new NotificationChannel(CH_KEEPER, "Cambio de portero", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(false);   // la vibración la hace el propio cronómetro
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
        }
        if (nm.getNotificationChannel(CH_MATCH) == null) {
            NotificationChannel ch = new NotificationChannel(CH_MATCH, "Partido en juego", NotificationManager.IMPORTANCE_LOW);
            ch.enableVibration(false);
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
        }
    }

    /** Notificación del partido; con el cronómetro en marcha incluye la cuenta atrás y sus botones. */
    static Notification build(Context c, boolean ringing) {
        channels(c);
        Store s = new Store(c, false);
        String score = "Blanco " + s.score(Store.BLANCO) + "-" + s.score(Store.COLOR) + " Color";
        long end = GoalkeeperTimer.end(c);
        boolean timer = end != 0;

        int fl = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), fl);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, timer ? CH_KEEPER : CH_MATCH)
                .setSmallIcon(R.drawable.ic_ball)
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(!ringing)
                .setCategory(timer ? NotificationCompat.CATEGORY_ALARM : NotificationCompat.CATEGORY_STATUS)
                .setContentTitle(score);

        Status status;
        if (timer) {
            PendingIntent again = PendingIntent.getService(c, 1,
                    new Intent(c, GoalkeeperTimer.class).setAction(GoalkeeperTimer.START), fl);
            PendingIntent stop = PendingIntent.getService(c, 2,
                    new Intent(c, GoalkeeperTimer.class).setAction(GoalkeeperTimer.STOP), fl);
            b.addAction(0, "Reiniciar 5'", again).addAction(0, "Parar", stop);
            if (ringing) {
                b.setContentText(GoalkeeperTimer.auto(c) ? "🧤 ¡Cambio de portero! Siguientes 5' en marcha"
                        : "🧤 ¡Cambio de portero! Toca Reiniciar");
                status = new Status.Builder().addTemplate("¡Cambio de portero!").build();
            } else {
                b.setContentText("🧤 Cambio de portero").setWhen(end).setShowWhen(true)
                        .setUsesChronometer(true).setChronometerCountDown(true);
                status = new Status.Builder().addTemplate("#s# · 🧤 #t#")
                        .addPart("s", new Status.TextPart(s.score(Store.BLANCO) + "-" + s.score(Store.COLOR)))
                        .addPart("t", new Status.TimerPart(end)).build();
            }
        } else {
            b.setContentText(s.start() != 0 ? "Minuto " + s.minuteNow() : "Partido preparado");
            status = new Status.Builder().addTemplate(score).build();
        }

        new OngoingActivity.Builder(c, ID, b)
                .setStaticIcon(R.drawable.ic_ball)
                .setTouchIntent(open)
                .setStatus(status)
                .build()
                .apply(c);
        return b.build();
    }

    /** Pone, actualiza o quita el aviso según el estado del partido y del cronómetro. */
    static void update(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        boolean timer = GoalkeeperTimer.end(c) != 0;
        Store s = new Store(c, false);
        if (!timer && !s.inProgress()) { nm.cancel(ID); return; }
        if (!nm.areNotificationsEnabled()) return;
        nm.notify(ID, build(c, timer && GoalkeeperTimer.ringing(c)));
    }
}
