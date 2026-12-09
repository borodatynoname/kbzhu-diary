import XCTest

/// End-to-end checks for the shared UI; run on a disposable simulator.
final class NutritionFlowTests: XCTestCase {
    private var app: XCUIApplication!

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication(bundleIdentifier: "dev.kbzhu.diary")
        app.launch()
    }

    override func tearDownWithError() throws {
        let capture = XCTAttachment(screenshot: app.screenshot())
        capture.name = "Final UI state"
        capture.lifetime = .keepAlways
        add(capture)
    }

    func testNutritionFlowAndKeyboard() {
        XCTAssertEqual(app.label, "КБЖУ Дневник")
        tap("Профиль")
        tap("Мужской")
        fill("Возраст, лет (18–100)", "30")
        fill("Рост, см", "180")
        fill("Вес, кг", "80")
        tap("Сохранить цели")
        expect("Цели сохранены")
        XCTAssertFalse(keyboardIsVisible, "The keyboard should be closed after leaving the form")
        tap("Главная")
        expect("Цель 2136 ккал")

        tap("Добавить еду")
        fill("Название продукта", "Kasha QA")
        fill("Калории, ккал", "200")
        fill("Белки, г", "10")
        fill("Жиры, г", "5")
        fill("Углеводы, г", "20")
        tap("Сохранить продукт")
        expect("Выбрать другой продукт")
        let separator = Locale.current.decimalSeparator ?? "."
        fill("Масса порции, г", "37\(separator)5")
        tap("Добавить в дневник")
        expect("75 ккал")
        tap("Предыдущая неделя")
        expect("Пока ничего не добавлено")
        tap("Вернуться к сегодня")
        expect("75 ккал")

        app.terminate()
        app.launch()
        expect("Цель 2136 ккал")
        expect("75")
        tap("Профиль")
        let manual = app.switches.firstMatch
        reveal(manual)
        manual.tap()
        fill("Калории, ккал", "1900")
        fill("Белки, г", "100")
        fill("Жиры, г", "60")
        fill("Углеводы, г", "240")
        tap("Сохранить цели")
        expect("Цели сохранены")
        tap("Дневник")
        tap("Изменить порцию")
        fill("Масса порции, г", "684")
        tap("Сохранить")
        expect("1368 ккал")
        tap("Главная")
        expect("Цель 1900 ккал")
        XCTAssertTrue(app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", "72%")).firstMatch.waitForExistence(timeout: 10))
        let image = XCTAttachment(screenshot: app.screenshot())
        image.name = "Home with saved nutrition data"
        image.lifetime = .keepAlways
        add(image)
    }

    private func element(_ label: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
    }

    private func reveal(_ target: XCUIElement) {
        for _ in 0..<12 {
            // Compose layout/scroll updates can outlive XCTest's idle detection.
            Thread.sleep(forTimeInterval: 0.6)
            if target.exists && target.isHittable {
                let frame = target.frame
                let bottom = app.keyboards.firstMatch.exists
                    ? app.keyboards.firstMatch.frame.minY : app.frame.maxY
                if frame.minY >= 62 && frame.maxY < bottom - 8 {
                    Thread.sleep(forTimeInterval: 0.3)
                    if target.exists && target.isHittable && abs(target.frame.minY - frame.minY) < 1 { return }
                    continue
                }
            }
            app.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.52))
                .press(forDuration: 0.05, thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.22)))
        }
        XCTFail("Missing stable visible control: \(target)")
    }

    private var keyboardIsVisible: Bool {
        app.keyboards.firstMatch.exists && app.keyboards.firstMatch.frame.minY < app.frame.maxY
    }

    private func dismissKeyboardIfVisible() {
        if keyboardIsVisible {
            // Tap outside the form before locating a button: keyboard dismissal changes
            // Compose layout, while XCTest may retain the keyboard's offscreen AX node.
            app.coordinate(withNormalizedOffset: CGVector(dx: 0.99, dy: 0.12)).tap()
            let hidden = NSPredicate { _, _ in !self.keyboardIsVisible }
            expectation(for: hidden, evaluatedWith: app)
            waitForExpectations(timeout: 5)
        }
    }

    private func tap(_ label: String) {
        dismissKeyboardIfVisible()
        let target = element(label)
        reveal(target)
        target.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
    }

    private func fill(_ label: String, _ text: String) {
        dismissKeyboardIfVisible()
        let target = element(label)
        reveal(target)
        let value = target.value as? String ?? ""
        target.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.55)).tap()
        app.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: value.count + 2) + text)
    }

    private func expect(_ label: String) {
        XCTAssertTrue(element(label).waitForExistence(timeout: 10), "Expected UI text: \(label)")
    }
}
