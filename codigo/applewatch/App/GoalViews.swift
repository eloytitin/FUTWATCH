import SwiftUI

/// Gol recién guardado, para la confirmación a pantalla completa (ConfirmActivity.java).
struct Confirmation: Identifiable {
    let id = UUID()
    let team: Team
    let scorer: String
    let assist: String?
    let ownGoal: Bool
    var penalty = false
}

final class GoalConfirm: ObservableObject {
    static let shared = GoalConfirm()
    @Published var shown: Confirmation?
    func show(_ c: Confirmation) { shown = c }
}

/// Confirmación con el color del equipo. Se cierra sola a los 1,8 s o al tocarla.
struct ConfirmView: View {
    let item: Confirmation
    @EnvironmentObject var store: Store
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let sc = store.score
        VStack(spacing: 2) {
            Text("⚽ GOL " + item.team.name.uppercased()).font(.system(size: 16, weight: .bold))
            if item.ownGoal {
                Text("Autogol").font(.system(size: 24, weight: .bold))
                Text("de " + item.scorer).font(.system(size: 15))
            } else {
                Text(item.scorer).font(.system(size: 24, weight: .bold)).lineLimit(1)
                Text(item.penalty ? "de penalti (P)" : item.assist.map { "asist. " + $0 } ?? "sin asistencia").font(.system(size: 15)).lineLimit(1)
            }
            Text("\(sc.0) - \(sc.1)").font(.system(size: 34, weight: .heavy, design: .rounded))
        }
        .foregroundColor(Ui.darkFg)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Ui.bg(item.team))
        .ignoresSafeArea()
        .onTapGesture { dismiss() }
        .onAppear { DispatchQueue.main.asyncAfter(deadline: .now() + 1.8) { dismiss() } }
        .accessibilityElement(children: .combine)
    }
}

/// "GOL de:" elegir goleador (el gol se guarda ya, sin asistencia) y después "Asistencia de:" (PickActivity.java).
struct PickView: View {
    let team: Team
    @Binding var path: [Route]
    @EnvironmentObject var store: Store

    var body: some View {
        ScrollView {
            VStack(spacing: 6) {
                Text("GOL de:").font(.system(size: 16, weight: .bold)).foregroundColor(Ui.text(team))
                PlayerGrid(players: store.team(team), team: team) { p in
                    store.addGoal(team, scorer: p, assist: nil)
                    Ui.goalVibe()
                    replaceLast(with: .assist(team, scorer: p, index: nil))
                }
                if !store.team(team.rival).isEmpty {
                    BigButton("Autogol", bg: Ui.redBg) { replaceLast(with: .ownGoal(team)) }
                }
                BigButton("Dictar") { replaceLast(with: .dictate(team)) }
            }
        }
        .navigationTitle("Gol " + team.name)
    }

    private func replaceLast(with r: Route) {
        if !path.isEmpty { path.removeLast() }
        path.append(r)
    }
}

/// "Asistencia de:"; con index (desde la cronología) cambia la asistencia de ese gol (o lo marca como penalti).
struct AssistView: View {
    let team: Team
    let scorer: String
    let index: Int?
    @Binding var path: [Route]
    @EnvironmentObject var store: Store

    var body: some View {
        ScrollView {
            VStack(spacing: 6) {
                Text("Asistencia de:").font(.system(size: 16, weight: .bold))
                PlayerGrid(players: store.team(team).filter { $0 != scorer }, team: team) { done($0) }
                BigButton("Sin asistencia", height: 52) { done(nil) }
                BigButton("Penalti (P)", height: 52) { penalty() }
            }
        }
        .navigationTitle(scorer)
    }

    private func done(_ assist: String?) {
        if let i = index {
            store.setAssist(at: i, assist)
        } else {
            store.setLastAssist(scorer: scorer, assist)
            GoalConfirm.shared.show(Confirmation(team: team, scorer: scorer, assist: assist, ownGoal: false))
        }
        path = []
    }

    private func penalty() {
        if let i = index {
            store.setPenalty(at: i)
        } else {
            store.setLastPenalty(scorer: scorer)
            GoalConfirm.shared.show(Confirmation(team: team, scorer: scorer, assist: nil, ownGoal: false, penalty: true))
        }
        path = []
    }
}

/// Autogol a favor de "team": lo metió un jugador del equipo rival.
struct OwnGoalView: View {
    let team: Team
    @Binding var path: [Route]
    @EnvironmentObject var store: Store

