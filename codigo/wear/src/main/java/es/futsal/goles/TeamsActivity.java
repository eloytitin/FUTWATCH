package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

/**
 * Configurar partido. Los equipos llegan solos desde la app del móvil; aquí se pueden añadir a mano y
 * cambiar de equipo (toca un nombre: sin equipo -> Blanco -> Color; mantén pulsado para borrarlo).
 * Con jugadores en los dos equipos aparece "Iniciar partido".
 */
public class TeamsActivity extends Activity {
    private Store store;
    private boolean clearArmed = false;
    private String deleteArmed = null;   // jugador pendiente de confirmar el borrado
    private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());

    @Override protected void onCreate(Bundle b) { super.onCreate(b); store = new Store(this); }
    // los equipos pueden llegar desde el móvil mientras esta pantalla está abierta
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener changed = (sp, key) -> {
        if ("blanco".equals(key) || "color".equals(key) || "roster".equals(key)) render();
    };
    @Override protected void onResume() { super.onResume(); store.listen(changed); render(); }
    @Override protected void onPause() { super.onPause(); store.unlisten(changed); h.removeCallbacksAndMessages(null); }

    /** Igual que en el marcador: rojo y "toca otra vez"; a los 3 s sin tocar, vuelve a como estaba. */
    private void arm(Button b, String text) {
        Ui.arm(b, text);
        h.postDelayed(this::render, 3000);
    }

    private void render() {
        h.removeCallbacksAndMessages(null);
        clearArmed = false;
        deleteArmed = null;
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Configurar partido", 16, Ui.TEXT, true);
        Ui.text(col, "Blanco " + store.team(Store.BLANCO).size() + " · Color " + store.team(Store.COLOR).size(),
                14, Ui.TEXT_DIM, false);

        Ui.section(col, "Cargar equipos");
        Ui.text(col, "Lo normal: llegan solos desde la app del móvil", 13, Ui.TEXT_DIM, false);
        Ui.button(col, "+ Jugadores Blanco", Ui.WHITE_BG, Ui.WHITE_FG, 48).setOnClickListener(v -> add(Store.BLANCO));
        Ui.button(col, "+ Jugadores Color", Ui.COLOR_BG, Ui.COLOR_FG, 48).setOnClickListener(v -> add(Store.COLOR));

        if (!store.roster().isEmpty()) {
            Ui.section(col, "Jugadores");
            Ui.text(col, "Toca: cambiar de equipo (Blanco → Color → ninguno).\nMantén pulsado y toca otra vez: borrar.",
                    13, Ui.TEXT_DIM, false);
        }
        for (String p : store.roster()) {
            String t = store.teamOf(p);
            int bg = t == null ? Ui.GREY_BG : Ui.bg(t);
            int fg = t == null ? Ui.TEXT_DIM : Ui.fg(t);
            // el equipo va también en texto, no solo en el color del botón
            String label = (t == null ? "— " : Store.BLANCO.equals(t) ? "⚪ " : "🟠 ") + p;
            Button btn = Ui.button(col, label, bg, fg, 48);
            btn.setContentDescription(p + ", " + (t == null ? "sin equipo" : "equipo " + Ui.name(t))
                    + ". Toca para cambiar de equipo");
            btn.setOnClickListener(v -> {
                if (p.equals(deleteArmed)) {
                    store.removePlayer(p);
                    Toast.makeText(this, p + " borrado", Toast.LENGTH_SHORT).show();
                    render();
                    return;
                }
                String next = t == null ? Store.BLANCO : Store.BLANCO.equals(t) ? Store.COLOR : null;
                store.setTeam(p, next);
                render();
            });
            btn.setOnLongClickListener(v -> {
                deleteArmed = p;
                arm(btn, "¿Borrar a " + p + "? Toca");
                return true;
            });
        }

        if (store.hasTeams()) {
            Button clr = Ui.button(col, "Quitar a todos del equipo", Ui.GREY_BG, Ui.TEXT, 48);
            clr.setOnClickListener(v -> {
                if (!clearArmed) { arm(clr, "¿Vaciar equipos? Toca otra vez"); clearArmed = true; return; }
                store.clearTeams();
                render();
            });
        }

        // ajustes: aquí y no durante el partido
        Ui.section(col, "Ajustes");
        Button vib = Ui.button(col, "", Ui.GREY_BG, Ui.TEXT, 56);
        vibText(vib);
        vib.setOnClickListener(v -> {
            int l = (GoalkeeperTimer.level(this) + 1) % GoalkeeperTimer.LEVELS.length;
            GoalkeeperTimer.setLevel(this, l);
            vibText(vib);
            GoalkeeperTimer.preview(this, l);   // para notar cómo vibra
        });

        if (store.teamsReady()) startButton(col);
        else Ui.text(col, "Iniciar partido aparece con jugadores en los dos equipos", 13, Ui.TEXT_DIM, false);
    }

    private void startButton(LinearLayout col) {
        Ui.button(col, "▶ INICIAR PARTIDO", Ui.GREEN_BG, Ui.TEXT, 60).setOnClickListener(v -> {
            store.startMatch();
            GoalkeeperTimer.start(this);   // la cuenta atrás del portero empieza con el partido
            Toast.makeText(this, "Partido iniciado 0-0", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void vibText(Button b) {
        String l = GoalkeeperTimer.LEVELS[GoalkeeperTimer.level(this)];
        b.setText("Vibración del portero\n" + l.toUpperCase() + " (toca para cambiar)");
        b.setTextSize(14);
        b.setContentDescription("Vibración del cambio de portero: " + l + ". Toca para cambiar");
    }

    private void add(String team) {
        Intent i = new Intent(this, AddActivity.class);
        i.putExtra("team", team);
        startActivity(i);
    }
}
