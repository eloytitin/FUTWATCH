import Foundation
import UserNotifications
import WatchKit

/// Cuenta atrás de 5' para el cambio de portero (GoalkeeperTimer.java).
///
/// En watchOS una app no puede quedarse corriendo con la muñeca bajada. Para que el aviso salte igual se programa,
/// a la hora del cambio, una sesión de "alarma" del sistema (WKExtendedRuntimeSession con start(at:)): el reloj
/// despierta la app y esta vibra en bucle con notifyUser hasta que se pulsa Reiniciar o Parar. Si la app no está
/// delante, watchOS enseña su propia alerta de alarma. Como respaldo, se programa también una notificación local
/// unos segundos después, que se quita si la alarma ya ha saltado.
final class Keeper: NSObject, ObservableObject, WKExtendedRuntimeSessionDelegate {
    static let shared = Keeper()
    private static let notificationId = "portero"

    private let store = Store.shared
    private var session: WKExtendedRuntimeSession?
    /// Vibración en bucle dentro de la app (cuando no hay sesión de alarma, p. ej. en el simulador).
    private var inAppTimer: Timer?

    var end: Date? { store.keeperEnd }
    var ringing: Bool { store.keeperRinging }

    // ---------- acciones ----------
    /// Empieza (o reinicia) la cuenta atrás de 5 minutos.
    func start() {
        stopAlarm()
        let end = Date().addingTimeInterval(Store.keeperDuration)
        store.keeperEnd = end
        schedule(at: end)
        objectWillChange.send()
    }

    func stop() {
        stopAlarm()
        store.keeperEnd = nil
        objectWillChange.send()
    }

    /// Prueba de la vibración elegida (una vez), desde Configurar partido.
    func preview(level: Int) { WKInterfaceDevice.current().play(Keeper.haptic(level)) }

    static func haptic(_ level: Int) -> WKHapticType {
        switch level {
        case 0: return .click          // suave
        case 1: return .directionUp    // media
        default: return .notification  // fuerte
        }
    }

    static func interval(_ level: Int) -> TimeInterval {
        switch level {
        case 0: return 2.5
        case 1: return 2.0
        default: return 1.5
        }
    }

    /// La llama la pantalla del partido cada segundo: si ha llegado a 0 con la app delante y no hay alarma del
    /// sistema sonando, vibra desde la propia app.
    func tick() {
        guard ringing, session?.state != .running, inAppTimer == nil else { return }
        let level = store.keeperLevel
        WKInterfaceDevice.current().play(Keeper.haptic(level))
        inAppTimer = Timer.scheduledTimer(withTimeInterval: Keeper.interval(level), repeats: true) { [weak self] _ in
            guard let self = self, self.ringing else { return }
            WKInterfaceDevice.current().play(Keeper.haptic(self.store.keeperLevel))
        }
    }

    // ---------- alarma del sistema ----------
    private func schedule(at date: Date) {
        let s = WKExtendedRuntimeSession()
        s.delegate = self
        s.start(at: date)   // solo se puede programar con la app activa: se llama al pulsar un botón
        session = s

        // respaldo: notificación local unos segundos después (se quita si la alarma ya ha saltado)
        let content = UNMutableNotificationContent()
        content.title = "🧤 ¡Cambio de portero!"
        content.body = "Abre FUTWATCH y toca Reiniciar 5'"
        content.sound = .default
        content.interruptionLevel = .timeSensitive
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: max(1, date.timeIntervalSinceNow + 3), repeats: false)
        UNUserNotificationCenter.current().add(
            UNNotificationRequest(identifier: Keeper.notificationId, content: content, trigger: trigger))
    }

    private func stopAlarm() {
        inAppTimer?.invalidate()
        inAppTimer = nil
        if let s = session, s.state == .running || s.state == .scheduled { s.invalidate() }
        session = nil
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: [Keeper.notificationId])
        center.removeDeliveredNotifications(withIdentifiers: [Keeper.notificationId])
    }

    /// El sistema relanza la app para la sesión programada: hay que ponerle el delegado o la termina.
    func adopt(_ s: WKExtendedRuntimeSession) {
        s.delegate = self
        session = s
    }

    // ---------- WKExtendedRuntimeSessionDelegate ----------
    func extendedRuntimeSessionDidStart(_ s: WKExtendedRuntimeSession) {
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [Keeper.notificationId])
        guard end != nil else { s.invalidate(); return }   // se paró mientras tanto
        inAppTimer?.invalidate()
        inAppTimer = nil
        let level = store.keeperLevel
        // vibra en bucle hasta Reiniciar o Parar (que invalidan la sesión)
        s.notifyUser(hapticType: Keeper.haptic(level)) { hapticType in
            hapticType.pointee = Keeper.haptic(level)
            return Keeper.interval(level)
        }
        DispatchQueue.main.async { self.objectWillChange.send() }
    }

    func extendedRuntimeSessionWillExpire(_ s: WKExtendedRuntimeSession) { }

    func extendedRuntimeSession(_ s: WKExtendedRuntimeSession,
                                didInvalidateWith reason: WKExtendedRuntimeSessionInvalidationReason, error: Error?) {
        DispatchQueue.main.async {
            if self.session === s { self.session = nil }
            self.objectWillChange.send()
        }
    }
}
