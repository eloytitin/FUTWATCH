package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Paso 1: elegir goleador. Paso 2 (con extra "scorer"): elegir asistente. */
public class PickActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store store = new Store(this);
        String team = getIntent().getStringExtra("team");
        String scorer = getIntent().getStringExtra("scorer");
        LinearLayout col = Ui.screen(this);

        if (scorer == null) {
            Ui.text(col, "Gol " + Ui.name(team) + "\n¿Quién marca?", 16, 0xFFFFFFFF, true);
            Ui.button(col, "🎤 Dictar", Ui.GREEN_BG, 0xFFFFFFFF, 48).setOnClickListener(v -> {
                Intent i = new Intent(this, VoiceActivity.class);
                i.putExtra("team", team);
                startActivity(i);
                finish();
            });
            for (String p : store.team(team)) {
                Ui.button(col, p, Ui.bg(team), Ui.fg(team), 48).setOnClickListener(v -> {
                    Intent i = new Intent(this, PickActivity.class);
                    i.putExtra("team", team);
                    i.putExtra("scorer", p);
                    startActivityForResult(i, 1);
                });
            }
        } else {
            Ui.text(col, "Gol de " + scorer + "\n¿Asistencia?", 16, 0xFFFFFFFF, true);
            Ui.button(col, "Sin asistencia", Ui.GREY_BG, 0xFFFFFFFF, 48)
                    .setOnClickListener(v -> save(store, team, scorer, null));
            for (String p : store.team(team)) {
                if (p.equals(scorer)) continue;
                Ui.button(col, p, Ui.bg(team), Ui.fg(team), 48)
                        .setOnClickListener(v -> save(store, team, scorer, p));
            }
        }
    }

    private void save(Store store, String team, String scorer, String assist) {
        store.addGoal(team, scorer, assist);
        Vibrator vib = getSystemService(Vibrator.class);
        if (vib != null) vib.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE));
        Toast.makeText(this, "¡Gol de " + scorer + "! " + store.score(Store.BLANCO) + "-" + store.score(Store.COLOR),
                Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res == RESULT_OK) finish();   // gol guardado: volver al marcador
    }
}
