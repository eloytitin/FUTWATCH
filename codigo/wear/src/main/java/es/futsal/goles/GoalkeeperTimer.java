package es.futsal.goles;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Cuenta atrás de 5' para el cambio de portero. Sigue funcionando con la pantalla apagada
 * o fuera de la app. Al llegar a 0 vibra sin parar hasta que se pulsa Parar o Reiniciar.
 */
public class GoalkeeperTimer extends Service {
    static final long DURATION = 5 * 60_000L;
    static final String START = "start", STOP = "stop";
    private static final String CHANNEL = "portero";
    private static final int NOTIF = 5;

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wake;

    // ---------- estado (lo lee también la pantalla del marcador) ----------
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("portero", MODE_PRIVATE); }
    /** Hora (ms) a la que termina la cuenta atrás; 0 = parado. */
    static long end(Context c) { return prefs(c).getLong("end", 0); }
    static boolean ringing(Context c) { return end(c) != 0 && System.currentTimeMillis() >= end(c); }

    static void start(Context c) { c.startForegroundService(new Intent(c, GoalkeeperTimer.class).setAction(START)); }
    static void stop(Context c) { c.startService(new Intent(c, GoalkeeperTimer.class).setAction(STOP)); }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String a = i == null ? STOP : i.getAction();
        if (START.equals(a)) restart();
        else finishTimer();
        return START_NOT_STICKY;
    }

    private void restart() {
        h.removeCallbacksAndMessages(null);
        vibrator().cancel();
        long end = System.currentTimeMillis() + DURATION;
        prefs(this).edit().putLong("end", end).apply();
        foreground(notification(end, false));
        lock(DURATION + 60_000L);
        h.postDelayed(this::ring, DURATION);
    }

    private void ring() {
        // vibrar 1 s, pausa 0,6 s... en bucle hasta Parar o Reiniciar
        VibrationEffect fx = VibrationEffect.createWaveform(new long[]{0, 1000, 600}, 0);
        if (Build.VERSION.SDK_INT >= 33)
            vibrator().vibrate(fx, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM));
        else vibrator().vibrate(fx);
        getSystemService(NotificationManager.class).notify(NOTIF, notification(end(this), true));
        lock(30 * 60_000L);
        prefs(this).edit().putLong("ringAt", System.currentTimeMillis()).apply();
    }

    private void finishTimer() {
        h.removeCallbacksAndMessages(null);
        vibrator().cancel();
        prefs(this).edit().putLong("end", 0).apply();
        if (wake != null && wake.isHeld()) wake.release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        vibrator().cancel();
        if (wake != null && wake.isHeld()) wake.release();
        super.onDestroy();
    }

    private Vibrator vibrator() { return getSystemService(Vibrator.class); }

    private void lock(long ms) {
        if (wake == null) {
            wake = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "goles:portero");
            wake.setReferenceCounted(false);
        }
        wake.acquire(ms);
    }

    private void foreground(Notification n) {
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(NOTIF, n);
    }

    private Notification notification(long end, boolean ringingNow) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Cambio de portero", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(false);   // la vibración la hace el propio cronómetro
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
        }
        int fl = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), fl);
        PendingIntent again = PendingIntent.getService(this, 1, new Intent(this, GoalkeeperTimer.class).setAction(START), fl);
        PendingIntent stop = PendingIntent.getService(this, 2, new Intent(this, GoalkeeperTimer.class).setAction(STOP), fl);
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentIntent(open)
                .setOngoing(true)
                .setCategory(Notification.CATEGORY_ALARM)
                .addAction(new Notification.Action.Builder(null, "Reiniciar 5'", again).build())
                .addAction(new Notification.Action.Builder(null, "Parar", stop).build());
        if (ringingNow) {
            b.setContentTitle("🧤 ¡Cambio de portero!").setContentText("Toca Reiniciar para otros 5'");
        } else {
            b.setContentTitle("🧤 Portero").setContentText("Cambio en 5 minutos")
                    .setWhen(end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true);
        }
        return b.build();
    }
}
