package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

/**
 * Jugadores conocidos. Toca un nombre para cambiarlo: sin equipo -> Blanco -> Color.
 * Mantén pulsado para borrarlo de la lista.
 */
public class TeamsActivity extends Activity {
    private Store store;
    private boolean newArmed = false;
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
        b.setText(text);
        ((GradientDrawable) b.getBackground()).setColor(Ui.RED_BG);
        h.postDelayed(this::render, 3000);
    }

    private void render() {
        h.removeCallbacksAndMessages(null);
        newArmed = false;
        deleteArmed = null;
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Equipos", 18, 0xFFFFFFFF, true);
        Ui.text(col, "Blanco " + store.team(Store.BLANCO).size() + " · Color " + store.team(Store.COLOR).size(),
                12, 0xFFAAAAAA, false);

        Ui.text(col, "Envíalos desde la app del móvil\no por Wi-Fi:", 11, 0xFFAAAAAA, false);
        Ui.button(col, "📲 Cargar por Wi-Fi", Ui.GREEN_BG, 0xFFFFFFFF, 48)
                .setOnClickListener(v -> startActivity(new Intent(this, ReceiveActivity.class)));
        Ui.button(col, "+ Añadir a Blanco", Ui.WHITE_BG, Ui.WHITE_FG, 44).setOnClickListener(v -> add(Store.BLANCO));
        Ui.button(col, "+ Añadir a Color", Ui.COLOR_BG, Ui.COLOR_FG, 44).setOnClickListener(v -> add(Store.COLOR));

        if (!store.roster().isEmpty())
            Ui.text(col, "Toca: cambiar equipo\nMantén y toca otra vez: borrar", 11, 0xFFAAAAAA, false);
        for (String p : store.roster()) {
            String t = store.teamOf(p);
            int bg = t == null ? Ui.GREY_BG : Ui.bg(t);
            int fg = t == null ? 0xFF999999 : Ui.fg(t);
            Button btn = Ui.button(col, p + (t == null ? "  —" : ""), bg, fg, 44);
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

        if (!store.team(Store.BLANCO).isEmpty() || !store.team(Store.COLOR).isEmpty())
            Ui.button(col, "Quitar a todos del equipo", Ui.GREY_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> {
                store.clearTeams();
                render();
            });

        Button nb = Ui.button(col, "EMPEZAR PARTIDO", Ui.GREEN_BG, 0xFFFFFFFF, 52);
        nb.setOnClickListener(v -> {
            if (store.goals().length() > 0 && !store.finished() && !newArmed) {
                arm(nb, "Borra los goles. ¿Seguro?");
                newArmed = true;
                return;
            }
            store.newMatch();
            Toast.makeText(this, "Partido nuevo 0-0", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void add(String team) {
        Intent i = new Intent(this, AddActivity.class);
        i.putExtra("team", team);
        startActivity(i);
    }
}
