package es.futsal.goles;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Confirmación a pantalla completa de un gol guardado (con el color del equipo). Se cierra sola o al tocarla. */
public class ConfirmActivity extends Activity {
    private static final long SHOW_MS = 1800;
    private final Handler h = new Handler(Looper.getMainLooper());

    static void show(Context c, String team, String scorer, String assist) { show(c, team, scorer, assist, false); }

    static void show(Context c, String team, String scorer, String assist, boolean ownGoal) {
        show(c, team, scorer, assist, ownGoal, false);
    }

    static void show(Context c, String team, String scorer, String assist, boolean ownGoal, boolean penalty) {
        Intent i = new Intent(c, ConfirmActivity.class).putExtra("team", team).putExtra("scorer", scorer)
                .putExtra("assist", assist).putExtra("og", ownGoal).putExtra("p", penalty);
        if (c instanceof Activity) Ui.keepFace((Activity) c, i);   // gol apuntado desde la esfera: volver a ella
        c.startActivity(i);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String team = getIntent().getStringExtra("team");
        String scorer = getIntent().getStringExtra("scorer");
        String assist = getIntent().getStringExtra("assist");
        boolean og = getIntent().getBooleanExtra("og", false);
        boolean penalty = getIntent().getBooleanExtra("p", false);
        Store store = new Store(this, false);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setBackgroundColor(Ui.bg(team));
        int fg = Ui.fg(team);
        line(col, "⚽ GOL " + Ui.name(team).toUpperCase(), 16, fg, true);
        if (og) {
            line(col, "Autogol", 24, fg, true);
            line(col, "de " + scorer, 15, fg, false);
        } else {
            line(col, scorer, 24, fg, true);
            line(col, penalty ? "de penalti (P)" : assist == null || assist.isEmpty() ? "sin asistencia" : "asist. " + assist, 15, fg, false);
        }
        int[] sc = store.score();
        line(col, sc[0] + " - " + sc[1], 34, fg, true);
        col.setOnClickListener(v -> close());
        // TalkBack: lo dice todo de una vez
        String said = og ? "Gol " + Ui.name(team) + ", autogol de " + scorer
                : "Gol " + Ui.name(team) + " de " + scorer
                + (penalty ? ", de penalti" : assist == null || assist.isEmpty() ? ", sin asistencia" : ", asistencia de " + assist)
                + ". " + Stats.spoken(store.score());
        col.setContentDescription(said);
        setContentView(col);
        col.announceForAccessibility(said);
        h.postDelayed(this::close, SHOW_MS);
    }

    /** Se cierra; si el gol se apuntó desde la esfera, vuelve a la esfera del partido. */
    private void close() {
        if (isFinishing()) return;
        if (Ui.fromFace(this)) Ui.toFace(this);
        finish();
    }

    private void line(LinearLayout col, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        int pad = Ui.dp(this, 24);
        t.setPadding(pad, 0, pad, 0);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(t, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); super.onDestroy(); }
}
