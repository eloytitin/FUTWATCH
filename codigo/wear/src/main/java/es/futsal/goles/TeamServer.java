package es.futsal.goles;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mini servidor web (sin Android) que sirve un formulario para pegar los equipos
 * desde el navegador del móvil. Solo vive mientras la pantalla "Cargar desde el móvil" está abierta.
 */
final class TeamServer {
    static final int PORT = 8080;

    interface Listener {
        List<String> team(String t);
        List<String> roster();
        /** Se llama en el hilo del servidor. */
        void onTeams(List<String> blanco, List<String> color);
    }

    private final Listener listener;
    private ServerSocket server;
    private volatile boolean running;

    TeamServer(Listener l) { listener = l; }

    void start() throws IOException {
        server = new ServerSocket(PORT);
        server.setReuseAddress(true);
        running = true;
        Thread t = new Thread(() -> {
            while (running) {
                try (Socket s = server.accept()) {
                    s.setSoTimeout(10000);
                    handle(s);
                } catch (IOException ignored) { }
            }
        }, "TeamServer");
        t.setDaemon(true);
        t.start();
    }

    void stop() {
        running = false;
        try { if (server != null) server.close(); } catch (IOException ignored) { }
    }

    // ---------- HTTP mínimo ----------
    private void handle(Socket s) throws IOException {
        InputStream in = s.getInputStream();
        String head = readHead(in);
        if (head == null) return;
        String[] first = head.split("\r\n", 2)[0].split(" ");
        if (first.length < 2) return;
        String method = first[0], path = first[1];
        int len = 0;
        for (String line : head.split("\r\n")) {
            int c = line.indexOf(':');
            if (c > 0 && line.substring(0, c).trim().equalsIgnoreCase("content-length"))
                len = Integer.parseInt(line.substring(c + 1).trim());
        }
        OutputStream out = s.getOutputStream();
        if ("POST".equals(method) && path.startsWith("/equipos")) {
            if (len > 100_000) { send(out, "413 Payload Too Large", "text/plain", "Demasiado texto"); return; }
            byte[] body = in.readNBytes(len);
            Map<String, String> form = parseForm(new String(body, StandardCharsets.UTF_8));
            List<String> b = Names.split(form.getOrDefault("blanco", ""));
            List<String> c = Names.split(form.getOrDefault("color", ""));
            c.removeAll(b);   // si alguien aparece en los dos, se queda en Blanco
            listener.onTeams(b, c);
            send(out, "200 OK", "text/html; charset=utf-8", donePage(b, c));
        } else if ("GET".equals(method) && (path.equals("/") || path.startsWith("/?"))) {
            send(out, "200 OK", "text/html; charset=utf-8", formPage());
        } else {
            send(out, "404 Not Found", "text/plain; charset=utf-8", "No encontrado");
        }
    }

    private static String readHead(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int state = 0, b;
        while ((b = in.read()) != -1) {
            buf.write(b);
            if (buf.size() > 16_384) return null;
            state = (b == '\r' && (state == 0 || state == 2)) ? state + 1
                    : (b == '\n' && (state == 1 || state == 3)) ? state + 1 : 0;
            if (state == 4) return buf.toString(StandardCharsets.ISO_8859_1.name());
        }
        return null;
    }

    static Map<String, String> parseForm(String body) {
        Map<String, String> m = new HashMap<>();
        for (String kv : body.split("&")) {
            int e = kv.indexOf('=');
            if (e <= 0) continue;
            try {
                m.put(URLDecoder.decode(kv.substring(0, e), "UTF-8"), URLDecoder.decode(kv.substring(e + 1), "UTF-8"));
            } catch (Exception ignored) { }
        }
        return m;
    }

    private static void send(OutputStream out, String status, String type, String body) throws IOException {
        byte[] data = body.getBytes(StandardCharsets.UTF_8);
        String h = "HTTP/1.1 " + status + "\r\nContent-Type: " + type + "\r\nContent-Length: " + data.length
                + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
        out.write(h.getBytes(StandardCharsets.ISO_8859_1));
        out.write(data);
        out.flush();
    }

