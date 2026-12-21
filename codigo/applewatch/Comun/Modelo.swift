import Foundation

/// Equipos: "B" = Blanco, "C" = Color (igual que en Wear OS, para que los partidos tengan el mismo formato).
enum Team: String, Codable, CaseIterable {
    case blanco = "B"
    case color = "C"

    var name: String { self == .blanco ? "Blanco" : "Color" }
    var rival: Team { self == .blanco ? .color : .blanco }
}

/// Un gol. En un autogol (og = true), t es el equipo al que SUMA y s el rival que lo metió en propia puerta.
struct Goal: Codable, Hashable {
    var t: String
    var s: String
    var a: String
    var m: Int
    var og: Bool?

    var team: Team { Team(rawValue: t) ?? .color }
    var isOwnGoal: Bool { og ?? false }
}

/// Un partido con el mismo JSON que la versión Wear OS: {start, end, b, c, goals}. Horas en milisegundos.
struct Match: Codable, Hashable, Identifiable {
    var start: Double
    var end: Double
    var b: [String]
    var c: [String]
    var goals: [Goal]

    var id: Double { start }
    var startDate: Date { Date(timeIntervalSince1970: start / 1000) }
    var endDate: Date { Date(timeIntervalSince1970: end / 1000) }
}

/// Cuentas del partido (las mismas que Stats.java).
enum Stats {
    /// (goles de Blanco, goles de Color)
    static func score(_ goals: [Goal]) -> (Int, Int) {
        var b = 0, c = 0
        for g in goals { if g.team == .blanco { b += 1 } else { c += 1 } }
        return (b, c)
    }

    /// "Marcos (asist. Lucas)", "Toni" o "Autogol de Iker".
    static func goalText(_ g: Goal) -> String {
        if g.isOwnGoal { return "Autogol de " + g.s }
        return g.s + (g.a.isEmpty ? "" : " (asist. " + g.a + ")")
    }

    static func spoken(_ sc: (Int, Int)) -> String { "Blanco \(sc.0), Color \(sc.1)" }
}

/// Convierte "juan, pedro y luis" (o una lista, una persona por línea) en [Juan, Pedro, Luis] (Names.java).
enum Names {
    private static let separator = try! NSRegularExpression(pattern: "\\s*(?:[,;\\n]|\\s+y\\s+)\\s*")
    private static let symbols = try! NSRegularExpression(pattern: "[\\p{So}\\p{Sk}\\x{FE0F}\\x{200D}]")
    private static let bullets = try! NSRegularExpression(pattern: "^[\\s\\d.)\\-*•·]+")
    private static let spaces = try! NSRegularExpression(pattern: "\\s+")

    private static func replace(_ re: NSRegularExpression, _ s: String, _ with: String) -> String {
        re.stringByReplacingMatches(in: s, range: NSRange(s.startIndex..., in: s), withTemplate: with)
    }

    static func split(_ s: String) -> [String] {
        var out: [String] = []
        let marked = replace(separator, s, "\u{1}")
        for part in marked.components(separatedBy: "\u{1}") {
            var n = replace(symbols, part, " ")
            n = replace(bullets, n, "")
            n = replace(spaces, n.trimmingCharacters(in: .whitespacesAndNewlines), " ")
            if n.isEmpty { continue }
            n = n.prefix(1).uppercased(with: Locale(identifier: "es")) + n.dropFirst()
            if !out.contains(n) { out.append(n) }
        }
        return out
    }
}

/// Interpreta frases como "gol de Juan, asistencia de Pedro", "Juan asiste Pedro" o "Juan sin asistencia"
/// contra los jugadores de los equipos (Voice.java).
enum Voice {
    struct Result: Equatable {
        var scorer: String
        var assist: String?
        var team: Team
    }

    private static let assistWords: Set<String> = ["asistencia", "asistencias", "asiste", "asistio", "asistido",
                                                   "asist", "pase", "pasa", "paso"]

    static func norm(_ s: String) -> String {
        let folded = s.lowercased().folding(options: .diacriticInsensitive, locale: Locale(identifier: "es"))
        var out = ""
        for ch in folded {
            if ("a"..."z").contains(ch) || ("0"..."9").contains(ch) || ch == "ñ" || ch == " " { out.append(ch) }
            else { out.append(" ") }
        }
        return out.split(separator: " ").joined(separator: " ")
    }

    private static func lev(_ a: [Character], _ b: [Character]) -> Int {
        if a.isEmpty { return b.count }
        if b.isEmpty { return a.count }
        var prev = Array(0...b.count), cur = Array(repeating: 0, count: b.count + 1)
        for i in 1...a.count {
            cur[0] = i
            for j in 1...b.count {
                cur[j] = min(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + (a[i - 1] == b[j - 1] ? 0 : 1))
            }
            swap(&prev, &cur)
        }
        return prev[b.count]
    }

    private static func sim(_ a: String, _ b: String) -> Double {
        let m = max(a.count, b.count)
        return m == 0 ? 0 : 1.0 - Double(lev(Array(a), Array(b))) / Double(m)
    }

    private struct Hit { var name: String; var team: Team; var pos: Int; var score: Double }

    /// Busca jugadores mencionados en las palabras [from, to).
    private static func find(_ w: [String], _ from: Int, _ to: Int, _ names: [(String, Team)]) -> [Hit] {
        var hits: [Hit] = []
        for (name, team) in names {
            let nt = norm(name).split(separator: " ").map(String.init)
            if nt.isEmpty { continue }
            var best: Hit? = nil
            for len in [nt.count, 1] {   // nombre completo, o solo el primer nombre
                let target = nt.prefix(len).joined(separator: " ")
                var i = from
                while i + len <= to {
                    let win = w[i..<(i + len)].joined(separator: " ")
                    let partial = len < nt.count ? 0.05 : 0
                    let s = sim(win, target) - partial
                    let need = target.count <= 3 ? 0.99 : target.count <= 5 ? 0.79 : 0.74
                    if s + partial >= need && (best == nil || s > best!.score) {
                        best = Hit(name: name, team: team, pos: i, score: s)
                    }
                    i += 1
                }
            }
            if let b = best { hits.append(b) }
        }
        hits.sort { $0.pos != $1.pos ? $0.pos < $1.pos : $0.score > $1.score }
        return hits
    }

    /// team puede ser nil (se deduce por el goleador). Devuelve nil si no encuentra goleador.
    static func parse(_ phrase: String, blanco: [String], color: [String], team: Team?) -> Result? {
        let n = norm(phrase)
        let w = n.split(separator: " ").map(String.init)
        var names: [(String, Team)] = []
        if team == nil || team == .blanco { names += blanco.map { ($0, .blanco) } }
        if team == nil || team == .color { names += color.map { ($0, .color) } }

        let noAssist = n.range(of: "\\b(sin|no hay|ninguna?)\\s", options: .regularExpression) != nil
        let split = w.firstIndex { assistWords.contains($0) }

        if let split = split {
            let before = find(w, 0, split, names)
            let after = find(w, split + 1, w.count, names)
            guard let s = before.first else { return nil }
            var r = Result(scorer: s.name, assist: nil, team: s.team)
            if !noAssist, let h = after.first(where: { $0.team == s.team && $0.name != s.name }) { r.assist = h.name }
            return r
        } else {
            let all = find(w, 0, w.count, names)
            guard let s = all.first else { return nil }
            var r = Result(scorer: s.name, assist: nil, team: s.team)
            if !noAssist, let h = all.first(where: { $0.pos > s.pos && $0.team == s.team && $0.name != s.name }) {
                r.assist = h.name
            }
            return r
        }
    }
}
