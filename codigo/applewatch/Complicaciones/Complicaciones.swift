import SwiftUI
import WidgetKit

// Complicaciones de FUTWATCH para las esferas de Apple (Modular Ultra, Infograph, Wayfinder…) y el Smart Stack.
// watchOS no permite esferas de terceros: esto es lo más parecido a la "Esfera del partido" de Wear OS.
// Al tocar una complicación se abre la app en la pantalla que toca (enlaces futwatch://...).

struct MatchEntry: TimelineEntry {
    let date: Date
    let inProgress: Bool
    let score: (Int, Int)
    let start: Date?
    let keeperEnd: Date?
}

struct MatchProvider: TimelineProvider {
    private func entry(at date: Date) -> MatchEntry {
        let s = Store()   // lee el grupo de apps compartido con la app
        return MatchEntry(date: date, inProgress: s.inProgress, score: s.score, start: s.startDate, keeperEnd: s.keeperEnd)
    }

    func placeholder(in context: Context) -> MatchEntry {
        MatchEntry(date: Date(), inProgress: true, score: (2, 1), start: Date().addingTimeInterval(-12 * 60),
                   keeperEnd: Date().addingTimeInterval(180))
    }

    func getSnapshot(in context: Context, completion: @escaping (MatchEntry) -> Void) {
        completion(context.isPreview ? placeholder(in: context) : entry(at: Date()))
    }

    /// Una entrada ahora y otra a la hora del cambio de portero (para pasar a "¡CAMBIO!"). La app pide recargar
    /// en cada cambio (gol, portero, inicio o fin del partido).
    func getTimeline(in context: Context, completion: @escaping (Timeline<MatchEntry>) -> Void) {
        let now = Date()
        var entries = [entry(at: now)]
        if let end = entries[0].keeperEnd, end > now { entries.append(entry(at: end)) }
        completion(Timeline(entries: entries, policy: .never))
    }
}

private let orange = Color(red: 0xF5 / 255, green: 0x7C / 255, blue: 0x00 / 255)

// ---------- Marcador ----------
struct ScoreView: View {
    @Environment(\.widgetFamily) var family
    let e: MatchEntry

    var body: some View {
        switch family {
        case .accessoryRectangular:
            VStack(alignment: .leading, spacing: 0) {
                Text("FUTWATCH").font(.system(size: 12, weight: .bold)).foregroundColor(.green)
                if e.inProgress {
                    Text("Blanco \(e.score.0)-\(e.score.1) Color").font(.system(size: 17, weight: .bold))
                    if let s = e.start { Text(s, style: .timer).font(.system(size: 13)).monospacedDigit() }
                } else {
                    Text("Sin partido").font(.system(size: 15, weight: .semibold))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        case .accessoryInline:
            Text(e.inProgress ? "⚽ \(e.score.0)-\(e.score.1)" : "⚽ Sin partido")
        case .accessoryCorner:
            Text(e.inProgress ? "\(e.score.0)-\(e.score.1)" : "⚽").font(.system(size: 18, weight: .bold))
                .widgetLabel { Text("Marcador") }
        default:
            ZStack {
                AccessoryWidgetBackground()
                Text(e.inProgress ? "\(e.score.0)-\(e.score.1)" : "⚽").font(.system(size: 18, weight: .heavy))
            }
        }
    }
}

struct ScoreWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "marcador", provider: MatchProvider()) { e in
            ScoreView(e: e).widgetURL(URL(string: "futwatch://partido")).containerBackground(.clear, for: .widget)
        }
        .configurationDisplayName("Marcador")
        .description("Blanco - Color y tiempo de partido.")
        .supportedFamilies([.accessoryCircular, .accessoryRectangular, .accessoryInline, .accessoryCorner])
    }
}

// ---------- Tiempo de partido ----------
struct TimeView: View {
    let e: MatchEntry
    var body: some View {
        ZStack {
            AccessoryWidgetBackground()
            if e.inProgress, let s = e.start {
                Text(s, style: .timer).font(.system(size: 13, weight: .bold)).monospacedDigit()
                    .multilineTextAlignment(.center)
            } else {
                Text("▶").font(.system(size: 18, weight: .bold))
            }
        }
    }
}

