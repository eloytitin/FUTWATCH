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
    // ---------- paleta (la misma que en el reloj y la web; contraste 4.5:1 o más) ----------
    static final int BG = 0xFF121212, CARD = 0xFF1E1E1E, GREY = 0xFF333333, GREEN = 0xFF2E7D32, RED = 0xFFC62828;
    static final int TEXT = 0xFFFFFFFF, DIM = 0xFFB0B0B0, OK = 0xFF81C784, ERR = 0xFFEF5350, NOTE = 0xFFFFD54F;
    static final int WHITE_TEAM = 0xFFF5F5F5, COLOR_TEAM = 0xFFF57C00, COLOR_TEXT = 0xFFFFA040;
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
        root.setBackgroundColor(BG);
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

        // ---------- marcador en directo (lo que manda el reloj), lo primero que se ve ----------
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(14));
        GradientDrawable cd = new GradientDrawable();
        cd.setColor(CARD);
        cd.setCornerRadius(dp(16));
        card.setBackground(cd);
        col.addView(card, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        card.addView(row);
        liveB = scoreCell(row, "BLANCO", TEXT);
        TextView dash = new TextView(this);
        dash.setText("–");
        dash.setTextSize(36);
        dash.setTextColor(DIM);
        row.addView(dash);
        liveC = scoreCell(row, "COLOR", COLOR_TEXT);
        row.setFocusable(true);
        liveState = text(card, "", 15, DIM, false);
        liveState.setGravity(Gravity.CENTER);
        liveRow = row;
        setScore(new int[]{0, 0});

        // sin partido en marcha: cajas para pegar los equipos. Con partido: campo con la alineación y resumen.
        LinearLayout page = col;
        idleBox = new LinearLayout(this);
        idleBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(idleBox);
        liveBox = new LinearLayout(this);
        liveBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(liveBox);
        col = idleBox;

        text(col, " ", 6, 0, false);
        text(col, "⚽ Equipos del partido", 22, TEXT, true);
        lineupDate = text(col, "", 17, NOTE, true);
        text(col, "Copia en WhatsApp el mensaje (o el trozo de chat) con los equipos y abre esta app: "
                + "se envían solos al reloj. También puedes compartir el mensaje con \"FUTWATCH\" "
                + "o pulsar el botón de pegar.", 14, DIM, false);
        button(col, "📋 Pegar de WhatsApp y enviar", GREEN).setOnClickListener(v -> pasteClipboard(true));
        status = text(col, "", 15, OK, true);

        text(col, "⚪ Blanco", 17, TEXT, true);
        blanco = box(col, WHITE_TEAM);
        blanco.setHint("Un jugador por línea o separados por comas");
        blanco.setContentDescription("Jugadores del equipo Blanco");
        nb = text(col, "", 13, DIM, false);
        text(col, "🟠 Color", 17, COLOR_TEXT, true);
        color = box(col, COLOR_TEAM);
        color.setHint("Un jugador por línea o separados por comas");
        color.setContentDescription("Jugadores del equipo Color");
        nc = text(col, "", 13, DIM, false);
        button(col, "Reenviar al reloj (si los corriges a mano)", GREY).setOnClickListener(v -> send());

        col = liveBox;
        text(col, " ", 6, 0, false);
        text(col, "Equipos del partido", 22, TEXT, true);
        field = new FieldView(this);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = dp(8);
        col.addView(field, flp);
        text(col, " ", 10, 0, false);
        text(col, "📊 Resumen del partido", 22, TEXT, true);
        summary = text(col, "", 16, TEXT, false);
        summary.setTextIsSelectable(true);
        button(col, "Enviar por WhatsApp", GREEN).setOnClickListener(v -> shareSummary());
        button(col, "Copiar resumen", GREY).setOnClickListener(v -> copySummary());
        if (Cloud.configured())
            button(col, "🌐 Ver en la web", GREY).setOnClickListener(v ->
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(webUrl()))));

        // ---------- pestaña Historial: partidos guardados + historial en la web (Firebase) ----------
        histList = new LinearLayout(this);
        histList.setOrientation(LinearLayout.VERTICAL);
        histCol.addView(histList);
        text(histCol, " ", 10, 0, false);
        text(histCol, "🌐 Historial en la web", 22, TEXT, true);
        cloudStatus = text(histCol, "", 14, DIM, false);
        cloudBox = new LinearLayout(this);
        cloudBox.setOrientation(LinearLayout.VERTICAL);
        histCol.addView(cloudBox);
        demoSection(histCol);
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
        showLive(null);
    }

    // ---------- marcador ----------
    private TextView liveB, liveC, liveState;
    private LinearLayout liveRow, idleBox, liveBox;
    private FieldView field;

    private TextView scoreCell(LinearLayout row, String label, int color) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(14);
        l.setTextColor(color);
        l.setTypeface(Typeface.DEFAULT_BOLD);
        l.setLetterSpacing(0.08f);
        cell.addView(l);
        TextView n = new TextView(this);
        n.setTextSize(44);
        n.setTextColor(color);
        n.setTypeface(Typeface.DEFAULT_BOLD);
        cell.addView(n);
        cell.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
        return n;
    }

    private void setScore(int[] sc) {
        liveB.setText(String.valueOf(sc[0]));
        liveC.setText(String.valueOf(sc[1]));
        liveRow.setContentDescription("Marcador: " + Stats.spoken(sc));
    }

    /**
     * Con partido en marcha: marcador, "En juego desde…", último gol, campo con la alineación y resumen.
     * Sin partido en marcha (o finalizado): solo "Sin partido en marcha" y las cajas para pegar los equipos.
     * Los partidos pasados están en la pestaña Historial.
     */
    private void showLive(JSONObject match) {
        boolean live = match != null && !match.optBoolean("finished") && match.optLong("start") != 0;
        liveRow.setVisibility(live ? android.view.View.VISIBLE : android.view.View.GONE);
        liveBox.setVisibility(live ? android.view.View.VISIBLE : android.view.View.GONE);
        idleBox.setVisibility(live ? android.view.View.GONE : android.view.View.VISIBLE);
        if (!live) {
            liveState.setText("Sin partido en marcha\nPega los equipos y empieza el partido en el reloj.");
            liveState.setTextColor(DIM);
            return;
        }
        JSONArray g = match.optJSONArray("goals");
        setScore(Stats.score(g));
        String state = "⏱ En juego desde las " + History.time(match.optLong("start"));
        if (g != null && g.length() > 0) {
            JSONObject last = g.optJSONObject(g.length() - 1);
            state += "\nÚltimo gol: " + last.optInt("m") + "' " + Stats.goalText(last);
        }
        liveState.setText(state);
        liveState.setTextColor(DIM);
        field.setTeams(names(match.optJSONArray("b")), names(match.optJSONArray("c")));
    }

    private static List<String> names(JSONArray a) {
        List<String> out = new java.util.ArrayList<>();
        if (a != null) for (int i = 0; i < a.length(); i++) out.add(a.optString(i));
        return out;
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
            d.setColor(on ? GREEN : GREY);
            d.setCornerRadius(dp(24));
            b.setBackground(d);
            b.setTextColor(on ? TEXT : DIM);
            b.setSelected(on);
            b.setContentDescription("Pestaña " + b.getText().toString().replaceAll("[^\\p{L} ]", "").trim()
                    + (on ? ", seleccionada" : ""));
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
            lineupDate.setTextColor(DIM);
        } else {
            lineupDate.setText("📅 Alineación del " + History.day(at).toLowerCase(History.ES) + " (" + History.time(at) + ")");
            lineupDate.setTextColor(NOTE);
        }
    }

    // ---------- historial de partidos ----------
    private void renderHistory() {
        if (histList == null) return;
        histList.removeAllViews();
        text(histList, "📅 Partidos jugados", 22, TEXT, true);
        List<JSONObject> all = History.list(this);
        if (all.isEmpty()) {
            text(histList, "Todavía no hay partidos. Aparecen aquí al pulsar \"Finalizar partido\" en el reloj.",
                    14, DIM, false);
            return;
        }
        text(histList, all.size() + (all.size() == 1 ? " partido" : " partidos") + ". Toca uno para ver el detalle.",
                14, DIM, false);
        for (JSONObject m : all) {
            String id = m.optString("id");
            long start = m.optLong("start");
            int[] sc = Stats.score(m.optJSONArray("goals"));
            Button b = button(histList, History.day(start) + "\n" + History.time(start) + "  ·  Blanco "
                    + sc[0] + " - " + sc[1] + " Color", id.equals(openMatch) ? GREEN : CARD);
            b.setTextSize(15);
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            b.setPadding(dp(18), 0, dp(18), 0);
            b.getLayoutParams().height = dp(64);
            b.setContentDescription(History.day(start) + ", " + History.time(start) + ". " + Stats.spoken(sc)
                    + (id.equals(openMatch) ? ". Abierto, toca para cerrar" : ". Toca para ver el detalle"));
            b.setOnClickListener(v -> { openMatch = id.equals(openMatch) ? null : id; renderHistory(); });
            if (id.equals(openMatch)) matchDetail(m);
        }
    }

    private boolean deleteArmed = false;

    /** Detalle de un partido del historial: equipos, goles (cada uno con Editar), resumen y Eliminar partido. */
    private void matchDetail(JSONObject m) {
        long start = m.optLong("start"), end = m.optLong("end");
        if (end > start) text(histList, "Duración: " + ((end - start) / 60000) + " min", 14, DIM, false);
        StringBuilder teams = new StringBuilder();
        for (String[] k : new String[][]{{"b", "⚪ Blanco"}, {"c", "🟠 Color"}}) {
            List<String> n = names(m.optJSONArray(k[0]));
            teams.append(k[1]).append(": ").append(n.isEmpty() ? "—" : String.join(", ", n)).append('\n');
        }
        text(histList, teams.toString().trim(), 15, TEXT, false);
        button(histList, "Cambiar jugador", GREY).setOnClickListener(v -> changePlayer(m));

        text(histList, "Goles", 18, TEXT, true);
        JSONArray g = m.optJSONArray("goals");
        if (g == null || g.length() == 0) text(histList, "Sin goles", 14, DIM, false);
        int b = 0, c = 0;
        for (int i = 0; g != null && i < g.length(); i++) {
            JSONObject o = g.optJSONObject(i);
            boolean white = Stats.BLANCO.equals(o.optString("t"));
            if (white) b++; else c++;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(4), dp(4), dp(4));
            GradientDrawable bgd = new GradientDrawable();
            bgd.setColor(CARD);
            bgd.setCornerRadius(dp(12));
            row.setBackground(bgd);
            TextView t = new TextView(this);
            t.setText(o.optInt("m") + "' " + Stats.goalText(o) + " · " + b + "-" + c);
            t.setTextSize(15);
            t.setTextColor(white ? TEXT : COLOR_TEXT);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            Button e = new Button(this);
            e.setText("Editar");
            e.setAllCaps(false);
            e.setTextColor(TEXT);
            e.setStateListAnimator(null);
            GradientDrawable ed = new GradientDrawable();
            ed.setColor(GREY);
            ed.setCornerRadius(dp(20));
            e.setBackground(ed);
            e.setContentDescription("Editar gol del minuto " + o.optInt("m") + ", " + Stats.spokenGoal(o));
            int index = i;
            e.setOnClickListener(v -> editGoal(m, index));
            row.addView(e, new LinearLayout.LayoutParams(-2, dp(44)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(6);
            histList.addView(row, lp);
        }
        button(histList, "+ Añadir gol", GREY).setOnClickListener(v -> editGoal(m, -1));

        List<String> an = Anecdotes.list(this, m.optString("id"));
        if (!an.isEmpty()) {
            text(histList, "Anécdotas para la portada", 18, TEXT, true);
            for (String a : an) text(histList, "🎤 " + a, 15, TEXT, false).setTextIsSelectable(true);
            text(histList, "A la web van cifradas y no salen en el resumen."
                    + (Anecdotes.pending(this, m.optString("id")) ? " Pendientes de subir." : ""), 13, DIM, false);
        }

        String txt = Summary.text(m);
        text(histList, " ", 6, 0, false);
        TextView t = text(histList, txt.replace("*", ""), 15, TEXT, false);   // los * son negritas de WhatsApp
        t.setTextIsSelectable(true);
        if (Cloud.configured() && cloud.signedIn())
            text(histList, cloud.uploaded(m.optString("id"), m.optLong("version")) ? "🌐 Guardado en la web ✓"
                    : "🌐 Pendiente de subir a la web", 13, DIM, false);
        button(histList, "Enviar por WhatsApp", GREEN).setOnClickListener(v -> share(txt));
        button(histList, "Copiar resumen", GREY).setOnClickListener(v -> {
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Resumen", txt));
            prefs.edit().putString("lastClip", String.valueOf(txt.hashCode())).apply();
            Toast.makeText(this, "Resumen copiado", Toast.LENGTH_SHORT).show();
        });
        Button del = button(histList, "Eliminar partido", RED);
        deleteArmed = false;
        del.setOnClickListener(v -> {
            if (!deleteArmed) {
                deleteArmed = true;
                del.setText("¿Eliminar? Toca otra vez");
                del.postDelayed(() -> { deleteArmed = false; del.setText("Eliminar partido"); }, 3000);
                return;
            }
            deleteMatch(m.optString("id"));
        });
        text(histList, "Se borra del móvil, del reloj y de la web.", 13, DIM, false);
    }

    // ---------- datos de prueba (para enseñar la app) ----------
    /**
     * "Cargar partidos de prueba": borra todos los partidos (móvil, reloj y web, y el directo de la web) y crea
     * partidos inventados los lunes, viernes y sábados desde el 1 de noviembre de 2026 hasta ayer.
     * Pide tocar dos veces, porque lo borrado no se puede recuperar.
     */
    private void demoSection(LinearLayout col) {
        text(col, " ", 10, 0, false);
        text(col, "🧪 Datos de prueba", 22, TEXT, true);
        text(col, "Para enseñar la app: borra todos los partidos del móvil, del reloj y de la web y crea partidos "
                + "inventados (lunes, viernes y sábados desde noviembre, hasta ayer). Lo borrado no se recupera.",
                14, DIM, false);
        Button b = button(col, "Cargar partidos de prueba", GREY);
        b.setOnClickListener(v -> {
            if (!"armed".equals(b.getTag())) {
                b.setTag("armed");
                b.setText("¿Borrar todo y cargar? Toca otra vez");
                ((GradientDrawable) b.getBackground()).setColor(RED);
                b.postDelayed(() -> {
                    b.setTag(null);
                    b.setText("Cargar partidos de prueba");
                    ((GradientDrawable) b.getBackground()).setColor(GREY);
                }, 3000);
                return;
            }
            b.setTag(null);
            b.setEnabled(false);
            b.setText("Cargando…");
            bg.execute(() -> {
                String msg = loadDemo();
                runOnUiThread(() -> {
                    b.setEnabled(true);
                    b.setText("Cargar partidos de prueba");
                    ((GradientDrawable) b.getBackground()).setColor(GREY);
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    openMatch = null;
                    renderHistory();
                    renderCloud();
                });
            });
        });
    }

    /** Hace el trabajo de "Cargar partidos de prueba" (fuera del hilo principal). Devuelve el resultado. */
    private String loadDemo() {
        boolean web = Cloud.configured() && cloud.signedIn();
        // 1. todos los partidos que hay: los del móvil y, si hay cuenta, los de la web
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (JSONObject m : History.list(this)) ids.add(m.optString("id"));
        if (web) {
            try { ids.addAll(Cloud.fetchAll().keySet()); }
            catch (Exception e) { return "No se pudo leer la web: " + Cloud.friendly(e.getMessage()) + ". No se ha borrado nada."; }
        }
        // 2. borrarlos del móvil, del reloj (/borrados) y de la web
        int failed = 0;
        for (String id : ids) {
            History.delete(this, id);
            Wearable.getDataClient(this).deleteDataItems(Uri.parse("wear://*/historial/" + id));
        Wearable.getDataClient(this).deleteDataItems(Uri.parse("wear://*" + Anecdotes.PATH + id));
            if (web) {
                try { cloud.delete(id); } catch (Exception e) { failed++; }
            }
        }
        com.google.android.gms.wearable.PutDataMapRequest del =
                com.google.android.gms.wearable.PutDataMapRequest.create("/borrados");
        del.getDataMap().putString("ids", new JSONArray(History.deletedIds(this)).toString());
        Wearable.getDataClient(this).putDataItem(del.asPutDataRequest().setUrgent());
        if (web) {
            try { cloud.deleteLive(); } catch (Exception e) { failed++; }
        }
        // 3. crear los partidos de prueba
        java.util.List<JSONObject> demo = Demo.matches(2026, 11, 1, System.currentTimeMillis(),
                java.util.TimeZone.getDefault());
        long v = System.currentTimeMillis();
        for (JSONObject m : demo) {
            String id = String.valueOf(m.optLong("start"));
            History.save(this, id, v, m.toString());
            if (web) {
                try { cloud.upload(id, v, m); } catch (Exception e) { failed++; }
            }
        }
        History.publish(this);   // el Calendario del reloj
        String out = "Borrados " + ids.size() + " partidos y creados " + demo.size() + " de prueba.";
        if (!web) out += " Sin cuenta de la web: solo en el móvil y el reloj.";
        if (failed > 0) out += " " + failed + " cambios no llegaron a la web (¿sin internet?).";
        return out;
    }

    // ---------- corregir partidos del historial ----------
    /** Guarda el partido corregido: en el móvil, en el reloj (su calendario) y en la web. */
    private void saveEdited(JSONObject m) {
        String id = m.optString("id");
        JSONObject clean;
        try {
            clean = new JSONObject(m.toString());
            clean.remove("id");
            clean.remove("version");
        } catch (Exception e) { return; }
        long v = System.currentTimeMillis();
        String json = clean.toString();
        History.save(this, id, v, json);
        History.publish(this);
        com.google.android.gms.wearable.PutDataMapRequest req =
                com.google.android.gms.wearable.PutDataMapRequest.create("/historial/" + id);
        req.getDataMap().putString("json", json);
        req.getDataMap().putLong("t", v);
        Wearable.getDataClient(this).putDataItem(req.asPutDataRequest().setUrgent());
        if (Cloud.configured() && cloud.signedIn())
            bg.execute(() -> {
                try { cloud.upload(id, v, clean); }
                catch (Exception ignored) { }   // queda "pendiente" y se reintenta al abrir la app
                try { cloud.fixLive(clean); }    // si sigue en "Directo" de la web, también ahí
                catch (Exception ignored) { }
                runOnUiThread(this::renderHistory);
            });
        renderHistory();
    }

    /** Borra un partido del móvil, del reloj (aviso por /borrados) y de la web. */
    private void deleteMatch(String id) {
        cloud.markDelete(id);   // antes de borrarlo aquí: así no se toma por un partido recuperado en la web
        History.delete(this, id);
        History.publish(this);
        Wearable.getDataClient(this).deleteDataItems(Uri.parse("wear://*/historial/" + id));
        Wearable.getDataClient(this).deleteDataItems(Uri.parse("wear://*" + Anecdotes.PATH + id));
        com.google.android.gms.wearable.PutDataMapRequest req =
                com.google.android.gms.wearable.PutDataMapRequest.create("/borrados");
        req.getDataMap().putString("ids", new JSONArray(History.deletedIds(this)).toString());
        Wearable.getDataClient(this).putDataItem(req.asPutDataRequest().setUrgent());
        openMatch = null;
        if (Cloud.configured() && cloud.signedIn())
            bg.execute(() -> {
                try { cloud.delete(id); }
                catch (Exception ignored) { }   // se reintenta con "Reintentar subida" o al abrir la app
                runOnUiThread(this::renderCloud);
            });
        Toast.makeText(this, "Partido eliminado", Toast.LENGTH_SHORT).show();
        renderHistory();
    }

    /** Cambia a un jugador por otro solo en este partido: equipo, goles y asistencias. */
    private void changePlayer(JSONObject m) {
        final String[] old = {""};
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));
        box.setBackgroundColor(BG);
        sv.addView(box);
        EditText name = new EditText(this);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setTextColor(TEXT);
        name.setHint("Nombre del que jugó");
        name.setHintTextColor(DIM);
        name.setContentDescription("Nombre del jugador que jugó de verdad");
        Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            box.removeAllViews();
            text(box, "Quita a", 16, TEXT, true);
            chips(box, names(m.optJSONArray("b")).toArray(new String[0]), old[0], WHITE_TEAM, v -> { old[0] = v; draw[0].run(); });
            chips(box, names(m.optJSONArray("c")).toArray(new String[0]), old[0], COLOR_TEAM, v -> { old[0] = v; draw[0].run(); });
            text(box, "Pon a", 16, TEXT, true);
            box.addView(name);
            text(box, "Sus goles y asistencias de este partido pasan al nuevo. Los demás partidos no cambian.", 13, DIM, false);
        };
        draw[0].run();
        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Cambiar jugador")
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar cambios", null)
                .create();
        dlg.setOnShowListener(x -> dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (old[0].isEmpty()) { Toast.makeText(this, "Elige a quién quitas", Toast.LENGTH_SHORT).show(); return; }
            List<String> n = Names.split(name.getText().toString());
            if (n.size() != 1) { Toast.makeText(this, "Escribe un solo nombre", Toast.LENGTH_SHORT).show(); return; }
            if (!Names.replacePlayer(m, old[0], n.get(0))) {
                Toast.makeText(this, n.get(0) + " ya está en este partido", Toast.LENGTH_SHORT).show();
                return;
            }
            dlg.dismiss();
            saveEdited(m);
        }));
        dlg.show();
    }

    /** Editar (index >= 0) o añadir (index = -1) un gol: tipo, equipo, goleador, asistencia y minuto. */
    private void editGoal(JSONObject m, int index) {
        JSONArray goals = m.optJSONArray("goals");
        if (goals == null) goals = new JSONArray();
        JSONObject g0 = index >= 0 ? goals.optJSONObject(index) : null;
        final String[] st = {
                g0 == null ? Stats.BLANCO : g0.optString("t"),        // 0: equipo al que suma
                g0 == null ? "" : g0.optString("s"),                    // 1: goleador
                g0 == null ? "" : g0.optString("a"),                    // 2: asistencia
                Stats.isOwnGoal(g0) ? "og" : Stats.isPenalty(g0) ? "p" : "gol"};      // 3: tipo
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));
        box.setBackgroundColor(BG);
        sv.addView(box);
        EditText minute = new EditText(this);
        minute.setInputType(InputType.TYPE_CLASS_NUMBER);
        minute.setTextColor(TEXT);
        minute.setHint("Minuto");
        minute.setHintTextColor(DIM);
        minute.setContentDescription("Minuto del gol");
        minute.setText(g0 == null ? "" : String.valueOf(g0.optInt("m")));
        Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            box.removeAllViews();
            if (g0 != null) text(box, "Antes: " + Stats.goalText(g0) + " · " + (Stats.BLANCO.equals(g0.optString("t")) ? "Blanco" : "Color"), 13, DIM, false);
            text(box, "Tipo", 16, TEXT, true);
            chips(box, new String[]{"Gol", "Penalti", "Autogol"}, "og".equals(st[3]) ? "Autogol" : "p".equals(st[3]) ? "Penalti" : "Gol", GREEN, v -> {
                String type = "Autogol".equals(v) ? "og" : "Penalti".equals(v) ? "p" : "gol";
                if ("og".equals(type) != "og".equals(st[3])) st[1] = "";   // el goleador pasa a ser del otro equipo
                st[3] = type; st[2] = ""; draw[0].run(); });
            text(box, "Suma al equipo", 16, TEXT, true);
            chips(box, new String[]{"Blanco", "Color"}, Stats.BLANCO.equals(st[0]) ? "Blanco" : "Color", GREEN, v -> {
                st[0] = "Blanco".equals(v) ? Stats.BLANCO : Stats.COLOR; st[1] = ""; st[2] = ""; draw[0].run(); });
            boolean og = "og".equals(st[3]);
            String scorerTeam = og ? (Stats.BLANCO.equals(st[0]) ? "c" : "b") : (Stats.BLANCO.equals(st[0]) ? "b" : "c");
            List<String> pool = names(m.optJSONArray(scorerTeam));
            text(box, og ? "Autogol de (equipo rival)" : "Gol de", 16, TEXT, true);
            chips(box, pool.toArray(new String[0]), st[1], "b".equals(scorerTeam) ? WHITE_TEAM : COLOR_TEAM, v -> {
                st[1] = v; if (v.equals(st[2])) st[2] = ""; draw[0].run(); });
            if ("gol".equals(st[3])) {
                text(box, "Asistencia de", 16, TEXT, true);
                List<String> mates = names(m.optJSONArray(scorerTeam));
                mates.remove(st[1]);
                mates.add("Sin asistencia");
                chips(box, mates.toArray(new String[0]), st[2].isEmpty() ? "Sin asistencia" : st[2],
                        "b".equals(scorerTeam) ? WHITE_TEAM : COLOR_TEAM, v -> {
                            st[2] = "Sin asistencia".equals(v) ? "" : v; draw[0].run(); });
            }
            text(box, "Minuto", 16, TEXT, true);
            if (minute.getParent() != null) ((LinearLayout) minute.getParent()).removeView(minute);
            box.addView(minute);
        };
        draw[0].run();
        JSONArray all = goals;
        android.app.AlertDialog.Builder db = new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(g0 == null ? "Añadir gol" : "Editar gol · " + g0.optInt("m") + "'")
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar cambios", null);
        if (g0 != null) db.setNeutralButton("Borrar este gol", (d, w) -> {
            all.remove(index);
            saveEdited(m);
        });
        android.app.AlertDialog dlg = db.create();
        dlg.setOnShowListener(x -> dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (st[1].isEmpty()) { Toast.makeText(this, "Elige quién lo marcó", Toast.LENGTH_SHORT).show(); return; }
            try {
                int min;
                try { min = Integer.parseInt(minute.getText().toString().trim()); } catch (Exception e) { min = g0 == null ? 1 : g0.optInt("m"); }
                JSONObject o = new JSONObject().put("t", st[0]).put("s", st[1])
                        .put("a", "gol".equals(st[3]) ? st[2] : "").put("m", min);
                if ("og".equals(st[3])) o.put("og", true);
                if ("p".equals(st[3])) o.put("p", true);
                if (index >= 0) all.put(index, o);
                else {   // añadido: en su sitio según el minuto
                    int at = all.length();
                    for (int i = 0; i < all.length(); i++) if (all.optJSONObject(i).optInt("m") > min) { at = i; break; }
                    for (int i = all.length(); i > at; i--) all.put(i, all.get(i - 1));
                    all.put(at, o);
                }
                m.put("goals", all);
            } catch (Exception e) { return; }
            dlg.dismiss();
            saveEdited(m);
        }));
        dlg.show();
    }

    /** Fila de opciones (una marcada) para el diálogo de editar gol. */
    private void chips(LinearLayout p, String[] options, String selected, int color, java.util.function.Consumer<String> pick) {
        LinearLayout row = null;
        for (int i = 0; i < options.length; i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                p.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            String o = options[i];
            boolean on = o.equals(selected);
            Button b = new Button(this);
            b.setText(on ? "✓ " + o : o);
            b.setAllCaps(false);
            b.setTextSize(14);
            b.setSingleLine(true);
            b.setStateListAnimator(null);
            boolean neutral = color == GREEN;
            GradientDrawable d = new GradientDrawable();
            d.setColor(neutral ? (on ? GREEN : GREY) : (on ? color : GREY));
            d.setCornerRadius(dp(20));
            if (on && !neutral) d.setStroke(dp(3), NOTE);
            b.setBackground(d);
            b.setTextColor(neutral ? TEXT : (on ? 0xFF121212 : TEXT));
            b.setContentDescription(o + (on ? ", elegido" : ""));
            b.setOnClickListener(v -> pick.accept(o));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1f);
            lp.setMargins(dp(3), dp(4), dp(3), dp(4));
            row.addView(b, lp);
        }
        if (row != null) for (int i = options.length % 3; i != 0 && i < 3; i++)
            row.addView(new android.view.View(this), new LinearLayout.LayoutParams(0, 1, 1f));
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

    /** Al volver a la app desde WhatsApp: si lo copiado trae equipos nuevos y completos, se envían solos. */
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
        if (t.foundHeader && !t.blanco.isEmpty() && !t.color.isEmpty()) {
            String problem = t.problem();
            if (problem == null) return true;
            fail(problem + " No la he enviado: revisa las cajas y pulsa Reenviar.");
            return false;
        }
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
            EditText email = box(cloudBox, GREY);
            email.setMinLines(1);
            email.setHint("Email de la cuenta de Firebase");
            email.setHintTextColor(DIM);
            email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            EditText pass = box(cloudBox, GREY);
            pass.setMinLines(1);
            pass.setHint("Contraseña");
            pass.setHintTextColor(DIM);
            pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            email.setContentDescription("Email de la cuenta de Firebase");
            pass.setContentDescription("Contraseña");
            button(cloudBox, "Conectar", GREEN).setOnClickListener(v -> {
                String e = email.getText().toString().trim(), pw = pass.getText().toString();
                if (e.isEmpty() || pw.isEmpty()) { cloudStatus.setText("Escribe el email y la contraseña"); return; }
                cloudStatus.setText("Conectando…");
                bg.execute(() -> {
                    try {
                        cloud.signIn(e, pw);
                        runOnUiThread(() -> { renderCloud(); syncHistory(); });
                    } catch (Exception ex) {
                        runOnUiThread(() -> cloudStatus.setText("No se pudo conectar: " + Cloud.friendly(ex.getMessage())));
                    }
                });
            });
            return;
        }
        cloudStatus.setText("Conectado como " + cloud.email() + ".\nEl partido en curso sale en directo en la web, y al pulsar \"Finalizar partido\" en el reloj se guarda en el historial.");
        button(cloudBox, "Abrir el historial", GREEN).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(webUrl()))));
        int pending = cloud.pendingDeletes().size();
        for (JSONObject m : History.list(this)) if (!cloud.uploaded(m.optString("id"), m.optLong("version"))
                || Anecdotes.pending(this, m.optString("id"))) pending++;
        if (pending > 0) {
            text(cloudBox, pending + (pending == 1 ? " cambio pendiente" : " cambios pendientes")
                    + " de subir a la web (¿sin internet?)", 15, NOTE, false);
            button(cloudBox, "Reintentar subida", GREY).setOnClickListener(v -> syncHistory());
        }
        Button out = button(cloudBox, "Desconectar cuenta", GREY);
        out.setOnClickListener(v -> {
            // como en el reloj: toca otra vez para confirmar (sin cuenta no se suben los partidos)
            if (!"armed".equals(out.getTag())) {
                out.setTag("armed");
                out.setText("¿Desconectar? Toca otra vez");
                ((GradientDrawable) out.getBackground()).setColor(RED);
                out.postDelayed(this::renderCloud, 3000);
                return;
            }
            cloud.signOut();
            renderCloud();
        });
    }

    /** Sube lo que el reloj haya finalizado y aún no esté en la web. */
    private void syncHistory() {
        bg.execute(() -> {
            StringBuilder err = new StringBuilder();
            int[] r = HistoryListener.uploadPending(this, err);
            runOnUiThread(() -> {
                renderHistory();
                renderCloud();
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
            JSONObject match = Names.canonicalMatch(new JSONObject(m.getString("json", "{}")));
            summaryText = Summary.text(match);
            summaryTime = t;
            summary.setText(summaryText.replace("*", ""));   // los * son negritas de WhatsApp
            showLive(match);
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
        status.setTextColor(OK);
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

        status.setTextColor(DIM);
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

    private void ok(String s) { status.setTextColor(OK); status.setText(s); }
    private void fail(String s) { status.setTextColor(ERR); status.setText(s); }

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
        e.setTextColor(TEXT);
        e.setHintTextColor(DIM);
        e.setTextSize(17);
        GradientDrawable d = new GradientDrawable();
        d.setColor(CARD);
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
        b.setTextColor(TEXT);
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
