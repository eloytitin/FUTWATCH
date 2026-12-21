package es.futsal.goles;

import java.util.ArrayList;
import java.util.List;

/** Convierte "juan, pedro y luis" (o una lista, una persona por línea) en [Juan, Pedro, Luis]. */
public final class Names {
    private Names() { }

    public static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String part : s.split("\\s*(?:[,;\\n]|\\s+y\\s+)\\s*")) {
            // quita numeración o viñetas de listas pegadas: "1. Juan", "2) Pedro", "- Luis", "• Ana"
            // y emojis o símbolos sueltos: "Juan ⚽", "⚪ Pedro"
            String n = part.replaceAll("[\\p{So}\\p{Sk}\\uFE0F\\u200D]", " ")
                    .replaceFirst("^[\\s\\d.)\\-*•·]+", "").trim().replaceAll("\\s+", " ");
            if (n.isEmpty()) continue;
            n = n.substring(0, 1).toUpperCase(java.util.Locale.forLanguageTag("es")) + n.substring(1);
            if (!out.contains(n)) out.add(n);
        }
        return out;
    }
}
