package es.futsal.goles;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Sube los partidos finalizados a Firebase (Cloud Firestore) por su API REST,
 * con la cuenta de Firebase Authentication (email y contraseña) del dueño.
 * Llamar siempre fuera del hilo principal.
 */
final class Cloud {
    private final SharedPreferences p;

    Cloud(Context c) { p = c.getSharedPreferences("nube", Context.MODE_PRIVATE); }

    static boolean configured() { return !BuildConfig.FIREBASE_API_KEY.isEmpty() && !BuildConfig.FIREBASE_PROJECT_ID.isEmpty(); }
    boolean signedIn() { return !p.getString("refresh", "").isEmpty(); }
    String email() { return p.getString("email", ""); }
    void signOut() { p.edit().remove("refresh").remove("email").apply(); }

    // ---------- cuenta ----------
    /** Inicia sesión una vez; solo se guarda el token de sesión, no la contraseña. */
    void signIn(String email, String password) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
            body.put("returnSecureToken", true);
        } catch (Exception ignored) { }
        JSONObject r = http("POST", "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key="
                + BuildConfig.FIREBASE_API_KEY, "application/json", body.toString(), null);
        p.edit().putString("refresh", r.optString("refreshToken")).putString("email", email).apply();
    }

    private String idToken() throws IOException {
        String form = "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(p.getString("refresh", ""), "UTF-8");
        JSONObject r = http("POST", "https://securetoken.googleapis.com/v1/token?key=" + BuildConfig.FIREBASE_API_KEY,
                "application/x-www-form-urlencoded", form, null);
        String nr = r.optString("refresh_token");
        if (!nr.isEmpty()) p.edit().putString("refresh", nr).apply();
        return r.optString("id_token");
    }

    // ---------- partidos ----------
    boolean uploaded(String id, long version) { return p.getLong("up_" + id, -1) >= version; }

    /** Crea o sustituye el documento partidos/{id}. */
    void upload(String id, long version, JSONObject match) throws Exception {
        long start = match.optLong("start");
        JSONArray g = match.optJSONArray("goals");
        int sb = 0, sc = 0;
        if (g != null) for (int i = 0; i < g.length(); i++) if ("B".equals(g.optJSONObject(i).optString("t"))) sb++; else sc++;

        JSONObject f = new JSONObject();
        f.put("start", new JSONObject().put("integerValue", String.valueOf(start)));
        f.put("end", new JSONObject().put("integerValue", String.valueOf(match.optLong("end"))));
        f.put("fecha", str(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(start))));
        f.put("blanco", new JSONObject().put("integerValue", String.valueOf(sb)));
        f.put("color", new JSONObject().put("integerValue", String.valueOf(sc)));
        f.put("datos", str(match.toString()));
        f.put("resumen", str(Summary.text(match)));
        String db = "projects/" + BuildConfig.FIREBASE_PROJECT_ID + "/databases/(default)/documents";
        JSONObject write = new JSONObject().put("update",
                new JSONObject().put("name", db + "/partidos/" + id).put("fields", f));
        String body = new JSONObject().put("writes", new JSONArray().put(write)).toString();
        http("POST", "https://firestore.googleapis.com/v1/" + db + ":commit", "application/json", body, idToken());
        p.edit().putLong("up_" + id, version).apply();
    }

    private static JSONObject str(String s) throws Exception { return new JSONObject().put("stringValue", s); }

    private static JSONObject http(String method, String url, String type, String body, String bearer) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", type);
        if (bearer != null) c.setRequestProperty("Authorization", "Bearer " + bearer);
        try (OutputStream o = c.getOutputStream()) { o.write(body.getBytes(StandardCharsets.UTF_8)); }
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        if (in != null) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) buf.write(b, 0, n); }
        String text = buf.toString("UTF-8");
        if (code >= 400) {
            String msg = text;
            try { msg = new JSONObject(text).getJSONObject("error").optString("message", text); } catch (Exception ignored) { }
            throw new IOException(msg);
        }
        try { return new JSONObject(text); } catch (Exception e) { return new JSONObject(); }
    }
}
