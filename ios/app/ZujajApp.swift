import SwiftUI
import UserNotifications
import AVFoundation
import WidgetKit
import ZujajCore

/// The app: one Compose screen (the same one as on Android) inside a SwiftUI window.
@main
struct ZujajApp: App {
    @UIApplicationDelegateAdaptor(Delegate.self) private var delegate
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            Screen()
                .ignoresSafeArea()
                .preferredColorScheme(.dark)
                .onOpenURL { url in
                    if url.host == "torch" { torch() } else { _ = ZujajCoreApp.shared.link(url: url.absoluteString) }
                }
        }
        .onChange(of: phase) { _, now in
            if now == .active { ZujajCoreApp.shared.resume() }
            if now == .background { planRefresh() }
        }
        .backgroundTask(.appRefresh("com.smrh.zujaj.refresh")) {
            await withCheckedContinuation { c in ZujajCoreApp.shared.refresh { c.resume() } }
            await MainActor.run { planRefresh() }
        }
    }

    /// The torch button of the tools widgets: iOS only lets the open app switch the light.
    private func torch() {
        guard let d = AVCaptureDevice.default(for: .video), d.hasTorch, (try? d.lockForConfiguration()) != nil else { return }
        d.torchMode = d.torchMode == .on ? .off : .on
        d.unlockForConfiguration()
    }
}

import BackgroundTasks
@MainActor private func planRefresh() {
    let r = BGAppRefreshTaskRequest(identifier: "com.smrh.zujaj.refresh")
    r.earliestBeginDate = Date(timeIntervalSinceNow: 20 * 60)
    try? BGTaskScheduler.shared.submit(r)
}

struct Screen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController { ZujajCoreApp.shared.viewController() }
    func updateUIViewController(_ c: UIViewController, context: Context) {}
}

final class Delegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    private let side = Side()
    func application(_ app: UIApplication, didFinishLaunchingWithOptions o: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        let env = ProcessInfo.processInfo.environment
        let test = env["ZUJAJ_TEST"] == "1"
        let trial = (Bundle.main.object(forInfoDictionaryKey: "ZujajTrial") as? String) == "YES"
        UNUserNotificationCenter.current().delegate = self
        ZujajCoreApp.shared.start(side: side, test: test, trial: trial)
        if test {
            ZujajCoreApp.shared.set(key: "ios_test", value: "1")
            if let l = env["ZUJAJ_LANG"] { ZujajCoreApp.shared.set(key: "app_lang", value: l) }
            if env["ZUJAJ_SKIP"] == "1" { for k in ["onboarded", "loc_asked", "starter_done", "merged_seen"] { ZujajCoreApp.shared.set(key: k, value: "1") } }
            try? Data().write(to: URL(fileURLWithPath: ZujajCoreApp.shared.inbox(name: "lock_test")))
            if env["ZUJAJ_PRO"] == "1" { ZujajCoreApp.shared.tryPro() }
            if let s = env["ZUJAJ_SEED"] { ZujajCoreApp.shared.seed(ids: s.split(separator: ",").map(String.init)) }
            if let s = env["ZUJAJ_OPEN"] { DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) { ZujajCoreApp.shared.open(what: s) } }
        }
        return true
    }
    func userNotificationCenter(_ c: UNUserNotificationCenter, didReceive r: UNNotificationResponse) async {
        if let s = r.notification.request.content.userInfo["open"] as? String { await MainActor.run { ZujajCoreApp.shared.open(what: s) } }
    }
    func userNotificationCenter(_ c: UNUserNotificationCenter, willPresent n: UNNotification) async -> UNNotificationPresentationOptions { [.banner, .sound] }
}
