import ComposeApp
import FirebaseCore
import FirebaseCrashlytics
import NSExceptionKtCrashlytics

/// Sends reports to Firebase Crashlytics. Uncaught exceptions don't come through here (see `start`).
final class CrashlyticsReporter: CommonCrashReporter {
    private let crashlytics = Crashlytics.crashlytics()

    /// Starts Firebase, and makes an uncaught Kotlin exception one readable crash report instead of a bare abort.
    /// Nil when this environment has no GoogleService-Info.plist: then nothing is started.
    static func start() -> CommonCrashReporter? {
        guard let file = Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist"),
              let options = FirebaseOptions(contentsOfFile: file) else { return nil }
        FirebaseApp.configure(options: options)
        NSExceptionKt.addReporter(.crashlytics(causedByStrategy: .append))
        // Debug and release builds of an environment are one app in the console.
        #if DEBUG
        Crashlytics.crashlytics().setCustomValue("debug", forKey: "build_type")
        #else
        Crashlytics.crashlytics().setCustomValue("release", forKey: "build_type")
        #endif
        return CrashlyticsReporter()
    }

    func recordException(throwable: KotlinThrowable) {
        let exception = NSExceptionKt.createNSException(for: throwable, appendCausedBy: true)
        let model = ExceptionModel(name: exception.name.rawValue, reason: exception.reason ?? "")
        model.stackTrace = exception.callStackReturnAddresses.map { StackFrame(address: $0.uintValue) }
        crashlytics.record(exceptionModel: model)
    }

    func log(message: String) {
        crashlytics.log(message)
    }

    func setUserId(userId: String?) {
        crashlytics.setUserID(userId)
    }
}
