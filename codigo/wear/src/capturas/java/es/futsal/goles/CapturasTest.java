package es.futsal.goles;

import static org.junit.Assume.assumeTrue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.ArrayList;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Capturas de las pantallas del reloj, dibujadas por el código real de la app (Robolectric, gráficos nativos).
 * Solo se generan con: gradle :wear:testReleaseUnitTest -Pcapturas  (salen en wear/build/capturas).
 * Datos: el partido real del 20/12/2026 que está en la web (mismos equipos y goles).
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w240dp-h240dp-round-xhdpi")
public class CapturasTest {
    private static final File OUT = new File(System.getProperty("capturas.dir", "build/capturas"));
    private Store s;

    @Before public void setUp() {
        assumeTrue(Boolean.getBoolean("capturas"));
        OUT.mkdirs();
        Context c = RuntimeEnvironment.getApplication();
        s = new Store(c, false);
        PhoneListener.apply(s, new ArrayList<>(Arrays.asList("Pablo", "Hugo", "Dani", "Marcos", "Toni")),
                new ArrayList<>(Arrays.asList("Lucas", "Mario", "Javi", "Nico", "Luis")));
    }

    private void playMatch() {
        s.startMatch();
        s.addGoal(Store.BLANCO, "Pablo", "Hugo");
        s.addGoal(Store.COLOR, "Mario", "Javi");
        s.addGoal(Store.BLANCO, "Toni", "Hugo");
    }

    @Test public void marcador() throws Exception {
        playMatch();
        shoot(Robolectric.buildActivity(MainActivity.class).setup().get(), "01_marcador");
    }

    @Test public void inicio() throws Exception {
        shoot(Robolectric.buildActivity(MainActivity.class).setup().get(), "02_inicio");
    }

    @Test public void goleador() throws Exception {
        shoot(Robolectric.buildActivity(PickActivity.class,
                new Intent().putExtra("team", Store.COLOR)).setup().get(), "03_goleador");
    }

    @Test public void autogol() throws Exception {
        shoot(Robolectric.buildActivity(PickActivity.class,
                new Intent().putExtra("team", Store.COLOR).putExtra("og", true)).setup().get(), "03b_autogol");
    }

    @Test public void asistente() throws Exception {
        s.startMatch();
        s.addGoal(Store.COLOR, "Mario", null);
        shoot(Robolectric.buildActivity(PickActivity.class,
                new Intent().putExtra("team", Store.COLOR).putExtra("scorer", "Mario")).setup().get(), "04_asistente");
    }

    @Test public void confirmacion() throws Exception {
        playMatch();
        shoot(Robolectric.buildActivity(ConfirmActivity.class, new Intent().putExtra("team", Store.COLOR)
                .putExtra("scorer", "Mario").putExtra("assist", "Javi")).setup().get(), "05_confirmacion");
    }

    @Test public void penalti() throws Exception {
        playMatch();
        s.addGoal(Store.COLOR, "Mario", null);
        s.setLastPenalty("Mario");
        shoot(Robolectric.buildActivity(ConfirmActivity.class, new Intent().putExtra("team", Store.COLOR)
                .putExtra("scorer", "Mario").putExtra("p", true)).setup().get(), "05b_confirmacion_penalti");
        shoot(Robolectric.buildActivity(MainActivity.class).setup().get(), "01b_marcador_penalti");
    }

    @Test public void corregir() throws Exception {
        playMatch();
        shoot(Robolectric.buildActivity(CorrectActivity.class,
                new Intent().putExtra("index", 1)).setup().get(), "06_corregir_gol");
    }

    @Test public void equipos() throws Exception {
        shoot(Robolectric.buildActivity(TeamsActivity.class).setup().get(), "07_configurar_partido");
    }

    @Test public void finalizado() throws Exception {
        playMatch();
        s.finish();
        shoot(Robolectric.buildActivity(MainActivity.class).setup().get(), "08_finalizado");
    }

    /** Guarda la pantalla tal cual (redonda) y la columna entera (como si se bajara con el bisel). */
    private static void shoot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap screen = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(screen);
        cv.drawColor(Color.BLACK);
        root.draw(cv);
        save(round(screen), name + ".png");

        View content = ((ViewGroup) a.findViewById(android.R.id.content)).getChildAt(0);
        if (content instanceof ScrollView) {
            View col = ((ScrollView) content).getChildAt(0);
            col.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            col.layout(0, 0, w, col.getMeasuredHeight());
            Bitmap full = Bitmap.createBitmap(w, col.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
            Canvas c2 = new Canvas(full);
            c2.drawColor(Color.BLACK);
            col.draw(c2);
            save(full, name + "_completa.png");
        }
    }

    private static Bitmap round(Bitmap b) {
        Bitmap out = Bitmap.createBitmap(b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(0xFF2A2A2A);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawCircle(b.getWidth() / 2f, b.getHeight() / 2f, b.getWidth() / 2f, p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        c.drawBitmap(b, 0, 0, p);
        return out;
    }

    private static void save(Bitmap b, String file) throws Exception {
        try (FileOutputStream o = new FileOutputStream(new File(OUT, file))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }
}
