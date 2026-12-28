// Pruebas de Modelo.swift (nombres, alias de la 1.9.5 y dictado). En GitHub Actions:
//   swiftc Comun/Modelo.swift Pruebas/main.swift -o /tmp/pruebas-modelo && /tmp/pruebas-modelo
import Foundation

var fallos = 0
func comprobar<T: Equatable>(_ obtenido: T, _ esperado: T, _ que: String) {
    if obtenido == esperado { print("OK   \(que)") } else { print("FALLO \(que): \(obtenido) en vez de \(esperado)"); fallos += 1 }
}

comprobar(Names.split("juan, pedro y luis"), ["Juan", "Pedro", "Luis"], "separar nombres")
comprobar(Names.split("1. Juan ⚽\n- Pedro"), ["Juan", "Pedro"], "quitar numeración y emojis")
comprobar(Names.split("fugi, Dani, robert, tia, ivan"), ["Danny", "Rober", "Tià", "Iván"], "alias 1.9.5")
comprobar(Names.split("Dani G., Roberto"), ["Dani G.", "Roberto"], "alias solo con el nombre completo")
comprobar(Names.canonical(Match(start: 1, end: 2, b: ["Fugy", "Danny"], c: ["Robert"],
                                goals: [Goal(t: "B", s: "Dany", a: "Fugi", m: 3, og: nil)])),
          Match(start: 1, end: 2, b: ["Danny"], c: ["Rober"], goals: [Goal(t: "B", s: "Danny", a: "Danny", m: 3, og: nil)]),
          "partido guardado con alias")

comprobar(Stats.goalText(Goal(t: "B", s: "Hugo", a: "", m: 3, og: nil, p: true)), "Hugo (P)", "gol de penalti")
comprobar(try? JSONDecoder().decode(Goal.self, from: Data(#"{"t":"B","s":"Hugo","a":"","m":3}"#.utf8)),
          Goal(t: "B", s: "Hugo", a: "", m: 3, og: nil), "gol guardado antes de los penaltis")

let blanco = ["Danny", "Pablo", "Hugo"], color = ["Marcos", "Rober"]
comprobar(Voice.parse("gol de Fugi asistencia de Pablo", blanco: blanco, color: color, team: nil),
          Voice.Result(scorer: "Danny", assist: "Pablo", team: .blanco), "dictado con alias")
comprobar(Voice.parse("Marcos sin asistencia", blanco: blanco, color: color, team: nil),
          Voice.Result(scorer: "Marcos", assist: nil, team: .color), "dictado sin asistencia")
comprobar(Voice.parse("Hugo pase de Pablo", blanco: blanco, color: color, team: nil),
          Voice.Result(scorer: "Hugo", assist: "Pablo", team: .blanco), "dictado con pase")
comprobar(Voice.parse("gol de nadie", blanco: blanco, color: color, team: nil) == nil, true, "dictado sin jugador")

print(fallos == 0 ? "Todas las pruebas pasan" : "\(fallos) pruebas fallan")
exit(fallos == 0 ? 0 : 1)
