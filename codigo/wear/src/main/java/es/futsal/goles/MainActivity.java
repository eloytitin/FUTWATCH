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

        Ui.text(col, "Blanco          Color", 12, 0xFFAAAAAA, true);
        Ui.text(col, store.score(Store.BLANCO) + " - " + store.score(Store.COLOR), 34, 0xFFFFFFFF, true);
        status = Ui.text(col, "", 12, 0xFFAAAAAA, false);

        boolean finished = store.finished();
        boolean teams = store.hasTeams();

        if (finished) {
            status.setText("✅ Partido finalizado");
            status.setTextColor(0xFF81C784);
            if (teams) {
                Ui.button(col, "▶ Empezar partido nuevo", Ui.GREEN_BG, 0xFFFFFFFF, 56).setOnClickListener(v -> {
                    store.newMatch(false);
                    Toast.makeText(this, "Partido nuevo 0-0", Toast.LENGTH_SHORT).show();
                    render();
                });
            } else {
                Ui.text(col, "Pega en el móvil la lista del próximo partido: los equipos llegan solos.",
                        12, 0xFFAAAAAA, false);
                Ui.button(col, "📲 Cargar equipos", Ui.GREEN_BG, 0xFFFFFFFF, 56)
                        .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
            }
            Ui.button(col, "Resumen", Ui.GREY_BG, 0xFFFFFFFF, 44)
                    .setOnClickListener(v -> startActivity(new Intent(this, SummaryActivity.class)));
            Ui.button(col, "Reenviar al historial", Ui.GREY_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> {
                Sync.saveMatch(this, store.matchJson());
                Toast.makeText(this, "Reenviado al móvil", Toast.LENGTH_SHORT).show();
            });
            Button r = Ui.button(col, "Reanudar este partido", Ui.GREY_BG, 0xFFFFFFFF, 44);
            r.setOnClickListener(v -> {
                if (!resumeArmed) { arm(r, "¿Reanudar? Toca otra vez", () -> resumeArmed = false); resumeArmed = true; return; }
                resumeArmed = false;
                store.resume();
                render();
            });
            Ui.button(col, "Equipos", Ui.GREY_BG, 0xFFFFFFFF, 44)
                    .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
            return;
        }

        if (!teams) {
            status.setText("Sin equipos");
            Ui.text(col, "Pega la lista en la app del móvil: los equipos llegan solos al reloj.", 12, 0xFFAAAAAA, false);
            Ui.button(col, "📲 Cargar equipos", Ui.GREEN_BG, 0xFFFFFFFF, 56)
                    .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
            keeperButtons(col);
            return;
        }

        // ---------- lo que se usa jugando ----------
        Ui.button(col, "🎤 DICTAR GOL", Ui.GREEN_BG, 0xFFFFFFFF, 60).setOnClickListener(v -> dictate());
        Ui.button(col, "GOL BLANCO", Ui.WHITE_BG, Ui.WHITE_FG, 60).setOnClickListener(v -> goal(Store.BLANCO));
        Ui.button(col, "GOL COLOR", Ui.COLOR_BG, Ui.COLOR_FG, 60).setOnClickListener(v -> goal(Store.COLOR));
        keeperButtons(col);

        // ---------- lo demás ----------
        JSONObject last = store.lastGoal();
        if (last != null) {
            String a = last.optString("a");
            Ui.text(col, "Último: " + last.optString("s") + (a.isEmpty() ? "" : " (" + a + ")"),
                    12, 0xFFCCCCCC, false);
            if (a.isEmpty()) {
                String t = last.optString("t"), s = last.optString("s");
                Ui.button(col, "+ Asistencia al último", Ui.GREY_BG, 0xFFFFFFFF, 44).setOnClickListener(v ->
                        startActivity(new Intent(this, PickActivity.class).putExtra("team", t).putExtra("scorer", s)));
            }
            Button u = Ui.button(col, "Deshacer último", Ui.GREY_BG, 0xFFFFFFFF, 44);
            u.setOnClickListener(v -> {
                if (!undoArmed) { arm(u, "¿Borrar? Toca otra vez", () -> undoArmed = false); undoArmed = true; return; }
                undoArmed = false;
                JSONObject g = store.undo();
                if (g != null) Toast.makeText(this, "Borrado gol de " + g.optString("s"), Toast.LENGTH_SHORT).show();
                render();
            });
        }

        Ui.button(col, "Resumen", Ui.GREY_BG, 0xFFFFFFFF, 44)
                .setOnClickListener(v -> startActivity(new Intent(this, SummaryActivity.class)));

        // ---------- finalizar: guarda día, equipos y resumen en el historial del móvil ----------
        if (store.start() != 0 || store.goals().length() > 0) {
            Button f = Ui.button(col, "🏁 Finalizar partido", Ui.GREY_BG, 0xFFFFFFFF, 44);
            f.setOnClickListener(v -> {
                if (!finishArmed) { arm(f, "¿Terminar? Toca otra vez", () -> finishArmed = false); finishArmed = true; return; }
                finishArmed = false;
                GoalkeeperTimer.stop(this);
                Sync.saveMatch(this, store.finish());
                Toast.makeText(this, "Partido guardado en el móvil", Toast.LENGTH_SHORT).show();
                render();
            });
        }

        Ui.button(col, "Equipos / Nuevo partido", Ui.GREY_BG, 0xFFFFFFFF, 44)
                .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
        Button auto = Ui.button(col, "", Ui.GREY_BG, 0xFFFFFFFF, 44);
        autoText(auto);
        auto.setOnClickListener(v -> { GoalkeeperTimer.setAuto(this, !GoalkeeperTimer.auto(this)); autoText(auto); });
    }

    private void autoText(Button b) {
        b.setText(GoalkeeperTimer.auto(this) ? "Portero: reinicio auto ✓" : "Portero: reinicio auto ✗");
    }

    /** Botón de confirmación: lo pone en rojo y, si no se vuelve a tocar en 3 s, vuelve a como estaba. */
    private void arm(Button b, String text, Runnable disarm) {
        b.setText(text);
        ((GradientDrawable) b.getBackground()).setColor(Ui.RED_BG);
        h.postDelayed(() -> { disarm.run(); render(); }, 3000);
    }

    private void keeperButtons(LinearLayout col) {
        timerBtn = Ui.button(col, "", Ui.GREY_BG, 0xFFFFFFFF, 48);
        timerBtn.setOnClickListener(v -> { GoalkeeperTimer.start(this); h.postDelayed(this::updateTimer, 200); });
        timerStop = Ui.button(col, "Parar portero", Ui.GREY_BG, 0xFFFFFFFF, 40);
        timerStop.setOnClickListener(v -> { GoalkeeperTimer.stop(this); h.postDelayed(this::updateTimer, 200); });
        updateTimer();
    }

    private void updateTimer() {
        if (status != null && !store.finished() && store.hasTeams())
            status.setText(store.start() != 0 ? "min " + store.minuteNow() : "Partido preparado");
        if (timerBtn == null) return;
        long end = GoalkeeperTimer.end(this);
        GradientDrawable bg = (GradientDrawable) timerBtn.getBackground();
        if (end == 0) {
            timerBtn.setText("🧤 Portero 5'");
            bg.setColor(Ui.GREY_BG);
            timerStop.setVisibility(View.GONE);
            return;
        }
        timerStop.setVisibility(View.VISIBLE);
        if (GoalkeeperTimer.ringing(this)) {
            timerBtn.setText("🧤 ¡CAMBIO! Reiniciar");
            bg.setColor(Ui.RED_BG);
        } else {
            long s = Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
            timerBtn.setText(String.format("🧤 %d:%02d · Reiniciar", s / 60, s % 60));
            bg.setColor(Ui.GREY_BG);
        }
    }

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
