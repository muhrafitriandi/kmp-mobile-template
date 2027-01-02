import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    // Koin starts once per process, before the first view (kmp-di-koin).
    init() {
        // Crashlytics first, so a crash while Koin starts is reported too.
        InitKoin_iosKt.doInitKoin(remoteCrashReporter: CrashlyticsReporter.start())
        // TRIAL ONLY (KMP-8401), removed before this is merged.
        if let trial = ProcessInfo.processInfo.environment["TRIAL"] {
            DispatchQueue.main.asyncAfter(deadline: .now() + 5) { TrialKt.startTrial(kind: trial) }
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                // Deep links (kmplate://…, CFBundleURLTypes in Info.plist), on cold start and while running.
                .onOpenURL { url in DeepLinksKt.openDeepLink(url: url.absoluteString) }
        }
    }
}
