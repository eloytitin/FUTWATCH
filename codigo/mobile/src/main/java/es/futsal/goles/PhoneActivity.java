package es.futsal.goles;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;
import com.google.android.gms.wearable.DataClient;
import com.google.android.gms.wearable.DataEvent;
import com.google.android.gms.wearable.DataEventBuffer;
import com.google.android.gms.wearable.DataItem;
import com.google.android.gms.wearable.DataMapItem;
import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.Wearable;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * App del móvil: pegar un chat de WhatsApp (o compartirlo) y los equipos van solos al reloj por Bluetooth.
 * Además muestra el resumen del partido que manda el reloj, listo para copiar en WhatsApp.
 */
public class PhoneActivity extends Activity implements DataClient.OnDataChangedListener {
    private EditText blanco, color;
    private TextView nb, nc, status, summary;
    private String summaryText = "";
    private long summaryTime = 0;
    private TextView cloudStatus;
    private LinearLayout cloudBox;
    private Cloud cloud;
    private final java.util.concurrent.ExecutorService bg = java.util.concurrent.Executors.newSingleThreadExecutor();
    private SharedPreferences prefs;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("movil", MODE_PRIVATE);
        cloud = new Cloud(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF111111);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        col.setPadding(pad, pad, pad, pad);
        sv.addView(col);
        setContentView(sv);
        sv.setFitsSystemWindows(true);

        text(col, "⚽ Equipos del partido", 22, 0xFFFFFFFF, true);
        text(col, "Copia en WhatsApp el mensaje (o el trozo de chat) con los equipos y abre esta app: "
                + "se envían solos al reloj. También puedes compartir el mensaje con \"Goles Futsal\" "
                + "o pulsar el botón de pegar.", 14, 0xFFAAAAAA, false);
        button(col, "📋 Pegar de WhatsApp y enviar", 0xFF2E7D32).setOnClickListener(v -> pasteClipboard(true));
        status = text(col, "", 15, 0xFF81C784, true);

        text(col, "Blanco", 17, 0xFFFFFFFF, true);
        blanco = box(col, 0xFFF5F5F5);
        nb = text(col, "", 13, 0xFFAAAAAA, false);
        text(col, "Color", 17, 0xFFFFFFFF, true);
        color = box(col, 0xFFE65100);
        nc = text(col, "", 13, 0xFFAAAAAA, false);
        button(col, "Reenviar al reloj (si los corriges a mano)", 0xFF303030).setOnClickListener(v -> send());

        text(col, " ", 10, 0, false);
        text(col, "📊 Resumen del partido", 22, 0xFFFFFFFF, true);
        summary = text(col, "Esperando datos del reloj…", 16, 0xFFDDDDDD, false);
        summary.setTextIsSelectable(true);
        button(col, "Copiar resumen", 0xFF303030).setOnClickListener(v -> copySummary());
        button(col, "Enviar por WhatsApp", 0xFF2E7D32).setOnClickListener(v -> shareSummary());

        // ---------- historial en la web (Firebase) ----------
        text(col, " ", 10, 0, false);
        text(col, "🌐 Historial en la web", 22, 0xFFFFFFFF, true);
        cloudStatus = text(col, "", 14, 0xFFAAAAAA, false);
        cloudBox = new LinearLayout(this);
        cloudBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(cloudBox);
        renderCloud();

