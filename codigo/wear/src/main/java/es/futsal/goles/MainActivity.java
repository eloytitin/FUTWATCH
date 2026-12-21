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
import org.json.JSONObject;

/**
 * Marcador. Arriba lo que se usa jugando (dictar, gol Blanco, gol Color y portero);
 * abajo lo demás (deshacer, resumen, finalizar, equipos).
 */
public class MainActivity extends Activity {
    private Store store;
    private boolean undoArmed = false, finishArmed = false, resumeArmed = false;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Button timerBtn, timerStop;
    private TextView status;
    private final Runnable tick = new Runnable() {
        @Override public void run() { updateTimer(); h.postDelayed(this, 1000); }
    };
    // los equipos pueden llegar del móvil con esta pantalla abierta
    private final SharedPreferences.OnSharedPreferenceChangeListener changed = (sp, key) -> {
        if ("blanco".equals(key) || "color".equals(key) || "goals".equals(key) || "finished".equals(key))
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
        undoArmed = false;
        finishArmed = false;
        resumeArmed = false;
        store.listen(changed);
        render();
        Sync.push(this);   // el móvil siempre tiene el partido al día
    }

    @Override protected void onPause() {
        super.onPause();
        store.unlisten(changed);
        h.removeCallbacks(tick);
    }

    private void render() {
        h.removeCallbacksAndMessages(null);   // también los "toca otra vez" pendientes
        undoArmed = finishArmed = resumeArmed = false;
        h.post(tick);
        LinearLayout col = Ui.screen(this);
        timerBtn = null;

        Ui.scoreboard(col, store.score());
        status = Ui.text(col, "", 14, Ui.TEXT_DIM, false);

        boolean finished = store.finished();
        boolean teams = store.hasTeams();

        if (finished) {
            status.setText("✅ Partido finalizado");
            status.setTextColor(Ui.OK_TEXT);
            if (teams) {
                Ui.button(col, "▶ Empezar partido nuevo", Ui.GREEN_BG, Ui.TEXT, 56).setOnClickListener(v -> {
                    store.newMatch(false);
                    Toast.makeText(this, "Partido nuevo 0-0", Toast.LENGTH_SHORT).show();
                    render();
                });
            } else {
                Ui.text(col, "Pega en el móvil la lista del próximo partido: los equipos llegan solos.",
                        14, Ui.TEXT_DIM, false);
                Ui.button(col, "📲 Cargar equipos", Ui.GREEN_BG, Ui.TEXT, 56)
                        .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
            }
            Ui.button(col, "Resumen", Ui.GREY_BG, Ui.TEXT, 48)
                    .setOnClickListener(v -> startActivity(new Intent(this, SummaryActivity.class)));
            Ui.section(col, "Si te equivocaste");
            Button r = Ui.button(col, "Reanudar este partido", Ui.GREY_BG, Ui.TEXT, 48);
            r.setOnClickListener(v -> {
                if (!resumeArmed) { arm(r, "¿Reanudar? Toca otra vez", () -> resumeArmed = false); resumeArmed = true; return; }
                resumeArmed = false;
                store.resume();
                render();
            });
            Ui.button(col, "Reenviar al historial", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> {
                Sync.saveMatch(this, store.matchJson());
                Toast.makeText(this, "Reenviado al móvil", Toast.LENGTH_SHORT).show();
            });
            Ui.button(col, "Equipos", Ui.GREY_BG, Ui.TEXT, 48)
                    .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
            return;
        }

        if (!teams) {
            status.setText("Sin equipos");
            Ui.text(col, "Pega la lista en la app del móvil: los equipos llegan solos al reloj.", 14, Ui.TEXT_DIM, false);
            Ui.button(col, "📲 Cargar equipos", Ui.GREEN_BG, Ui.TEXT, 56)
                    .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
            Ui.section(col, "Portero");
            keeperButtons(col);
            return;
        }

        // ---------- lo que se usa jugando: siempre arriba y en el mismo orden ----------
        Ui.button(col, "🎤 DICTAR GOL", Ui.GREEN_BG, Ui.TEXT, 60).setOnClickListener(v -> dictate());
        Ui.button(col, "GOL BLANCO", Ui.WHITE_BG, Ui.WHITE_FG, 60).setOnClickListener(v -> goal(Store.BLANCO));
        Ui.button(col, "GOL COLOR", Ui.COLOR_BG, Ui.COLOR_FG, 60).setOnClickListener(v -> goal(Store.COLOR));
        Ui.section(col, "Portero");
        keeperButtons(col);

        // ---------- último gol: corregirlo ----------
        JSONObject last = store.lastGoal();
        if (last != null) {
            String a = last.optString("a"), t = last.optString("t"), s = last.optString("s");
            Ui.section(col, "Último gol");
            Ui.text(col, last.optInt("m") + "' " + s + (a.isEmpty() ? "" : " (asist. " + a + ")"),
                    15, Ui.textColor(t), true);
            if (a.isEmpty())
                Ui.button(col, "+ Poner asistencia", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v ->
                        startActivity(new Intent(this, PickActivity.class).putExtra("team", t).putExtra("scorer", s)));
            Button u = Ui.button(col, "Deshacer gol de " + s, Ui.GREY_BG, Ui.TEXT, 48);
            u.setOnClickListener(v -> {
                if (!undoArmed) { arm(u, "¿Borrar gol de " + s + "? Toca otra vez", () -> undoArmed = false); undoArmed = true; return; }
                undoArmed = false;
                JSONObject g = store.undo();
                if (g != null) Toast.makeText(this, "Borrado gol de " + g.optString("s"), Toast.LENGTH_SHORT).show();
                render();
            });
        }

        // ---------- partido ----------
        Ui.section(col, "Partido");
        Ui.button(col, "📊 Resumen", Ui.GREY_BG, Ui.TEXT, 48)
                .setOnClickListener(v -> startActivity(new Intent(this, SummaryActivity.class)));
        // finalizar: guarda día, equipos y resumen en el historial del móvil
        if (store.inProgress()) {
            Button f = Ui.button(col, "🏁 Finalizar partido", Ui.GREY_BG, Ui.TEXT, 48);
            f.setOnClickListener(v -> {
                if (!finishArmed) { arm(f, "¿Terminar? Toca otra vez", () -> finishArmed = false); finishArmed = true; return; }
                finishArmed = false;
                GoalkeeperTimer.stop(this);
                Sync.saveMatch(this, store.finish());
                Toast.makeText(this, "Partido guardado en el móvil", Toast.LENGTH_SHORT).show();
                render();
            });
        }

        // ---------- ajustes ----------
        Ui.section(col, "Ajustes");
        Ui.button(col, "👥 Equipos / Nuevo partido", Ui.GREY_BG, Ui.TEXT, 48)
                .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
        Button auto = Ui.button(col, "", Ui.GREY_BG, Ui.TEXT, 56);
        autoText(auto);
        auto.setOnClickListener(v -> { GoalkeeperTimer.setAuto(this, !GoalkeeperTimer.auto(this)); autoText(auto); });
    }

