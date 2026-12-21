import SwiftUI
import UserNotifications
import WatchKit

final class AppDelegate: NSObject, WKApplicationDelegate {
    func applicationDidFinishLaunching() {
        // para el aviso de respaldo del portero (no en las capturas del simulador, para que no tape la pantalla)
        if ProcessInfo.processInfo.arguments.contains("-demo") { return }
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound]) { _, _ in }
    }

    /// El sistema despierta la app a la hora del cambio de portero (sesión de alarma programada).
    func handle(_ extendedRuntimeSession: WKExtendedRuntimeSession) {
        Keeper.shared.adopt(extendedRuntimeSession)
    }
}

/// Pantallas a las que se navega (también desde las complicaciones, con enlaces futwatch://...).
enum Route: Hashable {
    case teams, calendar, add(Team), pick(Team), assist(Team, scorer: String, index: Int?), ownGoal(Team)
    case dictate(Team?), correct(Int), summary(Match)
}

@main
struct FutwatchApp: App {
    @WKApplicationDelegateAdaptor(AppDelegate.self) var delegate
    @StateObject private var store = Store.shared
    @StateObject private var keeper = Keeper.shared
    @State private var path: [Route] = Demo.initialPath

    init() { Demo.seedIfAsked() }

    var body: some Scene {
        WindowGroup {
            NavigationStack(path: $path) {
                MainView(path: $path)
                    .navigationDestination(for: Route.self) { route in destination(route) }
            }
            .environmentObject(store)
            .environmentObject(keeper)
            .onOpenURL { open($0) }
        }
    }

    @ViewBuilder private func destination(_ r: Route) -> some View {
        switch r {
        case .teams: TeamsView(path: $path)
        case .calendar: CalendarView()
        case .add(let t): AddView(team: t)
        case .pick(let t): PickView(team: t, path: $path)
        case .assist(let t, let scorer, let index): AssistView(team: t, scorer: scorer, index: index, path: $path)
        case .ownGoal(let t): OwnGoalView(team: t, path: $path)
        case .dictate(let t): DictateView(team: t, path: $path)
        case .correct(let i): CorrectView(index: i, path: $path)
        case .summary(let m): SummaryView(match: m)
        }
    }

    /// futwatch://gol/B, futwatch://gol/C, futwatch://dictar, futwatch://portero, futwatch://partido
    private func open(_ url: URL) {
        guard url.scheme == "futwatch" else { return }
        let parts = [url.host ?? ""] + url.pathComponents.filter { $0 != "/" }
        path = []
        guard store.inProgress else {
            if parts.first != "partido" { path = [.teams] }
            return
        }
        switch parts.first {
        case "gol":
            if let t = Team(rawValue: parts.dropFirst().first ?? ""), !store.team(t).isEmpty { path = [.pick(t)] }
        case "dictar":
            path = [.dictate(nil)]
        case "portero":
            if keeper.ringing || keeper.end == nil { keeper.start() }
        default:
            break
        }
    }
}
