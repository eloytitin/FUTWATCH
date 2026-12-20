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
        // ---------- pestañas: Partido | Historial ----------
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF111111);
        root.setFitsSystemWindows(true);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(dp(12), dp(8), dp(12), 0);
        tabMatch = tab(tabs, "⚽ Partido");
        tabHist = tab(tabs, "📅 Historial");
        root.addView(tabs);
        pageMatch = new ScrollView(this);
        pageHist = new ScrollView(this);
        root.addView(pageMatch, new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(pageHist, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        LinearLayout col = page(pageMatch);
        histCol = page(pageHist);
        tabMatch.setOnClickListener(v -> showTab(false));
        tabHist.setOnClickListener(v -> showTab(true));
        showTab(false);

        text(col, "⚽ Equipos del partido", 22, 0xFFFFFFFF, true);
        lineupDate = text(col, "", 17, 0xFFFFD54F, true);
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

        // ---------- pestaña Historial: partidos guardados + historial en la web (Firebase) ----------
        histList = new LinearLayout(this);
        histList.setOrientation(LinearLayout.VERTICAL);
        histCol.addView(histList);
        text(histCol, " ", 10, 0, false);
        text(histCol, "🌐 Historial en la web", 22, 0xFFFFFFFF, true);
        cloudStatus = text(histCol, "", 14, 0xFFAAAAAA, false);
        cloudBox = new LinearLayout(this);
        cloudBox.setOrientation(LinearLayout.VERTICAL);
        histCol.addView(cloudBox);
        renderCloud();
        renderHistory();

        blanco.setText(prefs.getString("b", ""));
        color.setText(prefs.getString("c", ""));
        TextWatcher w = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) { }
            public void onTextChanged(CharSequence s, int a, int b2, int c) { }
            public void afterTextChanged(Editable e) { counts(); showLineupDate(); }
        };
        blanco.addTextChangedListener(w);
        color.addTextChangedListener(w);
        counts();
        showLineupDate();
        handleShare(getIntent());
    }

    // ---------- pestañas ----------
    private Button tabMatch, tabHist;
    private ScrollView pageMatch, pageHist;
    private LinearLayout histCol, histList;
    private TextView lineupDate;
    private String openMatch = null;   // partido desplegado en el historial

    private Button tab(LinearLayout row, String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        lp.leftMargin = lp.rightMargin = dp(4);
        row.addView(b, lp);
        return b;
    }

    private LinearLayout page(ScrollView sv) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        col.setPadding(pad, pad, pad, pad);
        sv.addView(col);
        return col;
    }

    private void showTab(boolean hist) {
        pageMatch.setVisibility(hist ? android.view.View.GONE : android.view.View.VISIBLE);
        pageHist.setVisibility(hist ? android.view.View.VISIBLE : android.view.View.GONE);
        for (Button b : new Button[]{tabMatch, tabHist}) {
            boolean on = (b == tabHist) == hist;
            GradientDrawable d = new GradientDrawable();
            d.setColor(on ? 0xFF2E7D32 : 0xFF303030);
            d.setCornerRadius(dp(24));
            b.setBackground(d);
            b.setTextColor(on ? Color.WHITE : 0xFFAAAAAA);
        }
        if (hist) renderHistory();
    }

    // ---------- fecha de la alineación ----------
    /** Cuándo se creó la alineación que hay en las cajas (al pegarla, compartirla o enviarla a mano). */
    private void showLineupDate() {
        long at = prefs.getLong("teamsAt", 0);
        boolean empty = blanco.getText().toString().trim().isEmpty() && color.getText().toString().trim().isEmpty();
        if (empty || at == 0) {
            lineupDate.setText("📅 Sin alineación: pega la del próximo partido");
            lineupDate.setTextColor(0xFFAAAAAA);
        } else {
            lineupDate.setText("📅 Alineación del " + History.day(at).toLowerCase(History.ES) + " (" + History.time(at) + ")");
            lineupDate.setTextColor(0xFFFFD54F);
        }
    }

    // ---------- historial de partidos ----------
    private void renderHistory() {
        if (histList == null) return;
        histList.removeAllViews();
        text(histList, "📅 Partidos jugados", 22, 0xFFFFFFFF, true);
        List<JSONObject> all = History.list(this);
        if (all.isEmpty()) {
            text(histList, "Todavía no hay partidos. Aparecen aquí al pulsar \"Finalizar partido\" en el reloj.",
                    14, 0xFFAAAAAA, false);
            return;
        }
        text(histList, all.size() + (all.size() == 1 ? " partido" : " partidos") + ". Toca uno para ver el detalle.",
                14, 0xFFAAAAAA, false);
        for (JSONObject m : all) {
            String id = m.optString("id");
            long start = m.optLong("start");
            int[] sc = score(m);
            Button b = button(histList, History.day(start) + "\n" + History.time(start) + "  ·  Blanco "
                    + sc[0] + " - " + sc[1] + " Color", id.equals(openMatch) ? 0xFF2E7D32 : 0xFF1C1C1C);
            b.setTextSize(15);
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            b.setPadding(dp(18), 0, dp(18), 0);
            b.getLayoutParams().height = dp(64);
            b.setOnClickListener(v -> { openMatch = id.equals(openMatch) ? null : id; renderHistory(); });
            if (id.equals(openMatch)) matchDetail(m);
        }
    }

    private static int[] score(JSONObject m) {
        JSONArray g = m.optJSONArray("goals");
        int b = 0, c = 0;
        if (g != null) for (int i = 0; i < g.length(); i++) if ("B".equals(g.optJSONObject(i).optString("t"))) b++; else c++;
        return new int[]{b, c};
    }

    private void matchDetail(JSONObject m) {
        StringBuilder teams = new StringBuilder();
        for (String[] k : new String[][]{{"b", "⚪ Blanco"}, {"c", "🟠 Color"}}) {
            JSONArray a = m.optJSONArray(k[0]);
            List<String> n = new java.util.ArrayList<>();
            if (a != null) for (int i = 0; i < a.length(); i++) n.add(a.optString(i));
            teams.append(k[1]).append(": ").append(n.isEmpty() ? "—" : String.join(", ", n)).append('\n');
        }
        text(histList, teams.toString().trim(), 15, 0xFFDDDDDD, false);
        String txt = Summary.text(m);
        TextView t = text(histList, txt.replace("*", ""), 15, 0xFFDDDDDD, false);   // los * son negritas de WhatsApp
        t.setTextIsSelectable(true);
        if (Cloud.configured() && cloud.signedIn())
            text(histList, cloud.uploaded(m.optString("id"), m.optLong("version")) ? "🌐 Guardado en la web ✓"
                    : "🌐 Pendiente de subir a la web", 13, 0xFFAAAAAA, false);
        button(histList, "Copiar resumen", 0xFF303030).setOnClickListener(v -> {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Resumen", txt));
            prefs.edit().putString("lastClip", String.valueOf(txt.hashCode())).apply();
            Toast.makeText(this, "Resumen copiado", Toast.LENGTH_SHORT).show();
        });
        button(histList, "Enviar por WhatsApp", 0xFF2E7D32).setOnClickListener(v -> share(txt));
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
        prefs.edit().putLong("teamsAt", System.currentTimeMillis()).apply();
        showLineupDate();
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
        bg.execute(() -> {
            StringBuilder err = new StringBuilder();
            int[] r = HistoryListener.uploadPending(this, err);
            runOnUiThread(() -> {
                renderHistory();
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
        prefs.edit().putString("clearedFor", key).putString("b", "").putString("c", "").putLong("teamsAt", 0).apply();
        blanco.setText("");
        color.setText("");
        status.setTextColor(0xFF81C784);
        status.setText("Partido finalizado ✓ (está en la pestaña Historial). Pega aquí la lista del próximo partido.");
        showLineupDate();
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
        share(summaryText);
    }

    private void share(String text) {
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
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
        if (prefs.getLong("teamsAt", 0) == 0) prefs.edit().putLong("teamsAt", System.currentTimeMillis()).apply();
        showLineupDate();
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
