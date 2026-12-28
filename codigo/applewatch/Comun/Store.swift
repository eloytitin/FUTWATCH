import Combine
import Foundation
import WidgetKit

/// Guarda plantilla, equipos, goles, historial y el portero en el reloj (sobrevive a cerrar la app).
/// Lo leen también las complicaciones, por eso va en el grupo de apps "group.es.futsal.futwatch".
/// Si el grupo no está disponible (p. ej. la firma no lo incluye), la app sigue funcionando con sus propios
/// datos, pero las complicaciones no verán el partido.
final class Store: ObservableObject {
    static let appGroup = "group.es.futsal.futwatch"
    static let shared = Store()

    let defaults: UserDefaults
    /// Cambia con cada escritura para que SwiftUI vuelva a pintar.
    @Published private(set) var revision = 0

    init() {
        defaults = UserDefaults(suiteName: Store.appGroup) ?? .standard
    }

    private func changed() {
        revision += 1
        WidgetCenter.shared.reloadAllTimelines()
    }

    static func nowMs() -> Double { (Date().timeIntervalSince1970 * 1000).rounded() }

    // ---------- listas de nombres ----------
    private func list(_ key: String) -> [String] { defaults.stringArray(forKey: key) ?? [] }
    private func put(_ key: String, _ l: [String]) { defaults.set(l, forKey: key) }

    var roster: [String] { Names.canonical(list("roster")) }
    func team(_ t: Team) -> [String] { Names.canonical(list(t == .blanco ? "blanco" : "color")) }

    func teamOf(_ name: String) -> Team? {
        if team(.blanco).contains(name) { return .blanco }
        if team(.color).contains(name) { return .color }
        return nil
    }

    func setTeam(_ name: String, _ t: Team?) {
        var b = team(.blanco), c = team(.color)
        b.removeAll { $0 == name }
        c.removeAll { $0 == name }
        if t == .blanco { b.append(name) }
        if t == .color { c.append(name) }
        put("blanco", b)
        put("color", c)
        changed()
    }

    func addPlayer(_ name: String, _ t: Team?) {
        var r = roster
        if !r.contains(name) { r.append(name); put("roster", r) }
        if let t = t { setTeam(name, t) } else { changed() }
    }

    func removePlayer(_ name: String) {
        var b = team(.blanco), c = team(.color), r = roster
        b.removeAll { $0 == name }
        c.removeAll { $0 == name }
        r.removeAll { $0 == name }
        put("blanco", b); put("color", c); put("roster", r)
        changed()
    }

    func clearTeams() { put("blanco", []); put("color", []); changed() }

    var teamsReady: Bool { !team(.blanco).isEmpty && !team(.color).isEmpty }
    var hasTeams: Bool { !team(.blanco).isEmpty || !team(.color).isEmpty }

    // ---------- partido ----------
    var start: Double { defaults.double(forKey: "start") }
    var finished: Bool { defaults.bool(forKey: "finished") }
    /// Hay partido en juego (se pulsó "Iniciar partido") y no se ha finalizado.
    var inProgress: Bool { !finished && start != 0 }
    var startDate: Date? { start == 0 ? nil : Date(timeIntervalSince1970: start / 1000) }

    var goals: [Goal] {
        guard let d = defaults.data(forKey: "goals"), let g = try? JSONDecoder().decode([Goal].self, from: d) else { return [] }
        return Names.canonical(g)
    }
    private func putGoals(_ g: [Goal]) { defaults.set(try? JSONEncoder().encode(g), forKey: "goals") }

    var score: (Int, Int) { Stats.score(goals) }

    var minuteNow: Int {
        if start == 0 { return 0 }
        return Int((Store.nowMs() - start) / 60000) + 1
    }

    /// Botón "Iniciar partido": el minuto y la hora de inicio cuentan desde aquí.
    func startMatch() {
        putGoals([])
        defaults.set(Store.nowMs(), forKey: "start")
        defaults.set(false, forKey: "finished")
        defaults.set(0.0, forKey: "end")
        changed()
    }

    /// Apunta un gol para el equipo t. ownGoal: scorer es el rival que la metió en propia puerta.
    func addGoal(_ t: Team, scorer: String, assist: String?, ownGoal: Bool = false) {
        if start == 0 { defaults.set(Store.nowMs(), forKey: "start") }
        var g = goals
        g.append(Goal(t: t.rawValue, s: scorer, a: ownGoal ? "" : (assist ?? ""), m: minuteNow, og: ownGoal ? true : nil))
        putGoals(g)
        changed()
    }

