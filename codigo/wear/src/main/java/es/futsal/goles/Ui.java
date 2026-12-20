package es.futsal.goles;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Utilidades de interfaz para pantalla redonda de reloj. */
final class Ui {
    static final int WHITE_BG = 0xFFF5F5F5;
    static final int WHITE_FG = 0xFF111111;
    static final int COLOR_BG = 0xFFE65100;   // naranja: "equipo de color"
    static final int COLOR_FG = 0xFFFFFFFF;
    static final int GREY_BG = 0xFF303030;
    static final int RED_BG = 0xFFB71C1C;
    static final int GREEN_BG = 0xFF2E7D32;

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
        t.setTextSize(sp);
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
        Button b = new Button(c);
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

    static int bg(String team) { return Store.BLANCO.equals(team) ? WHITE_BG : COLOR_BG; }
    static int fg(String team) { return Store.BLANCO.equals(team) ? WHITE_FG : COLOR_FG; }
    static String name(String team) { return Store.BLANCO.equals(team) ? "Blanco" : "Color"; }
}
