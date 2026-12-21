package es.futsal.goles;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Utilidades de interfaz para pantalla redonda de reloj. */
final class Ui {
    // ---------- paleta (la misma en el reloj, el móvil y la web) ----------
    // Contraste mínimo 4.5:1 (WCAG AA) entre texto y fondo en todos los pares.
    static final int WHITE_BG = 0xFFF5F5F5;   // equipo Blanco
    static final int WHITE_FG = 0xFF111111;
    static final int COLOR_BG = 0xFFF57C00;   // equipo Color (naranja). Texto oscuro: 7:1 (con blanco era 3.8:1)
    static final int COLOR_FG = 0xFF111111;
    static final int COLOR_TEXT = 0xFFFFA040; // texto naranja sobre negro
    static final int GREY_BG = 0xFF333333;    // acciones secundarias
    static final int RED_BG = 0xFFC62828;     // solo para "toca otra vez" y cancelar
    static final int GREEN_BG = 0xFF2E7D32;   // acción principal
    static final int TEXT = 0xFFFFFFFF;
    static final int TEXT_DIM = 0xFFB0B0B0;   // texto secundario (10:1 sobre negro)
    static final int OK_TEXT = 0xFF81C784;
    static final int ERR_TEXT = 0xFFEF5350;   // rojo claro sobre negro (autogol): 5.6:1
    /** Tamaño mínimo de letra en el reloj (antes había textos de 11 sp, difíciles de leer corriendo). */
    static final float MIN_SP = 13;
    /** Altura mínima de un botón (objetivo táctil recomendado por Android: 48 dp). */
    static final float MIN_BUTTON_DP = 48;

    // ---------- pantallas abiertas desde la esfera del partido ----------
    /** Extra que marca una pantalla abierta desde la esfera: al acabar se vuelve a la esfera, no a la app. */
    static final String FACE = "esfera";

    static boolean fromFace(Activity a) { return a.getIntent().getBooleanExtra(FACE, false); }

    /** Pasa la marca de "desde la esfera" a la siguiente pantalla. */
    static Intent keepFace(Activity a, Intent i) { return i.putExtra(FACE, fromFace(a)); }

