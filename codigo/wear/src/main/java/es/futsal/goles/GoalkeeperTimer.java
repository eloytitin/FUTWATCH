package es.futsal.goles;

import android.app.AlarmManager;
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
 * Cuenta atrás de 5' para el cambio de portero. Sigue funcionando con la pantalla apagada o fuera de la app.
 * Al llegar a 0 vibra sin parar hasta que se pulsa Reiniciar (en la app, el aviso o la esfera) o Parar.
 * La fuerza de la vibración se elige en Configurar partido (Suave, Media o Fuerte).
 *
 * 1.9.1: el aviso lo despierta una alarma exacta del sistema (AlarmManager.setAlarmClock), que salta aunque el reloj
 * esté en ahorro (Doze, pantalla siempre encendida). Antes solo había un temporizador dentro de la app, y con el reloj
 * en reposo podía no saltar a tiempo.
 *
 * 1.9.3: la cuenta atrás ya no se pierde si Android cierra la app (falta de memoria, un fallo en otra pantalla) ni al
 * reiniciar el reloj o actualizar la app: el servicio se recupera solo a partir de la hora guardada ({@link #recover})
 * y {@link KeeperBoot} vuelve a poner la alarma tras reiniciar. Antes, si el proceso moría, desaparecían el aviso con
 * la cuenta atrás y el refresco de la barra de la esfera hasta que saltaba la alarma; y tras reiniciar el reloj la
 * alarma se perdía: llegaba a 0 sin vibrar.
 */
public class GoalkeeperTimer extends Service {
    static final long DURATION = 5 * 60_000L;
    /** Fuerza de la vibración: índices de {@link #LEVELS}. */
    static final String[] LEVELS = {"Suave", "Media", "Fuerte"};
    static final int DEFAULT_LEVEL = 2;   // la vibración de siempre
    /** Cada cuánto se refresca la esfera mientras corre la cuenta atrás (la barra del portero). */
    static final long FACE_REFRESH_MS = 15_000L;
    static final String START = "start", STOP = "stop", RING = "ring", RESUME = "resume";
    /** Tras reiniciar el reloj no se recupera un aviso de cambio de hace más de esto (partido de otro día). */
    static final long STALE_MS = 2 * 60 * 60_000L;

    private final Handler h = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock wake;

    // ---------- estado (lo leen también la pantalla del marcador, la esfera y el aviso) ----------
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("portero", MODE_PRIVATE); }
    /** Hora (ms) a la que termina la cuenta atrás; 0 = parado. */
    static long end(Context c) { return prefs(c).getLong("end", 0); }
    /** Hora del último aviso de cambio. */
    static long ringAt(Context c) { return prefs(c).getLong("ringAt", 0); }
    static int level(Context c) {
        int l = prefs(c).getInt("nivel", DEFAULT_LEVEL);
        return l < 0 || l >= LEVELS.length ? DEFAULT_LEVEL : l;
    }
    static void setLevel(Context c, int l) { prefs(c).edit().putInt("nivel", l).apply(); }

    /** Está avisando del cambio ahora mismo (vibra hasta que se pulse). */
    static boolean ringing(Context c) {
        long end = end(c);
        return end != 0 && System.currentTimeMillis() >= end;
    }

    /** Vibración del aviso: 1 ciclo (vibrar y pausa) según la fuerza; repeat 0 = en bucle, -1 = una vez. */
    static VibrationEffect pattern(int level, int repeat) {
        long[] t;
        int[] a;
        switch (level) {
            case 0:  t = new long[]{0, 400, 1200}; a = new int[]{0, 90, 0}; break;     // suave
            case 1:  t = new long[]{0, 700, 800};  a = new int[]{0, 170, 0}; break;    // media
            default: t = new long[]{0, 1000, 600}; a = new int[]{0, 255, 0}; break;    // fuerte (la de siempre)
        }
        return VibrationEffect.createWaveform(t, a, repeat);
    }

    /** Prueba de la vibración elegida (una sola vez), desde Configurar partido. */
    static void preview(Context c, int level) {
        Vibrator v = c.getSystemService(Vibrator.class);
        if (v != null) v.vibrate(pattern(level, -1));
    }

    static void start(Context c) {
        new Store(c).markStarted();
        c.startForegroundService(new Intent(c, GoalkeeperTimer.class).setAction(START));
    }
    static void stop(Context c) { c.startService(new Intent(c, GoalkeeperTimer.class).setAction(STOP)); }

    @Override public IBinder onBind(Intent i) { return null; }

    /**
     * Tras reiniciar el reloj o actualizar la app (lo llama {@link KeeperBoot}): vuelve a poner la alarma del cambio,
     * que Android borra al reiniciar, y la cuenta atrás. Si ya tocaba cambiar, vuelve a vibrar.
     */
    static void restore(Context c) {
        long end = end(c);
        if (end == 0) return;
        if (System.currentTimeMillis() - end > STALE_MS) {      // aviso de hace horas: no ponerse a vibrar ahora
            prefs(c).edit().putLong("end", 0).putLong("ringAt", 0).apply();
            return;
        }
        prefs(c).edit().putLong("ringAt", 0).apply();         // si estaba avisando, que vuelva a vibrar
        schedule(c, end);
        try { c.startForegroundService(new Intent(c, GoalkeeperTimer.class).setAction(RESUME)); }
        catch (RuntimeException ignored) { }                    // no pasa nada: la alarma lo despierta a su hora
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        // i == null: Android ha vuelto a arrancar el servicio tras cerrarlo (START_STICKY). Antes eso se trataba como
        // "Parar"; ahora se recupera la cuenta atrás guardada. Solo STOP (Parar o Finalizar partido) la para.
        String a = i == null ? RESUME : i.getAction();
        if (START.equals(a)) restart();
        else if (RING.equals(a)) onAlarm();
        else if (STOP.equals(a)) finishTimer();
        else recover();
        return START_STICKY;
    }

    private void restart() {
        vibrator().cancel();
        long end = System.currentTimeMillis() + DURATION;
        prefs(this).edit().putLong("end", end).putLong("ringAt", 0).apply();
        run(end);
    }

    /** Cuenta atrás en marcha hasta "end": aviso fijo, alarma del sistema, temporizador de respaldo y barra. */
    private void run(long end) {
        h.removeCallbacksAndMessages(null);
        long left = Math.max(0, end - System.currentTimeMillis());
        foreground(false);
        lock(left + 60_000L);
        schedule(this, end);
        h.postDelayed(this::onAlarm, left);   // por si acaso; lo normal es que llegue la alarma
        h.postDelayed(this::faceTick, FACE_REFRESH_MS);
        refreshViews();
    }

    /**
     * Vuelve a montar la cuenta atrás a partir de lo guardado, después de que Android cerrara el proceso o de reiniciar
     * el reloj. No cambia la hora del cambio: la cuenta sigue donde iba.
     */
    private void recover() {
        long end = end(this);
        if (end == 0) {                       // no había cuenta atrás
            try { foreground(false); } catch (RuntimeException ignored) { }
            finishTimer();
            return;
        }
        try {
            if (System.currentTimeMillis() < end) run(end);
            else {
                prefs(this).edit().putLong("ringAt", 0).apply();   // se cortó avisando: que vuelva a vibrar
                ring();
            }
        } catch (RuntimeException e) {
            // Android no deja ponerlo en primer plano ahora: se deja todo guardado y la alarma lo despierta a su hora
            // (o enseguida, si ya tocaba cambiar)
            prefs(this).edit().putLong("ringAt", 0).apply();
            schedule(this, Math.max(end, System.currentTimeMillis()));
            h.removeCallbacksAndMessages(null);
            stopSelf();
        }
    }

    /** Mientras corre la cuenta atrás, la esfera vuelve a pedir el dato del portero para mover la barra. */
    private void faceTick() {
        if (end(this) == 0 || ringing(this)) return;
        Complications.refreshKeeper(this);
        h.postDelayed(this::faceTick, FACE_REFRESH_MS);
    }

    /** Salta la alarma del sistema a la hora del cambio. */
    private void onAlarm() {
        long end = end(this);
        if (end == 0) { finishTimer(); return; }               // se paró mientras tanto
        if (System.currentTimeMillis() < end - 2_000L) {       // aún no toca (p. ej. se cambió la hora del reloj)
            run(end);
            return;
        }
        ring();
    }

    private void ring() {
        // vibrar y pausa en bucle hasta Reiniciar o Parar
        h.removeCallbacksAndMessages(null);
        if (ringAt(this) != 0) { foreground(true); return; }  // ya está avisando (llegaron la alarma y el temporizador)
        prefs(this).edit().putLong("ringAt", System.currentTimeMillis()).apply();
        vibrate(pattern(level(this), 0));
        foreground(true);
        lock(30 * 60_000L);
        refreshViews();
    }

    private void vibrate(VibrationEffect fx) {
        if (Build.VERSION.SDK_INT >= 33)
            vibrator().vibrate(fx, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM));
        else vibrator().vibrate(fx);
    }

    private void finishTimer() {
        h.removeCallbacksAndMessages(null);
        cancelAlarm();
        vibrator().cancel();
        prefs(this).edit().putLong("end", 0).putLong("ringAt", 0).apply();
        if (wake != null && wake.isHeld()) wake.release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        refreshViews();     // vuelve a poner el aviso del partido (sin cronómetro) si sigue en juego
        stopSelf();
    }

    private void refreshViews() {
        MatchStatus.update(this);
        Complications.refreshAll(this);
        ScoreTile.refresh(this);
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        vibrator().cancel();
        if (wake != null && wake.isHeld()) wake.release();
        super.onDestroy();
    }

    // ---------- alarma del sistema ----------
    private static PendingIntent alarmIntent(Context c) {
        return PendingIntent.getForegroundService(c, 77, new Intent(c, GoalkeeperTimer.class).setAction(RING),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Alarma exacta a la hora del cambio, que salta aunque el reloj esté en reposo. */
    private static void schedule(Context c, long at) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = alarmIntent(c);
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            PendingIntent show = PendingIntent.getActivity(c, 78, new Intent(c, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);   // sin permiso de alarmas exactas
        }
    }

    private void cancelAlarm() {
        AlarmManager am = getSystemService(AlarmManager.class);
        if (am != null) am.cancel(alarmIntent(this));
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
