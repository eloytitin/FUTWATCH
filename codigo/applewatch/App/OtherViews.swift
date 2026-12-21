import SwiftUI

/// Configurar partido (TeamsActivity.java): añadir jugadores, cambiarlos de equipo (toca: Blanco → Color →
/// ninguno), borrarlos (mantén pulsado y toca otra vez), vibración del portero e Iniciar partido.
struct TeamsView: View {
    @Binding var path: [Route]
    @EnvironmentObject var store: Store
    @EnvironmentObject var keeper: Keeper
    @State private var deleteArmed: String?

    var body: some View {
        ScrollView {
            VStack(spacing: 6) {
                Text("Blanco \(store.team(.blanco).count) · Color \(store.team(.color).count)")
                    .font(.system(size: 14)).foregroundColor(Ui.dim)

                SectionTitle("Cargar equipos")
                BigButton("+ Jugadores Blanco", bg: Ui.whiteBg, fg: Ui.darkFg) { path.append(.add(.blanco)) }
                BigButton("+ Jugadores Color", bg: Ui.colorBg, fg: Ui.darkFg) { path.append(.add(.color)) }

                if !store.roster.isEmpty {
                    SectionTitle("Jugadores")
                    Text("Toca: cambiar de equipo (Blanco → Color → ninguno).\nMantén pulsado y toca otra vez: borrar.")
                        .font(.system(size: 12)).foregroundColor(Ui.dim)
                }
                ForEach(store.roster, id: \.self) { p in player(p) }

                if store.hasTeams {
                    ConfirmButton(title: "Quitar a todos del equipo", armedTitle: "¿Vaciar equipos? Toca otra vez") {
                        store.clearTeams()
                    }
                }

                SectionTitle("Ajustes")
                BigButton("Vibración del portero\n\(Store.levels[store.keeperLevel].uppercased()) (toca para cambiar)",
                          height: 56) {
                    let l = (store.keeperLevel + 1) % Store.levels.count
                    store.keeperLevel = l
                    keeper.preview(level: l)
                }

                if store.teamsReady {
                    BigButton("▶ INICIAR PARTIDO", bg: Ui.greenBg, height: 60) {
                        store.startMatch()
                        keeper.start()   // la cuenta atrás del portero empieza con el partido
                        path = []
                    }
                } else {
                    Text("Iniciar partido aparece con jugadores en los dos equipos")
                        .font(.system(size: 12)).foregroundColor(Ui.dim)
                }
            }
        }
        .navigationTitle("Configurar")
    }

    private func player(_ p: String) -> some View {
        let t = store.teamOf(p)
        let armed = deleteArmed == p
        let label = armed ? "¿Borrar a \(p)? Toca" : (t == nil ? "— " : t == .blanco ? "⚪ " : "🟠 ") + p
        let bg = armed ? Ui.redBg : t.map(Ui.bg) ?? Ui.greyBg
        let fg = armed || t == nil ? Color.white : Ui.darkFg
        return Text(label)
            .font(.system(size: 16, weight: .bold))
            .foregroundColor(fg)
            .frame(maxWidth: .infinity, minHeight: 48)
            .background(RoundedRectangle(cornerRadius: 14).fill(bg))
            .contentShape(Rectangle())
            .onTapGesture {
                if armed { deleteArmed = nil; store.removePlayer(p); return }
                store.setTeam(p, t == nil ? .blanco : t == .blanco ? .color : nil)
            }
            .onLongPressGesture {
                deleteArmed = p
                DispatchQueue.main.asyncAfter(deadline: .now() + 3) { if deleteArmed == p { deleteArmed = nil } }
            }
            .accessibilityLabel("\(p), \(t.map { "equipo " + $0.name } ?? "sin equipo"). Toca para cambiar de equipo")
            .accessibilityAddTraits(.isButton)
    }
}

