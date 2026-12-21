package es.futsal.goles;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Escribir o dictar nombres, separados por comas. */
public class AddActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String team = getIntent().getStringExtra("team");
        Store store = new Store(this);
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Añadir a " + Ui.name(team), 16, Ui.TEXT, true);
        Ui.text(col, "Varios nombres:\nsepáralos con comas", 11, Ui.TEXT_DIM, false);

        EditText et = new EditText(this);
        et.setHint("Nombres");
        et.setTextColor(Ui.TEXT);
        et.setHintTextColor(Ui.TEXT_DIM);
        et.setTextSize(16);
        et.setContentDescription("Nombres de los jugadores, separados por comas");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        et.setImeOptions(EditorInfo.IME_ACTION_DONE);
        col.addView(et, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        Runnable save = () -> {
            int n = 0;
            for (String raw : Names.split(et.getText().toString())) { store.addPlayer(raw, team); n++; }
            Toast.makeText(this, n + " añadido(s) a " + Ui.name(team), Toast.LENGTH_SHORT).show();
            finish();
        };
        et.setOnEditorActionListener((v, id, ev) -> {
            if (id == EditorInfo.IME_ACTION_DONE) { save.run(); return true; }
            return false;
        });
        Ui.button(col, "Guardar", Ui.GREEN_BG, Ui.TEXT, 48).setOnClickListener(v -> save.run());
    }
}
