import SwiftUI

/// Pantalla principal (MainActivity.java). Sin partido: Configurar partido y Calendario.
/// Partido en marcha: marcador, minuto, dictar, GOL Blanco / GOL Color, portero, finalizar y cronología.
struct MainView: View {
    @Binding var path: [Route]
    @EnvironmentObject var store: Store
    @EnvironmentObject var keeper: Keeper
    @ObservedObject private var confirm = GoalConfirm.shared

    var body: some View {
        ScrollView {
            VStack(spacing: 8) {
                if store.inProgress { match } else { idle }
            }
            .padding(.horizontal, 4)
        }
        .navigationTitle("FUTWATCH")
        .fullScreenCover(item: $confirm.shown) { c in ConfirmView(item: c) }
    }

    // ---------- sin partido en marcha ----------
    private var idle: some View {
        VStack(spacing: 8) {
            Text(store.teamsReady ? "Equipos listos: inicia el partido" : "Sin partido en marcha")
                .font(.system(size: 14)).foregroundColor(Ui.dim).multilineTextAlignment(.center)
            BigButton("Configurar partido", bg: Ui.greenBg, height: 56) { path.append(.teams) }
            BigButton("Calendario", height: 52) { path.append(.calendar) }
        }
    }

    // ---------- partido en marcha ----------
    private var match: some View {
        VStack(spacing: 8) {
            Scoreboard(score: store.score)
            if let s = store.startDate {
                HStack(spacing: 4) {
                    Text("Tiempo")
                    Text(s, style: .timer).monospacedDigit()
                }
                .font(.system(size: 13)).foregroundColor(Ui.dim)
            }
            BigButton("DICTAR GOL", bg: Ui.greenBg, height: 56) { path.append(.dictate(nil)) }
            HStack(spacing: 6) {
                BigButton("GOL", bg: Ui.whiteBg, fg: Ui.darkFg, height: 56) { goal(.blanco) }
                    .accessibilityLabel("Gol Blanco")
                BigButton("GOL", bg: Ui.colorBg, fg: Ui.darkFg, height: 56) { goal(.color) }
                    .accessibilityLabel("Gol Color")
            }

            SectionTitle("Portero")
            KeeperButtons()

            SectionTitle("Partido")
            ConfirmButton(title: "FINALIZAR PARTIDO", armedTitle: "¿Finalizar? Toca otra vez", bg: Ui.redBg) {
                keeper.stop()
                store.finish()
            }

            let goals = store.goals
            if !goals.isEmpty {
                SectionTitle("Cronología")
                Text("Toca un gol para corregirlo").font(.system(size: 12)).foregroundColor(Ui.dim)
                ForEach(Array(timeline(goals).enumerated()), id: \.offset) { i, line in
                    Button { path.append(.correct(i)) } label: {
                        Text(line.text)
                            .font(.system(size: 13))
                            .foregroundColor(Ui.text(line.team))
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        }
    }

    private func goal(_ t: Team) {
        if store.team(t).isEmpty { return }
        path.append(.pick(t))
    }
}

/// Línea de la cronología: "12' Marcos (asist. Lucas) · 2-1".
func timeline(_ goals: [Goal]) -> [(text: String, team: Team)] {
    var b = 0, c = 0
    return goals.map { g in
        if g.team == .blanco { b += 1 } else { c += 1 }
        return ("\(g.m)' \(Stats.goalText(g)) · \(b)-\(c)", g.team)
    }
}

/// Cuenta atrás del portero con Reiniciar y Parar. El doble toque del Ultra 2 (juntar índice y pulgar)
/// pulsa "Reiniciar portero".
struct KeeperButtons: View {
    @EnvironmentObject var keeper: Keeper
    @EnvironmentObject var store: Store

    var body: some View {
        TimelineView(.periodic(from: .now, by: 1)) { ctx in
            let _ = keeper.tick()
            VStack(spacing: 6) {
                Button { keeper.start() } label: {
                    Text(label(ctx.date))
                        .font(.system(size: 16, weight: .bold))
                        .multilineTextAlignment(.center)
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity, minHeight: 60)
                        .background(RoundedRectangle(cornerRadius: 14).fill(keeper.ringing ? Ui.redBg : Ui.greyBg))
                }
                .buttonStyle(.plain)
                .handGestureShortcut(.primaryAction)
                if keeper.end != nil {
                    BigButton("Parar portero") { keeper.stop() }
                }
            }
        }
    }

    private func label(_ now: Date) -> String {
        guard let end = keeper.end else { return "Iniciar portero 5'" }
        if now >= end { return "¡CAMBIO!\nToca para reiniciar 5'" }
        let s = Int(ceil(end.timeIntervalSince(now)))
        return String(format: "%d:%02d\nToca para reiniciar 5'", s / 60, s % 60)
    }
}
