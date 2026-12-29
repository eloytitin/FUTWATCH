package es.futsal.goles;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import java.util.List;

/**
 * Dictar el gol: "gol de Juan, asistencia de Pedro".
 * Extra opcional "team": si viene, solo busca en ese equipo.
 */
public class VoiceActivity extends DictationActivity {
    private Store store;
    private String team;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        team = getIntent().getStringExtra("team");
        listen();
    }

    private void listen() {
        dictate("Di: \"Juan, asistencia de Pedro\"\no \"Juan sin asistencia\"", "Goleador y asistente");
    }

    @Override void cancelled() { finish(); }

    // ---------- interpretar y confirmar ----------
    @Override void heard(List<String> heard) {
        if (heard == null || heard.isEmpty()) { showFail(null); return; }
        for (String h : heard) {
            Voice.Result r = Voice.parse(h, store.team(Store.BLANCO), store.team(Store.COLOR), team);
            if (r != null) { confirm(r, h); return; }
        }
        showFail(heard.get(0));
    }

    private void confirm(Voice.Result r, String heard) {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "\"" + heard + "\"", 11, Ui.TEXT_DIM, false);
        Ui.text(col, "Gol " + Ui.name(r.team), 14, Ui.textColor(r.team), true);
        Ui.text(col, r.scorer, 20, Ui.TEXT, true);
        Ui.text(col, r.assist == null ? "sin asistencia" : "asist. " + r.assist, 15, Ui.TEXT, false);
        Ui.button(col, "✓ Guardar", Ui.GREEN_BG, Ui.TEXT, 56).setOnClickListener(v -> {
            store.addGoal(r.team, r.scorer, r.assist);
            Ui.goalVibe(this, r.team);
            ConfirmActivity.show(this, r.team, r.scorer, r.assist);
            finish();
        });
        Ui.button(col, "🎤 Repetir", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> listen());
        Ui.button(col, "Elegir a mano", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> manual(r.team));
        Ui.button(col, "Cancelar", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> finish());
    }

    private void showFail(String heard) {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "No te he entendido", 16, Ui.TEXT, true);
        if (heard != null) Ui.text(col, "\"" + heard + "\"", 12, Ui.TEXT_DIM, false);
        Ui.button(col, "🎤 Repetir", Ui.GREEN_BG, Ui.TEXT, 52).setOnClickListener(v -> listen());
        if (team != null) Ui.button(col, "Elegir a mano", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> manual(team));
        else {
            Ui.button(col, "Gol Blanco a mano", Ui.WHITE_BG, Ui.WHITE_FG, 48).setOnClickListener(v -> manual(Store.BLANCO));
            Ui.button(col, "Gol Color a mano", Ui.COLOR_BG, Ui.COLOR_FG, 48).setOnClickListener(v -> manual(Store.COLOR));
        }
        Ui.button(col, "Cancelar", Ui.RED_BG, Ui.TEXT, 48).setOnClickListener(v -> finish());
    }

    private void manual(String t) {
        Intent i = Ui.keepFace(this, new Intent(this, PickActivity.class));
        i.putExtra("team", t);
        startActivity(i);
        finish();
    }
}
