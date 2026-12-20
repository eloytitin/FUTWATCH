package es.futsal.goles;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/**
 * Dictar el gol: "gol de Juan, asistencia de Pedro".
 * Extra opcional "team": si viene, solo busca en ese equipo.
 */
public class VoiceActivity extends Activity {
    private static final int REQ_SPEECH = 10, REQ_PERM = 11;
    private Store store;
    private String team;
    private SpeechRecognizer recognizer;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        team = getIntent().getStringExtra("team");
        listen();
    }

    private void listen() {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "🎤 Escuchando…", 18, 0xFFFFFFFF, true);
        Ui.text(col, "Di: \"Juan, asistencia de Pedro\"\no \"Juan sin asistencia\"", 12, 0xFFAAAAAA, false);

        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Goleador y asistente");
        try {
            startActivityForResult(i, REQ_SPEECH);
        } catch (ActivityNotFoundException e) {
            listenDirect();   // el reloj no tiene pantalla de dictado: usar el reconocedor directamente
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_SPEECH) return;
        if (res != RESULT_OK || data == null) { finish(); return; }
        handle(data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS));
    }

    // ---------- alternativa: SpeechRecognizer (necesita permiso de micrófono) ----------
    private void listenDirect() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Este reloj no tiene reconocimiento de voz", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_PERM);
            return;
        }
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onResults(Bundle r) { handle(r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)); }
            @Override public void onError(int error) { showFail(null); }
            @Override public void onReadyForSpeech(Bundle p) { }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float v) { }
            @Override public void onBufferReceived(byte[] b) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onPartialResults(Bundle p) { }
            @Override public void onEvent(int t, Bundle p) { }
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        recognizer.startListening(i);
    }

    @Override public void onRequestPermissionsResult(int req, String[] p, int[] g) {
        if (req == REQ_PERM && g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) listenDirect();
        else { Toast.makeText(this, "Sin permiso de micrófono", Toast.LENGTH_SHORT).show(); finish(); }
    }

    @Override protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        super.onDestroy();
    }

    // ---------- interpretar y confirmar ----------
    private void handle(List<String> heard) {
        if (heard == null || heard.isEmpty()) { showFail(null); return; }
        for (String h : heard) {
            Voice.Result r = Voice.parse(h, store.team(Store.BLANCO), store.team(Store.COLOR), team);
            if (r != null) { confirm(r, h); return; }
        }
        showFail(heard.get(0));
    }

    private void confirm(Voice.Result r, String heard) {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "\"" + heard + "\"", 11, 0xFF999999, false);
        Ui.text(col, "Gol " + Ui.name(r.team), 14, r.team.equals(Store.BLANCO) ? 0xFFFFFFFF : 0xFFFFA040, true);
        Ui.text(col, r.scorer, 20, 0xFFFFFFFF, true);
        Ui.text(col, r.assist == null ? "sin asistencia" : "asist. " + r.assist, 15, 0xFFDDDDDD, false);
        Ui.button(col, "✓ Guardar", Ui.GREEN_BG, 0xFFFFFFFF, 56).setOnClickListener(v -> {
            store.addGoal(r.team, r.scorer, r.assist);
            Vibrator vib = getSystemService(Vibrator.class);
            if (vib != null) vib.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE));
            Toast.makeText(this, "¡Gol de " + r.scorer + "! " + store.score(Store.BLANCO) + "-" + store.score(Store.COLOR),
                    Toast.LENGTH_SHORT).show();
            finish();
        });
        Ui.button(col, "🎤 Repetir", Ui.GREY_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> listen());
        Ui.button(col, "Elegir a mano", Ui.GREY_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> manual(r.team));
        Ui.button(col, "Cancelar", Ui.RED_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> finish());
    }

    private void showFail(String heard) {
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "No te he entendido", 16, 0xFFFFFFFF, true);
        if (heard != null) Ui.text(col, "\"" + heard + "\"", 12, 0xFF999999, false);
        Ui.button(col, "🎤 Repetir", Ui.GREEN_BG, 0xFFFFFFFF, 52).setOnClickListener(v -> listen());
        if (team != null) Ui.button(col, "Elegir a mano", Ui.GREY_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> manual(team));
        Ui.button(col, "Cancelar", Ui.RED_BG, 0xFFFFFFFF, 44).setOnClickListener(v -> finish());
    }

    private void manual(String t) {
        Intent i = new Intent(this, PickActivity.class);
        i.putExtra("team", t);
        startActivity(i);
        finish();
    }
}