        blanco.setText(prefs.getString("b", ""));
        color.setText(prefs.getString("c", ""));
        TextWatcher w = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) { }
            public void onTextChanged(CharSequence s, int a, int b2, int c) { }
            public void afterTextChanged(Editable e) { counts(); }
        };
        blanco.addTextChangedListener(w);
        color.addTextChangedListener(w);
        counts();
        handleShare(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); handleShare(i); }

    private void handleShare(Intent i) {
        if (i != null && Intent.ACTION_SEND.equals(i.getAction())) {
            String t = i.getStringExtra(Intent.EXTRA_TEXT);
            if (t != null) { remember(t); if (load(t)) send(); }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        Wearable.getDataClient(this).addListener(this);
        Wearable.getDataClient(this).getDataItems(Uri.parse("wear://*/partido"))
                .addOnSuccessListener(buf -> {
                    for (DataItem it : buf) showMatch(it);
                    buf.release();
                });
        syncHistory();
    }

    @Override protected void onPause() {
        super.onPause();
        Wearable.getDataClient(this).removeListener(this);
    }

    /** Al volver a la app desde WhatsApp: si lo copiado trae equipos nuevos, se envían solos. */
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) pasteClipboard(false);
    }

    private String clipboard() {
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        ClipData clip = cm == null ? null : cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return null;
        CharSequence t = clip.getItemAt(0).coerceToText(this);
        return t == null ? null : t.toString();
    }

    /** byButton=false: solo si lo copiado es nuevo y tiene cabeceras Blanco/Color. */
    private void pasteClipboard(boolean byButton) {
        String t = clipboard();
        if (t == null || t.trim().isEmpty()) {
            if (byButton) fail("No hay nada copiado. Copia en WhatsApp el mensaje con los equipos.");
            return;
        }
        if (!byButton) {
            if (String.valueOf(t.hashCode()).equals(prefs.getString("lastClip", ""))) return;
            if (!TeamText.parse(t).foundHeader) return;
        }
        remember(t);
        if (load(t)) send();
    }

    private void remember(String t) { prefs.edit().putString("lastClip", String.valueOf(t.hashCode())).apply(); }

    /** Rellena las cajas. Devuelve true si encontró los dos equipos y se puede enviar directamente. */
    private boolean load(String text) {
        TeamText t = TeamText.parse(text);
        blanco.setText(t.blanco);
        color.setText(t.color);
        if (t.foundHeader && !t.blanco.isEmpty() && !t.color.isEmpty()) return true;
        fail(t.foundHeader
                ? "Solo he encontrado un equipo. Revisa las cajas y pulsa Reenviar."
                : "No pone \"Blanco\" ni \"Color\": lo he puesto todo en Blanco. "
                  + "Mueve a Color los que toquen y pulsa Reenviar.");
        return false;
    }

    // ---------- historial en Firebase ----------
    private String webUrl() { return "https://" + BuildConfig.FIREBASE_PROJECT_ID + ".web.app"; }

    private void renderCloud() {
        cloudBox.removeAllViews();
        if (!Cloud.configured()) {
            cloudStatus.setText("Esta versión de la app no tiene los datos de Firebase.");
            return;
        }
        if (!cloud.signedIn()) {
            cloudStatus.setText("Conecta tu cuenta una vez para que los partidos finalizados en el reloj se guarden solos en la web.");
            EditText email = box(cloudBox, 0xFF444444);
            email.setMinLines(1);
            email.setHint("Email de la cuenta de Firebase");
            email.setHintTextColor(0xFF777777);
            email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            EditText pass = box(cloudBox, 0xFF444444);
            pass.setMinLines(1);
            pass.setHint("Contraseña");
            pass.setHintTextColor(0xFF777777);
            pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            button(cloudBox, "Conectar", 0xFF2E7D32).setOnClickListener(v -> {
                String e = email.getText().toString().trim(), pw = pass.getText().toString();
                cloudStatus.setText("Conectando…");
                bg.execute(() -> {
                    try {
                        cloud.signIn(e, pw);
                        runOnUiThread(() -> { renderCloud(); syncHistory(); });
                    } catch (Exception ex) {
                        runOnUiThread(() -> cloudStatus.setText("No se pudo conectar: " + ex.getMessage()));
                    }
                });
            });
            return;
        }
        cloudStatus.setText("Conectado como " + cloud.email() + ".\nAl pulsar \"Finalizar partido\" en el reloj, el partido se guarda en la web.");
        button(cloudBox, "Abrir el historial", 0xFF2E7D32).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(webUrl()))));
        button(cloudBox, "Subir partidos pendientes", 0xFF303030).setOnClickListener(v -> syncHistory());
        button(cloudBox, "Desconectar cuenta", 0xFF303030).setOnClickListener(v -> { cloud.signOut(); renderCloud(); });
    }

    /** Sube lo que el reloj haya finalizado y aún no esté en la web. */
    private void syncHistory() {
        if (!Cloud.configured() || !cloud.signedIn()) return;
        bg.execute(() -> {
            StringBuilder err = new StringBuilder();
            int[] r = HistoryListener.uploadPending(this, err);
            runOnUiThread(() -> {
                if (r[0] > 0) Toast.makeText(this, r[0] + " partido(s) subidos a la web", Toast.LENGTH_SHORT).show();
                if (r[1] > 0) cloudStatus.setText("No se pudo subir algún partido: " + err + "\nSe reintentará al abrir la app.");
            });
        });
    }

    // ---------- resumen que manda el reloj ----------
    @Override public void onDataChanged(DataEventBuffer events) {
        for (DataEvent e : events)
            if (e.getType() == DataEvent.TYPE_CHANGED) showMatch(e.getDataItem());
    }

    private void showMatch(DataItem it) {
        if (!"/partido".equals(it.getUri().getPath())) return;
        com.google.android.gms.wearable.DataMap m = DataMapItem.fromDataItem(it).getDataMap();
        long t = m.getLong("t");
        if (t < summaryTime) return;   // nos quedamos con el más reciente
        try {
            JSONObject match = new JSONObject(m.getString("json", "{}"));
            summaryText = Summary.text(match);
            summaryTime = t;
            summary.setText(summaryText);
            if (match.optBoolean("finished")) clearAfterMatch(match.optLong("start"), match.optLong("end"));
        } catch (Exception ignored) { }
    }

    /**
     * Partido finalizado en el reloj: vacía las cajas de equipos (una vez por partido) para que el próximo
     * empiece limpio. El reloj también vacía sus equipos al finalizar.
     */
    private void clearAfterMatch(long start, long end) {
        String key = String.valueOf(start);
        if (key.equals(prefs.getString("clearedFor", ""))) return;
        // si ya se han enviado equipos nuevos después de acabar el partido, no tocarlos
        if (end != 0 && prefs.getLong("sentAt", 0) > end) return;
        prefs.edit().putString("clearedFor", key).putString("b", "").putString("c", "").apply();
        blanco.setText("");
        color.setText("");
        status.setTextColor(0xFF81C784);
        status.setText("Partido finalizado ✓. Pega aquí la lista del próximo partido.");
    }

    private void copySummary() {
        if (summaryText.isEmpty()) { Toast.makeText(this, "Aún no hay datos del reloj", Toast.LENGTH_SHORT).show(); return; }
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        cm.setPrimaryClip(ClipData.newPlainText("Resumen", summaryText));
        prefs.edit().putString("lastClip", String.valueOf(summaryText.hashCode())).apply();
        Toast.makeText(this, "Resumen copiado", Toast.LENGTH_SHORT).show();
    }

    private void shareSummary() {
        if (summaryText.isEmpty()) { Toast.makeText(this, "Aún no hay datos del reloj", Toast.LENGTH_SHORT).show(); return; }
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, summaryText);
        Intent wa = new Intent(i).setPackage("com.whatsapp");
        if (wa.resolveActivity(getPackageManager()) != null) startActivity(wa);
        else startActivity(Intent.createChooser(i, "Enviar resumen"));
    }

    private void counts() {
        nb.setText(Names.split(blanco.getText().toString()).size() + " jugadores");
        nc.setText(Names.split(color.getText().toString()).size() + " jugadores");
    }

    private void send() {
        List<String> b = Names.split(blanco.getText().toString());
        List<String> c = Names.split(color.getText().toString());
        prefs.edit().putString("b", blanco.getText().toString()).putString("c", color.getText().toString())
                .putLong("sentAt", System.currentTimeMillis()).apply();
        byte[] data;
        try {
            JSONObject o = new JSONObject();
            o.put("b", new JSONArray(b));
            o.put("c", new JSONArray(c));
            data = o.toString().getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) { status.setText("Error: " + e.getMessage()); return; }

        status.setTextColor(0xFFAAAAAA);
        status.setText("Enviando…");
        Wearable.getNodeClient(this).getConnectedNodes()
                .addOnSuccessListener(nodes -> {
                    if (nodes.isEmpty()) { fail("No encuentro el reloj. ¿Está conectado al móvil por Bluetooth?"); return; }
                    for (Node n : nodes)
                        Wearable.getMessageClient(this).sendMessage(n.getId(), "/equipos", data)
                                .addOnSuccessListener(id -> ok("Enviado a " + n.getDisplayName() + " ✓\nBlanco "
                                        + b.size() + " · Color " + c.size()))
                                .addOnFailureListener(e -> fail("No se pudo enviar: " + e.getMessage()));
                })
                .addOnFailureListener(e -> fail("No se pudo buscar el reloj: " + e.getMessage()));
    }

    private void ok(String s) { status.setTextColor(0xFF81C784); status.setText(s); }
    private void fail(String s) { status.setTextColor(0xFFEF5350); status.setText(s); }

    // ---------- interfaz ----------
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(LinearLayout p, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(6);
        p.addView(t, lp);
        return t;
    }

    private EditText box(LinearLayout p, int border) {
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        e.setMinLines(5);
        e.setGravity(Gravity.TOP);
        e.setTextColor(Color.WHITE);
        e.setTextSize(17);
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFF1C1C1C);
        d.setStroke(dp(2), border);
        d.setCornerRadius(dp(10));
        e.setBackground(d);
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(6);
        p.addView(e, lp);
        return e;
    }

    private Button button(LinearLayout p, String s, int bg) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(18);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(28));
        b.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(56));
        lp.topMargin = dp(14);
        p.addView(b, lp);
        return b;
    }
}
