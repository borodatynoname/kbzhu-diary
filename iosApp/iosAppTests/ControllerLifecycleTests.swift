import XCTest
import UIKit
@testable import iosApp

/// Hosted in the real app process; no second Kotlin framework/runtime is linked by this target.
@MainActor
final class ControllerLifecycleTests: XCTestCase {
    func testComposeControllerCanReattachAndBeReplacedInOneProcess() throws {
        let scene = try XCTUnwrap(UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first)
        let originalKeyWindow = scene.windows.first(where: { $0.isKeyWindow })
        let window = UIWindow(windowScene: scene)
        let host = UIViewController()
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer {
            host.children.forEach(detach)
            window.isHidden = true
            window.rootViewController = nil
            originalKeyWindow?.makeKeyAndVisible()
        }

        let first = ComposeView.makeController()
        attach(first, to: host)
        expectMounted(first, in: window)

        detach(first)
        XCTAssertNil(first.parent)
        XCTAssertNil(first.view.window)
        attach(first, to: host)
        expectMounted(first, in: window)

        let replacement = ComposeView.makeController()
        XCTAssertFalse(first === replacement)
        detach(first)
        attach(replacement, to: host)
        expectMounted(replacement, in: window)
        XCTAssertNil(first.parent)
        XCTAssertNil(first.view.window)
        XCTAssertTrue(replacement.parent === host)
        XCTAssertTrue(Thread.isMainThread)
        // Detachment is asserted directly. Swift weak references are not used to infer
        // Kotlin/Native GC timing or to claim that all retained objects are collected.
    }

    private func attach(_ controller: UIViewController, to host: UIViewController) {
        host.addChild(controller)
        controller.beginAppearanceTransition(true, animated: false)
        controller.view.frame = host.view.bounds
        controller.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        host.view.addSubview(controller.view)
        controller.didMove(toParent: host)
        controller.endAppearanceTransition()
    }

    private func detach(_ controller: UIViewController) {
        controller.willMove(toParent: nil)
        controller.beginAppearanceTransition(false, animated: false)
        controller.view.removeFromSuperview()
        controller.removeFromParent()
        controller.endAppearanceTransition()
    }

    private func expectMounted(_ controller: UIViewController, in window: UIWindow) {
        let mounted = XCTNSPredicateExpectation(predicate: NSPredicate { _, _ in
            controller.viewIfLoaded?.window === window && controller.view.bounds.width > 0 && controller.view.bounds.height > 0
        }, object: controller)
        wait(for: [mounted], timeout: 5)
        controller.view.layoutIfNeeded()
    }
}
