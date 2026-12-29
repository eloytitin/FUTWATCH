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
        Names.canonicalMatch(match);
        long start = match.optLong("start");
        int[] score = Stats.score(match.optJSONArray("goals"));
        int sb = score[0], sc = score[1];

        JSONObject f = new JSONObject();
        f.put("start", new JSONObject().put("integerValue", String.valueOf(start)));
        f.put("end", new JSONObject().put("integerValue", String.valueOf(match.optLong("end"))));
        f.put("fecha", str(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(start))));
        f.put("blanco", new JSONObject().put("integerValue", String.valueOf(sb)));
        f.put("color", new JSONObject().put("integerValue", String.valueOf(sc)));
        f.put("datos", str(match.toString()));
        f.put("resumen", str(Summary.text(match)));
        commit("partidos/" + id, f, true);   // sin tocar las anécdotas, que van en su propio campo
        p.edit().putLong("up_" + id, version).apply();
    }

    /**
     * Pone las anécdotas (cifradas con Sealed) en el campo "anecdotas" de un partido que ya está en la web, sin tocar
     * lo demás. null = quitarlas. Si el partido aún no está, falla y se reintenta después.
     */
    void uploadAnecdotes(String id, String sealed) throws Exception {
        String db = "projects/" + BuildConfig.FIREBASE_PROJECT_ID + "/databases/(default)/documents";
        JSONObject f = new JSONObject();
        if (sealed != null) f.put("anecdotas", str(sealed));
        JSONObject write = new JSONObject()
                .put("update", new JSONObject().put("name", db + "/partidos/" + id).put("fields", f))
                .put("updateMask", new JSONObject().put("fieldPaths", new JSONArray().put("anecdotas")))
                .put("currentDocument", new JSONObject().put("exists", true));
        String body = new JSONObject().put("writes", new JSONArray().put(write)).toString();
        http("POST", "https://firestore.googleapis.com/v1/" + db + ":commit", "application/json", body, idToken());
    }

    /**
     * Partido en curso para la web ("En directo"): el documento directo/actual se sustituye con cada cambio
     * que manda el reloj (gol, asistencia, equipos, finalizar).
     */
    void uploadLive(JSONObject match, long updated) throws Exception {
        if (updated <= p.getLong("live_t", 0)) return;     // ya subido (o llega uno más antiguo)
        Names.canonicalMatch(match);
        int[] score = Stats.score(match.optJSONArray("goals"));
        JSONObject f = new JSONObject();
        f.put("actualizado", new JSONObject().put("integerValue", String.valueOf(updated)));
        f.put("blanco", new JSONObject().put("integerValue", String.valueOf(score[0])));
        f.put("color", new JSONObject().put("integerValue", String.valueOf(score[1])));
        f.put("datos", str(match.toString()));
        commit("directo/actual", f);
        p.edit().putLong("live_t", updated).apply();
    }

    /**
     * Al corregir un partido del historial: si es el mismo que sigue en "Directo" de la web (directo/actual),
     * se le ponen también los equipos y los goles corregidos, para que no se quede con el marcador antiguo.
     * Se mantiene la hora de "actualizado" para no alargar el tiempo que se queda en Directo.
     * Devuelve true si lo ha cambiado.
     */
    boolean fixLive(JSONObject match) throws Exception {
        long start = match.optLong("start");
        if (start == 0) return false;
        JSONObject doc;
        try {
            doc = get("https://firestore.googleapis.com/v1/projects/" + BuildConfig.FIREBASE_PROJECT_ID
                    + "/databases/(default)/documents/directo/actual?key=" + BuildConfig.FIREBASE_API_KEY);
        } catch (java.io.FileNotFoundException e) { return false; }   // no hay partido en Directo
        JSONObject f = doc.optJSONObject("fields");
        if (f == null || f.optJSONObject("datos") == null) return false;
        JSONObject live = new JSONObject(f.getJSONObject("datos").optString("stringValue", "{}"));
        if (live.optLong("start") != start) return false;            // en Directo hay otro partido
        JSONArray goals = match.optJSONArray("goals");
        live.put("goals", goals == null ? new JSONArray() : goals);
        for (String k : new String[]{"b", "c"}) if (match.optJSONArray(k) != null) live.put(k, match.getJSONArray(k));
        Names.canonicalMatch(live);
        int[] score = Stats.score(live.optJSONArray("goals"));
        JSONObject nf = new JSONObject();
        nf.put("actualizado", f.has("actualizado") ? f.getJSONObject("actualizado")
                : new JSONObject().put("integerValue", String.valueOf(System.currentTimeMillis())));
        nf.put("blanco", new JSONObject().put("integerValue", String.valueOf(score[0])));
        nf.put("color", new JSONObject().put("integerValue", String.valueOf(score[1])));
        nf.put("datos", str(live.toString()));
        commit("directo/actual", nf);
        return true;
    }

    /** GET sin cuenta (lectura pública). Un 404 lanza FileNotFoundException. */
    private static JSONObject get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        int code = c.getResponseCode();
        if (code == 404) throw new java.io.FileNotFoundException(url);
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        if (in != null) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) buf.write(b, 0, n); }
        if (code >= 400) throw new IOException("HTTP " + code);
        return new JSONObject(buf.toString("UTF-8"));
    }

    /**
     * Partidos guardados en la web (lectura pública, no hace falta la cuenta): id -> datos del partido.
     * Sirve para que el móvil (y con él el reloj) tenga también los partidos que no le llegaron del reloj.
     */
    static java.util.Map<String, JSONObject> fetchAll() throws Exception {
        java.util.Map<String, JSONObject> out = new java.util.HashMap<>();
        String base = "https://firestore.googleapis.com/v1/projects/" + BuildConfig.FIREBASE_PROJECT_ID
                + "/databases/(default)/documents/partidos?pageSize=300&key=" + BuildConfig.FIREBASE_API_KEY;
        String page = "";
        do {
            HttpURLConnection c = (HttpURLConnection) new URL(base + page).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            int code = c.getResponseCode();
            InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            if (in != null) { byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) buf.write(b, 0, n); }
            if (code >= 400) throw new IOException("HTTP " + code);
            JSONObject r = new JSONObject(buf.toString("UTF-8"));
            JSONArray docs = r.optJSONArray("documents");
            if (docs != null)
                for (int i = 0; i < docs.length(); i++) {
                    JSONObject d = docs.getJSONObject(i);
                    String name = d.optString("name");
                    String id = name.substring(name.lastIndexOf('/') + 1);
                    JSONObject datos = d.optJSONObject("fields") == null ? null : d.getJSONObject("fields").optJSONObject("datos");
                    if (datos == null) continue;
                    try { out.put(id, new JSONObject(datos.optString("stringValue", "{}"))); } catch (Exception ignored) { }
                }
            String next = r.optString("nextPageToken", "");
            page = next.isEmpty() ? null : "&pageToken=" + java.net.URLEncoder.encode(next, "UTF-8");
        } while (page != null);
        return out;
    }

    /** Apunta que esta versión del partido ya está en la web (porque vino de ella). */
    void markUploaded(String id, long version) {
        if (p.getLong("up_" + id, -1) < version) p.edit().putLong("up_" + id, version).apply();
    }

    /** Partidos borrados en el móvil que aún no se han podido borrar de la web (sin internet). */
    java.util.Set<String> pendingDeletes() {
        java.util.Set<String> out = new java.util.HashSet<>();
        for (String k : p.getAll().keySet()) if (k.startsWith("pd_")) out.add(k.substring(3));
        return out;
    }

    /** Apunta que hay que borrarlo de la web (aunque ahora no haya cuenta o internet). */
    void markDelete(String id) { p.edit().putBoolean("pd_" + id, true).apply(); }

    /** Borra partidos/{id} de la web. Si falla, queda pendiente y se reintenta con los demás pendientes. */
    void delete(String id) throws Exception {
        p.edit().putBoolean("pd_" + id, true).apply();
        String db = "projects/" + BuildConfig.FIREBASE_PROJECT_ID + "/databases/(default)/documents";
        JSONObject write = new JSONObject().put("delete", db + "/partidos/" + id);
        String body = new JSONObject().put("writes", new JSONArray().put(write)).toString();
        http("POST", "https://firestore.googleapis.com/v1/" + db + ":commit", "application/json", body, idToken());
        deleteLiveIf(id);   // si falla, el borrado sigue pendiente y se reintenta entero
        p.edit().remove("pd_" + id).remove("up_" + id).apply();
    }

    /**
     * Si el partido que se queda en "Directo" de la web (directo/actual) es el partido {id} (su hora de inicio),
     * también se quita de ahí. Si en Directo hay otro partido, no se toca.
     */
    void deleteLiveIf(String id) throws Exception {
        JSONObject live = liveMatch();
        if (live == null || live.optLong("start") == 0 || !String.valueOf(live.optLong("start")).equals(id)) return;
        deleteLive();
    }

    /** Datos del partido de directo/actual, o null si no hay. */
    private static JSONObject liveMatch() throws Exception {
        JSONObject doc;
        try {
            doc = get("https://firestore.googleapis.com/v1/projects/" + BuildConfig.FIREBASE_PROJECT_ID
                    + "/databases/(default)/documents/directo/actual?key=" + BuildConfig.FIREBASE_API_KEY);
        } catch (java.io.FileNotFoundException e) { return null; }   // no hay partido en Directo
        JSONObject f = doc.optJSONObject("fields");
        if (f == null || f.optJSONObject("datos") == null) return null;
        return new JSONObject(f.getJSONObject("datos").optString("stringValue", "{}"));
    }

    /** Borra el partido en curso de la web (directo/actual). */
    void deleteLive() throws Exception {
        String db = "projects/" + BuildConfig.FIREBASE_PROJECT_ID + "/databases/(default)/documents";
        JSONObject write = new JSONObject().put("delete", db + "/directo/actual");
        String body = new JSONObject().put("writes", new JSONArray().put(write)).toString();
        http("POST", "https://firestore.googleapis.com/v1/" + db + ":commit", "application/json", body, idToken());
        p.edit().remove("live_t").apply();
    }

    private void commit(String doc, JSONObject fields) throws Exception { commit(doc, fields, false); }

    /** onlyThese=true: cambia solo esos campos y deja los demás como estén; false: sustituye el documento. */
    private void commit(String doc, JSONObject fields, boolean onlyThese) throws Exception {
        String db = "projects/" + BuildConfig.FIREBASE_PROJECT_ID + "/databases/(default)/documents";
        JSONObject write = new JSONObject().put("update",
                new JSONObject().put("name", db + "/" + doc).put("fields", fields));
        if (onlyThese) write.put("updateMask", new JSONObject().put("fieldPaths", fields.names()));
        String body = new JSONObject().put("writes", new JSONArray().put(write)).toString();
        http("POST", "https://firestore.googleapis.com/v1/" + db + ":commit", "application/json", body, idToken());
    }

    /** Traduce los errores de Firebase a algo que se entienda. */
    static String friendly(String msg) {
        if (msg == null) return "Error desconocido";
        if (msg.contains("INVALID_LOGIN_CREDENTIALS") || msg.contains("INVALID_PASSWORD") || msg.contains("EMAIL_NOT_FOUND"))
            return "Email o contraseña incorrectos";
        if (msg.contains("INVALID_EMAIL")) return "El email no es válido";
        if (msg.contains("MISSING_PASSWORD")) return "Falta la contraseña";
        if (msg.contains("TOO_MANY_ATTEMPTS")) return "Demasiados intentos: espera unos minutos";
        if (msg.contains("USER_DISABLED")) return "La cuenta está desactivada en Firebase";
        if (msg.contains("PERMISSION_DENIED") || msg.contains("permission"))
            return "Firebase no deja guardar con esta cuenta (revisa las reglas de la web)";
        if (msg.contains("TOKEN_EXPIRED") || msg.contains("INVALID_REFRESH_TOKEN"))
            return "La sesión ha caducado: desconecta y vuelve a conectar la cuenta";
        if (msg.contains("Unable to resolve host") || msg.contains("timeout") || msg.contains("failed to connect"))
            return "Sin internet";
        return msg;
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