    /// Pone (o quita, con nil) la asistencia del último gol si es de ese goleador.
    func setLastAssist(scorer: String, _ assist: String?) {
        var g = goals
        guard let last = g.indices.last, g[last].s == scorer else { return }
        g[last].a = assist ?? ""
        g[last].p = nil   // con asistencia o "Sin asistencia" deja de ser de penalti
        putGoals(g)
        changed()
    }

    /// Pone (o quita, con nil) la asistencia del gol número i (desde la cronología).
    func setAssist(at i: Int, _ assist: String?) {
        var g = goals
        guard g.indices.contains(i), !g[i].isOwnGoal else { return }
        g[i].a = assist ?? ""
        g[i].p = nil
        putGoals(g)
        changed()
    }

    /// Marca como penalti el último gol si es de ese goleador.
    func setLastPenalty(scorer: String) {
        let g = goals
        guard let last = g.indices.last, g[last].s == scorer else { return }
        setPenalty(at: last)
    }

    /// Marca como penalti el gol número i (desde la cronología): se queda sin asistencia.
    func setPenalty(at i: Int) {
        var g = goals
        guard g.indices.contains(i), !g[i].isOwnGoal else { return }
        g[i].a = ""
        g[i].p = true
        putGoals(g)
        changed()
    }

    func removeGoal(at i: Int) {
        var g = goals
        guard g.indices.contains(i) else { return }
        g.remove(at: i)
        putGoals(g)
        changed()
    }

    private func liveMatch() -> Match {
        Match(start: start, end: defaults.double(forKey: "end"), b: team(.blanco), c: team(.color), goals: goals)
    }

    /// Día, equipos y goles del partido actual (si está finalizado, tal y como se cerró).
    var currentMatch: Match {
        if finished, let d = defaults.data(forKey: "last"), let m = try? JSONDecoder().decode(Match.self, from: d) { return Names.canonical(m) }
        return liveMatch()
    }

    /// Marca el partido como terminado, lo guarda en el historial y vacía los equipos para el siguiente.
    @discardableResult
    func finish() -> Match {
        let now = Store.nowMs()
        defaults.set(now, forKey: "end")
        if start == 0 { defaults.set(now, forKey: "start") }
        let m = liveMatch()
        defaults.set(try? JSONEncoder().encode(m), forKey: "last")
        defaults.set(true, forKey: "finished")
        put("blanco", [])
        put("color", [])
        var h = history
        h.removeAll { $0.start == m.start }
        h.append(m)
        defaults.set(try? JSONEncoder().encode(h), forKey: "history")
        changed()
        return m
    }

    // ---------- historial (Calendario) ----------
    /// Partidos finalizados en este reloj, del más reciente al más antiguo.
    var history: [Match] {
        guard let d = defaults.data(forKey: "history"), let h = try? JSONDecoder().decode([Match].self, from: d) else { return [] }
        return h.map { Names.canonical($0) }.sorted { $0.start > $1.start }
    }

    // ---------- portero (lo escribe Keeper en la app; lo leen las complicaciones) ----------
    static let keeperDuration: TimeInterval = 5 * 60
    /// Hora a la que termina la cuenta atrás del portero; nil = parado.
    var keeperEnd: Date? {
        get {
            let t = defaults.double(forKey: "keeperEnd")
            return t == 0 ? nil : Date(timeIntervalSince1970: t)
        }
        set {
            defaults.set(newValue?.timeIntervalSince1970 ?? 0, forKey: "keeperEnd")
            changed()
        }
    }
    var keeperRinging: Bool {
        guard let e = keeperEnd else { return false }
        return Date() >= e
    }

    /// Fuerza de la vibración del portero: 0 Suave, 1 Media, 2 Fuerte.
    static let levels = ["Suave", "Media", "Fuerte"]
    var keeperLevel: Int {
        get {
            let l = defaults.object(forKey: "keeperLevel") as? Int ?? 2
            return (0..<Store.levels.count).contains(l) ? l : 2
        }
        set { defaults.set(newValue, forKey: "keeperLevel"); changed() }
    }
}
