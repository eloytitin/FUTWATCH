package es.futsal.goles;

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
 * Cuenta atrás de 5' para el cambio de portero. Sigue funcionando con la pantalla apagada o fuera de la app.
 * Al llegar a 0:
 *  - con "reinicio automático" (por defecto): vibra unos segundos y empieza solo los 5' siguientes;
 *  - sin él: vibra sin parar hasta que se pulsa Parar o Reiniciar.
 */
public class GoalkeeperTimer extends Service {
    static final long DURATION = 5 * 60_000L;
    /** Cuánto se muestra "¡Cambio de portero!" (y vibra) en modo automático. */
    static final long ALERT_MS = 10_000L;
    static final String START = "start", STOP = "stop";

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wake;

    // ---------- estado (lo leen también la pantalla del marcador, la esfera y el aviso) ----------
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("portero", MODE_PRIVATE); }
    /** Hora (ms) a la que termina la cuenta atrás; 0 = parado. */
    static long end(Context c) { return prefs(c).getLong("end", 0); }
    /** Hora del último aviso de cambio. */
    static long ringAt(Context c) { return prefs(c).getLong("ringAt", 0); }
    static boolean auto(Context c) { return prefs(c).getBoolean("auto", true); }
    static void setAuto(Context c, boolean on) { prefs(c).edit().putBoolean("auto", on).apply(); }

    /** Está avisando del cambio ahora mismo. */
    static boolean ringing(Context c) {
        long end = end(c), now = System.currentTimeMillis();
        if (end == 0) return false;
        if (now >= end) return true;                                   // modo manual: hasta que se pulse
        long r = ringAt(c);
        return auto(c) && r != 0 && now - r < ALERT_MS;               // modo auto: los primeros segundos
    }

    static void start(Context c) {
        new Store(c).markStarted();
        c.startForegroundService(new Intent(c, GoalkeeperTimer.class).setAction(START));
    }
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
        prefs(this).edit().putLong("end", end).putLong("ringAt", 0).apply();
        foreground(false);
        lock(DURATION + 60_000L);
        h.postDelayed(this::ring, DURATION);
        refreshViews();
    }

    private void ring() {
        boolean auto = auto(this);
        if (auto) {
            // aviso de unos segundos y los 5' siguientes empiezan ya
            long now = System.currentTimeMillis();
            prefs(this).edit().putLong("ringAt", now).putLong("end", now + DURATION).apply();
            vibrate(VibrationEffect.createWaveform(new long[]{0, 1000, 600, 1000, 600, 1000, 600, 1000, 600, 1000}, -1));
            foreground(true);
            lock(DURATION + 60_000L);
            h.postDelayed(this::ring, DURATION);
            h.postDelayed(() -> { foreground(false); refreshViews(); }, ALERT_MS);
        } else {
            // vibrar 1 s, pausa 0,6 s... en bucle hasta Parar o Reiniciar
            prefs(this).edit().putLong("ringAt", System.currentTimeMillis()).apply();
            vibrate(VibrationEffect.createWaveform(new long[]{0, 1000, 600}, 0));
            foreground(true);
            lock(30 * 60_000L);
        }
        refreshViews();
    }

    private void vibrate(VibrationEffect fx) {
        if (Build.VERSION.SDK_INT >= 33)
            vibrator().vibrate(fx, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM));
        else vibrator().vibrate(fx);
    }

    private void finishTimer() {
        h.removeCallbacksAndMessages(null);
        vibrator().cancel();
        prefs(this).edit().putLong("end", 0).putLong("ringAt", 0).apply();
        if (wake != null && wake.isHeld()) wake.release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        refreshViews();     // vuelve a poner el aviso del partido (sin cronómetro) si sigue en juego
        stopSelf();
    }

    private void refreshViews() {
        MatchStatus.update(this);
        ScoreComplication.refresh(this);
        ScoreTile.refresh(this);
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

    private void foreground(boolean ringingNow) {
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(MatchStatus.ID, MatchStatus.build(this, ringingNow), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(MatchStatus.ID, MatchStatus.build(this, ringingNow));
    }
}
