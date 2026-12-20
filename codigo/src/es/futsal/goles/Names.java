package es.futsal.goles;

import java.util.ArrayList;
import java.util.List;

/** Convierte "juan, pedro y luis" en [Juan, Pedro, Luis]. */
final class Names {
    static List<String> split(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String part : s.split("\\s*(?:[,;\\n]|\\s+y\\s+)\\s*")) {
            String n = part.trim().replaceAll("\\s+", " ");
            if (n.isEmpty()) continue;
            n = n.substring(0, 1).toUpperCase() + n.substring(1);
            if (!out.contains(n)) out.add(n);
        }
        return out;
    }
}
