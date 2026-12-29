package es.futsal.goles;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Saca los equipos de un texto pegado: un mensaje suelto o un trozo de chat de WhatsApp.
 * Busca cabeceras como "Blanco", "Blancos:", "⚪ Equipo blanco" o "Color: Ana, Marta".
 * El equipo de color también puede venir con el nombre del color: "Rojo🔴", "Azules:", "Equipo negro"...
 * (no se incluyen colores que también son nombres de persona, como Rosa, Celeste o Violeta).
 * Si el texto trae varios mensajes con fecha y autor, usa el último que tenga equipos.
 */
final class TeamText {
    String blanco = "", color = "";
    boolean foundHeader = false;

    /** Línea (o lo que va antes de ":") que es solo el nombre del equipo, con emojis o adornos alrededor. */
    private static final Pattern HEADER = Pattern.compile("^\\W*(?:equipo\\s+)?(blancos?|colou?r|colores|roj[oa]s?|azul(?:es)?|negr[oa]s?|verdes?|amarill[oa]s?|naranjas?|gris(?:es)?|morad[oa]s?|granates?)\\W*$");
    /** Comienzo de mensaje copiado de un chat: fecha, hora y, opcionalmente, "Autor: ". */
    private static final Pattern MSG_PREFIX = Pattern.compile(
            "^\\s*\\[?\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4},?\\s+\\d{1,2}:\\d{2}(?::\\d{2})?"
                    + "(?:\\s?[ap]\\.?\\s?m\\.?)?\\]?\\s*-?\\s*(?:[^:\\n]{1,40}:\\s)?",
            Pattern.CASE_INSENSITIVE);

    private static String norm(String s) {
        return Normalizer.normalize(s.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").trim();
    }

    private static String header(String line) {
        int colon = line.indexOf(':');
        Matcher m = HEADER.matcher(norm(colon >= 0 ? line.substring(0, colon) : line));
        if (!m.matches()) return null;
        return m.group(1).startsWith("blanco") ? "B" : "C";
    }

    /** Divide un chat pegado en mensajes (sin fecha ni autor). Un mensaje suelto da una lista de uno. */
    static List<String> messages(String text) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = null;
        for (String line : text.split("\\r?\\n")) {
            Matcher m = MSG_PREFIX.matcher(line);
            if (m.lookingAt()) {
                if (cur != null) out.add(cur.toString());
                cur = new StringBuilder(line.substring(m.end()));
            } else {
                if (cur == null) cur = new StringBuilder(line);
                else cur.append('\n').append(line);
            }
        }
        if (cur != null) out.add(cur.toString());
        return out;
    }

    /**
     * Por qué no conviene enviar los equipos sin mirarlos (alineación a medias o con texto del chat), o null si
     * parecen completos.
     */
    String problem() {
        List<String> b = Names.split(blanco), c = Names.split(color);
        List<String> all = new ArrayList<>(b);
        all.addAll(c);
        for (String n : all)
            if (n.contains(":") || n.length() > 25) return "\"" + n + "\" no parece un jugador.";
        if (b.size() < 3 || c.size() < 3 || Math.abs(b.size() - c.size()) > 1)
            return "La alineación parece incompleta: Blanco " + b.size() + " · Color " + c.size() + ".";
        return null;
    }

    static TeamText parse(String text) {
        List<String> msgs = messages(text);
        String best = null, partial = null;
        for (String m : msgs) {
            boolean hb = false, hc = false;
            for (String line : m.split("\n")) {
                String h = header(line);
                if ("B".equals(h)) hb = true;
                if ("C".equals(h)) hc = true;
            }
            if (hb && hc) best = m;
            else if (hb || hc) partial = m;
        }
        String chosen = best != null ? best : partial != null ? partial : text;

        TeamText t = new TeamText();
        StringBuilder b = new StringBuilder(), c = new StringBuilder();
        boolean any = best != null || partial != null;
        StringBuilder cur = any ? null : b;   // con cabeceras, lo que va antes de la primera se ignora
        for (String line : chosen.split("\\r?\\n")) {
            String h = header(line);
            if (h != null) {
                t.foundHeader = true;
                cur = "B".equals(h) ? b : c;
                int colon = line.indexOf(':');
                String rest = colon >= 0 ? line.substring(colon + 1).trim() : "";
                if (!rest.isEmpty()) cur.append(rest).append('\n');
                continue;
            }
            if (cur != null && !line.trim().isEmpty()) cur.append(line.trim()).append('\n');
        }
        t.blanco = b.toString().trim();
        t.color = c.toString().trim();
        return t;
    }
}
