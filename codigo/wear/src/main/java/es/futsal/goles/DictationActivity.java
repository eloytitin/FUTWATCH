package es.futsal.goles;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.List;

/**
 * Escuchar por el micrófono y convertirlo en texto (español). Usa la pantalla de dictado del reloj y, si no la
 * tiene, el reconocedor directamente. Lo usan el dictado de goles y el de anécdotas.
 */
abstract class DictationActivity extends Activity {
    private static final int REQ_SPEECH = 10, REQ_PERM = 11;
    private SpeechRecognizer recognizer;
    private String prompt;

    /** Lo que se ha entendido, de más a menos probable. null o vacío = nada. */
    abstract void heard(List<String> phrases);

    /** Se ha cerrado el dictado sin decir nada, o no se puede dictar. */
    abstract void cancelled();

    /** Abre el dictado. hint: ayuda que se ve mientras escucha; prompt: título de la pantalla de dictado. */
    final void dictate(String hint, String prompt) {
        this.prompt = prompt;
        LinearLayout col = Ui.screen(this);
        Ui.text(col, "🎤 Escuchando…", 18, Ui.TEXT, true);
        Ui.text(col, hint, 12, Ui.TEXT_DIM, false);
        try {
            startActivityForResult(intent(), REQ_SPEECH);
        } catch (ActivityNotFoundException e) {
            listenDirect();   // el reloj no tiene pantalla de dictado: usar el reconocedor directamente
        }
    }

    private Intent intent() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        if (prompt != null) i.putExtra(RecognizerIntent.EXTRA_PROMPT, prompt);
        return i;
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_SPEECH) return;
        if (res != RESULT_OK || data == null) { cancelled(); return; }
        heard(data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS));
    }

    // ---------- alternativa: SpeechRecognizer (necesita permiso de micrófono) ----------
    private void listenDirect() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Este reloj no tiene reconocimiento de voz", Toast.LENGTH_LONG).show();
            cancelled();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_PERM);
            return;
        }
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onResults(Bundle r) { heard(r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)); }
            @Override public void onError(int error) { heard(null); }
            @Override public void onReadyForSpeech(Bundle p) { }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float v) { }
            @Override public void onBufferReceived(byte[] b) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onPartialResults(Bundle p) { }
            @Override public void onEvent(int t, Bundle p) { }
        });
        recognizer.startListening(intent());
    }

    @Override public void onRequestPermissionsResult(int req, String[] p, int[] g) {
        if (req != REQ_PERM) return;
        if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) listenDirect();
        else { Toast.makeText(this, "Sin permiso de micrófono", Toast.LENGTH_SHORT).show(); cancelled(); }
    }

    @Override protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        super.onDestroy();
    }
}
