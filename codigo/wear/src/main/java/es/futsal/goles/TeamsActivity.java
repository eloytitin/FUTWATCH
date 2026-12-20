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

    @Override protected void onCreate(Bundle b) { super.onCreate(b); store = new Store(this); }
    // los equipos pueden llegar desde el móvil mientras esta pantalla está abierta
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener changed = (sp, key) -> {
        if ("blanco".equals(key) || "color".equals(key) || "roster".equals(key)) render();
    };
    @Override protected void onResume() { super.onResume(); newArmed = false; store.listen(changed); render(); }
    @Override protected void onPause() { super.onPause(); store.unlisten(changed); }

    private void render() {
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
            Ui.text(col, "Toca: cambiar equipo\nMantén: borrar", 11, 0xFFAAAAAA, false);
        for (String p : store.roster()) {
            String t = store.teamOf(p);
            int bg = t == null ? Ui.GREY_BG : Ui.bg(t);
            int fg = t == null ? 0xFF999999 : Ui.fg(t);
            Button btn = Ui.button(col, p + (t == null ? "  —" : ""), bg, fg, 44);
            btn.setOnClickListener(v -> {
                String next = t == null ? Store.BLANCO : Store.BLANCO.equals(t) ? Store.COLOR : null;
                store.setTeam(p, next);
                render();
            });
            btn.setOnLongClickListener(v -> {
                store.removePlayer(p);
                Toast.makeText(this, p + " borrado", Toast.LENGTH_SHORT).show();
                render();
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
            if (store.goals().length() > 0 && !newArmed) {
                newArmed = true;
                nb.setText("Borra los goles. ¿Seguro?");
                ((GradientDrawable) nb.getBackground()).setColor(Ui.RED_BG);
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
