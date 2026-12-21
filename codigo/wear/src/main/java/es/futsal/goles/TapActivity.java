package es.futsal.goles;

import android.app.Activity;
import android.content.Intent;

/**
 * Recibe los toques de los botones de la esfera (Gol Blanco, Gol Color y Portero) y aplica el doble toque:
 *  - 1er toque: arma el botón durante {@link Complications#ARM_MS} (en la esfera sale en verde, "TOCA OTRA VEZ").
 *  - 2º toque dentro de ese tiempo: hace la acción.
 * No tiene pantalla: es transparente y se cierra sola. Trabaja en onResume porque, con la actividad visible, Android
 * deja arrancar el cronómetro del portero (servicio en primer plano).
 */
public class TapActivity extends Activity {
    static final String KEY = "boton";

    @Override protected void onResume() {
        super.onResume();
        String key = getIntent().getStringExtra(KEY);
        if (key != null) handle(key);
        finish();
        overridePendingTransition(0, 0);
    }

    private void handle(String key) {
        long now = System.currentTimeMillis();
        Store store = new Store(this, false);
        boolean goal = Complications.GOL_BLANCO.equals(key) || Complications.GOL_COLOR.equals(key);

        // sin partido en marcha los botones de gol solo abren la app (no hay nada que apuntar)
        if (goal && !store.inProgress()) {
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }

        if (Complications.armedUntil(this, key) <= now) {           // primer toque
            Complications.arm(this, key, now + Complications.ARM_MS);
            refresh(key);
            return;
        }

        Complications.disarm(this, key);                              // segundo toque
        if (goal) {
            String team = Complications.GOL_BLANCO.equals(key) ? Store.BLANCO : Store.COLOR;
            startActivity(new Intent(this, PickActivity.class).putExtra("team", team)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else {
            GoalkeeperTimer.start(this);                              // para la vibración y empieza otros 5'
        }
        refresh(key);
    }

    private void refresh(String key) {
        if (Complications.PORTERO.equals(key)) Complications.refreshKeeper(this);
        else Complications.refreshGoal(this, key);
    }
}