/// Escribir o dictar nombres, separados por comas (AddActivity.java).
struct AddView: View {
    let team: Team
    @EnvironmentObject var store: Store
    @Environment(\.dismiss) private var dismiss
    @State private var text = ""

    var body: some View {
        ScrollView {
            VStack(spacing: 6) {
                Text("Varios nombres: sepáralos con comas").font(.system(size: 12)).foregroundColor(Ui.dim)
                TextField("Nombres", text: $text).onSubmit(save)
                BigButton("Guardar", bg: Ui.greenBg) { save() }
            }
        }
        .navigationTitle("Añadir a " + team.name)
    }

    private func save() {
        for n in Names.split(text) { store.addPlayer(n, team) }
        dismiss()
    }
}

/// Un partido entero: día, marcador, goles y equipos (SummaryActivity.java).
struct SummaryView: View {
    let match: Match

    var body: some View {
        ScrollView {
            VStack(spacing: 6) {
                if match.start > 0 {
                    Text(Fmt.date(match.startDate, "EEE d MMM · HH:mm")).font(.system(size: 14)).foregroundColor(Ui.dim)
                    if match.end > match.start {
                        Text("Duración: \(Int((match.end - match.start) / 60000)) min")
                            .font(.system(size: 13)).foregroundColor(Ui.dim)
                    }
                }
                Scoreboard(score: Stats.score(match.goals))
                SectionTitle("Goles")
                if match.goals.isEmpty { Text("Sin goles").font(.system(size: 14)).foregroundColor(Ui.dim) }
                ForEach(Array(timeline(match.goals).enumerated()), id: \.offset) { _, line in
                    Text(line.text).font(.system(size: 14)).foregroundColor(Ui.text(line.team))
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                SectionTitle("Equipos")
                Text(match.b.isEmpty ? "—" : match.b.joined(separator: ", ")).font(.system(size: 14))
                    .foregroundColor(Ui.text(.blanco)).frame(maxWidth: .infinity, alignment: .leading)
                Text(match.c.isEmpty ? "—" : match.c.joined(separator: ", ")).font(.system(size: 14))
                    .foregroundColor(Ui.text(.color)).frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .navigationTitle("Partido")
    }
}

/// Calendario de partidos mes a mes, con los partidos finalizados en este reloj (CalendarActivity.java).
/// En Apple Watch no hay app del móvil Android ni web conectadas: solo salen los partidos de este reloj.
struct CalendarView: View {
    @EnvironmentObject var store: Store
    @State private var month: Date?

    var body: some View {
        let all = store.history
        let current = month ?? all.first?.startDate ?? Date()
        let cal = Calendar.current
        let shown = all.filter { cal.isDate($0.startDate, equalTo: current, toGranularity: .month) }
        ScrollView {
            VStack(spacing: 6) {
                if all.isEmpty {
                    Text("Todavía no hay partidos. Salen aquí al finalizar un partido.")
                        .font(.system(size: 14)).foregroundColor(Ui.dim)
                } else {
                    SectionTitle(Fmt.date(current, "MMMM yyyy"))
                    ForEach(shown) { m in
                        let sc = Stats.score(m.goals)
                        NavigationLink(value: Route.summary(m)) {
                            Text("\(Fmt.date(m.startDate, "EEE d · HH:mm"))\nBlanco \(sc.0) – \(sc.1) Color")
                                .font(.system(size: 14, weight: .semibold))
                                .frame(maxWidth: .infinity)
                        }
                    }
                    if shown.isEmpty { Text("Sin partidos este mes").font(.system(size: 14)).foregroundColor(Ui.dim) }
                    HStack {
                        BigButton("◀") { month = cal.date(byAdding: .month, value: -1, to: current) }
                            .accessibilityLabel("Mes anterior")
                        BigButton("▶") { month = cal.date(byAdding: .month, value: 1, to: current) }
                            .accessibilityLabel("Mes siguiente")
                    }
                }
            }
        }
        .navigationTitle("Calendario")
    }
}
