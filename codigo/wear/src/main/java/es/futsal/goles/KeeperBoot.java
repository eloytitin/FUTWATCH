package es.futsal.goles;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Al reiniciar el reloj o actualizar la app, Android borra las alarmas programadas. Si había una cuenta atrás del
 * portero en marcha, se vuelve a poner (la hora del cambio está guardada) para que siga y avise a su hora.
 */
public class KeeperBoot extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i == null ? null : i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a))
            GoalkeeperTimer.restore(c);
    }
}
