package es.futsal.goles;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;

/** Marcador + botones de gol + cronómetro del portero + finalizar partido. */
public class MainActivity extends Activity {
    private Store store;
    private boolean undoArmed = false, finishArmed = false;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Button timerBtn;
    private TextView timerTxt;
    private Button timerStop;
    private final Runnable tick = new Runnable() {
        @Override public void run() { updateTimer(); h.postDelayed(this, 1000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        // para ver el aviso del portero con la app cerrada (Android 13+)
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    @Override protected void onResume() {
        super.onResume();
        undoArmed = false;
        finishArmed = false;
        render();
        Sync.push(this);   // el móvil siempre tiene el partido al día
        h.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        h.removeCallbacks(tick);
    }

    private void render() {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Blanco  " + store.score(Store.BLANCO) + " - " + store.score(Store.COLOR) + "  Color",
                20, 0xFFFFFFFF, true);
        if (store.finished()) Ui.text(col, "✅ Partido finalizado", 12, 0xFF81C784, true);
        else if (store.start() != 0) Ui.text(col, "min " + store.minuteNow(), 12, 0xFFAAAAAA, false);

        // ---------- cronómetro del portero ----------
        timerTxt = Ui.text(col, "", 13, 0xFFFFD54F, true);
        timerBtn = Ui.button(col, "", Ui.GREY_BG, 0xFFFFFFFF, 48);
        timerBtn.setOnClickListener(v -> { GoalkeeperTimer.start(this); h.postDelayed(this::updateTimer, 200); });
        timerStop = Ui.button(col, "Parar cronómetro", Ui.GREY_BG, 0xFFFFFFFF, 40);
        timerStop.setOnClickListener(v -> { GoalkeeperTimer.stop(this); h.postDelayed(this::updateTimer, 200); });
        updateTimer();

        Ui.button(col, "🎤 DICTAR GOL", Ui.GREEN_BG, 0xFFFFFFFF, 60).setOnClickListener(v -> {
            if (store.team(Store.BLANCO).isEmpty() && store.team(Store.COLOR).isEmpty()) {
                Toast.makeText(this, "Pon primero los equipos", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, TeamsActivity.class));
                return;
            }
            startActivity(new Intent(this, VoiceActivity.class));
        });
        Button gb = Ui.button(col, "GOL BLANCO", Ui.WHITE_BG, Ui.WHITE_FG, 60);
        gb.setOnClickListener(v -> goal(Store.BLANCO));
        Button gc = Ui.button(col, "GOL COLOR", Ui.COLOR_BG, Ui.COLOR_FG, 60);
        gc.setOnClickListener(v -> goal(Store.COLOR));

        JSONObject last = store.lastGoal();
        if (last != null) {
            String a = last.optString("a");
            Ui.text(col, "Último: " + last.optString("s") + (a.isEmpty() ? "" : " (" + a + ")"),
                    12, 0xFFCCCCCC, false);
            Button u = Ui.button(col, "Deshacer último", Ui.GREY_BG, 0xFFFFFFFF, 44);
            u.setOnClickListener(v -> {
                if (!undoArmed) {
                    undoArmed = true;
                    u.setText("¿Borrar? Toca otra vez");
                    ((GradientDrawable) u.getBackground()).setColor(Ui.RED_BG);
                    h.postDelayed(() -> { if (undoArmed) { undoArmed = false; render(); } }, 3000);
                } else {
                    undoArmed = false;
                    JSONObject g = store.undo();
                    if (g != null) Toast.makeText(this, "Borrado gol de " + g.optString("s"), Toast.LENGTH_SHORT).show();
                    render();
                }
            });
        }

        Ui.button(col, "Resumen", Ui.GREY_BG, 0xFFFFFFFF, 44)
                .setOnClickListener(v -> startActivity(new Intent(this, SummaryActivity.class)));

        // ---------- finalizar: guarda día, equipos y resumen en el historial del móvil ----------
        if (store.start() != 0 || store.goals().length() > 0) {
            Button f = Ui.button(col, store.finished() ? "Reenviar al historial" : "🏁 Finalizar partido",
                    Ui.GREY_BG, 0xFFFFFFFF, 44);
            f.setOnClickListener(v -> {
                if (!store.finished() && !finishArmed) {
                    finishArmed = true;
                    f.setText("¿Terminar? Toca otra vez");
                    ((GradientDrawable) f.getBackground()).setColor(Ui.RED_BG);
                    h.postDelayed(() -> { if (finishArmed) { finishArmed = false; render(); } }, 3000);
                    return;
                }
                finishArmed = false;
                GoalkeeperTimer.stop(this);
                Sync.saveMatch(this, store.finish());
                Toast.makeText(this, "Partido guardado en el móvil", Toast.LENGTH_SHORT).show();
                render();
            });
        }

        Ui.button(col, "Equipos / Nuevo partido", Ui.GREY_BG, 0xFFFFFFFF, 44)
                .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
    }

    private void updateTimer() {
        if (timerBtn == null) return;
        long end = GoalkeeperTimer.end(this);
        GradientDrawable bg = (GradientDrawable) timerBtn.getBackground();
        if (end == 0) {
            timerTxt.setText("");
            timerTxt.setVisibility(android.view.View.GONE);
            timerBtn.setText("🧤 Portero 5'");
            bg.setColor(Ui.GREY_BG);
            timerStop.setVisibility(android.view.View.GONE);
            return;
        }
        long left = end - System.currentTimeMillis();
        timerTxt.setVisibility(android.view.View.VISIBLE);
        timerStop.setVisibility(android.view.View.VISIBLE);
        if (left <= 0) {
            timerTxt.setText("🧤 ¡CAMBIO DE PORTERO!");
            timerBtn.setText("Reiniciar 5'");
            bg.setColor(Ui.RED_BG);
        } else {
            long s = (left + 999) / 1000;
            timerTxt.setText(String.format("🧤 Portero  %d:%02d", s / 60, s % 60));
            timerBtn.setText("Reiniciar 5'");
            bg.setColor(Ui.GREY_BG);
        }
    }

    private void goal(String team) {
        if (store.team(team).isEmpty()) {
            Toast.makeText(this, "Equipo " + Ui.name(team) + " sin jugadores", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, TeamsActivity.class));
            return;
        }
        Intent i = new Intent(this, PickActivity.class);
        i.putExtra("team", team);
        startActivity(i);
    }
}
