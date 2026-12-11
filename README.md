<h1 align="center">КБЖУ Дневник</h1>

<p align="center">
  Дневник питания для Android и iOS.<br>
  Калории, белки, жиры и углеводы — с локальным хранением и без аккаунта.
</p>

<p align="center">
  <strong>Kotlin Multiplatform · Compose Multiplatform</strong><br>
  <a href="#возможности">Возможности</a> ·
  <a href="#экраны-приложения">Скриншоты</a> ·
  <a href="#запуск-проекта">Запуск</a> ·
  <a href="#как-устроен-проект">Архитектура</a>
</p>

![Главная КБЖУ Дневника на Android и iPhone в рамках устройств](docs/images/overview.png)

## Возможности

Приложение помогает вести дневник питания: создать продукт по данным с упаковки,
указать массу порции и увидеть, как изменились калории и БЖУ за день.

| Возможность | Как работает |
| --- | --- |
| Суточный прогресс | Калории, остаток до цели, кольцо прогресса и отдельные карточки БЖУ |
| Дневник по датам | Недельная лента, календарь и записи за выбранный день |
| Свои продукты | Ручной ввод КБЖУ на 100 г, поиск, повторное использование, редактирование и удаление |
| Расчёт порции | Пересчёт по массе в граммах, поддержка дробного ввода с точкой или запятой |
| Гибкие цели | Расчёт по профилю, активности и цели по весу либо собственные значения КБЖУ |
| Сохранение истории | Изменение или удаление продукта не меняет уже добавленные записи |
| Светлая и тёмная темы | Интерфейс следует системной теме; подписи и календарь — на русском |

Приложение работает без интернета, регистрации и сервера. Продукты добавляются вручную.
Расчёт суточной нормы ориентировочный и не заменяет индивидуальные рекомендации специалиста.

## Экраны приложения

![Дневник питания, расчёт порции и настройка целей в рамках Android-устройств](docs/images/screens.png)

На обложке показана главная на обеих платформах; в галерее — дневник, добавление порции
и ручные цели на Android. Это реальные снимки работающего приложения с вымышленными
демонстрационными данными. Рамки устройств схематичные.

[Открыть исходные скриншоты](docs/screenshots) · [Как обновить изображения](docs/screenshots/README.md)

Рамки устройств собирает отдельный [Swift-скрипт для macOS](scripts/render-readme.swift).
Он обрабатывает локальные PNG только для README и не участвует в сборке Android или iOS.
Это отдельный инструмент документации; SwiftUI-хост приложения выполняет другую задачу.

## Технологии

| Часть проекта | Технологии |
| --- | --- |
| Общий код | Kotlin 2.5.0, Kotlin Multiplatform |
| Интерфейс Android и iOS | Compose Multiplatform / Material 3 1.13.0 |
| Состояние и асинхронность | AndroidX ViewModel, Coroutines, StateFlow |
| Внедрение зависимостей | Koin, изолированный граф на процесс |
| Даты и хранение | kotlinx-datetime, kotlinx-serialization, версионированный локальный JSON |
| Android | Activity с Compose, Android KMP library plugin, AGP 9.4.1 |
| iOS | Небольшой SwiftUI-хост, который встраивает общий Compose UIViewController |
| Сборка | Gradle Wrapper 9.6.0, JDK 17 |

Минимальные версии: **Android 8 / API 26** и **iOS 16**.
Android собирается с SDK 37.1 и build-tools 36, целевой API — 37.
Версии зависимостей находятся в [каталоге Gradle](gradle/libs.versions.toml).

## Запуск проекта

Для Android нужны Android Studio, JDK 17 и Android SDK. Для iOS — macOS,
Xcode 27 и установленный iOS Simulator runtime. В проекте проверен Xcode 27.2.

### Android

1. Открой корневую папку проекта в Android Studio и дождись Gradle Sync.
2. Выбери **JDK 17** в **Settings → Build, Execution, Deployment → Build Tools → Gradle**.
   Версия JVM для Gradle также закреплена в `gradle/gradle-daemon-jvm.properties`.
3. Установи **Android SDK Platform 37.1** и **build-tools 36** через SDK Manager.
4. Выбери конфигурацию **androidApp**, эмулятор или устройство с API 26+ и нажми **Run**.

Путь к SDK можно указать в локальном `local.properties` через `sdk.dir`.
Этот файл исключён из Git.