    var body: some View {
        ScrollView {
            VStack(spacing: 6) {
                Text("Autogol de:").font(.system(size: 16, weight: .bold)).foregroundColor(Ui.errText)
                PlayerGrid(players: store.team(team.rival), team: team.rival) { p in
                    store.addGoal(team, scorer: p, assist: nil, ownGoal: true)
                    Ui.goalVibe()
                    GoalConfirm.shared.show(Confirmation(team: team, scorer: p, assist: nil, ownGoal: true))
                    path = []
                }
            }
        }
        .navigationTitle("Gol " + team.name)
    }
}

/// Dictar el gol: "Juan, asistencia de Pedro" (VoiceActivity.java). En watchOS el dictado es el del teclado del
/// sistema: al tocar el campo sale la entrada de texto con el micrófono.
struct DictateView: View {
    let team: Team?
    @Binding var path: [Route]
    @EnvironmentObject var store: Store
    @State private var heard = ""
    @State private var result: Voice.Result?
    @State private var failed = false

    var body: some View {
        ScrollView {
            VStack(spacing: 6) {
                if let r = result { confirm(r) } else { ask }
            }
        }
        .navigationTitle("Dictar gol")
    }

    private var ask: some View {
        VStack(spacing: 6) {
            Text("Di: \"Juan, asistencia de Pedro\" o \"Juan sin asistencia\"")
                .font(.system(size: 12)).foregroundColor(Ui.dim).multilineTextAlignment(.center)
            TextField("🎤 Toca y dicta", text: $heard)
                .onSubmit(parse)
            if failed {
                Text("No te he entendido").font(.system(size: 15, weight: .bold))
                if let t = team {
                    BigButton("Elegir a mano") { manual(t) }
                } else {
                    BigButton("Gol Blanco a mano", bg: Ui.whiteBg, fg: Ui.darkFg) { manual(.blanco) }
                    BigButton("Gol Color a mano", bg: Ui.colorBg, fg: Ui.darkFg) { manual(.color) }
                }
            }
            BigButton("Cancelar", bg: Ui.redBg) { path = [] }
        }
    }

    private func confirm(_ r: Voice.Result) -> some View {
        VStack(spacing: 4) {
            Text("\"\(heard)\"").font(.system(size: 11)).foregroundColor(Ui.dim)
            Text("Gol " + r.team.name).font(.system(size: 14, weight: .bold)).foregroundColor(Ui.text(r.team))
            Text(r.scorer).font(.system(size: 20, weight: .bold))
            Text(r.assist.map { "asist. " + $0 } ?? "sin asistencia").font(.system(size: 15))
            BigButton("✓ Guardar", bg: Ui.greenBg, height: 56) {
                store.addGoal(r.team, scorer: r.scorer, assist: r.assist)
                Ui.goalVibe()
                GoalConfirm.shared.show(Confirmation(team: r.team, scorer: r.scorer, assist: r.assist, ownGoal: false))
                path = []
            }
            BigButton("🎤 Repetir") { result = nil; heard = ""; failed = false }
            BigButton("Elegir a mano") { manual(r.team) }
            BigButton("Cancelar") { path = [] }
        }
    }

    private func parse() {
        let text = heard.trimmingCharacters(in: .whitespacesAndNewlines)
        if text.isEmpty { return }
        if let r = Voice.parse(text, blanco: store.team(.blanco), color: store.team(.color), team: team) {
            result = r
            failed = false
        } else {
            failed = true
        }
    }

    private func manual(_ t: Team) { path = [.pick(t)] }
}

/// Corregir un gol de la cronología: cambiar la asistencia, marcarlo como penalti o borrarlo (CorrectActivity.java).
struct CorrectView: View {
    let index: Int
    @Binding var path: [Route]
    @EnvironmentObject var store: Store

    var body: some View {
        let goals = store.goals
        ScrollView {
            if goals.indices.contains(index) {
                let g = goals[index]
                VStack(spacing: 6) {
                    Text("\(g.m)' · Gol \(g.team.name)").font(.system(size: 14, weight: .bold)).foregroundColor(Ui.text(g.team))
                    Text(Stats.goalText(g)).font(.system(size: 16, weight: .bold)).multilineTextAlignment(.center)
                    if !g.isOwnGoal {
                        BigButton("Asistencia o penalti", height: 52) {
                            path.removeLast()
                            path.append(.assist(g.team, scorer: g.s, index: index))
                        }
                    }
                    ConfirmButton(title: "Borrar gol", armedTitle: "¿Borrar? Toca otra vez") {
                        store.removeGoal(at: index)
                        path = []
                    }
                }
            }
        }
    }
}
