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

/** Corregir un gol de la cronología: cambiar la asistencia, marcarlo como penalti o borrarlo (pide "toca otra vez"). */
public class CorrectActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean armed = false;

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        h.removeCallbacksAndMessages(null);
        armed = false;
        Store store = new Store(this);
        int index = getIntent().getIntExtra("index", -1);
        JSONObject g = store.goals().optJSONObject(index);
        if (g == null) { finish(); return; }
        String t = g.optString("t");
        LinearLayout col = Ui.screen(this);
        Ui.text(col, g.optInt("m") + "' · Gol " + Ui.name(t), 14, Ui.textColor(t), true);
        Ui.text(col, Stats.goalText(g), 16, Ui.TEXT, true);
        if (!Stats.isOwnGoal(g))
            Ui.button(col, "Asistencia o penalti", Ui.GREY_BG, Ui.TEXT, 52).setOnClickListener(v -> {
                startActivity(new Intent(this, PickActivity.class).putExtra("team", t)
                        .putExtra("scorer", g.optString("s")).putExtra("index", index));
                finish();
            });
        Button del = Ui.button(col, "Borrar gol", Ui.GREY_BG, Ui.TEXT, 52);
        del.setOnClickListener(v -> {
            if (!armed) {
                Ui.arm(del, "¿Borrar? Toca otra vez");
                armed = true;
                h.postDelayed(this::render, 3000);
                return;
            }
            store.removeAt(index);
            Toast.makeText(this, "Gol borrado", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override protected void onPause() { super.onPause(); h.removeCallbacksAndMessages(null); }
}