<details>
<summary>Сборка и запуск Android из терминала на macOS</summary>

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :androidApp:assembleDebug
./gradlew :androidApp:installDebug
adb shell am start -n dev.kbzhu.diary/dev.kbzhu.MainActivity
```

</details>

### iPhone в симуляторе

1. Установи Xcode 27, открой его, прими лицензию и установи iOS Simulator runtime.
2. Убедись, что установлены JDK 17 и Android SDK: Gradle конфигурирует весь KMP-проект.
3. Открой [iosApp/iosApp.xcodeproj](iosApp/iosApp.xcodeproj) в Xcode.
4. Выбери схему **iosApp** и iPhone-симулятор, например **iPhone 17**.
5. Нажми **⌘R**. Xcode вызовет Gradle, соберёт общий Kotlin-фреймворк и запустит приложение.

В Xcode 27.2 окно симулятора доступно через **Xcode → Open Developer Tool → Device Hub**.
Для запуска в симуляторе платная подписка Apple Developer и физический iPhone не нужны.
После изменений общего Kotlin-кода снова нажми **⌘R**.

<details>
<summary>Проверка сборки iOS из терминала</summary>

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build
```

Эти команды проверяют сборку; для запуска выбери симулятор и нажми **⌘R** в Xcode.

</details>

## Как устроен проект

```text
shared/
  src/commonMain/       # Общие расчёты, репозиторий и Compose-интерфейс
  src/commonTest/       # Проверки логики, хранения, ввода и ресурсов
  src/androidMain/      # Android-адаптер локального хранения
  src/iosMain/          # iOS-адаптер хранения и Compose UIViewController
  src/jvmMain/          # Поддержка запуска общих тестов на JVM
androidApp/             # Android-приложение: Activity, manifest, ресурсы
iosApp/                # Xcode-проект и SwiftUI-хост
```

Внутри `shared` код разделён на `domain`, `data`, `presentation`, `ui` и `di`.
В `presentation` находятся ViewModel, состояния и события, разбор ввода,
форматирование и отображение ошибок; экраны и их Route остаются в `ui`.
Доменные модели и контракт репозитория независимы от Compose, сериализации и хранения.
`data` реализует контракт, преобразует DTO и сохраняет JSON. Сценарии использования
выполняют изменения, расчёты и загрузку. Koin собирает зависимости, а `AppViewModel`
управляет загрузкой, текущей датой и типизированной навигацией. Главная, дневник,
добавление и профиль имеют свои ViewModel: они управляют формами и операциями,
а экраны получают неизменяемое состояние и события. Общие компоненты собраны в
`ui/components`, а тема, типографика и дизайн-токены — в `ui/theme`.
Размеры конкретного экрана именованы рядом с ним. Текущий статус — в
[плане рефакторинга](docs/refactoring/PLAN.md).

Общие тексты интерфейса находятся в
[composeResources/values/strings.xml](shared/src/commonMain/composeResources/values/strings.xml).
Swift-код служит точкой входа iOS и мостом к Compose; экраны реализованы на Kotlin.

<details>
<summary>Что отличается от Android Native и зачем здесь Swift</summary>

Знакомые Android-подходы остались: `ViewModel`, `StateFlow`, `SavedStateHandle`, use cases,
интерфейс репозитория и внедрение через конструктор. Здесь они находятся в `commonMain`
и работают на обеих платформах. Compose Multiplatform разделяет ещё и экраны:
`Route` получает ViewModel и подписывается на состояние, `Screen` рисует его и передаёт события.

Общий код не может использовать `android.content.Context`, Android-файлы или Activity.
Поэтому `AndroidStorage` и `IosStorage` реализуют общий `LocalStorage`, а Koin получает
нужную реализацию при запуске. Небольшой `expect/actual` нужен только для настройки
русского календаря. Для iOS Kotlin/Native собирает `Shared.framework`; это машинный код,
а не JVM внутри iPhone.

В [iOSApp.swift](iosApp/iosApp/iOSApp.swift) остаётся нативная оболочка:

- `import SwiftUI`, `UIKit`, `Shared` подключают окно, контроллер и общий Kotlin-фреймворк.
- `@main` у `KbzhuDiaryApp: App` задаёт точку входа. `body` с `WindowGroup` создаёт окно приложения.
- `ComposeView: UIViewControllerRepresentable` позволяет SwiftUI встроить UIKit-контроллер,
  который рисует Compose.