    private void autoText(Button b) {
        boolean on = GoalkeeperTimer.auto(this);
        b.setText("Portero: reinicio automático\n" + (on ? "SÍ ✓" : "NO ✗"));
        b.setTextSize(14);
        // TalkBack: "Portero: reinicio automático, activado" (como un interruptor)
        b.setContentDescription("Portero: reinicio automático, " + (on ? "activado" : "desactivado"));
    }

    /** Botón de confirmación: lo pone en rojo y, si no se vuelve a tocar en 3 s, vuelve a como estaba. */
    private void arm(Button b, String text, Runnable disarm) {
        Ui.arm(b, text);
        h.postDelayed(() -> { disarm.run(); render(); }, 3000);
    }

    private void keeperButtons(LinearLayout col) {
        timerBtn = Ui.button(col, "", Ui.GREY_BG, Ui.TEXT, 60);
        timerBtn.setOnClickListener(v -> { GoalkeeperTimer.start(this); h.postDelayed(this::updateTimer, 200); });
        timerStop = Ui.button(col, "Parar portero", Ui.GREY_BG, Ui.TEXT, 48);
        timerStop.setOnClickListener(v -> { GoalkeeperTimer.stop(this); h.postDelayed(this::updateTimer, 200); });
        updateTimer();
    }

    private void updateTimer() {
        if (status != null && !store.finished() && store.hasTeams())
            setIfChanged(status, store.start() != 0 ? "⏱ Minuto " + store.minuteNow() : "Partido preparado (empieza con el 1.er gol o el portero)");
        if (timerBtn == null) return;
        long end = GoalkeeperTimer.end(this);
        GradientDrawable bg = (GradientDrawable) timerBtn.getBackground();
        if (end == 0) {
            timerBtn.setText("🧤 Iniciar portero 5'");
            bg.setColor(Ui.GREY_BG);
            timerStop.setVisibility(View.GONE);
            return;
        }
        timerStop.setVisibility(View.VISIBLE);
        if (GoalkeeperTimer.ringing(this)) {
            timerBtn.setText("🧤 ¡CAMBIO!\nToca para reiniciar 5'");
            bg.setColor(Ui.RED_BG);
        } else {
            long s = Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
            timerBtn.setText(String.format(java.util.Locale.ROOT, "🧤 %d:%02d\nToca para reiniciar 5'", s / 60, s % 60));
            bg.setColor(Ui.GREY_BG);
        }
    }

    /** No reescribir el mismo texto cada segundo (TalkBack lo volvería a leer). */
    private static void setIfChanged(TextView t, String s) { if (!s.contentEquals(t.getText())) t.setText(s); }

    private void dictate() {
        if (!store.hasTeams()) {
            Toast.makeText(this, "Pon primero los equipos", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, TeamsActivity.class));
            return;
        }
        startActivity(new Intent(this, VoiceActivity.class));
    }

    private void goal(String team) {
        if (store.team(team).isEmpty()) {
            Toast.makeText(this, "Equipo " + Ui.name(team) + " sin jugadores", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, TeamsActivity.class));
            return;
        }
        startActivity(new Intent(this, PickActivity.class).putExtra("team", team));
    }
}
