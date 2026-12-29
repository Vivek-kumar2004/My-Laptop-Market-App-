import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        let bundleId = Bundle.main.bundleIdentifier ?? ""
        let controller: UIViewController
        if bundleId.contains("designpreview") {
            controller = MainViewControllerKt.DesignPreviewViewController()
        } else if bundleId.contains("admin") {
            controller = MainViewControllerKt.AdminMainViewController()
        } else {
            controller = MainViewControllerKt.MainViewController()
        }
        controller.overrideUserInterfaceStyle = .light
        controller.view.overrideUserInterfaceStyle = .light
        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        uiViewController.overrideUserInterfaceStyle = .light
        uiViewController.view.overrideUserInterfaceStyle = .light
        uiViewController.view.window?.overrideUserInterfaceStyle = .light
    }
}

struct ContentView: View {
    var body: some View {
        #if ADMIN_APP
        AdminRootView()
        #else
        ComposeView()
            .ignoresSafeArea(.keyboard)
            .preferredColorScheme(.light)
        #endif
    }
}
