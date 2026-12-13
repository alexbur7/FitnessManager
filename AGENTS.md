# FitnessManager

Инструкции для работы во всём репозитории. FitnessManager — приложение для тренера на Android и iOS. Интерфейс на русском языке. Общий код и UI написаны на Kotlin Multiplatform и Compose Multiplatform.

## Обязательное правило для новых экранов и функций

- Все новые экраны и функции разрабатывай и проверяй только с моком сервера. Сначала опиши или уточни HTTP-контракт в [docs/api-requirements.md](docs/api-requirements.md), затем реализуй соответствующий маршрут в `:mock-api` через Ktor `MockEngine`.
- Единственная точка подмены — HTTP-транспорт в DI приложения. Используй общий `HttpClient` с квалификатором `named("fitness")`. При подключении реального сервера меняется только конфигурация транспорта.
- Всегда используй настоящую цепочку ViewModel → интерактор → репозиторий → API-клиент, включая DTO, сериализацию, мапперы и обработку ошибок. Не добавляй в эти слои и UI отдельные реализации для мока, ветвления по режиму, демонстрационные данные или локальные хранилища вместо запросов. Все данные и поведение мокового сервера держи в `:mock-api`.
- Проверяй через HTTP-контракт успешные ответы, пустые результаты и ошибки. Для операций записи проверяй результат повторным чтением через API.

## Навыки проекта

- При переносе макета из Figma в код прочитай [figma-design-to-code](.agents/skills/figma-design-to-code/SKILL.md) до вызова `get_design_context`. Сверяй результат с макетом и используй существующие компоненты и цвета проекта.
- Для проектирования, реализации и ревью общего UI используй [kotlin-ui-compose-multiplatform](.agents/skills/kotlin-ui-compose-multiplatform/SKILL.md). Проверь владение состоянием, побочные эффекты, структуру компонентов, адаптивность, доступность и возможность предпросмотра.
- Если реализуешь экран Compose по макету Figma, применяй оба навыка.

## С чего начать

- Список модулей смотри в `settings.gradle.kts`, версии зависимостей — в `gradle/libs.versions.toml`, зависимости конкретного модуля — в его `build.gradle.kts`.
- Общие исходники лежат в `<модуль>/src/commonMain/kotlin/ru/alexbur/fintess_manager/`. Сохраняй написание **`fintess_manager`** в пакетах и Android applicationId. На диске каталоги `feature.calendar` и `feature.login` содержат точку, а `feature/clients` — два уровня.
- Общую логику и Compose UI размещай в `commonMain`. Платформенные API изолируй в `androidMain` и `iosMain`. Пример `expect/actual` есть в `:core` у `createNativeLogger()`. Для дат используй `kotlinx.datetime`.
- Android запускает Koin в `FitnessManagerApp` и вызывает `App()` в `MainActivity`. На iOS `iOSApp.swift` вызывает `iosInitKoin()`, а `ContentView.swift` встраивает `MainViewController()` с тем же `App()`.

## Карта модулей

| Модуль | Что в нём искать |
| --- | --- |
| `:composeApp` | Сборка приложения, `di/Koin.kt`, корневой `App`, вкладки `MainScreen`, графы в `presentation/factory` и реализация `Navigator`. |
| `:feature-calendar` | Недельное расписание, переключение недель и фильтрация по дню. |
| `:feature-progress` | Прогресс клиента, история веса и график. |
| `:mock-api` | Мок сервера для разработки, обработчики HTTP-запросов и их данные. |
| `:feature-clients` | Список с пагинацией в `presentation/list`, карточка клиента и тренировки по дням в `presentation/detail`. |
| `:feature-login` | Вход по телефону и одноразовому коду. В Koin подключён `LoginRepositoryImpl`, хотя в модуле есть и мок. |
| `:navigation` | Контракты `Route`, `ScreenFactory<T>`, `Navigator`. |
| `:common-presentation` | События UI, `LocalSnackbar`, обработка ошибок, `PreferenceMediator`, общие компоненты и выбор градиента аватара. |
| `:uikit` | Палитра `AppColors`. Используй её для цветов общих элементов. |
| `:network` | Общий Ktor `HttpClient`, базовый URL, JSON, преобразование ответов и ошибок. |
| `:core` | `DispatcherProvider`, `safeRunCatching`, платформенное логирование. |

## Как изменить или добавить экран

Рабочий пример с аргументом маршрута — `ClientTrainingsScreen`, `ClientTrainingsViewModel` и `ClientsModule.kt`. Модули функций не зависят друг от друга. Их связывает `:composeApp`.

