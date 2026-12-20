package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONObject;

/** Marcador + botones de gol. */
public class MainActivity extends Activity {
    private Store store;
    private boolean undoArmed = false;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
    }

    @Override protected void onResume() {
        super.onResume();
        undoArmed = false;
        render();
        Sync.push(this);   // el móvil siempre tiene el partido al día
    }

    private void render() {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Blanco  " + store.score(Store.BLANCO) + " - " + store.score(Store.COLOR) + "  Color",
                20, 0xFFFFFFFF, true);
        if (store.start() != 0) Ui.text(col, "min " + store.minuteNow(), 12, 0xFFAAAAAA, false);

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
                    ((android.graphics.drawable.GradientDrawable) u.getBackground()).setColor(Ui.RED_BG);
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
        Ui.button(col, "Equipos / Nuevo partido", Ui.GREY_BG, 0xFFFFFFFF, 44)
                .setOnClickListener(v -> startActivity(new Intent(this, TeamsActivity.class)));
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