    /** Vuelve a la esfera (la pantalla de inicio del reloj). */
    static void toFace(Context c) {
        c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /**
     * Abre una pantalla desde la esfera en una tarea propia: así, al acabar o al deslizar atrás, se vuelve
     * a la esfera y no a la app de FUTWATCH que estuviera abierta por detrás.
     */
    static Intent faceTask(Intent i) {
        return i.putExtra(FACE, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NEW_DOCUMENT
                | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** ScrollView que también se mueve con el bisel giratorio / táctil. */
    static final class RotaryScroll extends ScrollView {
        RotaryScroll(Context c) {
            super(c);
            setFocusable(true);
            setFocusableInTouchMode(true);
            setVerticalScrollBarEnabled(true);
        }
        @Override public boolean onGenericMotionEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_SCROLL
                    && ev.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                float delta = -ev.getAxisValue(MotionEvent.AXIS_SCROLL)
                        * ViewConfiguration.get(getContext()).getScaledVerticalScrollFactor();
                smoothScrollBy(0, Math.round(delta));
                return true;
            }
            return super.onGenericMotionEvent(ev);
        }
    }

    /** Crea la pantalla: un scroll con una columna centrada. Devuelve la columna. */
    static LinearLayout screen(Activity a) {
        RotaryScroll sv = new RotaryScroll(a);
        sv.setBackgroundColor(Color.BLACK);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int side = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.12f);
        int top = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.14f);
        col.setPadding(side, top, side, top);
        sv.addView(col);
        a.setContentView(sv);
        sv.requestFocus();
        return col;
    }

    static TextView text(LinearLayout parent, String s, float sp, int color, boolean bold) {
        Context c = parent.getContext();
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(Math.max(sp, MIN_SP));
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 4);
        parent.addView(t, lp);
        return t;
    }

    static Button button(LinearLayout parent, String s, int bg, int fg, float heightDp) {
        Context c = parent.getContext();
        heightDp = Math.max(heightDp, MIN_BUTTON_DP);
        Button b = new TapButton(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(heightDp >= 56 ? 18 : 15);
        b.setTextColor(fg);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(c, heightDp / 2));
        b.setBackground(d);
        b.setPadding(dp(c, 10), 0, dp(c, 10), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(c, heightDp));
        lp.topMargin = dp(c, 4);
        lp.bottomMargin = dp(c, 4);
        parent.addView(b, lp);
        return b;
    }

    /**
     * Botón que evita los dobles toques (p. ej. dos goles por tocar dos veces seguidas el goleador),
     * vibra un poco al pulsarlo y se anuncia en TalkBack sin leer los emojis.
     */
    static final class TapButton extends Button {
        private static final long GAP_MS = 700;
        private long last = 0;
        TapButton(Context c) { super(c); setHapticFeedbackEnabled(true); }
        @Override public void setOnClickListener(View.OnClickListener l) {
            if (l == null) { super.setOnClickListener(null); return; }
            super.setOnClickListener(v -> {
                long now = android.os.SystemClock.elapsedRealtime();
                if (now - last < GAP_MS) return;
                last = now;
                v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                l.onClick(v);
            });
        }
        @Override public void setText(CharSequence text, BufferType type) {
            super.setText(text, type);
            setContentDescription(spoken(text));
        }
    }

    /** Quita emojis y símbolos para que el lector de pantalla diga solo el texto. */
    static String spoken(CharSequence s) {
        if (s == null) return "";
        return s.toString().replaceAll("[\\p{So}\\p{Sk}\\uFE0F\\u200D]", " ").replace("·", ",")
                .replace("'", " minutos").replaceAll("\\s+", " ").trim();
    }

    /**
     * Pone un botón en modo "toca otra vez para confirmar": rojo, texto blanco, y lo anuncia TalkBack.
     * Quien lo llama programa la vuelta atrás a los 3 s.
     */
    static void arm(Button b, String text) {
        b.setText(text);
        b.setTextColor(TEXT);
        ((GradientDrawable) b.getBackground()).setColor(RED_BG);
        b.announceForAccessibility(spoken(text));
        Vibrator vib = b.getContext().getSystemService(Vibrator.class);
        if (vib != null) vib.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    /** Título de sección, para separar lo que se usa jugando de lo demás. */
    static TextView section(LinearLayout parent, String s) {
        TextView t = text(parent, s.toUpperCase(java.util.Locale.forLanguageTag("es")), MIN_SP, TEXT_DIM, true);
        ((LinearLayout.LayoutParams) t.getLayoutParams()).topMargin = dp(parent.getContext(), 14);
        t.setLetterSpacing(0.08f);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return t;
    }

    /** Marcador en dos columnas: nombre del equipo encima de su número, cada uno con su color. */
    static LinearLayout scoreboard(LinearLayout parent, int[] sc) {
        Context c = parent.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        for (int i = 0; i < 3; i++) {
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            if (i == 1) {
                text(cell, " ", MIN_SP, TEXT_DIM, false);
                text(cell, "-", 34, TEXT_DIM, true);
                row.addView(cell, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                continue;
            }
            boolean white = i == 0;
            int color = white ? TEXT : COLOR_TEXT;
            text(cell, white ? "BLANCO" : "COLOR", MIN_SP, color, true);
            text(cell, String.valueOf(sc[white ? 0 : 1]), 40, color, true);
            row.addView(cell, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        // TalkBack lee el marcador entero de una vez: "Blanco 2, Color 1"
        row.setFocusable(true);
        row.setContentDescription(Stats.spoken(sc));
        for (int i = 0; i < row.getChildCount(); i++)
            row.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        parent.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** Fila de dos columnas (p. ej. GOL Blanco | GOL Color). */
    static LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(parent.getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** Columna i (0 izquierda, 1 derecha) de una fila de row(). */
    static LinearLayout cell(LinearLayout row, int i) {
        Context c = row.getContext();
        LinearLayout cell = new LinearLayout(c);
        cell.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = i == 1 ? dp(c, 3) : 0;
        lp.rightMargin = i == 0 ? dp(c, 3) : 0;
        row.addView(cell, lp);
        return cell;
    }

    /** Botones de jugadores en dos columnas (menos scroll para elegir goleador o asistente). */
    static void playerGrid(LinearLayout parent, java.util.List<String> names, String team,
                           java.util.function.Consumer<String> onPick) {
        Context c = parent.getContext();
        boolean two = names.size() > 3;
        LinearLayout row = null;
        for (int i = 0; i < names.size(); i++) {
            String p = names.get(i);
            if (!two) {
                button(parent, p, bg(team), fg(team), 52).setOnClickListener(v -> onPick.accept(p));
                continue;
            }
            if (i % 2 == 0) {
                row = new LinearLayout(c);
                row.setOrientation(LinearLayout.HORIZONTAL);
                parent.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            LinearLayout cell = new LinearLayout(c);
            cell.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = i % 2 == 1 ? dp(c, 3) : 0;
            lp.rightMargin = i % 2 == 0 ? dp(c, 3) : 0;
            row.addView(cell, lp);
            Button b = button(cell, p, bg(team), fg(team), 52);
            b.setTextSize(15);
            b.setSingleLine(true);
            b.setEllipsize(android.text.TextUtils.TruncateAt.END);
            b.setPadding(dp(c, 4), 0, dp(c, 4), 0);
            b.setOnClickListener(v -> onPick.accept(p));
        }
        if (two && names.size() % 2 == 1) {   // hueco vacío para que el último no ocupe todo el ancho
            View spacer = new View(c);
            row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
        }
    }

    /** Vibración de gol distinta por equipo: Blanco un toque largo, Color dos cortos. */
    static void goalVibe(Context c, String team) {
        Vibrator vib = c.getSystemService(Vibrator.class);
        if (vib == null) return;
        if (Store.BLANCO.equals(team)) vib.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE));
        else vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 120, 120, 120}, -1));
    }

    static int bg(String team) { return Store.BLANCO.equals(team) ? WHITE_BG : COLOR_BG; }
    static int fg(String team) { return Store.BLANCO.equals(team) ? WHITE_FG : COLOR_FG; }
    /** Color del texto de un equipo sobre fondo negro. */
    static int textColor(String team) { return Store.BLANCO.equals(team) ? TEXT : COLOR_TEXT; }
    static String name(String team) { return Store.BLANCO.equals(team) ? "Blanco" : "Color"; }
}