    // ---------- páginas ----------
    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static final String STYLE = "<meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
            + "<title>Goles Futsal · Equipos</title><style>"
            + "body{font-family:system-ui,sans-serif;background:#111;color:#eee;margin:0;padding:16px;max-width:560px;margin:auto}"
            + "h1{font-size:22px;margin:4px 0 4px}p.s{color:#aaa;margin:0 0 16px;font-size:14px}"
            + "label{display:block;font-weight:700;margin:14px 0 6px;font-size:17px}"
            + "textarea{font-family:inherit;width:100%;box-sizing:border-box;min-height:150px;font-size:17px;padding:10px;border-radius:10px;border:2px solid #444;background:#1c1c1c;color:#fff}"
            + ".b textarea{border-color:#f5f5f5}.c textarea{border-color:#e65100}"
            + ".chips{display:flex;flex-wrap:wrap;gap:6px;margin-top:8px}"
            + ".chips button{font-size:14px;padding:6px 10px;border-radius:16px;border:0;background:#303030;color:#ddd}"
            + ".n{color:#aaa;font-size:13px;margin-top:4px}"
            + ".hint{width:100%;color:#888;font-size:12px}"
            + "button.go{width:100%;margin-top:20px;font-size:19px;font-weight:700;padding:16px;border:0;border-radius:28px;background:#2e7d32;color:#fff}"
            + "ul{padding-left:20px}</style>";

    private String formPage() {
        List<String> b = listener.team(Store.BLANCO), c = listener.team(Store.COLOR);
        StringBuilder known = new StringBuilder("[");
        for (String p : listener.roster())
            known.append(known.length() > 1 ? "," : "").append('"')
                    .append(p.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\u003c")).append('"');
        known.append(']');
        return "<!doctype html><html lang='es'><head>" + STYLE + "</head><body>"
                + "<h1>⚽ Equipos del partido</h1>"
                + "<p class='s'>Un nombre por línea, o separados por comas. Puedes pegar la lista tal cual "
                + "(los números y guiones del principio se quitan solos).</p>"
                + "<form method='post' action='/equipos' accept-charset='utf-8'>"
                + "<div class='b'><label>Blanco</label><textarea name='blanco' id='blanco' placeholder='Juan&#10;Pedro&#10;Luis'>"
                + esc(String.join("\n", b)) + "</textarea><div class='n' id='nb'></div><div class='chips' id='kb'></div></div>"
                + "<div class='c'><label>Color</label><textarea name='color' id='color' placeholder='Ana&#10;Marta&#10;Sergio'>"
                + esc(String.join("\n", c)) + "</textarea><div class='n' id='nc'></div><div class='chips' id='kc'></div></div>"
                + "<button class='go' type='submit'>Enviar al reloj</button></form>"
                + "<script>var known=" + known + ";"
                + "function names(t){return t.value.split(/[,;\\n]|\\s+y\\s+/).map(function(s){"
                + "return s.replace(/^[\\s\\d.)\\-*•·]+/,'').trim().toLowerCase()}).filter(Boolean)}"
                + "function draw(){['b','c'].forEach(function(k){var t=document.getElementById(k=='b'?'blanco':'color');"
                + "var n=names(t).length;document.getElementById('n'+k).textContent=n+(n==1?' jugador':' jugadores');"
                + "var used=names(document.getElementById('blanco')).concat(names(document.getElementById('color')));"
                + "var box=document.getElementById('k'+k);box.innerHTML='';var first=true;"
                + "known.forEach(function(p){if(used.indexOf(p.toLowerCase())>=0)return;"
                + "if(first){first=false;var l=document.createElement('span');l.className='hint';"
                + "l.textContent='Jugadores de otros días (toca para añadir):';box.appendChild(l)}"
                + "var bt=document.createElement('button');bt.type='button';bt.textContent='+ '+p;"
                + "bt.addEventListener('click',function(){t.value=t.value.replace(/\\s*$/,'')+(t.value.trim()?'\\n':'')+p;draw()});"
                + "box.appendChild(bt)})})}"
                + "document.getElementById('blanco').addEventListener('input',draw);"
                + "document.getElementById('color').addEventListener('input',draw);draw();</script>"
                + "</body></html>";
    }

    private static String donePage(List<String> b, List<String> c) {
        StringBuilder sb = new StringBuilder("<!doctype html><html lang='es'><head>" + STYLE + "</head><body>"
                + "<h1>✅ Equipos enviados al reloj</h1>");
        sb.append("<label>Blanco (").append(b.size()).append(")</label><ul>");
        for (String p : b) sb.append("<li>").append(esc(p)).append("</li>");
        sb.append("</ul><label>Color (").append(c.size()).append(")</label><ul>");
        for (String p : c) sb.append("<li>").append(esc(p)).append("</li>");
        sb.append("</ul><p class='s'>Ya puedes cerrar esta página. En el reloj pulsa EMPEZAR PARTIDO.</p></body></html>");
        return sb.toString();
    }
}
