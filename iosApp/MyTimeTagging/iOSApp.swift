import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Initialize the shared Koin graph once, on the main thread, before any
        // Compose content is created. This avoids the first-launch race where the
        // UI resolved ViewModels before DI was ready. Idempotent and safe.
        MainViewControllerKt.doInitKoin()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
