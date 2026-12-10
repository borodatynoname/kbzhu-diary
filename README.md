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
| Состояние и асинхронность | Coroutines, StateFlow |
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

На проверке **10 декабря 2026 года** прошли **97 общих JVM-тестов**, сборка Android
и Lint без замечаний. Также прошли сборка iOS и два UI-теста в iPhone Simulator:
профиль, продукт, дробная порция, история, перезапуск, ручные цели, редактирование,
удаление и русский месячный календарь. На Android проверено восстановление открытого
черновика после поворота и завершения процесса, без переноса в новое посещение.

В схеме Xcode есть `iosAppUITests`. Запускай его на **отдельном чистом симуляторе**:
сценарий создаёт тестовые продукты и записи. Подробности и фактические результаты —
в [чек-листе тестирования](docs/TESTING.md) и [статусе проекта](docs/ROADMAP.md).
Тесты на JVM и UI-тест iOS — разные наборы проверок.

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
