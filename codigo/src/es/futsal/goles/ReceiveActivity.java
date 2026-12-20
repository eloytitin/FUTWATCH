package es.futsal.goles;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import io.nayuki.qrcodegen.QrCode;
import java.io.IOException;
import java.net.Inet4Address;
import java.util.List;

/**
 * "Cargar desde el móvil": enciende el Wi-Fi del reloj, abre un mini servidor web y
 * muestra un QR con su dirección. Desde el navegador del móvil se pegan los equipos.
 */
public class ReceiveActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private ConnectivityManager cm;
    private ConnectivityManager.NetworkCallback cb;
    private TeamServer server;
    private Store store;
    private ImageView qr;
    private TextView url, status;
    private String shownIp;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        store = new Store(this);

        LinearLayout col = Ui.screen(this);
        Ui.text(col, "Cargar equipos\ndesde el móvil", 15, 0xFFFFFFFF, true);
        qr = new ImageView(this);
        int side = (int) (getResources().getDisplayMetrics().widthPixels * 0.55f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(side, side);
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        col.addView(qr, lp);
        qr.setVisibility(android.view.View.GONE);
        url = Ui.text(col, "", 13, 0xFF81C784, true);
        status = Ui.text(col, "Conectando al Wi-Fi…", 12, 0xFFAAAAAA, false);

        server = new TeamServer(new TeamServer.Listener() {
            @Override public List<String> team(String t) { return store.team(t); }
            @Override public List<String> roster() { return store.roster(); }
            @Override public void onTeams(List<String> blanco, List<String> color) {
                h.post(() -> received(blanco, color));
            }
        });
        try {
            server.start();
        } catch (IOException e) {
            status.setText("No se pudo abrir el puerto " + TeamServer.PORT + ":\n" + e.getMessage());
            return;
        }

        cm = getSystemService(ConnectivityManager.class);
        cb = new ConnectivityManager.NetworkCallback() {
            @Override public void onLinkPropertiesChanged(Network n, LinkProperties p) { h.post(() -> showIp(p)); }
            @Override public void onAvailable(Network n) {
                LinkProperties p = cm.getLinkProperties(n);
                if (p != null) h.post(() -> showIp(p));
            }
            @Override public void onLost(Network n) {
                h.post(() -> { shownIp = null; qr.setVisibility(android.view.View.GONE); url.setText("");
                    status.setText("Wi-Fi perdido. Reconectando…"); });
            }
        };
        // Con Bluetooth el reloj usa la red del móvil; así se le pide expresamente el Wi-Fi
        // (guía oficial: developer.android.com/training/wearables/data/network-access).
        cm.requestNetwork(new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), cb);
        h.postDelayed(() -> {
            if (shownIp != null) return;
            status.setText("Sin Wi-Fi todavía.\nConecta el reloj a la misma Wi-Fi que el móvil, "
                    + "o al punto de acceso del móvil.");
            Ui.button(col, "Ajustes Wi-Fi", Ui.GREY_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> {
                try {
                    startActivity(new android.content.Intent(
                            "com.google.android.clockwork.settings.connectivity.wifi.ADD_NETWORK_SETTINGS"));
                } catch (android.content.ActivityNotFoundException e) {
                    startActivity(new android.content.Intent(android.provider.Settings.ACTION_WIFI_SETTINGS));
                }
            });
        }, 15000);
    }

    private void showIp(LinkProperties p) {
        String ip = null;
        for (LinkAddress a : p.getLinkAddresses())
            if (a.getAddress() instanceof Inet4Address && !a.getAddress().isLoopbackAddress())
                ip = a.getAddress().getHostAddress();
        if (ip == null || ip.equals(shownIp)) return;
        shownIp = ip;
        String u = "http://" + ip + ":" + TeamServer.PORT;
        qr.setImageBitmap(qrBitmap(u));
        qr.setVisibility(android.view.View.VISIBLE);
        url.setText(u.substring("http://".length()));
        status.setText("Escanéalo con la cámara del móvil\n(misma Wi-Fi) o escribe la dirección");
    }

    static Bitmap qrBitmap(String text) {
        QrCode q = QrCode.encodeText(text, QrCode.Ecc.MEDIUM);
        int border = 2, n = q.size + border * 2;
        Bitmap bm = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < n; y++)
            for (int x = 0; x < n; x++)
                bm.setPixel(x, y, q.getModule(x - border, y - border) ? Color.BLACK : Color.WHITE);
        // ampliar sin suavizar para que los módulos queden nítidos
        return Bitmap.createScaledBitmap(bm, n * 12, n * 12, false);
    }

    private void received(List<String> blanco, List<String> color) {
        store.clearTeams();
        for (String p : blanco) store.addPlayer(p, Store.BLANCO);
        for (String p : color) store.addPlayer(p, Store.COLOR);
        Vibrator vib = getSystemService(Vibrator.class);
        if (vib != null) vib.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE));
        Toast.makeText(this, "Equipos cargados: Blanco " + blanco.size() + " · Color " + color.size(),
                Toast.LENGTH_LONG).show();
        finish();   // vuelve a la pantalla de Equipos, que ya los muestra
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        h.removeCallbacksAndMessages(null);
        if (server != null) server.stop();
        if (cm != null && cb != null) {
            try { cm.unregisterNetworkCallback(cb); } catch (IllegalArgumentException ignored) { }
        }
    }
}
