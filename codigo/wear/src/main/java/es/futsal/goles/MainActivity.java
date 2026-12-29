package es.futsal.goles;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Pantalla principal. Dos casos:
 *  - Sin partido en marcha: Configurar partido y Calendario.
 *  - Partido en marcha: marcador, minuto, dictar, GOL Blanco / GOL Color, portero, finalizar y cronología.
 */
public class MainActivity extends Activity {
    private Store store;
    private boolean finishArmed = false;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Button timerBtn, timerStop;
    private TextView minute;
    private final Runnable tick = new Runnable() {
        @Override public void run() { updateTimer(); h.postDelayed(this, 1000); }
    };
    // los equipos pueden llegar del móvil con esta pantalla abierta
    private final SharedPreferences.OnSharedPreferenceChangeListener changed = (sp, key) -> {
        if ("blanco".equals(key) || "color".equals(key) || "goals".equals(key) || "finished".equals(key)
                || "start".equals(key))
            h.post(this::render);
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        // para el aviso del partido y del portero con la app cerrada (Android 13+)
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        handleAction(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handleAction(i); }

    /** Desde la tile: "accion"=dictar abre directamente el dictado. */
    private void handleAction(Intent i) {
        if (i != null && "dictar".equals(i.getStringExtra("accion"))) {
            i.removeExtra("accion");
            dictate();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        store.listen(changed);
        render();
        Sync.push(this);   // el móvil siempre tiene el partido al día
    }

    @Override protected void onPause() {
        super.onPause();
        store.unlisten(changed);
        h.removeCallbacksAndMessages(null);
    }

    private void render() {
        h.removeCallbacksAndMessages(null);   // también los "toca otra vez" pendientes
        finishArmed = false;
        LinearLayout col = Ui.screen(this);
        timerBtn = null;
        minute = null;
        if (store.inProgress()) renderMatch(col); else renderIdle(col);
    }

    // ---------- CAS 1: no hay partido en marcha ----------
    private void renderIdle(LinearLayout col) {
        Ui.text(col, "FUTWATCH", 18, Ui.TEXT, true);
        Ui.text(col, store.teamsReady() ? "Equipos listos: inicia el partido" : "Sin partido en marcha",
                14, Ui.TEXT_DIM, false);
        Ui.button(col, "Configurar partido", Ui.GREEN_BG, Ui.TEXT, 56)
                .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
        Ui.button(col, "Calendario", Ui.GREY_BG, Ui.TEXT, 52)
                .setOnClickListener(v -> startActivity(new Intent(this, CalendarActivity.class)));
        // por si se cerró la pregunta al finalizar: hasta que llegan los equipos del siguiente partido
        long last = store.finished() ? store.matchJson().optLong("start") : 0;
        if (last != 0) Ui.button(col, "🎤 Anécdotas del partido", Ui.GREY_BG, Ui.TEXT, 52)
                .setOnClickListener(v -> AnecdoteActivity.open(this, last, false));
    }

    // ---------- CAS 2: partido en marcha ----------
    private void renderMatch(LinearLayout col) {
        Ui.scoreboard(col, store.score());
        minute = Ui.text(col, "", 13, Ui.TEXT_DIM, false);

        Ui.button(col, "DICTAR GOL", Ui.GREEN_BG, Ui.TEXT, 60).setOnClickListener(v -> dictate());
        LinearLayout row = Ui.row(col);
        Button gb = Ui.button(Ui.cell(row, 0), "GOL", Ui.WHITE_BG, Ui.WHITE_FG, 60);
        gb.setContentDescription("Gol Blanco");
        gb.setOnClickListener(v -> goal(Store.BLANCO));
        Button gc = Ui.button(Ui.cell(row, 1), "GOL", Ui.COLOR_BG, Ui.COLOR_FG, 60);
        gc.setContentDescription("Gol Color");
        gc.setOnClickListener(v -> goal(Store.COLOR));

        Ui.section(col, "Portero");
        keeperButtons(col);

        Ui.section(col, "Partido");
        Button f = Ui.button(col, "FINALIZAR PARTIDO", Ui.RED_BG, Ui.TEXT, 52);
        f.setOnClickListener(v -> {
            if (!finishArmed) {
                Ui.arm(f, "¿Finalizar? Toca otra vez");
                finishArmed = true;
                h.postDelayed(this::render, 3000);
                return;
            }
            finishArmed = false;
            GoalkeeperTimer.stop(this);
            Sync.saveMatch(this, store.finish());
            Toast.makeText(this, "Partido guardado", Toast.LENGTH_SHORT).show();
            render();
            AnecdoteActivity.open(this, store.matchJson().optLong("start"), false);
        });

        JSONArray goals = store.goals();
        if (goals.length() > 0) {
            Ui.section(col, "Cronología");
            Ui.text(col, "Toca un gol para corregirlo", 13, Ui.TEXT_DIM, false);
            int b = 0, c = 0;
            for (int i = 0; i < goals.length(); i++) {
                JSONObject g = goals.optJSONObject(i);
                String t = g.optString("t");
                if (Store.BLANCO.equals(t)) b++; else c++;
                String label = g.optInt("m") + "' " + Stats.goalText(g) + " · " + b + "-" + c;
                Button gl = Ui.button(col, label, 0xFF222222, Ui.textColor(t), 48);
                gl.setTextSize(13);
                gl.setContentDescription("Minuto " + g.optInt("m") + ", " + Stats.spokenGoal(g) + ", para "
                        + Ui.name(t) + ". " + b + " a " + c + ". Toca para corregir");
                int index = i;
                gl.setOnClickListener(v -> startActivity(new Intent(this, CorrectActivity.class).putExtra("index", index)));
            }
        }
        h.post(tick);
    }

    private void keeperButtons(LinearLayout col) {
        timerBtn = Ui.button(col, "", Ui.GREY_BG, Ui.TEXT, 60);
        timerBtn.setOnClickListener(v -> { GoalkeeperTimer.start(this); h.postDelayed(this::updateTimer, 200); });
        timerStop = Ui.button(col, "Parar portero", Ui.GREY_BG, Ui.TEXT, 48);
        timerStop.setOnClickListener(v -> { GoalkeeperTimer.stop(this); h.postDelayed(this::updateTimer, 200); });
        updateTimer();
    }

    private void updateTimer() {
        if (minute != null) setIfChanged(minute, "min " + store.minuteNow());
        if (timerBtn == null) return;
        long end = GoalkeeperTimer.end(this);
        GradientDrawable bg = (GradientDrawable) timerBtn.getBackground();
        if (end == 0) {
            setIfChanged(timerBtn, "Iniciar portero 5'");
            bg.setColor(Ui.GREY_BG);
            timerStop.setVisibility(View.GONE);
            return;
        }
        timerStop.setVisibility(View.VISIBLE);
        if (GoalkeeperTimer.ringing(this)) {
            setIfChanged(timerBtn, "¡CAMBIO!\nToca para reiniciar 5'");
            bg.setColor(Ui.RED_BG);
        } else {
            long s = Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
            setIfChanged(timerBtn, String.format(java.util.Locale.ROOT, "%d:%02d\nToca para reiniciar 5'", s / 60, s % 60));
            bg.setColor(Ui.GREY_BG);
        }
    }

    /** No reescribir el mismo texto cada segundo (TalkBack lo volvería a leer). */
    private static void setIfChanged(TextView t, String s) { if (!s.contentEquals(t.getText())) t.setText(s); }

    private void dictate() {
        if (!store.inProgress()) {
            Toast.makeText(this, "Inicia primero el partido", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, TeamsActivity.class));
            return;
        }
        startActivity(new Intent(this, VoiceActivity.class));
    }

    private void goal(String team) {
        if (store.team(team).isEmpty()) {
            Toast.makeText(this, "Equipo " + Ui.name(team) + " sin jugadores", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(this, PickActivity.class).putExtra("team", team));
    }
}