1. В `data` опиши API, сериализуемые DTO, мапперы и реализацию репозитория. Сетевой вызов и преобразование DTO выполняй в `withContext(dispatcherProvider.io())`. Интерфейс репозитория и модели принадлежат `domain`.
2. В интеракторе оборачивай вызов репозитория в `safeRunCatching`. Он возвращает `Result` и пробрасывает `CancellationException`, поэтому отмена корутины не становится ошибкой на экране.
3. В `presentation` держи состояние во ViewModel. Публикуй `StateFlow` через `asStateFlow()`, одноразовые события навигации и snackbar отправляй через `MutableEventFlow`. Для сообщений об ошибках используй `FitnessManagerErrorHandler`.
4. В `*Screen` получай ViewModel через `koinViewModel()`, собирай состояние через `collectAsStateWithLifecycle()`, события — в `LaunchedEffect`. В `*ScreenContent` передавай состояние и обработчики действий. Оставляй детали реализации `internal`.
5. Зарегистрируй зависимости в `di` соответствующего модуля. Для ViewModel с аргументом маршрута передай его через `ParametersHolder` в `koinViewModel` и получи через `parameters.get()` в явном блоке `viewModel { parameters -> … }`. Новые Koin-модули подключай в `initKoin()`.
6. Создай публичный маршрут, реализующий `Route`, и пометь его `@Serializable`. Добавь публичную фабрику `ScreenFactory<T>`. Зарегистрируй пару через `create<T>()` в графе, из которого открывается экран.

### Навигация

- После `GET /me` корневой `AppViewModel` выбирает `RoleRoute` для первого выбора роли или `MainRoute` для действующей роли. Смена роли вступает в силу после успешного `PATCH /me`. Роль и часовой пояс доступны через `RoleProvider`.
- У «Расписания» и «Клиентов» собственные `NavHost` и `NavController`. `ActiveTabContent` оставляет в композиции только текущую вкладку. `rememberSaveableStateHolder` сохраняет состояние остальных, чтобы системная кнопка «Назад» не меняла скрытый стек. Регистрация экрана только в корневом графе не сделает его доступным через навигатор вкладки.
- `ClientsRoute` и `ClientTrainingsRoute` зарегистрированы вместе в `ClientsComposeScreenFactory`. Вкладка «Тренировки» тренера открывает форму создания в графе расписания. Клиенту доступны «Тренеры» и «Прогресс». При переключении роли в «Профиле» стеки вкладок создаются заново.

## Данные и поведение

- В модуле `:network` адрес локального HTTP-сервера задан в `KtorModule.kt` в функции `provideBaseUrl()`. При смене хоста проверь `composeApp/src/androidMain/res/xml/network_security_config.xml` и доступность сервера с устройства. Сервер в этот репозиторий не входит.
- `ApiResponseSerializer` и `ApiConverter` разбирают оболочку `data` или `error`. В API модуля запрашивай через `.body()` DTO содержимого `data`. Ошибка сервера преобразуется в `ErrorModel`.
- После входа `PreferenceMediator` сохраняет токены через Multiplatform Settings. Не логируй тела запросов и ответов с телефонами, кодами входа, токенами и данными клиентов.
- Календарь запрашивает через `POST calendar/appointments` неделю с понедельника по воскресенье и фильтрует результат локально. Карточка клиента запрашивает тренировки отдельно за выбранную дату в формате `YYYY-MM-DD`. При быстрой смене дня проверяй, что поздний ответ не подменяет текущий выбор.
- Список `GET relationships/clients` использует `limit` и `offset`. Сохраняй цепочку `relationships_id` → `relationshipsId` → `ClientItem.id` → `ClientTrainingsRoute.relationshipId`. Этот же идентификатор нужен для запросов карточки, тренировок и стабильного цвета аватара через `computeAvatarGradient`.

## Сборка и проверка

Запускай Gradle Wrapper из корня. Сборка Android проверена на JDK 21 с Android SDK 35. Целевой JVM-байткод — 11. Не добавляй в Git локальные пути из `local.properties` и содержимое `build/`.

```sh
# Сборка отладочного APK
./gradlew :composeApp:assembleDebug

# Тесты из commonTest на Android JVM
./gradlew :composeApp:testDebugUnitTest :feature-calendar:testDebugUnitTest :feature-clients:testDebugUnitTest :common-presentation:testDebugUnitTest :feature-progress:testDebugUnitTest :mock-api:testDebugUnitTest

# Компиляция Kotlin для симулятора iOS на Mac с Apple Silicon и Xcode
./gradlew :composeApp:compileKotlinIosSimulatorArm64

# Тесты из commonTest на симуляторе iOS
./gradlew :composeApp:iosSimulatorArm64Test :feature-calendar:iosSimulatorArm64Test :feature-clients:iosSimulatorArm64Test :common-presentation:iosSimulatorArm64Test :feature-progress:iosSimulatorArm64Test :mock-api:iosSimulatorArm64Test
```

Для запуска iOS открой `iosApp/iosApp.xcodeproj`. При сборке Xcode вызывает `:composeApp:embedAndSignAppleFrameworkForXcode` для фреймворка `ComposeApp`.

Тесты навигации, ViewModel, компоновки календаря, мапперов и форматирования лежат в `src/commonTest/kotlin` соответствующих модулей и используют `kotlin.test`. Добавляй тесты изменённой логики рядом с ними. При изменениях UI проверяй загрузку, пустой ответ, ошибку и повторный запрос. Для карточки клиента отдельно проверь ошибки профиля и тренировок, смену дня и возврат к списку после переключения вкладок.
