package es.futsal.goles;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/**
 * Pista de futsal de parqué, en horizontal, con los dos equipos colocados como una alineación
 * (Blanco a la izquierda, Color a la derecha). Igual que la pestaña Directo de la web.
 * 5 por equipo: portero y rombo (cierre, dos alas, pívot). 6: portero, dos atrás, uno en medio y dos
 * arriba (como el 5 de un dado). No se marca a nadie como portero: el portero va rotando.
 */
final class FieldView extends View {
    private List<String> blanco = new ArrayList<>(), color = new ArrayList<>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    FieldView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setFocusable(true);
    }

    void setTeams(List<String> b, List<String> c) {
        blanco = b;
        color = c;
        setContentDescription("Alineación. Blanco: " + String.join(", ", b) + ". Color: " + String.join(", ", c));
        invalidate();
    }

    /** Posiciones {x, y} en % del campo para el equipo de la izquierda (el otro va en espejo). */
    static float[][] positions(int n) {
        switch (n) {
            case 5: return new float[][]{{6, 50}, {19, 50}, {30, 20}, {30, 80}, {40, 50}};
            case 6: return new float[][]{{6, 50}, {19, 26}, {19, 74}, {29, 50}, {40, 26}, {40, 74}};
            default: {
                // otros números: repartidos en columnas de hasta 3, de atrás hacia delante
                float[][] out = new float[n][];
                int cols = Math.max(1, (int) Math.ceil(n / 3.0));
                for (int i = 0; i < n; i++) {
                    int col = i / 3, inCol = Math.min(3, n - col * 3), row = i % 3;
                    float x = 8 + (cols == 1 ? 18 : col * (34f / (cols - 1)));
                    float y = inCol == 1 ? 50 : 20 + row * (60f / (inCol - 1));
                    out[i] = new float[]{x, y};
                }
                return out;
            }
        }
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, Math.round(width * 0.55f));
    }

    @Override protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight(), r = 10 * d;
        // parqué: tablas verticales de dos tonos
        RectF all = new RectF(0, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFC89559);
        cv.drawRoundRect(all, r, r, p);
        cv.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(all, r, r, android.graphics.Path.Direction.CW);
        cv.clipPath(clip);
        float plank = 18 * d;
        for (int i = 0; i * plank < w; i++) {
            p.setColor(i % 2 == 0 ? 0xFFC89559 : 0xFFD2A066);
            cv.drawRect(i * plank, 0, (i + 1) * plank, h, p);
            p.setColor(0xFFB9844A);
            cv.drawRect((i + 1) * plank - d, 0, (i + 1) * plank, h, p);
        }
        // líneas
        float m = 6 * d;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        p.setColor(0xE6FFFFFF);
        cv.drawRect(m, m, w - m, h - m, p);
        cv.drawLine(w / 2, m, w / 2, h - m, p);
        cv.drawCircle(w / 2, h / 2, h * 0.14f, p);
        float areaW = w * 0.15f, areaH = h * 0.48f;
        cv.drawArc(new RectF(m - areaW, h / 2 - areaH / 2, m + areaW, h / 2 + areaH / 2), -90, 180, false, p);
        cv.drawArc(new RectF(w - m - areaW, h / 2 - areaH / 2, w - m + areaW, h / 2 + areaH / 2), 90, 180, false, p);
        cv.restore();
        team(cv, blanco, 0xFFF5F5F5, false, w, h);
        team(cv, color, 0xFFF57C00, true, w, h);
    }

    private void team(Canvas cv, List<String> names, int fill, boolean mirror, float w, float h) {
        float[][] pos = positions(names.size());
        float rad = 9 * d;
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(11 * d * getResources().getConfiguration().fontScale);
        for (int i = 0; i < names.size(); i++) {
            float x = (mirror ? 100 - pos[i][0] : pos[i][0]) / 100f * w, y = pos[i][1] / 100f * h - 5 * d;
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill);
            cv.drawCircle(x, y, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2 * d);
            p.setColor(0xFF121212);
            cv.drawCircle(x, y, rad, p);
            // nombre con sombra para que se lea sobre la madera
            p.setStyle(Paint.Style.FILL);
            p.setShadowLayer(2 * d, 0, d, 0xFF000000);
            p.setColor(0xFFFFFFFF);
            cv.drawText(names.get(i), x, y + rad + 12 * d, p);
            p.clearShadowLayer();
        }
    }
}
