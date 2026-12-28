package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import java.util.List;

/**
 * Gol con botones, en 2 toques:
 *  1. "GOL de:" elegir goleador: el gol se guarda ya (si cierras aquí, queda sin asistencia).
 *     Abajo: "Autogol" (elegir el jugador rival que la metió en propia puerta) y "Dictar".
 *  2. "Asistencia de:" (extra "scorer"): elegir asistente; al final, "Sin asistencia" y "Penalti (P)".
 * Con extra "index" (desde la cronología) se cambia la asistencia de ese gol (o se marca como penalti).
 */
public class PickActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store store = new Store(this);
        String team = getIntent().getStringExtra("team");
        String scorer = getIntent().getStringExtra("scorer");
        boolean ownGoal = getIntent().getBooleanExtra("og", false);
        int index = getIntent().getIntExtra("index", -1);
        LinearLayout col = Ui.screen(this);
        String rival = Store.BLANCO.equals(team) ? Store.COLOR : Store.BLANCO;

        if (ownGoal) {
            // autogol a favor de "team": lo metió un jugador del equipo rival
            Ui.text(col, "Autogol de:", 16, Ui.ERR_TEXT, true);
            Ui.playerGrid(col, store.team(rival), rival, p -> {
                store.addGoal(team, p, null, true);
                Ui.goalVibe(this, team);
                ConfirmActivity.show(this, team, p, null, true);
                finish();
            });
            return;
        }

        if (scorer == null) {
            Ui.text(col, "GOL de:", 16, Ui.textColor(team), true);
            Ui.playerGrid(col, store.team(team), team, p -> {
                store.addGoal(team, p, null);
                Ui.goalVibe(this, team);
                startActivity(Ui.keepFace(this, new Intent(this, PickActivity.class).putExtra("team", team).putExtra("scorer", p)));
                finish();
            });
            if (!store.team(rival).isEmpty())
                Ui.button(col, "Autogol", Ui.RED_BG, Ui.TEXT, 48).setOnClickListener(v -> {
                    startActivity(Ui.keepFace(this, new Intent(this, PickActivity.class).putExtra("team", team).putExtra("og", true)));
                    finish();
                });
            Ui.button(col, "Dictar", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> {
                startActivity(Ui.keepFace(this, new Intent(this, VoiceActivity.class).putExtra("team", team)));
                finish();
            });
            return;
        }

        Ui.text(col, "Asistencia de:", 16, Ui.TEXT, true);
        List<String> mates = store.team(team);
        mates.remove(scorer);
        Ui.playerGrid(col, mates, team, p -> {
            if (index >= 0) { store.setAssistAt(index, p); finish(); return; }
            store.setLastAssist(scorer, p);
            done(team, scorer, p, false);
        });
        Ui.button(col, "Sin asistencia", Ui.GREY_BG, Ui.TEXT, 52).setOnClickListener(v -> {
            if (index >= 0) { store.setAssistAt(index, null); finish(); return; }
            done(team, scorer, null, false);
        });
        Ui.button(col, "Penalti (P)", Ui.GREY_BG, Ui.TEXT, 52).setOnClickListener(v -> {
            if (index >= 0) { store.setPenaltyAt(index); finish(); return; }
            store.setLastPenalty(scorer);
            done(team, scorer, null, true);
        });
    }

    private void done(String team, String scorer, String assist, boolean penalty) {
        ConfirmActivity.show(this, team, scorer, assist, false, penalty);
        finish();
    }
}
