package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import java.util.List;

/**
 * Al finalizar el partido: contar por voz una o varias anécdotas, o ninguna. Cada una se guarda en cuanto se dicta,
 * así no se pierde si se baja la muñeca. Sirven para hacer la portada.
 */
public class AnecdoteActivity extends DictationActivity {
    private static final int NEW = 0, APPEND = 1, REPLACE = 2;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Anecdotes anecdotes;
    private int mode = NEW;

    /** Abre la pantalla para el último partido finalizado. */
    static void open(Activity a, long matchStart, boolean fromFace) {
        a.startActivity(new Intent(a, AnecdoteActivity.class).putExtra("start", matchStart).putExtra(Ui.FACE, fromFace));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) mode = b.getInt("mode", NEW);
        anecdotes = new Anecdotes(this, getIntent().getLongExtra("start", 0));
        home();
    }

    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("mode", mode);   // si Android cierra la app durante el dictado, el texto va a donde tocaba
    }

    private void home() {
        h.removeCallbacksAndMessages(null);
        List<String> all = anecdotes.list();
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Partido guardado ✓", 13, Ui.OK_TEXT, false);
        Ui.text(col, all.isEmpty() ? "¿Alguna anécdota?" : all.size() == 1 ? "1 anécdota" : all.size() + " anécdotas",
                18, Ui.TEXT, true);
        Ui.button(col, all.isEmpty() ? "🎤 Contar" : "🎤 Contar otra", Ui.GREEN_BG, Ui.TEXT, 56)
                .setOnClickListener(v -> tell(NEW));
        Ui.button(col, all.isEmpty() ? "No, terminar" : "Terminar", Ui.GREY_BG, Ui.TEXT, 52)
                .setOnClickListener(v -> close());
        if (all.isEmpty()) return;
        Ui.section(col, "Guardadas");
        for (int i = 0; i < all.size(); i++) {
            Ui.text(col, "\"" + all.get(i) + "\"", 14, Ui.TEXT, false);
            int index = i;
            deleteButton(col, index);
        }
    }

    /** Recién dictada: se enseña lo que se ha entendido, ya guardado. */
    private void saved() {
        h.removeCallbacksAndMessages(null);
        List<String> all = anecdotes.list();
        if (all.isEmpty()) { home(); return; }
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Guardada ✓", 14, Ui.OK_TEXT, true);
        Ui.text(col, "\"" + all.get(all.size() - 1) + "\"", 15, Ui.TEXT, false);
        Ui.button(col, "Terminar", Ui.GREEN_BG, Ui.TEXT, 52).setOnClickListener(v -> close());
        Ui.button(col, "🎤 Seguir con esta", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> tell(APPEND));
        Ui.button(col, "🎤 Contar otra", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> tell(NEW));
        Ui.button(col, "🎤 Repetir esta", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> tell(REPLACE));
        deleteButton(col, all.size() - 1);
    }

    private void deleteButton(LinearLayout col, int index) {
        Button del = Ui.button(col, "Borrar", Ui.GREY_BG, Ui.TEXT, 48);
        boolean[] armed = {false};
        del.setOnClickListener(v -> {
            if (armed[0]) { anecdotes.remove(index); home(); return; }
            armed[0] = true;
            Ui.arm(del, "¿Borrar? Toca otra vez");
            h.postDelayed(() -> {
                armed[0] = false;
                del.setText("Borrar");
                ((android.graphics.drawable.GradientDrawable) del.getBackground()).setColor(Ui.GREY_BG);
            }, 3000);
        });
    }

    private void tell(int mode) {
        h.removeCallbacksAndMessages(null);
        this.mode = mode;
        dictate("Cuenta la anécdota. Si se corta, luego puedes seguir.", "Cuenta la anécdota");
    }

    @Override void heard(List<String> phrases) {
        String text = phrases == null || phrases.isEmpty() ? "" : phrases.get(0).trim();
        if (text.isEmpty()) { notHeard(); return; }
        if (mode == APPEND) anecdotes.append(text);
        else if (mode == REPLACE) anecdotes.replaceLast(text);
        else anecdotes.add(text);
        saved();
    }

    private void notHeard() {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "No te he entendido", 16, Ui.TEXT, true);
        Ui.button(col, "🎤 Repetir", Ui.GREEN_BG, Ui.TEXT, 52).setOnClickListener(v -> tell(mode));
        Ui.button(col, "Volver", Ui.GREY_BG, Ui.TEXT, 48).setOnClickListener(v -> home());
    }

    @Override void cancelled() { home(); }

    private void close() {
        if (Ui.fromFace(this)) Ui.toFace(this);
        finish();
    }

    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }
}
