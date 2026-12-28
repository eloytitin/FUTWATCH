import Foundation

/// Datos de ejemplo para las capturas del simulador (argumento de arranque "-demo"). Nombres inventados.
enum Demo {
    static func seedIfAsked() {
        let args = ProcessInfo.processInfo.arguments
        guard args.contains("-demo") else { return }
        let s = Store.shared
        for (n, t) in [("Pablo", Team.blanco), ("Hugo", .blanco), ("Mario", .blanco), ("Lucas", .blanco), ("Diego", .blanco),
                       ("Adrián", .color), ("Javi", .color), ("Marcos", .color), ("Nico", .color), ("Óscar", .color)] {
            s.addPlayer(n, t)
        }
        guard !args.contains("-sinpartido") else { return }
        s.startMatch()
        s.defaults.set(Store.nowMs() - 23 * 60_000, forKey: "start")
        s.addGoal(.blanco, scorer: "Hugo", assist: "Pablo")
        s.addGoal(.color, scorer: "Marcos", assist: nil)
        s.addGoal(.blanco, scorer: "Lucas", assist: "Diego")
        s.keeperEnd = Date().addingTimeInterval(3 * 60 + 12)
    }

    /// "-pantalla equipos|gol|dictar|calendario": abre esa pantalla al arrancar.
    static var initialPath: [Route] {
        let args = ProcessInfo.processInfo.arguments
        guard let i = args.firstIndex(of: "-pantalla"), i + 1 < args.count else { return [] }
        switch args[i + 1] {
        case "equipos": return [.teams]
        case "gol": return [.pick(.blanco)]
        case "asistencia": return [.assist(.blanco, scorer: "Hugo", index: nil)]
        case "dictar": return [.dictate(nil)]
        case "calendario": return [.calendar]
        default: return []
        }
    }
}
