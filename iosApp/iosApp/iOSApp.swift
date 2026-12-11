import SwiftUI
import UIKit
import Shared

@main
struct KbzhuDiaryApp: App {
    var body: some Scene {
        WindowGroup { ComposeView().ignoresSafeArea() }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    static func makeController() -> UIViewController {
        MainViewControllerKt.MainViewController()
    }
    func makeUIViewController(context: Context) -> UIViewController {
        Self.makeController()
    }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
