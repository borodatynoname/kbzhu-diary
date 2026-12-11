import XCTest

/// End-to-end checks for the shared UI; run on a disposable simulator.
final class NutritionFlowTests: XCTestCase {
    private var app: XCUIApplication!
    private var qaStorageCleanup: (() -> Void)?

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication(bundleIdentifier: "dev.kbzhu.diary")
        app.launch()
    }

    override func tearDownWithError() throws {
        defer { qaStorageCleanup?(); qaStorageCleanup = nil }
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
        // An outside keyboard-dismiss tap would cancel this modal. Its save button
        // is above the keyboard and the successful action dismisses both.
        tap("Сохранить", dismissKeyboard: false)
        expect("1368 ккал")
        tap("Главная")
        expect("Цель 1900 ккал")
        XCTAssertTrue(app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS %@", "72%")).firstMatch.waitForExistence(timeout: 10))
        let image = XCTAttachment(screenshot: app.screenshot())
        image.name = "Home with saved nutrition data"
        image.lifetime = .keepAlways
        add(image)

        // Library edits/deletion must preserve the already logged historical nutrition.
        tap("Добавить еду")
        fill("Найти продукт", "Kasha")
        tap("Изменить")
        fill("Название продукта", "Renamed QA", dismissKeyboard: false)
        fill("Калории, ккал", "250", dismissKeyboard: false)
        tap("Сохранить", dismissKeyboard: false)
        expect("Ничего не найдено")
        fill("Найти продукт", "Renamed")
        expect("Renamed QA")
        tap("Закрыть добавление")
        expect("Kasha QA")
        expect("1368")
        tap("Добавить еду")
        fill("Найти продукт", "Renamed")
        tap("Удалить")
        expect("Удалить продукт?")
        tapLastButton("Удалить")
        tap("Закрыть добавление")
        expect("Kasha QA")
        tap("Дневник")
        tap("Изменить порцию")
        fill("Масса порции, г", "0", dismissKeyboard: false)
        tap("Сохранить", dismissKeyboard: false)
        expect("Укажите массу больше 0 и не больше 5000 г.")
        fill("Масса порции, г", "684", dismissKeyboard: false)
        tap("Сохранить", dismissKeyboard: false)
        expect("1368 ккал")
        tap("Удалить")
        expect("Удалить запись?")
        tapLastButton("Удалить")
        expect("Пока ничего не добавлено")
    }

    func testRussianCalendarCanOpenAndCancel() {
        tap("Дневник")
        let month = DateFormatter()
        month.locale = Locale(identifier: "ru_RU")
        month.dateFormat = "LLLL yyyy"
        tap(month.string(from: Date()).capitalized)
        expect("Выберите день")
        tap("Отмена")
        expect("Дневник питания")
    }

    func testCorruptAndUnsupportedStorageCanRetryWithoutReplacingTheFile() throws {
        let file = try configuredQaDiary()
        for document in ["broken json", "{\"schemaVersion\":99,\"profile\":\"future\"}"] {
            app.terminate()
            let bytes = Data(document.utf8)
            try bytes.write(to: file, options: .atomic)
            app.launch()
            expect("Не удалось открыть дневник")
            expect(document == "broken json"
                ? "Файл дневника повреждён или содержит некорректные данные. Он сохранён без изменений. Повторите попытку после восстановления файла; не удаляйте приложение."
                : "Дневник сохранён в более новой или неподдерживаемой версии формата. Данные не изменены. Откройте их в совместимой версии приложения.")
            tap("Повторить")
            expect("Не удалось открыть дневник")
            XCTAssertEqual(try Data(contentsOf: file), bytes)
            // Restore valid data while the failed loader/root are still alive.
            try Data("{}".utf8).write(to: file, options: .atomic)
            tap("Повторить")
            expect("Сегодня")
        }
    }

    func testFailedFoodWriteKeepsTheDraftForExplicitRetry() throws {
        let file = try configuredQaDiary()
        try Data("{}".utf8).write(to: file, options: .atomic)
        app.launch()
        tap("Добавить еду")
        fill("Название продукта", "Retry QA")
        fill("Калории, ккал", "200")
        fill("Белки, г", "10")
        fill("Жиры, г", "5")
        fill("Углеводы, г", "20")
        let before = try Data(contentsOf: file)
        let directory = file.deletingLastPathComponent()
        let permissions = try FileManager.default.attributesOfItem(atPath: directory.path)[.posixPermissions]
        try FileManager.default.setAttributes([.posixPermissions: 0o500], ofItemAtPath: directory.path)
        tap("Сохранить продукт")
        expect("Не удалось сохранить. Проверьте свободное место и повторите попытку.")
        XCTAssertEqual(element("Название продукта").value as? String, "Retry QA")
        XCTAssertEqual(element("Калории, ккал").value as? String, "200")
        XCTAssertEqual(try Data(contentsOf: file), before)
        try FileManager.default.setAttributes([.posixPermissions: permissions ?? 0o755], ofItemAtPath: directory.path)
        tap("Сохранить продукт")
        expect("Выбрать другой продукт")
        let document = try XCTUnwrap(JSONSerialization.jsonObject(with: Data(contentsOf: file)) as? [String: Any])
        XCTAssertEqual((document["foods"] as? [[String: Any]])?.count, 1)
    }

    func testPastDateReuseAndClosedDraftStayIndependent() throws {
        let file = try configuredQaDiary()
        try Data("{}".utf8).write(to: file, options: .atomic)
        app.launch()
        let past = try XCTUnwrap(Calendar.current.date(byAdding: .day, value: -7, to: Date()))
        let label = DateFormatter()
        label.locale = Locale(identifier: "ru_RU")
        label.dateFormat = "d MMMM yyyy 'г.'"
        let separator = Locale.current.decimalSeparator ?? "."
        tap("Дневник")
        tap("Предыдущая неделя")
        expect(label.string(from: past))
        tap("Добавить еду")
        fill("Название продукта", "Discard QA")
        fill("Калории, ккал", "54\(separator)321")
        tap("Закрыть добавление")
        expect(label.string(from: past))
        tap("Добавить еду")
        XCTAssertEqual(element("Название продукта").value as? String ?? "", "")
        XCTAssertEqual(element("Калории, ккал").value as? String ?? "", "")
        fill("Название продукта", "Past QA")
        fill("Калории, ккал", "200")
        fill("Белки, г", "10")
        fill("Жиры, г", "5")
        fill("Углеводы, г", "20")
        tap("Сохранить продукт")
        fill("Масса порции, г", "37\(separator)5")
        tap("Добавить в дневник")
        expect(label.string(from: past))
        expect("75 ккал")
        tap("Вернуться к сегодня")
        expect("Пока ничего не добавлено")
        tap("Добавить еду")
        tap("Выбрать")
        fill("Масса порции, г", "50")
        tap("Добавить в дневник")
        expect("100 ккал")
        let document = try XCTUnwrap(JSONSerialization.jsonObject(with: Data(contentsOf: file)) as? [String: Any])
        let entries = try XCTUnwrap(document["entries"] as? [[String: Any]])
        XCTAssertEqual((document["foods"] as? [[String: Any]])?.count, 1)
        XCTAssertEqual(entries.count, 2)
        let iso = DateFormatter()
        iso.locale = Locale(identifier: "en_US_POSIX")
        iso.dateFormat = "yyyy-MM-dd"
        XCTAssertEqual(entries.first?["date"] as? String, iso.string(from: past))
        XCTAssertEqual(entries.last?["date"] as? String, iso.string(from: Date()))
    }

    /// Optional simulator fixture access is confined to the test runner, never the app.
    /// A caller must explicitly supply the disposable QA app's container via TEST_RUNNER_.
    private func configuredQaDiary() throws -> URL {
        #if targetEnvironment(simulator)
        let environment = ProcessInfo.processInfo.environment
        guard let path = environment["KBZHU_QA_APP_DATA_PATH"] ?? environment["TEST_RUNNER_KBZHU_QA_APP_DATA_PATH"] else {
            throw XCTSkip("Supply the disposable QA app container to run storage-fixture tests")
        }
        let requestedRoot = URL(fileURLWithPath: path).standardizedFileURL
        guard requestedRoot.path.contains("/CoreSimulator/Devices/"), requestedRoot.path.contains("/Containers/Data/Application/") else {
            throw XCTSkip("Storage-fixture tests require an explicit Simulator app container")
        }
        app.terminate()
        // Installing an updated app can move its data to another UUID. Resolve only
        // this bundle inside the explicitly selected QA Simulator's container directory.
        let manager = FileManager.default
        let containersDirectory = requestedRoot.deletingLastPathComponent().resolvingSymlinksInPath()
        let runnerDirectory = URL(fileURLWithPath: NSHomeDirectory()).deletingLastPathComponent().resolvingSymlinksInPath()
        _ = try XCTUnwrap(containersDirectory == runnerDirectory ? runnerDirectory : nil,
            "Disable parallel simulator cloning for fixture tests")
        let containers = try manager.contentsOfDirectory(at: containersDirectory, includingPropertiesForKeys: nil)
        let matches = containers.filter { candidate in
            let metadata = candidate.appendingPathComponent(".com.apple.mobile_container_manager.metadata.plist")
            guard let bytes = try? Data(contentsOf: metadata),
                  let plist = try? PropertyListSerialization.propertyList(from: bytes, format: nil),
                  let values = plist as? [String: Any] else { return false }
            return values["MCMMetadataIdentifier"] as? String == "dev.kbzhu.diary"
        }
        let root = try XCTUnwrap(matches.count == 1 ? matches.first : nil,
            "Expected exactly one live QA container for the application")
        let directory = root.appendingPathComponent("Library/Application Support", isDirectory: true)
        let file = directory.appendingPathComponent("diary.json")
        try manager.createDirectory(at: directory, withIntermediateDirectories: true)
        let existed = manager.fileExists(atPath: file.path)
        let original = existed ? try Data(contentsOf: file) : nil
        let attributes = try manager.attributesOfItem(atPath: directory.path)
        let permissions = try XCTUnwrap(attributes[.posixPermissions])
        let application = try XCTUnwrap(app)
        qaStorageCleanup = {
            application.terminate()
            do {
                try manager.setAttributes([.posixPermissions: permissions], ofItemAtPath: directory.path)
                if let original = original { try original.write(to: file, options: .atomic) }
                else if manager.fileExists(atPath: file.path) { try manager.removeItem(at: file) }
            } catch { XCTFail("Could not restore the disposable QA storage fixture") }
        }
        return file
        #else
        throw XCTSkip("Storage-fixture tests require a disposable iOS Simulator")
        #endif
    }

    private func element(_ label: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", label)).firstMatch
    }

    private func reveal(_ target: XCUIElement, insideDialog: Bool = false) {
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
            app.coordinate(withNormalizedOffset: CGVector(dx: insideDialog ? 0.5 : 0.9, dy: 0.52))
                .press(forDuration: 0.05, thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.22)))
        }
        XCTFail("Missing stable visible control: \(target)")
    }

    private var keyboardIsVisible: Bool {
        app.keyboards.allElementsBoundByIndex.contains { keyboard in
            keyboard.exists && keyboard.frame.intersects(app.frame) && keyboard.isHittable
        }
    }

    private func dismissKeyboardIfVisible() {
        // A keyboard/layout transition can consume the first background tap. Retry only
        // this harmless gesture, never the action button or a persistence operation.
        for _ in 0..<3 {
            if !keyboardIsVisible { return }
            app.coordinate(withNormalizedOffset: CGVector(dx: 0.97, dy: 0.12)).tap()
            let hidden = XCTNSPredicateExpectation(
                predicate: NSPredicate { _, _ in !self.keyboardIsVisible }, object: app
            )
            if XCTWaiter.wait(for: [hidden], timeout: 2) == .completed { return }
        }
        XCTAssertFalse(keyboardIsVisible, "The keyboard did not close after background taps")
    }

    private func tap(_ label: String, dismissKeyboard: Bool = true) {
        if dismissKeyboard { dismissKeyboardIfVisible() }
        // Keyboard delete keys can expose the same localized label as the app's
        // Delete button; resolve actions within buttons, never the keyboard tree.
        let target = app.buttons.matching(NSPredicate(format: "label == %@", label)).firstMatch
        reveal(target, insideDialog: !dismissKeyboard)
        // Revealing a control may overlap a delayed keyboard appearance after typing.
        // Dismiss again before resolving the button's final geometry; never retry the action itself.
        if dismissKeyboard {
            dismissKeyboardIfVisible()
            reveal(target)
        }
        target.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
    }

    private func fill(_ label: String, _ text: String, dismissKeyboard: Bool = true) {
        if dismissKeyboard { dismissKeyboardIfVisible() }
        let target = element(label)
        reveal(target, insideDialog: !dismissKeyboard)
        let value = target.value as? String ?? ""
        // Keyboard dismissal can consume a focus tap during an IME transition.
        // Retry only focusing; never type into whichever field happened to retain focus.
        let focused = NSPredicate(format: "hasKeyboardFocus == true")
        for _ in 0..<3 {
            target.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.55)).tap()
            let focus = XCTNSPredicateExpectation(predicate: focused, object: target)
            if XCTWaiter.wait(for: [focus], timeout: 2) == .completed { break }
        }
        XCTAssertTrue(focused.evaluate(with: target), "Wrong input focus for \(label)")
        target.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: value.count + 2) + text)
        let entered = XCTNSPredicateExpectation(
            predicate: NSPredicate { _, _ in (target.value as? String) == text }, object: target
        )
        XCTAssertEqual(XCTWaiter.wait(for: [entered], timeout: 3), .completed, "Input mismatch for \(label)")
    }

    private func tapLastButton(_ label: String) {
        // Compose's modal is appended after the background button with the same label.
        let buttons = app.buttons.matching(NSPredicate(format: "label == %@", label))
        XCTAssertGreaterThan(buttons.count, 0)
        let button = buttons.element(boundBy: buttons.count - 1)
        reveal(button, insideDialog: true)
        button.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
    }

    private func expect(_ label: String) {
        XCTAssertTrue(element(label).waitForExistence(timeout: 10), "Expected UI text: \(label)")
    }
}
