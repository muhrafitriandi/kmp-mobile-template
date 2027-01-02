import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    // Koin starts once per process, before the first view (kmp-di-koin).
    init() {
        InitKoin_iosKt.doInitKoin(remoteCrashReporter: CrashlyticsReporter.start())
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                // Deep links (kmplate://…, CFBundleURLTypes in Info.plist), on cold start and while running.
                .onOpenURL { url in DeepLinksKt.openDeepLink(url: url.absoluteString) }
        }
    }
}