- `makeController()` вызывает `MainViewControllerKt.MainViewController()`. Суффикс `Kt` —
  имя сгенерированного Kotlin-фасада. Та же фабрика используется тестом жизненного цикла.
- `makeUIViewController(context:)` возвращает контроллер. `Context` здесь — контекст
  адаптера SwiftUI. `updateUIViewController` пуст: состояние уже наблюдает общий Compose-код.
- `ignoresSafeArea()` отдаёт обработку системных отступов общему интерфейсу.

В [MainViewController.kt](shared/src/iosMain/kotlin/dev/kbzhu/MainViewController.kt)
`ComposeUIViewController { App(graph) }` запускает общее дерево. Kotlin-объект
`IosApplication` хранит один граф зависимостей на процесс; пересоздание контроллера
не создаёт новый репозиторий. На Android эту роль выполняет `DiaryApplication`.
Владелец ViewModel и сохранение UI-состояния при этом зависят от нативного хоста:
восстановление Android-черновика после пересоздания процесса проверено отдельно,
аналогичное восстановление несохранённой формы при холодном старте iOS не обещается.

Остальные Swift-файлы — тесты: `ControllerLifecycleTests.swift` проверяет настоящий
UIKit-контроллер, `NutritionFlowTests.swift` нажимает кнопки приложения через XCTest.
`scripts/render-readme.swift` отдельно рисует рамки PNG для документации через AppKit
и не входит в приложение. Экраны и бизнес-логика написаны на Kotlin.

</details>

<details>
<summary>Где находятся результаты сборки</summary>

Артефакты намеренно вынесены из checkout в Gradle User Home и разделены по пути
рабочей копии. Точные каталоги можно узнать командой:

```sh
./gradlew printBuildPaths
```

В напечатанном каталоге `androidApp` APK находится по пути
`outputs/apk/debug/androidApp-debug.apk`, отчёт Lint — `reports/lint-results-debug.html`.
Android Studio и задачи установки находят эти пути автоматически. Xcode получает
фреймворк `Shared` через `BUILT_PRODUCTS_DIR`.

</details>

## Проверки

```sh
./gradlew :shared:jvmTest
./gradlew :androidApp:assembleDebug :androidApp:lintDebug
```

На проверке **11 декабря 2026 года** прошли **97 общих тестов на JVM** и тот же
набор **97 тестов на Kotlin/Native в iOS Simulator**, сборка Android и Lint без замечаний.
Финальный Xcode-прогон: **5 UI-тестов и один тест UIKit-контроллера**, без ошибок и пропусков.
Проверены сохранение истории и точности, ошибки загрузки/записи с явным повтором,
перезапуск и даты; на Android — также поворот и восстановление открытого черновика после
завершения фонового процесса. Весь набор запускался на отдельных QA-устройствах.

Для полного Xcode-прогона на macOS с Python 3 укажи UUID **отдельного QA-симулятора**:

```sh
python3 scripts/test-ios-simulator.py --qa-simulator QA_SIMULATOR_UUID
```

Скрипт собирает приложение, временно подготавливает тестовые данные и восстанавливает
исходный JSON и права каталога. Подробные команды, покрытие и ограничения —
в [инструкции тестирования](docs/TESTING.md). Проверка общего кода, UI-тесты
и тест UIKit — разные виды проверок. Физические устройства и замеры производительности
в этот этап не входили.

## Данные и границы MVP

Данные хранятся локально. Android cloud backup и перенос данных исключены;
системная резервная копия iOS может включать данные приложения. Удаление приложения
может удалить дневник. История использует текущую сохранённую суточную цель,
а не отдельную цель для каждого прошлого дня.

В текущий MVP не входят облачная синхронизация, аккаунты, сканирование штрихкодов,
распознавание еды по фото и внешняя база продуктов.

## Документация

- [Согласованные требования](docs/REQUIREMENTS.md)
- [Архитектура, формулы и роль Swift-хоста](docs/ARCHITECTURE.md)
- [Дизайн и поведение экранов](docs/DESIGN.md)
- [Проверка приложения](docs/TESTING.md)
- [Ход разработки и результаты проверок](docs/ROADMAP.md)

Подробные технические документы ведутся на английском; главная страница проекта — на русском.
