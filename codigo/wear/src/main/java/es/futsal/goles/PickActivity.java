package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

/**
 * Gol con botones, en 2 toques:
 *  1. elegir goleador: el gol se guarda ya (si cierras aquí, queda sin asistencia);
 *  2. con extra "scorer": elegir asistente o "Sin asistencia".
 */
public class PickActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store store = new Store(this);
        String team = getIntent().getStringExtra("team");
        String scorer = getIntent().getStringExtra("scorer");
        LinearLayout col = Ui.screen(this);

        if (scorer == null) {
            Ui.text(col, "Gol " + Ui.name(team), 16, Ui.textColor(team), true);
            Ui.text(col, "¿Quién marca?", 16, Ui.TEXT, true);
            Ui.playerGrid(col, store.team(team), team, p -> {
                store.addGoal(team, p, null);
                Ui.goalVibe(this, team);
                startActivity(new Intent(this, PickActivity.class).putExtra("team", team).putExtra("scorer", p));
                finish();
            });
            Ui.button(col, "🎤 Dictar", Ui.GREEN_BG, Ui.TEXT, 48).setOnClickListener(v -> {
                startActivity(new Intent(this, VoiceActivity.class).putExtra("team", team));
                finish();
            });
        } else {
            int[] sc = store.score();
            Ui.text(col, "✓ Gol de " + scorer + " guardado · " + sc[0] + "-" + sc[1], 14, Ui.textColor(team), true);
            Ui.text(col, "¿Quién dio la asistencia?", 16, Ui.TEXT, true);
            Ui.button(col, "Sin asistencia", Ui.GREY_BG, Ui.TEXT, 52).setOnClickListener(v -> done(team, scorer, null));
            java.util.List<String> mates = store.team(team);
            mates.remove(scorer);
            Ui.playerGrid(col, mates, team, p -> {
                store.setLastAssist(scorer, p);
                done(team, scorer, p);
            });
        }
    }

    private void done(String team, String scorer, String assist) {
        ConfirmActivity.show(this, team, scorer, assist);
        finish();
    }
}
