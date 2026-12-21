import SwiftUI
import WatchKit

/// Colores y piezas de pantalla comunes (los mismos colores que Ui.java).
enum Ui {
    static let whiteBg = Color(red: 0xF5 / 255, green: 0xF5 / 255, blue: 0xF5 / 255)
    static let colorBg = Color(red: 0xF5 / 255, green: 0x7C / 255, blue: 0x00 / 255)   // naranja
    static let darkFg = Color(red: 0x11 / 255, green: 0x11 / 255, blue: 0x11 / 255)
    static let colorText = Color(red: 0xFF / 255, green: 0xA0 / 255, blue: 0x40 / 255)
    static let greyBg = Color(red: 0x33 / 255, green: 0x33 / 255, blue: 0x33 / 255)
    static let redBg = Color(red: 0xC6 / 255, green: 0x28 / 255, blue: 0x28 / 255)
    static let greenBg = Color(red: 0x2E / 255, green: 0x7D / 255, blue: 0x32 / 255)
    static let dim = Color(red: 0xB0 / 255, green: 0xB0 / 255, blue: 0xB0 / 255)
    static let errText = Color(red: 0xEF / 255, green: 0x53 / 255, blue: 0x50 / 255)

    static func bg(_ t: Team) -> Color { t == .blanco ? whiteBg : colorBg }
    static func text(_ t: Team) -> Color { t == .blanco ? .white : colorText }

    /// Vibración al apuntar un gol.
    static func goalVibe() { WKInterfaceDevice.current().play(.success) }
}

/// Botón grande de color sólido.
struct BigButton: View {
    let title: String
    var bg: Color = Ui.greyBg
    var fg: Color = .white
    var height: CGFloat = 48
    let action: () -> Void

    init(_ title: String, bg: Color = Ui.greyBg, fg: Color = .white, height: CGFloat = 48, action: @escaping () -> Void) {
        self.title = title
        self.bg = bg
        self.fg = fg
        self.height = height
        self.action = action
    }

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 16, weight: .bold))
                .multilineTextAlignment(.center)
                .foregroundColor(fg)
                .frame(maxWidth: .infinity, minHeight: height)
                .background(RoundedRectangle(cornerRadius: 14).fill(bg))
        }
        .buttonStyle(.plain)
    }
}

/// Botón con "toca otra vez": el primer toque lo pone en rojo con el aviso y a los 3 s vuelve a como estaba.
struct ConfirmButton: View {
    let title: String
    let armedTitle: String
    var bg: Color = Ui.greyBg
    let action: () -> Void
    @State private var armed = false

    var body: some View {
        BigButton(armed ? armedTitle : title, bg: armed ? Ui.redBg : bg) {
            if armed { armed = false; action(); return }
            armed = true
            DispatchQueue.main.asyncAfter(deadline: .now() + 3) { armed = false }
        }
    }
}

/// Marcador grande: Blanco | Color.
struct Scoreboard: View {
    let score: (Int, Int)
    var body: some View {
        HStack(spacing: 6) {
            cell("Blanco", score.0, .blanco)
            cell("Color", score.1, .color)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Stats.spoken(score))
    }

    private func cell(_ name: String, _ n: Int, _ t: Team) -> some View {
        VStack(spacing: 0) {
            Text("\(n)").font(.system(size: 34, weight: .heavy, design: .rounded))
            Text(name).font(.system(size: 12, weight: .semibold))
        }
        .foregroundColor(Ui.darkFg)
        .frame(maxWidth: .infinity)
        .padding(.vertical, 4)
        .background(RoundedRectangle(cornerRadius: 12).fill(Ui.bg(t)))
    }
}

/// Cuadrícula de jugadores de un equipo (dos columnas).
struct PlayerGrid: View {
    let players: [String]
    let team: Team
    let onPick: (String) -> Void

    var body: some View {
        LazyVGrid(columns: [GridItem(.flexible(), spacing: 6), GridItem(.flexible(), spacing: 6)], spacing: 6) {
            ForEach(players, id: \.self) { p in
                BigButton(p, bg: Ui.bg(team), fg: Ui.darkFg, height: 52) { onPick(p) }
            }
        }
    }
}

struct SectionTitle: View {
    let text: String
    init(_ text: String) { self.text = text }
    var body: some View {
        Text(text.uppercased())
            .font(.system(size: 12, weight: .bold))
            .foregroundColor(Ui.dim)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 8)
    }
}

enum Fmt {
    static let es = Locale(identifier: "es_ES")
    static func date(_ d: Date, _ pattern: String) -> String {
        let f = DateFormatter()
        f.locale = es
        f.dateFormat = pattern
        let s = f.string(from: d)
        return s.prefix(1).uppercased(with: es) + s.dropFirst()
    }
}
