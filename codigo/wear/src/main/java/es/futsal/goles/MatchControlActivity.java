package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

/**
 * Se abre al tocar "Tiempo de partido" en la esfera: iniciar o finalizar el partido sin entrar en la app.
 *  - Sin partido y con jugadores en los dos equipos: "▶ INICIAR PARTIDO".
 *  - Con partido en marcha: marcador y "FINALIZAR PARTIDO" con doble toque ("¿Finalizar? Toca otra vez").
 * Al iniciar vuelve sola a la esfera; al finalizar pregunta antes si hay alguna anécdota.
 */
public class MatchControlActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean finishArmed = false;
    private Store store;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        finishArmed = false;
        LinearLayout col = Ui.screen(this);
        if (store.inProgress()) {
            Ui.scoreboard(col, store.score());
            Ui.text(col, "min " + store.minuteNow(), 13, Ui.TEXT_DIM, false);
            Button f = Ui.button(col, "FINALIZAR PARTIDO", Ui.RED_BG, Ui.TEXT, 56);
            f.setOnClickListener(v -> {
                if (!finishArmed) {
                    finishArmed = true;
                    Ui.arm(f, "¿Finalizar? Toca otra vez");
                    h.postDelayed(this::render, 3000);
                    return;
                }
                h.removeCallbacksAndMessages(null);
                GoalkeeperTimer.stop(this);
                Sync.saveMatch(this, store.finish());
                Toast.makeText(this, "Partido guardado", Toast.LENGTH_SHORT).show();
                AnecdoteActivity.open(this, store.matchJson().optLong("start"), true);   // al acabar vuelve a la esfera
                finish();
            });
        } else if (store.teamsReady()) {
            Ui.text(col, "Partido", 16, Ui.TEXT, true);
            Ui.text(col, "Blanco " + store.team(Store.BLANCO).size() + " · Color " + store.team(Store.COLOR).size(),
                    14, Ui.TEXT_DIM, false);
            Ui.button(col, "▶ INICIAR PARTIDO", Ui.GREEN_BG, Ui.TEXT, 60).setOnClickListener(v -> {
                store.startMatch();
                GoalkeeperTimer.start(this);   // la cuenta atrás del portero empieza con el partido
                Toast.makeText(this, "Partido iniciado 0-0", Toast.LENGTH_SHORT).show();
                back();
            });
        } else {
            Ui.text(col, "Sin equipos", 16, Ui.TEXT, true);
            Ui.text(col, "Iniciar partido aparece con jugadores en los dos equipos. Llegan desde la app del móvil.",
                    13, Ui.TEXT_DIM, false);
            Ui.button(col, "Configurar partido", Ui.GREY_BG, Ui.TEXT, 52).setOnClickListener(v -> {
                startActivity(new Intent(this, TeamsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                finish();
            });
        }
        Ui.button(col, "Volver a la esfera", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> back());
    }

    private void back() {
        Ui.toFace(this);
        finish();
    }

    @Override protected void onPause() {
        super.onPause();
        h.removeCallbacksAndMessages(null);
    }
}