struct TimeWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "tiempo", provider: MatchProvider()) { e in
            TimeView(e: e).widgetURL(URL(string: "futwatch://partido")).containerBackground(.clear, for: .widget)
        }
        .configurationDisplayName("Tiempo de partido")
        .description("Tiempo desde que empezó el partido.")
        .supportedFamilies([.accessoryCircular])
    }
}

// ---------- Portero ----------
struct KeeperView: View {
    @Environment(\.widgetFamily) var family
    let e: MatchEntry

    var body: some View {
        let ringing = e.keeperEnd.map { e.date >= $0 } ?? false
        Group {
            if let end = e.keeperEnd, !ringing {
                let start = end.addingTimeInterval(-5 * 60)
                if family == .accessoryRectangular {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("🧤 Portero").font(.system(size: 13, weight: .bold))
                        Text(timerInterval: start...end, countsDown: true).font(.system(size: 20, weight: .bold)).monospacedDigit()
                        ProgressView(timerInterval: start...end, countsDown: false).tint(.green)
                    }
                } else {
                    ProgressView(timerInterval: start...end, countsDown: true) { Text("🧤") } currentValueLabel: {
                        Text(timerInterval: start...end, countsDown: true).monospacedDigit()
                    }
                    .progressViewStyle(.circular)
                    .tint(.green)
                }
            } else if ringing {
                ZStack {
                    AccessoryWidgetBackground()
                    Text("¡CAMBIO!").font(.system(size: 12, weight: .heavy)).foregroundColor(.red)
                }
            } else {
                ZStack {
                    AccessoryWidgetBackground()
                    Text("🧤").font(.system(size: 20))
                }
            }
        }
    }
}

struct KeeperWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "portero", provider: MatchProvider()) { e in
            KeeperView(e: e).widgetURL(URL(string: "futwatch://portero")).containerBackground(.clear, for: .widget)
        }
        .configurationDisplayName("Portero")
        .description("Cuenta atrás de 5 minutos del cambio de portero. Al tocarlo con el aviso, se reinicia.")
        .supportedFamilies([.accessoryCircular, .accessoryRectangular])
    }
}

// ---------- Botones: Gol Blanco, Gol Color y Dictar gol ----------
struct ButtonView: View {
    let label: String
    let bg: Color
    let fg: Color
    var body: some View {
        ZStack {
            Circle().fill(bg)
            Text(label).font(.system(size: 13, weight: .heavy)).foregroundColor(fg).multilineTextAlignment(.center)
        }
        .widgetAccentable()
    }
}

struct GoalWhiteWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "golBlanco", provider: MatchProvider()) { _ in
            ButtonView(label: "GOL\nBLANCO", bg: .white, fg: .black)
                .widgetURL(URL(string: "futwatch://gol/B")).containerBackground(.clear, for: .widget)
        }
        .configurationDisplayName("Gol Blanco")
        .description("Abre la app para elegir el goleador de Blanco.")
        .supportedFamilies([.accessoryCircular])
    }
}

struct GoalColorWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "golColor", provider: MatchProvider()) { _ in
            ButtonView(label: "GOL\nCOLOR", bg: orange, fg: .black)
                .widgetURL(URL(string: "futwatch://gol/C")).containerBackground(.clear, for: .widget)
        }
        .configurationDisplayName("Gol Color")
        .description("Abre la app para elegir el goleador de Color.")
        .supportedFamilies([.accessoryCircular])
    }
}

struct DictateWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "dictar", provider: MatchProvider()) { _ in
            ButtonView(label: "🎤\nGOL", bg: Color(red: 0x2E / 255, green: 0x7D / 255, blue: 0x32 / 255), fg: .white)
                .widgetURL(URL(string: "futwatch://dictar")).containerBackground(.clear, for: .widget)
        }
        .configurationDisplayName("Dictar gol")
        .description("Abre el dictado del gol.")
        .supportedFamilies([.accessoryCircular])
    }
}

@main
struct Complicaciones: WidgetBundle {
    var body: some Widget {
        ScoreWidget()
        TimeWidget()
        KeeperWidget()
        GoalWhiteWidget()
        GoalColorWidget()
        DictateWidget()
    }
}
