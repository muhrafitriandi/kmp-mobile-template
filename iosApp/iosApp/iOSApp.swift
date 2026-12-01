import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    // Koin starts once per process, before the first view (kmp-di-koin).
    init() {
        InitKoinKt.doInitKoin(config: nil)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
